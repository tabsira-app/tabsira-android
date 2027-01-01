# تبصرة تيوب — حالة الشغل (30 ديسمبر 2026)

## الاسم
«تبصرة تيوب» / TabsiraTube — package: com.tabsiratube.app — minSdk 21، targetSdk 34، compileSdk 35.

## اللي اتعمل
- مشروع أندرويد كامل بدون Gradle (بناء يدوي: aapt2 + javac + d8 + zipalign + apksigner).
- شاشات: الرئيسية (كارت فيديو 16:9 + بادج المدة + صورة قناة + عنوان + قناة/مشاهدات/وقت + شرائح أقسام + تمرير لانهائي)،
  شورتس، الاشتراكات، المكتبة (محفوظ + سجل مشاهدة)، بحث (فيديو + قنوات)، صفحة قناة، صفحة مشاهدة (WebView player + أزرار + وصف + تعليقات + مقترحات)، إعدادات.
- بيانات: خلاصات YouTube RSS لقائمة بيضاء (8 قنوات متحققة) + كاش SQLite + كاش صور على الديسك.
- خط عربي مضمّن (Almarai Regular/Bold/Light) في assets/fonts.
- هوية كحلي/فيروزي/ذهبي، RTL.

## البناء
```
bash /workspace/noortube/build/build.sh
```
بيحتاج: JDK (فيه javac) + build-tools + android.jar. المسارات في السكربت:
- BT=/tmp/sdk/bt/android-14  (بيتزود من build-tools_r34-linux.zip)
- AJ=/workspace/sdk/platforms/android-35/android.jar
- JDK: /tmp/jdk (temurin 11)
المخرجات: build/out/tabsiratube-1.0.0.apk (موقّع).

## التوقيع
build/ks.jks — alias tabsiratube — الباسورد مش في الريبو (موجود في keystore-details.txt على درايف). سكربت البناء بيقراه من KS_PASS.
نسخة احتياطية في درايف على حساب 8080: فولدر «تبصرة تيوب — نسخة احتياطية» (الـids متشالة من النسخة العامة).

## الناقص / الخطوة الجاية
1. سكرين شوت: مفيش جهاز/محاكي في البيئة. الخطة: Robolectric 4.12 + GraphicsMode NATIVE (رندر بكسلات حقيقي من نفس الـViews) على JVM. محتاج Maven لتحميل الاعتماديات.
2. مفتاح YouTube Data API v3 على 8080 → عدد مشاهدات + مدة + تعليقات. من غيره: التعليقات رسالة واضحة، والمدة مخفية، وشورتس فاضية.
3. الموقع (GitHub Pages) بنفس تفاصيل موقع تبصرة + نسخة ويب للكمبيوتر.
4. المرحلة التانية: حسابات + قنوات + نشر + طابور مراجعة على Supabase (مصادقة GoTrue REST + PostgREST + Storage)، مع دور owner لأرقام/إيميلات المستخدم.
5. اختبار على تابلت المستخدم (أندرويد 8.1): مشغل WebView، التمرير، الصور.
6. بديل أندرويد 5 لو WebView فشل: زرار «افتح في يوتيوب» (intent) كخطة احتياطية.

## قائمة القنوات المتحققة (RSS شغال)
تبصرة UCSeRAGKRNUtpxhqSl8xeMDw (15 فيديو) | يقين UCRw7u4Uo_C6zyoNSbBnFjmA (فاضي) | تذكرة UCBDPc8JD1Uce8Ltih_vcDOg (فاضي) |
ابن عثيمين UCtF3YygTiodnYSw8vD3UJtQ | ابن باز UCiiJRwQ0MUaQo8ZZuf18pPw | الفوزان UCi7vzSJrU3beV_6Sdgpowng |
البدر UCWSfNmixfPlKg9OCoqghwwg | المختصر في التفسير UCtOsU834bv-MbopdxHBeKZQ
مرفوض: قناة «أذكار الصباح والمساء» (فيها ابتهالات وأذان سلطاني، مش متحقق من خلوها من الموسيقى)، وقناة «قصص الأنبياء» (محتواها خطب د. علي حسيب، مش قصص أنبياء).

## تحديث الجولة الأولى (10:20)
- اتبنى APK موقّع: build/out/tabsiratube-1.0.0.apk (252KB) + نسخة في درايف.
- رندر الشاشات شغال: /tmp/rt (Maven + robolectric 4.11.1 + cfg/com/android/tools/test_config.properties + ShotTest.java).
  أمر التشغيل:
  ```
  AJ=/workspace/sdk/platforms/android-35/android.jar
  CP=$(ls /tmp/rt/libs/*.jar /tmp/rt/aar/*.jar | tr '\n' ':')/workspace/noortube/build/out/classes:/tmp/rt/cfg
  /tmp/jdk/bin/javac -encoding UTF-8 -cp "$CP:$AJ" -d /tmp/rt/out /tmp/rt/src/*.java
  JAVA_HOME=/tmp/jdk /tmp/jdk/bin/java -Xmx700m -cp "$CP:/tmp/rt/out:$AJ" org.junit.runner.JUnitCore ShotTest
  ```
  ملاحظات: لازم android.jar في آخر classpath وقت التشغيل، ولازم AARs تتفك (aar/*.jar). الصور في /tmp/rt/shots.
- اتصلح: قص الحواف السودا من الصور العمودية (Net.cropBars)، أيقونة شورتس (evenOdd)، تطبيع البحث (Ar.norm)، زرار «افتح في يوتيوب»، سكرول بار مخفي، بانر القناة + زر اشترك wrap_content.
- RSS متحقق: تبصرة 15، ابن عثيمين 15، ابن باز 15، الفوزان 15، البدر 15، المختصر 15، يقين 0، تذكرة 0.
- لسه: الوضع الفاتح/الداكن + التبديل، شبكة متجاوبة (1/2/3 كروت حسب العرض)، مراجعة كل أيقونة مقابل يوتيوب، ملفات الموقع + نسخة ويب، مفتاح API.

## تحديث (10:23)
- اتضاف الوضع الفاتح/الداكن: Ui.applyTheme + Prefs.darkTheme (system/light/dark) + اختيار في الإعدادات + Ui.statusBar في كل Activity.
- الصور: /downloads/home.png, home_light.png, search.png, channel.png, watch.png, library.png (رندر Robolectric).
- لسه: شبكة متجاوبة (1/2/3 أعمدة)، مسافة سفلية للشريط السفلي، مراجعة الأيقونات والأحجام، موقع GitHub Pages + نسخة ويب، مفتاح API.

## تحديث (10:25)
- صور مصغرة بجودة عالية: Net.Images.qualityChain (maxresdefault → sddefault → hqdefault → mqdefault، وبيتخطى البلاسهولدر < 480px) + كاش ديسك.
- الشريط السفلي: 10sp، سطر واحد، padding سفلي 11dp، أيقونات 24dp و+ 30dp.
- الاختبار/الرندر: /tmp/rt/src/ShotTest.java بيرندر home, home_light, search, channel, watch, library (يحتاج إعادة بناء Seed من الخلاصات لو اتغيرت القنوات).
- الجاي: (١) سكرين شوت حقيقية من يوتيوب بنفس المقاس/الوضع ومقارنة عنصر بعنصر، (٢) شبكة متجاوبة 1/2/3، (٣) موقع GitHub Pages + نسخة ويب، (٤) مفتاح API، (٥) اختبار على جهاز.

## تحديث (10:28)
- صفحة القناة: غلاف + صورة + «@handle · N فيديو» + اشترك + تابات (الرئيسية/فيديوهات/شورتس/التشغيلات/حول) بخط ذهبي تحت المختار + فلترة شورتس بالمدة.
- APK: 256KB. الصور المحدثة في /downloads.
- لسه: شبكة عمودين للقناة والرئيسية (1/2/3 حسب العرض)، سطر المشتركين ووصف القناة (API)، سكرين شوت يوتيوب للمقارنة، الموقع + النسخة الويب، مفتاح API، اختبار على جهاز.

## تحديث (11:20)
- Ui.ThumbBox: يقيس نفسه 16:9 من العرض الفعلي (أصل مشكلة تراكب العنوان).
- Ui.videoCardCompact + Ui.fillGrid + VideoAdapter(cols) → شبكة 1/2/3 حسب العرض (home) و2/3/4 (channel).
- الخطوط: Almarai Regular/Bold/Light؛ عنوان 14.5 Bold + lineSpacing 1.2، meta 12، أقسام 15.5 ذهبي، تابات 10.
- اختبار الرندر فيه تاني test للتابلت: w800dp-h1280dp → home_tablet, channel_tablet.
- لسه: قص «...» في كارت الشبكة، محرف ﷺ (ناقص في Almarai)، سكرين شوت يوتيوب للمقارنة، الموقع + النسخة الويب، مفتاح API، اختبار على جهاز.

## تحديث (11:23)
- الموقع جاهز: /workspace/noortube/site (index, releases, style.css, assets, download/tabsiratube-1.0.0.apk, README-DEPLOY.md). اتراجع بصريًا بـ Chrome headless (site_top.png, site_mobile.png).
- Chrome موجود في الـworkspace box (google-chrome + wkhtmltoimage) → ينفع نصوّر يوتيوب/الموقع كمرجع حقيقي.
  أمر: google-chrome --headless=new --no-sandbox --disable-gpu --hide-scrollbars --lang=ar --window-size=1080,1920 --virtual-time-budget=10000 --screenshot=out.png URL
- يوتيوب الرئيسية بدون كوكيز بتطلع فاضية؛ صفحة نتائج البحث بتطلع كروت حقيقية (مرجع مفيد).
- زوايا الصور بقت مدوّرة 12dp (ViewOutlineProvider في ThumbBox).
- لسه: عداد تحميلات، نسخة ويب، مفتاح API، محرف ﷺ، اختبار على الجهاز.

## تحديث (11:24)
- مفتاح API: دخلت Cloud Console (config-c، حساب yousseformer.8080) وفعّلت **YouTube Data API v3 في مشروع ufuq-app**.
  مفتاح API نفسه ماعملتوش: زرار Create credentials مش بيفتح قائمة «API key» في المتصفح الآلي. الجلسة اتقفلت واتسجلت نتيجتها.
  الخطوة الجاية: Credentials → Create credentials → API key، أو جرّب config تاني.
- الموقع اتبعت لـmain كـ10 ملفات منفصلة.
- باقي: نسخة الويب للكمبيوتر، عداد التحميلات، قص سطر المعلومات في كارت الشبكة، محرف ﷺ (مش موجود في Almarai — محتاج fallback لخط النظام أو استبدال المحرف)، اختبار على جهاز.

## تحديث (11:27)
- **نسخة الويب للكمبيوتر**: /workspace/noortube/site/web (index.html, app.js, style.css, data.json) — SPA بهاش راوتنج، فاتح/داكن، localStorage للمحفوظ/السجل/الاشتراكات. بتقرأ data.json (snapshot من الخلاصات) لأن RSS مالوش CORS.
- اتراجعت بصريًا في Chrome: الرئيسية/القناة/المشاهدة/البحث/الموبايل. اتصلح: overflow الموبايل، رسالة «مفيش نتائج» الغلط.
- زرار «افتح نسخة الكمبيوتر» اتضاف في site/index.html + عداد تحميلات بيقرأ GitHub Releases API (بيختفي لو مفيش releases).
- كارت الشبكة: سطر المعلومات بقى سطرين من غير قص.
- ﷺ: مرجّح إنه عيب في رندر Robolectric (مفيش fallback fonts) — على الجهاز أندرويد بيجيب البديل من خط النظام. محتاج تأكيد على تابلت المستخدم.
- توليد data.json: نفس سكربت python اللي في NOTES أعلاه (RSS للقنوات الثمانية).

## مفتاح YouTube Data API (30 ديسمبر)
- المشروع القديم `ufuq-app` **مش متاح** لحساب youssefer.8080 (You need additional access — resourcemanager.projects.get missing)، فمينفعش يتعمل عليه مفتاح.
- اتعمل مشروع جديد: الاسم `tabsiratube`، الـproject ID `local-pointer-519309-h2`، تحت نفس الحساب.
- YouTube Data API v3 **مفعّل** فيه، والمفتاح `tabsiratube-rss` مقصور على الـAPI ده بس (API restriction = YouTube Data API v3).
- المفتاح محفوظ في الكود: `Prefs.DEFAULT_KEY` (src/.../Prefs.java) — يعني مدمج في الـAPK وشغال من أول تشغيل، والشاشة بتاعة الإعدادات تقدر تغيّره.
- اتأكد إنه شغال بنداء حقيقي: videos.list رجّع duration PT3M34S.
- الحصة: 10,000 وحدة/يوم؛ كل videos.list = وحدة واحدة.

## شيب الأقسام (11:36)
- الأقسام اللي ملهاش قنوات (تلاوة/قصص الأنبياء/أذكار) بقت مخفية: `Db.countInCategory(cat)` + تخطيها في `MainActivity.chips()`. «الكل» دايمًا ظاهر.
- قبل أول مزامنة كل العدادات صفر → بيظهر شيب «الكل» بس، وبعد المزامنة بتظهر الباقي.
- لسه محتاجين قنوات موثّقة للـ٣ أقسام دي.

## جولة «طبق يوتيوب بالظبط» (11:40–11:46)
من ٩ سكرين شوت حقيقية من تابلت المستخدم:
1. التاب السفلي: الصفحة الرئيسية | Shorts | + | الاشتراكات | أنت (أفاتار).
2. الشيب: حبوب مالية، المختار أسود، وأول تصنيف «كل المحتوى» (كان «الكل» — لازم CATEGORIES[0] = CAT_ALL مش حرفي).
3. شارة المدة سودة صريحة.
4. صفحة المشاهدة: سطر المعلومات بدون اسم القناة، التعليقات الحقيقية شغالة بالـAPI، «فيديوهات مقترحة» شبكة 1/2/3.
5. صفحة القناة: رأس يوتيوب (أفاتار يمين + اسم/@هاندل/عدد الفيديوهات + زرار اشتراك شمال) + شيب ترتيب الأحدث/الرائجة/الأقدم.

## 2026-12-30 11:52 — nav plus icon
- `res/drawable/ic_plus.xml`: was a filled circle+plus; now a bare plus glyph (path M11,5h2v6h6v2h-6v6h-2v-6H5v-2h6z) to match YouTube's bottom-bar create button (screenshot 1). Size in nav = 26dp, others 24dp.
- Rebuilt + rendered: 2/2 tests OK. APK copied to /downloads + site/download.

## 2026-12-30 12:00 — themes + install fix + «أنت» page
### Themes (Ui.applyTheme)
- Dark = YouTube dark: BG #0F0F0F, SURFACE #212121, SURFACE2 #272727, TEXT #F1F1F1, TEXT2 #AAAAAA, LINE #303030. (Was navy #0A1622 — brand navy now only in logo/icon/gold accents.)
- Light = YouTube light: BG #FFFFFF, SURFACE/SURFACE2 #F2F2F2, TEXT #0F0F0F, TEXT2 #606060, LINE #E5E5E5.
- Bottom nav background = Ui.BG (was Ui.SURFACE) so it is white in light mode like YouTube.

### «أنت» page (MainActivity.library)
- Header: avatar 44dp + «تبصرة تيوب» + «@tabsiratube».
- History and Saved are now horizontal carousels (`carousel(list, cardW)`), card width = 62% of screen, using Ui.videoCardCompact.
- Section titles white 16sp bold with a «›» chevron (uses \u2039 so bidi mirrors it to a right-pointing chevron).

### Install fix (1.0.1)
- AndroidManifest: versionCode 2, versionName 1.0.1.
- build.sh: apksigner now `--v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled false`, output `tabsiratube-1.0.1.apk`.
- Verified: v1 true, v2 true, v3 false; package com.tabsiratube.app; sdk 21 / target 34; single universal APK, no native libs, no testOnly; zipalign OK.
- Size 260355, SHA-256 dc21f7a6eb62970aa7fb0a3488ce7e06b7ae0500443fc575ee767cbc262ec528.
- site/index.html + site/releases.html now link download/tabsiratube-1.0.1.apk; old 1.0.0 removed from site/download.
- Note for the user: an older install signed with a different key (ks.jks is regenerated if the build dir is reset) would give "App not installed"; uninstall first.

### Render harness
- ShotTest `all()` must call `Prefs.setThemeMode("dark")` at the start (it used "system", and Robolectric defaults to light), and set it back to dark after the home_light shot. shot() prints `BG=` + mode for verification.

## 2026-12-30 12:08 — corrections after user feedback
- **Dark theme reverted to Tabsira navy** (user rejected YouTube-black): BG #0A1622, SURFACE #10222F, SURFACE2 #16293A, TEXT #EAF1F6, TEXT2 #9AAAB8, LINE #1E3547, GOLD #D9B15C. Light stays YouTube white (#FFFFFF / #0F0F0F / #F2F2F2).
- Bottom nav bg: `Prefs.darkTheme(this) ? Ui.SURFACE : Ui.BG` (navy panel in dark, white in light).
- Nav label stays «الصفحة الرئيسية» (user retracted the «الرئيسية» request). Labels are Gravity.CENTER; label sizes 8.5sp for index 0 and 9.5sp for the rest; letterSpacing -0.01; **item weights {1.28, 1, 0.82, 1.06, 0.84}** so nothing clips at the screen edges (verified on the tablet render).
- `res/drawable/ic_chevron.xml` (chevron_left path) replaces the text chevron in `sectionTitle`; «أنت» page section titles now read «السجل» / «محفوظ للمشاهدة لاحقًا» with the icon (counts removed — YouTube shows none, and the parens rendered badly in RTL).
- Site: index.html «الإصدار 1.0.1» + 260 كيلوبايت; releases.html entry 1.0.1.
- **Still to do:** Shorts shelf (needs real shorts from the whitelisted channels via API), channel page element-by-element vs screenshot 4 (incl. ⋮ on cards, 2-col grid on tablet), and a side-by-side image for the parent.

## 2026-12-30 12:51 — bulk content, shorts shelf, settings, donate/share, Quran assets
- **Api.bulkFetch(pages)**: pulls `pages`x50 uploads per channel from the Data API uploads playlist (`UU`+cid[2:]) and upserts; then `enrichMissing(600)` fills duration+views via videos.list. Feed.refresh calls bulkFetch(4) first (≈200/channel) and falls back to RSS when the API is off.
- **Db**: `missingMeta(limit)` (dur 0/null), `shorts(limit)` (dur>0 AND dur<=65, newest first).
- **Ui**: `VertBox` (9:16 thumb) + `shortCard` (9:16 + duration badge + 2-line title + views).
- **MainActivity.shortsShelf()**: YouTube-style Shorts row added as a ListView header on the home feed (red ic_shorts_on + «Shorts», cards at 40% screen width). Returns null when there are no real shorts, so no empty shelf.
- **Grid**: phone is now 2 columns (>=900dp 3, else 2).
- **Top bar**: avatar+name on the right, then bell, search, **settings gear** on the left (YouTube Arabic layout). `ic_settings.xml` added.
- **Nav icons**: filled/outline variants — ic_home/ic_home_o, ic_shorts/ic_shorts_o, ic_subs/ic_subs_o, thicker ic_plus. `navIcons[]` swapped on tab change.
- **Nav labels**: equal weights 1f, nav padding 12dp each side, label MATCH_PARENT + Gravity.CENTER, 8sp for «الصفحة الرئيسية», 9sp others, single line.
- **Avatar/text spacing**: all avatar+text rows now pad on the RIGHT of the text column (RTL): ChannelActivity 14dp, MainActivity library 14dp / subs rows 12dp, Ui.videoCard 9dp / compact 12dp, WatchActivity 12dp.
- **Prefs.themeMode() default = "light"** (was "system").
- **SettingsActivity**: API key masked (`••••••`+last4, save only when changed), donate section (Vodafone Cash +201120671108 with copy-to-clipboard, number forced LTR), share app (ACTION_SEND with https://tabsira-app.github.io/tabsiratube/), clear-cache.
- **Quran assets**: /workspace/noortube/assets/data/{quran.json,tafsir.json,tafsir-muyassar.json} copied from the parent (1.4MB/2.5MB/2.6MB). Structure: quran.chapters[114]{id,name,pages,count,place}, quran.pages[604][{k:"s:y",t:uthmani}], tafsir{"s:y": text} 6236 entries.
- **Still needed for the Mushaf**: the UthmanicHafs font file (it is base64 woff2 inside تبصرة's web/index.html; Android needs ttf/otf — fontTools 4.65 is available in the workspace box to convert).
- **Supabase**: cloud browser (config-c) reached supabase.com/dashboard/org but /dashboard/projects navigation timed out twice; lease reported failed and released. No project created.
- Render harness now also shoots `settings.png` (light) and seeds 5 short videos (dur 22-50s) so the Shorts shelf renders.

## 2026-12-30 12:52 — Quran font
- Downloaded `assets/fonts/amiriquran.ttf` (Amiri Quran Regular, 1446 glyphs, valid TTF) as a working Uthmani-style Quran font for Android.
- The KFGQPC Uthmanic HAFS URL tried (`raw.githubusercontent.com/quran/quran.com-images/.../UthmanicHafs1Ver18.ttf`) 404s — still waiting on the exact font from تبصرة (`web/index.html` @font-face base64 woff2); fontTools 4.65 in the workspace can convert woff2 -> ttf once we have it.
- The three Quran JSONs sit in `assets/data/` and WILL be packaged by aapt2 (`-A assets`) on the next build (adds ~6.6MB raw). Wire the reader before shipping that build.

## 2026-12-30 12:53 — Mushaf v1 shipped
- Font: `assets/fonts/uthmanichafs.ttf` (KFGQPC HAFS Uthmanic, sent by the parent, 236,788 bytes) — the exact تبصرة font. amiriquran.ttf kept as a spare.
- `MushafActivity`: reads `data/quran.json` (604 pages) via assets, renders one page per ListView item, one TextView per ayah with the Hafs typeface (21sp, lineSpacing 1.35), long-press an ayah -> tafsir PopupWindow dock (ayah key + التفسير الميسر + source + close) reading `data/tafsir.json`.
- Entry: book icon in the home top bar (`ic_book.xml`) -> MushafActivity. Manifest entry added.
- APK grew to 1,891,515 bytes (assets now bundled).
- **TODO for the Mushaf**: ayah-number ornaments, surah headers + basmala, prefetch the next 3 pages, and a jump-to-surah/page control.
- Render harness shoots `mushaf.png`; Robolectric resolves the app assets, so the render shows real Quran text.

## 2026-12-30 13:56 — own view counter (Supabase) + mushaf polish
- **Views.java**: Supabase project `drdjsxuvhdquvldqdrbe` (same as تبصرة's counter). RPCs: POST /rest/v1/rpc/increment_video_view {"p_video_id":id} -> number; POST /rest/v1/rpc/video_views {} -> [{video_id,view_count}]. anon key embedded in Views.ANON (public client key, never put it in chat/screenshots). Verified live: increment returned 1 then 2, video_views listed the row.
- **Db**: version 3, table `views(vid TEXT PRIMARY KEY, n INTEGER)`, `setViews`, `viewsOf` (-1 = no row).
- **WatchActivity**: player now uses the YouTube IFrame API (enablejsapi via iframe_api script) with a JS bridge `Android.onPlaying()/onPaused()`; a 5s Handler timer counts once per session (Views.counted set), cancelled on pause. Meta line = «N مشاهدة · M على يوتيوب · قبل …».
- **Ui**: all card meta lines use `Views.label(id)` (our counter; «0 مشاهدة» when no row).
- **MainActivity**: `Views.sync()` on start pulls every count into the local cache.
- **MushafActivity**: surah banner + basmala (skipped for 1 and 9), ayah numbers as `\u06DD` + Arabic-Indic digits (U+FD3E/FD3F are missing from the KFGQPC subset, so the ornate parens fell back to plain parens — 06DD is the right marker), `ar(long)` helper.
- Test side effect: video NMbVKSTVqks has view_count=2 in Supabase from the live API test.

## 2026-12-30 13:59 — bulk fetch proven + surah index
- Added a harness test `ShotTest.bulk()` that calls the app's own `Api.bulkFetch(1)` on a live network: **286 videos in 6.7s**, durations and view counts filled, 100 videos with dur<=65 (shorts). Proves the bulk path end to end (console shows ????? only because of stdout encoding).
- `SurahIndexActivity`: 114 surahs (number, name, مكية/مدنية, ayah count, first page) -> opens MushafActivity at that page. Reached from a «السور» chip in the Mushaf bar. Manifest entry added.
- APK: 1,891,515 bytes, versionCode 2 / 1.0.1, v1+v2 signed, same cert.

## 2026-12-30 14:02 — Google Sign-In: Cloud side done
- Google Auth Platform configured in project `tabsiratube` (local-pointer-519309-h2), account yousseformer.8080@gmail.com:
  app name «تبصرة تيوب», support email yousseformer.8080@gmail.com, audience External (Testing), contact email set, data policy accepted.
- OAuth client created (type Android): **390211256664-11u0pnugncd93gjkoc1ulsomuc9ds4bp.apps.googleusercontent.com**, package `com.tabsiratube.app`, SHA-1 `25a7487f2438bb4e11733204de05c5746be33f66`. Public client — no secret.
- Open questions for the user: does the tablet have Google Play Services (decides SDK vs browser OAuth flow), and whether to add the four youssefer.* emails as test users (Testing mode caps at 100).
- Likes plan once signed in: Supabase table `likes(user_ref, video_id)` unique per user.

## 2026-12-30 — Quality selector + rotating feed (1.0.3, versionCode 4)
- WatchActivity: quality chip row (تلقائي/144/240/360/480/720/1080) under the title/meta, RTL row,
  selected chip = white bg + dark text. `PlayerBridge.qualities()` fires from the IFrame JS API,
  `applyQuality(n)` calls `setPlaybackQualityRange`; labels come from `getAvailableQualityLevels()`.
  Chips are built once at creation (`buildQualityChips()` after the note view) so they render even
  before the player reports levels; unavailable levels are hidden when the API does report them.
- Default quality = 360 (`Prefs.quality()` default "360"); the choice persists per user.
- Rotating feed start on launch: `Prefs.feedRotation()` index advances each cold start so the home
  feed does not always begin with the same videos; dedupe by videoId is applied before rotation.
- Version bumped 1.0.2 -> 1.0.3 (versionCode 4). Build OK, 3 render tests OK.
  APK 1,895,611 bytes, v1+v2 signed, cert SHA-1 25a7487f... same key as before.
  SHA-256 1c005a76e54555b7873379538d76d2b453b87310aebfb24a6de4f99d7be2cdb2.

## 2026-12-30 — Google Sign-In (browser OAuth + PKCE), in 1.0.3
- `Auth.java`: authorization-code flow with PKCE (S256), run in the system browser via ACTION_VIEW.
  Android OAuth client, redirect `com.googleusercontent.apps.390211256664-11u0pnugncd93gjkoc1ulsomuc9ds4bp:/oauth2redirect`,
  no client secret. Verifier/state kept in Prefs; token exchange POSTs to oauth2.googleapis.com/token on a worker
  thread; id_token payload decoded (Base64 URL-safe) for sub/email/name/picture.
- Manifest: VIEW/BROWSABLE intent-filter for that scheme on MainActivity; `onNewIntent` + `onCreate` both call
  `handleAuthRedirect` -> `Auth.finish` -> toast + `show(4)`.
- «أنت» page top row: signed out = card «تسجيل الدخول بجوجل / عشان الإعجابات تتحفظ باسمك»; signed in = avatar +
  name + email + «خروج».
- NOT TESTED end to end: the browser round trip needs a real device. Render only proves the signed-out row draws.
- APK rebuilt (1,899,707 bytes) with this code; versionCode 4 / 1.0.3, v1+v2 signed, same key.

## 2026-12-30 — video index scaffolding (not applied yet)
- `supabase/schema_videos.sql`: `videos` table (video_id pk, channel, title, description, published_at,
  duration_s, thumb, view_count, fetched_at, meta_at), indexes incl. pg_trgm GIN on title/description for
  Arabic search, RLS read policy, `videos_since()` RPC.
- `ingest/ingest.py`: two-pass YouTube ingest (playlistItems for ids/titles, videos.list only for rows with
  meta_at null), 50 per call, upsert to Supabase with the service key. Env: YT_KEY, SB_URL, SB_SERVICE_KEY.
- Neither is applied: no SQL run, no service key yet. Needs a Supabase project decision + service key.

## 2026-12-30 — Arabic multi-word search
- `Db.search`: every word in the query must match (normalised title, raw description, or normalised channel name);
  title hits sort first, then newest. Uses `Ar.norm` (tashkeel, أ/إ/آ→ا, ة→ه, ى→ي, ال prefix, ابن→بن).
- Verified by render: query «ابن باز» returns the channel row + 3 videos, all matching.
- APK rebuilt with this change; same version 1.0.3 / versionCode 4.

## 2026-12-30 — publishing schema drafted (not applied)
- `supabase/schema_publishing.sql`: profiles (Google sub, is_owner), user_channels (one per user),
  uploads (title/desc/thumb/video_url/is_short/status pending|approved|rejected/reject_reason/reviewed_*),
  `is_owner_email()` with the four yousseformer.* addresses, `register_profile()` upsert that sets is_owner,
  `approved_uploads()`. RLS: public read of approved uploads; writes via service role until per-user tokens exist.
- Open decision for the user: where uploaded video files are stored/streamed (Supabase Storage vs Cloudflare R2
  vs upload-to-YouTube-then-link). Asked in the 14:34 report; nothing built until answered.

## 2026-12-30 — publishing v1 (immediate publish) + ingest script final
- Publishing is immediate: `Db.addPending(..., author, owner)` sets status `approved` and inserts a
  `videos` row with id `up:<id>`; cid `admin` for owner accounts (pinned «من الإدارة» on home for
  everyone), `mine` for normal users (normal feed/shorts/search).
- `PublishActivity` modes: create channel / upload (file picker, title, desc, thumb, Shorts toggle,
  four shar'i rules + acknowledgment checkbox) / owner panel (reports section with delete, published
  content with delete + ban).
- Owner = the four yousseformer.* emails (`Prefs.isOwner()`), mirrored in `is_owner_email()` SQL.
- APK 1.0.4 (versionCode 5), 1,907,899 bytes, v1+v2, sha256 a77dd212...; site updated.
- NOT done: playback of uploaded files (WatchActivity still uses the YouTube embed), Supabase Storage
  upload, thumbnails for uploaded videos.
- `ingest/ingest.py` finalised: env-only credentials, key format guard, 3-failure circuit breaker,
  per-channel resume in `ingest/state.json`, budget split 9000 ids + 900 meta + 100 reserve,
  `--plan` and `--dry-run`. Verified with the tabsira-ingest key: 3 units -> 150 videos; resume test
  run1 50 -> run2 100 with the token advancing. Supabase write path still untested (table pending).

## 2026-12-30 — new Supabase publishable key + ingest workflow
- Views.ANON replaced with `sb_publishable_JJ3N-2KDbIIDHHnxi2RLzA_LfXgyY72` (old JWT anon key was rejected 401).
- Verified with that key: `increment_video_view` works (returned 3), `videos` table readable (200, empty).
- BLOCKED: reading counts. `video_views` table exists but anon has no SELECT (42501); the `video_views()` RPC is gone.
  Fix needed: `grant select on public.video_views to anon;` or recreate the RPC.
- `.github/workflows/ingest.yml`: workflow_dispatch (id_units/meta_units inputs) + daily cron 08:10 UTC,
  secrets YT_INGEST_KEY / SUPABASE_URL / SUPABASE_SERVICE_KEY / SUPABASE_ANON_KEY, prints unique count via
  Content-Range, uploads ingest/state.json as an artifact.
- No git repo in this workspace (`/workspace/noortube` has no .git, no remote) -> nothing committed/pushed.
- APK 1.0.6 (versionCode 7), 1,907,899 bytes, sha256 b83d9134...

## 2026-12-30 — light default, silent failures, catalogue reads, quota ledger
- `Prefs.ensureDefaultTheme()` called from `App.onCreate`: a fresh install writes theme=light, so a
  phone in dark mode still starts light. Dark stays a settings choice. Verified by a clean-prefs render
  (`home_default.png`, BG #FFFFFF).
- No user-visible error text: removed the "بعض القنوات مانزلتش" toast, the sign-in failure toast, and the
  "no file picker" toast. Success confirmations stay.
- No YouTube trace in UI strings (only code comments and API URLs remain).
- `Remote.java`: the app pulls the newest catalogue rows from Supabase `videos` first (public read with the
  publishable key), and only falls back to the YouTube API/RSS when that returns nothing. This is the path
  that scales to millions; untested end to end because the table is still empty.
- `ingest/expand.py`: catalogue expansion with its own quota cap. `ingest/quota.json` is a per-UTC-day unit
  ledger (YouTube exposes no remaining quota); ingest and expand both read it and cap themselves.
- Catalogue: 1,374 channels / 1,498,300 available videos.
- APK 1.0.7 (versionCode 8) shipped to the user; the Remote/catalogue change is built locally but not shipped.

## 2026-12-30 16:15 — 1.0.8: app reads the server catalogue
- `Remote.pull()` pages the Supabase catalogue (newest first, 200 per request, offset kept in Prefs), and
  `Feed.refresh` uses it first; the YouTube API/RSS path is only the silent fallback.
- `Remote.search()` does an `ilike` title search on the catalogue, merged with local results (token-guarded).
- `videos.chname` column added (DB v6) so a channel name from the server survives into the card and watch page.
- Verified by a real render: a clean install pulled 600 server rows and drew them (`server_home.png`).
- APK 1.0.8, versionCode 9, 1,911,995 bytes.

## 2026-12-30 16:38 — welcome screen, media permission, likes, comments
- `WelcomeActivity` is now the launcher: mark, name, one line, «تسجيل الدخول بجوجل», small «تخطّي».
  `Prefs.welcomed()` gates it; the OAuth redirect still lands on MainActivity.
- Media permission: styled in-app dialog before the system prompt (`READ_MEDIA_VIDEO` on 33+,
  `READ_EXTERNAL_STORAGE` <=32). A refusal is silent; watching still works.
- Likes: `Db.likes` + toggle/isLiked/likeCount; the watch chip persists one like per device account.
  Harness check: toggle=true, persisted=true, untoggle=false.
- Comments: `Db.comments` + add/localComments/deleteComment; the watch page writes comments locally,
  shows them first, then appends API comments; long-press deletes. No error text anywhere.
- Player watchdog: if the embed never reports playback, reload once, then show the poster frame
  instead of a black box. Real device playback still unverified.
- QA harness `qaFlow` failed once (after the like assertions); cause not yet diagnosed - do not claim
  the 10-video/tab-switch stability test as passing.
- Download feature: blocked on a product decision. YouTube-hosted videos have no downloadable file
  (embed only). Only in-app uploads have a real file.

## 2026-12-30 16:51 — downloads (in-app uploads only), source badge, chip fix
- `Db.downloads` table + add/isDownloaded/downloadPath/delete/downloads(). Watch page copies the upload
  file into `getFilesDir()/downloads/` on a worker thread, shows the percentage on the chip, then
  «محذوف»; tapping again deletes. The player prefers the downloaded copy.
- «التحميلات» section in the library page lists downloads with size and duration; tap plays offline.
- `videos.src` column ('our' | 'ext'); cards show «أصلي» in teal for in-app uploads, watch page shows
  «أصلي · مرفوع داخل التطبيق» or «من قناة خارجية».
- BUG FIXED: `chip()` installed an empty click listener, so save/share/report/download never fired.
- Action chips now live in a HorizontalScrollView so none fall off-screen.
- Untested: the actual file copy needs a real device file; the render only proves the UI states.

## 2026-12-30 17:49 — channel art (drawn), related grid, install diagnosis
- `PresetArt`: 12 profile designs + 6 banners drawn with Canvas (star, mihrab, الله, hex tiling, kufic
  square, محمد, dome, crescent, ﷺ rosette, rays, interlaced squares, wavy medallion). No faces, women,
  animals or crosses. `PresetPickerActivity` grid + save; chosen art shows on the channel screen.
  The JPEG presets in assets/presets are no longer used (kept for now, remove later).
- Watch page related videos: 2 columns on phones, 3 at >=900dp (same rule as the home grid).
- Comment times: ISO strings from the API are converted to relative Arabic time.
- INSTALL FAILURE ROOT CAUSE: the site returns 404 for download/tabsiratube-1.0.8.apk and 1.0.9.apk
  (9,379-byte error page), while 1.0.6/1.0.7 return 200 with matching hashes. APK itself is fine:
  package com.tabsiratube.app, versionCode 10, minSdk 21, targetSdk 34, cert SHA-1 25a7487f..., not testOnly.
- Catalogue: link-farm filter (mp3/سلسلة صوتية/روابط مباشرة/انظر الروابط) removed 3 channels; a wider
  keyword pass over-removed real scholars (خالد الفليج, الطريفي) and was reverted - they are back.
  Catalogue now 1,378 channels / 1,471,124 videos.

## 18:05 — channel-art v4 (geometric only) + theme proof + save-button fix
- presets4: all 12 profiles + 6 banners geometric, no Arabic lettering (Canvas Arabic renders mirrored in harness → removed entirely rather than shipped wrong).
- Parent asked: is white bg a preview or real? Real: app default is LIGHT per user instruction; dark is a settings choice.
- Bug found while rendering dark: "حفظ" button in PresetPickerActivity was Ui.TEXT bg on white → invisible in light. Now Ui.GOLD bg + dark text.
- Bumped 1.0.9/code10 → **1.1.0/code11** (APK bytes changed; don't reuse a shipped versionCode). APK at build/out/tabsiratube-1.1.0.apk (3,301,926 B), cert SHA-1 25a7487f... unchanged.
- Renders: /downloads/presets_light.png, /downloads/presets_dark.png.

## 21:49 — ROOT CAUSE of "التطبيق ليس مثبت" (all builds 1.0.0–1.0.9 broken)
- build.sh did `zip -q app.apk dex/classes.dex` from $OUT → entry landed at **dex/classes.dex**, never at root.
- Android 8.1 dexopts at install; missing root classes.dex → INSTALL failure "App not installed".
- Fix: `zip -q -j app.apk dex/classes.dex`. Verified entry `classes.dex` at root, magic dex\n035, 175 classes, MainActivity present.
- **1.1.1 / versionCode 12** built: 3,301,922 B, sha256 91aff39c8dc0087a6178fe38e0b5fa0e46f0d36a4fff4b3e878c77178377f60a, v1+v2 true, v3/v4 false, no native libs, minSdk 21, target 34.
- Cert unchanged across 1.0.0/1.0.3/1.0.6/1.0.7/1.0.9/1.1.1: SHA-1 25a7487f2438bb4e11733204de05c5746be33f66.
- Site: 1.0.9 now 200 at /tabsiratube/download/ (hash matches), main button → GitHub release asset, also 200. 1.1.1 not yet uploaded.
- Copied to /downloads/tabsiratube-1.1.1.apk; sent to parent as attachment.

## 21:50 — fix made permanent + guard
- build.sh: `VER=1.1.1` variable at top (bump with AndroidManifest versionCode/versionName); `zip -q -j app.apk dex/classes.dex`; post-sign guard fails the build if root `classes.dex` missing or nested under `dex/`. Rebuild printed "GUARD OK: root classes.dex present".
- Rebuilds are NOT byte-reproducible (zip timestamps): rebuild gave sha256 81b0b98f…, while the file sent to the parent is 91aff39c… → **always publish the exact sent file**.
- site/download/tabsiratube-1.1.1.apk = the sent bytes (91aff39c…). Local site/index.html is stale (says 1.0.1) vs live (1.0.9) → do NOT overwrite pages locally; publisher edits live copies.
- Handed parent: user-facing install note + publisher instructions (Pages path + release tag tube-v1.1.1 + href/version/size edits).

## 31 Dec 05:55–06:13 — autonomous session (deadline 11:45)
- Parent relayed full autonomy until noon; publish-to-site blocked: **no GitHub credentials / GitHub integration unavailable** (all github.* tools unavailable). Reported; parent will forward APKs to the publisher.
- 1.1.2 (code 13): **player box was never added to the watch page** — video area did not exist since 1.0.0. Fixed. Added YouTube-style controls: seek bar + times, play/pause (tap or button), ±10s, speed cycle 1/1.25/1.5/2/0.75, quality menu (⚙) replacing the chip row, fullscreen toggle, autoplay «التالي» card (6s). sha256 46a85a17…a115659.
- 1.1.3 (code 14): dislike with count (mutually exclusive with like), comment replies (parent column, indented, long-press delete), notification bell 3-state, save-to-playlist dialog (playlists + playlist_items tables, DB v10), removed duplicate like pill. sha256 6ec829f3…d5e5e5.
- Gotcha: Db.onCreate created comments without `parent` → fresh DB crashed the watch page (test failures=1). Fixed by adding parent to the CREATE TABLE as well as onUpgrade.
- Build stays 3,306,018 bytes across versions (assets dominate); verify by sha256 + dex size, not total size.

## 31 Dec 12:00–12:19 — autonomous session 2 (deadline 3pm)
- Wake schedule created (25 min cadence) so runs chain: wakeschedule-01MB5RQHG1AW0S6B9B955CMV49.
- 1.1.4 (code 15): ShortsActivity — full-screen vertical player, swipe up/down, tap to pause, action rail (like/dislike/comments/share), channel+subscribe+title, counter LTR, loop. sha e1e752a3…4fd4ee7.
- 1.1.5 (code 16): home «شوف تاني» shelf (history), «مقترح لك» header, pull-to-refresh on feed list; infinite scroll already existed. sha 47149218…352ec10.
- 1.1.6 (code 17): thumbnail fix — Net.Images chain hq→mq→sd→max→default and min width 480→100 (root cause of black tiles); Ui.thumbFallback draws channel name + play glyph on app-coloured tile in videoCard, videoCardCompact, shortCard; proof render thumb_fallback.png. sha 7fefd8bd…d06fb30.
- Next: search filters/suggestions/history, then channel tabs.

## 12:19–12:31 — search + channel tabs
- 1.1.7 (code 18): search filters (relevance/newest/most viewed/shortest), as-you-type suggestions (channels + titles), search history with clear, DB v11 search_history table; history now renders on open (was only on text change). Also made build.sh abort on javac errors (was silently building from stale classes). sha 2d4a6556…e0fc9e4d.
- 1.1.8 (code 19): channel «حول» tab now real (description, handle, category, video count, subscribers from API with live update), bell (3-state) beside subscribe on the channel header. sha a346945b…ae546381.
- Renders: search_results2.png, search_history2.png, channel_about2.png.
- Remaining for parity: settings extras (video quality default already, font size, clear history), notifications page, watch later/playlists page in library, playback verification on a real device, qaFlow test failure still undiagnosed.

## 12:31–12:38 — settings + playlists
- 1.1.9 (code 20): settings — real version from PackageManager, default video quality chips, font size (Prefs.fontScale applied in Ui.text), clear watch history, clear search history. sha 77ba6293…162159ca.
- 1.2.0 (code 21): PlaylistActivity + «قوايم التشغيل» section in library with counts; tapping opens the playlist grid. sha TBD.
- build.sh now aborts on javac errors (needed `|| true` after javac or set -e killed the script silently).

## 12:38–12:46
- 1.2.1 (code 22): NotificationsActivity from subscribed channels, fresh items in teal, bell wired; Prefs.notifySeen. sha dca336ef…a43672.
- qaFlow now PASSES (failures=0): like toggle+persist, untoggle, comments persist, 10 screens opened, 12 tabs switched, no crash. Earlier failure was the duplicate like pill / comment parent column.
- 1.2.2 (code 23): watch page description collapse with «المزيد/أقل», comments sort chips (الأحدث/الأقدم) rebuilding from lastRemote.

## 12:46–12:58
- 1.2.3 (code 24): HistoryActivity full watch history with thumbnails + مسح الكل; «الكل» in library. sha 1971d1a4…bbb46b1.
- 1.2.4 (code 25): «فتح في يوتيوب» chip + in-channel search (Ar.norm filter). sha dc7ecb77…048037.
- Parent rejected 1.2.4: chip clipped + the word «يوتيوب» must not appear in UI. 
- 1.2.5 (code 26): renamed to «فتح المصدر», actions split into two fixed rows (no clipping; first attempt crashed with "child already has a parent" because children were re-parented while iterating — fixed by collecting then removeAllViews), search chips now in a HorizontalScrollView. sha 21806305…ce4859.

## 2026-12-31 13:29 — 1.3.1 tablet home (sent)
- 1.3.0/code31: YouTube-style chips everywhere (Ui.chipBg/chipText: 8dp radius, 1dp outline idle,
  solid ink when selected) on home categories, search filters, channel sort, comment sort;
  Shorts card radius 10→12dp; «شوف تاني» shelf removed from home (order = Shorts row → long grid).
- 1.3.1/code32: Shorts shelf cards fixed at 150dp wide (were 40% of screen → ~570dp tall on an
  800dp tablet); grid columns 3 at ≥700dp, 4 at ≥1000dp. APK 3,322,402 B,
  sha256 a8c272b0ecc342eff40654e310c59c00a27e353d48ad283258fbb3929bfebbe9, root classes.dex, v1+v2,
  cert SHA-1 25a7487f… (unchanged).
- Render harness rebuilt: /tmp/rt/run.sh (compiles /tmp/rt/src/*.java against build/out/classes +
  ~/.m2 jars + /tmp/rt/aar/* + android-35 jar, then `java … One <test>`). The android-all-instrumented
  jars were copied into /tmp/rt/aar/ (robolectric.offline needs them there); /tmp/rt/aar/* on the
  classpath is what supplies androidx.test InstrumentationRegistry. New test `tabletHome` renders
  ONLY the 800dp home into shots/t_home3.png in ~110s; `tabletBig` (home+search+watch) exceeds the
  120s bash limit, so run one screen per test from now on.
- Sent to parent: APK 1.3.1 + t_home3.png as the HOME screen report, with three gaps listed plainly:
  bottom-nav labels clip at tablet width («أن» instead of «أنت»), some Shorts thumbs show black side
  bars (need center-crop like YouTube), grid titles touch the right screen edge.
- NEXT (after any reply): fix those three, then the player screen at 800dp.

## 2026-12-31 13:36 — 1.3.2 / 1.3.3 / 1.3.4 (home fixes)
- 1.3.2/code33 sha 89f2c0ae…: bottom-bar labels 10sp, no ellipsize, more padding (labels were clipped
  to «أن»/«الرئيسي…» at 800dp); grid side padding 14dp+4dp per card (titles touched the edge);
  shorts cards moved to a 9:16 VertBox (new VertBox(ctx, ratio) ctor) + portrait poster
  i.ytimg.com/vi/<id>/oar2.jpg (Feed.thumbShorts) with hq/mq/sd fallback in Net.Images.qualityChain.
  Render t_home4.png: nav + grid fixed, shorts still had baked black bands top/bottom.
- 1.3.3/code34 sha facb3336…: cropBars now trims all four edges (dark band scan per edge), so the
  portrait shorts poster fills the card. Render t_home5.png confirms the bars are gone, failures=0.
- 1.3.4/code35 sha 71098d8a…: if the first feed page is thinner than 4 rows (thin category), the page is
  topped up from the all-category feed so the grid never leaves the bottom of the screen empty.
  NOT rendered yet at the time of writing.
- Parent added a 4th home defect: big empty area under the grid → must keep filling / infinite scroll.
- Parent also raised (not yet assigned, waiting on يوسف): a filter that drops any video whose thumbnail
  or video shows people. Prepared-not-activated only after يوسف replies; accuracy caveat reported
  (no vision model offline → tags/description/channel blocklist, or an on-device detector needing net).
- NEXT: render 1.3.4 home at 800dp, then qaFlow on the current build, then the player screen.

## 2026-12-31 13:43 — 1.3.5 / 1.3.6 (shorts out of the grid, autoplay on open)
- 1.3.5/code36 sha 43da68c0…: Db.feedLong() excludes dur>0 && dur<=60, used by the home grid
  (first page, top-up, and the infinite-scroll page) so shorts appear only in the Shorts row.
- 1.3.6/code37 sha 43c9581b…: WatchActivity autoplay defaults to true (was false) and calls
  playVideo() in onReady; setMediaPlaybackRequiresUserGesture(false) was already set. openVideo()
  passes only "vid", so tapping any card opens the player and asks it to start immediately.
- Verified: render t_home6.png at 800dp (grid has no sub-60s videos, grid fills the screen),
  qaFlow failures=0 (like toggle/persist/untoggle, comments persist across reopen, 10 videos opened,
  12 tabs switched, no crash). Actual playback CANNOT be verified in the Robolectric harness (stub
  WebView) — reported to the parent as unverified, with the muted-start fallback if YouTube blocks it.
- Noted to parent: feed orders by published DESC so one channel can repeat cards; offered channel mixing.
- NEXT: player screen at 800dp, then the rest of the screens one at a time.

## 2026-12-31 13:53 — 1.3.7 / 1.3.8 (channel mix, empty-grid regression)
- 1.3.7/code38 sha 22fdb56e…: Db.mixChannels() runs over feedLong results so the grid never shows the
  same channel twice in a row (parent asked for YouTube-style mixing).
- REGRESSION I introduced and caught in the render: 1.3.7 came up with an EMPTY grid. Cause was not the
  mixing — the random feed start offset could exceed the number of videos, so the page returned nothing.
- 1.3.8/code39 sha 0411c356…: startAt bounded to max(1, count - 12*cols) and the thin-page top-up now
  reads from offset 0. Render t_home8.png: grid full, mixing visible (115 / 527 / 113 in row 1).
- Watch screen rendered at 800dp for the first time (t_watch_v137.png, test `tabletWatch`). Reported the
  parity gaps seen: control-bar order and the clipped «١×» speed label, action chips as grey pills
  (YouTube uses bare icon+text), comments with no avatar circles and the handle on the left, related
  videos as a 2-col grid (YouTube uses a list), and the black player area (stub WebView in the harness).
- Asked the parent which of those يوسف wants first; waiting on that relay before reshaping the player.

## 2026-12-31 14:00 — 1.3.9 / 1.4.0 (watch screen parity, the parent's four items)
- 1.3.9/code40 sha f6801878…: control row laid out LTR (play left, ↺10 ↻10, spacer, 1x, ⚙, ⛶ right) with
  a Latin speed label so «1x» is not clipped; action chips lost the grey pill (bare icon + word);
  remote comments got the avatar circle + stacked name/body; related videos became a list
  (40% width 16:9 thumb on the right, text beside it) instead of a 2-column grid.
- 1.4.0/code41 sha 261ae63d…: right-alignment inside the comment and related columns (Gravity.RIGHT),
  which the 1.3.9 render showed left-aligned.
- Branding audit for يوسف's 13:58 rule: no visible «يوتيوب»/«YouTube» literal anywhere in src/ or res/ —
  the only occurrences are code comments and the YouTube IFrame API hook name onYouTubeIframeAPIReady.
- Parent relayed يوسف's full 13-item YouTube feature spec as the official scope, one screen at a time,
  with a final list of the impossible items (live, Premium, Music, purchases) instead of empty shells.
- Watch-screen gap list reported: volume, captions, cinema mode, rotate, PiP, hashtags, three-dot menu,
  and a download that is only verified as a button (real file download untested on a device).
- NEXT: finish the watch gaps in spec order, then comments, channel, search, library, settings screens.

## 2026-12-31 14:10 — watch player extras + YouTube reference capture
- 1.4.1/code42 sha 323e31cb…: mute (🔊/🔇 → pl.mute/unMute) and CC (pl.loadModule captions, Arabic track)
  in the control row; ⋮ «المزيد» chip in the action row; hashtags from the description as teal chips.
- 1.4.2/code43 sha f028d112…: chapters parsed from description timestamps (chips that seekTo), ⋮ menu
  now: تكرار / قفل الشاشة (long-press to unlock) / تدوير / صورة داخل صورة / نسخ الرابط / حفظ / فتح
  المصدر / إبلاغ; manifest has supportsPictureInPicture + resizeableActivity on WatchActivity.
  Render t_watch_v142.png shows chapters + hashtags; failures=0.
- Parent relayed يوسف's two big feature specs (13 items + 10 items incl. Studio/analytics) and said:
  implement what is possible, skip the impossible silently, no empty shells; produce a final list of
  the impossible ones with reasons. OAuth is needed for real Studio/analytics (yt-analytics.readonly);
  the Data API key alone gives only public numbers.
- Started capturing real youtube.com references with the cloud browser (config-h, lease
  L-7uhjfebrmw54so3iz2c2vjbedktjvdft, expires 14:07Z). Saved so far in /downloads/yt_ref/:
  01_home, 02_subs, 03_search, 04_watch, 05_channel, 06_you, 07_shorts, 08_chan_videos, 09_settings.
  Both batches sent to the parent. Account shows a "Premium Lite payment declined" banner (his own account).
- Observed from the references to apply next: search filters are now chips + a Filters button; channel
  videos tab has الأحدث/الأكثر رواجًا/الأقدم chips; You page = account card + History shelf + Library chips;
  Shorts screen has no bottom bar, a right rail (like/comment/save/share/remix/avatar); settings is a
  left-nav of 8 sections.

## 2026-12-31 14:14 — 1.4.3 search filters per the live reference
- 1.4.3/code44 sha 1926408e…: search bar now carries YouTube's current type chips الكل / Shorts / فيديوهات
  plus a «الفلاتر ⚙» button (new searchFilters() dialog: sort relevance/newest/most viewed, length any /
  under 4 min / over 20 min), with searchType/searchLen applied to the result list. searchField field added
  so a chip or filter re-runs the current query.
- Render search_v143.png (phone size 804x1429, not 800dp yet) — chips row, القنوات section, الفيديوهات (18).
- NEXT: search at 800dp, settings with YouTube's 8-section left nav, You page (account card + History shelf
  + Library chips), create/upload screen, then the final "impossible" list with reasons.

## 2026-12-31 14:17 — source backup + keystore password out of build.sh
- build/build.sh no longer contains the keystore password: it requires the KS_PASS env var
  (`: "${KS_PASS:?...}"` right after set -e) for both keytool and apksigner. Rebuilt 1.4.3 with
  `KS_PASS=... bash build/build.sh` → GUARD OK, so the change is verified.
- Source zip sent to the parent: /downloads/tabsiratube-src.zip (5.2MB, 150 files: all 29 Java files,
  res/, assets/, manifest, build/build.sh, supabase SQL, web/, NOTES.md). Excluded on purpose:
  build/ks.jks, build/out/, site/download/*.apk (kept the zip under the 20MB attachment limit).
- Drive backup in «تبصرة تيوب — نسخة احتياطية»: keystore-details.txt and ks.jks (الـids متشالة من النسخة العامة).
  The password is in that file only - never in chat, the repo or the APK.
- Cloud browser lease L-7uhjfebrmw54so3iz2c2vjbedktjvdft kept alive for more YouTube reference captures;
  release it once the capture pass is done.

## 2026-12-31 14:17 — search filters reference captured
- Live YouTube "Search filters" panel captured (yt_ref/10_search_filters.png): five columns — TYPE
  (Videos/Shorts/Channels/Playlists/Movies), DURATION (<3m / 3-20m / >20m), UPLOAD DATE (today/week/month/year),
  FEATURES (Live/4K/HD/Subtitles-CC/CC-license/360/VR180/3D/HDR/Location/Purchased), PRIORITIZE (Relevance/Popularity).
- Plan for the app: rebuild the filters dialog as those five groups in that order, drop what cannot apply
  (Purchased, 3D/VR180/360/HDR have no content), keep the rest filtering the result list for real.

## 2026-12-31 14:34 — search filters, settings sections, You page
- 1.4.4/code45 sha 162d2ed9…: searchFilters() rebuilt as YouTube's panel — النوع (الكل/فيديوهات/Shorts/قنوات/
  قوائم تشغيل) · المدة (<3m / 3-20m / >20m) · تاريخ الرفع (today/week/month/year) · الترتيب (relevance/
  newest/most viewed), applied in fillSearchResults (searchType, searchLen, searchDate, searchSort);
  channels section hidden unless the type allows channels.
- 1.4.5/code46 sha 5fab1dc4…: chips row was hidden on a fresh install (showSearchHistory hid it when the
  history was empty) — now forced VISIBLE whenever results are shown. Render at 800dp confirms chips.
- 1.4.6/code47 sha 14024ed4…: SettingsActivity rewritten as YouTube's settings list → 5 sub-pages
  (الحساب / التشغيل والأداء / الخصوصية / التطبيقات المتصلة / الإعدادات المتقدمة), back arrow returns to the
  list, no empty sections (time management and billing dropped on purpose).
- 1.4.7/code48 sha 66adde6e…: You page header = account (name, @handle, عرض القناة) + Library chips
  (الأحدث/المحمّل/قوائم التشغيل/المعجب بها/المشاهدة لاحقًا) that swap one shelf at a time via buildLibTab();
  Db.likedList() added.
- 1.4.8/code49 sha b7d09397…: shelf card width capped at 230dp (was 62% of an 800dp screen = 496dp).
- Final "impossible" list sent to the parent (live creation, Premium, Music, Playables, purchases,
  Earn/Copyright, Studio/analytics without OAuth, Transcript/Clips, downloading YouTube videos, podcasts/courses).
- Render harness: new tests tabletSearch, tabletSettings, tabletLibrary (all 800x1280).

## 14:42 — 1.5.1 (code 52) sent
- Watch screen: 5s self-check bar «الفيديو مش بيشتغل — افتحه في المصدر» + «فتح المصدر»; hidden on playing.
- onPlayerError stores code·vid·time in Prefs.lastPlayError; Settings→Advanced shows «آخر خطأ تشغيل» + copy button.
- You page tail: «مقترح لك» shelf after «محفوظ للمشاهدة لاحقًا» (fillTail in MainActivity).
- Render: /downloads/t_watch_v151.png (bar visible), failures=0. sha 7a9bc3ea…, sent with APK.
- New harness test: watchFail (idles looper 6s).
- Owed: render You page with «مقترح لك»; render Settings→Advanced; OAuth consent screen for Studio.

## 14:44 — next up: OAuth consent for Studio/analytics
- Auth.java already does full PKCE sign-in (client 390211256664-…, redirect com.googleusercontent.apps.390211256664-…:/oauth2redirect), scope currently "openid email profile".
- Needs: signInAnalytics() adding https://www.googleapis.com/auth/yt-analytics.readonly (and youtube.readonly for channel data), a Studio screen with «ربط حساب الاستوديو» that يوسف taps on his tablet, and a render.
- Also owed: Settings→Advanced render showing «آخر خطأ تشغيل».
- Reference screenshots for parity: /downloads/yt_ref/01..10.

## 15:03 — 1.5.5 (code 56) built
- New StudioActivity (استوديو تبصرة تيوب): entry row in the You page under «رفع فيديو».
  Pre-consent page: gold CTA «ربط حساب الاستوديو» → Auth.signInAnalytics (PKCE, scopes yt-analytics.readonly + youtube.readonly), bullets, preview cards, notes, current account.
  Post-consent: channel name + cards (views 28d, watch minutes, subs gained, video count, total subs) from youtubeanalytics v2 + youtube data v3, «تحديث» and «فصل الحساب».
- Auth: signInScoped() added, finish() now stores granted scope string in Prefs.scopes; Prefs.analyticsConnected().
- Settings→Advanced: «آخر خطأ تشغيل» + hint + copy button (hint is faint TEXT2 on white, not clipped).
- Renders: /downloads/t_studio_v155.png, /downloads/t_settings_adv_v155.png (both 800x1280, failures=0). New tests: studio, settingsAdv.
- UNVERIFIED: real consent round-trip and real analytics numbers (need يوسف to tap on his tablet).

## 15:10 — publish screens rendered
- 1.5.6 (code 57) sha 3a8d4f6c…: channel-exists page now has آخر فيديوهاتك / المراجعة / الرفع (was empty below the edit button).
- Renders: /downloads/t_publish_v156.png, /downloads/t_upload_v156.png (both failures=0). New tests: publish, upload.
- Upload screen verified visually: fields + type toggle + sharia rules + publish button. File picking/upload not testable in harness.
- Still owed: fill the empty bottom on publish pages if the parent asks; channel tabs; notifications.

## 15:29 — channel + notifications screens
- 1.5.7 (58) sha 85ff2bec…: channel page plural fix (فيديو واحد / فيديوهان / 3-10 فيديوهات / 11+ فيديو). Render t_channel_v157.
- 1.5.9 (60) sha 4d33936c…: notifications empty state (bell + «مفيش إشعارات جديدة» + 12 suggested channels with working «اشترك») and the subscriptions feed path. Render t_notifs_v159.
- 1.6.0 (61) sha 902e5eb0…: layout-only tweak on the feed row; render identical to 1.5.9 (same md5) so no new APK was sent. Next APK should be >= 1.6.1.
- New harness tests: channelTabs (Seed.ROWS[0][1]), notifs, notifsSub.

## 15:38 — channel tabs
- 1.6.1 (62) sha 50df2e10…: tab indicator now updates from any path (paintTabs + tabsRow field). Render t_channel_about_v161.
- 1.6.3 (64) sha afa46069…: «التشغيلات» tab lists Db.playlists() rows (opens PlaylistActivity) or a proper empty state. Render t_channel_plays_v163.
- ChannelActivity needed `import android.content.Intent;` after adding playlist rows.
- New harness tests: channelAbout800, channelPlays.
- Still unrendered: playlists-populated state; شورتس tab with data.

## 15:54 — channel shorts tab, Quran screens, Shorts player
- 1.6.4 (65) sha b25dfe0f…: channel «شورتس» tab now 9:16 portrait tiles (4/row) via Ui.shortCard; sort chips only on فيديوهات. Render t_channel_shorts_v164.
- Renders only (same APK): t_surah_v164 (فهرس السور, 114 rows), t_mushaf_v164 (Uthmani text + ayah ornaments + page markers).
- 1.6.6 (67) sha 2dadc533…: ShortsActivity poster behind the player + centered 9:16 panel on tablets. Render t_shorts_v166.
- Open polish: action rail on shorts sits at the screen edge, not inside the panel; poster is a scaled thumbnail until playback.
- New harness tests: channelShorts, surahIndex, mushaf, shorts.

## 16:09 — 1.6.9 (versionCode 70) sent
- HistoryActivity row: explicit full-width row params, thumb 160x90dp, meta line (views · ago).
- Render /downloads/t_history_v169.png 800x1280, failures=0. Row spans full width; text right-aligned (RTL normal); page looks empty only because harness history has 1 video.
- sha256 ab9f0ccfebfd832ee9b9379d35256ddda879f2d306da89a0cc31844cd679e8ad
- Open: real playback on device unverified (needs يوسف's tablet + error code from Settings→Advanced).

## 16:30 — 1.7.0 / 1.7.1 / 1.7.2 / 1.7.3 sent
- 1.7.0 (71): watch page order fixed to YouTube: title -> views/date -> channel row (avatar, name, اشترك, bell) -> action chips -> description -> comments -> suggested. Render t_watch_v170.
- Library 800dp verified (t_library_v170), home 800dp verified (t_home_800).
- 1.7.1 (72): feed card now has the channel-name line between title and views/date (YouTube parity). Render t_home_v171.
- 1.7.2 (73): shorts poster quality: maxresdefault -> sd -> hq -> mq, 9:16 centre crop, no stretch, min width 320. Render t_shorts_v172 (sharp).
- 1.7.3 (74): per يوسف — never crop 16:9 to 9:16. Chain = oardefault -> oar2 -> oar3 -> maxresdefault -> sd -> hq -> mq. Vertical poster shown whole; landscape fallback shown FIT_CENTER with black bars. curl-verified oardefault/oar2/oar3 = 200, 1080x1920. Render t_shorts_v173 shows the LETTERBOX fallback (portrait not used in harness) — cause under investigation (harness heap decoding 1080x1920 vs request failure).
- QUEUED (parent requests, in order): (1) shorts rail to the RIGHT, bigger, sizes measured from a real YouTube Shorts screenshot; (2) shorts panel width/vertical margins from same reference; (3) YouTube-style thumbnails everywhere (16:9 rounded corners, duration badge, watched progress bar, shorts = vertical oar); (4) network performance (disk+memory image/list cache, paging, retry with backoff, no UI blocking, player prebuffer/adaptive quality, prefetch) + measured slow-network numbers; (5) playback verification (embed 200 per video, WebView settings audit, headless Chromium screenshot); (6) consistent polish pass over finished screens.

## 16:37 — 1.7.4 / 1.7.5 shorts rail + panel
- YouTube reference (real, Arabic, cloud browser): action rail buttons 48x48, pitch 78px, NO text labels under icons (numbers only), rail on the LEFT of the video in Arabic RTL web. Screenshot /downloads/cloud-browser-20261231-143105.png.
- 1.7.4 (75): rail moved to the RIGHT (يوسف's explicit ask, differs from YouTube Arabic web), icons 26->32, count 11->13, new ic_comment drawable, text labels removed.
- 1.7.5 (76): shorts panel = 85% of screen height, centred (612x1088 at 800x1280); the video/poster layer now uses the same box (was still full width). Renders t_shorts_v174 / t_shorts_v175.
- OPEN: exact tablet panel size needs a YouTube-app screenshot from يوسف's tablet (asked parent). Also oardefault portrait poster still not used in the harness (fallback letterbox shown); cause still unknown.
- QUEUE (new, from parent): Google sign-in inside the app with automatic Android permission prompts; owner accounts (8080/1010/6060/8181 + phone) own their channels and their videos show to all users; owner dashboard (delete/curate content in-app); owner exempt from any future paid feature; YouTube-style thumbnails everywhere; network performance work; playback verification in real Chromium.

## 16:46 — playback verification report (no APK shipped)
- 165 videos across 13 whitelisted channels: oEmbed 200 for all 165 → embedding allowed by every owner. /embed/<id> returns 200.
- WebView: JS ✓, DOM storage ✓, mediaPlaybackRequiresUserGesture(false) ✓, hardwareAccelerated=true ✓, INTERNET ✓, minSdk 21 / target 34. Both players use loadDataWithBaseURL("https://www.youtube.com") → Referer present.
- YouTube now rejects embeds without a Referer (Error 153). Reproduced in headless Chrome (file:// page → 153). Screenshot /downloads/embed_check.png.
- Real Chromium test with the app's own method (iframe inside a youtube.com-origin page): no 153, but YouTube returned "video unavailable, error 152-4" for every video → datacenter-IP block, not an app or per-video issue. Real playback still unproven; needs يوسف's tablet. Screenshot /downloads/cloud-browser-20261231-144541.png.
- Device fallback if playback fails: 5s self-check bar + error code stored in Settings → Advanced → «آخر خطأ تشغيل».

## 17:08 — 1.7.6 (code 78) sent: playback fallbacks + WebView info + thumbnails + AccountManager sign-in
- Watch: 5s no-play -> auto reload with modern Chrome UA (retryWithModernUa); 12s -> fallback bar with 3 gold buttons: «شغّله هنا تاني» / «شغّله في كروم» (Chrome package intent) / «افتح في يوتيوب». Render t_watch_fail_v176.
- Settings -> Advanced: shows WebView UA/Chrome version + «حدّث مكوّن النظام» (Play Store com.google.android.webview) + last play error. Render t_settings_adv_v176.
- Thumbnails: videoCardCompact was requesting Feed.thumbShorts (oardefault) for normal 16:9 cards -> empty boxes. Now Feed.thumb. Added red watched-progress line (Db.watch_pos filled from PlayerBridge.tick every 5s). Render t_home_v176.
- OAuth 400 diagnosis (reproduced with curl): request is well-formed (PKCE/state/response_type); Google rejects browser-flow for an Android-type client. Not SHA-1/redirect. Fix shipped: AccountManager sign-in (GET_ACCOUNTS runtime permission + system consent) -> userinfo. Needs device test.
- STILL UNVERIFIED: real playback (YouTube blocks this datacenter IP: embed error 152-4 in real Chromium).
- NEXT: + button -> sign-in -> Android permission prompt -> upload flow (parent request), then network performance, owner dashboard.

## 17:28 — 1.7.7 (code 81) sent: publish flow + sign-in screen + permission rationale
- New SignInActivity (شاشة تسجيل الدخول): avatar, «الدخول بحساب جوجل» pill -> Auth.signInGoogle (system consent) -> if EXTRA_THEN_PUBLISH, opens PublishActivity; else finishes. Render t_signin_v177 (centred block).
- MainActivity onTab(2): signed out -> SignInActivity(then_publish) instead of a toast.
- PublishActivity: permission denial now shows a clear dialog («محتاجين إذن الملفات» + why + «افتح الإعدادات» -> app settings) instead of silence.
- Manifest: READ_MEDIA_VIDEO + READ_EXTERNAL_STORAGE(maxSdk 32) already present; SignInActivity registered.
- Still unverified on device: Google consent screen, file picker.

## 18:03 — native player (ExoPlayer + NewPipe Extractor) landed in code, not yet shipped
- libs/: extractor v0.27.3 (jitpack, built 2026-12-30), kotlin-stdlib 2.5.0, jsoup 1.24.1, nanojson,
  jsr305, protobuf-javalite 4.37.1, rhino 1.7.15 (1.8.1 crashes d8 8.2), media3 1.4.1 (common, container,
  database, datasource, decoder, extractor, exoplayer, hls, dash), androidx core/annotation/collection, guava.
- build.sh: JDK 17 (/tmp/jdk17) javac -source 8 -target 8; AAR res compiled separately by aapt2 and linked
  (aarres/m3-exoplayer, aarres/ax-core); d8 gets every libs/*.jar; all classes*.dex zipped to APK root (multidex).
- YT.java: resolver over HttpURLConnection; prefers muxed, then video-only+audio, then HLS.
- NPlay.java: ExoPlayer on our own SurfaceView; same command set the iframe had.
- WatchActivity: native first (poster while resolving), silent embed fallback, browser buttons removed,
  reason logged to lastPlayError, onDestroy releases the player.
- PROOF LIMIT: extraction returns ContentNotAvailableException UNPLAYABLE from this server IP
  ("This content isn't available. Try again later.") — same datacenter block as error 152-4.
  No device here, so native playback is unproven. 1.7.8 code 82 already shipped with the shorts rail fix;
  the native build needs code 83 / 1.7.9 before sending.

## 18:11 — 1.7.9 (code 83) SENT
- sha256 48057bfb56f5f53bed38e4ac6ac367eaea82bdc13a29fdd6e6e2d103b41b5d62, 8,764,620 bytes, versionCode 83 verified by aapt2 badging.
- Build now staged: build/parts.sh 1 (aapt2+javac) / 2 (d8) / 3 (zip+align+sign) because a full build (~130s)
  exceeds the single-command limit. Run parts in order with KS_PASS.
- Still unproven: real native playback (YouTube blocks this server IP from returning stream URLs; no device).

## 18:19 — 1.8.0 (code 84) sent: shorts on the native player too
- sha256 561371f419acf9d4f04cbaf525e96d8ef1289825de6c2eda30312246882b95d7
- ShortsActivity: native first (poster while resolving), silent embed fallback, release on swipe/destroy,
  tap toggles native player, ended -> next short.
- Verified in the shipped APK: classes.dex+classes2.dex contain org/schabi/newpipe/extractor (NewPipe,
  StreamInfo), com.tabsiratube.app.YT/NPlay, and 2789 androidx/media3 refs — the player really is inside.
- Renders unchanged (server cannot fetch stream URLs), so no new screenshot was sent.
- Build staging: parts.sh 1a (aapt2) -> 1b (javac) -> 2 (d8) -> 3 (zip+sign). Full build no longer fits one call.

## 18:46 — 1.8.1 (code 85) sent: dark default + in-app update check
- Prefs: theme default "dark"; one-time migration for installs that still carry the old light default.
  Settings already exposes auto/light/dark; every activity calls Ui.applyTheme (checked all 21).
- Update.java: reads https://tabsira-app.github.io/tabsiratube/version.json once per launch on a
  background thread (6s timeouts, silent on any failure); shows an in-theme card with version, notes,
  «حمّل التحديث» (opens the APK link) and «لاحقًا» (stores update_skipped code). preview() exposed for the harness.
- site/version.json added (1.8.1 / 85 / download link). Parent must publish it with each release.
- Watch: native player error now falls back to the embed once (no dead rectangle).
- Renders: t_dark_default_181.png (mode=dark, BG=ff0a1622), t_update_dialog_181.png.

## 19:12 — 1.8.2 (code 86) sent: playback probe inside Settings
- SettingsActivity «تشغيل الفيديو» now runs YT.resolve on a real catalogue video when the screen opens
  (and on the «اختبر تشغيل فيديو» button) and prints نجح/جودة or فشل+السبب under it; failure is also
  written to lastPlayError. Harness render shows the running state (no network there).
- site/version.json -> 1.8.2 / 86; parent must upload it with the APK.
- Harness: clickByText/performClick on the settings button did NOT fire the listener, but the auto-run
  path does update the label — rely on the auto-run, not the click, in tests.

## 19:32 — 1.8.3 (code 87) sent: watch poster no longer cropped
- WatchActivity: player-area posters (native path + embed fallback) use FIT_CENTER instead of CENTER_CROP,
  so a vertical/shorts thumbnail shows whole with black bars, matching the "never crop" rule.
- Dark watch render t_watch_dark_182b.png: whole dark theme, poster letterboxed, failures=0.

## 20:02 — 1.8.4 (code 88) sent: related-videos grid
- WatchActivity suggested list: real grid, 3 columns at >=600dp (tablet), 2 on phones; 12 items; last row
  padded with invisible cells so cards keep their width. Renders: t_grid_tablet_843.png (843x1275),
  t_grid_phone.png (411dp), plus the before shot t_watch_dark_182b.png.
- sha256 fdd754cb…8b71c, versionCode 88.
- Told parent plainly: a genuine "player actually playing" screenshot is impossible in this sandbox
  (no KVM/emulator; Robolectric has no video decoder). Offered ffprobe proof of the source + device capture.
- OAuth: app already uses the reversed-client-id scheme; exact redirect for the new client will be
  com.googleusercontent.apps.<NEW_CLIENT_ID>:/oauth2redirect — needs the client ID from the parent.

## 20:03 — OAuth: evidence-backed client requirements
- Probed accounts.google.com with the real client ids/redirects:
  * WEB client + custom scheme -> invalid_request: "Custom scheme URIs are not allowed for 'WEB' client type."
  * ANDROID client + custom scheme -> invalid_request: "Custom URI scheme is not enabled for your Android client."
- So the fix is console-side: Android client (package com.tabsiratube.app, SHA-1 25:A7:48:7F:...:3F:66)
  with "Custom URI scheme" enabled; redirect = com.googleusercontent.apps.<ANDROID_CLIENT_ID>:/oauth2redirect.
- Code ready: Auth uses PKCE S256 + Custom Tabs extras; SignInActivity opens the browser flow and remembers
  pending-publish; MainActivity finishes the exchange and jumps to PublishActivity when it came from «+».
  CLIENT_ID/SCHEME left on the old Android client until the new id arrives.

## 20:10 — Cloudflare Worker stream service written + app wired (not deployed)
- server/worker/: worker.js (GET /v/<id> with Range + resolved-URL cache, /oauth.html bounce page,
  /health), wrangler.toml (free plan, workers_dev), package.json. Innertube player called directly with
  three client contexts (ANDROID, IOS, TVHTML5_SIMPLY_EMBEDDED_PLAYER), muxed mp4 preferred, then split.
- Local: /health OK; /v/<id> -> 502 "TVHTML5_SIMPLY_EMBEDDED_PLAYER: player http 403" (this sandbox's IP is
  blocked by YouTube; the deployed edge is the real test). rangeHeader/pickStream unit tests: 6/6 PASS.
- App: Stream.java (stream_base pref), Watch/Shorts prefer https://<worker>/v/<id> when set, Settings has a
  "سيرفر التشغيل" field + save. OAuth redirect is now com.tabsiratube.app:/oauth2redirect and
  Auth.redirect() returns <worker>/oauth.html when a worker is configured (that https URI must be registered
  on the Web client).

## 20:16 — worker v2 (/i/ descriptor + /a/ audio proxy) sent to parent
- Local wrangler dev checks: /health ok; /oauth.html emits
  com.tabsiratube.app:/oauth2redirect?code=abc&state=xyz; /i/ and /a/ return the real YouTube 403 from this IP.
- App: Stream.asRes now fetches /i/<id> and returns muxed or video+audio split; falls back to /v/<id>.
- Waiting on: the deployed workers.dev URL, then /health + Range test against the real edge.

## 20:36 — upstream survey (measured) + OAuth client wired
- OAuth: Auth.CLIENT_ID -> 981017990473-48j9kt04btffsu9jjp7cvhdkceoqr7va, CLIENT_SCHEME matches the manifest.
  Probe of the consent URL now reaches the consent flow (no authError) — the old Android client returned
  "Custom URI scheme is not enabled".
- Invidious: 1/9 instances answers (yt.chocolatemoo53.com). VIDEO Range -> 206, real h264 854x480 mp4 (ffprobe).
  AUDIO -> Range hangs, no-Range returns a 31KB init segment only. HLS variant manifest loads but sub-playlists
  point at youtube.com with the instance IP -> unusable.
- Piped: all 5 instances down. cobalt.tools: JWT required. Direct Innertube: 403.
- Recommendation sent: host the files ourselves (R2/Supabase), download once from a residential machine with
  yt-dlp, app plays MP4 by Range via the existing stream_base setting.

## 20:39 — 1.8.5 (code 89) sent: embed first with Chrome UA + youtube referer/origin
- Watch: startEmbed() first (UA=MODERN_UA from the first request, origin+enablejsapi in the embed and the
  iframe_api script, loadDataWithBaseURL on youtube.com for the Referer); after 7s without playback ->
  switchToNative() (device extraction); on native failure -> stream server if configured, else the fail row.
- Shorts: same UA + origin params.
- Evidence: GET /embed/Pxsp5KEV7WI without Referer -> "Error 153" in the page; with Referer+Origin youtube.com
  -> no Error 153. So the Referer is the difference.
- OAuth client 981017990473-48j9kt04btffsu9jjp7cvhdkceoqr7va is in the build (consent flow reachable).

## 20:47 — 1.8.6 (code 90) sent: poster stays when everything fails
- switchToNative now removes the poster only when a player actually starts; on total failure the video's
  own frame stays in the player area and the fail row appears immediately (not after 12s).
- Harness caveat: the 9s render is black because the render server cannot fetch thumbnails at that moment,
  not because the poster is missing from the code.

## 21:09 — 1.8.7 (code 91) sent: embed + extraction race, 3s head start
- The embed still starts first; YT.resolve/Stream runs in parallel and takes over after a 3-second head
  start when streams are ready (instead of waiting the full 7s). Failure reasons still land in lastPlayError.

## 21:47 — 1.8.8 (code 92) sent: second extraction path (direct InnerTube) in the app
- YT.direct(vid): POST youtubei/v1/player from the device with WEB, MWEB, ANDROID, IOS, TV clients in that
  order; picks a muxed mp4 or video+audio. YT.resolve() now falls back to it and reports both reasons.
- Measured from this sandbox IP: WEB/MWEB -> http 200 with playabilityStatus UNPLAYABLE; ANDROID/IOS -> 400;
  TV -> 403. The request shape is fine; this IP is what YouTube refuses. A residential connection should pass.
- Worker PLAYER_CLIENTS also starts with WEB/MWEB now.
- Harness note: /tmp/rt/run.sh is back on JDK 11 (Robolectric offline SDK 34 jars are missing for JDK 17), so
  harness tests cannot load the extractor jar; test YT on the desktop JVM instead (json.jar + libs/*.jar).

## 22:00 — 1.8.9 (code 93) sent: «تشخيص كامل» in Settings
- One button prints: version, tested video, WebView/Chrome version, stream server on/off, extractor result,
  direct-YouTube result, last play error; plus «انسخ التشخيص».
- YouTube now answers this sandbox IP with a 429 "sorry" page for watch pages, so no extraction can be
  validated here at all. Device diagnosis is the only way forward for playback.

## 22:19 — 1.9.0 (code 94) sent as the single release candidate
- Diagnostics UI removed from Settings (both buttons); only the internal «آخر خطأ تشغيل» line remains in
  advanced settings.
- Watch: startPlayerChain() runs the whole thing automatically with a poster in place:
  YT.direct (WEB, MWEB, ANDROID, IOS, TV) -> official embed -> extractor library (at 4s) -> stream server
  -> poster + fail row. Every failure is appended to lastPlayError only. Shorts uses YT.best() (direct then library).
- Renders: t_watch_chain_190.png (poster in place, no intermediate screens, failures=0).
- Standing: only the parent receives builds from now on; he decides publication.

## 22:24 — 1.9.1 (code 95) sent: visitorData for the direct path
- YT.direct now fetches a WEB visitorData (6h cache) and sends it in the player context and the
  x-goog-visitor-id header. Desktop check from this IP: WEB/MWEB return the Arabic "video unavailable"
  playability reason (IP), ANDROID/IOS 400, TV 403 — the request shape is now what a browser sends.
- Still the release candidate: chain order direct -> embed -> library -> server, all automatic.

## 22:46 — publication files prepared locally for 1.9.1 (nothing uploaded)
- site/download/tabsiratube-1.9.1.apk copied; site/version.json -> 1.9.1/95; index.html download link and
  releases.html entry updated. The repo copy of the site was stale (last APK 1.1.1) — the live site is
  published by the parent's agent, so these are reference/sync files.

## 23:15 — 1.9.2 (code 96): duplicate control bar fixed
- addPlayerControls() is now idempotent (controlsAdded flag): switching embed -> native no longer stacks a
  second control surface. sha256 7ec3b7ca…9034. Site files synced to 1.9.2 (not uploaded).

## 23:40 — 1.9.3 (code 97): player fetches bytes with the browser identity
- NPlay: DefaultHttpDataSource.Factory with the Chrome mobile UA, cross-protocol redirects allowed, 15s/20s
  timeouts, wrapped by DefaultDataSource. googlevideo rejects some requests whose UA differs from the one
  that resolved the stream. sha256 3c7b2740…3e67. Site files synced to 1.9.3 (not uploaded).

## 23:42 — code review (no builds per parent)
- FIXED: Stream.asRes() was called inside runOnUiThread in the library-fallback branch of startPlayerChain
  (NetworkOnMainThreadException when a stream server is configured) -> now resolved on the worker thread.
- FIXED: onDestroy now clears the Handler (4s/7s/12s chain steps could touch dead views after leaving).
- KNOWN, NOT FIXED: quality chips do nothing when the native ExoPlayer is the active player (setQ is ignored
  for native; switching quality needs a re-resolve).
- docs/play-error-log.md written and sent: pref file "tabsiratube", key last_play_error, the
  "<stage> · <videoId> · <reason>" format, what each stage means, and where it is shown.
- Standing: no builds, no new APKs until the parent says so. 1.9.3 stays as the candidate.

## 00:27 — review pass 2: threading audit
- Checked every network call site (Api, Net, Remote, Views, Auth, Studio, Update, Stream, YT): all run on
  background threads. The only UI-thread call was the one already fixed in startPlayerChain.
- OAuth return path verified: MainActivity handles the redirect in both onCreate and onNewIntent, and the
  pending-publish flag opens PublishActivity after success.
- Open (not fixed): native player ignores the quality chips.

## 00:54 — review pass 3: upload picker permission
- FIXED: PublishActivity used ACTION_GET_CONTENT, whose read grant dies with the task, so an uploaded video
  could not be played after the app restarted. Now ACTION_OPEN_DOCUMENT + takePersistableUriPermission.
- Also checked: no Cursor leaks in Db (every rawQuery path closes), MainActivity/Feed/Views network calls are
  all on io threads.

## 01:19 — review pass 4: background audio
- FIXED: WatchActivity.onStop() pauses whatever is playing (native player or embed). Before this, audio kept
  running after leaving the app with no notification or controls.
- Review summary (fixed in tree, not built): UI-thread network call, uncleared timers after finish, upload
  picker permission, background audio, duplicate control bar. Open: quality chips vs the native player.

## 09:01 — 1.9.4 (code 98) sent: full watch page + hosted-copy path
- startWatchPage(): WebView on https://m.youtube.com/watch?v=<id> with Chrome UA + Referer youtube.com +
  Accept-Language ar; onPageFinished injects CSS (hides site header/player chrome, video fills the box),
  kicks play() and reports currentTime/duration through the existing PlayerBridge every 500ms.
- Chain: watch page -> (8s) embed -> (7s) native (direct then library) -> hosted copy -> stream server -> poster.
- Hosted copy: https://tabsiratube-stream.ufuq-gemini.workers.dev/g/tabsira-app/tabsira-android/media/<id>.mp4,
  gated by a 1-byte Range check (Stream.hosted) so missing files are skipped silently.
- Verified: proxy 206 + video/mp4 + accept-ranges from byte 0 and from byte 8,000,000; ffprobe on the chunk =
  h264 1280x720; and the app's own Media3 DefaultHttpDataSource (same config as NPlay) read 262,144 bytes
  from the proxy URL inside the harness (HOST declaredLen=262144 read=262144, failures=0).
- Device test needs a hosted file named <videoId>.mp4 under the `media` tag.

## 1.9.5 (code 99) — 1 Jan 10:40
- Watch chain: WebView removed entirely (page + embed both black on the tablet: chrome draws, video frame doesn't).
  Chain is now: poster -> YT.direct -> YT.resolve (extractor) -> Stream.hosted -> Stream server -> banner.
- YT.direct fixes: per-client UA (was Android app UA for every client), ANDROID_VR added first,
  signatureCipher/cipher parsing, and every candidate URL validated with a 2 KB range GET before use.
- NPlay uses the resolving client's UA for byte fetches.
- Banner shows a one-line reason; retry = recreate().
- SignInActivity: hint line for 403 access_denied (test users).
- Harness note: YT.resolve cannot load in Robolectric (extractor jar is class version 61, harness JVM is 11) — harness-only.
- From this server: youtubei/player returns LOGIN_REQUIRED (bot check) for ANDROID_VR too, so playback can only be judged on the device.

## 1.9.6 (code 100) — 1 Jan 14:57
- Playback is our server only: no WebView, no iframe, no JS, no YouTube resolution anywhere in the watch or shorts path.
- URL: https://tabsiratube-stream.ufuq-gemini.workers.dev/g/tabsira-app/tabsira-android/media/<videoId>.mp4 (Stream.hostedUrl).
- Poster stays until the player reports ready; on failure a plain banner + one-line reason, no second player behind it.
- Verified: full GET of the same route on the media-test tag = 200, video/mp4, 16,030,515 bytes, avc1+aac 1280x720 (ffprobe); Range = 206 with content-range; app's Media3 data source read 262,144 bytes in harness.
- Blocker: worker cannot fetch from YouTube (/v/<id> = 502, every Invidious instance 403). The `media` release tag does not exist yet (404), so no video plays until files are uploaded.

## 1.9.7 (code 101) — 1 Jan 15:03
- Device-side resolution restored and first: NewPipeExtractor via YT.resolve, then our hosted copy, then the worker. No WebView / iframe / JS anywhere (removed from shorts too).
- 8-second guard on watch and shorts: no picture -> drop the player, restore the poster, show «شغّله على يوتيوب» (vnd.youtube: with browser fallback) + «جرّب تاني». No black rectangle in any path.
- YT.resolve now prefers ~360p muxed (old tablet, slow link), higher only as fallback.
- Measured from this environment with the extractor standalone (JDK 17): 1/10 resolved, 9x UNPLAYABLE "This content isn't available" — YouTube blocks this IP; the one that resolved (dQw4w9WgXcQ) had HLS only.

## 1.9.8 (code 102) — 1 Jan 18:24 · حل يوسف/كلود
- WatchActivity.java و ShortsActivity.java استُبدلوا بالنسختين اللي وصلوا من المالك (نسخة الشجرة القديمة محفوظة في /tmp/bak، مش دائمة).
- المسار: embed رسمي في WebView (baseUrl youtube.com) → إعادة محاولة بـUA حديث → بوستر؛ + مشغّل أصلي على SurfaceView للتبديل؛ شريط تحكم مرسوم فوق الفيديو.
- ترجمة نظيفة من أول مرة، صفر تعديلات مطلوبة.
- اختبارات: tabletWatch + shorts render (مساحة WebView فاضية في Robolectric)، qaFlow كامل نجح (10 شاشات + 12 تاب + ثبات الإعجاب والتعليقات).
- sha256 8c97ded9dfa4f710aece7669a2202d034235341abee5461e4407064f8bd74d28

## 1.9.9 (code 103) — 1 Jan 18:38 · نسخة كلود التانية
- استُبدلوا الملفين بنسخة كلود ٢. الفرق: شال زرار «شغّله على يوتيوب»، shouldOverrideUrlLoading=true في الويب فيو (مشاهدة + شورتس)، شال شريحة «فتح المصدر» ومن القائمة، صف الأزرار بقى HorizontalScrollView، وشال رسالة «افتحه في يوتيوب».
- بناء + توقيع سليم. qaFlow كامل نجح (10 شاشات، 12 تاب، ثبات الإعجاب/التعليق). رندر المشاهدة: صف أزرار واحد بدون «فتح المصدر».
- sha256 357fa861a5fb6ec39c42f360f682629f79331e570ac028334014937f28dac282
- زيب السورس اتحدّث واتبعت (noortube-source.zip).
