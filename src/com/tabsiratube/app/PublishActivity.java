package com.tabsiratube.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Three screens in one: creating the user's channel, uploading a video for review, and the
 * owner's review queue. Everything is stored locally for now; the Supabase side
 * (schema_publishing.sql) is wired later behind Storage.put().
 */
public class PublishActivity extends Activity {
    public static final String EXTRA_MODE = "mode";
    public static final int MODE_CHANNEL = 0, MODE_UPLOAD = 1, MODE_REVIEW = 2;
    /** Open the upload form with the Shorts type already picked. */
    public static final String EXTRA_SHORT = "short";

    private int mode = MODE_CHANNEL;
    private LinearLayout body;

    // upload fields
    private EditText title, desc;
    private TextView fileLine;
    private String pickedPath = "";
    private boolean isShort = false;
    private CheckBox shar3i;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);
        mode = getIntent() == null ? MODE_CHANNEL : getIntent().getIntExtra(EXTRA_MODE, MODE_CHANNEL);

        LinearLayout root = Ui.vertical(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24), new Runnable() {
            public void run() { finish(); }
        }));
        bar.addView(Ui.spacer(this, 10));
        bar.addView(Ui.text(this, titleOf(mode), 15, Ui.TEXT, true));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        body = Ui.vertical(this);
        body.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 18));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        if (mode == MODE_CHANNEL) channelScreen();
        else if (mode == MODE_UPLOAD) uploadScreen();
        else reviewScreen();
    }

    private String titleOf(int m) {
        return m == MODE_CHANNEL ? "أنشئ قناتك" : m == MODE_UPLOAD ? "رفع فيديو" : "لوحة المالك";
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }

    private TextView label(String s) {
        TextView t = Ui.text(this, s, 13.5f, Ui.TEXT, true);
        t.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
        return t;
    }

    private EditText field(String hint, int lines) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(Ui.TEXT2);
        e.setTextColor(Ui.TEXT);
        e.setTypeface(Ui.font(this, false));
        e.setTextSize(13.5f);
        e.setBackground(Ui.stroke(Ui.SURFACE, Ui.LINE, 10, this));
        e.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        if (lines > 1) { e.setSingleLine(false); e.setMinLines(lines); e.setGravity(android.view.Gravity.TOP | android.view.Gravity.RIGHT); }
        else e.setSingleLine(true);
        return e;
    }

    private void head(String name) {
        TextView t = Ui.text(this, name, 13.5f, Ui.TEXT, true);
        t.setPadding(0, Ui.dp(this, 18), 0, Ui.dp(this, 6));
        body.addView(t);
    }

    private TextView button(String s, boolean filled) {
        TextView t = Ui.text(this, s, 13.5f, filled ? Ui.BG : Ui.TEXT, true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(Ui.dp(this, 16), Ui.dp(this, 11), Ui.dp(this, 16), Ui.dp(this, 11));
        t.setBackground(filled ? Ui.round(Ui.TEXT, 22, this) : Ui.stroke(Ui.SURFACE2, Ui.LINE, 22, this));
        return t;
    }

    // ---------------------------------------------------------------- channel
    private void channelScreen() {
        Model.Channel mine = Db.get().myChannel();
        if (mine != null) {
            int bi = Prefs.artIndex(Prefs.channelBanner());
            if (bi >= 0) {
                View banner = new PresetArt.Art(this, bi, true);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 120));
                blp.bottomMargin = Ui.dp(this, 12);
                body.addView(banner, blp);
            }
            body.addView(Ui.text(this, "قناتك", 13.5f, Ui.TEXT2, false));
            LinearLayout row = Ui.horizontal(this);
            row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
            int ai = Prefs.artIndex(Prefs.channelAvatar());
            if (ai >= 0) {
                View pic = new PresetArt.Art(this, ai, false);
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                pic.setBackground(g);
                pic.setClipToOutline(true);
                row.addView(pic, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            } else {
                row.addView(Ui.avatar(this, mine.name, 48, 0xFF0E7C7B));
            }
            LinearLayout col = Ui.vertical(this);
            col.setPadding(0, 0, Ui.dp(this, 12), 0);
            col.addView(Ui.text(this, mine.name, 15, Ui.TEXT, true));
            col.addView(Ui.text(this, mine.handle, 12.5f, Ui.TEXT2, false));
            row.addView(col);
            body.addView(row);
            body.addView(Ui.text(this, "تقدر ترفع فيديو من صفحة «أنت».", 12.5f, Ui.TEXT2, false));
            TextView edit = button("تعديل صورة القناة", false);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.topMargin = Ui.dp(this, 12);
            body.addView(edit, elp);
            edit.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { startActivity(new Intent(PublishActivity.this, PresetPickerActivity.class)); }
            });

            // صفحة القناة كانت بتخلص عند الزرار ده وتسيب باقي الشاشة فاضي:
            // نكملها بآخر الفيديوهات وحالة المراجعة وطريقة الرفع.
            java.util.List<Model.Video> mineVids = Db.get().byChannel(mine.id, 8);
            head("آخر فيديوهاتك");
            if (mineVids.isEmpty()) {
                body.addView(Ui.text(this, "لسه مفيش فيديوهات على القناة.", 12.5f, Ui.TEXT2, false));
            } else {
                for (final Model.Video mv : mineVids) {
                    body.addView(Ui.videoCardCompact(this, mv, new Runnable() {
                        public void run() {
                            Intent w = new Intent(PublishActivity.this, WatchActivity.class);
                            w.putExtra("vid", mv.id);
                            startActivity(w);
                        }
                    }));
                }
            }
            head("المراجعة");
            int pend = Db.get().pendingList("pending").size();
            body.addView(Ui.text(this, pend == 0 ? "مفيش فيديوهات مستنية مراجعة." : pend + " فيديو مستني مراجعة.", 12.5f, Ui.TEXT2, false));
            head("الرفع");
            body.addView(Ui.text(this, "الرفع من صفحة «أنت» ← «رفع فيديو». الفيديو بيتراجع قبل ما ينشر.", 12.5f, Ui.TEXT2, false));
            return;
        }
        body.addView(Ui.text(this, "قناتك هي اللي هتظهر عليها فيديوهاتك في تبصرة تيوب.", 12.5f, Ui.TEXT2, false));
        body.addView(label("اسم القناة"));
        final EditText name = field("مثال: دروس الفقه", 1);
        body.addView(name);
        body.addView(label("الصورة (اختياري)"));
        final LinearLayout avatarRow = Ui.horizontal(this);
        avatarRow.addView(Ui.avatar(this, "؟", 44, 0xFF0E7C7B));
        avatarRow.addView(Ui.spacer(this, 10));
        avatarRow.addView(tap(button("اختيار صورة", false), new Runnable() {
            public void run() { startActivity(new Intent(PublishActivity.this, PresetPickerActivity.class)); }
        }));
        body.addView(avatarRow);

        TextView save = button("إنشاء القناة", true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 20);
        body.addView(save, lp);
        save.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                String n = name.getText().toString().trim();
                if (n.length() < 2) { Toast.makeText(PublishActivity.this, "اكتب اسم القناة.", Toast.LENGTH_SHORT).show(); return; }
                Db.get().saveMyChannel(n, "");
                Toast.makeText(PublishActivity.this, "تم إنشاء القناة.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    // ---------------------------------------------------------------- upload
    private void uploadScreen() {
        if (Db.get().myChannel() == null) {
            body.addView(Ui.text(this, "لازم تعمل قناتك الأول.", 13.5f, Ui.TEXT2, false));
            TextView b = button("أنشئ قناتك", true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 14);
            body.addView(b, lp);
            b.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Intent i = new Intent(PublishActivity.this, PublishActivity.class);
                    i.putExtra(EXTRA_MODE, MODE_CHANNEL);
                    startActivity(i);
                    finish();
                }
            });
            return;
        }

        body.addView(label("الفيديو"));
        fileLine = Ui.text(this, "مافيش فيديو مختار", 12.5f, Ui.TEXT2, false);
        fileLine.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
        fileLine.setBackground(Ui.stroke(Ui.SURFACE, Ui.LINE, 10, this));
        body.addView(fileLine);
        fileLine.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { explainThenPick(); }
        });

        body.addView(label("العنوان"));
        title = field("عنوان الفيديو", 1);
        body.addView(title);

        body.addView(label("الوصف"));
        desc = field("اكتب وصف مختصر", 3);
        body.addView(desc);

        body.addView(label("الصورة المصغرة"));
        TextView thumb = button("اختيار صورة مصغرة", false);
        body.addView(thumb);
        thumb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Toast.makeText(PublishActivity.this, "اختيار الصورة المصغرة هيتوصل بعد ربط التخزين.", Toast.LENGTH_SHORT).show();
            }
        });

        body.addView(label("النوع"));
        LinearLayout types = Ui.horizontal(this);
        final TextView normal = button("فيديو عادي", true);
        final TextView shorts = button("Shorts", false);
        LinearLayout.LayoutParams t1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        t1.setMargins(0, 0, Ui.dp(this, 8), 0);
        types.addView(normal, t1);
        types.addView(shorts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(types);
        normal.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { isShort = false; normal.setBackground(Ui.round(Ui.TEXT, 22, PublishActivity.this)); normal.setTextColor(Ui.BG); shorts.setBackground(Ui.stroke(Ui.SURFACE2, Ui.LINE, 22, PublishActivity.this)); shorts.setTextColor(Ui.TEXT); }
        });
        shorts.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { isShort = true; shorts.setBackground(Ui.round(Ui.TEXT, 22, PublishActivity.this)); shorts.setTextColor(Ui.BG); normal.setBackground(Ui.stroke(Ui.SURFACE2, Ui.LINE, 22, PublishActivity.this)); normal.setTextColor(Ui.TEXT); }
        });
        if (getIntent() != null && getIntent().getBooleanExtra(EXTRA_SHORT, false)) {
            isShort = true;
            shorts.setBackground(Ui.round(Ui.TEXT, 22, PublishActivity.this));
            shorts.setTextColor(Ui.BG);
            normal.setBackground(Ui.stroke(Ui.SURFACE2, Ui.LINE, 22, PublishActivity.this));
            normal.setTextColor(Ui.TEXT);
        }

        body.addView(label("شروط النشر"));
        TextView rules = Ui.text(this,
            "• مفيش موسيقى في الفيديو.\n• مفيش ظهور نساء، وأي ست لازم تكون بحجاب كامل يغطي الوجه.\n• مفيش محتوى مسيء أو مخالف لحدود الشرع.\n• المحتوى يكون في العلم الشرعي النافع.",
            12.5f, Ui.TEXT2, false);
        rules.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        rules.setBackground(Ui.round(Ui.SURFACE, 10, this));
        body.addView(rules);

        shar3i = new CheckBox(this);
        shar3i.setText("أقر إن الفيديو مطابق للشروط اللي فوق");
        shar3i.setTextColor(Ui.TEXT);
        shar3i.setTextSize(12.5f);
        shar3i.setTypeface(Ui.font(this, false));
        shar3i.setButtonTintList(android.content.res.ColorStateList.valueOf(Ui.TEAL));
        shar3i.setPadding(0, Ui.dp(this, 10), 0, 0);
        body.addView(shar3i);

        TextView send = button("نشر الفيديو", true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 16);
        body.addView(send, lp);
        send.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                if (pickedPath.length() == 0) { Toast.makeText(PublishActivity.this, "اختار فيديو من الجهاز الأول.", Toast.LENGTH_SHORT).show(); return; }
                if (title.getText().toString().trim().length() < 3) { Toast.makeText(PublishActivity.this, "اكتب عنوان الفيديو.", Toast.LENGTH_SHORT).show(); return; }
                if (!shar3i.isChecked()) { Toast.makeText(PublishActivity.this, "لازم توافق على شروط النشر.", Toast.LENGTH_SHORT).show(); return; }
                Db.get().addPending(title.getText().toString().trim(), desc.getText().toString().trim(),
                        pickedPath, isShort, Db.get().myChannel().id, Prefs.accountEmail(), Prefs.isOwner());
                Toast.makeText(PublishActivity.this, "تم النشر.", Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    /** Plain Arabic explanation in the app's own style, before the system permission dialog. */
    private void explainThenPick() {
        final android.app.Dialog d = new android.app.Dialog(this);
        LinearLayout box = Ui.vertical(this);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setBackground(Ui.round(Ui.BG, 18, this));
        box.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 14));

        box.addView(Ui.text(this, "الوصول للفيديوهات", 15, Ui.TEXT, true));
        TextView msg = Ui.text(this, "عشان ترفع فيديوهات من جهازك، التطبيق محتاج إذن الوصول للفيديوهات والملفات.", 12.5f, Ui.TEXT2, false);
        msg.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 14));
        box.addView(msg);

        LinearLayout row = Ui.horizontal(this);
        TextView no = button("مش دلوقتي", false);
        TextView ok = button("موافق", true);
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l1.setMargins(0, 0, Ui.dp(this, 8), 0);
        row.addView(no, l1);
        row.addView(ok, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(row);

        no.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { d.dismiss(); } });
        ok.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { d.dismiss(); askPermissionAndPick(); }
        });
        d.setContentView(box);
        d.show();
    }

    private void askPermissionAndPick() {
        String perm = android.os.Build.VERSION.SDK_INT >= 33
                ? "android.permission.READ_MEDIA_VIDEO"
                : android.Manifest.permission.READ_EXTERNAL_STORAGE;
        if (android.os.Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(perm) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{perm}, 21);
        } else {
            openPicker();
        }
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == 21) {
            boolean ok = res.length > 0 && res[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            if (ok) { openPicker(); return; }
            // Refused: say plainly what we need it for and how to turn it back on.
            android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this);
            b.setTitle("محتاجين إذن الملفات");
            b.setMessage("عشان تختار فيديو من جهازك وترفعه، التطبيق محتاج إذن الوصول للفيديوهات. "
                    + "من غير الإذن مش هيقدر يفتح ملفاتك — والمشاهدة شغالة عادي من غيره. "
                    + "تقدر تسمح من إعدادات التطبيق ← الأذونات.");
            b.setPositiveButton("افتح الإعدادات", new android.content.DialogInterface.OnClickListener() {
                public void onClick(android.content.DialogInterface d, int w) {
                    try {
                        Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        i.setData(android.net.Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Exception ignored) { }
                }
            });
            b.setNegativeButton("مش دلوقتي", null);
            b.show();
        }
    }

    private void openPicker() {
        // OPEN_DOCUMENT + persistable grant: a GET_CONTENT uri loses its read permission when the app
        // restarts, and then the uploaded video cannot be played back later.
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("video/*");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(Intent.createChooser(i, "اختر فيديو"), 11); }
        catch (Exception ignored) { }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 11 && res == RESULT_OK && data != null && data.getData() != null) {
            Uri u = data.getData();
            try { getContentResolver().takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) { }
            pickedPath = u.toString();
            if (fileLine != null) { fileLine.setText("الفيديو المختار: " + pickedPath); fileLine.setTextColor(Ui.TEXT); }
        }
    }

    // ---------------------------------------------------------------- review
    private void reviewScreen() {
        if (!Prefs.isOwner()) {
            body.addView(Ui.text(this, "الشاشة دي للمالك بس.", 13.5f, Ui.TEXT2, false));
            return;
        }
        // Reports / violations first.
        java.util.List<String[]> reps = Db.get().reports();
        body.addView(Ui.text(this, "بلاغات/مخالفات", 14.5f, Ui.TEXT, true));
        if (reps.isEmpty()) body.addView(Ui.text(this, "مفيش بلاغات.", 12.5f, Ui.TEXT2, false));
        for (final String[] r : reps) {
            LinearLayout card = Ui.vertical(this);
            card.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            card.setBackground(Ui.round(Ui.SURFACE, 12, this));
            LinearLayout.LayoutParams lp0 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp0.topMargin = Ui.dp(this, 8);
            card.addView(Ui.text(this, "فيديو: " + r[1], 13, Ui.TEXT, true));
            if (r[2] != null && r[2].length() > 0) card.addView(Ui.text(this, r[2], 12, Ui.TEXT2, false));
            TextView del = button("حذف الفيديو", true);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dl.topMargin = Ui.dp(this, 8);
            card.addView(del, dl);
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Db.get().deleteUpload(r[1].startsWith("up:") ? r[1].substring(3) : r[1]);
                    Db.get().clearReport(r[0]);
                    Toast.makeText(PublishActivity.this, "تم الحذف.", Toast.LENGTH_SHORT).show();
                    recreate();
                }
            });
            body.addView(card, lp0);
        }

        // Everything published from the app, with delete + ban.
        body.addView(Ui.text(this, "المحتوى المنشور", 14.5f, Ui.TEXT, true));
        java.util.List<Model.Pending> list = Db.get().pendingList("approved");
        if (list.isEmpty()) body.addView(Ui.text(this, "مفيش فيديوهات منشورة من التطبيق.", 12.5f, Ui.TEXT2, false));
        for (final Model.Pending p : list) {
            LinearLayout card = Ui.vertical(this);
            card.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
            card.setBackground(Ui.round(Ui.SURFACE, 12, this));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(this, 10);
            card.addView(Ui.text(this, p.title, 14, Ui.TEXT, true));
            String who = (p.author == null || p.author.length() == 0) ? p.channelName : p.author;
            card.addView(Ui.text(this, (p.isShort ? "Shorts · " : "فيديو · ") + who, 12, Ui.TEXT2, false));
            LinearLayout acts = Ui.horizontal(this);
            acts.setPadding(0, Ui.dp(this, 10), 0, 0);
            TextView del = button("حذف", true);
            TextView ban = button("حظر المستخدم", false);
            LinearLayout.LayoutParams a1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            a1.setMargins(0, 0, Ui.dp(this, 8), 0);
            acts.addView(del, a1);
            acts.addView(ban, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(acts);
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Db.get().deleteUpload(p.id);
                    Toast.makeText(PublishActivity.this, "تم الحذف.", Toast.LENGTH_SHORT).show();
                    recreate();
                }
            });
            ban.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    Db.get().ban(p.author);
                    Db.get().deleteUpload(p.id);
                    Toast.makeText(PublishActivity.this, "تم حظر المستخدم وحذف فيديوهاته.", Toast.LENGTH_LONG).show();
                    recreate();
                }
            });
            body.addView(card, clp);
        }
    }

    private void askReason(final Model.Pending p) {
        final EditText e = new EditText(this);
        e.setHint("سبب الرفض");
        e.setTextColor(Ui.TEXT);
        e.setHintTextColor(Ui.TEXT2);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        new AlertDialog.Builder(this)
            .setTitle("رفض: " + p.title)
            .setView(e)
            .setPositiveButton("رفض", new DialogInterface.OnClickListener() {
                public void onClick(DialogInterface d, int w) {
                    Db.get().reviewPending(p.id, "rejected", e.getText().toString().trim());
                    Toast.makeText(PublishActivity.this, "تم الرفض.", Toast.LENGTH_SHORT).show();
                    recreate();
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }
}
