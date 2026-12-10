import test from "node:test";
import assert from "node:assert/strict";
import worker from "../src/index.js";

test("health endpoint exposes service status but no secrets", async () => {
  const response = await worker.fetch(new Request("https://unit.test/health"), {});
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.ok, true);
  assert.equal(body.service, "dandan-ai");
  assert.equal(body.paidFallback, false);
  assert.equal("apiKey" in body, false);
});

test("unknown route is rejected", async () => {
  const response = await worker.fetch(new Request("https://unit.test/unknown"), {});
  assert.equal(response.status, 404);
});

test("chat endpoint rejects missing server secrets", async () => {
  const request = new Request("https://unit.test/v1/chat", {
    method: "POST",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ message: "hello" })
  });
  const response = await worker.fetch(request, {});
  assert.equal(response.status, 503);
});

test("chat endpoint rejects invalid access code before calling Gemini", async () => {
  const request = new Request("https://unit.test/v1/chat", {
    method: "POST",
    headers: {
      "content-type": "application/json",
      "authorization": "Bearer wrong-code"
    },
    body: JSON.stringify({ message: "hello" })
  });
  const response = await worker.fetch(request, {
    GEMINI_API_KEY: "test-key",
    APP_ACCESS_CODE: "this-is-a-long-test-access-code"
  });
  assert.equal(response.status, 401);
});

test("search is disabled unless explicit server-side opt-in is set", async () => {
  const request = new Request("https://unit.test/v1/search", {
    method: "POST",
    headers: {
      "content-type": "application/json",
      "authorization": "Bearer this-is-a-long-test-access-code"
    },
    body: JSON.stringify({ message: "latest news" })
  });
  const response = await worker.fetch(request, {
    GEMINI_API_KEY: "test-key",
    APP_ACCESS_CODE: "this-is-a-long-test-access-code"
  });
  assert.equal(response.status, 403);
});

test("chat endpoint rejects unsupported inline image mime types", async () => {
  const request = new Request("https://unit.test/v1/chat", {
    method: "POST",
    headers: {
      "content-type": "application/json",
      "authorization": "Bearer this-is-a-long-test-access-code"
    },
    body: JSON.stringify({
      message: "What is this?",
      image: { data: "ZmFrZQ==", mimeType: "application/x-msdownload" }
    })
  });
  const response = await worker.fetch(request, {
    GEMINI_API_KEY: "test-key",
    APP_ACCESS_CODE: "this-is-a-long-test-access-code"
  });
  assert.equal(response.status, 400);
});

test("document endpoint rejects unsupported file types before upload", async () => {
  const request = new Request("https://unit.test/v1/document", {
    method: "POST",
    headers: {
      "content-type": "application/json",
      "authorization": "Bearer this-is-a-long-test-access-code"
    },
    body: JSON.stringify({
      message: "Analyze this file",
      document: { data: "ZmFrZQ==", mimeType: "application/x-unknown", displayName: "bad.bin" }
    })
  });
  const response = await worker.fetch(request, {
    GEMINI_API_KEY: "test-key",
    APP_ACCESS_CODE: "this-is-a-long-test-access-code"
  });
  assert.equal(response.status, 400);
});

test("chat endpoint rejects JSON null bodies cleanly", async () => {
  const request = new Request("https://unit.test/v1/chat", {
    method: "POST",
    headers: {
      "content-type": "application/json",
      "authorization": "Bearer this-is-a-long-test-access-code"
    },
    body: "null"
  });
  const response = await worker.fetch(request, {
    GEMINI_API_KEY: "test-key",
    APP_ACCESS_CODE: "this-is-a-long-test-access-code"
  });
  assert.equal(response.status, 400);
});

test("chat endpoint sends one fixed model and returns model text", async () => {
  const originalFetch = globalThis.fetch;
  let sent = null;
  globalThis.fetch = async (url, options) => {
    sent = { url: String(url), body: JSON.parse(options.body) };
    return new Response(JSON.stringify({
      steps: [{ type: "model_output", content: [{ type: "text", text: "你好，我是蛋蛋。" }] }]
    }), { status: 200, headers: { "content-type": "application/json" } });
  };
  try {
    const request = new Request("https://unit.test/v1/chat", {
      method: "POST",
      headers: {
        "content-type": "application/json",
        "authorization": "Bearer this-is-a-long-test-access-code"
      },
      body: JSON.stringify({ message: "你好" })
    });
    const response = await worker.fetch(request, {
      GEMINI_API_KEY: "test-key",
      APP_ACCESS_CODE: "this-is-a-long-test-access-code"
    });
    const body = await response.json();
    assert.equal(response.status, 200);
    assert.equal(body.reply, "你好，我是蛋蛋。");
    assert.equal(sent.body.model, "gemini-3.8-flash");
    assert.equal(sent.body.store, false);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("search endpoint only calls Google Search after explicit opt-in", async () => {
  const originalFetch = globalThis.fetch;
  let sent = null;
  globalThis.fetch = async (url, options) => {
    sent = JSON.parse(options.body);
    return new Response(JSON.stringify({
      steps: [{ type: "model_output", content: [{
        type: "text", text: "搜索结果摘要",
        annotations: [{ type: "url_citation", title: "官方资料", url: "https://example.com/source" }]
      }] }]
    }), { status: 200, headers: { "content-type": "application/json" } });
  };
  try {
    const request = new Request("https://unit.test/v1/search", {
      method: "POST",
      headers: {
        "content-type": "application/json",
        "authorization": "Bearer this-is-a-long-test-access-code"
      },
      body: JSON.stringify({ message: "查找资料" })
    });
    const response = await worker.fetch(request, {
      GEMINI_API_KEY: "test-key",
      APP_ACCESS_CODE: "this-is-a-long-test-access-code",
      ALLOW_PAID_SEARCH: "true"
    });
    const body = await response.json();
    assert.equal(response.status, 200);
    assert.equal(sent.tools[0].type, "google_search");
    assert.equal(body.citations[0].url, "https://example.com/source");
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("document endpoint uploads the file then requests document analysis", async () => {
  const originalFetch = globalThis.fetch;
  const calls = [];
  globalThis.fetch = async (url, options = {}) => {
    const target = String(url);
    calls.push({ url: target, options });
    if (target.includes("/upload/v1beta/files")) {
      return new Response("", { status: 200, headers: { "x-goog-upload-url": "https://upload.test/session" } });
    }
    if (target === "https://upload.test/session") {
      return new Response(JSON.stringify({
        file: {
          name: "files/test-file",
          uri: "https://generativelanguage.googleapis.com/v1beta/files/test-file",
          mimeType: "application/pdf",
          state: "ACTIVE"
        }
      }), { status: 200, headers: { "content-type": "application/json" } });
    }
    if (target.endsWith("/v1beta/interactions")) {
      const body = JSON.parse(options.body);
      assert.equal(body.input[1].type, "document");
      assert.equal(body.input[1].mime_type, "application/pdf");
      return new Response(JSON.stringify({
        steps: [{ type: "model_output", content: [{ type: "text", text: "文档摘要" }] }]
      }), { status: 200, headers: { "content-type": "application/json" } });
    }
    throw new Error("Unexpected fetch target: " + target);
  };
  try {
    const request = new Request("https://unit.test/v1/document", {
      method: "POST",
      headers: {
        "content-type": "application/json",
        "authorization": "Bearer this-is-a-long-test-access-code"
      },
      body: JSON.stringify({
        message: "总结文件",
        document: { displayName: "sample.pdf", mimeType: "application/pdf", data: "cGRm" }
      })
    });
    const response = await worker.fetch(request, {
      GEMINI_API_KEY: "test-key",
      APP_ACCESS_CODE: "this-is-a-long-test-access-code"
    });
    const body = await response.json();
    assert.equal(response.status, 200);
    assert.equal(body.reply, "文档摘要");
    assert.equal(calls.length, 3);
  } finally {
    globalThis.fetch = originalFetch;
  }
});
