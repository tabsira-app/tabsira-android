package com.tabsiratube.app;

import android.content.Context;
import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.StringReader;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Pulls the public YouTube RSS feeds of the whitelisted channels into the local cache. */
public class Feed {

    public interface Done { void onDone(int channels, int videos, String error); }

    public static String thumb(String vid) {
        return "https://i.ytimg.com/vi/" + vid + "/mqdefault.jpg";
    }

    /** YouTube's own 1080x1920 portrait poster for a Short. #s916 marks it as a vertical poster. */
    public static String thumbShorts(String vid) {
        return "https://i.ytimg.com/vi/" + vid + "/oardefault.jpg#s916";
    }

    private static long parseDate(String s) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            return f.parse(s.substring(0, 19)).getTime();
        } catch (Exception e) { return 0L; }
    }

    public static List<Model.Video> parse(String xml, String cid) throws Exception {
        XmlPullParser p = Xml.newPullParser();
        p.setInput(new StringReader(xml));
        List<Model.Video> out = new ArrayList<Model.Video>();
        Model.Video v = null;
        int ev;
        while ((ev = p.next()) != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                String tag = p.getName();
                if ("entry".equals(tag)) {
                    v = new Model.Video();
                    v.cid = cid;
                } else if (v != null) {
                    if ("videoId".equals(tag)) v.id = p.nextText().trim();
                    else if ("title".equals(tag) && v.title.length() == 0) v.title = p.nextText().trim();
                    else if ("published".equals(tag)) v.published = parseDate(p.nextText().trim());
                    else if ("description".equals(tag)) v.desc = p.nextText();
                    else if ("statistics".equals(tag)) {
                        String s = p.getAttributeValue(null, "views");
                        if (s != null) { try { v.views = Long.parseLong(s.trim()); } catch (Exception ignored) {} }
                    }
                }
            } else if (ev == XmlPullParser.END_TAG && "entry".equals(p.getName())) {
                if (v != null && v.id.length() > 0) out.add(v);
                v = null;
            }
        }
        return out;
    }

    public static void refresh(final Context ctx, final Done done) {
        Threads.io().execute(new Runnable() {
            public void run() {
                int okCh = 0, nVid = 0;
                StringBuilder err = new StringBuilder();
                // The server-side catalogue first: it is the path that scales to millions of videos.
                try {
                    int pulled = Remote.pull(600);
                    if (pulled > 0) {
                        nVid += pulled;
                        okCh = Catalog.channels().size();
                        Prefs.setLastRefresh(System.currentTimeMillis());
                    }
                } catch (Exception ignored) { }
                if (nVid > 0) {
                    // Fill real durations for the newest rows so badges and the Shorts row have data.
                    if (Api.enabled()) { try { Api.enrichRecent(ctx, 150); } catch (Exception ignored) { } }
                    final int a0 = okCh, b1 = nVid;
                    Threads.main().post(new Runnable() {
                        public void run() { if (done != null) done.onDone(a0, b1, ""); }
                    });
                    return;
                }
                if (Api.enabled()) {
                    try {
                        int got = Api.bulkFetch(4);
                        if (got > 0) {
                            Prefs.setLastRefresh(System.currentTimeMillis());
                            final int b0 = got;
                            Threads.main().post(new Runnable() {
                                public void run() { if (done != null) done.onDone(Catalog.channels().size(), b0, ""); }
                            });
                            return;
                        }
                    } catch (Exception ignored) { }
                }
                for (Model.Channel ch : Catalog.channels()) {
                    try {
                        String xml = Net.get("https://www.youtube.com/feeds/videos.xml?channel_id=" + ch.id);
                        List<Model.Video> vids = parse(xml, ch.id);
                        if (vids.isEmpty()) { okCh++; Db.get().upsertChannel(ch); continue; }
                        Db.get().upsertChannel(ch);
                        for (Model.Video v : vids) { Db.get().upsertVideo(v); nVid++; }
                        okCh++;
                    } catch (Exception e) {
                        if (err.length() < 200) err.append(ch.name).append(": ").append(e.getClass().getSimpleName()).append(" ");
                    }
                }
                Prefs.setLastRefresh(System.currentTimeMillis());
                if (Prefs.apiKey().length() > 10) {
                    try { Api.enrichRecent(ctx, 120); } catch (Exception ignored) { }
                }
                final int a = okCh, b = nVid;
                final String e2 = err.toString();
                Threads.main().post(new Runnable() {
                    public void run() { if (done != null) done.onDone(a, b, e2); }
                });
            }
        });
    }
}
