# 冰箱里有什么

冰箱里有鸡蛋和番茄，今晚能做什么菜？勾选手头的食材，首页就会列出现在能做的菜，以及只差一种食材的菜。

例如，选中鸡蛋和番茄后，番茄炒蛋会出现在“现在能做”里，番茄鸡蛋面会提示“还差挂面”。再勾选挂面，番茄鸡蛋面也会进入“现在能做”。

## 实现思路

菜谱、食材和它们之间的对应关系保存在 MySQL 中。开发库自带 12 道家常菜和 20 种食材。首页可按名称或分类筛选食材，浏览器保存勾选结果。清空冰箱后可从三道样例菜重新选择。

Java 接口比较必需食材与已选食材，返回 `ready` 和 `almost` 两组，同组按用时、菜谱 ID 排序。以鸡蛋和番茄为例，可访问 [本机匹配接口](http://127.0.0.1:8081/api/matches?ingredientId=1&ingredientId=2)。`almost` 中每道菜的 `missingIngredient` 给出缺少的食材。

打开[菜谱图册](http://127.0.0.1:8081/recipes)可以浏览全部菜谱，也可以按菜名和菜品分类组合查找。点开菜谱可看成菜图、用时、每种食材的参考用量和分步做法。详情沿用首页保存的冰箱食材，逐项标出已有和缺少的食材。从详情返回图册时会保留查找条件。

在菜谱详情里可以逐项加入缺料，也可以一次加入全部缺料。[购物清单](http://127.0.0.1:8081/shopping-list)按食材去重。例如番茄鸡蛋面和清汤鸡蛋面都缺挂面，加入一次后，另一道菜会显示“已在清单”。点击“移除”只从清单删去该项，点击“已买到”会同时放进冰箱。首页手动勾选已有食材时，对应的待买项也会移出清单。

冰箱和清单在同一浏览器的同一站点下共享。浏览器用一次 `localStorage` 写入保存两组食材 ID，刷新后可以继续使用。旧版已勾选的食材会自动保留。

从导航栏进入[后台管理](http://127.0.0.1:8081/admin)，管理员可以按名称搜索、新增、编辑和删除菜谱与食材。菜谱里每行填写一步做法，至少选择一种食材并写明用量。菜谱和配料一起保存，游客刷新后就能看到新的匹配结果。删除食材前可以查看哪些菜谱用到了它，点击菜名即可修改配料。

## 启动开发环境

打开首页即可选菜。[运行状态页](http://127.0.0.1:8081/status)展示 MySQL 实际返回的数据库名称和 UTC 查询时间。

### Docker Compose 演示

在项目根目录运行。首次启动前根据 `.env.example` 填写本地配置，或在 macOS、Linux 上用以下命令生成数据库密码和管理员密码。

```sh
(set -C; umask 077; {
  printf 'DB_PASSWORD='; openssl rand -hex 24
  printf 'ADMIN_USERNAME=admin\nADMIN_PASSWORD='; openssl rand -hex 24
} > .env)
```

已有 `.env` 时保留原数据库密码，补上缺少的 `ADMIN_USERNAME` 和 `ADMIN_PASSWORD`。启动时只在管理员表为空且已配置密码时创建第一个账号，用户名默认为 `admin`。数据库保存加盐后的密码哈希，修改环境变量并重启不会重设已有账号。未配置初始密码时，前台仍可正常使用。登录后连续 30 分钟无操作需重新登录。

```sh
docker compose up -d --build --wait
docker compose ps
```

打开 [Compose 首页](http://127.0.0.1:8081/)。数据库为 `fridge_menu`，应用用户为 `fridge_app`，MySQL 在本机端口 `3307` 提供调试连接。用 `WEB_PORT` 和 `DB_PORT` 可以更换本机端口。停止服务可运行 `docker compose down`，数据库保存在命名卷中，上传的图片保存在本机目录。首次初始化后请保留对应的本地密码。

### 上传和更换菜谱封面

在[菜谱管理](http://127.0.0.1:8081/admin/recipes)中新增或编辑菜谱，选择一张 JPEG 或 PNG，查看预览后点击「保存菜谱」。每张图片最多 5 MB，分辨率上限为 5000 万像素。取消选择会恢复原预览。只修改文字或配料时，已有封面保持不变。保存失败时，重新选择图片再提交。

服务端实际解码图片，按识别出的格式生成随机文件名。数据库的 `recipe.cover_key` 保存 `uploads/文件名`。成功换图或删除菜谱后，服务端检查旧图是否仍有菜谱引用，再清理闲置的上传文件。内置样例图随 WAR 保留。

Compose 和本机调试脚本默认共用项目下的 `var/covers/`，目录由启动程序创建，已加入 Git 忽略规则。需要更换位置时，在 `.env` 中把 `COVER_DIR` 设为本机可写的绝对路径，将已有图片移到该目录后重启。Compose 把它挂载到容器的 `/var/lib/fridge-menu/covers`。备份和恢复时请配套保存 MySQL 数据和该目录中的图片，保留原文件名。

### 备份数据库和封面

保持 Compose 服务运行，暂停后台编辑，在项目根目录执行以下命令。需要 Python 3、Docker Compose 和本机可读的上传目录。每次使用一个新目录。

```sh
python3 scripts/data.py backup backups/menu
python3 scripts/data.py verify backups/menu
```

将整个 `backups/menu/` 复制到安全位置，包含四张表的建表和数据脚本 `database.sql`、所有菜谱正在使用的上传图 `covers/`，以及记录 SHA-256 的 `manifest.json`。内置图随源码分发。SQL 含管理员密码哈希，请妥善保管。另行保留原管理员的登录信息。冰箱和购物清单保存在访客自己的浏览器，换站点后需要重新勾选。

### 在新环境恢复

1. 准备相同版本的项目源码和整份可信备份。在新项目根目录按上面的命令创建独立的 `.env`，数据库密码可重新生成。先不要启动服务。若在同一台电脑上并行演练，在新目录的 `.env` 末尾追加以下配置，确保项目名与端口尚未占用，图片使用新目录下默认的 `var/covers/`。

   ```dotenv
   COMPOSE_PROJECT_NAME=fridge-menu-restored
   DB_PORT=13308
   WEB_PORT=18082
   ```

2. 将备份放到新目录的 `backups/menu/`，在新项目根目录执行以下命令。

   ```sh
   python3 scripts/data.py verify backups/menu
   python3 scripts/data.py restore backups/menu
   docker compose ps
   ```

   脚本会拒绝已有容器、已有数据库卷或非空图片目录。它先构建 Web 镜像，再通过 `compose.restore.yaml` 跳过样例初始化。导入 SQL 后，脚本核对封面引用、重新导出的 SQL 和图片摘要，再启动网站。

   如果镜像构建失败，处理报错后可以直接重试。若已看到「数据库和封面已校验」但网站没有启动，请检查端口和容器日志，解决后执行 `docker compose up -d --build --wait` 即可。若在导入或校验期间中断，请保留原备份，排查原因后换一个新的项目名和空图片目录重试。

3. 按上述并行配置打开[恢复实例状态页](http://127.0.0.1:18082/status)，检查两个容器均健康。用**备份时的管理员账号和密码**登录，在图册和详情核对修改过的做法、用量和封面。新 `.env` 中的初始管理员设置只在管理员表为空时生效。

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

用标准样例启动后，运行 `python3 -B -m unittest discover -s tests` 可核对匹配分组与缺料名称、图册组合筛选、详情返回链接和无效菜谱提示。备份测试只使用临时目录，覆盖缺图、SQL 损坏、备份期间数据变化及目标已有数据的情况。

浏览器回归测试使用 Node.js、Playwright 和本机 Chrome。以下测试只读访问样例站点，在桌面和模拟手机上从空冰箱实际点选鸡蛋和番茄，验证两道菜共用挂面、买齐后刷新、图册筛选和详情内容。可设置 `FRIDGE_MENU_URL` 指定其他实例，设置 `SCREENSHOT_DIR=target/screenshots` 保存关键页面。

```sh
npm install --prefix target/browser-tests --no-save playwright
NODE_PATH=target/browser-tests/node_modules node --test tests/test_shopping.cjs tests/test_journey.cjs
```

后台测试使用 Node.js 22 或更高版本、上述浏览器依赖和已配置的管理员账号。测试会新增并清理临时食材、菜谱和封面，验证登录权限、配料更新、错误文件、换图和删除。请在独立测试实例上运行，将地址换成对应端口。

```sh
FRIDGE_MENU_URL=http://127.0.0.1:18081 NODE_PATH=target/browser-tests/node_modules \
  node --env-file=.env --test tests/test_admin.cjs
```

### 本机 Tomcat 调试

安装 JDK 17、Maven 和 Tomcat 11。以下是 macOS Homebrew 环境的启动命令，其他平台可将两个环境变量指向自己的安装目录。Compose 演示和本机调试共用同一个 MySQL，本机脚本从 `.env` 读取 `DB_PORT`，默认为 3307。

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
export PATH="$JAVA_HOME/bin:$PATH"
export CATALINA_HOME="$(brew --prefix tomcat)/libexec"
docker compose up -d --wait db
mvn package
sh scripts/run-local.sh
```

打开 [本机 Tomcat 首页](http://127.0.0.1:8080/)。调试实例位于 `target/tomcat-local`，按 Ctrl+C 停止。脚本默认部署 `target/fridge-menu.war`，也可传入已有的 WAR 路径。在 IDEA 中可把 Maven 项目的 JDK 和运行用的 JRE 设为 17。
