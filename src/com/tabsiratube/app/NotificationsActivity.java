package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Notifications: the newest videos from the channels the user subscribed to. */
public class NotificationsActivity extends Activity {
    private LinearLayout body;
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
        bar.addView(Ui.text(this, "الإشعارات", 15, Ui.TEXT, true));
        root.addView(bar);

        long seen = Prefs.notifySeen();
        List<Model.Channel> subs = Db.get().subChannels();
        List<Model.Video> feed = new ArrayList<Model.Video>();
        for (Model.Channel c : subs) feed.addAll(Db.get().byChannel(c.id, 12));
        Collections.sort(feed, new Comparator<Model.Video>() {
            public int compare(Model.Video a, Model.Video b) { return Long.compare(b.published, a.published); }
        });

        body = Ui.vertical(this);
        body.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 20));
        if (subs.isEmpty()) {
            // الصفحة كانت بتطلع سطر واحد وباقيها فاضي: حالة فاضية واضحة + قنوات تقدر تشترك فيها.
            LinearLayout empty = Ui.vertical(this);
            empty.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            empty.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 16));
            TextView bell = Ui.text(this, "\uD83D\uDD14", 38, Ui.GOLD, false);
            bell.setGravity(android.view.Gravity.CENTER);
            empty.addView(bell);
            TextView t1 = Ui.text(this, "مفيش إشعارات جديدة", 15, Ui.TEXT, true);
            t1.setGravity(android.view.Gravity.CENTER);
            empty.addView(t1);
            TextView t2 = Ui.text(this, "لما تشترك في قناة، أي فيديو جديد منها هيظهر هنا.", 12.5f, Ui.TEXT2, false);
            t2.setGravity(android.view.Gravity.CENTER);
            t2.setPadding(0, Ui.dp(this, 6), 0, 0);
            empty.addView(t2);
            body.addView(empty);

            head("قنوات تقدر تشترك فيها");
            int k = 0;
            for (final Model.Channel c : Catalog.channels()) {
                if (k++ >= 20) break;
                LinearLayout row = Ui.horizontal(this);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
                row.addView(Ui.avatar(this, c.name, 38, 0xFF0E7C7B));
                LinearLayout col = Ui.vertical(this);
                col.setPadding(0, 0, Ui.dp(this, 10), 0);
                col.addView(Ui.text(this, c.name, 13, Ui.TEXT, true));
                col.addView(Ui.text(this, c.handle, 11.5f, Ui.TEXT2, false));
                row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView sub = Ui.text(this, "اشترك", 12, 0xFF06202A, true);
                sub.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 6));
                sub.setBackground(Ui.round(Ui.GOLD, 16, this));
                sub.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View x) { Db.get().toggleSub(c.id); recreate(); }
                });
                row.addView(sub);
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View x) {
                        Intent i = new Intent(NotificationsActivity.this, ChannelActivity.class);
                        i.putExtra("cid", c.id);
                        startActivity(i);
                    }
                });
                body.addView(row);
            }
        } else if (feed.isEmpty()) {
            body.addView(Ui.text(this, "مفيش فيديوهات جديدة من قنواتك دلوقتي.", 13, Ui.TEXT2, false));
        } else {
            body.addView(Ui.text(this, "جديد من قنواتك (" + subs.size() + " قناة)", 12.5f, Ui.TEXT2, false));
            int n = 0;
            for (final Model.Video v : feed) {
                if (n++ >= 40) break;
                boolean fresh = v.published > seen;
                LinearLayout row = Ui.horizontal(this);
                row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                row.addView(Ui.avatar(this, v.channelName, 36, 0xFF0E7C7B));
                LinearLayout col = Ui.vertical(this);
                col.setPadding(0, 0, Ui.dp(this, 10), 0);
                TextView t = Ui.text(this, v.title, 13, Ui.TEXT, true);
                t.setMaxLines(2);
                col.addView(t);
                String meta = (v.channelName == null ? "" : v.channelName) + " · " + Ui.ago(v.published);
                TextView m = Ui.text(this, meta, 11.5f, fresh ? Ui.TEAL : Ui.TEXT2, false);
                col.addView(m);
                row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View x) {
                        Db.get().markWatched(v.id);
                        Intent i = new Intent(NotificationsActivity.this, WatchActivity.class);
                        i.putExtra("vid", v.id);
                        startActivity(i);
                    }
                });
                body.addView(row);
            }
        }

        ScrollView sv = new ScrollView(this);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        Prefs.setNotifySeen(System.currentTimeMillis());
    }

    private void head(String name) {
        TextView t = Ui.text(this, name, 13.5f, Ui.TEXT, true);
        t.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 6));
        body.addView(t);
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }
}
