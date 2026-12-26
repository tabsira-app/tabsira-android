package com.tabsira.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        SharedPreferences p = c.getSharedPreferences(ReminderScheduler.PREFS, Context.MODE_PRIVATE);
        String json = p.getString(ReminderScheduler.KEY_PRAYER, null);
        if (json != null) ReminderScheduler.applyPrayer(c, json);
        ReminderScheduler.rescheduleSalawat(c);
    }
}
