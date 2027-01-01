package com.tabsiratube.app;

import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.localization.Localization;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Resolves a YouTube video id to direct stream URLs, so the app can play it with its own native
 * player instead of an embedded iframe. Runs the NewPipe extractor on a background thread.
 *
 * Nothing here talks to the UI: {@link #resolve(String)} blocks and returns either URLs or a reason.
 */
public final class YT {

    /** Result of one resolution attempt. */
    public static final class Res {
        /** Muxed (video+audio) progressive URL, when YouTube offers one. */
        public String muxed;
        /** Separate video-only URL and its audio URL, for players that can merge tracks. */
        public String videoOnly;
        public String audioOnly;
        /** HLS manifest, last resort for adaptive playback. */
        public String hls;
        public String quality = "";
        public String reason = "";
        /** User agent the resolving client used; the player sends the same one when fetching bytes. */
        public String ua = "";

        public boolean ok() {
            return (muxed != null && muxed.length() > 0)
                    || (videoOnly != null && videoOnly.length() > 0)
                    || (hls != null && hls.length() > 0);
        }
    }

    private static volatile boolean inited = false;

    /** Network access for the extractor, over the same HttpURLConnection the rest of the app uses. */
    private static final class Dl extends Downloader {
        @Override public Response execute(Request r) throws java.io.IOException {
            HttpURLConnection c = (HttpURLConnection) new URL(r.url()).openConnection();
            c.setRequestMethod(r.httpMethod());
            c.setConnectTimeout(15000);
            c.setReadTimeout(20000);
            c.setInstanceFollowRedirects(true);
            if (r.headers() != null) {
                for (Map.Entry<String, List<String>> e : r.headers().entrySet()) {
                    for (String v : e.getValue()) c.addRequestProperty(e.getKey(), v);
                }
            }
            if (r.dataToSend() != null) {
                c.setDoOutput(true);
                c.getOutputStream().write(r.dataToSend());
            }
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            if (in != null) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                in.close();
            }
            Map<String, List<String>> h = new HashMap<String, List<String>>();
            for (Map.Entry<String, List<String>> e : c.getHeaderFields().entrySet()) {
                if (e.getKey() != null) h.put(e.getKey(), e.getValue());
            }
            String body = bo.toString("UTF-8");
            c.disconnect();
            return new Response(code, c.getResponseMessage(), h, body, r.url());
        }
    }

    private static synchronized void init() {
        if (inited) return;
        NewPipe.init(new Dl(), new Localization("ar", "EG"));
        inited = true;
    }

    private static int heightOf(String resolution) {
        if (resolution == null) return 0;
        int p = resolution.indexOf('p');
        if (p <= 0) return 0;
        try { return Integer.parseInt(resolution.substring(0, p).trim()); } catch (Exception e) { return 0; }
    }

    /** A WEB session id YouTube hands out with the watch page; the player endpoint expects it. */
    private static String visitorData = null;
    private static long visitorAt = 0L;

    private static synchronized String visitor() {
        long now = System.currentTimeMillis();
        if (visitorData != null && now - visitorAt < 6 * 60 * 60 * 1000L) return visitorData;
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL("https://www.youtube.com/watch?v=dQw4w9WgXcQ&hl=ar").openConnection();
            c.setConnectTimeout(10000);
            c.setReadTimeout(12000);
            c.setRequestProperty("user-agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/121.0.0.0 Mobile Safari/537.36");
            c.setRequestProperty("accept-language", "ar-EG,ar;q=0.9");
            if (c.getResponseCode() >= 400) return null;
            java.io.InputStream in = c.getInputStream();
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int n;
            int total = 0;
            while ((n = in.read(b)) > 0 && total < 800000) { bo.write(b, 0, n); total += n; }
            in.close();
            String html = bo.toString("UTF-8");
            int i = html.indexOf("\"visitorData\":\"");
            if (i < 0) return null;
            int j = html.indexOf('"', i + 15);
            if (j < 0) return null;
            visitorData = html.substring(i + 15, j);
            visitorAt = now;
            return visitorData;
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) try { c.disconnect(); } catch (Exception ignored) { }
        }
    }

    /** One InnerTube client: name, version and the extra context fields it needs. */
    /**
     * One InnerTube client per row: name, version, the user agent that client is expected to send,
     * and any extra client context it needs. Order matters: the first two hand out plain progressive
     * URLs without a poToken, so they are tried before the browser clients.
     */
    private static final String[][] CLIENTS = {
            {"ANDROID_VR", "1.60.19",
             "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; GB) gzip",
             "\"deviceMake\":\"Oculus\",\"deviceModel\":\"Quest 3\",\"androidSdkVersion\":32,"
                     + "\"osName\":\"Android\",\"osVersion\":\"12\""},
            {"ANDROID", "19.09.37",
             "com.google.android.youtube/19.09.37 (Linux; U; Android 11) gzip", ""},
            {"IOS", "19.09.3",
             "com.google.ios.youtube/19.09.3 (iPhone14,3; U; CPU iOS 15_6 like Mac OS X)", ""},
            {"TVHTML5_SIMPLY_EMBEDDED_PLAYER", "2.0",
             "Mozilla/5.0 (PlayStation; PlayStation 4/12.00) AppleWebKit/605.1.15 (KHTML, like Gecko) "
                     + "Version/13.0 Safari/605.1.15", ""},
            {"WEB", "2.20240726.01.00",
             "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
                     + "Chrome/126.0.0.0 Safari/537.36", ""},
            {"MWEB", "2.20240726.01.00",
             "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) "
                     + "Chrome/126.0.0.0 Mobile Safari/537.36", ""},
    };

    /** Pulls the playable url out of a signatureCipher/cipher value, when it needs no deciphering. */
    private static String cipherUrl(String cipher) {
        if (cipher == null || cipher.length() == 0) return null;
        String url = null;
        boolean signed = false;
        for (String part : cipher.split("&")) {
            int eq = part.indexOf('=');
            if (eq <= 0) continue;
            String k = part.substring(0, eq), v = part.substring(eq + 1);
            try { v = java.net.URLDecoder.decode(v, "UTF-8"); } catch (Throwable ignored) { }
            if (k.equals("url")) url = v;
            else if (k.equals("s")) signed = true;
        }
        return signed ? null : url;
    }

    /** True when the resolved stream URL really serves bytes (a dead URL is why a player sits at 0:00). */
    private static boolean playable(String url, String ua) {
        if (url == null || url.length() == 0) return false;
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("user-agent", ua);
            c.setRequestProperty("range", "bytes=0-2047");
            int code = c.getResponseCode();
            if (code != 200 && code != 206) return false;
            java.io.InputStream in = c.getInputStream();
            byte[] b = new byte[512];
            int n = in.read(b);
            in.close();
            return n > 0;
        } catch (Throwable t) {
            return false;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    /**
     * Second, independent path: asks YouTube's player endpoint directly with a mobile client context,
     * exactly like the stream worker does. On a home connection this often works when the extractor
     * library is refused, and the two paths fail for different reasons, so both are tried.
     */
    public static Res direct(String vid) {
        Res out = new Res();
        StringBuilder why = new StringBuilder();
        String vd = visitor();
        for (String[] c : CLIENTS) {
            try {
                String ctx = "\"client\":{\"clientName\":\"" + c[0] + "\",\"clientVersion\":\"" + c[1]
                        + "\",\"hl\":\"ar\",\"gl\":\"EG\""
                        + (c[3].length() == 0 ? "" : "," + c[3])
                        + (vd == null || vd.length() == 0 ? "" : ",\"visitorData\":\"" + vd + "\"")
                        + "}";
                if (c[0].startsWith("TV")) ctx += ",\"thirdParty\":{\"embedUrl\":\"https://www.youtube.com/\"}";
                String body = "{\"context\":{" + ctx + "},\"videoId\":\"" + vid
                        + "\",\"contentCheckOk\":true,\"racyCheckOk\":true}";
                HttpURLConnection conn = (HttpURLConnection) new URL(
                        "https://www.youtube.com/youtubei/v1/player?key=AIzaSyA8eiZmM1FaDVjRy-df2KTyQ_vz_yYM39w&prettyPrint=false")
                        .openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(12000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);
                conn.setRequestProperty("content-type", "application/json");
                conn.setRequestProperty("user-agent", c[2]);
                if (vd != null && vd.length() > 0) conn.setRequestProperty("x-goog-visitor-id", vd);
                conn.getOutputStream().write(body.getBytes("UTF-8"));
                if (conn.getResponseCode() >= 400) { why.append(c[0]).append(":http").append(conn.getResponseCode()).append(' '); continue; }
                java.io.InputStream in = conn.getInputStream();
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                in.close();
                conn.disconnect();
                org.json.JSONObject j = new org.json.JSONObject(bo.toString("UTF-8"));
                org.json.JSONObject sd = j.optJSONObject("streamingData");
                if (sd == null) {
                    String r = j.optJSONObject("playabilityStatus") == null ? "no streamingData"
                            : j.optJSONObject("playabilityStatus").optString("reason", "no streamingData");
                    why.append(c[0]).append(':').append(r).append(' ');
                    continue;
                }
                org.json.JSONArray fmts = sd.optJSONArray("formats");
                String muxed = null;
                int bestH = 0;
                if (fmts != null) {
                    for (int i = 0; i < fmts.length(); i++) {
                        org.json.JSONObject f = fmts.getJSONObject(i);
                        String u = f.optString("url", "");
                        if (u.length() == 0) u = cipherUrl(f.optString("signatureCipher", f.optString("cipher", "")));
                        String mime = f.optString("mimeType", "");
                        if (u == null || u.length() == 0 || !mime.startsWith("video/mp4")) continue;
                        int h = f.optInt("height", 0);
                        if (h >= bestH) { bestH = h; muxed = u; }
                    }
                }
                if (muxed != null) {
                    if (!playable(muxed, c[2])) {
                        why.append(c[0]).append(":dead-url ");
                        continue;
                    }
                    out.muxed = muxed;
                    out.ua = c[2];
                    out.quality = bestH > 0 ? (bestH + "p") : "";
                    return out;
                }
                org.json.JSONArray ad = sd.optJSONArray("adaptiveFormats");
                String vUrl = null, aUrl = null;
                int vh = 0;
                if (ad != null) {
                    for (int i = 0; i < ad.length(); i++) {
                        org.json.JSONObject f = ad.getJSONObject(i);
                        String u = f.optString("url", "");
                        if (u.length() == 0) u = cipherUrl(f.optString("signatureCipher", f.optString("cipher", "")));
                        String mime = f.optString("mimeType", "");
                        if (u == null || u.length() == 0) continue;
                        if (mime.startsWith("video/mp4")) {
                            int h = f.optInt("height", 0);
                            if (h > 0 && h <= 480 && h >= vh) { vh = h; vUrl = u; }
                        } else if (mime.startsWith("audio/mp4") && aUrl == null) {
                            aUrl = u;
                        }
                    }
                }
                if (vUrl != null && aUrl != null) {
                    out.videoOnly = vUrl;
                    out.audioOnly = aUrl;
                    out.ua = c[2];
                    out.quality = vh + "p";
                    return out;
                }
                why.append(c[0]).append(":no-formats ");
            } catch (Throwable t) {
                why.append(c[0]).append(':').append(t.getClass().getSimpleName()).append(' ');
            }
        }
        out.reason = "direct: " + why.toString().trim();
        return out;
    }

    /** The chain the app uses: ask YouTube directly from the device first, then the extractor library. */
    public static Res best(String vid) {
        Res d = direct(vid);
        if (d.ok()) return d;
        Res l = resolve(vid);
        if (l.ok()) return l;
        Res out = new Res();
        out.reason = "مباشر: " + d.reason + " · مكتبة: " + l.reason;
        return out;
    }

    /**
     * Resolves one video. Prefers a muxed progressive stream (plays everywhere, no track merging),
     * then a video-only track plus its audio, then the HLS manifest.
     */
    public static Res resolve(String vid) {
        Res out = new Res();
        if (vid == null || vid.length() == 0) { out.reason = "لا يوجد معرّف فيديو"; return out; }
        try {
            init();
            StreamInfo info = StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=" + vid);

            // Start low: an old tablet on a slow connection plays 360p reliably, and a bigger file that
            // stalls is worse than a smaller one that runs. Higher qualities are only a fallback.
            List<VideoStream> muxed = info.getVideoStreams();
            VideoStream bestMuxed = null;
            int bestScore = Integer.MAX_VALUE;
            for (VideoStream v : muxed) {
                if (v.isVideoOnly()) continue;
                int h = heightOf(v.getResolution());
                int score = (h == 0 ? 900 : (h > 480 ? 800 : 0)) + Math.abs((h == 0 ? 360 : h) - 360);
                if (score < bestScore) { bestScore = score; bestMuxed = v; }
            }
            if (bestMuxed != null) {
                out.muxed = bestMuxed.getUrl();
                out.quality = bestMuxed.getResolution();
            }

            List<VideoStream> vonly = info.getVideoOnlyStreams();
            VideoStream bestVideo = null;
            for (VideoStream v : vonly) {
                int h = heightOf(v.getResolution());
                if (h == 0 || h > 720) continue;                 // keep it light on an old tablet
                if (bestVideo == null || h > heightOf(bestVideo.getResolution())) bestVideo = v;
            }
            List<AudioStream> auds = info.getAudioStreams();
            AudioStream bestAudio = null;
            for (AudioStream a : auds) {
                if (bestAudio == null || a.getAverageBitrate() > bestAudio.getAverageBitrate()) bestAudio = a;
            }
            if (bestVideo != null && bestAudio != null) {
                out.videoOnly = bestVideo.getUrl();
                out.audioOnly = bestAudio.getUrl();
                if (out.muxed == null) out.quality = bestVideo.getResolution();
            }

            String hls = info.getHlsUrl();
            if (hls != null && hls.length() > 0) out.hls = hls;

            if (!out.ok()) {
                Res d = direct(vid);
                if (d.ok()) return d;
                out.reason = "مكتبة الاستخراج: " + out.reason + " · " + d.reason;
            }
        } catch (Throwable t) {
            String m = t.getMessage();
            out.reason = t.getClass().getSimpleName() + (m == null ? "" : ": " + m);
        }
        return out;
    }
}
