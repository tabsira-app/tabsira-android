package com.tabsiratube.app;

/**
 * Where the app gets video bytes from. When a stream worker is configured, the player asks it and
 * never talks to YouTube itself: the worker resolves and proxies on the server side.
 */
public final class Stream {

    /** Empty = not configured, the app falls back to resolving on the device. */
    private static final String DEFAULT_BASE = "";

    public static String base() {
        String b = Prefs.streamBase();
        if (b == null || b.length() == 0) b = DEFAULT_BASE;
        while (b.endsWith("/")) b = b.substring(0, b.length() - 1);
        return b;
    }

    public static boolean on() {
        return base().length() > 0;
    }

    /**
     * Our own copy of the video, hosted as a GitHub release asset and served through our own proxy,
     * which answers 206 with video/mp4 (no redirect, no expiring signed URL).
     */
    public static final String HOST_BASE =
            "https://tabsiratube-stream.ufuq-gemini.workers.dev/g/tabsira-app/tabsira-android";

    public static String hostedUrl(String vid) {
        return HOST_BASE + "/media/" + vid + ".mp4";
    }

    /** True when we actually host this video: a 1-byte range request that answers 200/206. */
    public static boolean hosted(String vid) {
        java.net.HttpURLConnection c = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(hostedUrl(vid)).openConnection();
            c.setInstanceFollowRedirects(true);
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("Range", "bytes=0-0");
            int code = c.getResponseCode();
            return code == 200 || code == 206;
        } catch (Exception e) {
            return false;
        } finally {
            if (c != null) try { c.disconnect(); } catch (Exception ignored) { }
        }
    }

    /** A resolution result pointing at our own hosted copy. */
    public static YT.Res hostedRes(String vid) {
        YT.Res r = new YT.Res();
        r.muxed = hostedUrl(vid);
        r.quality = "";
        return r;
    }

    /** Direct playable URL for a video id, served by our own worker. */
    public static String url(String vid) {
        return base() + "/v/" + vid;
    }

    /**
     * Asks the worker what it can serve for this video: one muxed file, or separate video + audio
     * tracks that the player merges. Returns null when the worker is not configured or unreachable.
     */
    public static YT.Res asRes(String vid) {
        String b = base();
        if (b.length() == 0) return null;
        YT.Res r = new YT.Res();
        String body = get(b + "/i/" + vid);
        if (body != null) {
            try {
                org.json.JSONObject j = new org.json.JSONObject(body);
                String kind = j.optString("kind", "");
                if ("split".equals(kind)) {
                    r.videoOnly = b + j.optString("video", "/v/" + vid);
                    r.audioOnly = b + j.optString("audio", "/a/" + vid);
                } else if (kind.length() > 0) {
                    r.muxed = b + j.optString("video", "/v/" + vid);
                }
                int h = j.optInt("height", 0);
                r.quality = h > 0 ? (h + "p") : "";
                if (r.ok()) return r;
            } catch (Exception ignored) { }
        }
        // Descriptor unavailable: the plain media URL still works for a muxed video.
        r.muxed = url(vid);
        return r;
    }

    private static String get(String u) {
        java.net.HttpURLConnection c = null;
        try {
            c = (java.net.HttpURLConnection) new java.net.URL(u).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(8000);
            if (c.getResponseCode() >= 400) return null;
            java.io.InputStream in = c.getInputStream();
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return bo.toString("UTF-8");
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) try { c.disconnect(); } catch (Exception ignored) { }
        }
    }
}
