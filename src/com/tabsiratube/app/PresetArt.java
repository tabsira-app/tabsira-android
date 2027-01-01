package com.tabsiratube.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Channel art drawn in code: 12 profile designs and 6 banners, all geometric or lettering.
 * No faces, no women, no animals, no crosses. Drawn with Canvas so it renders at any size.
 */
public class PresetArt {
    public static final int AVATARS = 12;
    public static final int BANNERS = 6;

    private static final int NAVY = 0xFF0A1622, TEAL = 0xFF0E6E69, GOLD = 0xFFD9B15C,
            CREAM = 0xFFF3E8D2, GREEN = 0xFF123F35, PLUM = 0xFF3A1F3D, SLATE = 0xFF1E2B38,
            BURG = 0xFF4A1F26;

    /** A view that paints one preset design. */
    public static class Art extends View {
        private final int index;
        private final boolean banner;
        public Art(Context c, int index, boolean banner) {
            super(c);
            this.index = index;
            this.banner = banner;
        }
        @Override protected void onDraw(Canvas cv) {
            if (banner) drawBanner(cv, index, getWidth(), getHeight());
            else drawAvatar(cv, index, getWidth(), getHeight(), getContext());
        }
    }

    private static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        return p;
    }

    private static Paint stroke(int color, float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);
        return p;
    }

    private static Path starPath(float cx, float cy, float r, int points, float inner) {
        Path path = new Path();
        for (int i = 0; i < points * 2; i++) {
            double ang = -Math.PI / 2 + Math.PI * i / points;
            float rr = (i % 2 == 0) ? r : r * inner;
            float x = (float) (cx + rr * Math.cos(ang));
            float y = (float) (cy + rr * Math.sin(ang));
            if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
        }
        path.close();
        return path;
    }

    /** Arabic text through StaticLayout: correct shaping and RTL order in every environment. */
    private static void text(Canvas cv, String s, float cx, float cy, float size, int color, Context c) {
        android.text.TextPaint tp = new android.text.TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        tp.setColor(color);
        tp.setTextSize(size);
        tp.setTypeface(Ui.font(c, true));
        tp.setTextAlign(android.graphics.Paint.Align.CENTER);
        android.text.StaticLayout sl = new android.text.StaticLayout(s, tp, Math.max(1, (int) (size * 3f)),
                android.text.Layout.Alignment.ALIGN_CENTER, 1f, 0f, false);
        cv.save();
        cv.translate(cx, cy - sl.getHeight() / 2f);
        sl.draw(cv);
        cv.restore();
    }

    /** One of twelve profile designs. */
    public static void drawAvatar(Canvas cv, int i, int w, int h, Context c) {
        float cx = w / 2f, cy = h / 2f, r = Math.min(w, h) / 2f;
        int bg, fg;
        switch (i % 12) {
            case 0: bg = NAVY; fg = GOLD; break;
            case 1: bg = GREEN; fg = CREAM; break;
            case 2: bg = TEAL; fg = CREAM; break;
            case 3: bg = SLATE; fg = GOLD; break;
            case 4: bg = 0xFF101A33; fg = 0xFFCFE3E0; break;
            case 5: bg = 0xFF0E3B3A; fg = GOLD; break;
            case 6: bg = BURG; fg = CREAM; break;
            case 7: bg = 0xFF10281F; fg = 0xFFBFE0C9; break;
            case 8: bg = PLUM; fg = GOLD; break;
            case 9: bg = 0xFF17202B; fg = 0xFF9FC4C0; break;
            case 10: bg = 0xFF1B1B1B; fg = GOLD; break;
            default: bg = 0xFF0B2B2B; fg = CREAM; break;
        }
        cv.drawRect(0, 0, w, h, fill(bg));

        switch (i % 12) {
            case 0: // eight-point star rosette
                cv.drawPath(starPath(cx, cy, r * 0.78f, 8, 0.45f), fill(fg));
                cv.drawPath(starPath(cx, cy, r * 0.5f, 8, 0.45f), fill(bg));
                cv.drawPath(starPath(cx, cy, r * 0.26f, 8, 0.45f), fill(fg));
                break;
            case 1: { // mihrab arch
                Paint p = stroke(fg, r * 0.07f);
                RectF box = new RectF(cx - r * 0.52f, cy - r * 0.6f, cx + r * 0.52f, cy + r * 0.62f);
                cv.drawArc(new RectF(box.left, box.top, box.right, box.top + r * 1.0f), 180, 180, false, p);
                cv.drawLine(box.left, cy - r * 0.1f, box.left, box.bottom, p);
                cv.drawLine(box.right, cy - r * 0.1f, box.right, box.bottom, p);
                cv.drawLine(box.left, box.bottom, box.right, box.bottom, p);
                cv.drawCircle(cx, cy + r * 0.1f, r * 0.1f, fill(fg));
                break;
            }
            case 2: { // seal: concentric rings with radial ticks
                cv.drawCircle(cx, cy, r * 0.82f, stroke(fg, r * 0.05f));
                cv.drawCircle(cx, cy, r * 0.6f, stroke(fg, r * 0.04f));
                cv.drawCircle(cx, cy, r * 0.34f, fill(fg));
                Paint p = stroke(fg, r * 0.05f);
                for (int k = 0; k < 24; k++) {
                    double a = Math.PI * 2 * k / 24;
                    cv.drawLine(cx + (float) (r * 0.64 * Math.cos(a)), cy + (float) (r * 0.64 * Math.sin(a)),
                            cx + (float) (r * 0.78 * Math.cos(a)), cy + (float) (r * 0.78 * Math.sin(a)), p);
                }
                break;
            }
            case 3: { // hexagon tiling
                Paint p = stroke(fg, r * 0.05f);
                float s = r * 0.34f;
                for (int gx = -1; gx <= 1; gx++) {
                    for (int gy = -1; gy <= 1; gy++) {
                        Path hex = new Path();
                        for (int k = 0; k < 6; k++) {
                            double a = Math.PI / 3 * k;
                            float x = cx + gx * s * 1.7f + (float) (s * Math.cos(a));
                            float y = cy + gy * s * 1.5f + (float) (s * Math.sin(a));
                            if (k == 0) hex.moveTo(x, y); else hex.lineTo(x, y);
                        }
                        hex.close();
                        cv.drawPath(hex, p);
                    }
                }
                break;
            }
            case 4: { // crescent
                cv.drawCircle(cx, cy, r * 0.66f, fill(fg));
                cv.drawCircle(cx + r * 0.26f, cy - r * 0.1f, r * 0.6f, fill(bg));
                cv.drawPath(starPath(cx + r * 0.5f, cy + r * 0.36f, r * 0.16f, 5, 0.45f), fill(fg));
                break;
            }
            case 5: { // dome
                Paint p = fill(fg);
                RectF dome = new RectF(cx - r * 0.55f, cy - r * 0.35f, cx + r * 0.55f, cy + r * 0.75f);
                cv.drawArc(dome, 180, 180, true, p);
                cv.drawRect(cx - r * 0.55f, cy + r * 0.18f, cx + r * 0.55f, cy + r * 0.75f, p);
                cv.drawCircle(cx, cy - r * 0.44f, r * 0.07f, p);
                cv.drawRect(cx - r * 0.02f, cy - r * 0.62f, cx + r * 0.02f, cy - r * 0.42f, p);
                break;
            }
            case 6: { // star inside a rounded frame with corner dots
                cv.drawRoundRect(new RectF(cx - r * 0.78f, cy - r * 0.78f, cx + r * 0.78f, cy + r * 0.78f),
                        r * 0.22f, r * 0.22f, stroke(fg, r * 0.05f));
                cv.drawPath(starPath(cx, cy, r * 0.46f, 8, 0.45f), fill(fg));
                for (int sx = -1; sx <= 1; sx += 2)
                    for (int sy = -1; sy <= 1; sy += 2)
                        cv.drawCircle(cx + sx * r * 0.55f, cy + sy * r * 0.55f, r * 0.05f, fill(fg));
                break;
            }
            case 7: { // kufic square border
                Paint p = stroke(fg, r * 0.06f);
                cv.drawRect(cx - r * 0.66f, cy - r * 0.66f, cx + r * 0.66f, cy + r * 0.66f, p);
                cv.drawRect(cx - r * 0.42f, cy - r * 0.42f, cx + r * 0.42f, cy + r * 0.42f, p);
                cv.drawLine(cx - r * 0.66f, cy, cx + r * 0.66f, cy, p);
                cv.drawLine(cx, cy - r * 0.66f, cx, cy + r * 0.66f, p);
                break;
            }
            case 8: { // wavy medallion
                Paint p = stroke(fg, r * 0.05f);
                for (int k = 0; k < 3; k++) {
                    float rad = r * (0.35f + k * 0.2f);
                    Path wave = new Path();
                    for (int d = 0; d <= 360; d += 10) {
                        double a = Math.toRadians(d);
                        float rr = rad + (float) Math.sin(Math.toRadians(d * 6)) * r * 0.03f;
                        float x = cx + (float) (rr * Math.cos(a)), y = cy + (float) (rr * Math.sin(a));
                        if (d == 0) wave.moveTo(x, y); else wave.lineTo(x, y);
                    }
                    wave.close();
                    cv.drawPath(wave, p);
                }
                break;
            }
            case 9: { // interlaced squares
                Paint p = stroke(fg, r * 0.05f);
                cv.save();
                cv.rotate(45, cx, cy);
                cv.drawRect(cx - r * 0.55f, cy - r * 0.55f, cx + r * 0.55f, cy + r * 0.55f, p);
                cv.restore();
                cv.drawRect(cx - r * 0.55f, cy - r * 0.55f, cx + r * 0.55f, cy + r * 0.55f, p);
                break;
            }
            case 10: { // radial rays
                Paint p = stroke(fg, r * 0.05f);
                for (int k = 0; k < 16; k++) {
                    double a = Math.PI * 2 * k / 16;
                    cv.drawLine(cx + (float) (r * 0.3 * Math.cos(a)), cy + (float) (r * 0.3 * Math.sin(a)),
                            cx + (float) (r * 0.75 * Math.cos(a)), cy + (float) (r * 0.75 * Math.sin(a)), p);
                }
                cv.drawCircle(cx, cy, r * 0.22f, fill(fg));
                break;
            }
            default: { // eight-point star inside an octagon frame
                Paint p = stroke(fg, r * 0.05f);
                Path oct = new Path();
                for (int k = 0; k < 8; k++) {
                    double a = Math.PI / 4 * k + Math.PI / 8;
                    float x = cx + (float) (r * 0.8 * Math.cos(a));
                    float y = cy + (float) (r * 0.8 * Math.sin(a));
                    if (k == 0) oct.moveTo(x, y); else oct.lineTo(x, y);
                }
                oct.close();
                cv.drawPath(oct, p);
                cv.drawPath(starPath(cx, cy, r * 0.52f, 8, 0.45f), fill(fg));
                break;
            }
        }
    }

    /** One of six banner designs, wide. */
    public static void drawBanner(Canvas cv, int i, int w, int h) {
        int bg, fg;
        switch (i % 6) {
            case 0: bg = NAVY; fg = GOLD; break;
            case 1: bg = GREEN; fg = CREAM; break;
            case 2: bg = TEAL; fg = CREAM; break;
            case 3: bg = PLUM; fg = GOLD; break;
            case 4: bg = SLATE; fg = 0xFF9FC4C0; break;
            default: bg = BURG; fg = CREAM; break;
        }
        cv.drawRect(0, 0, w, h, fill(bg));
        float unit = h / 6f;

        switch (i % 6) {
            case 0: // star band
                for (float x = unit; x < w; x += unit * 2f)
                    cv.drawPath(starPath(x, h / 2f, unit * 0.7f, 8, 0.45f), stroke(fg, unit * 0.09f));
                break;
            case 1: // arch colonnade
                for (float x = 0; x < w; x += unit * 2.2f) {
                    Paint p = stroke(fg, unit * 0.08f);
                    RectF box = new RectF(x + unit * 0.3f, h * 0.35f, x + unit * 1.7f, h * 1.2f);
                    cv.drawArc(new RectF(box.left, box.top, box.right, box.top + unit * 2f), 180, 180, false, p);
                    cv.drawLine(box.left, h * 0.62f, box.left, h, p);
                    cv.drawLine(box.right, h * 0.62f, box.right, h, p);
                }
                break;
            case 2: // lattice
                for (float x = -h; x < w + h; x += unit)
                    cv.drawLine(x, 0, x + h, h, stroke(fg, unit * 0.04f));
                for (float x = 0; x < w + h; x += unit)
                    cv.drawLine(x, 0, x - h, h, stroke(fg, unit * 0.04f));
                break;
            case 3: { // cornered frame with a row of diamonds
                Paint p = stroke(fg, unit * 0.1f);
                cv.drawRect(unit * 0.5f, unit * 0.5f, w - unit * 0.5f, h - unit * 0.5f, p);
                cv.drawRect(unit * 0.9f, unit * 0.9f, w - unit * 0.9f, h - unit * 0.9f, p);
                for (float x = unit * 2f; x < w - unit; x += unit * 1.6f) {
                    Path d = new Path();
                    d.moveTo(x, h / 2f - unit * 0.35f);
                    d.lineTo(x + unit * 0.35f, h / 2f);
                    d.lineTo(x, h / 2f + unit * 0.35f);
                    d.lineTo(x - unit * 0.35f, h / 2f);
                    d.close();
                    cv.drawPath(d, fill(fg));
                }
                break;
            }
            case 4: // wavy lines
                for (int k = 0; k < 4; k++) {
                    Path wave = new Path();
                    float y0 = h * (0.2f + k * 0.2f);
                    wave.moveTo(0, y0);
                    for (float x = 0; x <= w; x += unit * 0.2f)
                        wave.lineTo(x, y0 + (float) Math.sin(x / (unit * 0.9f)) * unit * 0.25f);
                    cv.drawPath(wave, stroke(fg, unit * 0.07f));
                }
                break;
            default: // dome skyline
                for (float x = unit; x < w; x += unit * 2.4f) {
                    Paint p = fill(fg);
                    RectF dome = new RectF(x, h * 0.45f, x + unit * 1.6f, h * 0.95f);
                    cv.drawArc(dome, 180, 180, true, p);
                    cv.drawRect(x, h * 0.7f, x + unit * 1.6f, h * 0.95f, p);
                }
                break;
        }
    }
}
