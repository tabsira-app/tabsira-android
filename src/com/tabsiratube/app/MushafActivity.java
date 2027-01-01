package com.tabsiratube.app;

import android.app.Activity;
import android.graphics.Typeface;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Mushaf: 604 Uthmani pages from the bundled quran.json, long-press an ayah for its tafsir. */
public class MushafActivity extends Activity {

    private static JSONArray pages;          // 604 arrays of {k,t}
    private static JSONArray chapters;       // 114 {id,name,pages:[first,last],count,place}
    private static JSONObject tafsir;        // "s:y" -> text
    private static Typeface quranFont;

    private static final int PAGE = 0;

    static String read(Activity a, String name) throws Exception {
        InputStream in = a.getAssets().open(name);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    static void loadQuran(Activity a) throws Exception {
        if (pages != null) return;
        JSONObject o = new JSONObject(read(a, "data/quran.json"));
        pages = o.getJSONArray("pages");
        chapters = o.optJSONArray("chapters");
    }

    static String tafsirFor(Activity a, String key) {
        try {
            if (tafsir == null) tafsir = new JSONObject(read(a, "data/tafsir.json"));
            return tafsir.optString(key, "");
        } catch (Exception e) { return ""; }
    }

    private Typeface font() {
        if (quranFont == null) {
            try { quranFont = Typeface.createFromAsset(getAssets(), "fonts/uthmanichafs.ttf"); }
            catch (Exception e) { quranFont = Ui.font(this, false); }
        }
        return quranFont;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        LinearLayout root = Ui.vertical(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24), new Runnable() {
            public void run() { finish(); }
        }));
        bar.addView(Ui.spacer(this, 10));
        bar.addView(Ui.text(this, "المصحف الشريف", 15, Ui.TEXT, true));
        bar.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView idx = Ui.text(this, "السور", 12.5f, Ui.TEXT, false);
        idx.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        idx.setBackground(Ui.round(Ui.SURFACE, 14, this));
        idx.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new Intent(MushafActivity.this, SurahIndexActivity.class)); }
        });
        bar.addView(idx);
        root.addView(bar);

        final ListView list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(0);
        list.setBackgroundColor(Ui.BG);
        list.setVerticalScrollBarEnabled(false);
        list.setAdapter(new PageAdapter());
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final int start = getIntent().getIntExtra("page", 1);
        list.setSelection(start - 1);
        setContentView(root);
        loadInBackground();
    }

    private void loadInBackground() {
        Threads.io().execute(new Runnable() {
            public void run() {
                try { loadQuran(MushafActivity.this); } catch (Exception ignored) { }
                Threads.main().post(new Runnable() {
                    public void run() { }
                });
            }
        });
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }

    private class PageAdapter extends BaseAdapter {
        public int getCount() { return 604; }
        public Object getItem(int i) { return i + 1; }
        public long getItemId(int i) { return i + 1; }

        public View getView(int pos, View reuse, ViewGroup parent) {
            LinearLayout page = Ui.vertical(MushafActivity.this);
            page.setPadding(Ui.dp(MushafActivity.this, 14), Ui.dp(MushafActivity.this, 10),
                    Ui.dp(MushafActivity.this, 14), Ui.dp(MushafActivity.this, 16));
            TextView num = Ui.text(MushafActivity.this, "صفحة " + Ui.num(pos + 1), 11, Ui.TEXT2, false);
            num.setGravity(Gravity.CENTER);
            num.setPadding(0, 0, 0, Ui.dp(MushafActivity.this, 6));
            page.addView(num);
            if (pages == null) return page;
            addSurahHeader(page, pos + 1);
            try {
                JSONArray arr = pages.getJSONArray(pos);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject ay = arr.getJSONObject(i);
                    final String key = ay.optString("k");
                    TextView t = new TextView(MushafActivity.this);
                    String ayahNo = key.contains(":") ? key.substring(key.indexOf(':') + 1) : "";
                    t.setText(ay.optString("t") + " \u06DD" + ar(Long.parseLong(ayahNo.isEmpty() ? "0" : ayahNo)));
                    t.setTextSize(21f);
                    t.setTextColor(Ui.TEXT);
                    t.setTypeface(font());
                    t.setLineSpacing(Ui.dp(MushafActivity.this, 6), 1.35f);
                    t.setTextDirection(View.TEXT_DIRECTION_RTL);
                    t.setPadding(0, Ui.dp(MushafActivity.this, 4), 0, Ui.dp(MushafActivity.this, 4));
                    t.setOnLongClickListener(new View.OnLongClickListener() {
                        public boolean onLongClick(View v) { showTafsir(key); return true; }
                    });
                    page.addView(t);
                }
            } catch (Exception ignored) { }
            return page;
        }
    }

    /** Arabic-Indic digits, the way a mushaf numbers its ayahs. */
    static String ar(long n) {
        String s = String.valueOf(n);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) sb.append((char) ('\u0660' + (s.charAt(i) - '0')));
        return sb.toString();
    }

    /** Surah name banner + basmala when a new surah starts on this page. */
    private void addSurahHeader(LinearLayout page, int pageNo) {
        if (chapters == null) return;
        for (int i = 0; i < chapters.length(); i++) {
            try {
                JSONObject ch = chapters.getJSONObject(i);
                JSONArray pg = ch.optJSONArray("pages");
                if (pg == null || pg.length() == 0) continue;
                if (pg.getInt(0) != pageNo) continue;
                int id = ch.optInt("id");
                LinearLayout band = Ui.vertical(MushafActivity.this);
                band.setBackground(Ui.round(Ui.SURFACE, 10, MushafActivity.this));
                band.setPadding(0, Ui.dp(MushafActivity.this, 8), 0, Ui.dp(MushafActivity.this, 8));
                TextView name = Ui.text(MushafActivity.this, "سُورَةُ " + ch.optString("name"), 17, Ui.GOLD, true);
                name.setGravity(Gravity.CENTER);
                name.setTypeface(font());
                band.addView(name);
                if (id != 1 && id != 9) {
                    TextView bs = Ui.text(MushafActivity.this, "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ", 16, Ui.TEXT, false);
                    bs.setGravity(Gravity.CENTER);
                    bs.setTypeface(font());
                    bs.setPadding(0, Ui.dp(MushafActivity.this, 4), 0, 0);
                    band.addView(bs);
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Ui.dp(MushafActivity.this, 4);
                lp.bottomMargin = Ui.dp(MushafActivity.this, 6);
                page.addView(band, lp);
                return;
            } catch (Exception ignored) { }
        }
    }

    /** Tafsir dock: ayah + tafsir + source + close, pinned at the bottom like تبصرة. */
    private void showTafsir(String key) {
        String body = tafsirFor(this, key);
        if (body.length() == 0) {
            android.widget.Toast.makeText(this, "مفيش تفسير للآية دي", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout sheet = Ui.vertical(this);
        sheet.setBackgroundColor(Ui.SURFACE);
        sheet.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 14));
        TextView h = Ui.text(this, "تفسير الآية " + key, 13.5f, Ui.GOLD, true);
        sheet.addView(h);
        TextView body1 = Ui.text(this, body, 13f, Ui.TEXT, false);
        body1.setLineSpacing(Ui.dp(this, 4), 1.25f);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(body1);
        sheet.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 220)));
        sheet.addView(Ui.text(this, "المصدر: التفسير الميسر (quranenc)", 11, Ui.TEXT2, false));
        TextView close = Ui.text(this, "إغلاق", 13, 0xFF0A1622, true);
        close.setGravity(Gravity.CENTER);
        close.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
        close.setBackground(Ui.round(Ui.TEAL, 18, this));
        sheet.setOnClickListener(null);
        final android.widget.PopupWindow pw = new android.widget.PopupWindow(sheet,
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, true);
        close.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { pw.dismiss(); }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(this, 10);
        sheet.addView(close, clp);
        pw.setBackgroundDrawable(null);
        pw.showAtLocation(getWindow().getDecorView(), Gravity.BOTTOM, 0, 0);
    }
}
