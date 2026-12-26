# تبصرة · كود تطبيق أندرويد

تطبيق **تبصرة** على أندرويد: مواقيت الصلاة بالتوقيت المصري، أذكار كاملة بمصادرها، المصحف بالخط العثماني، مكتبة كتب، تسميع، وتذكير الصلاة على النبي ﷺ.

التطبيق واجهته صفحة ويب واحدة (`app/src/main/assets/index.html`) بتشتغل جوه WebView، ومعاها كود جافا أصلي للتذكيرات والتسميع:

| الملف | وظيفته |
| --- | --- |
| `MainActivity.java` | WebView + `WebViewAssetLoader` (يخدم الملفات على أصل https آمن عشان المايك والتخزين المحلي يشتغلوا) |
| `WebAppBridge.java` | جسر JS اسمه `NativeBridge`: `platform()`، `schedulePrayer(json)`، `scheduleSalawat(minutes, sound)`، `cancelAll()` |
| `ReminderScheduler.java` | جدولة التذكيرات بـ`AlarmManager.setExactAndAllowWhileIdle` |
| `ReminderReceiver.java` | بناء قناة الإشعار وعرضه بصوت، وإعادة جدولة تذكير الصلاة على النبي |
| `BootReceiver.java` | إعادة الجدولة بعد إعادة تشغيل الجهاز |
| `SpeechBridge.java` | تعرّف صوت أصلي للتسميع، متسجّل في الويب باسم `NativeSpeech` |

بيانات النسخة الحالية: `versionName 2.0.6` و`versionCode 17`، `minSdk 21` (أندرويد 5.0)، `targetSdk 34`، `compileSdk 34`.

## المطلوب للبناء

- **JDK 17**
- **Android SDK**: Platform 34 و Build-Tools 34.0.0 (من Android Studio أو `sdkmanager`)
- **Gradle 8.7 أو أحدث** (المشروع مش فيه wrapper، فالأسهل تفتحه في Android Studio أو تولّد wrapper مرة واحدة)

## البناء

```bash
git clone https://github.com/tabsira-app/tabsira-android.git
cd tabsira-android

# مرة واحدة بس، لو عندك Gradle مثبّت على الجهاز:
gradle wrapper --gradle-version 8.7

# نسخة للتجربة (موقّعة بمفتاح debug):
./gradlew assembleDebug
# الناتج: app/build/outputs/apk/debug/app-debug.apk

# نسخة release:
./gradlew assembleRelease
# الناتج: app/build/outputs/apk/release/app-release.apk
```

أو افتح مجلد المشروع في Android Studio (Hedgehog أو أحدث) واضغط Run.

## إخراج APK موقّع بمفتاحك

المشروع حاليًا بيوقّع نسخة الـrelease بمفتاح **debug** (`signingConfig signingConfigs.debug`) عشان يطلع APK يتثبت على أي جهاز من غير keystore خاص.

لو عايز مفتاحك الخاص:

1. اعمل keystore مرة واحدة واحفظه في مكان آمن بره المستودع:

```bash
keytool -genkeypair -v -keystore tabsira-release.jks -alias tabsira \
  -keyalg RSA -keysize 2048 -validity 10000
```

2. ضيف `signingConfigs` في `app/build.gradle` وخلّي الـrelease يستخدمه:

```gradle
android {
    signingConfigs {
        release {
            storeFile file("tabsira-release.jks")
            storePassword System.getenv("TABSIRA_STORE_PASSWORD")
            keyAlias "tabsira"
            keyPassword System.getenv("TABSIRA_KEY_PASSWORD")
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
        }
    }
}
```

3. ابنِ ومعاك الباسورد في المتغيرات:

```bash
TABSIRA_STORE_PASSWORD='...' TABSIRA_KEY_PASSWORD='...' ./gradlew assembleRelease
```

4. تأكد من التوقيع:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

## تحذيرات مهمة

- **متضيفش** ملف الـkeystore ولا الباسورد في المستودع. الاتنين متجاهَلين في `.gitignore` خلاص.
- **خلّي بالك من مفتاح التوقيع:** أي تحديث للتطبيق لازم يتوقّع بنفس المفتاح. لو غيّرت المفتاح، التثبيت فوق النسخة القديمة هيفشل برسالة «التطبيق ليس مثبتًا»، ولازم تمسح النسخة القديمة الأول.
- لو مسحت التطبيق وحبّيت تنزّل نسخة موقّعة بمفتاح مختلف، امسحه من كل بروفايلات الجهاز (وكذلك Secure Folder) قبل التثبيت.

## تحديث محتوى التطبيق

استبدل `app/src/main/assets/index.html` بالملف الجديد وبعدها أعد البناء. مفيش حاجة تانية تتغير.

## تفاصيل أكتر

في [`README-BUILD.md`](README-BUILD.md): شرح الجسور، صلاحيات التطبيق، أصوات التذكير، وجسر التسميع.
