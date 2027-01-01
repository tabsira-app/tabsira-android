package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class WatchActivity extends Activity {

    static class PlayerBox extends FrameLayout {
        boolean fullscreen = false;
        public PlayerBox(android.content.Context c) { super(c); }
        @Override protected void onMeasure(int w, int h) {
            int width = MeasureSpec.getSize(w);
            if (fullscreen) { super.onMeasure(w, h); return; }
            super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec((int) (width * 9f / 16f), MeasureSpec.EXACTLY));
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        final String vid = getIntent().getStringExtra("vid");
        Model.Video v = Db.get().video(vid);
        if (v == null) { finish(); return; }
        Db.get().markWatched(vid);

        LinearLayout root = Ui.vertical(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24), new Runnable() {
            public void run() { finish(); }
        }));
        bar.addView(Ui.spacer(this, 10));
        bar.addView(Ui.text(this, "المشاهدة", 15, Ui.TEXT, true));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = Ui.vertical(this);

        PlayerBox pb = new PlayerBox(this);
        final boolean isUpload = vid != null && vid.startsWith("up:");
        if (isUpload) {
            // Uploaded by a user: play the file itself, there is no YouTube id to embed.
            String path = Db.get().downloadPath(vid);
            if (path == null || path.length() == 0) path = Db.get().uploadPath(vid.substring(3));
            final android.widget.VideoView vv = new android.widget.VideoView(this);
            android.widget.MediaController mc = new android.widget.MediaController(this);
            mc.setAnchorView(vv);
            vv.setMediaController(mc);
            vv.setBackgroundColor(0xFF000000);
            if (path != null && path.length() > 0) {
                try { vv.setVideoURI(android.net.Uri.parse(path)); } catch (Exception ignored) { }
                vv.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
                    public void onPrepared(android.media.MediaPlayer mp) { mp.setLooping(false); vv.start(); }
                });
                vv.setOnCompletionListener(new android.media.MediaPlayer.OnCompletionListener() {
                    public void onCompletion(android.media.MediaPlayer mp) { }
                });
            }
            pb.addView(vv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            this.player = null;
            qualityRow = Ui.horizontal(this);
            qualityRow.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), 0);
            qualityNote = Ui.text(this, path == null || path.length() == 0 ? "الملف مش موجود على الجهاز." : "", 11f, Ui.TEXT2, false);
            qualityNote.setPadding(Ui.dp(this, 12), Ui.dp(this, 2), Ui.dp(this, 12), 0);
            body.addView(qualityRow);
            body.addView(qualityNote);
        } else {
            final boolean autoplay = getIntent().getBooleanExtra("auto", true);
            final int[] savedPos = Db.get().pos(vid);
            startPlayerChain(pb, root, sv, body, vid, savedPos == null ? 0 : savedPos[0], autoplay);
            qualityRow = Ui.horizontal(this);
            qualityNote = Ui.text(this, "", 11f, Ui.TEXT2, false);
            buildQualityChips();
        }


        // The player box was never attached to the page before: the video area did not exist at all.
        body.addView(pb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Self-check: if the embed never reports playback within 5 seconds, say so under the video and
        // offer a way to open the same video outside the app. Hidden again the moment playback starts.
        if (!isUpload) {
            final String watchUrl = "https://www.youtube.com/watch?v=" + vid;
            playFail = Ui.vertical(this);
            playFail.setBackgroundColor(0xFF3A1418);
            playFail.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            playFail.addView(Ui.text(this, "الفيديو مش متاح للتشغيل دلوقتي", 12.5f, 0xFFFFB4AB, true));
            LinearLayout failRow = Ui.horizontal(this);
            failRow.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 2));
            String[] failLabels = {"شغّله على يوتيوب", "جرّب تاني"};
            Runnable[] failActions = {
                    new Runnable() { public void run() { openYouTube(vid); } },
                    new Runnable() { public void run() { recreate(); } }
            };
            for (int fi = 0; fi < failLabels.length; fi++) {
                TextView fb = Ui.text(this, failLabels[fi], 11.5f, 0xFF0A1622, true);
                fb.setGravity(android.view.Gravity.CENTER);
                fb.setPadding(Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 7));
                fb.setBackground(Ui.round(Ui.GOLD, 16, this));
                LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                flp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
                failRow.addView(tap(fb, failActions[fi]), flp);
            }
            playFail.addView(failRow);
            playReason = Ui.text(this, "", 9.5f, 0xFFB98A8A, false);
            playReason.setPadding(0, Ui.dp(this, 6), 0, 0);
            playFail.addView(playReason);
            playFail.setVisibility(View.GONE);
            body.addView(playFail);
            // Nothing is playing after 25 s: show the banner. The chain itself shows it earlier when it
            // has already given up, so this is only a backstop for a stream that resolved but never ran.
            timer.postDelayed(new Runnable() {
                public void run() {
                    if (playing || playFail == null) return;
                    if (playReason != null) playReason.setText(Prefs.lastPlayError());
                    playFail.setVisibility(View.VISIBLE);
                }
            }, 25000);
        }

        LinearLayout pad = Ui.vertical(this);
        pad.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));

        TextView title = Ui.text(this, v.title, 16, Ui.TEXT, true);
        pad.addView(title);
        boolean ours = "our".equals(v.src) || (vid != null && vid.startsWith("up:"));
        TextView srcTag = Ui.text(this, ours ? "أصلي · مرفوع داخل التطبيق" : "من قناة خارجية", 11.5f, ours ? Ui.TEAL : Ui.TEXT2, false);
        srcTag.setPadding(0, Ui.dp(this, 4), 0, 0);
        pad.addView(srcTag);

        final TextView meta = Ui.text(this, metaLine(vid, v), 12, Ui.TEXT2, false);
        meta.setPadding(0, Ui.dp(this, 6), 0, 0);
        pad.addView(meta);
        this.metaView = meta;

        String chName = v.channelName;
        if (chName == null || chName.length() == 0) {
            chName = "admin".equals(v.cid) ? "من الإدارة" : "قناتك";
        }
        LinearLayout chRow = Ui.horizontal(this);
        chRow.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        chRow.addView(Ui.avatar(this, chName, 38, 0xFF0E7C7B));
        LinearLayout chCol = Ui.vertical(this);
        chCol.setPadding(0, 0, Ui.dp(this, 12), 0);
        chCol.addView(Ui.text(this, chName, 14, Ui.TEXT, true));
        chCol.addView(Ui.text(this, "admin".equals(v.cid) ? "فيديوهات الإدارة" : "فيديوهات من داخل التطبيق", 11.5f, Ui.TEXT2, false));
        chRow.addView(chCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView sub = Ui.text(this, Db.get().isSub(v.cid) ? "مشترك" : "اشترك", 12.5f, 0xFF0A1622, true);
        sub.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
        sub.setBackground(Ui.round(Ui.GOLD, 18, this));
        sub.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                Db.get().toggleSub(vid_cid);
                ((TextView) x).setText(Db.get().isSub(vid_cid) ? "مشترك" : "اشترك");
            }
        });
        chRow.addView(sub);
        final TextView bellBtn = Ui.text(this, bellLabel(vid_cid), 13, Db.get().isSub(vid_cid) ? Ui.TEXT : Ui.TEXT2, true);
        bellBtn.setPadding(Ui.dp(this, 8), Ui.dp(this, 7), Ui.dp(this, 8), Ui.dp(this, 7));
        bellBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                if (!Db.get().isSub(vid_cid)) return;
                int lv = (Db.get().bell(vid_cid) + 2) % 3;   // 2 all -> 1 personal -> 0 none -> all
                Db.get().setBell(vid_cid, lv);
                bellBtn.setText(bellLabel(vid_cid));
            }
        });
        chRow.addView(bellBtn);
        pad.addView(chRow);
        chRow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) {
                Intent i = new Intent(WatchActivity.this, ChannelActivity.class);
                i.putExtra("cid", vid_cid);
                startActivity(i);
            }
        });

        LinearLayout actions = Ui.horizontal(this);
        actions.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        final boolean[] liked = {Db.get().isLiked(vid)};
        final boolean[] disliked = {Db.get().isDisliked(vid)};
        final View likeChip = chip(R.drawable.ic_like, "أعجبني", null);
        final TextView likeLab = chipLabel(likeChip);
        final View disChip = chip(R.drawable.ic_dislike, "لم يعجبني", null);
        final TextView disLab = chipLabel(disChip);
        final Runnable refreshVotes = new Runnable() {
            public void run() {
                if (likeLab != null) likeLab.setText("أعجبني · " + Ui.num(Db.get().likeCount()));
                if (disLab != null) disLab.setText("لم يعجبني · " + Ui.num(Db.get().dislikeCount()));
                if (likeLab != null) likeLab.setTextColor(liked[0] ? Ui.TEAL : Ui.TEXT);
                if (disLab != null) disLab.setTextColor(disliked[0] ? Ui.TEAL : Ui.TEXT);
            }
        };
        likeChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                liked[0] = Db.get().toggleLike(vid);
                if (liked[0]) disliked[0] = false;
                refreshVotes.run();
            }
        });
        disChip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                disliked[0] = Db.get().toggleDislike(vid);
                if (disliked[0]) liked[0] = false;
                refreshVotes.run();
            }
        });
        actions.addView(likeChip);
        refreshVotes.run();
        actions.addView(Ui.spacer(this, 8));
        actions.addView(disChip);
        actions.addView(Ui.spacer(this, 8));
        actions.addView(chip(R.drawable.ic_share, "مشاركة", new Runnable() {
            public void run() {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, vid.startsWith("up:") ? v.title : "https://youtu.be/" + vid);
                startActivity(Intent.createChooser(i, "مشاركة"));
            }
        }));
        actions.addView(Ui.spacer(this, 8));
        actions.addView(chip(R.drawable.ic_save, Db.get().isSaved(vid) ? "محفوظ" : "حفظ", new Runnable() {
            public void run() { saveMenu(vid); }
        }));
        if (vid != null && vid.startsWith("up:")) {
            actions.addView(Ui.spacer(this, 8));
            final TextView[] dl = new TextView[1];
            View dlChip = chip(R.drawable.ic_save, Db.get().isDownloaded(vid) ? "محذوف" : "تنزيل", new Runnable() {
                public void run() {
                    if (Db.get().isDownloaded(vid)) {
                        Db.get().deleteDownload(vid);
                        if (dl[0] != null) dl[0].setText("تنزيل");
                    } else {
                        startDownload(vid, dl[0]);
                    }
                }
            });
            dl[0] = chipLabel(dlChip);
            actions.addView(dlChip);
        }
        actions.addView(Ui.spacer(this, 8));
        actions.addView(chip(R.drawable.ic_share, "فتح المصدر", new Runnable() {
            public void run() {
                if (vid == null || vid.startsWith("up:")) return;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=" + vid)));
                } catch (Exception ignored) { }
            }
        }));
        actions.addView(Ui.spacer(this, 8));
        actions.addView(chip(R.drawable.ic_flag, "بلّغ", new Runnable() {
            public void run() { askReport(vid); }
        }));
        actions.addView(Ui.spacer(this, 8));
        actions.addView(chip(R.drawable.ic_more, "المزيد", new Runnable() {
            public void run() { moreMenu(vid); }
        }));
        // Two fixed rows so no chip is ever cut off at the screen edge.
        LinearLayout actionWrap = Ui.vertical(this);
        java.util.List<View> kids = new java.util.ArrayList<View>();
        for (int i = 0; i < actions.getChildCount(); i++) kids.add(actions.getChildAt(i));
        actions.removeAllViews();
        int half = (kids.size() + 1) / 2;
        LinearLayout rowA = Ui.horizontal(this);
        LinearLayout rowB = Ui.horizontal(this);
        for (int i = 0; i < kids.size(); i++) {
            if (i < half) rowA.addView(kids.get(i));
            else rowB.addView(kids.get(i));
        }
        actionWrap.addView(rowA);
        actionWrap.addView(rowB);
        pad.addView(actionWrap);

        if (v.desc != null && v.desc.length() > 0) {
            LinearLayout desc = Ui.vertical(this);
            desc.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            desc.setBackground(Ui.round(Ui.SURFACE, 12, this));
            final TextView d = Ui.text(this, v.desc, 12.5f, Ui.TEXT, false);
            d.setMaxLines(3);
            desc.addView(d);
            final TextView more = Ui.text(this, "المزيد", 12f, Ui.TEXT2, true);
            more.setPadding(0, Ui.dp(this, 6), 0, 0);
            more.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    boolean open = d.getMaxLines() != 3;
                    d.setMaxLines(open ? 3 : 1000);
                    more.setText(open ? "المزيد" : "أقل");
                }
            });
            desc.addView(more);
            java.util.regex.Matcher hm = java.util.regex.Pattern.compile("#[\\p{L}\\p{N}_]+").matcher(v.desc);
            LinearLayout tags = Ui.horizontal(this);
            int tagsAdded = 0;
            while (hm.find() && tagsAdded < 6) {
                TextView tag = Ui.text(this, hm.group(), 12f, Ui.TEAL, true);
                tag.setPadding(Ui.dp(this, 0), Ui.dp(this, 6), Ui.dp(this, 10), 0);
                tags.addView(tag);
                tagsAdded++;
            }
            if (tagsAdded > 0) desc.addView(tags);
            // Chapters: timestamped lines in the description, the way YouTube builds its chapter list.
            java.util.regex.Matcher tm = java.util.regex.Pattern
                    .compile("(?m)^\\s*(\\d{1,2}:\\d{2}(?::\\d{2})?)\\s*[-–—:]?\\s*(\\S.*)$").matcher(v.desc);
            final java.util.List<Integer> chapSecs = new java.util.ArrayList<Integer>();
            java.util.List<String> chapNames = new java.util.ArrayList<String>();
            while (tm.find() && chapSecs.size() < 14) {
                String[] bits = tm.group(1).split(":");
                int sec = 0;
                try {
                    for (String tb : bits) sec = sec * 60 + Integer.parseInt(tb);
                } catch (Exception e) { continue; }
                chapSecs.add(sec);
                chapNames.add(tm.group(2).trim());
            }
            if (chapSecs.size() >= 2) {
                android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
                hs.setHorizontalScrollBarEnabled(false);
                LinearLayout chRow2 = Ui.horizontal(this);
                chRow2.setPadding(0, Ui.dp(this, 8), 0, 0);
                for (int i = 0; i < chapSecs.size(); i++) {
                    final int sec = chapSecs.get(i);
                    TextView cchip = Ui.text(this, fmt(sec) + "  " + chapNames.get(i), 11.5f, Ui.TEXT, false);
                    cchip.setSingleLine(true);
                    cchip.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
                    cchip.setBackground(Ui.round(Ui.SURFACE2, 8, this));
                    cchip.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View x) { js("seekTo(" + sec + ")"); }
                    });
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.setMargins(0, 0, Ui.dp(this, 6), 0);
                    chRow2.addView(cchip, lp);
                }
                hs.addView(chRow2);
                desc.addView(hs);
            }
            pad.addView(desc);
        }

        final TextView ch = Ui.text(this, "التعليقات", 14, Ui.TEXT, true);
        ch.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 8));
        pad.addView(ch);
        final LinearLayout sortRow = Ui.horizontal(this);
        final String[] sorts = {"الأحدث", "الأقدم"};
        for (int i = 0; i < sorts.length; i++) {
            final int idx = i;
            boolean on = idx == commentSort;
            TextView t = Ui.text(this, sorts[i], 11.5f, Ui.chipText(this, on), on);
            t.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
            t.setBackground(Ui.chipBg(this, on));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 6), Ui.dp(this, 6));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) { commentSort = idx; rebuildComments(vid); }
            });
            sortRow.addView(t, lp);
        }
        pad.addView(sortRow);
        final LinearLayout comments = Ui.vertical(this);
        pad.addView(comments);
        commentsBox = comments;
        commentsHdr = ch;
        loadComments(vid, comments, ch);

        TextView rel = Ui.text(this, "فيديوهات مقترحة", 14, Ui.TEXT, true);
        rel.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 8));
        pad.addView(rel);
        List<Model.Video> all = Db.get().feed(Catalog.CAT_ALL, 0, 12);
        java.util.List<Model.Video> relList = new java.util.ArrayList<Model.Video>();
        for (final Model.Video r : all) {
            if (r.id.equals(vid) || relList.size() >= 12) continue;
            relList.add(r);
        }
        if (!relList.isEmpty()) nextUp = relList.get(0);
        // Suggested videos: a real grid that answers the screen width — three across on a tablet,
        // two on a phone. Normal rows, no horizontal scrolling.
        int screenW = getResources().getDisplayMetrics().widthPixels;
        final int cols = screenW >= Ui.dp(this, 600) ? 3 : 2;
        LinearLayout grid = Ui.vertical(this);
        LinearLayout gridRow = null;
        for (int i = 0; i < relList.size(); i++) {
            final Model.Video r = relList.get(i);
            if (i % cols == 0) {
                gridRow = Ui.horizontal(this);
                grid.addView(gridRow, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            View card = Ui.videoCardCompact(this, r, new Runnable() {
                public void run() {
                    Intent i2 = new Intent(WatchActivity.this, WatchActivity.class);
                    i2.putExtra("vid", r.id);
                    startActivity(i2);
                    finish();
                }
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), Ui.dp(this, 4));
            gridRow.addView(card, clp);
        }
        // Keep the last row aligned: empty cells instead of stretching the cards.
        if (gridRow != null) {
            int last = relList.size() % cols;
            if (last != 0) {
                for (int k = last; k < cols; k++) {
                    View gap = new View(this);
                    gridRow.addView(gap, new LinearLayout.LayoutParams(0, 1, 1f));
                }
            }
        }
        pad.addView(grid);

        body.addView(pad);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        vid_cid = v.cid;
    }


    /** YouTube-app style control surface drawn over the embed: seek bar, times, play, ±10s, speed, fullscreen. */
    /** A current Chrome user-agent: the old WebView UA gets a player it cannot decode. */
    static final String MODERN_UA = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) "
            + "Chrome/121.0.0.0 Mobile Safari/537.36";

    private void retryWithModernUa(boolean force) {
        if (nativePlay != null) return;
        if (playerWv == null || playerHtml == null) return;
        if (!force && retried) return;
        retried = true;
        try {
            WebSettings ws = playerWv.getSettings();
            ws.setUserAgentString(MODERN_UA);
            ws.setJavaScriptEnabled(true);
            ws.setDomStorageEnabled(true);
            ws.setMediaPlaybackRequiresUserGesture(false);
        } catch (Exception ignored) { }
        try {
            playerWv.loadDataWithBaseURL("https://www.youtube.com", playerHtml, "text/html", "utf-8", null);
        } catch (Exception ignored) { }
    }

    /** Chrome Custom Tab if Chrome is there, otherwise whatever the device opens links with. */
    private void openInChrome(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
            i.setPackage("com.android.chrome");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        } catch (Exception ignored) { }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)));
        } catch (Exception ignored) { }
    }

    private boolean controlsAdded = false;

    private void addPlayerControls(final PlayerBox pb, final LinearLayout root, final ScrollView sv, final LinearLayout body) {
        // Called again when the embed is replaced by the native player: keep a single control surface.
        if (controlsAdded) { this.pbRef = pb; return; }
        controlsAdded = true;
        this.pbRef = pb;
        pb.setBackgroundColor(0xFF000000);
        // tap anywhere on the video toggles play/pause (the embed's own controls are off)
        View tapLayer = new View(this);
        pb.addView(tapLayer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final android.view.GestureDetector gd = new android.view.GestureDetector(this, new android.view.GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapConfirmed(android.view.MotionEvent e) { js("togglePlay()"); return true; }
            @Override public boolean onDoubleTap(android.view.MotionEvent e) {
                // double-tap the left half rewinds, the right half jumps forward, like the YouTube app
                float x = e.getX();
                int w = pb.getWidth();
                if (w > 0 && x < w / 2f) { js("seekBy(-10)"); flash("−١٠ ثانية"); }
                else { js("seekBy(10)"); flash("+١٠ ثانية"); }
                return true;
            }
        });
        tapLayer.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, android.view.MotionEvent e) { gd.onTouchEvent(e); return true; }
        });

        LinearLayout panel = Ui.vertical(this);
        panel.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.BOTTOM_TOP,
                new int[]{0xCC000000, 0x00000000});
        panel.setBackground(g);

        LinearLayout line1 = Ui.horizontal(this);
        curTime = Ui.text(this, "0:00", 10.5f, 0xFFFFFFFF, true);
        durTime = Ui.text(this, "0:00", 10.5f, 0xFFFFFFFF, true);
        seekBar = new android.widget.SeekBar(this);
        seekBar.setMax(100);
        seekBar.setProgress(0);
        try {
            seekBar.getProgressDrawable().setColorFilter(Ui.TEAL, android.graphics.PorterDuff.Mode.SRC_IN);
            seekBar.getThumb().setColorFilter(Ui.TEAL, android.graphics.PorterDuff.Mode.SRC_IN);
        } catch (Exception ignored) { }
        seekBar.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar sb, int p, boolean fromUser) {
                if (fromUser) {
                    seekTo = p;
                    if (curTime != null) curTime.setText(fmt(p));
                }
            }
            public void onStartTrackingTouch(android.widget.SeekBar sb) { dragging = true; }
            public void onStopTrackingTouch(android.widget.SeekBar sb) {
                dragging = false;
                js("seekTo(" + sb.getProgress() + ")");
            }
        });
        line1.addView(curTime);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.leftMargin = Ui.dp(this, 8); slp.rightMargin = Ui.dp(this, 8);
        line1.addView(seekBar, slp);
        line1.addView(durTime);
        panel.addView(line1);

        LinearLayout line2 = Ui.horizontal(this);
        playBtn = Ui.text(this, "▶", 18, 0xFFFFFFFF, true);
        playBtn.setPadding(Ui.dp(this, 12), Ui.dp(this, 2), Ui.dp(this, 12), Ui.dp(this, 2));
        playBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { js("togglePlay()"); } });
        // YouTube keeps the transport controls LTR even in an RTL app: play at the left, fullscreen at the right.
        line2.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        line2.setGravity(Gravity.CENTER_VERTICAL);
        line2.addView(playBtn);
        line2.addView(ctl("↺10", new Runnable() { public void run() { js("seekBy(-10)"); } }));
        line2.addView(ctl("↻10", new Runnable() { public void run() { js("seekBy(10)"); } }));
        View grow = new View(this);
        line2.addView(grow, new LinearLayout.LayoutParams(0, 1, 1f));
        final TextView[] muteBtn = new TextView[1];
        muteBtn[0] = ctl("🔊", new Runnable() {
            public void run() {
                muted = !muted;
                js("setMuted(" + (muted ? 1 : 0) + ")");
                if (muteBtn[0] != null) muteBtn[0].setText(muted ? "🔇" : "🔊");
            }
        });
        line2.addView(muteBtn[0]);
        final TextView[] ccBtn = new TextView[1];
        ccBtn[0] = ctl("CC", new Runnable() {
            public void run() {
                ccOn = !ccOn;
                js("setCC(" + (ccOn ? 1 : 0) + ")");
                if (ccBtn[0] != null) ccBtn[0].setTextColor(ccOn ? Ui.TEAL : 0xFFFFFFFF);
            }
        });
        line2.addView(ccBtn[0]);
        speedBtn = ctl("1x", new Runnable() { public void run() { cycleRate(); } });
        line2.addView(speedBtn);
        line2.addView(ctl("⚙", new Runnable() { public void run() { showQualityMenu(); } }));
        line2.addView(ctl("⛶", new Runnable() { public void run() { toggleFs(); } }));
        panel.addView(line2);

        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.gravity = Gravity.BOTTOM;
        pb.addView(panel, plp);

        fsRoot = root; fsSv = sv; fsPad = body; fsBar = null;
    }

    private TextView ctl(String label, final Runnable r) {
        TextView t = Ui.text(this, label, 12.5f, 0xFFFFFFFF, true);
        t.setPadding(Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4));
        t.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return t;
    }

    /** Quality picker in the player bar: the same levels, shown only when the user asks for them. */
    private void showQualityMenu() {
        final String[] labels = {"تلقائي", "144", "240", "360", "480", "720", "1080"};
        final java.util.List<String> shown = new java.util.ArrayList<String>();
        final java.util.List<String> values = new java.util.ArrayList<String>();
        for (String lab : labels) {
            boolean avail = "تلقائي".equals(lab) || available.isEmpty() || available.contains(levelOf(lab));
            if (!avail) continue;
            shown.add("تلقائي".equals(lab) ? "تلقائي" : lab + "p");
            values.add(lab);
        }
        new android.app.AlertDialog.Builder(this)
            .setTitle("جودة الفيديو")
            .setItems(shown.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int which) {
                    String lab = values.get(which);
                    Prefs.setQuality(lab);
                    buildQualityChips();
                    applyQualityLabel(lab);
                    if (qualityNote != null) qualityNote.setText("");
                }
            })
            .show();
    }

    private void cycleRate() {
        float[] steps = {1f, 1.25f, 1.5f, 2f, 0.75f};
        int i = 0;
        for (int k = 0; k < steps.length; k++) if (Math.abs(steps[k] - rate) < 0.01f) i = k;
        rate = steps[(i + 1) % steps.length];
        if (speedBtn != null) speedBtn.setText(rate == 1f ? "١×" : (rate == 1.25f ? "١٫٢٥×" : (rate == 1.5f ? "١٫٥×" : (rate == 2f ? "٢×" : "٠٫٧٥×"))));
        js("setRate(" + rate + ")");
    }

    /** A short label over the player that fades out by itself. */
    private void flash(String text) {
        if (pbRef == null) return;
        final TextView t = Ui.text(this, text, 15, 0xFFFFFFFF, true);
        t.setBackground(Ui.round(0x99000000, 18, this));
        t.setPadding(Ui.dp(this, 14), Ui.dp(this, 7), Ui.dp(this, 14), Ui.dp(this, 7));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        pbRef.addView(t, lp);
        timer.postDelayed(new Runnable() {
            public void run() { try { pbRef.removeView(t); } catch (Exception ignored) { } }
        }, 900);
    }

    /**
     * The embedded player, kept only as a fallback for videos the stream resolver cannot serve.
     * Everything below this point is the old iframe path, unchanged.
     */
    private void startEmbed(final PlayerBox pb, final LinearLayout root, final ScrollView sv,
                            final LinearLayout body, final String vid, final boolean autoplay) {
                // Replace whatever player is on screen (the watch page, or an older embed).
                if (playerWv != null) {
                    try { pb.removeView(playerWv); playerWv.destroy(); } catch (Exception ignored) { }
                    playerWv = null;
                    player = null;
                }
                final WebView wv = new WebView(this);
                WebSettings ws = wv.getSettings();
                ws.setJavaScriptEnabled(true);
                ws.setDomStorageEnabled(true);
                ws.setMediaPlaybackRequiresUserGesture(false);
                ws.setLoadWithOverviewMode(true);
                ws.setUseWideViewPort(true);
                wv.setWebChromeClient(new WebChromeClient());
                wv.setBackgroundColor(0xFF000000);
                wv.addJavascriptInterface(new PlayerBridge(), "Android");
                this.playerHtml = null;
                String html = "<html dir=\"rtl\"><body style=\"margin:0;padding:0;background:#000\">"
                        + "<div id=\"p\"></div>"
                        + "<script src=\"https://www.youtube.com/iframe_api?enablejsapi=1&origin=https%3A%2F%2Fwww.youtube.com\"></script>"
                        + "<script>var pl;function onYouTubeIframeAPIReady(){pl=new YT.Player('p',{videoId:'" + vid
                        + "',playerVars:{playsinline:1,rel:0,origin:'https://www.youtube.com',enablejsapi:1,autoplay:" + (autoplay ? 1 : 0) + ",controls:0},events:{onReady:function(){"
                        + "var q=pl.getAvailableQualityLevels();Android.qualities(q.join(','));Android.applyQuality();"
                        + (autoplay ? "try{pl.playVideo();}catch(e){}" : "") + "},"
                        + "onStateChange:function(e){"
                        + "if(e.data==1){Android.onPlaying();}else if(e.data==2){Android.onPaused();}"
                        + "else if(e.data==0){Android.onPaused();Android.onEnded();}"
                        + "Android.tick(pl.getCurrentTime(),pl.getDuration(),e.data);},"
                        + "onError:function(e){Android.onPlayerError(e.data);}});"
                        + "setInterval(function(){try{Android.tick(pl.getCurrentTime(),pl.getDuration(),pl.getPlayerState());}catch(e){}},500);}"
                        + "function setQ(q){try{pl.setPlaybackQuality(q);pl.setPlaybackQualityRange(q,q);}catch(e){}}"
                        + "function seekTo(t){try{pl.seekTo(t,true);}catch(e){}}"
                        + "function seekBy(d){try{pl.seekTo(Math.max(0,pl.getCurrentTime()+d),true);}catch(e){}}"
                        + "function togglePlay(){try{if(pl.getPlayerState()==1){pl.pauseVideo();}else{pl.playVideo();}}catch(e){}}"
                        + "function setRate(r){try{pl.setPlaybackRate(r);}catch(e){}}"
                        + "function setMuted(m){try{if(m){pl.mute();}else{pl.unMute();}}catch(e){}}"
                        + "function setLoop(on){try{pl.setLoop(!!on);}catch(e){}}"
                        + "function lockTouch(on){document.body.style.pointerEvents=on?'none':'auto';}"
                        + "function setCC(on){try{if(on){pl.loadModule('captions');pl.setOption('captions','track',{languageCode:'ar'});}else{pl.unloadModule('captions');}}catch(e){}}</script>"
                        + "</body></html>";
                this.playerHtml = html;
                this.playerWv = wv;
                wv.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null);
                pb.addView(wv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                this.player = wv;
                addPlayerControls(pb, root, sv, body);
                // If the embed never reports playback, retry once; after that show the poster frame so the
                // player area is never a dead black rectangle. No message is shown to the user.
                final String fhtml = html;
                final FrameLayout fpb = pb;
                final String fvid = vid;
                final int[] tries = {0};
                final Runnable[] check = new Runnable[1];
                check[0] = new Runnable() {
                    public void run() {
                        if (playing) return;
                        if (tries[0] == 0) {
                            tries[0] = 1;
                            if (player != null) player.loadDataWithBaseURL("https://www.youtube.com", fhtml, "text/html", "utf-8", null);
                            timer.postDelayed(check[0], 9000);
                        } else {
                            android.widget.ImageView poster = new android.widget.ImageView(WatchActivity.this);
                            poster.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
                            poster.setBackgroundColor(0xFF000000);
                            Net.Images.load(Feed.thumb(fvid), poster);
                            fpb.addView(poster, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                        }
                    }
                };
                timer.postDelayed(check[0], 9000);

                // Quality now lives in the player's own menu (⚙), like the YouTube app.
                qualityRow = Ui.horizontal(this);
                qualityNote = Ui.text(this, "", 11f, Ui.TEXT2, false);
                buildQualityChips();
    }

    /**
     * One automatic chain, no screens and no buttons: ask YouTube directly from the device first (its
     * address is a normal home connection), then the official embed, then the extractor library, then
     * our own stream server. Every failure is written to the internal play-error log and nothing else.
     */
    private void startPlayerChain(final PlayerBox pb, final LinearLayout root, final ScrollView sv,
                                  final LinearLayout body, final String vid, final int savedSec, final boolean autoplay) {
        final android.widget.ImageView poster = new android.widget.ImageView(this);
        poster.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        poster.setBackgroundColor(0xFF000000);
        Net.Images.load(Feed.thumb(vid), poster);
        pb.addView(poster, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        watchPoster = poster;

        // Everything comes from our own server: one progressive MP4 per video id, served by the worker
        // with range support. The app never talks to YouTube for video bytes.
        Threads.io().execute(new Runnable() {
            public void run() {
                // Device first: resolve the stream on the tablet itself (its connection is not blocked),
                // then fall back to our own hosted copy, then to the worker.
                YT.Res lib = YT.resolve(vid);
                if (!lib.ok()) {
                    Prefs.setLastPlayError("مكتبة · " + vid + " · " + lib.reason);
                    final boolean avail = Stream.hosted(vid);
                    if (avail) lib = Stream.hostedRes(vid);
                    else if (Stream.on()) { YT.Res sr = Stream.asRes(vid); if (sr != null && sr.ok()) lib = sr; }
                }
                final boolean avail = lib.ok();
                final YT.Res ready = lib;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (avail) {
                            startNative(pb, root, sv, body, vid, savedSec, autoplay, ready);
                            return;
                        }
                        if (playReason != null) playReason.setText(Prefs.lastPlayError());
                        if (playFail != null) playFail.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    /**
     * Loads https://m.youtube.com/watch?v=<id> in a WebView that identifies itself as Chrome and sends a
     * youtube.com referer. The page's own chrome is hidden and the <video> element is stretched to the
     * player box; a small injected script reports position and state back to the app's controls.
     */
    private void startWatchPage(final PlayerBox pb, final LinearLayout root, final ScrollView sv,
                                final LinearLayout body, final String vid, final boolean autoplay) {
        if (playerWv != null) {
            try { pb.removeView(playerWv); } catch (Exception ignored) { }
            playerWv = null;
            player = null;
        }
        final WebView wv = new WebView(this);
        WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        try { ws.setUserAgentString(MODERN_UA); } catch (Exception ignored) { }
        wv.setBackgroundColor(0xFF000000);
        wv.setWebChromeClient(new WebChromeClient());
        wv.addJavascriptInterface(new PlayerBridge(), "Android");
        wv.setWebViewClient(new android.webkit.WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                try { view.evaluateJavascript(INJECT_WATCH_CSS, null); } catch (Exception ignored) { }
            }
        });
        java.util.HashMap<String, String> h = new java.util.HashMap<String, String>();
        h.put("Referer", "https://www.youtube.com/");
        h.put("Accept-Language", "ar-EG,ar;q=0.9,en;q=0.8");
        wv.loadUrl("https://m.youtube.com/watch?v=" + vid + (autoplay ? "&autoplay=1" : ""), h);
        pb.addView(wv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        this.player = wv;
        this.playerWv = wv;
        this.playerHtml = null;
        addPlayerControls(pb, root, sv, body);
        // The injected script drives the app's own control surface from the page's <video> element.
        timer.postDelayed(new Runnable() {
            public void run() {
                if (wv != null) { try { wv.evaluateJavascript(INJECT_WATCH_CSS, null); } catch (Exception ignored) { } }
            }
        }, 1500);
    }

    /** Hides everything around the video and reports playback back through the existing bridge. */
    static final String INJECT_WATCH_CSS = "(function(){"
            + "if(window.__tt){return;} window.__tt=1;"
            + "var css='ytm-header,.ytp-chrome-top,.ytp-pause-overlay,.ytp-endscreen-content,"
            + ".player-controls-bottom,ytm-single-column-watch-next-results-renderer{display:none!important}"
            + "html,body{margin:0!important;padding:0!important;background:#000!important;overflow:hidden!important}"
            + "#player-container,video,.html5-video-player{width:100%!important;max-width:100%!important;"
            + "height:100%!important;object-fit:contain!important}';"
            + "var s=document.createElement('style');s.textContent=css;(document.head||document.documentElement).appendChild(s);"
            + "function kick(){var v=document.querySelector('video');if(!v)return;try{if(v.paused){v.play();}}catch(e){}}"
            + "kick();setTimeout(kick,1200);setTimeout(kick,3000);"
            + "setInterval(function(){var v=document.querySelector('video');if(!v)return;"
            + "try{Android.tick(v.currentTime||0,v.duration||0,v.paused?2:1);if(!v.paused)Android.onPlaying();}catch(e){}},500);"
            + "})();";

    /** Drops the embedded player and hands the same video to the native one. */
    private void switchToNative(final PlayerBox pb, final LinearLayout root, final ScrollView sv,
                                final LinearLayout body, final String vid, final int savedSec, final boolean autoplay,
                                final YT.Res ready) {
        if (nativePlay != null) return;
        try { if (playerWv != null) { pb.removeView(playerWv); playerWv = null; player = null; } } catch (Exception ignored) { }
        if (ready != null && ready.ok()) {
            startNative(pb, root, sv, body, vid, savedSec, autoplay, ready);
            return;
        }
        final android.widget.ImageView poster = new android.widget.ImageView(this);
        poster.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        poster.setBackgroundColor(0xFF000000);
        Net.Images.load(Feed.thumb(vid), poster);
        pb.addView(poster, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        Threads.io().execute(new Runnable() {
            public void run() {
                final YT.Res r = Stream.on() ? Stream.asRes(vid) : YT.resolve(vid);
                // Our own copy on GitHub releases: only when we actually host this video id.
                final boolean hosted = !r.ok() && Stream.hosted(vid);
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (r.ok()) {
                            pb.removeView(poster);
                            startNative(pb, root, sv, body, vid, savedSec, autoplay, r);
                            return;
                        }
                        Prefs.setLastPlayError("استخراج · " + vid + " · " + r.reason);
                        if (hosted) {
                            pb.removeView(poster);
                            startNative(pb, root, sv, body, vid, savedSec, autoplay, Stream.hostedRes(vid));
                            return;
                        }
                        if (Stream.on()) {
                            YT.Res sr = Stream.asRes(vid);
                            if (sr != null && sr.ok()) {
                                pb.removeView(poster);
                                startNative(pb, root, sv, body, vid, savedSec, autoplay, sr);
                                return;
                            }
                        }
                        // Nothing playable: keep the video's own frame in place of the player and say so.
                        if (playFail != null) playFail.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    /** Native playback: our own player on a SurfaceView, no iframe involved. */
    private void startNative(final PlayerBox pb, final LinearLayout root, final ScrollView sv,
                             final LinearLayout body, final String vid, int startSec, boolean autoplay, YT.Res r) {
        final boolean[] fellBack = {false};
        final NPlay[] ref = new NPlay[1];
        ref[0] = new NPlay(this, new NPlay.Cb() {
            public void onPlaying() {
                if (noPlayGuard != null) timer.removeCallbacks(noPlayGuard);
                if (watchPoster != null) {
                    try { pb.removeView(watchPoster); } catch (Exception ignored) { }
                    watchPoster = null;
                }
                new PlayerBridge().onPlaying();
            }
            public void onTick(double pos, double dur, int state) { new PlayerBridge().tick(pos, dur, state); }
            public void onEnded() { new PlayerBridge().onEnded(); }
            public void onError(final String reason) {
                Prefs.setLastPlayError("مشغّل · " + vid + " · " + reason);
                if (fellBack[0]) return;
                fellBack[0] = true;
                // No second player behind this one: say it plainly and keep the poster.
                runOnUiThread(new Runnable() {
                    public void run() {
                        try { pb.removeView(ref[0].view()); } catch (Exception ignored) { }
                        ref[0].release();
                        nativePlay = null;
                        if (playReason != null) playReason.setText(Prefs.lastPlayError());
                        if (playFail != null) playFail.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
        final NPlay np = ref[0];
        this.nativePlay = np;
        noPlayGuard = new Runnable() {
            public void run() {
                if (!playing) showYtFallback(pb, vid);
            }
        };
        timer.postDelayed(noPlayGuard, 8000);
        pb.addView(np.view(), np.defaultLayout());
        addPlayerControls(pb, root, sv, body);
        np.start(this, r, startSec * 1000L, autoplay);
        if (qualityNote != null && r.quality != null && r.quality.length() > 0) {
            qualityNote.setText("جودة " + r.quality + " · تشغيل داخل التطبيق");
        }
    }

    @Override protected void onStop() {
        // Leaving the app must not keep the audio running in the background: pause whatever is playing.
        try {
            if (nativePlay != null) nativePlay.pause();
            else if (player != null && playing) js("togglePlay()");
        } catch (Exception ignored) { }
        super.onStop();
    }

    @Override protected void onDestroy() {
        if (nativePlay != null) { nativePlay.release(); nativePlay = null; }
        try { timer.removeCallbacksAndMessages(null); } catch (Exception ignored) { }
        super.onDestroy();
    }

    private void js(String code) {
        if (nativePlay != null) {
            if (code.startsWith("togglePlay")) { nativePlay.toggle(); return; }
            if (code.startsWith("seekTo(")) { try { nativePlay.seekTo(Integer.parseInt(code.substring(7, code.indexOf(')')))); } catch (Exception ignored) { } return; }
            if (code.startsWith("seekBy(")) { try { nativePlay.seekBy(Integer.parseInt(code.substring(7, code.indexOf(')')))); } catch (Exception ignored) { } return; }
            if (code.startsWith("setMuted(")) { nativePlay.mute(code.contains("1")); return; }
            if (code.startsWith("setRate(")) { try { nativePlay.rate(Float.parseFloat(code.substring(8, code.indexOf(')')))); } catch (Exception ignored) { } return; }
            if (code.startsWith("setLoop(")) { nativePlay.loop(code.contains("1")); return; }
            return;   // lockTouch / setCC / setQ: nothing to do without a WebView
        }
        if (player == null) return;
        try { player.evaluateJavascript(code, null); } catch (Exception ignored) { }
    }

    static String fmt(double sec) {
        int t = (int) Math.max(0, sec);
        int m = t / 60, ss = t % 60, h = m / 60;
        if (h > 0) return h + ":" + two(m % 60) + ":" + two(ss);
        return m + ":" + two(ss);
    }

    private static String two(int v) { return v < 10 ? "0" + v : "" + v; }

    /** Fullscreen: the player takes the whole window and the page below is hidden. */
    private void toggleFs() {
        fs = !fs;
        if (pbRef == null) return;
        ViewGroup parent = (ViewGroup) pbRef.getParent();
        if (fs) {
            parent.removeView(pbRef);
            fsRoot.addView(pbRef, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            pbRef.fullscreen = true;
            fsSv.setVisibility(View.GONE);
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        } else {
            parent.removeView(pbRef);
            pbRef.fullscreen = false;
            fsPad.addView(pbRef, 0);
            fsSv.setVisibility(View.VISIBLE);
            setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        }
        pbRef.requestLayout();
    }

    /** «التالي» card shown over the player when the video ends; tapping plays it now. */
    private void showNextUp(final Model.Video nx) {
        if (pbRef == null || nx == null) return;
        final LinearLayout card = Ui.horizontal(this);
        card.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        card.setBackground(Ui.round(0xE610222F, 10, this));
        android.widget.ImageView th = new android.widget.ImageView(this);
        th.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        Net.Images.load(Feed.thumb(nx.id), th);
        card.addView(th, new LinearLayout.LayoutParams(Ui.dp(this, 84), Ui.dp(this, 48)));
        LinearLayout col = Ui.vertical(this);
        col.setPadding(Ui.dp(this, 8), 0, 0, 0);
        col.addView(Ui.text(this, "التالي", 10.5f, Ui.GOLD, true));
        TextView t = Ui.text(this, nx.title, 12f, 0xFFFFFFFF, true);
        t.setMaxLines(2);
        col.addView(t);
        card.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final Runnable go = new Runnable() {
            public void run() {
                Intent i = new Intent(WatchActivity.this, WatchActivity.class);
                i.putExtra("vid", nx.id);
                i.putExtra("auto", true);
                startActivity(i);
                finish();
            }
        };
        card.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { go.run(); } });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM;
        lp.bottomMargin = Ui.dp(this, 52);
        lp.leftMargin = Ui.dp(this, 10); lp.rightMargin = Ui.dp(this, 10);
        pbRef.addView(card, lp);
        timer.postDelayed(go, 6000);
    }

    private String vid_cid = "";
    private WebView player;
    private NPlay nativePlay;
    private WebView playerWv;
    private String playerHtml;
    private boolean retried = false;
    private android.widget.SeekBar seekBar;
    private TextView curTime, durTime, playBtn, speedBtn;
    private PlayerBox pbRef;
    private int commentSort = 0;   // 0 newest, 1 oldest
    private boolean muted = false, ccOn = false, looping = false;
    private LinearLayout commentsBox;
    private TextView commentsHdr;
    private List<Model.Comment> lastRemote;

    private void rebuildComments(String vid) {
        if (commentsBox != null) renderComments(vid, commentsBox, commentsHdr, lastRemote);
    }
    private boolean dragging = false;
    private double seekTo = -1;
    private float rate = 1f;
    private Model.Video nextUp;
    private LinearLayout fsRoot, fsPad;
    private ScrollView fsSv;
    private View fsBar;
    private boolean fs = false;
    private LinearLayout qualityRow;
    private TextView qualityNote;
    private TextView metaView;
    private final android.os.Handler timer = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable pendingCount;

    /** «N مشاهدة هنا · M على يوتيوب · قبل …» — our own counter first, YouTube's second. */
    /** Copies an in-app upload into app storage and reports progress on the chip itself. */
    private void startDownload(final String vid, final TextView label) {
        final String src = Db.get().uploadPath(vid.substring(3));
        if (src == null || src.length() == 0) return;
        Threads.io().execute(new Runnable() {
            public void run() {
                java.io.InputStream in = null;
                java.io.FileOutputStream out = null;
                try {
                    java.io.File dir = new java.io.File(getFilesDir(), "downloads");
                    if (!dir.exists()) dir.mkdirs();
                    final java.io.File dst = new java.io.File(dir, vid.replace(':', '_') + ".mp4");
                    in = getContentResolver().openInputStream(android.net.Uri.parse(src));
                    if (in == null) return;
                    long total = in.available();
                    out = new java.io.FileOutputStream(dst);
                    byte[] buf = new byte[64 * 1024];
                    long done = 0;
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        done += n;
                        if (total > 0 && label != null) {
                            final int pct = (int) (done * 100 / total);
                            runOnUiThread(new Runnable() { public void run() { label.setText(pct + "%"); } });
                        }
                    }
                    out.close(); out = null;
                    in.close(); in = null;
                    Db.get().addDownload(vid, dst.getAbsolutePath(), done);
                    runOnUiThread(new Runnable() { public void run() { if (label != null) label.setText("محذوف"); } });
                } catch (Exception ignored) {
                    // Silent failure: the chip stays as it was so the user can try again.
                } finally {
                    try { if (in != null) in.close(); } catch (Exception ignored) { }
                    try { if (out != null) out.close(); } catch (Exception ignored) { }
                }
            }
        });
    }

    /** Report reasons: the owner sees every report in the owner panel and can delete from there. */
    private void askReport(final String vid) {
        final String[] reasons = {"فيه موسيقى", "فيه نساء", "محتوى مخالف للشرع", "محتوى مسيء", "حاجة تانية"};
        new android.app.AlertDialog.Builder(this)
            .setTitle("بلّغ عن الفيديو")
            .setItems(reasons, new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int which) {
                    Db.get().report(vid, reasons[which]);
                    Toast.makeText(WatchActivity.this, "تم إرسال البلاغ.", Toast.LENGTH_SHORT).show();
                }
            })
            .show();
    }

    private String metaLine(String vid, Model.Video v) {
        StringBuilder sb = new StringBuilder(Views.label(vid));
        String ag = Ui.ago(v.published);
        if (ag.length() > 0) sb.append(" · ").append(ag);
        return sb.toString();
    }

    private java.util.List<String> available = new java.util.ArrayList<String>();

    /** Maps our labels to the player's quality levels. */
    static String levelOf(String label) {
        if ("144".equals(label)) return "tiny";
        if ("240".equals(label)) return "small";
        if ("360".equals(label)) return "medium";
        if ("480".equals(label)) return "large";
        if ("720".equals(label)) return "hd720";
        if ("1080".equals(label)) return "hd1080";
        return "default";
    }

    private void applyQualityLabel(String label) {
        String lvl = levelOf(label);
        final WebView w = player;
        if (w == null) return;
        w.evaluateJavascript("setQ('" + lvl + "')", null);
    }

    /** Called from the YouTube player's JS: counts a view after 5 seconds of real playback. */
    private volatile boolean playing = false;
    private LinearLayout playFail;
    private TextView playReason;
    private View watchPoster;
    private Runnable noPlayGuard;

    /** Eight seconds without a picture: drop the player, put the poster back, offer YouTube. */
    private void showYtFallback(final PlayerBox pb, final String vid) {
        if (playing) return;
        try {
            if (nativePlay != null) { pb.removeView(nativePlay.view()); nativePlay.release(); nativePlay = null; }
        } catch (Exception ignored) { }
        if (watchPoster == null) {
            android.widget.ImageView poster = new android.widget.ImageView(this);
            poster.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            poster.setBackgroundColor(0xFF000000);
            Net.Images.load(Feed.thumb(vid), poster);
            pb.addView(poster, 0, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            watchPoster = poster;
        }
        if (playReason != null) playReason.setText(Prefs.lastPlayError());
        if (playFail != null) playFail.setVisibility(View.VISIBLE);
    }

    /** Opens the video in the YouTube app when it is installed, otherwise in the browser. */
    private void openYouTube(String vid) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("vnd.youtube:" + vid));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return;
        } catch (Exception ignored) { }
        openInChrome("https://www.youtube.com/watch?v=" + vid);
    }

    public class PlayerBridge {
        @android.webkit.JavascriptInterface
        public void onPlaying() {
            playing = true;
            runOnUiThread(new Runnable() {
                public void run() { if (playFail != null) playFail.setVisibility(View.GONE); }
            });
            if (pendingCount != null) return;
            final String vid = getIntent().getStringExtra("vid");
            pendingCount = new Runnable() {
                public void run() {
                    pendingCount = null;
                    Views.countOnce(vid, new Views.Done() {
                        public void onCount(long n) {
                            Model.Video vv = Db.get().video(vid);
                            if (n >= 0 && metaView != null && vv != null) metaView.setText(metaLine(vid, vv));
                        }
                    });
                }
            };
            timer.postDelayed(pendingCount, 5000);
        }

        @android.webkit.JavascriptInterface
        public void qualities(final String csv) {
            runOnUiThread(new Runnable() {
                public void run() {
                    available.clear();
                    if (csv != null && csv.length() > 0) {
                        for (String q : csv.split(",")) if (q.trim().length() > 0) available.add(q.trim());
                    }
                    buildQualityChips();
                }
            });
        }

        @android.webkit.JavascriptInterface
        public void applyQuality() {
            runOnUiThread(new Runnable() {
                public void run() {
                    String want = Prefs.quality();
                    if (want == null || want.length() == 0) want = "360";
                    String lvl = levelOf(want);
                    if (!available.isEmpty() && !available.contains(lvl) && !"default".equals(lvl)) {
                        String fallback = nearestAvailable(lvl);
                        if (fallback != null) {
                            if (qualityNote != null) qualityNote.setText("جودة " + want + "p مش متاحة لهذا الفيديو — شغّلنا " + labelOf(fallback));
                            applyQualityLabel(labelOf(fallback));
                            return;
                        }
                    }
                    applyQualityLabel(want);
                }
            });
        }

        private long lastPosSave = 0L;

        @android.webkit.JavascriptInterface
        public void tick(final double t, final double d, final int state) {
            long nowMs = System.currentTimeMillis();
            if (d > 0 && nowMs - lastPosSave > 5000) {
                lastPosSave = nowMs;
                try { Db.get().setPos(getIntent().getStringExtra("vid"), (int) t, (int) d); } catch (Exception ignored) { }
            }
            runOnUiThread(new Runnable() {
                public void run() {
                    if (seekBar == null) return;
                    if (d > 0) {
                        seekBar.setMax((int) d);
                        if (!dragging) seekBar.setProgress((int) t);
                        if (durTime != null) durTime.setText(fmt(d));
                    }
                    if (curTime != null && !dragging) curTime.setText(fmt(t));
                    if (playBtn != null) playBtn.setText(state == 1 ? "❚❚" : "▶");
                }
            });
        }

        @android.webkit.JavascriptInterface
        public void onEnded() {
            runOnUiThread(new Runnable() {
                public void run() { if (nextUp != null) showNextUp(nextUp); }
            });
        }

        @android.webkit.JavascriptInterface
        public void onPlayerError(final int code) {
            try {
                Prefs.setLastPlayError(code + " · " + getIntent().getStringExtra("vid") + " · "
                        + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                        .format(new java.util.Date()));
            } catch (Exception ignored) { }
            runOnUiThread(new Runnable() {
                public void run() {
                    if (playFail != null) playFail.setVisibility(View.VISIBLE);
                    if (nextUp != null) showNextUp(nextUp);
                }
            });
        }

        @android.webkit.JavascriptInterface
        public void onPaused() {
            if (pendingCount != null) { timer.removeCallbacks(pendingCount); pendingCount = null; }
        }
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }

    /** The chip's text view, wherever it sits inside the row. */
    static TextView chipLabel(View chip) {
        if (chip instanceof TextView) return (TextView) chip;
        if (chip instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) chip;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView t = chipLabel(g.getChildAt(i));
                if (t != null) return t;
            }
        }
        return null;
    }

    /** The three-dot menu YouTube puts at the end of the action row. */
    private void moreMenu(final String vid) {
        final String[] items = {"تكرار الفيديو", "قفل الشاشة", "تدوير الشاشة", "صورة داخل صورة",
                "نسخ الرابط", "حفظ في قائمة", "فتح المصدر", "إبلاغ"};
        new android.app.AlertDialog.Builder(this)
            .setItems(items, new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int which) {
                    if (which == 0) {
                        looping = !looping;
                        js("setLoop(" + (looping ? 1 : 0) + ")");
                    } else if (which == 1) {
                        js("lockTouch(1)");
                        android.widget.Toast.makeText(WatchActivity.this, "الشاشة مقفولة — دوس مطوّل لفك القفل", android.widget.Toast.LENGTH_SHORT).show();
                        if (pbRef != null) pbRef.setOnLongClickListener(new View.OnLongClickListener() {
                            public boolean onLongClick(View x) {
                                js("lockTouch(0)");
                                android.widget.Toast.makeText(WatchActivity.this, "اتفك القفل", android.widget.Toast.LENGTH_SHORT).show();
                                return true;
                            }
                        });
                    } else if (which == 2) {
                        setRequestedOrientation(getResources().getConfiguration().orientation
                                == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                                ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                    } else if (which == 3) {
                        if (android.os.Build.VERSION.SDK_INT >= 26) {
                            try {
                                enterPictureInPictureMode();
                            } catch (Exception e) {
                                android.widget.Toast.makeText(WatchActivity.this, "مش متاح على الجهاز ده", android.widget.Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            android.widget.Toast.makeText(WatchActivity.this, "يحتاج أندرويد 8 أو أحدث", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    } else if (which == 4) {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("link", "https://youtu.be/" + vid));
                        android.widget.Toast.makeText(WatchActivity.this, "اتنسخ الرابط", android.widget.Toast.LENGTH_SHORT).show();
                    } else if (which == 5) {
                        saveMenu(vid);
                    } else if (which == 6) {
                        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=" + vid))); } catch (Exception ignored) { }
                    } else {
                        askReport(vid);
                    }
                }
            }).show();
    }

    private View chip(int icon, String label, Runnable onClick) {
        LinearLayout l = Ui.horizontal(this);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        l.setBackground(null);   // YouTube's action row is bare icon + word, no pill
        l.addView(Ui.icon(this, icon, Ui.TEXT, 20));
        l.addView(Ui.spacer(this, 5));
        TextView lab = Ui.text(this, label, 12.5f, Ui.TEXT, true);
        lab.setSingleLine(true);
        l.addView(lab);
        if (onClick != null) {
            l.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { onClick.run(); }
            });
        }
        return l;
    }

    private void loadComments(final String vid, final LinearLayout box, final TextView hdr) {
        renderComments(vid, box, hdr, null);
        Api.comments(vid, new Api.Comments() {
            public void onComments(List<Model.Comment> list, String error) {
                if (error != null || list == null) return;   // silent: the local list stays
                renderComments(vid, box, hdr, list);
            }
        });
    }

    /** Local comments (written in the app) first, then whatever came back from the API. */
    private void renderComments(final String vid, LinearLayout box, TextView hdr, List<Model.Comment> remote) {
        box.removeAllViews();
        lastRemote = remote;
        final java.util.List<String[]> locals = Db.get().commentRows(vid);
        if (commentSort == 1) java.util.Collections.reverse(locals);
        int total = locals.size() + (remote == null ? 0 : remote.size());
        hdr.setText("التعليقات " + total);

        LinearLayout write = Ui.horizontal(this);
        write.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("اكتب تعليقًا");
        input.setHintTextColor(Ui.TEXT2);
        input.setTextColor(Ui.TEXT);
        input.setTypeface(Ui.font(this, false));
        input.setTextSize(12.5f);
        input.setSingleLine(true);
        input.setBackground(Ui.round(Ui.SURFACE, 16, this));
        input.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        write.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        write.addView(Ui.spacer(this, 8));
        TextView send = Ui.text(this, "إرسال", 12.5f, Ui.TEAL, true);
        send.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        send.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String body = input.getText().toString().trim();
                if (body.length() == 0) return;
                String who = Prefs.accountName().length() > 0 ? Prefs.accountName() : "أنت";
                Db.get().addComment(vid, who, body);
                input.setText("");
                renderComments(vid, box, hdr, null);
            }
        });
        write.addView(send);
        box.addView(write);

        if (total == 0) { box.addView(note("مفيش تعليقات على الفيديو ده.")); return; }

        // replies hang under their parent, newest first, one level deep like YouTube
        java.util.Map<String, java.util.List<String[]>> kids = new java.util.LinkedHashMap<String, java.util.List<String[]>>();
        java.util.List<String[]> tops = new java.util.ArrayList<String[]>();
        for (String[] r : locals) {
            String parent = r[4];
            boolean isReply = parent != null && parent.length() > 0;
            if (!isReply) { tops.add(r); continue; }
            java.util.List<String[]> l = kids.get(parent);
            if (l == null) { l = new java.util.ArrayList<String[]>(); kids.put(parent, l); }
            l.add(r);
        }
        for (String[] r : tops) localRow(vid, box, hdr, r, 0, kids);

        if (remote != null) for (final Model.Comment c : remote) {
            LinearLayout outer = Ui.horizontal(this);
            outer.setGravity(Gravity.TOP);
            outer.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            outer.addView(Ui.avatar(this, c.author == null ? "؟" : c.author, 28, 0xFF0E7C7B));
            outer.addView(Ui.spacer(this, 8));
            LinearLayout row = Ui.vertical(this);
            row.setGravity(Gravity.RIGHT);
            outer.addView(row, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(outer);
            TextView who = Ui.text(this, c.author, 12.5f, Ui.GOLD, true);
            who.setGravity(Gravity.RIGHT);
            row.addView(who);
            TextView t = Ui.text(this, android.text.Html.fromHtml(c.text).toString(), 12.5f, Ui.TEXT, false);
            t.setPadding(0, Ui.dp(this, 3), 0, 0);
            t.setGravity(Gravity.RIGHT);
            row.addView(t);
            String when = c.when == null ? "" : c.when;
            if (when.indexOf('T') > 0 || when.indexOf('Z') > 0) {
                long ms = 0L;
                try {
                    java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
                    f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                    ms = f.parse(when.length() >= 19 ? when.substring(0, 19) : when).getTime();
                } catch (Exception ignored) { }
                when = ms > 0 ? Ui.ago(ms) : "";
            }
            if (when.length() > 0) row.addView(Ui.text(this, when, 11, Ui.TEXT2, false));
        }
    }

    /** One local comment (or reply) with a «رد» action and long-press to delete. */
    private void localRow(final String vid, final LinearLayout box, final TextView hdr,
                          final String[] r, final int depth,
                          final java.util.Map<String, java.util.List<String[]>> kids) {
        LinearLayout row = Ui.vertical(this);
        int pad = depth * 22;
        row.setPadding(Ui.dp(this, pad), Ui.dp(this, 7), 0, Ui.dp(this, 7));
        LinearLayout head = Ui.horizontal(this);
        head.setGravity(Gravity.RIGHT);
        head.addView(Ui.avatar(this, r[1], depth == 0 ? 26 : 20, 0xFF0E7C7B));
        head.addView(Ui.spacer(this, 6));
        head.addView(Ui.text(this, r[1], 12.5f, Ui.GOLD, true));
        row.addView(head);
        TextView t = Ui.text(this, android.text.Html.fromHtml(r[2]).toString(), 12.5f, Ui.TEXT, false);
        t.setPadding(Ui.dp(this, 32), Ui.dp(this, 2), 0, 0);
        row.addView(t);
        LinearLayout metaRow = Ui.horizontal(this);
        metaRow.setPadding(Ui.dp(this, 32), Ui.dp(this, 2), 0, 0);
        long at = 0L;
        try { at = Long.parseLong(r[3]); } catch (Exception ignored) { }
        metaRow.addView(Ui.text(this, Ui.ago(at), 11, Ui.TEXT2, false));
        final boolean likedC = Db.get().isCommentLiked(r[0]);
        TextView likeC = Ui.text(this, likedC ? "أعجبني ✓" : "أعجبني", 11.5f, likedC ? Ui.TEAL : Ui.TEXT2, true);
        likeC.setPadding(Ui.dp(this, 12), 0, 0, 0);
        likeC.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                boolean now = Db.get().toggleCommentLike(r[0]);
                ((TextView) v).setText(now ? "أعجبني ✓" : "أعجبني");
                ((TextView) v).setTextColor(now ? Ui.TEAL : Ui.TEXT2);
            }
        });
        metaRow.addView(likeC);
        if (depth == 0) {
            TextView reply = Ui.text(this, "رد", 11.5f, Ui.TEAL, true);
            reply.setPadding(Ui.dp(this, 14), 0, 0, 0);
            reply.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { askReply(vid, box, hdr, r[0], r[1]); }
            });
            metaRow.addView(reply);
        }
        row.addView(metaRow);
        row.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                Db.get().deleteCommentById(r[0]);
                renderComments(vid, box, hdr, null);
                return true;
            }
        });
        box.addView(row);
        java.util.List<String[]> replies = kids.get(r[0]);
        if (replies != null) for (String[] k : replies) localRow(vid, box, hdr, k, depth + 1, kids);
    }

    private String bellLabel(String cid) {
        if (!Db.get().isSub(cid)) return "🔔";
        int lv = Db.get().bell(cid);
        return lv == 0 ? "🔕" : (lv == 1 ? "🔔 شخصي" : "🔔 الكل");
    }

    /** Save to a playlist, YouTube style: pick an existing list or make a new one. */
    private void saveMenu(final String vid) {
        final java.util.List<String[]> lists = Db.get().playlists();
        final java.util.List<String> names = new java.util.ArrayList<String>();
        names.add(Db.get().isSaved(vid) ? "شيل من المكتبة" : "حفظ في المكتبة");
        for (String[] pl : lists) names.add("أضف إلى: " + pl[1]);
        names.add("قائمة جديدة…");
        new android.app.AlertDialog.Builder(this)
            .setTitle("حفظ")
            .setItems(names.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int which) {
                    if (which == 0) {
                        looping = !looping;
                        js("setLoop(" + (looping ? 1 : 0) + ")");
                    } else if (which == 1) {
                        js("lockTouch(1)");
                        android.widget.Toast.makeText(WatchActivity.this, "الشاشة مقفولة — دوس مطوّل لفك القفل", android.widget.Toast.LENGTH_SHORT).show();
                        if (pbRef != null) pbRef.setOnLongClickListener(new View.OnLongClickListener() {
                            public boolean onLongClick(View x) {
                                js("lockTouch(0)");
                                android.widget.Toast.makeText(WatchActivity.this, "اتفك القفل", android.widget.Toast.LENGTH_SHORT).show();
                                return true;
                            }
                        });
                    } else if (which == 2) {
                        setRequestedOrientation(getResources().getConfiguration().orientation
                                == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                                ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
                    } else if (which == 3) {
                        if (android.os.Build.VERSION.SDK_INT >= 26) {
                            try {
                                enterPictureInPictureMode();
                            } catch (Exception e) {
                                android.widget.Toast.makeText(WatchActivity.this, "مش متاح على الجهاز ده", android.widget.Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            android.widget.Toast.makeText(WatchActivity.this, "يحتاج أندرويد 8 أو أحدث", android.widget.Toast.LENGTH_SHORT).show();
                        }
                    } else if (which == 4) {
                        Db.get().toggleSaved(vid);
                        return;
                    }
                    if (which == names.size() - 1) { newPlaylist(vid); return; }
                    Db.get().addToPlaylist(lists.get(which - 1)[0], vid);
                    Toast.makeText(WatchActivity.this, "اتضاف للقائمة", Toast.LENGTH_SHORT).show();
                }
            })
            .show();
    }

    private void newPlaylist(final String vid) {
        final android.widget.EditText in = new android.widget.EditText(this);
        in.setHint("اسم القائمة");
        in.setHintTextColor(Ui.TEXT2);
        in.setTextColor(Ui.TEXT);
        in.setTypeface(Ui.font(this, false));
        in.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        new android.app.AlertDialog.Builder(this)
            .setTitle("قائمة جديدة")
            .setView(in)
            .setPositiveButton("إنشاء", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int w) {
                    String name = in.getText().toString().trim();
                    if (name.length() == 0) return;
                    String pid = Db.get().createPlaylist(name);
                    Db.get().addToPlaylist(pid, vid);
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void askReply(final String vid, final LinearLayout box, final TextView hdr, final String parentId, String toWhom) {
        final android.widget.EditText in = new android.widget.EditText(this);
        in.setHint("رد على " + toWhom);
        in.setHintTextColor(Ui.TEXT2);
        in.setTextColor(Ui.TEXT);
        in.setTypeface(Ui.font(this, false));
        in.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        new android.app.AlertDialog.Builder(this)
            .setTitle("رد")
            .setView(in)
            .setPositiveButton("إرسال", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int w) {
                    String body = in.getText().toString().trim();
                    if (body.length() == 0) return;
                    String who = Prefs.accountName().length() > 0 ? Prefs.accountName() : "أنت";
                    Db.get().addReply(vid, who, body, parentId);
                    renderComments(vid, box, hdr, null);
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private View note(String s) {
        TextView t = Ui.text(this, s, 12, Ui.TEXT2, false);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        t.setBackground(Ui.round(Ui.SURFACE, 10, this));
        return t;
    }

    private static String labelOf(String level) {
        if ("tiny".equals(level)) return "144";
        if ("small".equals(level)) return "240";
        if ("medium".equals(level)) return "360";
        if ("large".equals(level)) return "480";
        if ("hd720".equals(level)) return "720";
        if ("hd1080".equals(level)) return "1080";
        if ("highres".equals(level)) return "1080";
        return "تلقائي";
    }

    private static int rank(String level) {
        String l = labelOf(level);
        if ("144".equals(l)) return 1;
        if ("240".equals(l)) return 2;
        if ("360".equals(l)) return 3;
        if ("480".equals(l)) return 4;
        if ("720".equals(l)) return 5;
        if ("1080".equals(l)) return 6;
        return 0;
    }

    /** Highest available quality at or below the requested one. */
    private String nearestAvailable(String wantLevel) {
        int want = rank(wantLevel);
        String best = null;
        for (String q : available) if (rank(q) <= want && (best == null || rank(q) > rank(best))) best = q;
        if (best == null) for (String q : available) if (best == null || rank(q) < rank(best)) best = q;
        return best;
    }

    private void buildQualityChips() {
        if (qualityRow == null) return;
        qualityRow.removeAllViews();
        String[] labels = {"تلقائي", "144", "240", "360", "480", "720", "1080"};
        String cur = Prefs.quality();
        if (cur == null || cur.length() == 0) cur = "360";
        for (final String lab : labels) {
            boolean on = lab.equals(cur);
            boolean avail = "تلقائي".equals(lab) || available.isEmpty() || available.contains(levelOf(lab));
            TextView t = Ui.text(this, lab, 11.5f, on ? Ui.BG : (avail ? Ui.TEXT : Ui.TEXT2), on);
            t.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
            t.setBackground(on ? Ui.round(Ui.TEXT, 14, this) : Ui.round(Ui.SURFACE2, 14, this));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, Ui.dp(this, 6), 0);
            if (avail) {
                t.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        Prefs.setQuality(lab);
                        if (qualityNote != null) qualityNote.setText("");
                        buildQualityChips();
                        applyQualityLabel(lab);
                    }
                });
            }
            qualityRow.addView(t, lp);
        }
    }
}
