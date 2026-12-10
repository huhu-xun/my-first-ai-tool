# 蛋蛋 Cloudflare Worker

Worker 名称：`dandan-ai`  
预期地址：`https://dandan-ai.akayichun.workers.dev`

## API
- `GET /health`：健康检查，不返回任何密钥。
- `POST /v1/chat`：需要 `Authorization: Bearer <APP_ACCESS_CODE>`；支持文本和受限大小的 JPG/PNG/WebP 图片理解。
- `POST /v1/document`：支持 PDF、DOC/DOCX、PPT/PPTX、XLS/XLSX、ODT/ODS/ODP、TXT、CSV、Markdown、HTML、JSON，单个文件限制 8 MB。文件会上传到 Gemini Files API，官方文档说明上传文件保存 48 小时。
- `POST /v1/search`：同样需要访问码；只有显式设置 `ALLOW_PAID_SEARCH=true` 才启用联网搜索并返回引用来源。
- 文本请求：`{"message":"你好","history":"可选的近期对话文本" }`
- 图片请求可额外传入 `image: {"data":"base64","mimeType":"image/jpeg"}`。
- JSON 响应：`{"reply":"...","model":"gemini-3.8-flash"}`

## Secrets / Variables
在 Cloudflare Worker 的 Settings → Variables and Secrets 中配置：
- `GEMINI_API_KEY`：Google AI Studio API Key（Secret）
- `APP_ACCESS_CODE`：独立访问码（Secret，建议至少 24 个随机字符）
- `ALLOW_PAID_SEARCH`：普通变量，默认不设置（等同关闭）。只有在用户明确同意可能产生费用的联网搜索后，才可设为文本 `true`。

不要把任何 Secret 写入 Android 源码或 APK。

## 部署注意
本文件尚未自动部署到 Cloudflare。部署前应先确认现有 Worker 当前版本及回滚点，再将 `src/index.js` 发布。此 Worker 只调用固定的 Gemini 模型，不做自动模型回退；遇到额度/速率限制时返回错误，不尝试其他模型或服务。`/v1/search` 使用 Google Search grounding，必须显式设置 `ALLOW_PAID_SEARCH=true` 才会调用；默认关闭以防止未经同意的潜在费用。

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

不要把 Token 发到聊天中。部署工作流尚未运行；当前 Worker 线上代码尚未被检查或替换。现有 `GEMINI_API_KEY` 和 `APP_ACCESS_CODE` 需要继续保留在 Cloudflare Secrets 中。


## 当前模型与免费/付费边界（核对日期：2026-12-10）
- 固定模型：`gemini-3.8-flash`。Google 官方价格表当前列出的 Free Tier 标准输入/输出 token 价格为免费。
- Google Search grounding 在 Free Tier 不可用；付费层级目前列有每月 5,000 次免费搜索请求，超过后按每 1,000 次 14 美元计费。由于免费层级不可用，本项目默认关闭 `/v1/search`，必须明确同意潜在付费后才可设置 `ALLOW_PAID_SEARCH=true`。
- 图片生成模型当前不在本项目中启用；相关图像生成价格和免费层级需单独核对并取得用户同意。
- 应用和 Worker 不会自动切换付费模型或服务。但 Google 项目的计费层级由 Google 账户控制；代码无法识别该项目是否已绑定付费结算。严格零付费使用时，必须确保项目仍在 Free Tier，且不启用付费结算。
