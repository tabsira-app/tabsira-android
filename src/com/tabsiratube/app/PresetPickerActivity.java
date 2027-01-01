package com.tabsiratube.app;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;

/**
 * Ready-made channel art: 12 profile images and 6 banners in an Islamic geometric style
 * (no faces, no women, no animals). Tap to pick, then save. A user can still upload their own.
 */
public class PresetPickerActivity extends Activity {
    private String chosenAvatar = "", chosenBanner = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        chosenAvatar = Prefs.channelAvatar();
        chosenBanner = Prefs.channelBanner();

        LinearLayout root = Ui.vertical(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        View back = Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        bar.addView(back);
        bar.addView(Ui.spacer(this, 10));
        bar.addView(Ui.text(this, "صور القناة", 15, Ui.TEXT, true));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = Ui.vertical(this);
        body.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 18));

        body.addView(Ui.text(this, "صورة القناة", 13.5f, Ui.TEXT, true));
        body.addView(grid("avatars", 12, 4, 74));

        body.addView(Ui.text(this, "البانر", 13.5f, Ui.TEXT, true));
        body.addView(grid("banners", 6, 2, 0));

        TextView save = Ui.text(this, "حفظ", 13.5f, 0xFF0A1622, true);
        save.setGravity(android.view.Gravity.CENTER);
        save.setPadding(Ui.dp(this, 16), Ui.dp(this, 11), Ui.dp(this, 16), Ui.dp(this, 11));
        save.setBackground(Ui.round(Ui.GOLD, 22, this));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 18);
        body.addView(save, slp);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Prefs.setChannelArt(chosenAvatar, chosenBanner);
                Toast.makeText(PresetPickerActivity.this, "اتحفظ.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private View grid(final String kind, int count, int cols, int avatarDp) {
        LinearLayout rows = Ui.vertical(this);
        LinearLayout row = null;
        for (int i = 0; i < count; i++) {
            if (i % cols == 0) {
                row = Ui.horizontal(this);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = Ui.dp(this, 8);
                rows.addView(row, rlp);
            }
            final String name = kind + ":" + i;
            final boolean isBanner = kind.equals("banners");
            View iv = new PresetArt.Art(this, i, isBanner);
            iv.setBackground(Ui.round(Ui.SURFACE, avatarDp > 0 ? avatarDp / 2f : 10, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, avatarDp > 0 ? avatarDp : 74));
            lp.weight = 1f;
            lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            final boolean[] on = {false};
            iv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!isBanner) chosenAvatar = name; else chosenBanner = name;
                    v.setAlpha(0.55f);
                    Toast.makeText(PresetPickerActivity.this, "اتختار.", Toast.LENGTH_SHORT).show();
                }
            });
            row.addView(iv, lp);
        }
        return rows;
    }

    private void load(String asset, ImageView into) {
        try {
            InputStream in = getAssets().open("presets/" + asset);
            Bitmap bmp = BitmapFactory.decodeStream(in);
            in.close();
            android.util.Log.d("presets", asset + " -> " + (bmp == null ? "null" : bmp.getWidth() + "x" + bmp.getHeight()));
            if (bmp != null) into.setImageBitmap(bmp);
        } catch (Exception e) { android.util.Log.d("presets", asset + " failed: " + e); }
    }
}
