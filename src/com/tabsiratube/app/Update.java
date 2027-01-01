package com.tabsiratube.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * In-app update check: reads the small version file the download site publishes once per launch.
 * A missing network, a slow server or a broken file must never block or break the app, so the whole
 * check runs on a background thread and gives up quietly.
 */
public final class Update {

    /** Published next to the APK on the download site. */
    private static final String VERSION_URL = "https://tabsira-app.github.io/tabsiratube/version.json";
    private static final String FALLBACK_PAGE = "https://tabsira-app.github.io/tabsiratube/releases.html";

    private static boolean checkedThisLaunch = false;

    public static void check(final Activity a) {
        if (a == null || checkedThisLaunch) return;
        checkedThisLaunch = true;
        Threads.io().execute(new Runnable() {
            public void run() {
                try {
                    String body = get(VERSION_URL);
                    if (body == null || body.length() == 0) return;
                    JSONObject j = new JSONObject(body);
                    final int code = j.optInt("code", 0);
                    final String version = j.optString("version", "");
                    final String url = j.optString("url", FALLBACK_PAGE);
                    final String notes = j.optString("notes", "");
                    int have = 0;
                    try {
                        have = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
                    } catch (Exception ignored) { }
                    if (code <= have) return;
                    if (Prefs.updateSkippedCode() == code) return;   // «لاحقًا» covers this version only
                    final String v = version.length() > 0 ? version : String.valueOf(code);
                    a.runOnUiThread(new Runnable() {
                        public void run() { show(a, code, v, url, notes); }
                    });
                } catch (Throwable ignored) {
                    // Offline, blocked or malformed: no alert, no delay, nothing else changes.
                }
            }
        });
    }

    private static String get(String u) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(u).openConnection();
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setRequestProperty("Accept", "application/json");
            if (c.getResponseCode() >= 400) return null;
            InputStream in = c.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            int n;
            while ((n = in.read(b)) > 0) bo.write(b, 0, n);
            in.close();
            return bo.toString("UTF-8");
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) try { c.disconnect(); } catch (Exception ignored) { }
        }
    }

    /** The alert: version, one line of what changed, «حمّل التحديث» and «لاحقًا». */
    /** Opens the alert without a network round-trip; used by the render harness. */
    public static void preview(Activity a, int code, String version, String url, String notes) {
        show(a, code, version, url, notes);
    }

    private static void show(final Activity a, final int code, String version, final String url, String notes) {
        if (a == null || a.isFinishing()) return;
        Ui.applyTheme(a);
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = Ui.vertical(a);
        box.setBackground(Ui.round(Ui.SURFACE, 16, a));
        box.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 12));
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView t = Ui.text(a, "فيه تحديث جديد", 16, Ui.TEXT, true);
        t.setGravity(Gravity.START);
        box.addView(t);
        TextView v = Ui.text(a, "النسخة " + version + " متاحة دلوقتي", 12.5f, Ui.TEXT2, false);
        v.setPadding(0, Ui.dp(a, 6), 0, 0);
        box.addView(v);
        if (notes != null && notes.length() > 0) {
            TextView nb = Ui.text(a, notes, 11.5f, Ui.TEXT2, false);
            nb.setPadding(0, Ui.dp(a, 8), 0, 0);
            nb.setMaxLines(4);
            box.addView(nb);
        }

        // One clear action, then «لاحقًا» as a quiet line under it.
        TextView go = Ui.text(a, "حمّل التحديث", 13.5f, 0xFF0A1622, true);
        go.setGravity(Gravity.CENTER);
        go.setPadding(Ui.dp(a, 10), Ui.dp(a, 11), Ui.dp(a, 10), Ui.dp(a, 11));
        go.setBackground(Ui.round(Ui.GOLD, 22, a));
        go.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                try {
                    a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Exception ignored) { }
                d.dismiss();
            }
        });
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.setMargins(0, Ui.dp(a, 16), 0, 0);
        box.addView(go, glp);

        TextView later = Ui.text(a, "لاحقًا", 12.5f, Ui.TEXT2, true);
        later.setGravity(Gravity.CENTER);
        later.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 4));
        later.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                Prefs.setUpdateSkippedCode(code);
                d.dismiss();
            }
        });
        box.addView(later, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.86f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        d.show();
    }
}
