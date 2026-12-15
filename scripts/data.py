"""将 MySQL 业务表与菜谱上传图一起备份，或恢复到空白的 Compose 项目。"""

import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile


ROOT = Path(__file__).resolve().parents[1]
COMPOSE = ["docker", "compose"]
UPLOAD = re.compile(r"[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\.(?:jpg|png)")
SQL_FILE = "database.sql"


def output(*command):
    return subprocess.run(command, cwd=ROOT, stdout=subprocess.PIPE, check=True).stdout


def settings():
    config = json.loads(output(*COMPOSE, "config", "--format", "json"))
    volumes = config["services"]["web"]["volumes"]
    uploads = next(v["source"] for v in volumes if v["target"] == "/var/lib/fridge-menu/covers")
    return config["volumes"]["mysql-data"]["name"], Path(uploads)


def database(command, data=None):
    # 让数据库容器读取运行时配置，命令行和备份目录不含数据库密码。
    return subprocess.run(
        [*COMPOSE, "exec", "-T", "db", "sh", "-c",
         'MYSQL_PWD="$MYSQL_PASSWORD" exec ' + command + ' -u "$MYSQL_USER" "$MYSQL_DATABASE"'],
        cwd=ROOT, input=data, stdout=subprocess.PIPE, check=True
    ).stdout


def dump():
    return database(
        "mysqldump --default-character-set=utf8mb4 --single-transaction --skip-add-locks "
        "--skip-add-drop-table --no-tablespaces --set-gtid-purged=OFF --skip-comments "
        "--order-by-primary --skip-triggers"
    )


def uploads():
    result = database("mysql --default-character-set=utf8mb4 -NB",
                      b"SELECT DISTINCT cover_key FROM recipe ORDER BY cover_key;")
    names = []
    for key in result.decode().splitlines():
        if key.startswith("uploads/"):
            name = key[len("uploads/"):]
            if not UPLOAD.fullmatch(name):
                raise ValueError(f"菜谱引用了无效的上传文件名：{key}")
            names.append(name)
        elif Path(key).name != key or not (ROOT / "src/main/webapp/assets/covers" / key).is_file():
            raise ValueError(f"项目缺少内置封面：{key}")
    return names


def digest(path):
    if path.is_symlink() or not path.is_file():
        raise ValueError(f"缺少文件或文件类型错误：{path}")
    return hashlib.sha256(path.read_bytes()).hexdigest()


def backup(destination):
    if destination.exists():
        raise ValueError("备份目录已存在，请换一个新目录，以免覆盖以前的备份。")
    _, covers = settings()
    destination.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(dir=destination.parent) as tmp:
        folder = Path(tmp)
        (folder / "covers").mkdir()
        sql = dump()
        (folder / SQL_FILE).write_bytes(sql)
        images = {}
        for name in uploads():
            source = covers / name
            images[name] = digest(source)
            shutil.copyfile(source, folder / "covers" / name)
        # 小型菜谱库可以直接比较两次有序导出，防止换图时备份出错。
        if sql != dump():
            raise ValueError("备份过程中数据库发生变化，请暂停后台编辑后重试。")
        manifest = {"sql": digest(folder / SQL_FILE), "covers": images}
        (folder / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
        verify(folder)
        folder.rename(destination)
    print(f"已备份 SQL 和 {len(images)} 张上传图至 {destination}")


def verify(folder):
    manifest = json.loads((folder / "manifest.json").read_text(encoding="utf-8"))
    if digest(folder / SQL_FILE) != manifest["sql"]:
        raise ValueError("数据库 SQL 校验失败。")
    images = manifest["covers"]
    if not isinstance(images, dict) or not (folder / "covers").is_dir():
        raise ValueError("备份缺少封面清单或图片目录。")
    for name, expected in images.items():
        if not UPLOAD.fullmatch(name) or digest(folder / "covers" / name) != expected:
            raise ValueError(f"封面校验失败：{name}")
    return manifest


def restore(folder):
    manifest = verify(folder)
    volume, covers = settings()
    if output(*COMPOSE, "ps", "-aq").strip() or volume in output(
            "docker", "volume", "ls", "--format", "{{.Name}}").decode().splitlines():
        raise ValueError("目标已有容器或数据库卷，请在全新的 Compose 项目中恢复。")
    if covers.exists() and any(covers.iterdir()):
        raise ValueError("目标封面目录已有文件，请换一个空目录。")

    # 先确认镜像能够构建。构建失败时不创建数据库卷，修复后可直接重试。
    subprocess.run([*COMPOSE, "build", "web"], cwd=ROOT, check=True)
    # 仅在本次建库时屏蔽样例 SQL。启动正常服务后，不再依赖备份路径。
    subprocess.run([*COMPOSE, "-f", "compose.yaml", "-f", "compose.restore.yaml",
                    "up", "-d", "--wait", "db"], cwd=ROOT, check=True)
    if database("mysql -NB", b"SHOW TABLES;").strip():
        raise ValueError("目标库已有表，已停止导入。")
    database("mysql --binary-mode --default-character-set=utf8mb4", (folder / SQL_FILE).read_bytes())
    if set(uploads()) != set(manifest["covers"]):
        raise ValueError("数据库引用的封面与备份清单不一致。")
    if hashlib.sha256(dump()).hexdigest() != manifest["sql"]:
        raise ValueError("恢复后重新导出的 SQL 与备份不一致，请检查 MySQL 版本和数据。")
    covers.mkdir(parents=True, exist_ok=True)
    for name, expected in manifest["covers"].items():
        with (covers / name).open("xb") as target:
            target.write((folder / "covers" / name).read_bytes())
        if digest(covers / name) != expected:
            raise ValueError(f"恢复后封面校验失败：{name}")
    print("数据库和封面已校验，正在启动网站。", flush=True)
    subprocess.run([*COMPOSE, "up", "-d", "--no-build", "--wait"], cwd=ROOT, check=True)
    print(f"已恢复并核对 SQL 和 {len(manifest['covers'])} 张上传图，服务已启动。")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=("backup", "verify", "restore"))
    parser.add_argument("directory", type=Path, help="备份目录")
    args = parser.parse_args()
    try:
        if args.action == "backup":
            backup(args.directory)
        elif args.action == "restore":
            restore(args.directory)
        else:
            checked = verify(args.directory)
            print(f"SQL 和 {len(checked['covers'])} 张上传图校验通过。")
    except (OSError, ValueError, KeyError, subprocess.CalledProcessError) as error:
        sys.exit(f"操作未完成：{error}")
