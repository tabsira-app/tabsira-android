package com.tabsiratube.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Optional YouTube Data API v3 enrichment: real durations, view counts and comments. */
public class Api {

    public static boolean enabled() { return Prefs.apiKey().length() > 10; }

    public static void enrichRecent(Context ctx, int limit) {
        if (!enabled()) return;
        List<Model.Video> vids = Db.get().feed(Catalog.CAT_ALL, 0, limit);
        for (int i = 0; i < vids.size(); i += 50) {
            int end = Math.min(i + 50, vids.size());
            StringBuilder ids = new StringBuilder();
            for (int j = i; j < end; j++) { if (ids.length() > 0) ids.append(','); ids.append(vids.get(j).id); }
            try {
                String url = "https://www.googleapis.com/youtube/v3/videos?part=contentDetails,statistics&id="
                        + ids + "&key=" + Prefs.apiKey();
                JSONObject o = new JSONObject(Net.get(url));
                JSONArray items = o.optJSONArray("items");
                if (items == null) continue;
                for (int k = 0; k < items.length(); k++) {
                    JSONObject it = items.getJSONObject(k);
                    String id = it.optString("id");
                    long dur = parseDuration(it.optJSONObject("contentDetails") == null ? "" :
                            it.optJSONObject("contentDetails").optString("duration"));
                    long views = -1;
                    JSONObject st = it.optJSONObject("statistics");
                    if (st != null && st.has("viewCount")) {
                        try { views = Long.parseLong(st.optString("viewCount")); } catch (Exception ignored) {}
                    }
                    if (id.length() > 0) Db.get().updateMeta(id, dur, views);
                }
            } catch (Exception ignored) { }
        }
    }

    public static long parseDuration(String iso) {
        // PT#H#M#S
        if (iso == null || iso.length() < 3) return 0L;
        long total = 0; long num = 0;
        for (int i = 0; i < iso.length(); i++) {
            char c = iso.charAt(i);
            if (Character.isDigit(c)) num = num * 10 + (c - '0');
            else if (c == 'H') { total += num * 3600; num = 0; }
            else if (c == 'M') { total += num * 60; num = 0; }
            else if (c == 'S') { total += num; num = 0; }
        }
        return total;
    }

    public interface Comments { void onComments(List<Model.Comment> list, String error); }

    public static void comments(final String videoId, final Comments cb) {
        if (!enabled()) {
            Threads.main().post(new Runnable() {
                public void run() { cb.onComments(new ArrayList<Model.Comment>(), "nokey"); }
            });
            return;
        }
        Threads.io().execute(new Runnable() {
            public void run() {
                final List<Model.Comment> out = new ArrayList<Model.Comment>();
                String err = null;
                try {
                    String url = "https://www.googleapis.com/youtube/v3/commentThreads?part=snippet&maxResults=20&order=relevance&videoId="
                            + videoId + "&key=" + Prefs.apiKey();
                    JSONObject o = new JSONObject(Net.get(url));
                    JSONArray items = o.optJSONArray("items");
                    if (items != null) {
                        for (int i = 0; i < items.length(); i++) {
                            JSONObject s = items.getJSONObject(i).getJSONObject("snippet")
                                    .getJSONObject("topLevelComment").getJSONObject("snippet");
                            Model.Comment c = new Model.Comment();
                            c.author = s.optString("authorDisplayName");
                            c.text = s.optString("textDisplay");
                            c.when = s.optString("publishedAt");
                            out.add(c);
                        }
                    }
                } catch (Exception e) { err = e.getMessage(); }
                final String e2 = err;
                Threads.main().post(new Runnable() {
                    public void run() { cb.onComments(out, e2); }
                });
            }
        });
    }

    public interface Num { void onNum(long n); }

    private static void count(final String url, final Num cb) {
        if (!enabled()) return;
        Threads.io().execute(new Runnable() {
            public void run() {
                try {
                    JSONObject o = new JSONObject(Net.get(url + "&key=" + Prefs.apiKey()));
                    JSONArray items = o.optJSONArray("items");
                    if (items == null || items.length() == 0) return;
                    JSONObject st = items.getJSONObject(0).optJSONObject("statistics");
                    if (st == null) return;
                    String v = st.optString("likeCount");
                    if (v == null || v.length() == 0) v = st.optString("subscriberCount");
                    if (v == null || v.length() == 0) return;
                    final long n = Long.parseLong(v);
                    Threads.main().post(new Runnable() { public void run() { cb.onNum(n); } });
                } catch (Exception ignored) { }
            }
        });
    }

    public static void likes(String videoId, Num cb) {
        count("https://www.googleapis.com/youtube/v3/videos?part=statistics&id=" + videoId, cb);
    }

    public static void subs(String channelId, Num cb) {
        count("https://www.googleapis.com/youtube/v3/channels?part=statistics&id=" + channelId, cb);
    }

    /** Pulls up to `pages` x 50 uploads per whitelisted channel straight from the Data API. */
    public static int bulkFetch(int pages) {
        if (!enabled()) return 0;
        int total = 0;
        for (Model.Channel ch : Catalog.channels()) {
            String uploads = "UU" + ch.id.substring(2);
            String token = null;
            for (int p = 0; p < pages; p++) {
                try {
                    String url = "https://www.googleapis.com/youtube/v3/playlistItems?part=snippet&maxResults=50&playlistId="
                            + uploads + (token == null ? "" : "&pageToken=" + token) + "&key=" + Prefs.apiKey();
                    JSONObject o = new JSONObject(Net.get(url));
                    JSONArray items = o.optJSONArray("items");
                    if (items == null || items.length() == 0) break;
                    for (int i = 0; i < items.length(); i++) {
                        JSONObject sn = items.getJSONObject(i).optJSONObject("snippet");
                        if (sn == null) continue;
                        String vid = sn.optString("resourceId");
                        if (vid.startsWith("{")) { JSONObject rid = sn.optJSONObject("resourceId"); vid = rid == null ? "" : rid.optString("videoId"); }
                        if (vid.length() == 0) continue;
                        Model.Video v = new Model.Video();
                        v.id = vid;
                        v.cid = ch.id;
                        v.title = sn.optString("title");
                        v.published = iso(sn.optString("publishedAt"));
                        Db.get().upsertVideo(v);
                        total++;
                    }
                    token = o.optString("nextPageToken", "");
                    if (token == null || token.length() == 0) break;
                } catch (Exception e) { break; }
            }
        }
        enrichMissing(600);
        return total;
    }

    private static long iso(String s) {
        try {
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            return f.parse(s.substring(0, 19)).getTime();
        } catch (Exception e) { return 0L; }
    }

    /** Fills duration + real view counts for videos that have no metadata yet. */
    public static void enrichMissing(int limit) {
        if (!enabled()) return;
        java.util.List<Model.Video> need = Db.get().missingMeta(limit);
        for (int i = 0; i < need.size(); i += 50) {
            int end = Math.min(i + 50, need.size());
            StringBuilder ids = new StringBuilder();
            for (int j = i; j < end; j++) { if (ids.length() > 0) ids.append(','); ids.append(need.get(j).id); }
            try {
                String url = "https://www.googleapis.com/youtube/v3/videos?part=contentDetails,statistics&id="
                        + ids + "&key=" + Prefs.apiKey();
                JSONObject o = new JSONObject(Net.get(url));
                JSONArray items = o.optJSONArray("items");
                if (items == null) continue;
                for (int k = 0; k < items.length(); k++) {
                    JSONObject it = items.getJSONObject(k);
                    String id = it.optString("id");
                    long dur = parseDuration(it.optJSONObject("contentDetails") == null ? "" :
                            it.optJSONObject("contentDetails").optString("duration"));
                    long views = -1;
                    JSONObject st = it.optJSONObject("statistics");
                    if (st != null && st.has("viewCount")) {
                        try { views = Long.parseLong(st.optString("viewCount")); } catch (Exception ignored) {}
                    }
                    if (id.length() > 0) Db.get().updateMeta(id, dur, views);
                }
            } catch (Exception ignored) { }
        }
    }
}
