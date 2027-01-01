/**
 * TabsiraTube stream worker.
 *
 *  GET /v/<videoId>      resolves the video on the server and proxies the bytes (HTTP Range aware)
 *  GET /oauth.html       Google redirect landing page: bounces code+state back into the app
 *  GET /health           {"ok":true,"version":...}
 *
 * The phone never talks to YouTube: it asks this worker, and the worker holds the resolved URL for a
 * while so repeated plays do not re-resolve.
 */

const PLAYER_CLIENTS = [
  { name: 'WEB', version: '2.20240726.01.00', extra: {} },
  { name: 'MWEB', version: '2.20240726.01.00', extra: {} },
  { name: 'ANDROID', version: '19.09.37', extra: { androidSdkVersion: 30 } },
  { name: 'IOS', version: '19.09.3', extra: { deviceMake: 'Apple', deviceModel: 'iPhone14,3', osName: 'iPhone', osVersion: '15.6.0.19G71' } },
  { name: 'TVHTML5_SIMPLY_EMBEDDED_PLAYER', version: '2.0', extra: {} },
];

const INNERTUBE_KEY = 'AIzaSyA8eiZmM1FaDVjRy-df2KTyQ_vz_yYM39w';
const UA = 'com.google.android.youtube/19.09.37 (Linux; U; Android 11) gzip';
const RESOLVE_TTL = 3 * 60 * 60; // seconds

function json(obj, status = 200) {
  return new Response(JSON.stringify(obj), {
    status,
    headers: { 'content-type': 'application/json; charset=utf-8', 'access-control-allow-origin': '*' },
  });
}

/** Asks YouTube's player endpoint for one client and returns the parsed body. */
async function player(videoId, client) {
  const body = {
    context: {
      client: {
        clientName: client.name,
        clientVersion: client.version,
        hl: 'ar',
        gl: 'EG',
        ...client.extra,
      },
    },
    videoId,
    contentCheckOk: true,
    racyCheckOk: true,
  };
  const res = await fetch(`https://www.youtube.com/youtubei/v1/player?key=${INNERTUBE_KEY}&prettyPrint=false`, {
    method: 'POST',
    headers: {
      'content-type': 'application/json',
      'user-agent': UA,
      'accept-language': 'ar-EG,ar;q=0.9,en;q=0.8',
      origin: 'https://www.youtube.com',
    },
    body: JSON.stringify(body),
  });
  if (!res.ok) throw new Error(`player http ${res.status}`);
  return res.json();
}

function pickStream(data) {
  const sd = data.streamingData;
  if (!sd) {
    const reason = data.playabilityStatus && data.playabilityStatus.reason;
    throw new Error(reason ? `unplayable: ${reason}` : 'no streamingData');
  }
  const formats = (sd.formats || []).filter((f) => f.url && f.mimeType && f.mimeType.startsWith('video/mp4'));
  // Prefer a muxed mp4 (video+audio in one stream): plays everywhere, no track merging.
  const muxed = formats.sort((a, b) => (b.height || 0) - (a.height || 0))[0];
  if (muxed) {
    return { url: muxed.url, mime: muxed.mimeType.split(';')[0], height: muxed.height || 0, kind: 'muxed' };
  }
  const adaptive = (sd.adaptiveFormats || []).filter((f) => f.url);
  const video = adaptive
    .filter((f) => f.mimeType && f.mimeType.startsWith('video/mp4') && (f.height || 0) <= 480)
    .sort((a, b) => (b.height || 0) - (a.height || 0))[0];
  const audio = adaptive
    .filter((f) => f.mimeType && f.mimeType.startsWith('audio/mp4'))
    .sort((a, b) => (b.bitrate || 0) - (a.bitrate || 0))[0];
  if (video && audio) {
    return { videoUrl: video.url, audioUrl: audio.url, mime: 'video/mp4', height: video.height || 0, kind: 'split' };
  }
  throw new Error('no usable formats');
}

/**
 * Front-end instances that do the extraction on their side. `local=true` makes them hand back URLs
 * on their own host, so the signed googlevideo URL (bound to their IP) never reaches the phone.
 */
const DEFAULT_INVIDIOUS = [
  'https://yt.chocolatemoo53.com',
  'https://inv.nadeko.net',
  'https://invidious.nerdvpn.de',
  'https://yewtu.be',
  'https://invidious.f5.si',
  'https://inv.tux.pizza',
];

function heightOf(label) {
  const m = /(\d+)p/.exec(label || '');
  return m ? parseInt(m[1], 10) : 0;
}

async function fromInvidious(videoId, inst) {
  const ctl = new AbortController();
  const t = setTimeout(() => ctl.abort(), 9000);
  try {
    const res = await fetch(`${inst}/api/v1/videos/${videoId}?local=true`, {
      headers: { 'user-agent': 'Mozilla/5.0 (compatible; tabsiratube/1)', accept: 'application/json' },
      signal: ctl.signal,
    });
    if (!res.ok) throw new Error(`http ${res.status}`);
    const d = await res.json();

    const muxed = (d.formatStreams || []).filter((f) => f.url && (f.type || '').startsWith('video/mp4'));
    const adaptive = (d.adaptiveFormats || []).filter((f) => f.url);
    const videos = adaptive
      .filter((f) => (f.type || '').startsWith('video/mp4') && heightOf(f.qualityLabel) > 0 && heightOf(f.qualityLabel) <= 480)
      .sort((a, b) => heightOf(b.qualityLabel) - heightOf(a.qualityLabel));
    const audios = adaptive
      .filter((f) => (f.type || '').startsWith('audio/mp4'))
      .sort((a, b) => (parseInt(b.bitrate, 10) || 0) - (parseInt(a.bitrate, 10) || 0));

    if (muxed.length) {
      const best = muxed.sort((a, b) => heightOf(b.qualityLabel) - heightOf(a.qualityLabel))[0];
      return { kind: 'muxed', url: best.url, mime: 'video/mp4', height: heightOf(best.qualityLabel), client: inst, title: d.title || '' };
    }
    if (videos.length && audios.length) {
      return {
        kind: 'split',
        videoUrl: videos[0].url,
        audioUrl: audios[0].url,
        mime: 'video/mp4',
        height: heightOf(videos[0].qualityLabel),
        client: inst,
        title: d.title || '',
      };
    }
    throw new Error('no usable formats');
  } finally {
    clearTimeout(t);
  }
}

async function resolve(videoId, env, ctx) {
  const cache = caches.default;
  const key = new Request(`https://cache.internal/resolve2/${videoId}`);
  const hit = await cache.match(key);
  if (hit) return hit.json();

  const instances = (env && env.INVIDIOUS ? String(env.INVIDIOUS).split(',') : DEFAULT_INVIDIOUS)
    .map((s) => s.trim().replace(/\/$/, ''))
    .filter((s) => s.length > 0);

  const errors = [];
  for (const inst of instances) {
    try {
      const out = await fromInvidious(videoId, inst);
      out.at = Date.now();
      const res = new Response(JSON.stringify(out), {
        headers: { 'content-type': 'application/json', 'cache-control': `max-age=${RESOLVE_TTL}` },
      });
      if (ctx && ctx.waitUntil) ctx.waitUntil(cache.put(key, res.clone()));
      return out;
    } catch (e) {
      errors.push(`${inst}: ${String(e.message || e).slice(0, 80)}`);
    }
  }

  // Last resort: talk to YouTube directly (works on some networks, 403 on most datacenters).
  for (const client of PLAYER_CLIENTS) {
    try {
      const data = await player(videoId, client);
      const picked = pickStream(data);
      const out = { ...picked, client: `direct:${client.name}`, at: Date.now() };
      const res = new Response(JSON.stringify(out), {
        headers: { 'content-type': 'application/json', 'cache-control': `max-age=${RESOLVE_TTL}` },
      });
      if (ctx && ctx.waitUntil) ctx.waitUntil(cache.put(key, res.clone()));
      return out;
    } catch (e) {
      errors.push(`direct ${client.name}: ${String(e.message || e).slice(0, 60)}`);
    }
  }
  throw new Error(errors.join(' | '));
}

function rangeHeader(range, size) {
  // "bytes=start-end"; returns [start, end] inclusive or null when it cannot be honoured.
  const m = /^bytes=(\d*)-(\d*)$/.exec((range || '').trim());
  if (!m) return null;
  let start = m[1] === '' ? null : parseInt(m[1], 10);
  let end = m[2] === '' ? null : parseInt(m[2], 10);
  if (start === null && end === null) return null;
  if (start === null) {
    start = Math.max(0, size - end);
    end = size - 1;
  } else if (end === null || end >= size) {
    end = size - 1;
  }
  if (start > end) return null;
  return [start, end];
}

/** Small JSON descriptor so the app knows whether it needs a second (audio) URL. */
async function handleInfo(videoId, env, ctx) {
  let info;
  try {
    info = await resolve(videoId, env, ctx);
  } catch (e) {
    return json({ error: 'resolve_failed', detail: String(e.message || e), videoId }, 502);
  }
  const base = `/v/${videoId}`;
  return json({
    kind: info.kind,
    video: base,
    audio: info.kind === 'split' ? `/a/${videoId}` : null,
    mime: info.mime,
    height: info.height,
    client: info.client,
  });
}

async function handleAudio(request, videoId, env, ctx) {
  let info;
  try {
    info = await resolve(videoId, env, ctx);
  } catch (e) {
    return json({ error: 'resolve_failed', detail: String(e.message || e), videoId }, 502);
  }
  if (info.kind !== 'split' || !info.audioUrl) {
    return json({ error: 'no_separate_audio', videoId }, 404);
  }
  return proxy(request, info.audioUrl, 'audio/mp4');
}

async function handleVideo(request, videoId, env, ctx) {
  let info;
  try {
    info = await resolve(videoId, env, ctx);
  } catch (e) {
    return json({ error: 'resolve_failed', detail: String(e.message || e), videoId }, 502);
  }

  const upstream = info.kind === 'split' ? info.videoUrl : info.url;
  const res = await proxy(request, upstream, info.mime || 'video/mp4');
  const headers = new Headers(res.headers);
  headers.set('x-tabsira-client', info.client || '');
  headers.set('x-tabsira-kind', info.kind || '');
  if (info.kind === 'split') headers.set('x-tabsira-audio', `/a/${videoId}`);
  return new Response(res.body, { status: res.status, headers });
}

/** Passes one upstream media request through, keeping Range semantics. */
async function proxy(request, upstream, mime) {
  const range = request.headers.get('range') || '';
  const upstreamRes = await fetch(upstream, {
    headers: {
      range,
      'user-agent': UA,
      accept: '*/*',
    },
  });

  const headers = new Headers();
  headers.set('content-type', mime);
  headers.set('accept-ranges', 'bytes');
  headers.set('cache-control', 'public, max-age=3600');
  headers.set('access-control-allow-origin', '*');
  for (const h of ['content-range', 'content-length', 'etag', 'last-modified']) {
    const v = upstreamRes.headers.get(h);
    if (v) headers.set(h, v);
  }
  return new Response(upstreamRes.body, { status: upstreamRes.status, headers });
}

/** Google sends the user here (https redirect); we hand the code back to the app's own scheme. */
function oauthLanding(url) {
  const q = url.searchParams;
  const app = `com.tabsiratube.app:/oauth2redirect?code=${encodeURIComponent(q.get('code') || '')}`
    + `&state=${encodeURIComponent(q.get('state') || '')}`
    + (q.get('error') ? `&error=${encodeURIComponent(q.get('error'))}` : '');
  return new Response(
    `<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8">`
      + `<meta http-equiv="refresh" content="0;url=${app}">`
      + `<body style="font-family:sans-serif;background:#0A1622;color:#EAF1F6;text-align:center;padding:40px">`
      + `<p>بنرجعك للتطبيق…</p><p><a style="color:#D9B15C" href="${app}">اضغط هنا لو مافتحش لوحده</a></p></body></html>`,
    { status: 200, headers: { 'content-type': 'text/html; charset=utf-8' } }
  );
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    if (url.pathname === '/health') return json({ ok: true, service: 'tabsiratube-stream', version: 1 });
    if (url.pathname === '/oauth.html') return oauthLanding(url);
    const mi = /^\/i\/([A-Za-z0-9_-]{11})$/.exec(url.pathname);
    if (mi) return handleInfo(mi[1], env, ctx);
    const ma = /^\/a\/([A-Za-z0-9_-]{11})$/.exec(url.pathname);
    if (ma) return handleAudio(request, ma[1], env, ctx);
    const m = /^\/v\/([A-Za-z0-9_-]{11})(?:\.mp4)?$/.exec(url.pathname);
    if (m) {
      if (request.method === 'OPTIONS') {
        return new Response(null, { headers: { 'access-control-allow-origin': '*', 'access-control-allow-headers': 'range' } });
      }
      return handleVideo(request, m[1], env, ctx);
    }
    return json({ error: 'not_found', path: url.pathname }, 404);
  },
};

export { rangeHeader, pickStream };
