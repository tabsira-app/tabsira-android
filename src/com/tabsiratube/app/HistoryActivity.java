package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** Watch history: every video the user opened, newest first, with a clear-all action. */
public class HistoryActivity extends Activity {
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
        bar.addView(Ui.text(this, "سجل المشاهدة", 15, Ui.TEXT, true));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView clr = Ui.text(this, "مسح الكل", 12.5f, Ui.TEAL, true);
        clr.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), 0, Ui.dp(this, 6));
        clr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Db.get().clearHistory();
                Toast.makeText(HistoryActivity.this, "اتمسح السجل.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        bar.addView(clr);
        root.addView(bar);

        List<Model.Video> hist = Db.get().historyList();
        LinearLayout body = Ui.vertical(this);
        body.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 20));
        if (hist.isEmpty()) {
            body.addView(Ui.text(this, "لسه مفتحتش فيديوهات.", 13, Ui.TEXT2, false));
        } else {
            body.addView(Ui.text(this, hist.size() + " فيديو", 12.5f, Ui.TEXT2, false));
            for (final Model.Video v : hist) {
                LinearLayout row = Ui.horizontal(this);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
                int rowW = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 24);
                row.setLayoutParams(new LinearLayout.LayoutParams(rowW, ViewGroup.LayoutParams.WRAP_CONTENT));
                android.widget.FrameLayout thumbBox = new android.widget.FrameLayout(this);
                android.widget.ImageView iv = new android.widget.ImageView(this);
                iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                iv.setBackgroundColor(0x00000000);
                Ui.thumbFallback(this, thumbBox, v);
                thumbBox.addView(iv, new android.widget.FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                if (v.id != null && !v.id.startsWith("up:")) Net.Images.load(Feed.thumb(v.id), iv);
                row.addView(thumbBox, new LinearLayout.LayoutParams(Ui.dp(this, 160), Ui.dp(this, 90)));
                LinearLayout col = Ui.vertical(this);
                col.setPadding(Ui.dp(this, 10), 0, 0, 0);
                TextView t = Ui.text(this, v.title, 13, Ui.TEXT, true);
                t.setMaxLines(2);
                col.addView(t);
                col.addView(Ui.text(this, (v.channelName == null ? "" : v.channelName), 11.5f, Ui.TEXT2, false));
                col.addView(Ui.text(this, Ui.meta(v), 11f, Ui.TEXT2, false));
                row.addView(col, new LinearLayout.LayoutParams(
                        rowW - Ui.dp(this, 172), ViewGroup.LayoutParams.WRAP_CONTENT));
                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View x) {
                        Db.get().markWatched(v.id);
                        Intent i = new Intent(HistoryActivity.this, WatchActivity.class);
                        i.putExtra("vid", v.id);
                        startActivity(i);
                    }
                });
                body.addView(row);
            }
        }

        ScrollView sv = new ScrollView(this);
        sv.addView(body, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }
}
