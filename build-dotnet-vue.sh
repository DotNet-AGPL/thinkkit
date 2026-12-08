#!/bin/bash
# ===========================================
# ThinkKit - .NET 后端 + Vue 前端 打包
#   1) 构建前端（可跳过）      -> vue-app/dist
#   2) dotnet publish         -> deploy_out_dotnet/WebApi
#   3) 前端产物复制            -> WebApi/wwwroot/static
#   4) 保留已有上传目录        -> WebApi/wwwroot/files
#
# 用法：
#   ./build-dotnet-vue.sh                  构建前端 + 发布（默认 win-x64）
#   ./build-dotnet-vue.sh --no-vue         跳过前端构建
#   ./build-dotnet-vue.sh --rid linux-x64  指定运行时
# ===========================================

set -e

ROOT="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$ROOT/vue-app"
DIST="$APP_DIR/dist"
SERVER_PROJ="$ROOT/dotnet-service/src/Presentation/WebApi/WebApi.csproj"
OUT="$ROOT/deploy_out_dotnet"
SERVER_OUT="$OUT/WebApi"
WWW_STATIC="$SERVER_OUT/wwwroot/static"
WWW_FILES="$SERVER_OUT/wwwroot/files"
FILES_BACKUP="$ROOT/.dotnet_files_backup"

DO_VUE=1
RID="win-x64"
shift_count=0
for arg in "$@"; do
  case "$arg" in
    --no-vue) DO_VUE=0 ;;
    --rid) ;;
    linux-x64|win-x64|osx-x64|osx-arm64|linux-arm64) RID="$arg" ;;
  esac
done

echo "====================================="
echo "ThinkKit - .NET + Vue Build"
echo "====================================="

command -v dotnet >/dev/null 2>&1 || { echo "  [ERROR] dotnet not found"; exit 1; }
if [ "$DO_VUE" = "1" ]; then
  command -v npm >/dev/null 2>&1 || { echo "  [ERROR] npm not found"; exit 1; }
fi
[ -f "$SERVER_PROJ" ] || { echo "  [ERROR] WebApi project not found: $SERVER_PROJ"; exit 1; }

# ---------- [1/5] 清理（保留上传目录） ----------
echo "[1/5] Cleaning output dir..."
rm -rf "$FILES_BACKUP"
if [ -d "$WWW_FILES" ]; then
  mv "$WWW_FILES" "$FILES_BACKUP"
  echo "  [INFO] backed up uploads: wwwroot/files"
fi
rm -rf "$OUT"
mkdir -p "$OUT"

# ---------- [2/5] 前端 ----------
if [ "$DO_VUE" = "1" ]; then
  echo "[2/5] Building frontend..."
  if [ ! -d "$APP_DIR/node_modules" ]; then
    echo "  [INFO] node_modules missing, running npm install..."
    (cd "$APP_DIR" && npm install)
  fi
  (cd "$APP_DIR" && npm run build)
else
  echo "[2/5] Frontend build skipped (--no-vue)"
fi

[ -f "$DIST/index.html" ] || { echo "  [ERROR] frontend dist not found: $DIST"; exit 1; }

# ---------- [3/5] 发布 ----------
echo "[3/5] Publishing WebApi ($RID)..."
dotnet publish "$SERVER_PROJ" -c Release -r "$RID" --self-contained true \
  -p:PublishSingleFile=false -p:PublishTrimmed=false -o "$SERVER_OUT" --nologo

# ---------- [4/5] 前端产物 ----------
echo "[4/5] Copying frontend into wwwroot/static..."
rm -rf "$WWW_STATIC"
mkdir -p "$WWW_STATIC"
cp -r "$DIST"/* "$WWW_STATIC"/

if [ -d "$FILES_BACKUP" ]; then
  mv "$FILES_BACKUP" "$WWW_FILES"
  echo "  [INFO] restored uploads: wwwroot/files"
else
  mkdir -p "$WWW_FILES"
fi

# ---------- [5/5] 校验 ----------
echo "[5/5] Verifying..."
check() { [ -e "$1" ] && echo "  [OK] $2" || { echo "  [ERROR] $2 missing - $1"; exit 1; }; }
check "$SERVER_OUT/appsettings.json" "WebApi/appsettings.json"
check "$WWW_STATIC/index.html" "WebApi/wwwroot/static/index.html"

echo "====================================="
echo ".NET build complete: $OUT"
echo "  - WebApi/"
echo "  - WebApi/wwwroot/static/"
echo "---------------------------------------------------------------"
echo "Run:"
echo "  ./deploy_out_dotnet/WebApi/WebApi --urls http://0.0.0.0:5000"
echo "====================================="
