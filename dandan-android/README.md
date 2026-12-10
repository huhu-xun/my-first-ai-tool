# 蛋蛋 Android

第一阶段：Android 原生 Java 界面骨架，适配 Android 6.0+，目标设备为 vivo S9e / Android 13。

## 当前状态
- 五个主导航页面：首页、聊天、发现、工作台、我的
- 奶油白与淡紫色视觉基调
- 临时绘制的吉祥物占位图（尚未替换为用户确认的官方 3D 主形象）
- 聊天输入仅为本地界面演示，尚未连接 AI 后端
- 未实现长期记忆、语音、联网搜索、通知和生物识别锁

## 构建
在此目录执行：
`gradle :app:assembleDebug`

APK：`app/build/outputs/apk/debug/app-debug.apk`

后续接入 Cloudflare Worker 前，必须先核验 Worker API 协议与密钥保护，不在 APK 中放置 Gemini API Key。
