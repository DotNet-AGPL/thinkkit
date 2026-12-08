#!/bin/bash
# ===========================================
# ThinkKit - Java 后端 + Vue 前端 打包
#   1) 构建前端（可跳过）      -> vue-app/dist
#   2) 构建 Java 后端         -> java-service/target
#   3) 复制前端产物            -> java-service/target/wwwroot/static
#   4) 整理发布目录            -> deploy_out_java
#
# 用法：
#   ./build-java-vue.sh                构建前端 + 后端
#   ./build-java-vue.sh --no-vue       跳过前端构建（复用已有 dist）
# ===========================================

set -e

ROOT="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$ROOT/vue-app"
DIST="$APP_DIR/dist"
SERVICE_DIR="$ROOT/java-service"
DEPLOY_DIR="$ROOT/deploy_out_java"
JAR="$SERVICE_DIR/target/thinkkit-1.0.0.jar"
STATIC_SRC="$SERVICE_DIR/target/wwwroot/static"

DO_VUE=1
if [ "${1:-}" = "--no-vue" ]; then DO_VUE=0; fi

echo "====================================="
echo "ThinkKit - Java + Vue Build"
echo "====================================="

command -v java >/dev/null 2>&1 || { echo "  [ERROR] java not found (JDK 21+ required)"; exit 1; }
JAVA_MAJOR=$(java -version 2>&1 | awk -F'"' '/version/ {print $2}' | cut -d. -f1)
if [ -z "$JAVA_MAJOR" ] || [ "$JAVA_MAJOR" -lt 21 ] 2>/dev/null; then
  echo "  [ERROR] JDK 21+ required, found: ${JAVA_MAJOR:-unknown}"
  exit 1
fi
command -v mvn >/dev/null 2>&1 || { echo "  [ERROR] mvn not found"; exit 1; }
if [ "$DO_VUE" = "1" ]; then
  command -v npm >/dev/null 2>&1 || { echo "  [ERROR] npm not found"; exit 1; }
fi

# ---------- [1/4] 前端 ----------
if [ "$DO_VUE" = "1" ]; then
  echo "[1/4] Building frontend..."
  if [ ! -d "$APP_DIR/node_modules" ]; then
    echo "  [INFO] node_modules missing, running npm install..."
    (cd "$APP_DIR" && npm install)
  fi
  (cd "$APP_DIR" && npm run build)
else
  echo "[1/4] Frontend build skipped (--no-vue)"
fi

[ -f "$DIST/index.html" ] || { echo "  [ERROR] frontend dist not found: $DIST"; exit 1; }

# ---------- [2/4] 后端 ----------
echo "[2/4] Building backend..."
(cd "$SERVICE_DIR" && mvn package -Dmaven.test.skip=true)

[ -f "$JAR" ] || { echo "  [ERROR] jar not found: $JAR"; exit 1; }

# ---------- [3/4] 静态资源 ----------
echo "[3/4] Copying static resources..."
rm -rf "$STATIC_SRC"
mkdir -p "$STATIC_SRC"
cp -r "$DIST"/* "$STATIC_SRC"/

# ---------- [4/4] 发布目录 ----------
echo "[4/4] Organizing deploy dir..."
rm -rf "$DEPLOY_DIR"
mkdir -p "$DEPLOY_DIR"
cp -f "$JAR" "$DEPLOY_DIR/"
mkdir -p "$DEPLOY_DIR/wwwroot/static"
cp -r "$STATIC_SRC"/* "$DEPLOY_DIR/wwwroot/static/"

echo "====================================="
echo "Java build complete: $DEPLOY_DIR"
echo "  - thinkkit-1.0.0.jar"
echo "  - wwwroot/static/"
echo "---------------------------------------------------------------"
echo "Run:"
echo "  cd deploy_out_java"
echo "  java -jar thinkkit-1.0.0.jar --spring.profiles.active=dev"
echo "  Prod: export APP_SQLITE_PATH / JWT_SECRET before running java (NOT -D after -jar)"
echo "  URL:  http://<host>:8080/static/"
echo "====================================="
