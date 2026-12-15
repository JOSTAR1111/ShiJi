# 拾记 · 随身背诵 V1.0

这是一个个人离线背诵工具的 Android Studio 工程，含完整 HTML/JS 界面、Android WebView 容器、文件选择和保存、系统复习通知。无需账号、服务器、网络接口、付费服务。

## 注意：本压缩包是源码工程，不是 APK
本次生成环境未安装 Android SDK，未能编译、签名或在安卓真机测试。已提供单文件 HTML 离线版供立即试用。源码需编译生成安装包后使用；下列 Android 原生能力属于工程中的实现，尚未在真机验收。

## Android Studio 编译安装
1. 在电脑安装 Android Studio。解压此工程，打开包含 settings.gradle 的 ShiJi 目录。
2. 使用 JDK 17，安装 Android SDK Platform 35 和 Build Tools 35。首次 Gradle 同步需要联网下载 Android Gradle Plugin 8.7.3 等依赖。
3. 如 Android Studio 提示没有 Gradle wrapper，可使用已安装的 Gradle 8.9，或在工程根目录运行 `gradle wrapper --gradle-version 8.9`，然后 `gradlew.bat assembleDebug`（Windows）或 `./gradlew assembleDebug`（macOS/Linux）。
4. 也可在 Android Studio 选择 Build > Build App Bundle(s) / APK(s) > Build APK(s)（菜单名可能随版本略有不同）。
5. 安装文件位于 `app/build/outputs/apk/debug/app-debug.apk`。传到安卓手机后，根据系统提示允许文件管理器安装此来源的应用。
6. 安卓 8.0 及以上。Android 13+ 需要授予通知权限。进入设置，保存提醒设置，再点击测试通知。
7. 调试 APK 适合自己使用；长期更新请保留同一签名密钥，否则可能需要卸载重装。卸载前请导出 JSON 备份。

## GitHub Actions 可选构建
工程附带 `.github/workflows/build.yml`。如你有自己的 GitHub 仓库，可以将工程根目录全部文件（包括隐藏的 .github）提交到仓库，再在 Actions 中手动运行 Build ShiJi Android APK。成功后下载运行页面的 ShiJi-Android-debug artifact，解压得到 app-debug.apk。
这是可选途径；本次未创建或连接任何 GitHub 仓库，也未运行云端构建。注意不同 CI 运行生成的调试签名可能不同，升级前应备份。
不要将你的私人背诵材料或数据备份提交到公开仓库。

## 日常用法
- 「材料」→ 添加：粘贴原文、输入标题和分类，选择按段落、按句子或整篇背诵；可导入 UTF-8 TXT / MD。
- 「今日」→ 开始今日复习：首字提示、可调挖空、默背、默写及文字差异核对；查看原文后按实际情况评分。
- 默认间隔（分钟）：5、30、720、1440、2880、5760、10080、21600、43200。参考间隔重复思想的自定义规则，不是 FSRS；忘记回到第一档，困难退一步，记得前进一级，熟练前进两级，最后一档继续巩固。提前练习记录表现但不改变到期时间。
- 「计划」：查看到期时间，导出未来任务到日历（ICS 快照）。原生安卓工程提供到期通知与每日通知，依赖系统授权、系统闹钟和省电策略；不是精确到分钟的保证，强行停止应用后可能不会提醒。
- 「设置」：调整间隔、提醒、导出/恢复 JSON 备份。保留原文，不自动改写。默写比对不是 AI 语义评估；长篇请分段。可以使用手机输入法的语音转文字录入口述内容。
- WorkBuddy：可导出含原文及到期时间的任务 JSON，并复制内置定时任务提示词。需你主动交给 WorkBuddy。它不直接连接 MCP，不会自动同步复习结果；要定期更新快照。不要导出不宜分享的敏感资料。
- 单文件 HTML 版可在支持本地 HTML 和本地存储的安卓浏览器中打开。部分手机文件管理器只展示预览，需要使用支持脚本的浏览器；浏览器关闭时不能运行后台通知。建议用 ICS、系统闹钟或 WorkBuddy 固定提醒。浏览器本地存储因文件 URI、浏览器和系统策略而异，重要资料请及时导出 JSON。
