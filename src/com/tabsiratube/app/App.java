package com.tabsiratube.app;

import android.app.Application;
import android.content.Context;

public class App extends Application {
    private static App self;
    public static Context ctx() { return self; }

    @Override public void onCreate() {
        super.onCreate();
        self = this;
        Prefs.init(this);
        Db.init(this);
        // First install is light no matter what the phone's dark mode is; dark stays a user choice.
        Prefs.ensureDefaultTheme();
    }
}
