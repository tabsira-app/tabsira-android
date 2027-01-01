package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.GestureDetector;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Shorts: one vertical video at a time, swipe up for the next one and down for the previous,
 * with the action rail (like, dislike, comments, share) and the channel row on top of it.
 */
public class ShortsActivity extends Activity {

    private List<Model.Video> list;
    private int index = 0;
    private FrameLayout stage;
    private FrameLayout panel;
    private WebView web;
    private NPlay nativePlay;
    /** Set by the player once a short actually shows a picture; the 8-second guard reads it. */
    private boolean shortsPlaying;
    private int shownIndex = -1;
    private TextView counter, likeLbl, disLbl, subLbl, titleLbl, chanLbl;
    private GestureDetector gestures;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        list = Db.get().shorts(40);
        String start = getIntent().getStringExtra("vid");
        if (list.isEmpty()) { finish(); return; }
        if (start != null) for (int i = 0; i < list.size(); i++) if (list.get(i).id.equals(start)) { index = i; break; }

        FrameLayout root = new FrameLayout(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(0xFF000000);

        stage = new FrameLayout(this);
        root.addView(stage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // عمود الشورت 9:16 في النص: شريط الأزرار والمعلومات بيتحطوا جواه مش على حرف الشاشة.
        int psw = getResources().getDisplayMetrics().widthPixels;
        int psh = getResources().getDisplayMetrics().heightPixels;
        int panelH = (int) (psh * 0.85f);
        int panelW = Math.min(psw, (int) (panelH * 9f / 16f));
        panel = new FrameLayout(this);
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(panelW, panelH);
        panelLp.gravity = Gravity.CENTER;
        root.addView(panel, panelLp);

        // top bar
        LinearLayout top = Ui.horizontal(this);
        top.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
        View back = Ui.icon(this, R.drawable.ic_back, 0xFFFFFFFF, 24);
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        top.addView(back);
        TextView t = Ui.text(this, "Shorts", 16, 0xFFFFFFFF, true);
        t.setPadding(Ui.dp(this, 8), 0, 0, 0);
        top.addView(t);
        View grow = new View(this);
        top.addView(grow, new LinearLayout.LayoutParams(0, 1, 1f));
        counter = Ui.text(this, "", 12, 0xCCFFFFFF, true);
        top.addView(counter);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.gravity = Gravity.TOP;
        root.addView(top, tlp);

        // Rail + info block share one bottom stack, so the rail always ends exactly on the
        // channel/title row (YouTube puts it there, not floating in the middle of the screen).
        LinearLayout bottomStack = Ui.vertical(this);
        LinearLayout rail = Ui.vertical(this);
        rail.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout railRow = Ui.horizontal(this);
        railRow.setGravity(Gravity.RIGHT | Gravity.BOTTOM);
        railRow.setPadding(0, 0, Ui.dp(this, 4), 0);
        railRow.addView(rail, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bottomStack.addView(railRow, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout.LayoutParams stackLp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stackLp.gravity = Gravity.BOTTOM;
        panel.addView(bottomStack, stackLp);

        View likeChip = railItem(R.drawable.ic_like, "٠");
        likeLbl = (TextView) ((ViewGroup) likeChip).getChildAt(1);
        likeChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Db.get().toggleLike(current().id);
                refreshRail();
            }
        });
        rail.addView(likeChip);
        View disChip = railItem(R.drawable.ic_dislike, "٠");
        disLbl = (TextView) ((ViewGroup) disChip).getChildAt(1);
        disChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Db.get().toggleDislike(current().id);
                refreshRail();
            }
        });
        rail.addView(disChip);
        View cmt = railItem(R.drawable.ic_comment, "");
        cmt.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { openComments(); }
        });
        rail.addView(cmt);
        View share = railItem(R.drawable.ic_share, "");
        share.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, "https://youtu.be/" + current().id);
                startActivity(Intent.createChooser(i, "مشاركة"));
            }
        });
        rail.addView(share);

        // bottom info
        LinearLayout bottom = Ui.vertical(this);
        bottom.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 30));
        LinearLayout chanRow = Ui.horizontal(this);
        chanLbl = Ui.text(this, "", 13, 0xFFFFFFFF, true);
        chanRow.addView(chanLbl);
        chanRow.addView(Ui.spacer(this, 8));
        subLbl = Ui.text(this, "اشترك", 12, 0xFF0A1622, true);
        subLbl.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
        subLbl.setBackground(Ui.round(Ui.GOLD, 14, this));
        subLbl.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Db.get().toggleSub(current().cid);
                refreshRail();
            }
        });
        chanRow.addView(subLbl);
        bottom.addView(chanRow);
        titleLbl = Ui.text(this, "", 13, 0xFFFFFFFF, false);
        titleLbl.setMaxLines(2);
        titleLbl.setPadding(0, Ui.dp(this, 6), 0, 0);
        bottom.addView(titleLbl);
        bottomStack.addView(bottom, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        show(index);

        gestures = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dy) < 60) return false;
                if (dy < 0) next(); else prev();
                return true;
            }
            @Override public boolean onSingleTapUp(MotionEvent e) {
                if (nativePlay != null) nativePlay.toggle();
                else if (web != null) web.evaluateJavascript("togglePlay()", null);
                return true;
            }
        });
    }

    /**
     * One rail button: fixed 56x74dp cell, icon and counter on the same vertical axis.
     * Every cell keeps the same height (and keeps the counter row even when empty), so the
     * pitch between buttons is identical and the icons never drift off the axis.
     */
    private View railItem(int icon, String label) {
        LinearLayout l = Ui.vertical(this);
        l.setGravity(Gravity.CENTER);
        l.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 74)));
        View iv = Ui.icon(this, icon, 0xFFFFFFFF, 30);
        l.addView(iv, new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30)));
        TextView t = Ui.text(this, label == null ? "" : label, 11.5f, 0xFFFFFFFF, true);
        t.setSingleLine(true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(this, 3), 0, 0);
        l.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 18)));
        return l;
    }

    private Model.Video current() { return list.get(Math.max(0, Math.min(index, list.size() - 1))); }

    private void refreshRail() {
        Model.Video v = current();
        if (likeLbl != null) likeLbl.setText(Ui.num(Db.get().likeCount()));
        if (disLbl != null) disLbl.setText(Ui.num(Db.get().dislikeCount()));
        if (subLbl != null) subLbl.setText(Db.get().isSub(v.cid) ? "مشترك" : "اشترك");
        if (titleLbl != null) titleLbl.setText(v.title);
        if (chanLbl != null) chanLbl.setText(v.channelName == null || v.channelName.length() == 0 ? "قناة" : v.channelName);
        if (counter != null) counter.setText("\u202A" + (index + 1) + "/" + list.size() + "\u202C");
    }

    private void show(int i) {
        index = Math.max(0, Math.min(i, list.size() - 1));
        Model.Video v = current();
        Db.get().markWatched(v.id);
        if (nativePlay != null) { nativePlay.release(); nativePlay = null; }
        if (web != null) { try { web.loadUrl("about:blank"); } catch (Exception ignored) { } }
        stage.removeAllViews();
        // بوستر الشورت تحت المشغّل: لو الفيديو لسه بيحمّل أو المشغّل ماردّش، الشاشة مش بتفضل سودة.
        // على التابلت الشورت بيتعرض في عمود 9:16 في النص زي يوتيوب، مش مفرود على الشاشة كلها.
        int sw = getResources().getDisplayMetrics().widthPixels;
        int sh = getResources().getDisplayMetrics().heightPixels;
        int panelH = (int) (sh * 0.85f);
        int panelW = Math.min(sw, (int) (panelH * 9f / 16f));
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(panelW, panelH);
        plp.gravity = Gravity.CENTER;
        android.widget.ImageView poster = new android.widget.ImageView(this);
        poster.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        poster.setBackgroundColor(0xFF000000);
        Net.Images.load(Feed.thumbShorts(v.id), poster);
        stage.addView(poster, plp);
        // Native first for shorts too: resolve the vertical video's own stream and play it in our
        // player. The embedded player below stays as a silent fallback.
        final String svid = v.id;
        final int spw = panelW, sph = panelH;
        shortsPlaying = false;
        Threads.io().execute(new Runnable() {
            public void run() {
                YT.Res r = YT.resolve(svid);
                if (!r.ok()) {
                    Prefs.setLastPlayError("شورت مكتبة · " + svid + " · " + r.reason);
                    if (Stream.hosted(svid)) r = Stream.hostedRes(svid);
                }
                final YT.Res rr = r;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (!rr.ok() || !svid.equals(current().id)) {
                            if (!rr.ok()) Prefs.setLastPlayError("شورت · " + svid + " · " + rr.reason);
                            return;
                        }
                        final NPlay np = new NPlay(ShortsActivity.this, new NPlay.Cb() {
                            public void onPlaying() { shortsPlaying = true; }
                            public void onTick(double pos, double dur, int state) {
                                if (dur > 0) Db.get().setPos(svid, (int) pos, (int) dur);
                            }
                            public void onEnded() { next(); }
                            public void onError(String reason) {
                                Prefs.setLastPlayError("شورت مشغّل · " + svid + " · " + reason);
                            }
                        });
                        nativePlay = np;
                        final NPlay npf = np;
                        final Runnable guard = new Runnable() {
                            public void run() {
                                if (shortsPlaying) return;
                                try { stage.removeView(npf.view()); npf.release(); } catch (Exception ignored) { }
                                if (nativePlay == npf) nativePlay = null;
                                stage.addView(poster, plp);
                                TextView go = Ui.text(ShortsActivity.this, "شغّله على يوتيوب", 13, 0xFF0A1622, true);
                                go.setGravity(Gravity.CENTER);
                                go.setPadding(Ui.dp(ShortsActivity.this, 18), Ui.dp(ShortsActivity.this, 10),
                                        Ui.dp(ShortsActivity.this, 18), Ui.dp(ShortsActivity.this, 10));
                                go.setBackground(Ui.round(Ui.GOLD, 22, ShortsActivity.this));
                                go.setOnClickListener(new View.OnClickListener() {
                                    public void onClick(View x) {
                                        try {
                                            startActivity(new Intent(Intent.ACTION_VIEW,
                                                    android.net.Uri.parse("vnd.youtube:" + svid)));
                                        } catch (Exception e2) {
                                            startActivity(new Intent(Intent.ACTION_VIEW,
                                                    android.net.Uri.parse("https://www.youtube.com/watch?v=" + svid)));
                                        }
                                    }
                                });
                                FrameLayout.LayoutParams glp = new FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                                glp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
                                glp.bottomMargin = Ui.dp(ShortsActivity.this, 120);
                                stage.addView(go, glp);
                            }
                        };
                        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(spw, sph);
                        nlp.gravity = Gravity.CENTER;
                        stage.addView(np.view(), nlp);
                        stage.removeView(poster);
                        np.start(ShortsActivity.this, rr, 0L, true);
                        stage.postDelayed(guard, 8000);
                        if (web != null) web.setVisibility(View.GONE);
                    }
                });
            }
        });
        // No WebView here any more: the short plays from our own server or not at all.
        View touch = new View(this);
        touch.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) {
                if (gestures == null) return false;
                gestures.onTouchEvent(e);
                return true;
            }
        });
        stage.addView(touch, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        refreshRail();
    }

    @Override protected void onDestroy() {
        if (nativePlay != null) { nativePlay.release(); nativePlay = null; }
        super.onDestroy();
    }

    private void next() { if (index + 1 < list.size()) show(index + 1); }
    private void prev() { if (index > 0) show(index - 1); }

    private void openComments() {
        Intent i = new Intent(this, WatchActivity.class);
        i.putExtra("vid", current().id);
        startActivity(i);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (gestures != null && gestures.onTouchEvent(e)) return true;
        return super.onTouchEvent(e);
    }
}
