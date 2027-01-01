package com.tabsiratube.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** First launch: one screen, one line, sign in with Google, or skip and just watch. */
public class WelcomeActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Prefs.welcomed()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        Ui.applyTheme(this);
        Ui.statusBar(this);

        LinearLayout root = Ui.vertical(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setBackgroundColor(Ui.BG);
        root.setGravity(Gravity.CENTER);

        TextView mark = Ui.text(this, "▶", 34, 0xFFFFFFFF, true);
        mark.setGravity(Gravity.CENTER);
        mark.setBackground(Ui.round(Ui.TEAL, 26, this));
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(Ui.dp(this, 78), Ui.dp(this, 78));
        mlp.bottomMargin = Ui.dp(this, 18);
        root.addView(mark, mlp);

        TextView title = Ui.text(this, "تبصرة تيوب", 24, Ui.TEXT, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView line = Ui.text(this, "فيديوهات إسلامية من قنوات موثوقة، من غير موسيقى.", 13.5f, Ui.TEXT2, false);
        line.setGravity(Gravity.CENTER);
        line.setPadding(Ui.dp(this, 30), Ui.dp(this, 10), Ui.dp(this, 30), Ui.dp(this, 26));
        root.addView(line);

        TextView login = Ui.text(this, "تسجيل الدخول بجوجل", 14, Ui.BG, true);
        login.setGravity(Gravity.CENTER);
        login.setPadding(Ui.dp(this, 18), Ui.dp(this, 13), Ui.dp(this, 18), Ui.dp(this, 13));
        login.setBackground(Ui.round(Ui.TEXT, 24, this));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                (int) (getResources().getDisplayMetrics().widthPixels * 0.72f), ViewGroup.LayoutParams.WRAP_CONTENT);
        root.addView(login, llp);
        login.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Prefs.setWelcomed(true);
                Auth.signIn(WelcomeActivity.this);
                startActivity(new Intent(WelcomeActivity.this, MainActivity.class));
                finish();
            }
        });

        TextView skip = Ui.text(this, "تخطّي", 12.5f, Ui.TEXT2, true);
        skip.setGravity(Gravity.CENTER);
        skip.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 10));
        root.addView(skip);
        skip.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                Prefs.setWelcomed(true);
                startActivity(new Intent(WelcomeActivity.this, MainActivity.class));
                finish();
            }
        });

        setContentView(root);
    }
}
