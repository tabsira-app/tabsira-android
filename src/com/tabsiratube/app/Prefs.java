package com.tabsiratube.app;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static SharedPreferences sp;
    public static void init(Context c) {
        if (sp == null) sp = c.getApplicationContext().getSharedPreferences("tabsiratube", Context.MODE_PRIVATE);
    }
    public static final String DEFAULT_KEY = "AIzaSyAz5UBVmmCmhJfFbM34uuzJeT25GsRoIQo";
    public static String apiKey() { return sp.getString("api_key", DEFAULT_KEY); }
    public static void setApiKey(String k) { sp.edit().putString("api_key", k == null ? "" : k.trim()).apply(); }
    public static long lastRefresh() { return sp.getLong("last_refresh", 0L); }
    public static void setLastRefresh(long t) { sp.edit().putLong("last_refresh", t).apply(); }
    /** Writes the dark default once: the app opens dark, and the user can switch to light in settings. */
    public static void ensureDefaultTheme() {
        if (sp == null) return;
        if (!sp.contains("theme")) sp.edit().putString("theme", "dark").apply();
        // One-time move to the dark default for installs that still carry the old light default;
        // after this the user's own choice in settings wins.
        if (!sp.getBoolean("theme_migrated_dark", false)) {
            sp.edit().putString("theme", "dark").putBoolean("theme_migrated_dark", true).apply();
        }
    }
    public static String themeMode() { return sp.getString("theme", "dark"); }
    public static void setThemeMode(String m) { sp.edit().putString("theme", m).apply(); }
    public static boolean darkTheme(android.content.Context c) {
        String m = themeMode();
        if ("dark".equals(m)) return true;
        if ("light".equals(m)) return false;
        int ui = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        return ui == android.content.res.Configuration.UI_MODE_NIGHT_YES;
    }
    public static float fontScale() {
        try { return sp.getFloat("font_scale", 1f); } catch (Exception e) { return 1f; }
    }

    public static void setFontScale(float f) { sp.edit().putFloat("font_scale", f).apply(); }

    public static String lastPlayError() { return sp.getString("last_play_error", ""); }
    public static void setLastPlayError(String v) { sp.edit().putString("last_play_error", v == null ? "" : v).apply(); }
    public static String quality() { return sp.getString("quality", "360"); }
    public static void setQuality(String q) { sp.edit().putString("quality", q == null ? "360" : q).apply(); }
    public static String accountEmail() { return sp.getString("email", ""); }
    public static void setAccountEmail(String e) { sp.edit().putString("email", e == null ? "" : e).apply(); }
    public static String accountName() { return sp.getString("name", ""); }
    public static String accountSub() { return sp.getString("sub", ""); }
    public static String accountPicture() { return sp.getString("picture", ""); }
    public static boolean signedIn() { return accountSub().length() > 0; }
    /** The four owner addresses. Mirrors is_owner_email() in supabase/schema_publishing.sql. */
    /** How far into the server catalogue the feed has already pulled. */
    public static int remoteOffset() { return sp.getInt("remote_offset", 0); }
    public static void setRemoteOffset(int n) { sp.edit().putInt("remote_offset", n).apply(); }
    public static boolean welcomed() { return sp.getBoolean("welcomed", false); }
    public static void setWelcomed(boolean b) { sp.edit().putBoolean("welcomed", b).apply(); }
    /** Version code the user answered «لاحقًا» to, so the alert does not nag on every launch. */
    /** Stream worker base URL, e.g. https://tabsiratube-stream.example.workers.dev */
    public static String streamBase() { return sp.getString("stream_base", ""); }
    public static void setStreamBase(String b) { sp.edit().putString("stream_base", b == null ? "" : b).apply(); }
    /** True when the browser sign-in was started from the publish button. */
    public static boolean pendingPublish() { return sp.getBoolean("pending_publish", false); }
    public static void setPendingPublish(boolean b) { sp.edit().putBoolean("pending_publish", b).apply(); }
    public static int updateSkippedCode() { return sp.getInt("update_skipped", 0); }
    public static void setUpdateSkippedCode(int c) { sp.edit().putInt("update_skipped", c).apply(); }
    public static long notifySeen() { return sp.getLong("notify_seen", 0L); }
    public static void setNotifySeen(long t) { sp.edit().putLong("notify_seen", t).apply(); }

    public static String channelAvatar() { return sp.getString("ch_avatar", ""); }
    public static String channelBanner() { return sp.getString("ch_banner", ""); }
    /** Values are "avatars:<n>" / "banners:<n>" from the drawn preset set. */
    public static int artIndex(String v) {
        try { return Integer.parseInt(v.substring(v.indexOf(':') + 1)); } catch (Exception e) { return -1; }
    }
    public static void setChannelArt(String avatar, String banner) {
        sp.edit().putString("ch_avatar", avatar == null ? "" : avatar)
          .putString("ch_banner", banner == null ? "" : banner).apply();
    }
    public static boolean isOwner() {
        String e = accountEmail().toLowerCase();
        return e.equals("yousseformer.8080@gmail.com") || e.equals("yousseformer.6060@gmail.com")
            || e.equals("yousseformer.1010@gmail.com") || e.equals("yousseformer.8181@gmail.com");
    }
    public static void setAccount(String email, String name, String sub, String picture) {
        sp.edit().putString("email", email).putString("name", name)
          .putString("sub", sub).putString("picture", picture).apply();
    }
    public static void clearAccount() {
        sp.edit().remove("email").remove("name").remove("sub").remove("picture").remove("access_token").remove("scopes").apply();
    }
    public static String scopes() { return sp.getString("scopes", ""); }
    public static void setScopes(String s) { sp.edit().putString("scopes", s == null ? "" : s).apply(); }
    public static boolean analyticsConnected() { return scopes().contains("yt-analytics.readonly"); }
    public static void setAccessToken(String t) { sp.edit().putString("access_token", t == null ? "" : t).apply(); }
    public static String accessToken() { return sp.getString("access_token", ""); }
    public static void setAuthPending(String v, String st) { sp.edit().putString("pkce_v", v).putString("pkce_s", st).apply(); }
    public static String authVerifier() { return sp.getString("pkce_v", ""); }
    public static String authState() { return sp.getString("pkce_s", ""); }
    public static void clearAuthPending() { sp.edit().remove("pkce_v").remove("pkce_s").apply(); }
}
