#!/usr/bin/env bash
set -euo pipefail

MODE="${1:-debug}"
ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"

echo "[1/3] 同步 www/ 离线资源到 android/app/src/main/assets/www/ ..."
rm -rf "${ROOT_DIR}/android/app/src/main/assets/www"
mkdir -p "${ROOT_DIR}/android/app/src/main/assets/www"
cp -r "${ROOT_DIR}/www/"* "${ROOT_DIR}/android/app/src/main/assets/www/"

if ! command -v gradle >/dev/null 2>&1; then
  echo "错误：未检测到 gradle 命令。请先安装 Gradle 8.7+ 与 Android SDK，或推送至 GitHub 使用 Actions 云端自动编译。"
  exit 1
fi

cd "${ROOT_DIR}/android"
if [ "${MODE}" = "release" ]; then
  echo "[2/3] 构建 Release APK ..."
  gradle assembleRelease --no-daemon
  OUT_APK="app/build/outputs/apk/release/app-release.apk"
else
  echo "[2/3] 构建 Debug APK ..."
  gradle assembleDebug --no-daemon
  OUT_APK="app/build/outputs/apk/debug/app-debug.apk"
fi

mkdir -p "${ROOT_DIR}/dist"
if [ -f "${OUT_APK}" ]; then
  DEST_NAME="family-chore-match-v1.0.0-${MODE}.apk"
  cp "${OUT_APK}" "${ROOT_DIR}/dist/${DEST_NAME}"
  (cd "${ROOT_DIR}/dist" && sha256sum "${DEST_NAME}" > SHA256SUMS.txt)
  echo "[3/3] 完成：${ROOT_DIR}/dist/${DEST_NAME}"
else
  echo "未找到预期 APK 输出：${OUT_APK}"
  exit 1
fi
