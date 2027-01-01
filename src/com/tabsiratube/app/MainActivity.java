package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private FrameLayout content;
    private LinearLayout nav;
    private TextView[] navLabels = new TextView[5];
    private ImageView[] navIcons = new ImageView[5];
    private int tab = 0;
    private String category = Catalog.CAT_ALL;
    private boolean refreshing = false;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(topBar());
        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(bottomBar());
        setContentView(root);
        show(0);
        Update.check(this);
        Views.sync();
        if (Db.get().videoCount() == 0) refreshFeeds(true);
        handleAuthRedirect(getIntent());
    }

    private View topBar() {
        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        bar.setBackgroundColor(Ui.BG);

        View av = Ui.avatar(this, "ي", 28, 0xFF0E7C7B);
        bar.addView(tap(av, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        }));
        bar.addView(Ui.spacer(this, 10));
        // Brand: a red wordmark with the play triangle, like YouTube's own header.
        TextView name = Ui.text(this, "\u25B6  تبصرة تيوب", 19, 0xFFDC2828, true);
        name.setLetterSpacing(0f);
        bar.addView(name);

        bar.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(0, 1, 1f));

        bar.addView(tap(Ui.icon(this, R.drawable.ic_bell, Ui.TEXT, 24), new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, NotificationsActivity.class)); }
        }));
        bar.addView(Ui.spacer(this, 14));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_search, Ui.TEXT, 24), new Runnable() {
            public void run() { showSearch(); }
        }));
        bar.addView(Ui.spacer(this, 14));
        return bar;
    }

    /** Comes back from the browser after Google sign-in. */
    private void handleAuthRedirect(Intent intent) {
        if (!Auth.isRedirect(intent)) return;
        final Intent data = intent;
        Auth.finish(this, data, new Auth.Done() {
            public void run(boolean ok, String message) {
                show(4);
                // Sign-in failures stay silent; the account row simply stays signed out.
                if (ok) android.widget.Toast.makeText(MainActivity.this, message, android.widget.Toast.LENGTH_SHORT).show();
                if (ok && Prefs.pendingPublish()) {
                    Prefs.setPendingPublish(false);
                    Intent pub = new Intent(MainActivity.this, PublishActivity.class);
                    pub.putExtra(PublishActivity.EXTRA_MODE, Db.get().myChannel() == null
                            ? PublishActivity.MODE_CHANNEL : PublishActivity.MODE_UPLOAD);
                    startActivity(pub);
                }
            }
        });
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleAuthRedirect(intent);
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }

    private View bottomBar() {
        nav = Ui.horizontal(this);
        nav.setBackgroundColor(Prefs.darkTheme(this) ? Ui.SURFACE : Ui.BG);
        nav.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 14));
        int[] icons = {R.drawable.ic_home_o, R.drawable.ic_shorts_o, R.drawable.ic_plus, R.drawable.ic_subs_o, R.drawable.ic_library};
        int[] iconsOn = {R.drawable.ic_home, R.drawable.ic_shorts, R.drawable.ic_plus, R.drawable.ic_subs, R.drawable.ic_library};
        String[] labels = {"الرئيسية", "Shorts", "", "الاشتراكات", "أنت"};
        for (int i = 0; i < 5; i++) {
            LinearLayout item = Ui.vertical(this);
            item.setGravity(Gravity.CENTER);
            if (i == 4) {
                android.widget.FrameLayout holder = new android.widget.FrameLayout(this);
                View av = Ui.avatar(this, "ي", 24, 0xFF0E7C7B);
                holder.addView(av);
                item.addView(holder, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
            } else {
                ImageView ic = Ui.icon(this, icons[i], i == 0 ? Ui.TEXT : Ui.TEXT2, i == 2 ? 26 : 24);
                navIcons[i] = ic;
                item.addView(ic);
            }
            TextView t = Ui.text(this, labels[i], 10f, i == 0 ? Ui.TEXT : Ui.TEXT2, false);
            t.setPadding(0, Ui.dp(this, 2), 0, 0);
            t.setSingleLine(true);
            t.setTextSize(10f);
            t.setEllipsize(null);
            t.setHorizontallyScrolling(false);
            t.setLetterSpacing(0f);
            t.setGravity(Gravity.CENTER);
            t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            // Optical centering: Arabic ink sits left of the advance box, measured on the render.
            t.setTranslationX(0f);
            item.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            navLabels[i] = t;
            final int idx = i;
            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onTab(idx); }
            });
            nav.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        return nav;
    }

    private void onTab(int idx) {
        if (idx == 1) { startActivity(new Intent(this, ShortsActivity.class)); return; }
        if (idx == 2) {
            // "إنشاء" asks which kind first, like YouTube's create sheet.
            if (!Prefs.signedIn()) {
                Intent si = new Intent(this, SignInActivity.class);
                si.putExtra(SignInActivity.EXTRA_THEN_PUBLISH, true);
                startActivity(si);
                return;
            }
            final String[] kinds = {"رفع فيديو", "إنشاء Shorts"};
            new android.app.AlertDialog.Builder(this)
                    .setTitle("إنشاء")
                    .setItems(kinds, new android.content.DialogInterface.OnClickListener() {
                        public void onClick(android.content.DialogInterface d, int which) {
                            if (which == 0) openPublish();
                            else openPublishShort();
                        }
                    })
                    .show();
            return;
        }
        show(idx);
    }

    /** Opens the upload screen with the short form already selected. */
    private void openPublishShort() {
        Intent i = new Intent(MainActivity.this, PublishActivity.class);
        i.putExtra(PublishActivity.EXTRA_MODE,
                Db.get().myChannel() == null ? PublishActivity.MODE_CHANNEL : PublishActivity.MODE_UPLOAD);
        i.putExtra(PublishActivity.EXTRA_SHORT, true);
        startActivity(i);
    }

    /** ينشر: إنشاء قناة أول مرة، وبعدها رفع فيديو. */
    private void openPublish() {
        Intent i = new Intent(MainActivity.this, PublishActivity.class);
        i.putExtra(PublishActivity.EXTRA_MODE,
                Db.get().myChannel() == null ? PublishActivity.MODE_CHANNEL : PublishActivity.MODE_UPLOAD);
        startActivity(i);
    }

    private void show(int idx) {
        tab = idx;
        int[] onI = {R.drawable.ic_home, R.drawable.ic_shorts, R.drawable.ic_plus, R.drawable.ic_subs, R.drawable.ic_library};
        int[] offI = {R.drawable.ic_home_o, R.drawable.ic_shorts_o, R.drawable.ic_plus, R.drawable.ic_subs_o, R.drawable.ic_library};
        for (int i = 0; i < 5; i++) {
            if (navLabels[i] != null) navLabels[i].setTextColor(i == idx ? Ui.TEXT : Ui.TEXT2);
            if (navIcons[i] != null) {
                navIcons[i].setImageResource(i == idx ? onI[i] : offI[i]);
                navIcons[i].setColorFilter(i == idx ? Ui.TEXT : Ui.TEXT2);
            }
        }
        content.removeAllViews();
        View v;
        if (idx == 0) v = home();
        else if (idx == 1) v = shorts();
        else if (idx == 3) v = subs();
        else v = library();
        content.addView(v);
    }

    private int gridColumns() {
        float w = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density;
        if (w >= 1000) return 4;
        if (w >= 700) return 3;
        return 2;
    }


    /** Owner-published videos, pinned above everything so every user sees them. */
    private View adminShelf() {
        final List<Model.Video> adm = Db.get().adminVideos(10);
        if (adm.isEmpty()) return null;
        LinearLayout box = Ui.vertical(this);
        LinearLayout head = Ui.horizontal(this);
        head.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 2));
        head.addView(Ui.icon(this, R.drawable.ic_library, Ui.GOLD, 20));
        TextView t = Ui.text(this, "من الإدارة", 15f, Ui.TEXT, true);
        t.setPadding(0, 0, Ui.dp(this, 8), 0);
        head.addView(t);
        box.addView(head);
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 8));
        int cw = (int) (getResources().getDisplayMetrics().widthPixels * 0.62f);
        for (Model.Video v : adm) {
            View card = Ui.videoCardCompact(this, v, open(v));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cw, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 10), 0);
            row.addView(card, lp);
        }
        h.addView(row);
        box.addView(h);
        return box;
    }

    /** YouTube-style Shorts row above the feed. Built only from real short videos we have. */
    private View shortsShelf() {
        final List<Model.Video> sh = Db.get().shorts(14);
        if (sh.isEmpty()) return null;
        LinearLayout box = Ui.vertical(this);
        LinearLayout head = Ui.horizontal(this);
        head.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 2));
        head.addView(Ui.icon(this, R.drawable.ic_shorts_on, Ui.RED, 22));
        TextView t = Ui.text(this, "Shorts", 15f, Ui.TEXT, true);
        t.setPadding(0, 0, Ui.dp(this, 8), 0);
        head.addView(t);
        box.addView(head);
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 8));
        int cw = Ui.dp(this, 150);
        for (Model.Video v : sh) {
            final Model.Video sv = v;
            View card = Ui.shortCard(this, v, new Runnable() { public void run() { openShorts(sv); } });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cw, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            row.addView(card, lp);
        }
        h.addView(row);
        box.addView(h);
        return box;
    }

    private View chips() {
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        for (final String cat : Catalog.CATEGORIES) {
            boolean on = cat.equals(category);
            if (!on && !cat.equals(Catalog.CAT_ALL) && Db.get().countInCategory(cat) == 0) continue;
            TextView t = Ui.text(this, cat, 12.5f, Ui.chipText(this, on), on);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
            t.setBackground(Ui.chipBg(this, on));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 8), 0);
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { category = cat; show(0); }
            });
            row.addView(t, lp);
        }
        h.addView(row);
        return h;
    }

    private View home() {
        LinearLayout root = Ui.vertical(this);
        root.addView(chips());
        final ListView list = new ListView(this);
        list.setDivider(null);
        list.setVerticalScrollBarEnabled(false);
        list.setDividerHeight(0);
        list.setBackgroundColor(Ui.BG);
        final int cols = gridColumns();
        final VideoAdapter ad = new VideoAdapter(this, new VideoAdapter.Click() {
            public void onVideo(Model.Video v) { openVideo(v); }
        }, cols);
        list.setAdapter(ad);
        View admin = adminShelf();
        if (admin != null) list.addHeaderView(admin, null, false);
        View shelf = shortsShelf();
        if (shelf != null) list.addHeaderView(shelf, null, false);
        list.addHeaderView(sectionTitle("مقترح لك"), null, false);
        // Keep the start point inside the range where a full first page still fits, or the grid comes up empty.
        int catCount = Db.get().countInCategory(category);
        final int startAt = (int) (Math.random() * Math.max(1, Math.max(1, catCount - 12 * cols)));
        ad.setAll(Db.get().feedLong(category, startAt, 12 * cols));
        // A thin category must not leave the bottom of the screen empty: top the first page up from the whole feed.
        if (ad.getCount() < cols * 4) {
            List<Model.Video> top = Db.get().feedLong(Catalog.CAT_ALL, 0, 12 * cols);
            if (top.size() > ad.getCount()) ad.setAll(top);
        }
        list.setOnScrollListener(new AbsListView.OnScrollListener() {
            public void onScrollStateChanged(AbsListView v, int s) { }
            public void onScroll(AbsListView v, int first, int visible, int total) {
                if (total > 0 && first + visible >= total - 2) {
                    List<Model.Video> more = Db.get().feedLong(category, startAt + ad.getCount(), 12 * cols);
                    if (more.isEmpty()) { if (!refreshing && ad.getCount() > 0) refreshFeeds(false); }
                    else ad.addAll(more);
                }
            }
        });
        // pull down at the top to refresh, like the YouTube app
        final float[] startY = {0};
        final boolean[] pulling = {false};
        list.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, android.view.MotionEvent e) {
                if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    startY[0] = e.getY();
                    pulling[0] = list.getFirstVisiblePosition() == 0
                            && (list.getChildAt(0) == null || list.getChildAt(0).getTop() >= 0);
                } else if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
                    if (pulling[0] && e.getY() - startY[0] > Ui.dp(MainActivity.this, 70)) refreshFeeds(false);
                    pulling[0] = false;
                }
                return false;
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    /** «شوف تاني»: what the user actually watched, newest first. */
    private View watchAgainShelf() {
        final List<Model.Video> hist = Db.get().historyList();
        if (hist.isEmpty()) return null;
        LinearLayout box = Ui.vertical(this);
        LinearLayout head = Ui.horizontal(this);
        head.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 2));
        head.addView(Ui.icon(this, R.drawable.ic_refresh, Ui.TEXT2, 20));
        TextView t = Ui.text(this, "شوف تاني", 15f, Ui.TEXT, true);
        t.setPadding(0, 0, Ui.dp(this, 8), 0);
        head.addView(t);
        box.addView(head);
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 8));
        int cw = (int) (getResources().getDisplayMetrics().widthPixels * 0.62f);
        int n = 0;
        for (Model.Video v : hist) {
            if (n++ >= 10) break;
            View card = Ui.videoCardCompact(this, v, open(v));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cw, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 10), 0);
            row.addView(card, lp);
        }
        h.addView(row);
        box.addView(h);
        return box;
    }

    private void refreshFeeds(final boolean firstLoad) {
        if (refreshing) return;
        refreshing = true;
        // Refresh stays silent: no status toast, no error toast. The list just updates.
        Feed.refresh(this, new Feed.Done() {
            public void onDone(int channels, int videos, String error) {
                refreshing = false;
                if (tab == 0) show(0);
                // Failures stay silent: the feed simply keeps what it already has.
            }
        });
    }

    private View shorts() {
        LinearLayout root = Ui.vertical(this);
        TextView h = Ui.text(this, "شورتس", 17, Ui.TEXT, true);
        h.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 6));
        root.addView(h);
        final ListView list = new ListView(this);
        list.setDivider(null);
        list.setVerticalScrollBarEnabled(false);
        final VideoAdapter ad = new VideoAdapter(this, new VideoAdapter.Click() {
            public void onVideo(Model.Video v) { openVideo(v); }
        });
        list.setAdapter(ad);
        List<Model.Video> all = Db.get().feed(Catalog.CAT_ALL, 0, 200);
        List<Model.Video> sh = new ArrayList<Model.Video>();
        for (Model.Video v : all) if (v.dur > 0 && v.dur <= 60) sh.add(v);
        ad.setAll(sh);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private View subs() {
        LinearLayout root = Ui.vertical(this);
        TextView h = Ui.text(this, "الاشتراكات", 17, Ui.TEXT, true);
        h.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 6));
        root.addView(h);
        LinearLayout list = Ui.vertical(this);
        List<Model.Channel> subs = Db.get().subChannels();
        if (subs.isEmpty()) {
            TextView t = Ui.text(this, "لسه مش مشترك في قنوات.\nافتح أي قناة واضغط «اشترك».", 13, Ui.TEXT2, false);
            t.setPadding(Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20));
            list.addView(t);
        }
        for (Model.Channel c : subs) list.addView(channelRow(c));
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    private View channelRow(final Model.Channel c) {
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        row.addView(Ui.avatar(this, c.name, 40, 0xFF0E7C7B));
        LinearLayout col = Ui.vertical(this);
        col.setPadding(0, 0, Ui.dp(this, 12), 0);
        col.addView(Ui.text(this, c.name, 14, Ui.TEXT, true));
        col.addView(Ui.text(this, c.handle, 12, Ui.TEXT2, false));
        row.addView(col);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, ChannelActivity.class);
                i.putExtra("cid", c.id);
                startActivity(i);
            }
        });
        return row;
    }


    /** One Library shelf at a time, chosen by the chips above it (YouTube's You page). */
    private void fillTail(LinearLayout host, int cardW) {
        List<Model.Video> rec = Db.get().feedLong(Catalog.CAT_ALL, 0, 10);
        if (rec.isEmpty()) return;
        host.addView(sectionTitle("مقترح لك"));
        host.addView(carousel(rec, cardW));
    }

    private void buildLibTab(LinearLayout host, int cardW) {
        host.removeAllViews();
        List<Model.Video> saved = Db.get().savedList();
        List<Model.Video> hist = Db.get().historyList();
        if (libTab == 0) {
            LinearLayout histHead = Ui.horizontal(this);
            histHead.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 6));
            histHead.addView(Ui.text(this, "السجل", 14, Ui.TEXT, true));
            histHead.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
            TextView all = Ui.text(this, "الكل", 12, Ui.TEAL, true);
            all.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { startActivity(new Intent(MainActivity.this, HistoryActivity.class)); }
            });
            histHead.addView(all);
            host.addView(histHead);
            if (hist.isEmpty()) host.addView(emptyLine("لسه مفتحتش فيديوهات."));
            else host.addView(carousel(hist, cardW));
        }
        if (libTab == 3) {
            List<Model.Video> liked = Db.get().likedList();
            if (liked.isEmpty()) host.addView(emptyLine("مفيش فيديوهات معجب بيها."));
            else host.addView(carousel(liked, cardW));
        }
        if (libTab == 1) {
            java.util.List<String[]> dls = Db.get().downloads();
            host.addView(sectionTitle("التحميلات"));
            if (dls.isEmpty()) host.addView(emptyLine("مفيش فيديوهات متحمّلة."));
            for (final String[] d : dls) {
                LinearLayout row = Ui.horizontal(this);
                row.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
                Model.Video v = Db.get().video(d[0]);
                row.addView(Ui.avatar(this, v == null ? "؟" : v.channelName, 34, 0xFF0E7C7B));
                LinearLayout col = Ui.vertical(this);
                col.setPadding(0, 0, Ui.dp(this, 10), 0);
                col.addView(Ui.text(this, v == null ? d[0] : v.title, 13, Ui.TEXT, true));
                long bytes = 0;
                try { bytes = Long.parseLong(d[1]); } catch (Exception ignored) { }
                long dur = 0;
                try { dur = Long.parseLong(d[3]); } catch (Exception ignored) { }
                col.addView(Ui.text(this, sizeLabel(bytes) + (dur > 0 ? " · " + Ui.dur(dur) : ""), 11.5f, Ui.TEXT2, false));
                row.addView(col);
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View x) {
                        Intent i = new Intent(MainActivity.this, WatchActivity.class);
                        i.putExtra("vid", d[0]);
                        startActivity(i);
                    }
                });
                host.addView(row);
            }
        }
        if (libTab == 2) {
            final java.util.List<String[]> pls = Db.get().playlists();
            if (!pls.isEmpty()) {
                host.addView(sectionTitle("قوايم التشغيل"));
                for (final String[] pl : pls) {
                    LinearLayout row = Ui.horizontal(this);
                    row.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
                    row.addView(Ui.icon(this, R.drawable.ic_library, Ui.TEXT2, 26));
                    LinearLayout col = Ui.vertical(this);
                    col.setPadding(0, 0, Ui.dp(this, 10), 0);
                    col.addView(Ui.text(this, pl[1], 13, Ui.TEXT, true));
                    col.addView(Ui.text(this, Db.get().playlistVideos(pl[0], 200).size() + " فيديو", 11.5f, Ui.TEXT2, false));
                    row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    row.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View x) {
                            Intent i = new Intent(MainActivity.this, PlaylistActivity.class);
                            i.putExtra("pid", pl[0]);
                            i.putExtra("name", pl[1]);
                            startActivity(i);
                        }
                    });
                    host.addView(row);
                }
            }
        }
        if (libTab != 2) {
            // Keep the page filled like YouTube: the other shelves sit under the selected one.
            java.util.List<String[]> pls2 = Db.get().playlists();
            host.addView(sectionTitle("قوايم التشغيل"));
            if (pls2.isEmpty()) host.addView(emptyLine("مفيش قوايم تشغيل لسه."));
            for (final String[] pl : pls2) {
                LinearLayout prow = Ui.horizontal(this);
                prow.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
                prow.addView(Ui.icon(this, R.drawable.ic_library, Ui.TEXT2, 26));
                LinearLayout pcol = Ui.vertical(this);
                pcol.setPadding(0, 0, Ui.dp(this, 10), 0);
                pcol.addView(Ui.text(this, pl[1], 13, Ui.TEXT, true));
                pcol.addView(Ui.text(this, Db.get().playlistVideos(pl[0], 200).size() + " فيديو", 11.5f, Ui.TEXT2, false));
                prow.addView(pcol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                prow.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View x) {
                        Intent i = new Intent(MainActivity.this, PlaylistActivity.class);
                        i.putExtra("pid", pl[0]);
                        i.putExtra("name", pl[1]);
                        startActivity(i);
                    }
                });
                host.addView(prow);
            }
            java.util.List<String[]> dls2 = Db.get().downloads();
            host.addView(sectionTitle("التحميلات"));
            if (dls2.isEmpty()) host.addView(emptyLine("مفيش فيديوهات متحمّلة."));
            for (final String[] d : dls2) {
                Model.Video v = Db.get().video(d[0]);
                LinearLayout drow = Ui.horizontal(this);
                drow.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
                drow.addView(Ui.avatar(this, v == null ? "؟" : v.channelName, 34, 0xFF0E7C7B));
                LinearLayout dcol = Ui.vertical(this);
                dcol.setPadding(0, 0, Ui.dp(this, 10), 0);
                dcol.addView(Ui.text(this, v == null ? d[0] : v.title, 13, Ui.TEXT, true));
                drow.addView(dcol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                drow.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View x) {
                        Intent i = new Intent(MainActivity.this, WatchActivity.class);
                        i.putExtra("vid", d[0]);
                        startActivity(i);
                    }
                });
                host.addView(drow);
            }
            if (libTab != 4) {
                host.addView(sectionTitle("محفوظ للمشاهدة لاحقًا"));
                if (saved.isEmpty()) host.addView(emptyLine("مفيش فيديوهات محفوظة."));
                else host.addView(carousel(saved, cardW));
            }
            fillTail(host, cardW);
        }
        if (libTab == 4) {
            host.addView(sectionTitle("محفوظ للمشاهدة لاحقًا"));
            if (saved.isEmpty()) host.addView(emptyLine("مفيش فيديوهات محفوظة. اضغط «حفظ» في أي فيديو."));
            else host.addView(carousel(saved, cardW));
        }
    }

    /** One tappable row on the You page: icon plus label, YouTube's list style. */
    private View youEntry(String label, int icon, final Runnable action) {
        LinearLayout row = Ui.horizontal(this);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        row.setBackground(Ui.round(Ui.SURFACE, 12, this));
        row.addView(Ui.icon(this, icon, Ui.TEXT, 20));
        row.addView(Ui.spacer(this, 8));
        row.addView(Ui.text(this, label, 13, Ui.TEXT, true));
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { action.run(); }
        });
        return row;
    }

    private View library() {
        LinearLayout root = Ui.vertical(this);

        // You page header, like YouTube: avatar, name, @handle, then "view channel".
        final String who = Prefs.accountName().length() > 0 ? Prefs.accountName() : "يوسف";
        LinearLayout head = Ui.horizontal(this);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 6));
        head.addView(Ui.avatar(this, who, 48, 0xFF0E7C7B));
        head.addView(Ui.spacer(this, 12));
        LinearLayout hcol = Ui.vertical(this);
        hcol.setGravity(android.view.Gravity.RIGHT);
        hcol.addView(Ui.text(this, who, 17, Ui.TEXT, true));
        String handle = Prefs.accountEmail().length() > 0 ? "@" + Prefs.accountEmail().split("@")[0] : "@tabsiratube";
        hcol.addView(Ui.text(this, handle, 12.5f, Ui.TEXT2, false));
        head.addView(hcol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView viewCh = Ui.text(this, "عرض القناة", 12, Ui.TEXT, true);
        viewCh.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        viewCh.setBackground(Ui.round(Ui.SURFACE2, 18, this));
        viewCh.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Model.Channel mine = Db.get().myChannel();
                Intent i = new Intent(MainActivity.this, ChannelActivity.class);
                if (mine != null) i.putExtra("cid", mine.id);
                startActivity(i);
            }
        });
        head.addView(viewCh);
        head.addView(Ui.spacer(this, 6));
        head.addView(tap(Ui.icon(this, R.drawable.ic_settings, Ui.TEXT2, 24), new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        }));
        root.addView(head);

        final LinearLayout body = Ui.vertical(this);
        body.addView(accountRow());
        LinearLayout quick = Ui.horizontal(this);
        quick.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 6));
        quick.addView(youEntry("الإعدادات", R.drawable.ic_settings, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        quick.addView(Ui.spacer(this, 8));
        quick.addView(youEntry("المصحف", R.drawable.ic_book, new Runnable() {
            public void run() { startActivity(new Intent(MainActivity.this, MushafActivity.class)); }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(quick);
        if (Prefs.signedIn()) {
            if (Db.get().myChannel() == null) body.addView(publishRow("أنشئ قناتك", "اسم وصورة، وتبدأ تنشر", PublishActivity.MODE_CHANNEL));
            else body.addView(publishRow("رفع فيديو", "من الجهاز، وبعد مراجعة ينشر", PublishActivity.MODE_UPLOAD));
            body.addView(studioRow());
            if (Prefs.isOwner()) {
                int n = Db.get().pendingList("pending").size();
                body.addView(publishRow("لوحة المالك", Db.get().reports().isEmpty() ? "حذف فيديوهات وقنوات وحظر" : Db.get().reports().size() + " بلاغ", PublishActivity.MODE_REVIEW));
            }
        }
        final List<Model.Video> saved = Db.get().savedList();
        final List<Model.Video> hist = Db.get().historyList();
        // Shelf cards keep a sane width on a tablet instead of growing to 62% of an 800dp screen.
        final int cardW = Math.min((int) (getResources().getDisplayMetrics().widthPixels * 0.62f),
                Ui.dp(this, 230));

        // YouTube's Library chips: one shelf at a time instead of every section stacked.
        final String[] libNames = {"الأحدث", "المحمّل", "قوائم التشغيل", "المعجب بها", "المشاهدة لاحقًا"};
        final LinearLayout libHost = Ui.vertical(this);
        final LinearLayout libChips = Ui.horizontal(this);
        libChips.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 4));
        final Runnable[] paintLib = new Runnable[1];
        paintLib[0] = new Runnable() {
            public void run() {
                libChips.removeAllViews();
                for (int i = 0; i < libNames.length; i++) {
                    boolean on = i == libTab;
                    TextView t = Ui.text(MainActivity.this, libNames[i], 12, Ui.chipText(MainActivity.this, on), on);
                    t.setPadding(Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 6), Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 6));
                    t.setBackground(Ui.chipBg(MainActivity.this, on));
                    final int idx = i;
                    t.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) { libTab = idx; paintLib[0].run(); buildLibTab(libHost, cardW); }
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.setMargins(0, 0, Ui.dp(MainActivity.this, 8), 0);
                    libChips.addView(t, lp);
                }
            }
        };
        paintLib[0].run();
        body.addView(libChips);
        body.addView(libHost);
        buildLibTab(libHost, cardW);

        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    /** Sign-in row: Google account state, or the sign-in button when signed out. */
    private View accountRow() {
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 10));
        final boolean in = Prefs.signedIn();
        if (in) {
            row.addView(Ui.avatar(this, Prefs.accountName(), 40, 0xFF0E7C7B));
            LinearLayout col = Ui.vertical(this);
            col.setPadding(0, 0, Ui.dp(this, 12), 0);
            col.addView(Ui.text(this, Prefs.accountName(), 14, Ui.TEXT, true));
            col.addView(Ui.text(this, Prefs.accountEmail(), 12, Ui.TEXT2, false));
            row.addView(col);
            row.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(0, 1, 1f));
            row.addView(tap(Ui.text(this, "خروج", 12.5f, Ui.TEXT2, true), new Runnable() {
                public void run() { Auth.signOut(); show(4); }
            }));
        } else {
            row.addView(Ui.avatar(this, "G", 40, 0xFF0E7C7B));
            LinearLayout col = Ui.vertical(this);
            col.setPadding(0, 0, Ui.dp(this, 12), 0);
            col.addView(Ui.text(this, "تسجيل الدخول بجوجل", 14, Ui.TEXT, true));
            col.addView(Ui.text(this, "عشان الإعجابات تتحفظ باسمك", 12, Ui.TEXT2, false));
            row.addView(col);
            row.setBackground(Ui.round(Ui.SURFACE, 12, this));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Auth.signInGoogle(MainActivity.this, new Auth.Done() {
                        public void run(final boolean ok, final String msg) {
                            runOnUiThread(new Runnable() {
                                public void run() {
                                    android.widget.Toast.makeText(MainActivity.this,
                                            ok ? "اتسجل الدخول: " + msg : msg,
                                            android.widget.Toast.LENGTH_LONG).show();
                                    if (ok) show(4);
                                }
                            });
                        }
                    });
                }
            });
        }
        return row;
    }

    /** Row that opens one of the publishing screens. */
    /** سطر الاستوديو في صفحة «أنت»، زي YouTube Studio في تطبيق يوتيوب. */
    private View studioRow() {
        LinearLayout row = Ui.horizontal(this);
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        row.setBackground(Ui.round(Ui.SURFACE, 12, this));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 8);
        row.setLayoutParams(lp);
        row.addView(Ui.avatar(this, "S", 34, Ui.GOLD));
        row.addView(Ui.spacer(this, 10));
        LinearLayout col = Ui.vertical(this);
        col.addView(Ui.text(this, "استوديو تبصرة تيوب", 13.5f, Ui.TEXT, true));
        col.addView(Ui.text(this, Prefs.analyticsConnected() ? "الإحصاءات متصلة" : "إحصاءات القناة — ربط الحساب", 11.5f, Ui.TEXT2, false));
        row.addView(col);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { startActivity(new android.content.Intent(MainActivity.this, StudioActivity.class)); }
        });
        return row;
    }

    private View publishRow(String title, String sub, final int mode) {
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        LinearLayout col = Ui.vertical(this);
        col.setPadding(0, 0, 0, 0);
        col.addView(Ui.text(this, title, 14, Ui.TEXT, true));
        col.addView(Ui.text(this, sub, 12, Ui.TEXT2, false));
        row.addView(col);
        row.addView(Ui.spacer(this, 1), new LinearLayout.LayoutParams(0, 1, 1f));
        row.addView(Ui.icon(this, R.drawable.ic_chevron, Ui.TEXT2, 18));
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(MainActivity.this, PublishActivity.class);
                i.putExtra(PublishActivity.EXTRA_MODE, mode);
                startActivity(i);
            }
        });
        return row;
    }

    /** Horizontal shelf like YouTube's history/playlists rows. */
    private View carousel(List<Model.Video> list, int cardW) {
        HorizontalScrollView h = new HorizontalScrollView(this);
        h.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 6));
        for (Model.Video v : list) {
            View card = Ui.videoCardCompact(this, v, open(v));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 10), 0);
            row.addView(card, lp);
        }
        h.addView(row);
        return h;
    }

    private Runnable open(final Model.Video v) {
        return new Runnable() { public void run() { openVideo(v); } };
    }

    private View sectionTitle(String s) {
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 6));
        row.addView(Ui.text(this, s, 16f, Ui.TEXT, true));
        row.addView(Ui.icon(this, R.drawable.ic_chevron, Ui.TEXT2, 18));
        return row;
    }

    private String sizeLabel(long b) {
        if (b <= 0) return "";
        if (b < 1024 * 1024) return (b / 1024) + " كيلوبايت";
        return String.format(java.util.Locale.US, "%.1f ميجا", b / (1024.0 * 1024.0));
    }

    private View emptyLine(String s) {
        TextView t = Ui.text(this, s, 12.5f, Ui.TEXT2, false);
        t.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 12));
        return t;
    }

    private int searchSort = 0, searchType = 0, searchLen = 0, searchDate = 0, libTab = 0;
    private EditText searchField;   // 0 relevance, 1 newest, 2 most viewed, 3 shortest

    private void showSearch() {
        content.removeAllViews();
        LinearLayout root = Ui.vertical(this);
        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        final EditText e = new EditText(this);
        e.setHint("ابحث في الفيديوهات والقنوات");
        e.setHintTextColor(Ui.TEXT2);
        e.setTextColor(Ui.TEXT);
        e.setTypeface(Ui.font(this, false));
        e.setSingleLine(true);
        e.setBackground(Ui.round(Ui.SURFACE, 20, this));
        e.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        searchField = e;
        bar.addView(e, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(Ui.spacer(this, 8));
        bar.addView(tap(Ui.text(this, "إلغاء", 13, Ui.TEAL, true), new Runnable() {
            public void run() { show(0); }
        }));
        root.addView(bar);

        final LinearLayout chipsRow = Ui.horizontal(this);
        chipsRow.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), Ui.dp(this, 6));
        android.widget.HorizontalScrollView chipsScroll = new android.widget.HorizontalScrollView(this);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        chipsScroll.addView(chipsRow);
        root.addView(chipsScroll);
        final Runnable[] paintChips = new Runnable[1];
        paintChips[0] = new Runnable() {
            public void run() {
                chipsRow.removeAllViews();
                // YouTube's current search bar: type chips first, then a Filters button.
                String[] names = {"الكل", "فيديوهات", "Shorts"};
                for (int i = 0; i < names.length; i++) {
                    boolean on = i == searchType;
                    TextView t = Ui.text(MainActivity.this, names[i], 12, Ui.chipText(MainActivity.this, on), on);
                    t.setPadding(Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 6), Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 6));
                    t.setBackground(Ui.chipBg(MainActivity.this, on));
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.setMargins(0, 0, Ui.dp(MainActivity.this, 8), 0);
                    final int idx = i;
                    t.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            searchType = idx;
                            paintChips[0].run();
                            EditText box = searchField;
                            if (box != null && box.getText().toString().trim().length() > 1) {
                                // re-run the search with the new type
                                box.setText(box.getText().toString());
                            }
                        }
                    });
                    chipsRow.addView(t, lp);
                }
                TextView filters = Ui.text(MainActivity.this, "الفلاتر ⚙", 12, Ui.chipText(MainActivity.this, false), true);
                filters.setPadding(Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 6), Ui.dp(MainActivity.this, 12), Ui.dp(MainActivity.this, 6));
                filters.setBackground(Ui.chipBg(MainActivity.this, false));
                filters.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { searchFilters(); }
                });
                LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                flp.setMargins(0, 0, Ui.dp(MainActivity.this, 8), 0);
                chipsRow.addView(filters, flp);
            }
        };
        paintChips[0].run();

        final LinearLayout results = Ui.vertical(this);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(results);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            public void onTextChanged(CharSequence s, int a, int b, int c) { }
            public void afterTextChanged(Editable s) {
                final String q = s.toString().trim();
                results.removeAllViews();
                if (q.length() == 0) { showSearchHistory(results, e, chipsRow); return; }
                if (q.length() < 2) { showSuggestions(results, q, e); return; }
                Db.get().addSearch(q);
                chipsRow.setVisibility(View.VISIBLE);   // type chips belong with results, even on a first search
                fillSearchResults(results, q);
                // Local cache first, then the server catalogue, which holds everything else.
                final int my = ++searchToken;
                Threads.io().execute(new Runnable() {
                    public void run() {
                        final int got = Remote.search(q, 40);
                        if (got <= 0) return;
                        Threads.main().post(new Runnable() {
                            public void run() {
                                if (my != searchToken) return;
                                results.removeAllViews();
                                fillSearchResults(results, q);
                            }
                        });
                    }
                });
            }
        });
        e.requestFocus();
        showSearchHistory(results, e, chipsRow);
        content.addView(root);
    }

    private int searchToken = 0;

    /** As-you-type suggestions: matching channel names and video titles, five at most. */
    private void showSuggestions(final LinearLayout results, final String q, final EditText field) {
        List<Model.Channel> chs = (searchType == 0 || searchType == 3)
                ? Db.get().searchChannels(q) : new ArrayList<Model.Channel>();
        List<Model.Video> vids = Db.get().search(q, 6);
        int shown = 0;
        for (final Model.Channel c : chs) {
            if (shown++ >= 5) break;
            results.addView(suggestionRow(c.name, new Runnable() {
                public void run() { field.setText(c.name); field.setSelection(field.getText().length()); }
            }));
        }
        for (final Model.Video v : vids) {
            if (shown++ >= 5) break;
            results.addView(suggestionRow(v.title, new Runnable() {
                public void run() { field.setText(v.title); field.setSelection(field.getText().length()); }
            }));
        }
    }

    private View suggestionRow(String text, final Runnable onClick) {
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        row.addView(Ui.icon(this, R.drawable.ic_search, Ui.TEXT2, 16));
        TextView t = Ui.text(this, text, 13, Ui.TEXT, false);
        t.setSingleLine(true);
        t.setPadding(Ui.dp(this, 10), 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { onClick.run(); } });
        return row;
    }

    /** Recent searches, shown when the field is empty. */
    private void showSearchHistory(final LinearLayout results, final EditText field, final LinearLayout chipsRow) {
        final List<String> hist = Db.get().searchHistory(10);
        chipsRow.setVisibility(hist.isEmpty() ? View.GONE : View.VISIBLE);
        if (hist.isEmpty()) return;
        LinearLayout head = Ui.horizontal(this);
        head.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 4));
        TextView t = Ui.text(this, "عمليات بحث أخيرة", 13, Ui.TEXT, true);
        head.addView(t);
        head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView clr = Ui.text(this, "مسح", 12, Ui.TEAL, true);
        clr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Db.get().clearSearchHistory(); results.removeAllViews(); }
        });
        head.addView(clr);
        results.addView(head);
        for (final String h : hist) {
            results.addView(suggestionRow(h, new Runnable() {
                public void run() { field.setText(h); field.setSelection(field.getText().length()); }
            }));
        }
    }

    /** YouTube's Search filters panel: type, duration, upload date and sort, applied to the results. */
    private void searchFilters() {
        final String[][] groups = {
                {"النوع", "الكل", "فيديوهات", "Shorts", "قنوات", "قوائم تشغيل"},
                {"المدة", "أي مدة", "أقل من ٣ دقايق", "٣–٢٠ دقيقة", "أكثر من ٢٠ دقيقة"},
                {"تاريخ الرفع", "أي وقت", "النهاردة", "الأسبوع ده", "الشهر ده", "السنة دي"},
                {"الترتيب", "الأكثر صلة", "الأحدث", "الأكثر مشاهدة"}};
        LinearLayout box = Ui.vertical(this);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        final int[][] state = {{searchType, searchLen, searchDate, searchSort}};
        final android.app.AlertDialog[] dlg = new android.app.AlertDialog[1];
        final Runnable[] repaint = new Runnable[1];
        repaint[0] = new Runnable() {
            public void run() {
                box.removeAllViews();
                for (int g = 0; g < groups.length; g++) {
                    TextView head = Ui.text(MainActivity.this, groups[g][0], 12.5f, Ui.TEXT2, true);
                    head.setPadding(0, Ui.dp(MainActivity.this, 12), 0, Ui.dp(MainActivity.this, 4));
                    box.addView(head);
                    for (int i = 1; i < groups[g].length; i++) {
                        boolean on = state[0][g] == (i - 1);
                        TextView row = Ui.text(MainActivity.this, groups[g][i], 13f,
                                on ? Ui.TEAL : Ui.TEXT, on);
                        row.setPadding(Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 9),
                                Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 9));
                        final int group = g, val = i - 1;
                        row.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                state[0][group] = val;
                                repaint[0].run();
                            }
                        });
                        box.addView(row);
                    }
                }
            }
        };
        repaint[0].run();
        android.widget.ScrollView sc = new android.widget.ScrollView(this);
        sc.addView(box);
        dlg[0] = new android.app.AlertDialog.Builder(this)
                .setTitle("الفلاتر")
                .setView(sc)
                .setPositiveButton("تطبيق", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        searchType = state[0][0];
                        searchLen = state[0][1];
                        searchDate = state[0][2];
                        searchSort = state[0][3];
                        EditText box2 = searchField;
                        if (box2 != null) box2.setText(box2.getText().toString());
                    }
                })
                .setNegativeButton("إلغاء", null)
                .create();
        dlg[0].show();
    }

    private void fillSearchResults(LinearLayout results, String q) {
        List<Model.Channel> chs = (searchType == 0 || searchType == 3)
                ? Db.get().searchChannels(q) : new ArrayList<Model.Channel>();
        if (!chs.isEmpty()) {
            results.addView(sectionTitle("القنوات"));
            for (Model.Channel c : chs) results.addView(channelRow(c));
        }
        List<Model.Video> vids = Db.get().search(q, 60);
        if (searchType == 1 || searchType == 2) {
            List<Model.Video> keep = new ArrayList<Model.Video>();
            for (Model.Video v : vids) {
                boolean isShort = v.dur > 0 && v.dur <= 60;
                if (searchType == 2 ? isShort : !isShort) keep.add(v);
            }
            vids = keep;
        }
        if (searchLen != 0) {
            List<Model.Video> keep = new ArrayList<Model.Video>();
            for (Model.Video v : vids) {
                if (v.dur <= 0) continue;
                if (searchLen == 1 && v.dur < 180) keep.add(v);
                else if (searchLen == 2 && v.dur >= 180 && v.dur <= 1200) keep.add(v);
                else if (searchLen == 3 && v.dur > 1200) keep.add(v);
            }
            vids = keep;
        }
        if (searchDate != 0) {
            long now = System.currentTimeMillis();
            long win = searchDate == 1 ? 86400000L : searchDate == 2 ? 7 * 86400000L
                    : searchDate == 3 ? 30 * 86400000L : 365 * 86400000L;
            List<Model.Video> keep = new ArrayList<Model.Video>();
            for (Model.Video v : vids) if (v.published >= now - win) keep.add(v);
            vids = keep;
        }
        if (searchSort == 1) java.util.Collections.sort(vids, new java.util.Comparator<Model.Video>() {
            public int compare(Model.Video a, Model.Video b) { return Long.compare(b.published, a.published); }
        });
        else if (searchSort == 2) java.util.Collections.sort(vids, new java.util.Comparator<Model.Video>() {
            public int compare(Model.Video a, Model.Video b) { return Long.compare(b.views, a.views); }
        });
        else if (searchSort == 3) java.util.Collections.sort(vids, new java.util.Comparator<Model.Video>() {
            public int compare(Model.Video a, Model.Video b) {
                long da = a.dur <= 0 ? Long.MAX_VALUE : a.dur, db2 = b.dur <= 0 ? Long.MAX_VALUE : b.dur;
                return Long.compare(da, db2);
            }
        });
        results.addView(sectionTitle("الفيديوهات (" + vids.size() + ")"));
        if (vids.isEmpty()) results.addView(emptyLine("مفيش نتائج. جرّب كلمة تانية."));
        for (Model.Video v : vids) results.addView(Ui.videoCard(MainActivity.this, v, open(v)));
    }

    private void openShorts(Model.Video v) {
        Intent i = new Intent(this, ShortsActivity.class);
        i.putExtra("vid", v.id);
        startActivity(i);
    }

    private void openVideo(Model.Video v) {
        Db.get().markWatched(v.id);
        Intent i = new Intent(this, WatchActivity.class);
        i.putExtra("vid", v.id);
        startActivity(i);
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == Auth.REQ_ACCOUNTS && res.length > 0
                && res[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            Auth.signInGoogle(this, null);
            show(4);
        }
    }
}
