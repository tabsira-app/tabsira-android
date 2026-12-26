
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.tabsira.app.** { *; }
-dontwarn android.webkit.**
