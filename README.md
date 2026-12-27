# 家务消消乐 V1.0 · Android 工程包

离线优先、多家庭可配置的 **《家务消消乐 V1.0 · 暖心家庭消除协作》（曾用名：家务消消乐）** 原生 Android WebView + Gradle 工程（兼容 Capacitor），支持推送到 GitHub 后通过 **GitHub Actions** 自动编译并发布 APK Release。

## 基础信息
- **应用名称**：家务消消乐
- **包名**：`com.familychore.app`
- **版本**：`1.0.0`（`versionCode 1000`）
- **SDK**：`minSdk 24` / `targetSdk 34` / `compileSdk 34`
- **核心能力**：完全离线 WebView（零外部 CDN）、`domStorageEnabled` / `databaseEnabled`、`adjustResize` 软键盘适配、深浅色状态栏自动协调、返回键回退与双击退出、`<input type="file">` 导入 JSON 快照/完整备份、`AndroidBridge` + `FileProvider` 系统分享导出 JSON/CSV。

## 方式一：推送到 GitHub 使用 Actions 自动编译（推荐）

> 提醒：`.github/` 是隐藏目录，请务必确保使用 `git add -f .github` 或完整 `git add .`，不要遗漏 `.github/workflows/build-release-apk.yml`。

```bash
git init
git add .
git add -f .github
git commit -m "feat: 初始化家务消消乐 V0.3 Android 工程"
git branch -M main
git remote add origin https://github.com/<你的用户名>/<仓库名>.git
git push -u origin main
```

### 手动触发构建（产出 Debug APK）
1. 打开仓库的 **Actions** 页签。
2. 选择 **Build and Release 家务消消乐 V1.0 APK**。
3. 点击 **Run workflow**，等待绿灯完成后在任务详情底部的 **Artifacts** 下载 `family-chore-android-v1.0.0`（含 `family-chore-v1.0.0-debug.apk` 与 `SHA256SUMS.txt`）。

### 打标签自动发版（创建 GitHub Release）
```bash
git tag v1.0.0
git push origin v1.0.0
```
工作流将自动编译 APK、生成校验文件，并创建 **GitHub Release** 附上 `.apk` 和 `SHA256SUMS.txt`。

### 可选：配置 Release 正式签名 Secrets
若未配置签名 Secrets，工作流会自动跳过 Release 签名并稳定产出可直接安装的 Debug APK；如需正式签名 `family-chore-v1.0.0-release.apk`，请在仓库 **Settings → Secrets and variables → Actions** 添加以下 4 项：
- `KEYSTORE_BASE64`：`base64 -w 0 release.keystore` 的输出内容
- `KEYSTORE_PASSWORD`：Keystore 密码
- `KEY_ALIAS`：签名密钥别名
- `KEY_PASSWORD`：密钥密码

## 方式二：本地构建
若本机已安装 **JDK 17**、**Android SDK 34** 与 **Gradle 8.7+**，可直接运行：
```bash
bash build_apk.sh debug
```
输出文件位于 `dist/family-chore-v1.0.0-debug.apk` 与 `dist/SHA256SUMS.txt`。

## 目录说明
- `www/`：PWA 离线入口（含 `index.html`、`manifest.json`、`sw.js` 与 `192/512` 图标）
- `android/app/src/main/assets/www/`：同步内嵌到 APK 的离线前端资源
- `android/app/src/main/java/com/familychore/app/MainActivity.java`：WebView、文件选择与导出分享桥接
- `package.json` / `capacitor.config.json`：预留 Capacitor 扩展配置
- `.github/workflows/build-release-apk.yml`：云端编译与自动发版工作流
