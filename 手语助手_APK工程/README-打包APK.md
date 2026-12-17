# 手语助手 · 出 APK 的三种走法

> 目标：拿到能装到手机上的 `app-debug.apk`。按你手上有电脑 / 没电脑选一条走。

---

## 路线 1：有电脑，用 Android Studio（最稳，约 10 分钟）

1. 下载安装 Android Studio（免费），首次打开会自动装 SDK
2. `File → Open`，选中本目录下的 **android** 文件夹（不是它的上一层）
3. 右上角出现 Sync 提示就点 `Sync Now`，等依赖下载完（首次约 3~5 分钟，要联网）
4. 菜单 `Build → Build Bundle(s)/APK(s) → Build APK(s)`
5. 右下角弹窗点 `locate`，APK 在：
   `android/app/build/outputs/apk/debug/app-debug.apk`

装到手机：数据线拷过去，或用微信传给自己 → 手机上点开 → 允许「安装未知来源应用」→ 安装。

> debug 版已经用 Android 默认调试证书签名，课程设计提交完全够用，不需要自己做 keystore。

---

## 路线 2：没有电脑，用 GitHub Actions 云端打包（手机就能操作）

仓库里已经带好工作流 `.github/workflows/build-apk.yml`，推上去就能云端出包。

1. 手机浏览器打开 github.com，注册/登录，`New repository` 建一个空仓库（Private 也可以）
2. 用 `Add file → Upload files` 把本目录的 **android 文件夹** 和 **.github 文件夹** 一起上传
   - 手机上传文件夹容易漏，建议在电脑上传；实在只有手机，就用 GitHub 网页逐个建文件（麻烦）
3. 进仓库 `Actions` 标签 → 左侧 `Build APK` → 右侧 `Run workflow` → 绿色按钮
4. 等 3~5 分钟，绿色对勾出现后点进去，页面底部 `Artifacts` 下载 `sign-helper-debug-apk.zip`
5. 解压得到 `app-debug.apk`，装到手机

> GitHub 免费额度对课程设计足够，打包在云端跑，本地不用装任何东西。

---

## 路线 3：完全不想打包，先当网页用（临时演示）

手机浏览器打开已发布的预览链接 → 分享菜单 → 「添加到主屏幕」，会生成一个图标，点开即用，摄像头也能调。
缺点：不是真正的 APK，断网打不开；答辩要求提交安装包时还是要走路线 1 或 2。

---

## 常见问题

**Q：明明有手机，为什么不能直接在手机上编译？**
A：Android 编译依赖 JDK + Android SDK + Gradle，手机上装不全；可行路径是「电脑编译」或「云端编译」（路线 2）。

**Q：报 `SDK location not found`**
A：没装 SDK 或没配置。Android Studio 里 `Tools → SDK Manager` 装 Android 14 (API 34) 即可；命令行编译需在 `android/local.properties` 写 `sdk.dir=你的SDK路径`。

**Q：报 `Unsupported class file major version`**
A：JDK 版本不对，项目要求 JDK 17。

**Q：安装时提示「应用未安装 / 解析包错误」**
A：手机系统低于 Android 7.0（本项目 minSdk 24），或下载过程文件损坏，重新传一次。

**Q：能出正式签名包吗？**
A：`Build → Generate Signed Bundle / APK`，新建 keystore，选 release，产物更小、可长期升级。课程设计非必需。
