package com.tabsiratube.app;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Base64;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Google Sign-In for an installed Android app using the authorization-code flow with PKCE,
 * run in the system browser (no Play Services dependency, works on Android 5+).
 *
 * The OAuth client is an "Android" client, so the redirect scheme is the reverse client id and
 * no client secret is involved: PKCE protects the exchange.
 */
public class Auth {
    /**
     * Web-type OAuth client (the Android client type is rejected for a browser flow). The redirect
     * scheme is the reverse of the client id, and there is no client secret: PKCE protects the code.
     */
    // Filled in from the Android OAuth client once its custom URI scheme is enabled in the console.
    public static final String CLIENT_ID =
        "981017990473-48j9kt04btffsu9jjp7cvhdkceoqr7va.apps.googleusercontent.com";
    /** The app's own scheme: the worker's /oauth.html page bounces the Google code back here. */
    private static final String SCHEME = "com.tabsiratube.app";
    /** Reversed client id scheme the Android OAuth client is registered with. */
    private static final String CLIENT_SCHEME =
        "com.googleusercontent.apps.981017990473-48j9kt04btffsu9jjp7cvhdkceoqr7va";
    /** Must match the redirect URI registered on the OAuth client (https on our own worker). */
    public static String redirect() {
        String base = Stream.base();
        if (base.length() > 0) return base + "/oauth.html";
        return CLIENT_SCHEME + ":/oauth2redirect";
    }

    public interface Done { void run(boolean ok, String message); }

    private static String b64(byte[] b) {
        return Base64.encodeToString(b, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
    }

    private static String random(int n) {
        byte[] r = new byte[n];
        new SecureRandom().nextBytes(r);
        return b64(r);
    }

    private static String challenge(String verifier) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return b64(md.digest(verifier.getBytes("US-ASCII")));
        } catch (Exception e) { return ""; }
    }

    /** Opens the Google consent page in the user's browser. */
    public static final int REQ_ACCOUNTS = 4102;

    /**
     * Google sign-in through the device's own Google account, the way older Android apps do it:
     * Android asks the user for permission itself and the system consent screen finishes the job.
     * No OAuth client id and no browser round-trip, so it works on Android 8.1 with an old WebView.
     */
    public static void signInGoogle(final android.app.Activity a, final Done done) {
        if (android.os.Build.VERSION.SDK_INT >= 23
                && a.checkSelfPermission("android.permission.GET_ACCOUNTS")
                   != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{"android.permission.GET_ACCOUNTS"}, REQ_ACCOUNTS);
            return;
        }
        android.accounts.AccountManager am = android.accounts.AccountManager.get(a);
        android.accounts.Account[] accs;
        try { accs = am.getAccountsByType("com.google"); } catch (Exception e) { accs = new android.accounts.Account[0]; }
        if (accs.length == 0) {
            if (done != null) done.run(false, "مفيش حساب جوجل على الجهاز — ضيفه من إعدادات أندرويد.");
            return;
        }
        final android.accounts.Account acc = accs[0];
        final android.accounts.AccountManager mgr = am;
        final android.app.Activity act = a;
        try {
            mgr.getAuthToken(acc,
                    "oauth2:https://www.googleapis.com/auth/userinfo.email https://www.googleapis.com/auth/userinfo.profile",
                    null, act, new android.accounts.AccountManagerCallback<android.os.Bundle>() {
                        public void run(android.accounts.AccountManagerFuture<android.os.Bundle> f) {
                            String token = null;
                            try { token = f.getResult().getString(android.accounts.AccountManager.KEY_AUTHTOKEN); } catch (Exception ignored) { }
                            if (token == null || token.length() == 0) {
                                if (done != null) done.run(false, "جوجل ما وافقش على الطلب.");
                                return;
                            }
                            fetchProfile(act, token, done);
                        }
                    }, null);
        } catch (Exception e) {
            if (done != null) done.run(false, "مش قادر أوصل لحساب جوجل: " + e.getClass().getSimpleName());
        }
    }

    /** Reads the name, email and picture for the token the system handed back. */
    private static void fetchProfile(final android.app.Activity a, final String token, final Done done) {
        new Thread(new Runnable() {
            public void run() {
                String email = "", name = "", picture = "", sub = "";
                try {
                    java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(
                            "https://www.googleapis.com/oauth2/v3/userinfo").openConnection();
                    c.setRequestProperty("Authorization", "Bearer " + token);
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(20000);
                    java.io.InputStream in = c.getInputStream();
                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                    in.close();
                    org.json.JSONObject j = new org.json.JSONObject(bo.toString("UTF-8"));
                    email = j.optString("email", "");
                    name = j.optString("name", "");
                    picture = j.optString("picture", "");
                    sub = j.optString("sub", "");
                } catch (Exception ignored) { }
                final String e2 = email, n2 = name, p2 = picture, s2 = sub;
                if (e2.length() == 0) {
                    if (done != null) a.runOnUiThread(new Runnable() { public void run() { done.run(false, "جوجل رجّع توكن بس من غير بيانات حساب."); } });
                    return;
                }
                Prefs.setAccount(e2, n2, s2, p2);
                if (done != null) a.runOnUiThread(new Runnable() { public void run() { done.run(true, e2); } });
            }
        }).start();
    }

    public static void signIn(Context c) { signInScoped(c, "openid email profile"); }

    /** Studio/analytics: read-only access to the channel's own reports. */
    public static void signInAnalytics(Context c) {
        signInScoped(c, "openid email profile"
                + " https://www.googleapis.com/auth/yt-analytics.readonly"
                + " https://www.googleapis.com/auth/youtube.readonly");
    }

    public static void signInScoped(Context c, String scopes) {
        String verifier = random(48);
        String state = random(16);
        Prefs.setAuthPending(verifier, state);
        String url = "https://accounts.google.com/o/oauth2/v2/auth"
            + "?client_id=" + enc(CLIENT_ID)
            + "&redirect_uri=" + enc(redirect())
            + "&response_type=code"
            + "&scope=" + enc(scopes)
            + "&code_challenge=" + enc(challenge(verifier))
            + "&code_challenge_method=S256"
            + "&state=" + enc(state)
            + "&prompt=select_account";
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // Chrome Custom Tab extras: the consent page opens inside a tab that belongs to the app,
        // so the redirect comes straight back here instead of landing in a random browser tab.
        i.putExtra("android.support.customtabs.extra.EXTRA_ENABLE_INSTANT_APPS", true);
        i.putExtra("android.support.customtabs.extra.SESSION", (android.os.Bundle) null);
        i.putExtra("com.android.browser.application_id", c.getPackageName());
        try { c.startActivity(i); }
        catch (Exception e) { android.widget.Toast.makeText(c, "مفيش متصفح على الجهاز.", android.widget.Toast.LENGTH_LONG).show(); }
    }

    public static void signOut() {
        Prefs.clearAccount();
    }

    /** True when this intent is the OAuth redirect coming back to us. */
    public static boolean isRedirect(Intent i) {
        Uri u = i == null ? null : i.getData();
        return u != null && (SCHEME.equals(u.getScheme()) || CLIENT_SCHEME.equals(u.getScheme()));
    }

    /** Exchanges the code for tokens, then stores the profile. Runs on a worker thread. */
    public static void finish(final Context c, final Intent intent, final Done done) {
        final Uri u = intent.getData();
        new Thread(new Runnable() { public void run() {
            String msg;
            boolean ok = false;
            try {
                if (u.getQueryParameter("error") != null) {
                    msg = "اتلغى تسجيل الدخول.";
                } else {
                    String code = u.getQueryParameter("code");
                    String state = u.getQueryParameter("state");
                    if (code == null) throw new Exception("no code");
                    if (state == null || !state.equals(Prefs.authState())) throw new Exception("state mismatch");
                    String body = "grant_type=authorization_code"
                        + "&code=" + enc(code)
                        + "&client_id=" + enc(CLIENT_ID)
                        + "&redirect_uri=" + enc(redirect())
                        + "&code_verifier=" + enc(Prefs.authVerifier());
                    JSONObject j = new JSONObject(post("https://oauth2.googleapis.com/token", body));
                    String idToken = j.optString("id_token", "");
                    if (idToken.length() == 0) throw new Exception("no id_token");
                    String[] parts = idToken.split("\\.");
                    String json = new String(Base64.decode(parts[1], Base64.URL_SAFE | Base64.NO_WRAP), "UTF-8");
                    JSONObject p = new JSONObject(json);
                    Prefs.setAccount(p.optString("email", ""), p.optString("name", ""),
                                     p.optString("sub", ""), p.optString("picture", ""));
                    Prefs.setAccessToken(j.optString("access_token", ""));
                    Prefs.setScopes(j.optString("scope", ""));
                    Prefs.clearAuthPending();
                    ok = true;
                    msg = "تم تسجيل الدخول.";
                }
            } catch (Exception e) {
                msg = "فشل تسجيل الدخول: " + e.getMessage();
            }
            final boolean fok = ok; final String fmsg = msg;
            android.os.Handler h = new android.os.Handler(c.getMainLooper());
            h.post(new Runnable() { public void run() { if (done != null) done.run(fok, fmsg); } });
        }}).start();
    }

    private static String post(String url, String body) throws Exception {
        HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
        cn.setRequestMethod("POST");
        cn.setDoOutput(true);
        cn.setConnectTimeout(15000);
        cn.setReadTimeout(20000);
        cn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        OutputStream os = cn.getOutputStream();
        os.write(body.getBytes("UTF-8"));
        os.close();
        InputStream is = cn.getResponseCode() >= 400 ? cn.getErrorStream() : cn.getInputStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int n;
        while ((n = is.read(b)) > 0) bo.write(b, 0, n);
        is.close();
        String s = new String(bo.toByteArray(), "UTF-8");
        if (cn.getResponseCode() >= 400) throw new Exception(s);
        return s;
    }

    private static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }
}
