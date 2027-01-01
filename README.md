# تبصرة تيوب — TabsiraTube (كود التطبيق)

كود تطبيق أندرويد «تبصرة تيوب» — فيديوهات إسلامية من قنوات متحقق منها.

- الحزمة: `com.tabsiratube.app` · minSdk 21 · targetSdk 34 · compileSdk 35
- الكود: `src/com/tabsiratube/app/` (جافا، من غير Gradle — بناء يدوي)
- الموارد: `res/` · الأصول: `assets/` · المانيفست: `AndroidManifest.xml`
- السيرفر: `server/worker/` (Cloudflare Worker) · قاعدة البيانات: `supabase/` (SQL)
- نسخة الويب: `web/` · الموقع: `site/`
- حالة الشغل والتفاصيل الكاملة: `NOTES.md`

## البناء

```bash
bash build/build.sh
```

بيحتاج JDK فيه `javac`، وAndroid build-tools، و`android.jar` (المسارات في أول السكربت).
البناء بيمشي: `aapt2` → `javac` → `d8` → `zipalign` → `apksigner`.
مفتاح التوقيع (`build/ks.jks`) وباسورده مش في الريبو: السكربت بياخد الباسورد من متغير `KS_PASS`.
