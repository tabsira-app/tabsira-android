# تبصرة — مشروع أندرويد (WebView) جاهز للبناء

## المطلوب في بيئة البناء
- JDK 17
- Android SDK Platform 34 + Build-Tools 34.0.0 (Android Studio أحدث إصدار، أو `sdkmanager`)

## البناء بالأوامر
```bash
cd tabsira-android
# مرة واحدة: توليد الـwrapper (لو gradle مثبت عندك)
gradle wrapper --gradle-version 8.7

./gradlew assembleDebug      # نسخة تجريبية → app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # نسخة release موقّعة بمفتاح debug (للتثبيت المباشر)
```
أو افتح المجلد في Android Studio ثم Run.

## التثبيت
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## ما داخل المشروع
- `app/src/main/assets/index.html` — التطبيق كامل (ملف واحد، ٦ ميجا، بدون أي طلبات خارجية للواجهة).
- `MainActivity.java` — WebView + `WebViewAssetLoader` (يخدم الملفات على أصل https آمن حتى يعمل المايك والتخزين المحلي).
- `WebAppBridge.java` — جسر JS اسمه `NativeBridge` فيه: `platform()`، `schedulePrayer(json)`، `scheduleSalawat(minutes, sound)`، `cancelAll()`.
- `ReminderScheduler.java` — جدولة عبر `AlarmManager.setExactAndAllowWhileIdle` (تعمل والتطبيق مقفول، وتعود بعد إعادة التشغيل عبر `BootReceiver`).
- `ReminderReceiver.java` — يبني قناة الإشعار ويعرضه بصوت، ويعيد جدولة تذكير الصلاة على النبي.
- الصلاحيات: إنترنت، مايك (للتسميع)، إشعارات (أندرويد ١٣+)، منبه دقيق، إعادة التشغيل.

## minSdk / targetSdk
- `minSdk 21` (أندرويد ٥.٠) — الـWebView على أندرويد ٥+ بيتحدّث من Google Play، فالمتصفح الفعلي حديث في الأجهزة العادية.
- `targetSdk 34`.

## تحديث محتوى التطبيق
استبدل `app/src/main/assets/index.html` بالملف الجديد ثم أعد البناء. لا شيء آخر يتغيّر.

## أصوات التذكير
ضع الملفات في `app/src/main/res/raw/` بأسماء لاتينية صغيرة (مثال: `salawat_short.mp3`, `salawat_long.mp3`) ومرّر نفس الاسم من الويب عبر `NativeBridge.scheduleSalawat(minutes, "salawat_short")`.

## ملاحظة
الإشعارات المجدولة أصلية (AlarmManager) — لا تعتمد على `Notification` من الويب داخل WebView لأنه غير مدعوم هناك.

## جسر التسميع (تعرّف صوت أصلي)
`SpeechBridge.java` مسجّل في الويب باسم `NativeSpeech`:
- `NativeSpeech.available()` → هل التعرّف متاح على الجهاز.
- `NativeSpeech.start('ar-SA')` / `NativeSpeech.stop()`.
- النتيجة ترجع للصفحة عبر `window.Tasmee.onNative(text)` والأخطاء عبر `window.Tasmee.onNativeError(msg)`.
وضع «تسميع» في الصفحة بيستخدم الجسر ده تلقائيًا لو موجود، وإلا يرجع لـ Web Speech API.

ملاحظة مهمة: `SpeechRecognizer` بيستخدم خدمة التعرّف على الجهاز (غالبًا Google). لو الجهاز فيه حزمة اللغة العربية أوفلاين بيشتغل بدون نت، وإلا بيطلب نت. مفيش تعرّف عربي أوفلاين مضمون ١٠٠٪ على كل الأجهزة.
