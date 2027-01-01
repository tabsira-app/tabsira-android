package com.tabsiratube.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/** استوديو تبصرة تيوب: ربط حساب القناة، والموافقة على قراءة الإحصاءات بس. */
public class StudioActivity extends Activity {

    private LinearLayout body;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24), new Runnable() {
            public void run() { finish(); }
        }));
        bar.addView(Ui.spacer(this, 10));
        bar.addView(Ui.text(this, "استوديو تبصرة تيوب", 15, Ui.TEXT, true));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        body = Ui.vertical(this);
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 24));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        paint();
    }

    private void paint() {
        body.removeAllViews();
        if (Prefs.analyticsConnected()) statsPage(); else connectPage();
    }

    /** قبل الربط: شرح واضح + زر الموافقة اللي المستخدم بيدوس عليه بنفسه. */
    private void connectPage() {
        LinearLayout head = Ui.horizontal(this);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14));
        head.setBackground(Ui.round(Ui.SURFACE, 12, this));
        head.addView(Ui.avatar(this, "S", 40, Ui.GOLD));
        head.addView(Ui.spacer(this, 10));
        LinearLayout col = Ui.vertical(this);
        col.addView(Ui.text(this, "إحصاءات القناة", 15, Ui.TEXT, true));
        col.addView(Ui.text(this, "مشاهدات، وقت مشاهدة، مشتركين جدد — كل يوم.", 11.5f, Ui.TEXT2, false));
        head.addView(col);
        body.addView(head);

        TextView p1 = Ui.text(this, "عشان الاستوديو يقرا إحصاءات قناتك، لازم تسمح بالوصول لحساب جوجل اللي عليه القناة. الموافقة بتتم على صفحة جوجل في المتصفح، وإنت اللي بتدوس عليها — التطبيق مش بيعملها لوحده.", 12.5f, Ui.TEXT2, false);
        p1.setPadding(0, Ui.dp(this, 12), 0, 0);
        body.addView(p1);

        body.addView(button("ربط حساب الاستوديو", true, new Runnable() {
            public void run() { Auth.signInAnalytics(StudioActivity.this); }
        }));

        section("إيه اللي بيتقرا");
        bullet("عدد المشاهدات لكل يوم");
        bullet("وقت المشاهدة التقديري");
        bullet("المشتركين الجدد");
        bullet("اسم القناة وعدد الفيديوهات");

        TextView p2 = Ui.text(this, "الصلاحية للقراءة بس: التطبيق مش بياخد حق تعديل الفيديوهات ولا النشر ولا الحذف. وتقدر تفصل الحساب من هنا في أي وقت.", 11.5f, Ui.TEXT2, false);
        p2.setPadding(0, Ui.dp(this, 12), 0, 0);
        body.addView(p2);

        section("بعد الربط هيظهر هنا");
        body.addView(card("مشاهدات (28 يوم)", "—"));
        body.addView(card("وقت المشاهدة", "—"));
        body.addView(card("مشتركين جدد", "—"));
        body.addView(card("عدد الفيديوهات", "—"));
        body.addView(card("إجمالي المشتركين", "—"));

        section("ملاحظات");
        bullet("الإحصاءات بتتأخر يومين تقريبًا عن المشاهدات الحقيقية.");
        bullet("وقت المشاهدة تقديري، جوجل هي اللي بتحسبه.");
        bullet("لو فصلت الحساب، الإحصاءات بتختفي من هنا لحد ما تربط تاني.");
        bullet("الاستوديو مش بيعرض أرباح ولا حقوق نشر — دي محتاجة صلاحيات مالك القناة الكاملة.");

        section("الحساب الحالي");
        String mail = Prefs.accountEmail();
        body.addView(Ui.text(this, mail.length() == 0 ? "مش مسجل دخول." : mail, 12.5f, mail.length() == 0 ? Ui.TEXT2 : Ui.TEXT, false));
        if (mail.length() > 0 && !Prefs.analyticsConnected()) {
            TextView w = Ui.text(this, "الحساب مسجل، بس صلاحية الإحصاءات لسه مش ممنوحة — دوس «ربط حساب الاستوديو» فوق.", 11.5f, Ui.GOLD, false);
            w.setPadding(0, Ui.dp(this, 6), 0, 0);
            body.addView(w);
        }
    }

    /** بعد الربط: بطاقات الإحصاءات من واجهة جوجل الرسمية. */
    private void statsPage() {
        LinearLayout head = Ui.horizontal(this);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        head.setBackground(Ui.round(Ui.SURFACE, 12, this));
        LinearLayout col = Ui.vertical(this);
        col.addView(Ui.text(this, "الحساب مربوط", 14, Ui.TEXT, true));
        col.addView(Ui.text(this, Prefs.accountEmail(), 11.5f, Ui.TEXT2, false));
        head.addView(col);
        body.addView(head);

        final LinearLayout host = Ui.vertical(this);
        host.setPadding(0, Ui.dp(this, 10), 0, 0);
        body.addView(host);
        body.addView(button("تحديث الإحصاءات", new Runnable() {
            public void run() { load(host); }
        }));
        body.addView(button("فصل الحساب", new Runnable() {
            public void run() { Auth.signOut(); paint(); }
        }));
        load(host);
    }

    private void load(final LinearLayout host) {
        host.removeAllViews();
        host.addView(Ui.text(this, "بيحمّل الإحصاءات…", 12, Ui.TEXT2, false));
        final String token = Prefs.accessToken();
        new Thread(new Runnable() { public void run() {
            String err = null, name = "";
            long subs = -1, vids = -1, views = -1, mins = -1, gained = -1;
            try {
                JSONObject ch = new JSONObject(get("https://www.googleapis.com/youtube/v3/channels?part=snippet,statistics&mine=true", token));
                JSONArray it = ch.optJSONArray("items");
                if (it != null && it.length() > 0) {
                    JSONObject o = it.getJSONObject(0);
                    name = o.getJSONObject("snippet").optString("title", "");
                    JSONObject st = o.optJSONObject("statistics");
                    if (st != null) {
                        subs = st.optLong("subscriberCount", -1);
                        vids = st.optLong("videoCount", -1);
                    }
                }
                Calendar c = Calendar.getInstance();
                SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                String end = f.format(c.getTime());
                c.add(Calendar.DAY_OF_YEAR, -28);
                String start = f.format(c.getTime());
                String url = "https://youtubeanalytics.googleapis.com/v2/reports?ids=channel==MINE"
                        + "&startDate=" + start + "&endDate=" + end
                        + "&metrics=views,estimatedMinutesWatched,subscribersGained";
                JSONObject r = new JSONObject(get(url, token));
                JSONArray rows = r.optJSONArray("rows");
                if (rows != null && rows.length() > 0) {
                    JSONArray row = rows.getJSONArray(0);
                    views = row.optLong(0, -1);
                    mins = row.optLong(1, -1);
                    gained = row.optLong(2, -1);
                }
            } catch (Exception e) {
                err = e.getMessage();
            }
            final String ferr = err, fname = name;
            final long fsubs = subs, fvids = vids, fviews = views, fmins = mins, fgain = gained;
            ui.post(new Runnable() { public void run() {
                host.removeAllViews();
                if (ferr != null) {
                    TextView e = Ui.text(StudioActivity.this, "تعذّر تحميل الإحصاءات: " + ferr, 12, 0xFFFFB4AB, false);
                    e.setPadding(0, Ui.dp(StudioActivity.this, 8), 0, 0);
                    host.addView(e);
                    return;
                }
                if (fname.length() > 0) host.addView(Ui.text(StudioActivity.this, fname, 15, Ui.GOLD, true));
                host.addView(card("مشاهدات (28 يوم)", fviews < 0 ? "—" : Ui.num(fviews)));
                host.addView(card("وقت المشاهدة", fmins < 0 ? "—" : Ui.num(fmins) + " دقيقة"));
                host.addView(card("مشتركين جدد", fgain < 0 ? "—" : Ui.num(fgain)));
                host.addView(card("عدد الفيديوهات", fvids < 0 ? "—" : Ui.num(fvids)));
                host.addView(card("إجمالي المشتركين", fsubs < 0 ? "—" : Ui.num(fsubs)));
            }});
        }}).start();
    }

    private View card(String label, String value) {
        LinearLayout row = Ui.horizontal(this);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        row.setBackground(Ui.round(Ui.SURFACE2, 12, this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        row.setLayoutParams(lp);
        row.addView(Ui.text(this, label, 12.5f, Ui.TEXT2, false));
        row.addView(Ui.spacer(this, 10));
        TextView v = Ui.text(this, value, 16, Ui.TEXT, true);
        v.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        row.addView(v);
        return row;
    }

    private void section(String name) {
        TextView t = Ui.text(this, name, 13.5f, Ui.TEXT, true);
        t.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 4));
        body.addView(t);
    }

    private void bullet(String s) {
        LinearLayout row = Ui.horizontal(this);
        row.setGravity(android.view.Gravity.TOP);
        row.setPadding(Ui.dp(this, 4), Ui.dp(this, 3), 0, Ui.dp(this, 3));
        TextView dot = Ui.text(this, "•", 12, Ui.GOLD, true);
        dot.setPadding(0, 0, Ui.dp(this, 6), 0);
        row.addView(dot);
        TextView t = Ui.text(this, s, 12, Ui.TEXT2, false);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(t);
        body.addView(row);
    }

    private View button(String label, final Runnable onClick) { return button(label, false, onClick); }

    private View button(String label, boolean primary, final Runnable onClick) {
        TextView t = Ui.text(this, label, 13, primary ? 0xFF06202A : Ui.TEXT, true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        t.setBackground(Ui.round(primary ? Ui.GOLD : Ui.SURFACE, 20, this));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        t.setLayoutParams(lp);
        return t;
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }

    private static String get(String url, String token) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("Authorization", "Bearer " + token);
        c.setRequestProperty("Accept", "application/json");
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        if (in == null) throw new Exception("HTTP " + code);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        in.close();
        String s = bo.toString("UTF-8");
        if (code >= 400) throw new Exception("HTTP " + code + ": " + s);
        return s;
    }
}
