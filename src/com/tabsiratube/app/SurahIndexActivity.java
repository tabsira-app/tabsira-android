package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Index of the 114 surahs; tapping one opens the mushaf at its first page. */
public class SurahIndexActivity extends Activity {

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
        bar.addView(Ui.text(this, "فهرس السور", 15, Ui.TEXT, true));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        LinearLayout list = Ui.vertical(this);
        list.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 16));

        try {
            JSONObject o = new JSONObject(MushafActivity.read(this, "data/quran.json"));
            JSONArray chs = o.getJSONArray("chapters");
            for (int i = 0; i < chs.length(); i++) {
                final JSONObject ch = chs.getJSONObject(i);
                final int page = ch.getJSONArray("pages").getInt(0);
                LinearLayout row = Ui.horizontal(this);
                row.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
                row.setBackground(Ui.round(Ui.SURFACE, 10, this));

                TextView no = Ui.text(this, MushafActivity.ar(ch.optInt("id")), 12, Ui.GOLD, true);
                no.setGravity(Gravity.CENTER);
                row.addView(no, new LinearLayout.LayoutParams(Ui.dp(this, 30), ViewGroup.LayoutParams.WRAP_CONTENT));
                TextView name = Ui.text(this, "سورة " + ch.optString("name"), 14.5f, Ui.TEXT, true);
                name.setPadding(0, 0, Ui.dp(this, 10), 0);
                row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView meta = Ui.text(this, ch.optString("place") + " · " + MushafActivity.ar(ch.optInt("count")) + " آية · صفحة " + MushafActivity.ar(page), 11, Ui.TEXT2, false);
                row.addView(meta);

                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Intent i = new Intent(SurahIndexActivity.this, MushafActivity.class);
                        i.putExtra("page", page);
                        startActivity(i);
                        finish();
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = Ui.dp(this, 6);
                list.addView(row, lp);
            }
        } catch (Exception e) {
            list.addView(Ui.text(this, "مش قادر أقرا الفهرس", 13, Ui.TEXT2, false));
        }
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }
}
