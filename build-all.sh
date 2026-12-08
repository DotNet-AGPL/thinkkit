#!/bin/bash
# ===========================================
# ThinkKit - 全量打包（Java + .NET，前端只构建一次）
#   1) 构建前端一次   -> vue-app/dist
#   2) Java 打包      -> deploy_out_java
#   3) .NET 打包      -> deploy_out_dotnet
#   4) 汇总镜像       -> deploy_out_all/java, deploy_out_all/dotnet
#
# 用法：
#   ./build-all.sh              前端 + 两套后端
#   ./build-all.sh --no-vue     跳过前端构建（复用已有 dist）
# ===========================================

set -e

ROOT="$(cd "$(dirname "$0")" && pwd)"
APP_DIR="$ROOT/vue-app"
DIST="$APP_DIR/dist"
OUT_ALL="$ROOT/deploy_out_all"
JAVA_OUT="$ROOT/deploy_out_java"
DOTNET_OUT="$ROOT/deploy_out_dotnet"
FILES_BACKUP="$ROOT/.deploy_all_files_backup"
DOTNET_RID="win-x64"

DO_VUE=1
for arg in "$@"; do
  case "$arg" in
    --no-vue) DO_VUE=0 ;;
    --rid) ;;
    linux-x64|win-x64|osx-x64|osx-arm64|linux-arm64) DOTNET_RID="$arg" ;;
  esac
done

echo "====================================="
echo "ThinkKit - Full Build (Java + .NET)"
echo "====================================="

command -v java >/dev/null 2>&1 || { echo "  [ERROR] java not found (JDK 21+ required)"; exit 1; }
JAVA_MAJOR=$(java -version 2>&1 | awk -F'"' '/version/ {print $2}' | cut -d. -f1)
if [ -z "$JAVA_MAJOR" ] || [ "$JAVA_MAJOR" -lt 21 ] 2>/dev/null; then
  echo "  [ERROR] JDK 21+ required, found: ${JAVA_MAJOR:-unknown}"
  exit 1
fi
command -v npm >/dev/null 2>&1 || { echo "  [ERROR] npm not found"; exit 1; }
command -v mvn >/dev/null 2>&1 || { echo "  [ERROR] mvn not found"; exit 1; }
command -v dotnet >/dev/null 2>&1 || { echo "  [ERROR] dotnet not found"; exit 1; }

# ---------- [1/5] 前端（只做一次） ----------
if [ "$DO_VUE" = "1" ]; then
  echo "[1/5] Building frontend..."
  if [ ! -d "$APP_DIR/node_modules" ]; then
    echo "  [INFO] node_modules missing, running npm install..."
    (cd "$APP_DIR" && npm install)
  fi
  (cd "$APP_DIR" && npm run build)
else
  echo "[1/5] Frontend build skipped (--no-vue)"
fi

[ -f "$DIST/index.html" ] || { echo "  [ERROR] frontend dist not found: $DIST"; exit 1; }

# ---------- [2/5] Java ----------
echo "[2/5] Building Java..."
"$ROOT/build-java-vue.sh" --no-vue

# ---------- [3/5] .NET ----------
echo "[3/5] Building .NET..."
"$ROOT/build-dotnet-vue.sh" --no-vue --rid "$DOTNET_RID"

# ---------- [4/5] 汇总目录 ----------
echo "[4/5] Mirroring to deploy_out_all..."
rm -rf "$FILES_BACKUP"
if [ -d "$OUT_ALL/dotnet/WebApi/wwwroot/files" ]; then
  mv "$OUT_ALL/dotnet/WebApi/wwwroot/files" "$FILES_BACKUP"
  echo "  [INFO] backed up uploads: deploy_out_all/dotnet/WebApi/wwwroot/files"
fi
rm -rf "$OUT_ALL"
mkdir -p "$OUT_ALL/java" "$OUT_ALL/dotnet"
cp -r "$JAVA_OUT"/* "$OUT_ALL/java"/
cp -r "$DOTNET_OUT"/* "$OUT_ALL/dotnet"/

if [ -d "$FILES_BACKUP" ]; then
  mv "$FILES_BACKUP" "$OUT_ALL/dotnet/WebApi/wwwroot/files"
  echo "  [INFO] restored uploads: deploy_out_all/dotnet/WebApi/wwwroot/files"
fi

# ---------- [5/5] 校验 ----------
echo "[5/5] Verifying..."
check() { [ -e "$1" ] && echo "  [OK] $2" || { echo "  [ERROR] $2 missing - $1"; exit 1; }; }
check "$OUT_ALL/java/thinkkit-1.0.0.jar" "deploy_out_all/java/thinkkit-1.0.0.jar"
check "$OUT_ALL/java/wwwroot/static/index.html" "deploy_out_all/java/wwwroot/static/index.html"
check "$OUT_ALL/dotnet/WebApi/wwwroot/static/index.html" "deploy_out_all/dotnet/WebApi/wwwroot/static/index.html"

echo "====================================="
echo "Full build complete: $OUT_ALL"
echo "  - java/         (jar + wwwroot/static)"
echo "  - dotnet/WebApi (wwwroot/static)"
echo "---------------------------------------------------------------"
echo "Run:"
echo "  Java : cd deploy_out_all/java && java -jar thinkkit-1.0.0.jar --spring.profiles.active=dev"
echo "  .NET : ./deploy_out_all/dotnet/WebApi/WebApi --urls http://0.0.0.0:5000"
echo "====================================="
