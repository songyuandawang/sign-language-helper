# 手语助手 · Android 工程（WebView 壳 + H5 内核）

## 这个工程是什么
一个三页的端侧手语助手 App：
- **欢迎页**：居中标题「手语助手」+ 两个入口按钮
- **实时翻译**：摄像头取流 → MediaPipe Hands 取 21 个手部关键点 → 归一化特征 → KNN 分类 → 拼句 → TTS 朗读
- **手语学习**：输入句子 → 最长匹配分词 → 逐个词给出手型/位置/动作要点，支持连续演示与收藏

界面与识别逻辑全部在 `app/src/main/assets/index.html`（单文件，离线可用），Android 这层只做三件事：加载页面、转发摄像头权限、提供原生朗读。

## 目录结构
```
android/
├─ settings.gradle.kts
├─ build.gradle.kts
├─ app/
│  ├─ build.gradle.kts
│  ├─ proguard-rules.pro
│  └─ src/main/
│     ├─ AndroidManifest.xml
│     ├─ assets/index.html          ← 界面 + 识别 + 词库都在这里
│     └─ java/com/example/signhelper/MainActivity.kt
```

## 出 APK 的步骤（Android Studio）
1. Android Studio → Open → 选中 `android` 这个目录（不是它的父目录）
2. 等 Gradle Sync 完成（首次会下载 AGP 8.5.2 与依赖，需要联网）
3. 手机开「开发者选项 → USB 调试」，插上数据线，工具栏选中设备，点 ▶ Run
4. 出安装包：`Build → Build Bundle(s)/APK(s) → Build APK(s)`
5. 产物在 `app/build/outputs/apk/debug/app-debug.apk`，可直接安装提交

## 关键点（报告第五章可直接用）
1. **为什么用 WebViewAssetLoader**
   直接把页面当 `file://` 加载时，部分机型不把 `file://` 视为安全上下文，`getUserMedia` 直接失败。用 AssetLoader 把 assets 映射到 `https://appassets.androidplatform.net/`，页面即处于安全上下文，摄像头和 localStorage 都正常。
2. **摄像头授权链路**
   `getUserMedia` → `WebChromeClient.onPermissionRequest` → 检查/申请 `CAMERA` 运行时权限 → `request.grant(...)`。少了最后一步 grant，H5 永远拿不到画面。
3. **朗读为什么不用 speechSynthesis**
   Android WebView 不实现 Web Speech API，必须走原生 `TextToSpeech`，通过 `addJavascriptInterface(..., "AndroidTTS")` 暴露 `AndroidTTS.speak(text)`，H5 里优先调它，浏览器环境自动回退。
4. **识别模型**
   MediaPipe Hands（轻量版，modelComplexity=0），模型与 wasm 从 jsDelivr 拉取，首次运行需联网。

## 想做成完全离线（答辩断网演示）
把 `hands.js` 依赖的以下文件下载到 `assets/mediapipe/`：
```
hands.js
hands_solution_packed_assets_loader.js
hands_solution_simd_wasm_bin.js
hands_solution_simd_wasm_bin.wasm
hands_solution_packed_assets.data
```
然后改 `index.html` 两处：
```html
<script src="mediapipe/hands.js"></script>
```
```js
locateFile: f => 'mediapipe/' + f
```
并把 `loadUrl` 不变即可。这样 APK 里带模型，断网也能跑。

## 演示流程建议（3 分钟）
1. 打开 App，停在欢迎页讲三页结构 → 点「实时翻译」
2. 授权摄像头 → 展开「样本采集」，选「你好」，重复采集 3~5 组；再选「谢谢」同样采集
3. 做「你好」手势 → 顶部出现词与置信度 → 底部拼出句子 → 点朗读
4. 返回首页 → 「手语学习」→ 输入「你好，我需要帮助」→ 生成 → 点「连续演示」
