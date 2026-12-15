#!/bin/sh
set -eu

cd "$(dirname "$0")/.."
: "${JAVA_HOME:?请设置 JAVA_HOME，使其指向 JDK 17}"
: "${CATALINA_HOME:?请设置 CATALINA_HOME，使其指向 Tomcat 11 安装目录}"
war=${1:-target/fridge-menu.war}
if [ ! -f "$war" ]; then
    printf '找不到 %s，请先运行 mvn package。\n' "$war" >&2
    exit 1
fi
if [ -f .env ]; then
    # 优先使用启动命令传入的配置，缺少的值从本地文件读取。
    local_db_password=${DB_PASSWORD:-}
    local_db_port=${DB_PORT:-}
    local_admin_username=${ADMIN_USERNAME:-}
    local_admin_password=${ADMIN_PASSWORD:-}
    local_cover_dir=${COVER_DIR:-}
    . ./.env
    DB_PASSWORD=${local_db_password:-${DB_PASSWORD:-}}
    DB_PORT=${local_db_port:-${DB_PORT:-3307}}
    ADMIN_USERNAME=${local_admin_username:-${ADMIN_USERNAME:-admin}}
    ADMIN_PASSWORD=${local_admin_password:-${ADMIN_PASSWORD:-}}
    COVER_DIR=${local_cover_dir:-${COVER_DIR:-}}
fi
: "${DB_PASSWORD:?请在 .env 中设置 DB_PASSWORD}"
export DB_PASSWORD
export ADMIN_USERNAME ADMIN_PASSWORD
export COVER_DIR="${COVER_DIR:-$PWD/var/covers}"
mkdir -p "$COVER_DIR"
export COVER_DIR="$(cd "$COVER_DIR" && pwd)"
export DB_USER="${DB_USER:-fridge_app}"
export JDBC_URL="${JDBC_URL:-jdbc:mysql://127.0.0.1:${DB_PORT:-3307}/fridge_menu?connectTimeout=3000&socketTimeout=5000}"
export CATALINA_BASE="$PWD/target/tomcat-local"

if [ ! -f "$CATALINA_BASE/conf/server.xml" ]; then
    "$CATALINA_HOME/bin/makebase.sh" "$CATALINA_BASE"
    # makebase 预建的空 ROOT 会挡住同名 WAR 的首次解包。
    rmdir "$CATALINA_BASE/webapps/ROOT"
    # 仅调整这个调试实例：HTTP 绑定本机，前台实例由 Ctrl+C 关闭。
    sed -e 's/<Server port="8005"/<Server port="-1"/' \
        -e 's/<Connector port="8080"/<Connector address="127.0.0.1" port="8080"/' \
        "$CATALINA_HOME/conf/server.xml" > "$CATALINA_BASE/conf/server.xml"
fi
cp "$war" "$CATALINA_BASE/webapps/ROOT.war"
exec "$CATALINA_HOME/bin/catalina.sh" run
