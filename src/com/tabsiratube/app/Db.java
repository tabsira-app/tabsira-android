package com.tabsiratube.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

public class Db extends SQLiteOpenHelper {
    private static Db inst;

    public static void init(Context c) {
        if (inst == null) inst = new Db(c.getApplicationContext());
    }
    public static Db get() { return inst; }

    public Db(Context c) { super(c, "tabsiratube.db", null, 12); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE channels(id TEXT PRIMARY KEY, name TEXT, handle TEXT, category TEXT, desc TEXT, subs TEXT, nt TEXT)");
        db.execSQL("CREATE TABLE videos(id TEXT PRIMARY KEY, cid TEXT, title TEXT, published INTEGER, dur INTEGER, views INTEGER, desc TEXT, nt TEXT, chname TEXT, src TEXT)");
        db.execSQL("CREATE INDEX ix_vid_cid ON videos(cid)");
        db.execSQL("CREATE INDEX ix_vid_pub ON videos(published)");
        db.execSQL("CREATE TABLE watched(vid TEXT PRIMARY KEY, at INTEGER)");
        db.execSQL("CREATE TABLE saved(vid TEXT PRIMARY KEY, at INTEGER)");
        db.execSQL("CREATE TABLE subs(cid TEXT PRIMARY KEY, at INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS views(vid TEXT PRIMARY KEY, n INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS mychannel(id TEXT PRIMARY KEY, name TEXT, handle TEXT, avatar TEXT, created INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS pending(id TEXT PRIMARY KEY, title TEXT, desc TEXT, path TEXT, is_short INTEGER, channel_id TEXT, status TEXT, reason TEXT, created INTEGER, author TEXT, is_owner INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS bans(email TEXT PRIMARY KEY, at INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS reports(id TEXT PRIMARY KEY, video_id TEXT, reason TEXT, at INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS likes(vid TEXT PRIMARY KEY, at INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS comments(id TEXT PRIMARY KEY, vid TEXT, author TEXT, body TEXT, at INTEGER, parent TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS downloads(vid TEXT PRIMARY KEY, path TEXT, bytes INTEGER, at INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS dislikes(vid TEXT PRIMARY KEY, at INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS bells(cid TEXT PRIMARY KEY, level INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS playlists(id TEXT PRIMARY KEY, name TEXT, created INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS playlist_items(pid TEXT, vid TEXT, at INTEGER, PRIMARY KEY(pid,vid))");
        db.execSQL("CREATE TABLE IF NOT EXISTS search_history(q TEXT PRIMARY KEY, at INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS watch_pos(vid TEXT PRIMARY KEY, pos INTEGER, dur INTEGER, at INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS comment_likes(cid TEXT PRIMARY KEY, at INTEGER)");
    }

    @Override public void onUpgrade(SQLiteDatabase db, int o, int n) {
        try { db.execSQL("ALTER TABLE videos ADD COLUMN nt TEXT"); } catch (Exception ignored) { }
        try { db.execSQL("ALTER TABLE videos ADD COLUMN chname TEXT"); } catch (Exception ignored) { }
        try { db.execSQL("ALTER TABLE videos ADD COLUMN src TEXT"); } catch (Exception ignored) { }
        try { db.execSQL("ALTER TABLE channels ADD COLUMN nt TEXT"); } catch (Exception ignored) { }
        try { db.execSQL("UPDATE videos SET nt=title WHERE nt IS NULL"); } catch (Exception ignored) { }
        try { db.execSQL("UPDATE channels SET nt=name WHERE nt IS NULL"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS mychannel(id TEXT PRIMARY KEY, name TEXT, handle TEXT, avatar TEXT, created INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS pending(id TEXT PRIMARY KEY, title TEXT, desc TEXT, path TEXT, is_short INTEGER, channel_id TEXT, status TEXT, reason TEXT, created INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("ALTER TABLE pending ADD COLUMN author TEXT"); } catch (Exception ignored) { }
        try { db.execSQL("ALTER TABLE pending ADD COLUMN is_owner INTEGER"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS bans(email TEXT PRIMARY KEY, at INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS reports(id TEXT PRIMARY KEY, video_id TEXT, reason TEXT, at INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS likes(vid TEXT PRIMARY KEY, at INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS comments(id TEXT PRIMARY KEY, vid TEXT, author TEXT, body TEXT, at INTEGER, parent TEXT)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS downloads(vid TEXT PRIMARY KEY, path TEXT, bytes INTEGER, at INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS dislikes(vid TEXT PRIMARY KEY, at INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS bells(cid TEXT PRIMARY KEY, level INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS playlists(id TEXT PRIMARY KEY, name TEXT, created INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS playlist_items(pid TEXT, vid TEXT, at INTEGER, PRIMARY KEY(pid,vid))"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS search_history(q TEXT PRIMARY KEY, at INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS watch_pos(vid TEXT PRIMARY KEY, pos INTEGER, dur INTEGER, at INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("CREATE TABLE IF NOT EXISTS comment_likes(cid TEXT PRIMARY KEY, at INTEGER)"); } catch (Exception ignored) { }
        try { db.execSQL("ALTER TABLE comments ADD COLUMN parent TEXT"); } catch (Exception ignored) { }
    }

    public void upsertChannel(Model.Channel c) {
        ContentValues v = new ContentValues();
        v.put("id", c.id); v.put("name", c.name); v.put("handle", c.handle);
        v.put("category", c.category); v.put("desc", c.desc); v.put("subs", c.subs);
        v.put("nt", Ar.norm(c.name));
        getWritableDatabase().insertWithOnConflict("channels", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void upsertVideo(Model.Video v) {
        ContentValues cv = new ContentValues();
        cv.put("id", v.id); cv.put("cid", v.cid); cv.put("title", v.title);
        cv.put("published", v.published); cv.put("dur", v.dur); cv.put("views", v.views);
        cv.put("desc", v.desc);
        cv.put("nt", Ar.norm(v.title));
        cv.put("chname", v.channelName == null ? "" : v.channelName);
        cv.put("src", v.id != null && v.id.startsWith("up:") ? "our" : "ext");
        getWritableDatabase().insertWithOnConflict("videos", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void updateMeta(String vid, long dur, long views) {
        ContentValues cv = new ContentValues();
        cv.put("dur", dur); cv.put("views", views);
        getWritableDatabase().update("videos", cv, "id=?", new String[]{vid});
    }

    private static Model.Video readVideo(Cursor c) {
        Model.Video v = new Model.Video();
        v.id = c.getString(c.getColumnIndexOrThrow("id"));
        v.cid = c.getString(c.getColumnIndexOrThrow("cid"));
        v.title = c.getString(c.getColumnIndexOrThrow("title"));
        v.published = c.getLong(c.getColumnIndexOrThrow("published"));
        v.dur = c.getLong(c.getColumnIndexOrThrow("dur"));
        v.views = c.getLong(c.getColumnIndexOrThrow("views"));
        v.desc = c.getString(c.getColumnIndexOrThrow("desc"));
        int si = c.getColumnIndex("src");
        v.src = si >= 0 && c.getString(si) != null ? c.getString(si) : (v.id.startsWith("up:") ? "our" : "ext");
        v.channelName = Catalog.nameOf(v.cid);
        if (v.channelName == null || v.channelName.length() == 0) {
            int ci = c.getColumnIndex("chname");
            v.channelName = ci >= 0 && c.getString(ci) != null ? c.getString(ci) : "";
        }
        return v;
    }

    public List<Model.Video> feed(String category, int offset, int limit) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c;
        if (category == null || category.equals(Catalog.CAT_ALL)) {
            c = db.rawQuery("SELECT * FROM videos ORDER BY published DESC LIMIT ? OFFSET ?", new String[]{String.valueOf(limit), String.valueOf(offset)});
        } else {
            c = db.rawQuery("SELECT v.* FROM videos v JOIN channels ch ON ch.id=v.cid WHERE ch.category=? ORDER BY v.published DESC LIMIT ? OFFSET ?",
                    new String[]{category, String.valueOf(limit), String.valueOf(offset)});
        }
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }


    /** Home grid feed: shorts live in their own row, so they never repeat in the long-video grid. */
    public List<Model.Video> feedLong(String category, int offset, int limit) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        SQLiteDatabase db = getReadableDatabase();
        String notShort = "(v.dur IS NULL OR v.dur=0 OR v.dur>60)";
        Cursor c;
        if (category == null || category.equals(Catalog.CAT_ALL)) {
            c = db.rawQuery("SELECT * FROM videos v WHERE " + notShort + " ORDER BY v.published DESC LIMIT ? OFFSET ?",
                    new String[]{String.valueOf(limit), String.valueOf(offset)});
        } else {
            c = db.rawQuery("SELECT v.* FROM videos v JOIN channels ch ON ch.id=v.cid WHERE ch.category=? AND " + notShort +
                    " ORDER BY v.published DESC LIMIT ? OFFSET ?",
                    new String[]{category, String.valueOf(limit), String.valueOf(offset)});
        }
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        mixChannels(out);
        return out;
    }

    /** No channel twice in a row: YouTube mixes the grid instead of stacking one channel's uploads. */
    private static void mixChannels(List<Model.Video> out) {
        for (int i = 1; i < out.size(); i++) {
            String prev = out.get(i - 1).cid, cur = out.get(i).cid;
            if (prev == null || cur == null || !prev.equals(cur)) continue;
            for (int j = i + 1; j < out.size(); j++) {
                String cand = out.get(j).cid;
                if (cand != null && !cand.equals(prev)) {
                    Model.Video tmp = out.get(i);
                    out.set(i, out.get(j));
                    out.set(j, tmp);
                    break;
                }
            }
        }
    }

    public int countInCategory(String category) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c;
        if (category == null || category.equals(Catalog.CAT_ALL)) {
            c = db.rawQuery("SELECT COUNT(*) FROM videos", null);
        } else {
            c = db.rawQuery("SELECT COUNT(*) FROM videos v JOIN channels ch ON ch.id=v.cid WHERE ch.category=?", new String[]{category});
        }
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public List<Model.Video> byChannel(String cid, int limit) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM videos WHERE cid=? ORDER BY published DESC LIMIT ?",
                new String[]{cid, String.valueOf(limit)});
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }

    /** Every word must match (title, description or channel name); title hits come first. */
    /** The signed-in user's own channel, or null. One channel per user. */
    public Model.Channel myChannel() {
        Cursor c = getReadableDatabase().rawQuery("SELECT id,name,handle FROM mychannel LIMIT 1", null);
        Model.Channel ch = null;
        if (c.moveToFirst()) {
            ch = new Model.Channel(c.getString(0), c.getString(1), c.getString(2), "");
            ch.handle = c.getString(2);
        }
        c.close();
        return ch;
    }

    public void saveMyChannel(String name, String avatar) {
        String handle = "@" + Ar.norm(name).replace(" ", "");
        ContentValues v = new ContentValues();
        v.put("id", "mine");
        v.put("name", name);
        v.put("handle", handle);
        v.put("avatar", avatar == null ? "" : avatar);
        v.put("created", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("mychannel", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Publishing is immediate: the shar'i checkbox is the gate, so the video goes straight into the feed. */
    public void addPending(String title, String desc, String path, boolean isShort, String channelId) {
        addPending(title, desc, path, isShort, channelId, "", false);
    }

    public void addPending(String title, String desc, String path, boolean isShort, String channelId, String author, boolean owner) {
        ContentValues v = new ContentValues();
        v.put("id", "u" + System.currentTimeMillis());
        v.put("title", title);
        v.put("desc", desc == null ? "" : desc);
        v.put("path", path == null ? "" : path);
        v.put("is_short", isShort ? 1 : 0);
        v.put("channel_id", channelId == null ? "" : channelId);
        v.put("status", "approved");
        v.put("author", author == null ? "" : author);
        v.put("is_owner", owner ? 1 : 0);
        v.put("reason", "");
        v.put("created", System.currentTimeMillis());
        String id = v.getAsString("id");
        getWritableDatabase().insert("pending", null, v);
        // Owner uploads get cid "admin" so the home page can pin them for everyone.
        Model.Video vid = new Model.Video();
        vid.id = "up:" + id;
        vid.cid = owner ? "admin" : "mine";
        vid.title = title;
        vid.desc = desc == null ? "" : desc;
        vid.published = System.currentTimeMillis();
        vid.dur = isShort ? 30 : 0;
        upsertVideo(vid);
    }

    /** Owner-published videos, pinned at the top of everyone's home feed. */
    public List<Model.Video> adminVideos(int limit) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM videos WHERE cid='admin' ORDER BY published DESC LIMIT ?", new String[]{String.valueOf(limit)});
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }

    /** Local file path (or content URI) of an upload, for the player. */
    public String uploadPath(String id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT path FROM pending WHERE id=?", new String[]{id});
        String p = c.moveToFirst() ? c.getString(0) : null;
        c.close();
        return p;
    }

    public void deleteUpload(String id) {
        getWritableDatabase().delete("pending", "id=?", new String[]{id});
        getWritableDatabase().delete("videos", "id=?", new String[]{"up:" + id});
    }

    /** One like per device account per video: the row either exists or it does not. */
    public boolean isLiked(String vid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM likes WHERE vid=?", new String[]{vid});
        boolean b = c.moveToFirst();
        c.close();
        return b;
    }

    /** Returns true when the video ends up liked. */
    public boolean toggleLike(String vid) {
        if (isLiked(vid)) {
            getWritableDatabase().delete("likes", "vid=?", new String[]{vid});
            return false;
        }
        ContentValues v = new ContentValues();
        v.put("vid", vid);
        v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("likes", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        return true;
    }

    public int likeCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM likes", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }


    // ---- dislike: one per device, and it cancels a like ----
    public boolean isDisliked(String vid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM dislikes WHERE vid=?", new String[]{vid});
        boolean b = c.moveToFirst();
        c.close();
        return b;
    }

    public boolean toggleDislike(String vid) {
        if (isDisliked(vid)) {
            getWritableDatabase().delete("dislikes", "vid=?", new String[]{vid});
            return false;
        }
        getWritableDatabase().delete("likes", "vid=?", new String[]{vid});
        ContentValues v = new ContentValues();
        v.put("vid", vid); v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("dislikes", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        return true;
    }

    public int dislikeCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM dislikes", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    // ---- notification bell per subscribed channel: 0 none, 1 personalised, 2 all ----
    public int bell(String cid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT level FROM bells WHERE cid=?", new String[]{cid});
        int n = c.moveToFirst() ? c.getInt(0) : 2;
        c.close();
        return n;
    }

    public void setBell(String cid, int level) {
        ContentValues v = new ContentValues();
        v.put("cid", cid); v.put("level", level);
        getWritableDatabase().insertWithOnConflict("bells", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ---- replies: a comment with a parent id renders indented under it ----
    public void addReply(String vid, String author, String body, String parentId) {
        ContentValues v = new ContentValues();
        v.put("id", "c" + System.currentTimeMillis() + "-" + Math.abs(body.hashCode() % 1000));
        v.put("vid", vid);
        v.put("author", author == null ? "" : author);
        v.put("body", body == null ? "" : body);
        v.put("at", System.currentTimeMillis());
        v.put("parent", parentId);
        getWritableDatabase().insert("comments", null, v);
    }

    /** Every local comment for a video with its id and parent, newest first. */
    public List<String[]> commentRows(String vid) {
        List<String[]> out = new ArrayList<String[]>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,author,body,at,parent FROM comments WHERE vid=? ORDER BY at DESC", new String[]{vid});
        while (c.moveToNext()) {
            out.add(new String[]{c.getString(0), c.getString(1), c.getString(2), "" + c.getLong(3),
                    c.getString(4) == null ? "" : c.getString(4)});
        }
        c.close();
        return out;
    }

    public boolean isCommentLiked(String id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM comment_likes WHERE cid=?", new String[]{id});
        boolean b = c.moveToFirst();
        c.close();
        return b;
    }

    public boolean toggleCommentLike(String id) {
        if (isCommentLiked(id)) {
            getWritableDatabase().delete("comment_likes", "cid=?", new String[]{id});
            return false;
        }
        ContentValues v = new ContentValues();
        v.put("cid", id); v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("comment_likes", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        return true;
    }

    public void deleteCommentById(String id) {
        getWritableDatabase().delete("comments", "id=?", new String[]{id});
    }

    // ---- search history ----
    public void addSearch(String q) {
        if (q == null) return;
        String t = q.trim();
        if (t.length() < 2) return;
        ContentValues v = new ContentValues();
        v.put("q", t); v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("search_history", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<String> searchHistory(int limit) {
        List<String> out = new ArrayList<String>();
        Cursor c = getReadableDatabase().rawQuery("SELECT q FROM search_history ORDER BY at DESC LIMIT ?", new String[]{"" + limit});
        while (c.moveToNext()) out.add(c.getString(0));
        c.close();
        return out;
    }

    public void clearHistory() {
        getWritableDatabase().delete("watched", null, null);
    }

    public void clearSearchHistory() {
        getWritableDatabase().delete("search_history", null, null);
    }

    // ---- playlists ----
    public List<String[]> playlists() {
        List<String[]> out = new ArrayList<String[]>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id,name FROM playlists ORDER BY created DESC", null);
        while (c.moveToNext()) out.add(new String[]{c.getString(0), c.getString(1)});
        c.close();
        return out;
    }

    public String createPlaylist(String name) {
        String id = "p" + System.currentTimeMillis();
        ContentValues v = new ContentValues();
        v.put("id", id); v.put("name", name); v.put("created", System.currentTimeMillis());
        getWritableDatabase().insert("playlists", null, v);
        return id;
    }

    public void addToPlaylist(String pid, String vid) {
        ContentValues v = new ContentValues();
        v.put("pid", pid); v.put("vid", vid); v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("playlist_items", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public boolean inPlaylist(String pid, String vid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM playlist_items WHERE pid=? AND vid=?", new String[]{pid, vid});
        boolean b = c.moveToFirst();
        c.close();
        return b;
    }

    public List<Model.Video> playlistVideos(String pid, int limit) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT v.* FROM playlist_items i JOIN videos v ON v.id=i.vid WHERE i.pid=? ORDER BY i.at DESC LIMIT ?",
                new String[]{pid, "" + limit});
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }

    public void addComment(String vid, String author, String body) {
        ContentValues v = new ContentValues();
        v.put("id", "c" + System.currentTimeMillis() + "-" + Math.abs(body.hashCode() % 1000));
        v.put("vid", vid);
        v.put("author", author == null ? "" : author);
        v.put("body", body == null ? "" : body);
        v.put("at", System.currentTimeMillis());
        getWritableDatabase().insert("comments", null, v);
    }

    public List<Model.Comment> localComments(String vid) {
        List<Model.Comment> out = new ArrayList<Model.Comment>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT author,body,at FROM comments WHERE vid=? ORDER BY at DESC", new String[]{vid});
        while (c.moveToNext()) {
            Model.Comment cm = new Model.Comment();
            cm.author = c.getString(0);
            cm.text = c.getString(1);
            cm.when = Ui.ago(c.getLong(2));
            out.add(cm);
        }
        c.close();
        return out;
    }

    public void deleteComment(String vid, String body) {
        getWritableDatabase().delete("comments", "vid=? AND body=?", new String[]{vid, body});
    }

    /** Downloads are kept until the user deletes them; nothing removes them automatically. */
    public void addDownload(String vid, String path, long bytes) {
        ContentValues v = new ContentValues();
        v.put("vid", vid);
        v.put("path", path);
        v.put("bytes", bytes);
        v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("downloads", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public boolean isDownloaded(String vid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM downloads WHERE vid=?", new String[]{vid});
        boolean b = c.moveToFirst();
        c.close();
        return b;
    }

    public String downloadPath(String vid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT path FROM downloads WHERE vid=?", new String[]{vid});
        String p = c.moveToFirst() ? c.getString(0) : null;
        c.close();
        return p;
    }

    public void deleteDownload(String vid) {
        String p = downloadPath(vid);
        if (p != null && p.length() > 0) { try { new java.io.File(p).delete(); } catch (Exception ignored) { } }
        getWritableDatabase().delete("downloads", "vid=?", new String[]{vid});
    }

    /** Downloaded videos, newest first, with their size for the «التحميلات» list. */
    public List<String[]> downloads() {
        List<String[]> out = new ArrayList<String[]>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT d.vid, d.bytes, IFNULL(v.title,''), IFNULL(v.dur,0) FROM downloads d "
                + "LEFT JOIN videos v ON v.id=d.vid ORDER BY d.at DESC", null);
        while (c.moveToNext()) {
            out.add(new String[]{c.getString(0), String.valueOf(c.getLong(1)), c.getString(2), String.valueOf(c.getLong(3))});
        }
        c.close();
        return out;
    }

    public void ban(String email) {
        if (email == null || email.length() == 0) return;
        ContentValues v = new ContentValues();
        v.put("email", email.toLowerCase());
        v.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("bans", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public boolean isBanned(String email) {
        if (email == null) return false;
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM bans WHERE email=?", new String[]{email.toLowerCase()});
        boolean b = c.moveToFirst();
        c.close();
        return b;
    }

    public void report(String videoId, String reason) {
        ContentValues v = new ContentValues();
        v.put("id", "r" + System.currentTimeMillis());
        v.put("video_id", videoId);
        v.put("reason", reason == null ? "" : reason);
        v.put("at", System.currentTimeMillis());
        getWritableDatabase().insert("reports", null, v);
    }

    public List<String[]> reports() {
        List<String[]> out = new ArrayList<String[]>();
        Cursor c = getReadableDatabase().rawQuery("SELECT id,video_id,reason FROM reports ORDER BY at DESC", null);
        while (c.moveToNext()) out.add(new String[]{c.getString(0), c.getString(1), c.getString(2)});
        c.close();
        return out;
    }

    public void clearReport(String id) {
        getWritableDatabase().delete("reports", "id=?", new String[]{id});
    }

    public List<Model.Pending> pendingList(String status) {
        List<Model.Pending> out = new ArrayList<Model.Pending>();
        Model.Channel mine = myChannel();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT id,title,desc,path,is_short,status,reason,created,IFNULL(author,''),IFNULL(is_owner,0) FROM pending WHERE status=? ORDER BY created DESC",
                new String[]{status == null ? "pending" : status});
        while (c.moveToNext()) {
            Model.Pending p = new Model.Pending();
            p.id = c.getString(0); p.title = c.getString(1); p.desc = c.getString(2); p.path = c.getString(3);
            p.isShort = c.getInt(4) == 1; p.status = c.getString(5); p.reason = c.getString(6); p.created = c.getLong(7);
            p.author = c.getString(8);
            p.isOwner = c.getInt(9) == 1;
            p.channelId = mine == null ? "" : mine.id;
            p.channelName = mine == null ? "قناتك" : mine.name;
            out.add(p);
        }
        c.close();
        return out;
    }

    public void reviewPending(String id, String status, String reason) {
        ContentValues v = new ContentValues();
        v.put("status", status);
        v.put("reason", reason == null ? "" : reason);
        getWritableDatabase().update("pending", v, "id=?", new String[]{id});
    }

    public List<Model.Video> search(String q, int limit) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        String nq = Ar.norm(q);
        if (nq.length() == 0) return out;
        String[] raw = q.trim().split("\\s+");
        StringBuilder where = new StringBuilder("1=1");
        java.util.List<String> args = new java.util.ArrayList<String>();
        for (String w : raw) {
            String n = Ar.norm(w);
            if (n.length() == 0) continue;
            where.append(" AND (IFNULL(v.nt,'') LIKE ? OR IFNULL(v.desc,'') LIKE ? OR IFNULL(ch.nt,'') LIKE ?)");
            args.add("%" + n + "%");
            args.add("%" + w + "%");
            args.add("%" + n + "%");
        }
        args.add("%" + nq + "%");
        args.add(String.valueOf(limit));
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT v.* FROM videos v LEFT JOIN channels ch ON ch.id=v.cid WHERE " + where
                + " ORDER BY (CASE WHEN IFNULL(v.nt,'') LIKE ? THEN 0 ELSE 1 END), v.published DESC LIMIT ?",
                args.toArray(new String[0]));
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }

    public List<Model.Channel> searchChannels(String q) {
        List<Model.Channel> out = new ArrayList<Model.Channel>();
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM channels WHERE nt LIKE ? OR name LIKE ? OR handle LIKE ?",
                new String[]{"%" + Ar.norm(q) + "%", "%" + q + "%", "%" + q + "%"});
        while (c.moveToNext()) {
            Model.Channel ch = new Model.Channel();
            ch.id = c.getString(0); ch.name = c.getString(1); ch.handle = c.getString(2);
            ch.category = c.getString(3); ch.desc = c.getString(4); ch.subs = c.getString(5);
            out.add(ch);
        }
        c.close();
        return out;
    }

    public Model.Video video(String id) {
        Cursor c = getReadableDatabase().rawQuery("SELECT * FROM videos WHERE id=?", new String[]{id});
        Model.Video v = null;
        if (c.moveToNext()) v = readVideo(c);
        c.close();
        return v;
    }

    /** How far into a video the viewer got, so cards can show the red progress line like YouTube. */
    public void setPos(String vid, int pos, int dur) {
        if (vid == null || dur <= 0) return;
        ContentValues cv = new ContentValues();
        cv.put("vid", vid); cv.put("pos", pos); cv.put("dur", dur); cv.put("at", System.currentTimeMillis());
        try { getWritableDatabase().insertWithOnConflict("watch_pos", null, cv, SQLiteDatabase.CONFLICT_REPLACE); } catch (Exception ignored) { }
    }

    /** {pos, dur} for a video, or null when it was never played. */
    public int[] pos(String vid) {
        if (vid == null) return null;
        Cursor c = null;
        try {
            c = getReadableDatabase().rawQuery("SELECT pos,dur FROM watch_pos WHERE vid=?", new String[]{vid});
            if (c.moveToFirst()) return new int[]{c.getInt(0), c.getInt(1)};
        } catch (Exception ignored) { } finally { if (c != null) c.close(); }
        return null;
    }

    public void markWatched(String vid) {
        ContentValues cv = new ContentValues();
        cv.put("vid", vid); cv.put("at", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("watched", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void toggleSaved(String vid) {
        SQLiteDatabase db = getWritableDatabase();
        if (isSaved(vid)) db.delete("saved", "vid=?", new String[]{vid});
        else {
            ContentValues cv = new ContentValues();
            cv.put("vid", vid); cv.put("at", System.currentTimeMillis());
            db.insertWithOnConflict("saved", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public boolean isSaved(String vid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM saved WHERE vid=?", new String[]{vid});
        boolean b = c.moveToNext();
        c.close();
        return b;
    }

    public List<Model.Video> savedList() {
        return joinList("SELECT v.* FROM videos v JOIN saved s ON s.vid=v.id ORDER BY s.at DESC");
    }

    public List<Model.Video> likedList() {
        List<Model.Video> out = new ArrayList<Model.Video>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT v.* FROM videos v JOIN likes l ON l.vid=v.id ORDER BY l.at DESC", null);
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }

    public List<Model.Video> historyList() {
        return joinList("SELECT v.* FROM videos v JOIN watched w ON w.vid=v.id ORDER BY w.at DESC LIMIT 200");
    }

    private List<Model.Video> joinList(String sql) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        Cursor c = getReadableDatabase().rawQuery(sql, null);
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }

    public void toggleSub(String cid) {
        SQLiteDatabase db = getWritableDatabase();
        if (isSub(cid)) db.delete("subs", "cid=?", new String[]{cid});
        else {
            ContentValues cv = new ContentValues();
            cv.put("cid", cid); cv.put("at", System.currentTimeMillis());
            db.insertWithOnConflict("subs", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        }
    }

    public boolean isSub(String cid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT 1 FROM subs WHERE cid=?", new String[]{cid});
        boolean b = c.moveToNext();
        c.close();
        return b;
    }

    public List<Model.Channel> subChannels() {
        List<Model.Channel> out = new ArrayList<Model.Channel>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT ch.* FROM channels ch JOIN subs s ON s.cid=ch.id ORDER BY s.at DESC", null);
        while (c.moveToNext()) {
            Model.Channel ch = new Model.Channel();
            ch.id = c.getString(0); ch.name = c.getString(1); ch.handle = c.getString(2);
            ch.category = c.getString(3); ch.desc = c.getString(4); ch.subs = c.getString(5);
            out.add(ch);
        }
        c.close();
        return out;
    }

    public int videoCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM videos", null);
        int n = c.moveToNext() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public void clearCache() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete("videos", null, null);
        db.delete("channels", null, null);
        Prefs.setLastRefresh(0L);
    }

    /** Videos with duration metadata still missing (newest first), for API enrichment. */
    public List<Model.Video> missingMeta(int limit) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM videos WHERE dur IS NULL OR dur=0 ORDER BY published DESC LIMIT ?",
                new String[]{String.valueOf(limit)});
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }

    /** Shorts: any video of 60 seconds or less. */
    public List<Model.Video> shorts(int limit) {
        List<Model.Video> out = new ArrayList<Model.Video>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT * FROM videos WHERE dur>0 AND dur<=60 ORDER BY published DESC LIMIT ?",
                new String[]{String.valueOf(limit)});
        while (c.moveToNext()) out.add(readVideo(c));
        c.close();
        return out;
    }

    public int videoCount2() { return videoCount(); }

    public void setViews(String vid, long n) {
        ContentValues cv = new ContentValues();
        cv.put("vid", vid); cv.put("n", n);
        getWritableDatabase().insertWithOnConflict("views", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    /** Cached count for one video, or -1 when we have no row. */
    public long viewsOf(String vid) {
        Cursor c = getReadableDatabase().rawQuery("SELECT n FROM views WHERE vid=?", new String[]{vid});
        long n = -1;
        if (c.moveToFirst()) n = c.getLong(0);
        c.close();
        return n;
    }
}
