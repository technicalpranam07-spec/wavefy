// Wavefy backend — legal, keyless music search aggregator.
// Sources: Audius (full tracks, Creative Commons / independent) and
//          Deezer (30-second legal previews of the commercial catalog).
// No copyrighted audio is hosted or ripped here; we only return the
// stream/preview URLs that each source officially exposes.

import express from "express";
import cors from "cors";

const app = express();
app.use(cors());
app.use(express.json());

const PORT = process.env.PORT || 8080;
const APP_NAME = "Wavefy";

// ---- Audius: discover a healthy discovery node (cached) ----
let audiusHost = null;
let audiusHostAt = 0;

async function getAudiusHost() {
  if (audiusHost && Date.now() - audiusHostAt < 10 * 60 * 1000) return audiusHost;
  const res = await fetch("https://api.audius.co", { headers: { accept: "application/json" } });
  const json = await res.json();
  const hosts = json?.data || [];
  if (!hosts.length) throw new Error("no audius host");
  audiusHost = hosts[0];
  audiusHostAt = Date.now();
  return audiusHost;
}

async function searchAudius(q, limit) {
  try {
    const host = await getAudiusHost();
    const url = `${host}/v1/tracks/search?query=${encodeURIComponent(q)}&app_name=${APP_NAME}&limit=${limit}`;
    const res = await fetch(url, { headers: { accept: "application/json" } });
    if (!res.ok) return [];
    const json = await res.json();
    const data = json?.data || [];
    return data.map((t) => ({
      id: `audius:${t.id}`,
      source: "audius",
      title: t.title || "Unknown",
      artist: t.user?.name || t.user?.handle || "Unknown",
      album: t.album_backlink ? "" : "",
      artwork: t.artwork?.["480x480"] || t.artwork?.["150x150"] || null,
      durationSec: t.duration || 0,
      isPreview: false,
      streamUrl: `${host}/v1/tracks/${t.id}/stream?app_name=${APP_NAME}`,
    }));
  } catch (e) {
    console.warn("audius search failed:", e.message);
    return [];
  }
}

async function searchDeezer(q, limit) {
  try {
    const url = `https://api.deezer.com/search?q=${encodeURIComponent(q)}&limit=${limit}`;
    const res = await fetch(url, { headers: { accept: "application/json" } });
    if (!res.ok) return [];
    const json = await res.json();
    const data = json?.data || [];
    return data
      .filter((t) => t.preview)
      .map((t) => ({
        id: `deezer:${t.id}`,
        source: "deezer",
        title: t.title || "Unknown",
        artist: t.artist?.name || "Unknown",
        album: t.album?.title || "",
        artwork: t.album?.cover_medium || t.album?.cover || null,
        durationSec: t.duration || 0,
        isPreview: true, // Deezer public API only exposes 30s previews
        streamUrl: t.preview,
      }));
  } catch (e) {
    console.warn("deezer search failed:", e.message);
    return [];
  }
}

app.get("/api/health", (_req, res) => res.json({ ok: true, app: APP_NAME }));

app.get("/api/search", async (req, res) => {
  const q = (req.query.q || "").toString().trim();
  if (!q) return res.status(400).json({ error: "q required" });
  const limit = Math.min(parseInt(req.query.limit) || 15, 40);

  const [audius, deezer] = await Promise.all([
    searchAudius(q, limit),
    searchDeezer(q, limit),
  ]);

  // interleave so both sources show near the top
  const merged = [];
  for (let i = 0; i < Math.max(audius.length, deezer.length); i++) {
    if (audius[i]) merged.push(audius[i]);
    if (deezer[i]) merged.push(deezer[i]);
  }
  res.json({ query: q, count: merged.length, results: merged });
});

app.listen(PORT, () => {
  console.log(`Wavefy backend on http://0.0.0.0:${PORT}`);
});
