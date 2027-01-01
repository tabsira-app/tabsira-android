package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

public class ChannelActivity extends Activity {
    private LinearLayout tabsRow;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        final String cid = getIntent().getStringExtra("cid");
        channelId = cid;
        Model.Channel c = Catalog.channel(cid);
        if (c == null) { finish(); return; }
        LinearLayout root = Ui.vertical(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24), new Runnable() {
            public void run() { finish(); }
        }));
        bar.addView(Ui.spacer(this, 10));
        bar.addView(Ui.text(this, c.name, 15, Ui.TEXT, true));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_search, Ui.TEXT, 22), new Runnable() {
            public void run() { askChannelSearch(); }
        }));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = Ui.vertical(this);
        body.setPadding(0, 0, 0, Ui.dp(this, 20));

        android.view.View banner = new android.view.View(this);
        android.graphics.drawable.GradientDrawable bgGrad = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFF0E7C7B, 0xFF0B1F33, 0xFF123247});
        banner.setBackground(bgGrad);
        body.addView(banner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 78)));

        // رأس القناة زي يوتيوب: الأفاتار على اليمين والاسم والبيانات جنبه، وزرار الاشتراك في الطرف
        LinearLayout head = Ui.vertical(this);
        head.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 8));
        LinearLayout idRow = Ui.horizontal(this);
        idRow.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        idRow.addView(Ui.avatar(this, c.name, 72, 0xFF0E7C7B));
        LinearLayout idCol = Ui.vertical(this);
        idCol.setPadding(0, 0, Ui.dp(this, 14), 0);
        TextView nm = Ui.text(this, c.name, 17, Ui.TEXT, true);
        nm.setMaxLines(2);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        idCol.addView(nm);
        TextView hd = Ui.text(this, c.handle, 12.5f, Ui.TEXT2, false);
        hd.setPadding(0, Ui.dp(this, 2), 0, 0);
        hd.setMaxLines(1);
        hd.setEllipsize(android.text.TextUtils.TruncateAt.END);
        idCol.addView(hd);
        int vcount = Db.get().byChannel(cid, 500).size();
        final String videosLabel = vcount == 1 ? "فيديو واحد"
                : vcount == 2 ? "فيديوهان"
                : (vcount >= 3 && vcount <= 10) ? vcount + " فيديوهات"
                : vcount + " فيديو";
        final TextView cnt = Ui.text(this, videosLabel, 12.5f, Ui.TEXT2, false);
        cnt.setPadding(0, Ui.dp(this, 1), 0, 0);
        idCol.addView(cnt);
        Api.subs(cid, new Api.Num() {
            public void onNum(final long n) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        subsN = n;
                        cnt.setText(Ui.num(n) + " مشترك · " + videosLabel);
                        if (aboutOpen) { listBox.removeAllViews(); aboutTab(); }
                    }
                });
            }
        });
        idRow.addView(idCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView sub = Ui.text(this, Db.get().isSub(cid) ? "مشترك" : "اشترك", 13, 0xFF0A1622, true);
        sub.setPadding(Ui.dp(this, 22), Ui.dp(this, 8), Ui.dp(this, 22), Ui.dp(this, 8));
        sub.setBackground(Ui.round(Ui.GOLD, 20, this));
        sub.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                Db.get().toggleSub(cid);
                ((TextView) x).setText(Db.get().isSub(cid) ? "مشترك" : "اشترك");
            }
        });
        idRow.addView(sub);
        final TextView bell = Ui.text(this, bellText(cid), 14, Db.get().isSub(cid) ? Ui.TEXT : Ui.TEXT2, true);
        bell.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
        bell.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                if (!Db.get().isSub(cid)) return;
                Db.get().setBell(cid, (Db.get().bell(cid) + 2) % 3);
                bell.setText(bellText(cid));
            }
        });
        idRow.addView(bell);
        head.addView(idRow);
        body.addView(head);

        HorizontalScrollView tabsScroll = new HorizontalScrollView(this);
        tabsScroll.setHorizontalScrollBarEnabled(false);
        tabsRow = Ui.horizontal(this);
        final String[] tabNames = {"الرئيسية", "فيديوهات", "شورتس", "التشغيلات", "حول"};
        final int[] sel = {1};
        tabsRow.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        for (int i = 0; i < tabNames.length; i++) {
            final int idx = i;
            LinearLayout item = Ui.vertical(this);
            item.setGravity(android.view.Gravity.CENTER);
            item.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), 0);
            TextView t = Ui.text(this, tabNames[i], 13f, i == sel[0] ? Ui.TEXT : Ui.TEXT2, i == sel[0]);
            item.addView(t);
            View line = new View(this);
            line.setBackgroundColor(Ui.GOLD);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 2));
            llp.topMargin = Ui.dp(this, 6);
            line.setLayoutParams(llp);
            line.setVisibility(i == sel[0] ? View.VISIBLE : View.INVISIBLE);
            item.addView(line);
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    sel[0] = idx;
                    showTab(idx);
                }
            });
            tabsRow.addView(item);
        }
        tabsScroll.addView(tabsRow);
        body.addView(tabsScroll);

        listBox = Ui.vertical(this);
        body.addView(listBox);

        showTab(1);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private String bellText(String cid) {
        if (!Db.get().isSub(cid)) return "🔔";
        int lv = Db.get().bell(cid);
        return lv == 0 ? "🔕" : (lv == 1 ? "🔔 شخصي" : "🔔 الكل");
    }

    private String channelQuery = "";

    private LinearLayout listBox;
    private int sortMode = 0;   // 0 الأحدث، 1 الرائجة، 2 الأقدم

    private int gridColumns() {
        float w = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density;
        if (w >= 900) return 4;
        if (w >= 600) return 3;
        return 2;
    }
    private String channelId;

    /** شريط ترتيب زي يوتيوب: الأحدث / الرائجة / الأقدم */
    private View sortChips() {
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 10), Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 6));
        String[] names = {"الأحدث", "الرائجة", "الأقدم"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            boolean on = (i == sortMode);
            TextView t = Ui.text(this, names[i], 12.5f, Ui.chipText(this, on), on);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
            t.setBackground(Ui.chipBg(this, on));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { sortMode = idx; showTab(1); }
            });
            row.addView(t, lp);
        }
        h.addView(row);
        return h;
    }

    /** مؤشر التبويب المختار بيتحدث من أي طريق بيتغيّر بيه التبويب، مش من الضغط بس. */
    private void paintTabs(int idx) {
        if (tabsRow == null) return;
        for (int k = 0; k < tabsRow.getChildCount(); k++) {
            LinearLayout it = (LinearLayout) tabsRow.getChildAt(k);
            ((TextView) it.getChildAt(0)).setTextColor(k == idx ? Ui.TEXT : Ui.TEXT2);
            ((TextView) it.getChildAt(0)).setTypeface(Ui.font(this, k == idx));
            it.getChildAt(1).setVisibility(k == idx ? View.VISIBLE : View.INVISIBLE);
        }
    }

    private void showTab(int idx) {
        if (listBox == null) return;
        paintTabs(idx);
        listBox.removeAllViews();
        if (idx == 4) { aboutTab(); return; }
        aboutOpen = false;
        if (idx == 3) {
            java.util.List<String[]> pls = Db.get().playlists();
            if (pls.isEmpty()) {
                LinearLayout empty = Ui.vertical(this);
                empty.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
                empty.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 10));
                TextView ic = Ui.text(this, "\uD83C\uDFAC", 34, Ui.GOLD, false);
                ic.setGravity(android.view.Gravity.CENTER);
                empty.addView(ic);
                TextView t1 = Ui.text(this, "مفيش قوايم تشغيل", 14.5f, Ui.TEXT, true);
                t1.setGravity(android.view.Gravity.CENTER);
                empty.addView(t1);
                TextView t2 = Ui.text(this, "أي فيديو تحفظه في قائمة تشغيل هتلاقي القوايم هنا.", 12.5f, Ui.TEXT2, false);
                t2.setGravity(android.view.Gravity.CENTER);
                t2.setPadding(0, Ui.dp(this, 6), 0, 0);
                empty.addView(t2);
                listBox.addView(empty);
                return;
            }
            for (final String[] pl : pls) {
                int n = Db.get().playlistVideos(pl[0], 500).size();
                LinearLayout row = Ui.horizontal(this);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
                row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                View box = new View(this);
                box.setBackground(Ui.round(Ui.SURFACE2, 8, this));
                row.addView(box, new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 40)));
                LinearLayout col = Ui.vertical(this);
                col.setPadding(0, 0, Ui.dp(this, 12), 0);
                col.addView(Ui.text(this, pl[1], 13, Ui.TEXT, true));
                col.addView(Ui.text(this, n + (n == 1 ? " فيديو" : " فيديوهات"), 11.5f, Ui.TEXT2, false));
                row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Intent i = new Intent(ChannelActivity.this, PlaylistActivity.class);
                        i.putExtra("pid", pl[0]);
                        startActivity(i);
                    }
                });
                listBox.addView(row);
            }
            return;
        }
        List<Model.Video> vids = Db.get().byChannel(channelId, 200);
        List<Model.Video> filtered = new java.util.ArrayList<Model.Video>();
        String q = Ar.norm(channelQuery);
        for (Model.Video v : vids) {
            if (idx == 2) { if (v.dur <= 0 || v.dur > 61) continue; }
            if (q.length() > 0) {
                String hay = Ar.norm(v.title == null ? "" : v.title);
                if (!hay.contains(q)) continue;
            }
            filtered.add(v);
        }
        if (idx == 1 || idx == 2) {
            java.util.Collections.sort(filtered, new java.util.Comparator<Model.Video>() {
                public int compare(Model.Video a, Model.Video b) {
                    if (sortMode == 1) return a.views == b.views ? 0 : (a.views < b.views ? 1 : -1);
                    if (sortMode == 2) return a.published == b.published ? 0 : (a.published < b.published ? -1 : 1);
                    return a.published == b.published ? 0 : (a.published < b.published ? 1 : -1);
                }
            });
            if (idx == 1) listBox.addView(sortChips());
        }
        if (idx == 2) {
            // تبويب الشورتس بيعرض تايلات رأسية 9:16 زي يوتيوب، مش كارتين أفقيين.
            if (filtered.isEmpty()) {
                TextView e = Ui.text(this, "مفيش شورتس على القناة دي.", 13, Ui.TEXT2, false);
                e.setPadding(Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20));
                listBox.addView(e);
                return;
            }
            int per = 4;
            int w = (getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 24) - Ui.dp(this, 10) * (per - 1)) / per;
            LinearLayout row = null;
            int k = 0;
            for (final Model.Video sv : filtered) {
                if (k % per == 0) {
                    row = Ui.horizontal(this);
                    row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), 0);
                    listBox.addView(row);
                }
                View card = Ui.shortCard(this, sv, new Runnable() {
                    public void run() {
                        Db.get().markWatched(sv.id);
                        android.content.Intent i = new android.content.Intent(ChannelActivity.this, WatchActivity.class);
                        i.putExtra("vid", sv.id);
                        startActivity(i);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, Ui.dp(this, 10), 0);
                row.addView(card, lp);
                k++;
            }
            return;
        }
        int shown = filtered.size();
        int cols = gridColumns();
        LinearLayout gridHost = Ui.vertical(this);
        listBox.addView(gridHost);
        Ui.fillGrid(this, gridHost, filtered, cols, new Ui.VideoTap() {
            public void onVideo(Model.Video v) {
                Db.get().markWatched(v.id);
                android.content.Intent i = new android.content.Intent(ChannelActivity.this, WatchActivity.class);
                i.putExtra("vid", v.id);
                startActivity(i);
            }
        });
        if (shown == 0) {
            TextView t = Ui.text(this, idx == 2 ? "مفيش شورتس على القناة دي (أو محتاج مفتاح API لمعرفة المدة)." : "القناة دي مفيش فيها فيديوهات منزّلة لحد دلوقتي.", 13, Ui.TEXT2, false);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20));
            listBox.addView(t);
        }
    }

    /** «حول»: الوصف الحقيقي للقناة وبياناتها، زي تاب About في يوتيوب. */
    private void aboutTab() {
        aboutOpen = true;
        Model.Channel c = Catalog.channel(channelId);
        int vids = Db.get().byChannel(channelId, 500).size();
        LinearLayout card = Ui.vertical(this);
        card.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 14));
        card.addView(Ui.text(this, "الوصف", 13.5f, Ui.TEXT, true));
        String desc = c == null || c.desc == null || c.desc.length() == 0
                ? "قناة من قائمة القنوات الموثوقة في تبصرة تيوب." : c.desc;
        TextView d = Ui.text(this, desc, 12.5f, Ui.TEXT2, false);
        d.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
        d.setLineSpacing(0, 1.25f);
        card.addView(d);
        card.addView(row("المعرّف", c == null || c.handle == null ? "" : c.handle));
        card.addView(row("التصنيف", c == null || c.category == null ? "" : c.category));
        card.addView(row("عدد الفيديوهات", vids + ""));
        card.addView(row("المشتركون", subsN >= 0 ? Ui.num(subsN) : "—"));
        listBox.addView(card);
    }

    private long subsN = -1;
    private boolean aboutOpen = false;

    private View row(String k, String v) {
        LinearLayout r = Ui.horizontal(this);
        r.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 5));
        r.addView(Ui.text(this, k, 12.5f, Ui.TEXT2, false));
        r.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        r.addView(Ui.text(this, v, 12.5f, Ui.TEXT, true));
        return r;
    }

    /** بحث جوه القناة: بيفلتر فيديوهاتها بالكلمة. */
    private void askChannelSearch() {
        final android.widget.EditText in = new android.widget.EditText(this);
        in.setHint("ابحث في القناة");
        in.setHintTextColor(Ui.TEXT2);
        in.setTextColor(Ui.TEXT);
        in.setTypeface(Ui.font(this, false));
        in.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        new android.app.AlertDialog.Builder(this)
            .setTitle("ابحث في " + (Catalog.channel(channelId) == null ? "القناة" : Catalog.channel(channelId).name))
            .setView(in)
            .setPositiveButton("ابحث", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int w) {
                    channelQuery = in.getText().toString().trim();
                    showTab(1);
                }
            })
            .setNeutralButton("إلغاء الفلتر", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int w) { channelQuery = ""; showTab(1); }
            })
            .show();
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }
}
