import { pipeline, json } from "./_kv.js";

export const config = { runtime: "edge" };

export default async function handler() {
  try {
    const [total, active] = await pipeline([
      ["SCARD", "vybe:installations"],
      ["ZCOUNT", "vybe:active", Date.now() - 30 * 86400000, "+inf"],
    ]);
    return json({ totalUniqueInstallations: Number(total) || 0, active30Days: Number(active) || 0 });
  } catch (error) {
    return json({ error: "counter_unavailable", detail: error.message }, 503);
  }
}
