package com.tabsira.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;

/** جدولة التذكيرات عبر AlarmManager (تعمل والتطبيق مقفول). */
public class ReminderScheduler {

    public static final String PREFS = "tabsira";
    public static final String KEY_PRAYER = "prayer_json";
    public static final String KEY_SALAWAT_MIN = "salawat_min";
    public static final String KEY_SALAWAT_SOUND = "salawat_sound";

    private static AlarmManager am(Context c) {
        return (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
    }

    private static void setExact(Context c, long at, PendingIntent pi) {
        AlarmManager m = am(c);
        if (m == null) return;
        if (Build.VERSION.SDK_INT >= 23) {
            m.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } else {
            m.setExact(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    public static void schedulePrayer(Context c, String json) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putString(KEY_PRAYER, json).apply();
        applyPrayer(c, json);
    }

    public static void applyPrayer(Context c, String json) {
        try {
            JSONArray arr = new JSONArray(json);
            long now = System.currentTimeMillis();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                long at = o.optLong("at");
                if (at <= now) continue;
                Intent it = new Intent(c, ReminderReceiver.class);
                it.setAction("prayer." + i);
                it.putExtra("kind", "prayer");
                it.putExtra("title", o.optString("title", "الصلاة"));
                it.putExtra("body", o.optString("body", ""));
                it.putExtra("sound", o.optString("sound", ""));
                PendingIntent pi = PendingIntent.getBroadcast(c, 1000 + i, it,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                setExact(c, at, pi);
            }
        } catch (Exception ignored) { }
    }

    public static void scheduleSalawat(Context c, int minutes, String sound) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putInt(KEY_SALAWAT_MIN, minutes)
                .putString(KEY_SALAWAT_SOUND, sound == null ? "" : sound).apply();
        Intent it = new Intent(c, ReminderReceiver.class);
        it.setAction("salawat");
        it.putExtra("kind", "salawat");
        it.putExtra("sound", sound == null ? "" : sound);
        PendingIntent pi = PendingIntent.getBroadcast(c, 2000, it,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (minutes <= 0) {
            if (am(c) != null) am(c).cancel(pi);
            return;
        }
        setExact(c, System.currentTimeMillis() + minutes * 60000L, pi);
    }

    public static void rescheduleSalawat(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int m = p.getInt(KEY_SALAWAT_MIN, 0);
        if (m > 0) scheduleSalawat(c, m, p.getString(KEY_SALAWAT_SOUND, ""));
    }

    public static void cancelAll(Context c) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().clear().apply();
        Intent it = new Intent(c, ReminderReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(c, 2000, it,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (am(c) != null) am(c).cancel(pi);
    }
}
