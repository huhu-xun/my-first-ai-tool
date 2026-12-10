import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

const ai = { async run(model, input) { return { response: "你好，我是蛋蛋。", usage: { tokens: 12 } }; } };
const post = (path, body) => new Request("https://unit.test" + path, {
  method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(body)
});

test("health endpoint identifies Cloudflare Workers AI without exposing secrets", async () => {
  const response = await worker.fetch(new Request("https://unit.test/health"), {});
  const body = await response.json();
  assert.equal(response.status, 200);
  assert.equal(body.ok, true);
  assert.equal(body.provider, "cloudflare-workers-ai");
  assert.equal(body.model, "@cf/zai-org/glm-4.7-flash");
  assert.equal(body.paidFallback, false);
  assert.equal("apiKey" in body, false);
});

test("unknown route is rejected", async () => {
  assert.equal((await worker.fetch(new Request("https://unit.test/unknown"), {})).status, 404);
});

test("chat reports missing AI binding clearly", async () => {
  const response = await worker.fetch(post("/v1/chat", { message: "hello" }), {});
  assert.equal(response.status, 503);
  assert.match((await response.json()).error, /AI/);
});

test("chat calls the fixed Cloudflare model and returns text", async () => {
  let called;
  const env = { AI: { async run(model, input) { called = { model, input }; return { response: "你好，我是蛋蛋。" }; } } };
  const response = await worker.fetch(post("/v1/chat", { message: "你好", history: "之前聊过" }), env);
  const body = await response.json();
  assert.equal(response.status, 200);
  assert.equal(body.reply, "你好，我是蛋蛋。");
  assert.equal(called.model, "@cf/zai-org/glm-4.7-flash");
  assert.match(called.input.messages[0].content, /之前聊过/);
  assert.equal(body.provider, "cloudflare-workers-ai");
});

test("chat parses the OpenAI-compatible choices message content shape", async () => {
  const env = { AI: { async run() { return { choices: [{ message: { role: "assistant", content: "聊天连接正常。" } }] }; } } };
  const response = await worker.fetch(post("/v1/chat", { message: "请只回复：聊天连接正常。" }), env);
  const body = await response.json();
  assert.equal(response.status, 200);
  assert.equal(body.reply, "聊天连接正常。");
});

test("search uses Tavily and passes search context to Cloudflare AI", async () => {
  const originalFetch = globalThis.fetch;
  let aiPrompt = "";
  globalThis.fetch = async (url) => {
    assert.equal(String(url), "https://api.tavily.com/search");
    return new Response(JSON.stringify({ results: [{ title: "Official source", url: "https://example.com/source", published_date: "2026-12-10", content: "A factual summary." }] }), { status: 200 });
  };
  try {
    const env = { TAVILY_API_KEY: "test", AI: { async run(model, input) { aiPrompt = input.messages[0].content; return { response: "搜索结果摘要 [1]" }; } } };
    const response = await worker.fetch(post("/v1/search", { message: "查找资料" }), env);
    const body = await response.json();
    assert.equal(response.status, 200);
    assert.match(aiPrompt, /A factual summary/);
    assert.equal(body.citations[0].url, "https://example.com/source");
  } finally { globalThis.fetch = originalFetch; }
});

test("search stops if Tavily is not configured", async () => {
  const response = await worker.fetch(post("/v1/search", { message: "latest news" }), { AI: ai });
  assert.equal(response.status, 503);
});

test("plain-text document is passed into the model context", async () => {
  let prompt = "";
  const env = { AI: { async run(model, input) { prompt = input.messages[0].content; return { response: "文档摘要" }; } } };
  const response = await worker.fetch(post("/v1/document", {
    message: "总结文件", document: { displayName: "notes.txt", mimeType: "text/plain", data: btoa("hello document") }
  }), env);
  assert.equal(response.status, 200);
  assert.match(prompt, /hello document/);
});

test("PDF document is rejected with a clear compatibility message", async () => {
  const response = await worker.fetch(post("/v1/document", {
    message: "总结文件", document: { displayName: "file.pdf", mimeType: "application/pdf", data: "cGRm" }
  }), { AI: ai });
  assert.equal(response.status, 415);
});

test("image understanding is rejected explicitly instead of silently dropping the image", async () => {
  const response = await worker.fetch(post("/v1/chat", {
    message: "看图", image: { data: "ZmFrZQ==", mimeType: "image/png" }
  }), { AI: ai });
  assert.equal(response.status, 415);
});

test("model errors are returned safely without any provider credentials", async () => {
  const env = { AI: { async run() { throw new Error("capacity temporarily unavailable"); } } };
  const response = await worker.fetch(post("/v1/chat", { message: "hello" }), env);
  const body = await response.json();
  assert.equal(response.status, 502);
  assert.equal(body.provider, "cloudflare-workers-ai");
  assert.match(body.providerMessage, /capacity/);
  assert.equal("apiKey" in body, false);
});

test("invalid JSON null body is rejected", async () => {
  const response = await worker.fetch(new Request("https://unit.test/v1/chat", { method: "POST", body: "null" }), { AI: ai });
  assert.equal(response.status, 400);
});
