# 冰箱里有什么

冰箱里有鸡蛋和番茄，今晚能做什么菜？勾选手头的食材，首页就会列出现在能做的菜，以及只差一种食材的菜。

例如，选中鸡蛋和番茄后，番茄炒蛋会出现在“现在能做”里，番茄鸡蛋面会提示“还差挂面”。再勾选挂面，番茄鸡蛋面也会进入“现在能做”。

## 实现思路

菜谱、食材和它们之间的对应关系保存在 MySQL 中。开发库自带 12 道家常菜和 20 种食材。首页可按名称或分类筛选食材，浏览器保存勾选结果。清空冰箱后可从三道样例菜重新选择。

Java 接口比较必需食材与已选食材，返回 `ready` 和 `almost` 两组，同组按用时、菜谱 ID 排序。以鸡蛋和番茄为例，可访问 [本机匹配接口](http://127.0.0.1:8081/api/matches?ingredientId=1&ingredientId=2)。`almost` 中每道菜的 `missingIngredient` 给出缺少的食材。

## 启动开发环境

打开首页即可选菜。[运行状态页](http://127.0.0.1:8081/status)展示 MySQL 实际返回的数据库名称和 UTC 查询时间。

### Docker Compose 演示

在项目根目录运行。首次启动前创建本地配置文件，已有配置时沿用原文件。以下命令适用于 macOS 或 Linux，生成的数据库密码仅保存在当前项目的 `.env`。也可以根据 `.env.example` 手动填写密码。

```sh
(set -C; umask 077; { printf 'DB_PASSWORD='; openssl rand -hex 24; } > .env)
```

```sh
docker compose up -d --build --wait
docker compose ps
```

打开 [Compose 首页](http://127.0.0.1:8081/)。数据库为 `fridge_menu`，应用用户为 `fridge_app`，MySQL 在本机端口 `3307` 提供调试连接。停止服务可运行 `docker compose down`，数据保存在命名卷中。首次初始化后请保留对应的本地密码。

### 初始化和核对菜谱数据

首次启动空数据卷时，MySQL 按文件名顺序执行 [建表 SQL](db/init/01-schema.sql) 和 [样例 SQL](db/init/02-sample-data.sql)。已有数据卷的开发环境可在项目根目录手动执行下面的命令，保留现有数据卷。建表脚本只创建缺失的表；三张菜谱业务表均为空时，样例脚本才写入整批数据。样例不包含管理员账户。

```sh
cat db/init/01-schema.sql db/init/02-sample-data.sql | docker compose exec -T db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --default-character-set=utf8mb4 -u "$MYSQL_USER" "$MYSQL_DATABASE"'
```

每道菜包含预计用时、按顺序保存的步骤、必需食材及参考用量。[菜谱封面](src/main/webapp/assets/covers/)可随应用离线使用，每张成菜图的文件名对应 `recipe.cover_key`，`pantry.jpg` 是默认封面。

用[样例核对 SQL](db/check-samples.sql)列出每道菜还缺几种食材，以及它们的名称：

```sh
docker compose exec -T db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --default-character-set=utf8mb4 -t -u "$MYSQL_USER" "$MYSQL_DATABASE"' < db/check-samples.sql
```

只有鸡蛋和番茄时，番茄炒蛋缺料为 0，番茄鸡蛋面只缺挂面，青椒土豆丝缺青椒和土豆。油、盐和水按常备调料处理。

用标准样例启动后，可运行 `python3 tests/test_matches.py` 核对匹配接口的缺料名称、排序和参数处理。

### 本机 Tomcat 调试

安装 JDK 17、Maven 和 Tomcat 11。以下是 macOS Homebrew 环境的启动命令，其他平台可将两个环境变量指向自己的安装目录。Compose 演示和本机调试共用同一个 MySQL。

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export PATH="$JAVA_HOME/bin:$PATH"
export CATALINA_HOME="$(brew --prefix tomcat)/libexec"
docker compose up -d --wait db
mvn package
sh scripts/run-local.sh
```

打开 [本机 Tomcat 首页](http://127.0.0.1:8080/)。调试实例位于 `target/tomcat-local`，按 Ctrl+C 停止。脚本默认部署 `target/fridge-menu.war`，也可传入已有的 WAR 路径。在 IDEA 中可把 Maven 项目的 JDK 和运行用的 JRE 设为 17。
