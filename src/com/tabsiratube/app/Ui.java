package com.tabsiratube.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

public class Ui {
    public static int BG = 0xFF0A1622, SURFACE = 0xFF10222F, SURFACE2 = 0xFF16293A;
    public static int RED = 0xFFFF0033;
    public static int TEAL = 0xFF17B3AB, GOLD = 0xFFD9B15C, TEXT = 0xFFEAF1F6, TEXT2 = 0xFF9AAAB8, LINE = 0xFF1E3547;

    /** Dark is YouTube's dark theme; light is its white theme. Follows the system unless the user picked one. */
    public static void applyTheme(Context c) {
        boolean dark = Prefs.darkTheme(c);
        if (dark) {
            // Tabsira navy identity (user rejected YouTube-black dark on 2026-12-30).
            BG = 0xFF0A1622; SURFACE = 0xFF10222F; SURFACE2 = 0xFF16293A;
            TEXT = 0xFFEAF1F6; TEXT2 = 0xFF9AAAB8; LINE = 0xFF1E3547;
            GOLD = 0xFFD9B15C; TEAL = 0xFF17B3AB;
        } else {
            // YouTube light: pure white canvas, #0F0F0F text, #F2F2F2 chips/surfaces.
            BG = 0xFFFFFFFF; SURFACE = 0xFFF2F2F2; SURFACE2 = 0xFFF2F2F2;
            TEXT = 0xFF0F0F0F; TEXT2 = 0xFF606060; LINE = 0xFFE5E5E5;
            GOLD = 0xFF8A6A1F; TEAL = 0xFF0E7C7B;
        }
    }

    public static void statusBar(android.app.Activity a) {
        try { a.getWindow().setStatusBarColor(BG); a.getWindow().setNavigationBarColor(BG); } catch (Exception ignored) { }
    }

    private static Typeface regular, bold, light;

    public static Typeface font(Context c, boolean b) {
        try {
            if (regular == null) regular = Typeface.createFromAsset(c.getAssets(), "fonts/Almarai-Regular.ttf");
            if (bold == null) bold = Typeface.createFromAsset(c.getAssets(), "fonts/Almarai-Bold.ttf");
            if (light == null) light = Typeface.createFromAsset(c.getAssets(), "fonts/Almarai-Light.ttf");
        } catch (Exception e) { return Typeface.DEFAULT; }
        return b ? bold : regular;
    }

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp * Prefs.fontScale());
        t.setTextColor(color);
        t.setTypeface(font(c, bold));
        t.setIncludeFontPadding(false);
        return t;
    }

    public static ImageView icon(Context c, int res, int color, int sizeDp) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(res);
        iv.setColorFilter(color);
        int s = dp(c, sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        return iv;
    }

    public static View spacer(Context c, int wDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, wDp), dp(c, 1)));
        return v;
    }


    /** YouTube chip: outlined pill when idle, solid ink when selected. */
    public static android.graphics.drawable.GradientDrawable chipBg(Context c, boolean on) {
        boolean dark = Prefs.darkTheme(c);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setCornerRadius(dp(c, 8));
        if (on) {
            g.setColor(dark ? 0xFFF1F1F1 : 0xFF0F0F0F);
        } else {
            g.setColor(dark ? 0xFF272727 : 0xFFFFFFFF);
            g.setStroke(dp(c, 1), dark ? 0xFF3F3F3F : 0xFFD9D9D9);
        }
        return g;
    }

    public static int chipText(Context c, boolean on) {
        boolean dark = Prefs.darkTheme(c);
        if (on) return dark ? 0xFF0F0F0F : 0xFFFFFFFF;
        return dark ? 0xFFF1F1F1 : 0xFF0F0F0F;
    }

    public static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable stroke(int color, int strokeColor, float radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(dp(c, 1), strokeColor);
        return g;
    }

    /** Loads a bitmap from assets; null when it is missing. */
    public static android.graphics.Bitmap assetBitmap(Context c, String path) {
        try {
            java.io.InputStream in = c.getAssets().open(path);
            android.graphics.Bitmap b = android.graphics.BitmapFactory.decodeStream(in);
            in.close();
            return b;
        } catch (Exception e) {
            return null;
        }
    }

    public static View avatar(Context c, String name, int sizeDp, int color) {
        TextView t = new TextView(c);
        String initial = name == null || name.length() == 0 ? "؟" : name.trim().substring(0, 1);
        t.setText(initial);
        t.setTextColor(Color.WHITE);
        t.setTextSize(sizeDp * 0.42f);
        t.setTypeface(font(c, true));
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(color, sizeDp / 2f, c));
        t.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return t;
    }

    public static String views(long v) {
        if (v < 0) return "";
        if (v < 1000) return v + " مشاهدة";
        if (v < 1000000) return String.format(Locale.US, "%.1f ألف مشاهدة", v / 1000.0);
        return String.format(Locale.US, "%.1f مليون مشاهدة", v / 1000000.0);
    }

    /** رقم مختصر بالعربي: 1.13 ألف / 2.4 مليون */
    public static String num(long v) {
        if (v < 0) return "";
        if (v < 1000) return String.valueOf(v);
        java.text.DecimalFormat f = new java.text.DecimalFormat("#.##", new java.text.DecimalFormatSymbols(Locale.US));
        if (v < 1000000) return f.format(v / 1000.0) + " ألف";
        return f.format(v / 1000000.0) + " مليون";
    }

    public static String dur(long sec) {
        if (sec <= 0) return "";
        long h = sec / 3600, m = (sec % 3600) / 60, s = sec % 60;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%d:%02d", m, s);
    }

    public static String ago(long ms) {
        if (ms <= 0) return "";
        long d = (System.currentTimeMillis() - ms) / 1000L;
        if (d < 3600) return "قبل " + Math.max(1, d / 60) + " دقيقة";
        if (d < 86400) return "قبل " + (d / 3600) + " ساعة";
        if (d < 2592000) return "قبل " + (d / 86400) + " يوم";
        if (d < 31536000) return "قبل " + (d / 2592000) + " شهر";
        return "قبل " + (d / 31536000) + " سنة";
    }

    public static String meta(Model.Video v) {
        StringBuilder sb = new StringBuilder();
        String ch = v.channelName == null ? "" : v.channelName;
        sb.append(ch);
        String vw = Views.label(v.id);
        if (vw.length() > 0) sb.append(" · ").append(vw);
        String ag = ago(v.published);
        if (ag.length() > 0) sb.append(" · ").append(ag);
        return sb.toString();
    }

    /** A box that is always exactly 16:9 of whatever width it actually gets, so cards never clip or overlap. */
    public static class ThumbBox extends android.widget.FrameLayout {
        public ThumbBox(Context c) {
            super(c);
            setClipToOutline(true);
            final int r = dp(c, 12);
            setOutlineProvider(new android.view.ViewOutlineProvider() {
                public void getOutline(View v, android.graphics.Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
                }
            });
        }
        @Override protected void onMeasure(int wSpec, int hSpec) {
            int width = MeasureSpec.getSize(wSpec);
            if (MeasureSpec.getMode(wSpec) == MeasureSpec.UNSPECIFIED) {
                width = getResources().getDisplayMetrics().widthPixels;
            }
            super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec((int) (width * 9f / 16f), MeasureSpec.EXACTLY));
        }
    }

    /** Same as ThumbBox but 9:16, for Shorts cards. */
    public static class VertBox extends android.widget.FrameLayout {
        private float ratio = 16f / 9f;
        public VertBox(Context c) { this(c, 0f); }
        public VertBox(Context c, float ratio) {
            super(c);
            if (ratio > 0f) this.ratio = ratio;
            setClipToOutline(true);
            final int r = dp(c, 12);
            setOutlineProvider(new android.view.ViewOutlineProvider() {
                public void getOutline(View v, android.graphics.Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
                }
            });
        }
        @Override protected void onMeasure(int wSpec, int hSpec) {
            int width = MeasureSpec.getSize(wSpec);
            if (MeasureSpec.getMode(wSpec) == MeasureSpec.UNSPECIFIED) {
                width = getResources().getDisplayMetrics().widthPixels;
            }
            super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec((int) (width / ratio), MeasureSpec.EXACTLY));
        }
    }

    /** Shorts shelf card: 9:16 thumbnail, duration badge, 2-line title. */
    public static View shortCard(Context c, final Model.Video v, final Runnable onClick) {
        LinearLayout card = vertical(c);
        VertBox box = new VertBox(c, 9f / 16f);
        if (v.id == null || !v.id.startsWith("up:")) thumbFallback(c, box, v);
        ImageView thumb = new ImageView(c);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setBackgroundColor(0x00000000);
        box.addView(thumb, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (v.id != null && v.id.startsWith("up:")) {
            // Uploaded inside the app: no YouTube thumbnail. Show a quiet play placeholder.
            box.setBackgroundColor(SURFACE2);
            ImageView play = icon(c, R.drawable.ic_play, TEXT2, 30);
            android.widget.FrameLayout.LayoutParams plp = new android.widget.FrameLayout.LayoutParams(dp(c, 30), dp(c, 30));
            plp.gravity = Gravity.CENTER;
            box.addView(play, plp);
        } else {
            Net.Images.load(Feed.thumbShorts(v.id), thumb);
        }
        if (v.dur > 0) {
            TextView d = text(c, dur(v.dur), 10.5f, 0xFFFFFFFF, true);
            d.setBackground(round(0xE6000000, 3, c));
            d.setPadding(dp(c, 4), dp(c, 1), dp(c, 4), dp(c, 1));
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.BOTTOM | Gravity.LEFT;
            lp.setMargins(dp(c, 5), 0, 0, dp(c, 5));
            box.addView(d, lp);
        }
        card.addView(box);
        TextView title = text(c, v.title, 12f, TEXT, true);
        title.setMaxLines(2);
        title.setLineSpacing(0, 1.15f);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(0, dp(c, 6), 0, 0);
        card.addView(title);
        String vw = Views.label(v.id);
        if (vw.length() > 0) {
            TextView m = text(c, vw, 11f, TEXT2, false);
            m.setPadding(0, dp(c, 2), 0, 0);
            card.addView(m);
        }
        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { if (onClick != null) onClick.run(); }
        });
        return card;
    }


    /** A thumb that never turns into an empty black rectangle: channel name on an app-coloured tile. */
    public static void thumbFallback(Context c, android.view.ViewGroup box, Model.Video v) {
        int[] colors = {0xFF123247, 0xFF0E7C7B, 0xFF1F4E4A, 0xFF2A2340, 0xFF3B2A1E};
        String key = v.cid == null ? "" : v.cid;
        box.setBackgroundColor(colors[Math.abs(key.hashCode()) % colors.length]);
        String name = v.channelName;
        if (name == null || name.length() == 0) name = "تبصرة تيوب";
        TextView lab = text(c, name, 12f, 0xFFFFFFFF, true);
        lab.setGravity(Gravity.CENTER);
        lab.setMaxLines(3);
        lab.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
        android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        box.addView(lab, lp);
        ImageView play = icon(c, R.drawable.ic_play, 0x55FFFFFF, 26);
        android.widget.FrameLayout.LayoutParams plp = new android.widget.FrameLayout.LayoutParams(dp(c, 26), dp(c, 26));
        plp.gravity = Gravity.CENTER;
        plp.topMargin = dp(c, 34);
        box.addView(play, plp);
    }

    public static LinearLayout vertical(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout horizontal(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    /** Compact card for grids: smaller title/meta, no side padding, fills its column. */
    public static View videoCardCompact(Context c, final Model.Video v, final Runnable onClick) {
        LinearLayout card = vertical(c);
        card.setPadding(0, 0, 0, dp(c, 14));

        ThumbBox box = new ThumbBox(c);
        if (v.id == null || !v.id.startsWith("up:")) thumbFallback(c, box, v);
        ImageView thumb = new ImageView(c);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setBackgroundColor(0x00000000);
        box.addView(thumb, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (v.id != null && v.id.startsWith("up:")) {
            // Uploaded inside the app: no YouTube thumbnail. Show a quiet play placeholder.
            box.setBackgroundColor(SURFACE2);
            ImageView play = icon(c, R.drawable.ic_play, TEXT2, 30);
            android.widget.FrameLayout.LayoutParams plp = new android.widget.FrameLayout.LayoutParams(dp(c, 30), dp(c, 30));
            plp.gravity = Gravity.CENTER;
            box.addView(play, plp);
        } else {
            Net.Images.load(Feed.thumb(v.id), thumb);
        }
        if (v.dur > 0) {
            TextView d = text(c, dur(v.dur), 10.5f, 0xFFFFFFFF, true);
            d.setBackground(round(0xE6000000, 3, c));
            d.setPadding(dp(c, 4), dp(c, 1), dp(c, 4), dp(c, 1));
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.BOTTOM | Gravity.LEFT;
            lp.setMargins(dp(c, 5), 0, 0, dp(c, 5));
            box.addView(d, lp);
        }
        card.addView(box);

        // Watched part: a thin red line across the bottom of the thumbnail, like YouTube.
        int[] wp = Db.get().pos(v.id);
        if (wp != null && wp[1] > 0 && wp[0] > 3 && wp[0] < wp[1] - 5) {
            LinearLayout line = horizontal(c);
            View donePart = new View(c);
            donePart.setBackgroundColor(0xFFCC0000);
            View restPart = new View(c);
            restPart.setBackgroundColor(0x33FFFFFF);
            line.addView(donePart, new LinearLayout.LayoutParams(0, dp(c, 3), Math.max(1, wp[0])));
            line.addView(restPart, new LinearLayout.LayoutParams(0, dp(c, 3), Math.max(1, wp[1] - wp[0])));
            android.widget.FrameLayout.LayoutParams llp = new android.widget.FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 3));
            llp.gravity = Gravity.BOTTOM;
            box.addView(line, llp);
        }

        LinearLayout row = horizontal(c);
        row.setPadding(0, dp(c, 7), 0, 0);
        row.addView(avatar(c, v.channelName, 24, 0xFF0E7C7B));
        LinearLayout col = vertical(c);
        col.setPadding(0, 0, dp(c, 9), 0);
        boolean ours = "our".equals(v.src) || (v.id != null && v.id.startsWith("up:"));
        TextView title = text(c, v.title, 12.5f, TEXT, true);
        title.setLineSpacing(0, 1.15f);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(title);
        String cn = v.channelName == null ? "" : v.channelName;
        if (cn.length() > 0) {
            TextView chn = text(c, cn, 11f, TEXT2, false);
            chn.setPadding(0, dp(c, 1), 0, 0);
            chn.setMaxLines(1);
            chn.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(chn);
        }
        StringBuilder sb = new StringBuilder();
        String vw = Views.label(v.id);
        if (vw.length() > 0) sb.append(vw);
        String ag = ago(v.published);
        if (ag.length() > 0) { if (sb.length() > 0) sb.append(" · "); sb.append(ag); }
        if (ours) sb.append(sb.length() > 0 ? " · " : "").append("أصلي");
        TextView m = text(c, sb.toString(), 11f, ours ? TEAL : TEXT2, false);
        m.setPadding(0, dp(c, 2), 0, 0);
        m.setMaxLines(2);
        m.setLineSpacing(0, 1.1f);
        m.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(m);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { if (onClick != null) onClick.run(); }
        });
        return card;
    }

    /** Lays videos out in rows of N equal columns, the way YouTube's channel grid does. */
    public static void fillGrid(Context c, LinearLayout host, java.util.List<Model.Video> list, int cols,
                                final VideoTap tap) {
        host.removeAllViews();
        if (list == null || list.isEmpty()) return;
        int pad = dp(c, 10);
        LinearLayout row = null;
        for (int i = 0; i < list.size(); i++) {
            if (i % cols == 0) {
                row = horizontal(c);
                row.setGravity(Gravity.TOP);
                row.setPadding(pad, dp(c, 4), pad, 0);
                host.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            final Model.Video v = list.get(i);
            View card = videoCardCompact(c, v, new Runnable() {
                public void run() { if (tap != null) tap.onVideo(v); }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(dp(c, 4), 0, dp(c, 4), 0);
            row.addView(card, lp);
        }
        if (row != null && row.getChildCount() < cols) {
            for (int k = row.getChildCount(); k < cols; k++) {
                View filler = new View(c);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
                lp.setMargins(dp(c, 4), 0, dp(c, 4), 0);
                row.addView(filler, lp);
            }
        }
    }

    public interface VideoTap { void onVideo(Model.Video v); }

    /** A YouTube-style video card: 16:9 thumbnail with duration badge, avatar, title, meta. */
    public static View videoCard(Context c, final Model.Video v, final Runnable onClick) {
        LinearLayout card = vertical(c);
        card.setPadding(0, 0, 0, dp(c, 18));

        ThumbBox box = new ThumbBox(c);
        box.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        if (v.id == null || !v.id.startsWith("up:")) thumbFallback(c, box, v);

        ImageView thumb = new ImageView(c);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.setBackgroundColor(0x00000000);
        box.addView(thumb, new android.widget.FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        if (v.id != null && v.id.startsWith("up:")) {
            // Uploaded inside the app: no YouTube thumbnail. Show a quiet play placeholder.
            box.setBackgroundColor(SURFACE2);
            ImageView play = icon(c, R.drawable.ic_play, TEXT2, 30);
            android.widget.FrameLayout.LayoutParams plp = new android.widget.FrameLayout.LayoutParams(dp(c, 30), dp(c, 30));
            plp.gravity = Gravity.CENTER;
            box.addView(play, plp);
        } else {
            Net.Images.load(Feed.thumb(v.id), thumb);
        }

        if (v.dur > 0) {
            TextView d = text(c, dur(v.dur), 11.5f, 0xFFFFFFFF, true);
            d.setBackground(round(0xE6000000, 4, c));
            d.setPadding(dp(c, 5), dp(c, 1), dp(c, 5), dp(c, 1));
            android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.gravity = Gravity.BOTTOM | Gravity.LEFT;
            lp.setMargins(dp(c, 6), 0, 0, dp(c, 6));
            box.addView(d, lp);
        }
        card.addView(box);

        LinearLayout row = horizontal(c);
        row.setPadding(dp(c, 10), dp(c, 10), dp(c, 10), 0);
        row.addView(avatar(c, v.channelName, 34, 0xFF0E7C7B));

        LinearLayout col = vertical(c);
        col.setPadding(0, 0, dp(c, 12), 0);
        TextView title = text(c, v.title, 14.5f, TEXT, true);
        title.setLineSpacing(0, 1.2f);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(title);
        TextView m = text(c, meta(v), 12f, TEXT2, false);
        m.setPadding(0, dp(c, 4), 0, 0);
        col.addView(m);
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        card.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { if (onClick != null) onClick.run(); }
        });
        return card;
    }
}
