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
