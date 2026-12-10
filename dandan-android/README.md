# 蛋蛋 Android

Android 原生 Java 工程，适配 Android 6.0+，首要真机目标 vivo S9e / Android 13。

## 当前实现
- 五个主导航页面：首页、聊天、发现、工作台、我的
- 奶油白与淡紫色视觉基调
- 设备本地聊天记录持久化（当前为单会话基础实现）
- 聊天请求通过 HTTPS 调用 Cloudflare Worker，不在 APK 中放置 Gemini API Key
- Worker 访问码使用 Android Keystore AES-GCM 加密后存储
- 失败时显示错误，不自动切换模型或服务

## 尚未完成
官方 3D 角色资产、多会话管理、记忆管理、联网搜索、文件解析、图片理解/生成、语音连续对话、日历提醒、后台主动通知、生物识别锁、备份恢复及完整隐私控制仍在开发中。请勿把当前工程视为最终交付。

## 构建
`gradle :app:assembleDebug`

APK：`app/build/outputs/apk/debug/app-debug.apk`
