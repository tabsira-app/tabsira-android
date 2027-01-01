package com.tabsiratube.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;

/**
 * Our own view counter, shared by every user through Supabase (project tabsiratube).
 * The anon key is a public client key meant to ship inside the app.
 */
public class Views {

    private static final String BASE = "https://drdjsxuvhdquvldqdrbe.supabase.co";
    /** Public (publishable) key of project drdjsxuvhdquvldqdrbe. Safe to ship: RLS guards every table. */
    private static final String ANON = "sb_publishable_JJ3N-2KDbIIDHHnxi2RLzA_LfXgyY72";

    /** Videos already counted in this app session, so one device counts once per video per session. */
    private static final Set<String> counted = new HashSet<String>();

    private static String post(String path, String body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(BASE + path).openConnection();
        c.setRequestMethod("POST");
        c.setConnectTimeout(12000);
        c.setReadTimeout(15000);
        c.setDoOutput(true);
        c.setRequestProperty("apikey", ANON);
        c.setRequestProperty("Authorization", "Bearer " + ANON);
        c.setRequestProperty("Content-Type", "application/json");
        c.setRequestProperty("Prefer", "return=representation");
        OutputStream os = c.getOutputStream();
        os.write(body.getBytes("UTF-8"));
        os.close();
        int code = c.getResponseCode();
        java.io.InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
        }
        String out = bo.toString("UTF-8");
        c.disconnect();
        if (code >= 400) throw new Exception("HTTP " + code);
        return out;
    }

    /** Pulls every stored count into the local cache. Cheap: one request, one small table. */
    public static void sync() {
        Threads.io().execute(new Runnable() {
            public void run() {
                try {
                    String body = post("/rest/v1/rpc/video_views", "{}");
                    JSONArray arr = new JSONArray(body);
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject o = arr.getJSONObject(i);
                        Db.get().setViews(o.optString("video_id"), o.optLong("view_count"));
                    }
                } catch (Exception ignored) { }
            }
        });
    }

    /** Counts one view for a video, at most once per session on this device. */
    public static void countOnce(final String vid, final Done cb) {
        if (vid == null || vid.length() == 0) return;
        synchronized (counted) {
            if (counted.contains(vid)) return;
            counted.add(vid);
        }
        Threads.io().execute(new Runnable() {
            public void run() {
                long n = -1;
                try {
                    String body = post("/rest/v1/rpc/increment_video_view", "{\"p_video_id\":\"" + vid + "\"}");
                    body = body.trim();
                    n = Long.parseLong(body);
                    Db.get().setViews(vid, n);
                } catch (Exception ignored) {
                    synchronized (counted) { counted.remove(vid); }
                }
                final long nn = n;
                Threads.main().post(new Runnable() {
                    public void run() { if (cb != null) cb.onCount(nn); }
                });
            }
        });
    }

    public interface Done { void onCount(long n); }

    /** Local cached count for a video, or -1 when we have never seen a row for it. */
    public static long cached(String vid) { return Db.get().viewsOf(vid); }

    public static String label(String vid) {
        long n = cached(vid);
        if (n <= 0) return "0 مشاهدة";
        return Ui.num(n) + " مشاهدة";
    }
}
