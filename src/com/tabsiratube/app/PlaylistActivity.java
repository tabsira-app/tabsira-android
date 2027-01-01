package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/** One playlist: every video saved into it, in the order it was added. */
public class PlaylistActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        final String pid = getIntent().getStringExtra("pid");
        String name = getIntent().getStringExtra("name");
        if (name == null) name = "قائمة";

        LinearLayout root = Ui.vertical(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24), new Runnable() {
            public void run() { finish(); }
        }));
        bar.addView(Ui.spacer(this, 10));
        bar.addView(Ui.text(this, name, 15, Ui.TEXT, true));
        root.addView(bar);

        List<Model.Video> vids = Db.get().playlistVideos(pid, 200);
        LinearLayout body = Ui.vertical(this);
        body.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 16));
        body.addView(Ui.text(this, vids.size() + " فيديو", 12.5f, Ui.TEXT2, false));
        if (vids.isEmpty()) {
            TextView t = Ui.text(this, "القائمة فاضية. من أي فيديو اضغط «حفظ» ← «أضف إلى».", 13, Ui.TEXT2, false);
            t.setPadding(0, Ui.dp(this, 18), 0, 0);
            body.addView(t);
        } else {
            float w = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density;
            int cols = w >= 900 ? 3 : 2;
            LinearLayout grid = Ui.vertical(this);
            grid.setPadding(0, Ui.dp(this, 8), 0, 0);
            body.addView(grid);
            Ui.fillGrid(this, grid, vids, cols, new Ui.VideoTap() {
                public void onVideo(Model.Video v) {
                    Db.get().markWatched(v.id);
                    Intent i = new Intent(PlaylistActivity.this, WatchActivity.class);
                    i.putExtra("vid", v.id);
                    startActivity(i);
                }
            });
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }
}
