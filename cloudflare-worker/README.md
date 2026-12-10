# 蛋蛋 Cloudflare Worker

Worker 名称：`dandan-ai`  
预期地址：`https://dandan-ai.akayichun.workers.dev`

## API
- `GET /health`：健康检查，不返回任何密钥。
- `POST /v1/chat`：需要 `Authorization: Bearer <APP_ACCESS_CODE>`；支持文本和受限大小的 JPG/PNG/WebP 图片理解。
- `POST /v1/document`：支持 PDF、TXT、CSV、Markdown、HTML、JSON，单个文件限制 8 MB。Office/OpenDocument 暂未开放，待完成格式转换和真实 API 验证后再启用。文件会上传到 Gemini Files API，官方文档说明上传文件保存 48 小时。
- `POST /v1/search`：同样需要访问码；通过 Tavily Researcher 免费层级检索网页并返回来源。没有配置 `TAVILY_API_KEY` 时端点关闭。
- 文本请求：`{"message":"你好","history":"可选的近期对话文本" }`
- 图片请求可额外传入 `image: {"data":"base64","mimeType":"image/jpeg"}`。
- JSON 响应：`{"reply":"...","model":"gemini-3.8-flash"}`

## Secrets / Variables
在 Cloudflare Worker 的 Settings → Variables and Secrets 中配置：
- `GEMINI_API_KEY`：Google AI Studio API Key（Secret）
- `APP_ACCESS_CODE`：独立访问码（Secret，建议至少 24 个随机字符）
- `TAVILY_API_KEY`：Tavily 免费搜索 API Key（Secret）；免费层级每月 1,000 API credits，无需信用卡。额度用完后请求停止，不自动升级或切换付费服务。

不要把任何 Secret 写入 Android 源码或 APK。

## 部署注意
本文件尚未自动部署到 Cloudflare。部署前应先确认现有 Worker 当前版本及回滚点，再将 `src/index.js` 发布。此 Worker 只调用固定的 Gemini 模型，不做自动模型回退；遇到额度/速率限制时返回错误，不尝试其他模型或服务。`/v1/search` 使用 Tavily 的 basic search 免费额度，不调用 Google Search grounding；如果免费额度耗尽，服务会返回额度错误，不自动升级或切换付费服务。

## 费用边界
代码不主动选择其他模型，但 Google API 项目的计费状态仍由 Google AI Studio / Google Cloud 项目决定。若要求严格避免付费，需确保该 API 项目没有启用付费结算，并检查 AI Studio 的免费层级与配额；单靠客户端或 Worker 代码无法判断账户是否会对请求收费。


## 通过 GitHub Actions 部署（尚未执行）
仓库已准备 `.github/workflows/deploy-dandan-worker.yml`，只允许手动触发。要启用它：
1. 在 Cloudflare 为现有 `dandan-ai` Worker 创建一个最小权限 API Token，权限为该 Worker 的 **Editor**（只部署现有 Worker，不需要创建/删除权限）。
2. 在 Cloudflare Workers & Pages 概览复制 Account ID。
3. 在 GitHub 仓库 Settings → Secrets and variables → Actions 中添加：
   - `CLOUDFLARE_API_TOKEN`
   - `CLOUDFLARE_ACCOUNT_ID`
4. 在 Actions 页面手动运行 “Deploy Dandan Worker”。

不要把 Token 发到聊天中。部署工作流尚未运行；当前 Worker 线上代码尚未被检查或替换。现有 `GEMINI_API_KEY`、`APP_ACCESS_CODE` 和 `TAVILY_API_KEY` 需要继续保留在 Cloudflare Secrets 中。


## 当前模型与免费/付费边界（核对日期：2026-12-10）
- 固定模型：`gemini-3.8-flash`。Google 官方价格表当前列出的 Free Tier 标准输入/输出 token 价格为免费。
- 联网搜索改用 Tavily Researcher 免费层级：每月 1,000 API credits、无需信用卡；额度用完后停止，用户必须手动升级才会继续。项目不使用 Google Search grounding，也不自动升级。
- 图片生成模型当前不在本项目中启用；相关图像生成价格和免费层级需单独核对并取得用户同意。
- 应用和 Worker 不会自动切换付费模型或服务。但 Google 项目的计费层级由 Google 账户控制；代码无法识别该项目是否已绑定付费结算。严格零付费使用时，必须确保项目仍在 Free Tier，且不启用付费结算。


## Tavily 免费搜索配置
在 Tavily 官网注册 Researcher 免费账户（无需信用卡），创建 API Key 后，将其作为 Cloudflare Worker Secret `TAVILY_API_KEY` 添加。不要把 Key 发到聊天中。免费层级额度耗尽时，搜索会停止，Worker 不会自动切换到付费搜索。
