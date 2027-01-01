package com.tabsiratube.app;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Reads the catalogue that the ingest pipeline fills (Supabase `videos`), so the app shows real
 * content at scale without spending YouTube quota per device.
 *
 * Public read only: the publishable key is restricted by RLS to SELECT on the catalogue.
 */
public class Remote {
    private static final String BASE = "https://drdjsxuvhdquvldqdrbe.supabase.co";
    private static final String KEY = "sb_publishable_JJ3N-2KDbIIDHHnxi2RLzA_LfXgyY72";

    /** Pulls the next `limit` catalogue rows (continuing from the stored offset). Returns rows stored. */
    public static int pull(int limit) {
        return pull(Prefs.remoteOffset(), limit);
    }

    private static final String FIELDS = "video_id,channel_id,channel_title,title,published_at,thumbnail,duration_s";

    public static int pull(int startOffset, int limit) {
        int stored = 0;
        int page = 200;
        int end = startOffset + limit;
        for (int offset = startOffset; offset < end; offset += page) {
            int n = Math.min(page, end - offset);
            String url = BASE + "/rest/v1/videos?select=" + FIELDS
                    + "&order=published_at.desc&limit=" + n + "&offset=" + offset;
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                c.setConnectTimeout(12000);
                c.setReadTimeout(20000);
                c.setRequestProperty("apikey", KEY);
                c.setRequestProperty("Authorization", "Bearer " + KEY);
                int code = c.getResponseCode();
                if (code >= 400) { c.disconnect(); break; }
                java.io.InputStream in = c.getInputStream();
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int r;
                while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
                in.close();
                c.disconnect();
                JSONArray arr = new JSONArray(bo.toString("UTF-8"));
                if (arr.length() == 0) break;
                Prefs.setRemoteOffset(offset + arr.length());
                for (int i = 0; i < arr.length(); i++) {
                    Model.Video v = row(arr.getJSONObject(i));
                    if (v == null) continue;
                    Db.get().upsertVideo(v);
                    stored++;
                }
            } catch (Exception e) {
                break;
            }
        }
        return stored;
    }

    /** Catalogue search (title contains the words), newest first. Returns how many rows came back. */
    public static int search(String q, int limit) {
        if (q == null || q.trim().length() < 2) return 0;
        String val = "*" + q.trim() + "*";
        String url = BASE + "/rest/v1/videos?select=" + FIELDS
                + "&title=ilike." + enc(val) + "&order=published_at.desc&limit=" + limit;
        int stored = 0;
        try {
            java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
            c.setConnectTimeout(12000);
            c.setReadTimeout(20000);
            c.setRequestProperty("apikey", KEY);
            if (c.getResponseCode() >= 400) { c.disconnect(); return 0; }
            java.io.InputStream in = c.getInputStream();
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
            in.close();
            c.disconnect();
            JSONArray arr = new JSONArray(bo.toString("UTF-8"));
            for (int i = 0; i < arr.length(); i++) {
                Model.Video v = row(arr.getJSONObject(i));
                if (v != null) { Db.get().upsertVideo(v); stored++; }
            }
        } catch (Exception ignored) { }
        return stored;
    }

    private static Model.Video row(JSONObject o) {
        try {
            Model.Video v = new Model.Video();
            v.id = o.optString("video_id", "");
            if (v.id.length() == 0) return null;
            v.cid = o.optString("channel_id", "");
            v.channelName = o.optString("channel_title", "");
            v.title = o.optString("title", "");
            v.published = parseDate(o.optString("published_at", ""));
            v.dur = o.optLong("duration_s", 0L);
            return v;
        } catch (Exception e) {
            return null;
        }
    }

    private static String enc(String s) {
        try { return java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20"); }
        catch (Exception e) { return s; }
    }

    private static long parseDate(String s) {
        if (s == null || s.length() < 10) return 0L;
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            String t = s.length() >= 19 ? s.substring(0, 19) : s;
            return f.parse(t).getTime();
        } catch (Exception e) {
            return 0L;
        }
    }
}
