package com.tabsiratube.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** الإعدادات بترتيب يوتيوب: قائمة أقسام، وكل قسم صفحة لوحده. */
public class SettingsActivity extends Activity {

    private LinearLayout body;
    private TextView title;
    private int page = 0;
    private static final String[] SECTIONS = {
            "الحساب", "التشغيل والأداء", "الخصوصية", "التطبيقات المتصلة", "الإعدادات المتقدمة"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        bar.setBackgroundColor(Ui.BG);
        bar.addView(tap(Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24), new Runnable() {
            public void run() {
                if (page == 0) finish(); else show(0);
            }
        }));
        bar.addView(Ui.spacer(this, 10));
        title = Ui.text(this, "الإعدادات", 15, Ui.TEXT, true);
        bar.addView(title);
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        body = Ui.vertical(this);
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 20));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        show(0);
    }

    @Override public void onBackPressed() {
        if (page == 0) { super.onBackPressed(); return; }
        show(0);
    }

    private void show(int p) {
        page = p;
        body.removeAllViews();
        title.setText(p == 0 ? "الإعدادات" : SECTIONS[p - 1]);
        if (p == 0) showList();
        else if (p == 1) showAccount();
        else if (p == 2) showPlayback();
        else if (p == 3) showPrivacy();
        else if (p == 4) showApps();
        else showAdvanced();
    }

    /** القائمة الرئيسية: نفس أقسام يوتيوب، كل سطر بيفتح صفحته. */
    private void showList() {
        String name = Prefs.accountName();
        String mail = Prefs.accountEmail();
        LinearLayout acc = Ui.horizontal(this);
        acc.setGravity(android.view.Gravity.CENTER_VERTICAL);
        acc.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        acc.setBackground(Ui.round(Ui.SURFACE, 12, this));
        acc.addView(Ui.avatar(this, name.length() > 0 ? name : "ي", 40, 0xFF0E7C7B));
        acc.addView(Ui.spacer(this, 12));
        LinearLayout col = Ui.vertical(this);
        col.setGravity(android.view.Gravity.RIGHT);
        col.addView(Ui.text(this, name.length() > 0 ? name : "يوسف", 14.5f, Ui.TEXT, true));
        col.addView(Ui.text(this, mail.length() > 0 ? mail : "مش مسجل بحساب", 12, Ui.TEXT2, false));
        acc.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        acc.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { show(1); } });
        body.addView(acc, margin(0, 0, 0, 8));

        for (int i = 0; i < SECTIONS.length; i++) {
            final int target = i + 1;
            body.addView(row(SECTIONS[i], subtitleFor(target), new Runnable() {
                public void run() { show(target); }
            }));
        }

        TextView policy = Ui.text(this, "ضوابط المحتوى: قنوات موثوقة فقط، بدون موسيقى، بدون صور نساء. أي قناة جديدة تتضاف بعد التحقق اليدوي.",
                11.5f, Ui.TEXT2, false);
        policy.setPadding(0, Ui.dp(this, 18), 0, 0);
        body.addView(policy);
    }

    private String subtitleFor(int p) {
        if (p == 1) return "الاسم، البريد، المظهر";
        if (p == 2) return "الجودة الافتراضية، حجم الخط";
        if (p == 3) return "سجل المشاهدة والبحث والكاش";
        if (p == 4) return "مفتاح الخدمة";
        return "الإصدار، الدعم، شارك التطبيق";
    }

    private View row(String name, String sub, final Runnable onClick) {
        LinearLayout r = Ui.horizontal(this);
        r.setGravity(android.view.Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        LinearLayout col = Ui.vertical(this);
        col.setGravity(android.view.Gravity.RIGHT);
        col.addView(Ui.text(this, name, 14, Ui.TEXT, true));
        col.addView(Ui.text(this, sub, 11.5f, Ui.TEXT2, false));
        r.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView chev = Ui.text(this, "‹", 18, Ui.TEXT2, true);
        r.addView(chev);
        r.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        r.setLayoutParams(lp);
        return r;
    }

    private void showAccount() {
        String ver = "";
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            ver = pi.versionName == null ? "" : pi.versionName;
        } catch (Exception ignored) { }
        body.addView(Ui.text(this, Prefs.accountName().length() > 0 ? Prefs.accountName() : "يوسف", 16, Ui.GOLD, true));
        body.addView(Ui.text(this, Prefs.accountEmail().length() > 0 ? Prefs.accountEmail() : "مش مسجل بحساب", 12.5f, Ui.TEXT2, false));
        section("المظهر");
        LinearLayout modes = Ui.horizontal(this);
        String[] names = {"تلقائي (زي النظام)", "فاتح", "داكن"};
        String[] values = {"auto", "light", "dark"};
        for (int i = 0; i < names.length; i++) {
            boolean on = Prefs.themeMode().equals(values[i]);
            TextView t = Ui.text(this, names[i], 12.5f, on ? Ui.BG : Ui.TEXT, on);
            t.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
            t.setBackground(on ? Ui.round(Ui.TEXT, 18, this) : Ui.round(Ui.SURFACE2, 18, this));
            final String v = values[i];
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) { Prefs.setThemeMode(v); recreate(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            modes.addView(t, lp);
        }
        body.addView(modes, margin(0, 8, 0, 0));
        body.addView(Ui.text(this, "الإصدار " + ver, 12, Ui.TEXT2, false), margin(0, 18, 0, 0));
    }

    private void showPlayback() {
        section("جودة الفيديو الافتراضية");
        LinearLayout qrow = Ui.horizontal(this);
        final String[] ql = {"تلقائي", "360", "480", "720"};
        for (final String q : ql) {
            boolean on = Prefs.quality().equals(q);
            TextView t = Ui.text(this, q, 12.5f, on ? Ui.BG : Ui.TEXT, on);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
            t.setBackground(on ? Ui.round(Ui.TEXT, 18, this) : Ui.round(Ui.SURFACE2, 18, this));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { Prefs.setQuality(q); show(2); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            qrow.addView(t, lp);
        }
        body.addView(qrow, margin(0, 6, 0, 0));

        section("حجم الخط");
        LinearLayout frow = Ui.horizontal(this);
        final String[] fn = {"صغير", "عادي", "كبير"};
        final float[] fv = {0.9f, 1f, 1.15f};
        for (int i = 0; i < fn.length; i++) {
            final float scale = fv[i];
            boolean on = Math.abs(Prefs.fontScale() - scale) < 0.01f;
            TextView t = Ui.text(this, fn[i], 12.5f, on ? Ui.BG : Ui.TEXT, on);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
            t.setBackground(on ? Ui.round(Ui.TEXT, 18, this) : Ui.round(Ui.SURFACE2, 18, this));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { Prefs.setFontScale(scale); recreate(); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            frow.addView(t, lp);
        }
        body.addView(frow, margin(0, 6, 0, 0));
    }

    private void showPrivacy() {
        body.addView(Ui.text(this, "مسح سجل المشاهدة", 12.5f, Ui.TEXT2, false));
        body.addView(button("مسح سجل المشاهدة", new Runnable() {
            public void run() {
                Db.get().clearHistory();
                Toast.makeText(SettingsActivity.this, "اتمسح سجل المشاهدة.", Toast.LENGTH_SHORT).show();
            }
        }));
        body.addView(button("مسح سجل البحث", new Runnable() {
            public void run() {
                Db.get().clearSearchHistory();
                Toast.makeText(SettingsActivity.this, "اتمسح سجل البحث.", Toast.LENGTH_SHORT).show();
            }
        }));
        body.addView(button("مسح الكاش وإعادة التحميل", new Runnable() {
            public void run() {
                Db.get().clearCache();
                Toast.makeText(SettingsActivity.this, "اتمسح. ارجع للرئيسية.", Toast.LENGTH_SHORT).show();
                finish();
            }
        }));
    }

    private void showApps() {
        body.addView(Ui.text(this, "مفتاح الخدمة (اختياري)", 13.5f, Ui.TEXT, true));
        final EditText e = new EditText(this);
        e.setHint(Prefs.apiKey().length() > 0 ? "المفتاح محفوظ — اكتب مفتاح جديد للتغيير" : "الصق المفتاح هنا");
        e.setHintTextColor(Ui.TEXT2);
        e.setTextColor(Ui.TEXT);
        e.setTypeface(Ui.font(this, false));
        e.setTextSize(12.5f);
        e.setSingleLine(true);
        e.setBackground(Ui.round(Ui.SURFACE, 10, this));
        e.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        body.addView(e, margin(0, 8, 0, 0));
        body.addView(Ui.text(this, "المفتاح محفوظ ومخفي للأمان. بالمفتاح بيظهر عدد المشاهدات ومدة كل فيديو والتعليقات؛ من غيره التطبيق شغال بالتصفح فقط.",
                11.5f, Ui.TEXT2, false), margin(0, 8, 0, 0));
        body.addView(button("حفظ المفتاح", new Runnable() {
            public void run() {
                Prefs.setApiKey(e.getText().toString());
                Toast.makeText(SettingsActivity.this, "اتحفظ المفتاح.", Toast.LENGTH_SHORT).show();
                show(4);
            }
        }));
    }

    private void showAdvanced() {
        String ver = "";
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            ver = pi.versionName == null ? "" : pi.versionName;
        } catch (Exception ignored) { }
        body.addView(Ui.text(this, "تبصرة تيوب" + (ver.length() == 0 ? "" : " — الإصدار " + ver), 14, Ui.GOLD, true));
        body.addView(Ui.text(this, "تصفح فيديوهات إسلامية من قنوات موثوقة فقط. الفيديوهات بتتشغل جوه التطبيق.", 12.5f, Ui.TEXT2, false));

        section("تشغيل الفيديو");
        final String lpe = Prefs.lastPlayError();
        String wvVer = "";
        try { wvVer = android.webkit.WebSettings.getDefaultUserAgent(this); } catch (Exception ignored) { }
        int chromeIdx = wvVer.indexOf("Chrome/");
        if (chromeIdx >= 0) {
            int end = wvVer.indexOf(' ', chromeIdx);
            wvVer = wvVer.substring(chromeIdx, end > 0 ? end : wvVer.length());
        }
        String chromePkg = "";
        try {
            android.content.pm.PackageInfo cp = getPackageManager().getPackageInfo("com.android.chrome", 0);
            chromePkg = "Chrome " + cp.versionName;
        } catch (Exception ignored) { }
        body.addView(Ui.text(this, "متصفح النظام (WebView): " + (wvVer.length() == 0 ? "مش معروف" : wvVer)
                + (chromePkg.length() == 0 ? "" : " · " + chromePkg), 12f, Ui.TEXT, false));
        TextView wvHint = Ui.text(this, "لو المتصفح قديم، المشغّل ممكن يرفض يشتغل. حدّث «Android System WebView» أو «Chrome» من المتجر.", 11f, Ui.TEXT2, false);
        wvHint.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 6));
        body.addView(wvHint);
        body.addView(button("حدّث مكوّن النظام", new Runnable() {
            public void run() {
                try {
                    startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(
                            "market://details?id=com.google.android.webview")));
                } catch (Exception e) {
                    try {
                        startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(
                                "https://play.google.com/store/apps/details?id=com.google.android.webview")));
                    } catch (Exception ignored) { }
                }
            }
        }));
        body.addView(Ui.text(this, "آخر خطأ تشغيل: " + (lpe.length() == 0 ? "مفيش أخطاء مسجلة" : lpe), 12f, lpe.length() == 0 ? Ui.TEXT2 : 0xFFFFB4AB, false));
        TextView hint = Ui.text(this, "لو الفيديو مش بيشتغل، ابعت السطر ده للمطوّر (كود الخطأ: 2 / 5 / 100 / 101 / 150).", 11f, Ui.TEXT2, false);
        hint.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 8));
        body.addView(hint);
        body.addView(button("انسخ آخر خطأ", new Runnable() {
            public void run() {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("play_error", lpe.length() == 0 ? "مفيش أخطاء مسجلة" : lpe));
                Toast.makeText(SettingsActivity.this, "اتنسخ", Toast.LENGTH_SHORT).show();
            }
        }));

        section("ادعم التطبيق");
        body.addView(Ui.text(this, "التطبيق مجاني بالكامل. لو حبيت تدعم تطويره، تقدر تحوّل أي مبلغ على فودافون كاش:", 11.5f, Ui.TEXT2, false));
        TextView num = Ui.text(this, "+201120671108", 17, Ui.GOLD, true);
        num.setTextDirection(View.TEXT_DIRECTION_LTR);
        num.setGravity(android.view.Gravity.CENTER);
        num.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        num.setBackground(Ui.round(Ui.SURFACE, 10, this));
        body.addView(num, margin(0, 8, 0, 0));
        body.addView(button("انسخ الرقم", new Runnable() {
            public void run() {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("vodafone_cash", "+201120671108"));
                Toast.makeText(SettingsActivity.this, "اتنسخ الرقم", Toast.LENGTH_SHORT).show();
            }
        }));
        body.addView(button("شارك التطبيق", new Runnable() {
            public void run() {
                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(android.content.Intent.EXTRA_TEXT, "تبصرة تيوب — فيديوهات إسلامية من قنوات موثوقة:\nhttps://tabsira-app.github.io/tabsiratube/");
                startActivity(android.content.Intent.createChooser(i, "شارك التطبيق"));
            }
        }));
    }

    private void section(String name) {
        TextView t = Ui.text(this, name, 13.5f, Ui.TEXT, true);
        t.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 6));
        body.addView(t);
    }

    private String versionName() {
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            return pi.versionName == null ? "?" : pi.versionName;
        } catch (Exception e) { return "?"; }
    }

    private String webViewVersion() {
        try {
            String ua = android.webkit.WebSettings.getDefaultUserAgent(this);
            int i = ua.indexOf("Chrome/");
            return i >= 0 ? ua.substring(i, Math.min(ua.length(), ua.indexOf(' ', i) > 0 ? ua.indexOf(' ', i) : ua.length())) : ua;
        } catch (Exception e) { return "?"; }
    }

    private View button(String label, final Runnable onClick) {
        TextView t = Ui.text(this, label, 13, Ui.TEXT, true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        t.setBackground(Ui.round(Ui.SURFACE, 20, this));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        t.setLayoutParams(lp);
        return t;
    }

    private LinearLayout.LayoutParams margin(int l, int t2, int r, int b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(this, l), Ui.dp(this, t2), Ui.dp(this, r), Ui.dp(this, b));
        return lp;
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }
}
