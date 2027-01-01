package com.tabsiratube.app;

public class Model {
    public static class Channel {
        public String id = "", name = "", handle = "", category = "", desc = "", subs = "";
        public Channel() {}
        public Channel(String id, String name, String handle, String category) {
            this.id = id; this.name = name; this.handle = handle; this.category = category;
        }
    }
    public static class Video {
        public String id = "", cid = "", title = "", desc = "", channelName = "";
        /** "our" for uploads made inside the app, "ext" for channels we index from outside. */
        public String src = "ext";
        public long published = 0L;
        public long views = -1L;
        public long dur = 0L;
    }
    /** A user upload waiting for the owner's review (or already reviewed). */
    public static class Pending {
        public String id = "", title = "", desc = "", path = "", status = "pending", reason = "";
        public String channelId = "", channelName = "", author = "";
        public boolean isOwner = false;
        public boolean isShort = false;
        public long created = 0L;
    }
    public static class Comment {
        public String author = "", text = "", when = "";
    }
}
