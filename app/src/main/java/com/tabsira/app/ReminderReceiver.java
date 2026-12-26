package com.tabsira.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {

    public static final String CH_PRAYER = "prayer";
    public static final String CH_SALAWAT = "salawat";

    @Override
    public void onReceive(Context c, Intent intent) {
        String kind = intent.getStringExtra("kind");
        String sound = intent.getStringExtra("sound");
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        String chId = "prayer".equals(kind) ? CH_PRAYER : CH_SALAWAT;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(chId,
                    "prayer".equals(kind) ? "مواقيت الصلاة" : "الصلاة على النبي",
                    NotificationManager.IMPORTANCE_HIGH);
            if (sound != null && !sound.isEmpty()) {
                Uri u = Uri.parse("android.resource://" + c.getPackageName() + "/raw/" + sound);
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION).build();
                ch.setSound(u, attrs);
            }
            ch.enableVibration(true);
            nm.createNotificationChannel(ch);
        }

        Intent open = new Intent(c, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(c, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(c, chId)
                : new Notification.Builder(c);
        String title = intent.getStringExtra("title");
        String body = intent.getStringExtra("body");
        if ("salawat".equals(kind)) {
            title = "صلّ على النبي ﷺ";
            body = "اللهم صلّ وسلّم على نبينا محمد";
        }
        b.setSmallIcon(R.mipmap.ic_launcher)
         .setContentTitle(title == null ? "تبصرة" : title)
         .setContentText(body == null ? "" : body)
         .setAutoCancel(true)
         .setContentIntent(pi)
         .setPriority(Notification.PRIORITY_HIGH);
        nm.notify((int) (System.currentTimeMillis() % 100000), b.build());

        if ("salawat".equals(kind)) ReminderScheduler.rescheduleSalawat(c);
    }
}
