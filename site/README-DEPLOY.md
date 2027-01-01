# نشر موقع تبصرة تيوب على GitHub Pages

## الملفات (كلها جاهزة في /workspace/noortube/site)
- index.html — الصفحة الرئيسية (كارت الإصدار + التحميل + المميزات + الصور + طريقة التثبيت)
- releases.html — صفحة الإصدارات
- style.css — التنسيق + خط Almarai مضمّن عبر @font-face
- assets/home.png, assets/watch.png, assets/channel.png — صور التطبيق
- assets/fonts/Almarai-Regular.ttf, Almarai-Bold.ttf
- download/tabsiratube-1.0.0.apk — ملف التطبيق

## خطوات النشر
1. ريبو جديد اسمه `tabsiratube` (أو `tabsira-tube`) على حساب tabsira-app.
2. ارفع محتويات مجلد site/ في جذر الريبو (مش في مجلد فرعي).
3. Settings → Pages → Source: Deploy from a branch → main / root.
4. الموقع هيبقى: https://tabsira-app.github.io/tabsiratube/
5. لو عايز نفس نمط تبصرة على النطاق الرئيسي، ممكن يكون ريبو `tabsira-app.github.io` بمجلد `tabsiratube/`.

## ناقص (مش متعمل)
- **عداد التحميلات**: محتاج خدمة خارجية أو GitHub Action بيقرا إحصاءات الريبو؛ مش متعمل.
- **نسخة الويب للكمبيوتر**: لسه مش مبنية (تطبيق ويب بنفس الشاشات) — دي شغل منفصل.
- **مفتاح YouTube Data API**: من غيره مفيش مدة/مشاهدات/تعليقات جوه التطبيق.
