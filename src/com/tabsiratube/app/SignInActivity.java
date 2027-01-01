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
import android.widget.Toast;

/**
 * شاشة تسجيل الدخول: بتظهر قبل النشر أو لما المستخدم يطلبها.
 * المشاهدة والتصفح مش محتاجين تسجيل دخول خالص — التسجيل للنشر واللايك والتعليق بس.
 */
public class SignInActivity extends Activity {

    public static final String EXTRA_THEN_PUBLISH = "then_publish";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.applyTheme(this);
        Ui.statusBar(this);

        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);

        LinearLayout bar = Ui.horizontal(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        bar.addView(tap(Ui.icon(this, R.drawable.ic_back, Ui.TEXT, 24), new Runnable() {
            public void run() { finish(); }
        }));
        bar.addView(Ui.spacer(this, 10));
        bar.addView(Ui.text(this, "تسجيل الدخول", 15, Ui.TEXT, true));
        root.addView(bar);

        ScrollView sv = new ScrollView(this);
        LinearLayout body = Ui.vertical(this);
        body.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 24));

        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56));
        alp.gravity = Gravity.CENTER_HORIZONTAL;
        body.addView(Ui.avatar(this, "G", 56, 0xFF0E7C7B), alp);
        TextView h = Ui.text(this, "الدخول بحساب جوجل", 18, Ui.TEXT, true);
        h.setGravity(Gravity.CENTER);
        h.setPadding(0, Ui.dp(this, 14), 0, 0);
        body.addView(h);

        TextView sub = Ui.text(this, "بندوس على الزرار، وأندرويد هو اللي هيطلب السماح بنفسه — دوس «سماح» والتسجيل بيكمّل على طول.",
                12.5f, Ui.TEXT2, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 18));
        body.addView(sub);

        TextView go = Ui.text(this, "الدخول بحساب جوجل", 14, 0xFF0A1622, true);
        go.setGravity(Gravity.CENTER);
        go.setPadding(0, Ui.dp(this, 13), 0, Ui.dp(this, 13));
        go.setBackground(Ui.round(Ui.GOLD, 24, this));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(Ui.dp(this, 340),
                ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.topMargin = Ui.dp(this, 4);
        body.addView(tap(go, new Runnable() {
            public void run() { start(); }
        }), glp);

        TextView why = Ui.text(this, "المشاهدة والتصفح مش محتاجين تسجيل دخول. التسجيل بس عشان تنشر فيديو، "
                + "وتحفظ إعجاباتك واشتراكاتك باسمك.", 11.5f, Ui.TEXT2, false);
        why.setGravity(Gravity.CENTER);
        why.setPadding(0, Ui.dp(this, 16), 0, 0);
        body.addView(why);

        TextView hint = Ui.text(this, "لو جوجل ردّت بخطأ 403 access_denied: الإيميل اللي بتحاول بيه "
                + "مش متسجّل في Test users على شاشة الموافقة (OAuth consent screen) في مشروع جوجل.",
                11f, Ui.TEXT2, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(this, 10), 0, 0);
        body.addView(hint);

        LinearLayout holder = Ui.vertical(this);
        holder.setGravity(Gravity.CENTER_VERTICAL);
        holder.addView(body);
        root.addView(holder, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private static final String SCOPES = "openid email profile"
            + " https://www.googleapis.com/auth/youtube.readonly";

    /**
     * Google sign-in from inside the app: the consent page opens in a browser tab, the user picks any
     * Google account there, and the redirect comes back to the app. Nothing has to be set up on the
     * device beforehand.
     */
    private void start() {
        Prefs.setPendingPublish(getIntent().getBooleanExtra(EXTRA_THEN_PUBLISH, false));
        Auth.signInScoped(this, SCOPES);
        Toast.makeText(this, "اختر حساب جوجل في المتصفح، وبعدها هترجع هنا لوحدك.", Toast.LENGTH_LONG).show();
        finish();
    }

    private LinearLayout.LayoutParams centered() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        return lp;
    }

    private View tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
        return v;
    }
}
