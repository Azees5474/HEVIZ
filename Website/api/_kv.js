export async function command(...args) {
  const [result] = await pipeline([args]);
  return result;
}

// Commands run in order in one HTTP request. A pipeline is not a transaction.
export async function pipeline(commands) {
  const url = process.env.KV_REST_API_URL || process.env.UPSTASH_REDIS_REST_URL;
  const token = process.env.KV_REST_API_TOKEN || process.env.UPSTASH_REDIS_REST_TOKEN;
  if (!url || !token) throw new Error("Install counter storage is not configured");
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 5000);
  try {
    const response = await fetch(`${url}/pipeline`, {
      method: "POST",
      headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
      body: JSON.stringify(commands),
      signal: controller.signal,
    });
    if (!response.ok) throw new Error(`Storage request failed (${response.status})`);
    const entries = await response.json();
    if (!Array.isArray(entries) || entries.length !== commands.length ||
        entries.some(entry => !entry || entry.error || !("result" in entry))) {
      throw new Error("Storage pipeline failed");
    }
    return entries.map(entry => entry.result);
  } finally {
    clearTimeout(timer);
  }
}

export function json(response, status = 200) {
  return new Response(JSON.stringify(response), {
    status,
    headers: { "content-type": "application/json; charset=utf-8", "cache-control": "no-store" },
  });
}
