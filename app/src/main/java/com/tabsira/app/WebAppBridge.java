package com.tabsira.app;

import android.webkit.JavascriptInterface;

/** الجسر بين صفحة الويب والنسخة الأصلية (أندرويد). */
public class WebAppBridge {

    private final MainActivity activity;

    WebAppBridge(MainActivity activity) { this.activity = activity; }

    @JavascriptInterface
    public String platform() { return "android"; }

    /** json: [{"name":"الفجر","at":1700000000000,"title":"...","body":"..."}] */
    @JavascriptInterface
    public void schedulePrayer(String json) {
        ReminderScheduler.schedulePrayer(activity, json);
    }

    /** تذكير الصلاة على النبي كل عدد دقائق (0 = إيقاف). */
    @JavascriptInterface
    public void scheduleSalawat(int minutes, String sound) {
        ReminderScheduler.scheduleSalawat(activity, minutes, sound);
    }

    @JavascriptInterface
    public void cancelAll() { ReminderScheduler.cancelAll(activity); }
}
