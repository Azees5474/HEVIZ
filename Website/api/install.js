import { pipeline, json } from "./_kv.js";

export const config = { runtime: "edge" };

export default async function handler(request) {
  if (!["POST", "DELETE"].includes(request.method)) return json({ error: "method_not_allowed" }, 405);
  try {
    const body = await request.json();
    const installation = String(body.installation || "");
    if (!/^[a-f0-9]{64}$/.test(installation)) return json({ error: "invalid_installation" }, 400);
    if (request.method === "DELETE") {
      await pipeline([
        ["SREM", "vybe:installations", installation],
        ["ZREM", "vybe:active", installation],
        ["DEL", `vybe:install:${installation}`],
      ]);
      return json({ ok: true });
    }
    const now = Date.now();
    await pipeline([
      ["SADD", "vybe:installations", installation],
      ["ZADD", "vybe:active", now, installation],
      ["HSETNX", `vybe:install:${installation}`, "firstSeen", now],
      [
        "HSET", `vybe:install:${installation}`,
        "lastSeen", now,
        "version", String(body.version || "unknown").slice(0, 32),
        "versionCode", String(body.versionCode || "unknown").slice(0, 16),
        "sdk", String(body.sdk || "unknown").slice(0, 8),
        "abi", String(body.abi || "unknown").slice(0, 32),
      ],
    ]);
    return json({ ok: true });
  } catch (error) {
    return json({ error: "counter_unavailable", detail: error.message }, 503);
  }
}
