# 蛋蛋 Cloudflare Worker

Worker 名称：`dandan-ai`  
预期地址：`https://dandan-ai.akayichun.workers.dev`

## API
- `GET /health`：健康检查，返回服务商和固定模型，不返回密钥。
- `POST /v1/chat`：Cloudflare Workers AI 文字聊天。
- `POST /v1/search`：Tavily basic 搜索 + Workers AI 整理答案，返回来源。
- `POST /v1/document`：当前支持 TXT、CSV、Markdown、HTML、JSON 文本文件；PDF 和二进制文档正在适配。
- 图片理解尚未迁移；发送图片会明确返回 415，不会假装分析成功。

## AI 服务
固定模型：`@cf/zai-org/glm-4.7-flash`。Wrangler 配置使用 `wrangler-ai.toml`，其中绑定 `AI`。不需要 Gemini API Key，不自动切换模型，不启用付费回退。

Cloudflare Workers AI 当前免费计划包含每日共享 10,000 Neurons；达到免费额度后免费计划请求会停止。Workers Paid 超出免费额度的费用按 Cloudflare 当前价格计算。请在 Cloudflare Dashboard 监控用量；免费额度不是无限量保证。

## Secrets
仅联网搜索需要 `TAVILY_API_KEY`。旧的 `GEMINI_API_KEY` 不再被 Worker 代码使用；确认迁移稳定后可手动删除。部署不会自动删除任何 Secret。

## 部署
GitHub Actions 使用 `CLOUDFLARE_API_TOKEN` 和 `CLOUDFLARE_ACCOUNT_ID`，部署配置指向 `cloudflare-worker/wrangler-ai.toml`。部署后先检查 `/health`，再执行真实聊天请求。Android 仍使用原有 Worker URL 和接口路径。
