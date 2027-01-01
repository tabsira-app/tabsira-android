# tabsiratube-stream (Cloudflare Worker, free plan)

خدمة البث والتسجيل لتطبيق تبصرة تيوب. التطبيق بيكلم السيرفر ده بس، والسيرفر هو اللي بيجيب الفيديو من يوتيوب.

## المسارات
- `GET /v/<videoId>` — يستخرج الستريم على السيرفر ويـproxy البايتات مع دعم HTTP Range. بيرجّع `video/mp4`.
  بيجرّب ٣ عملاء بالترتيب (ANDROID → IOS → TV) ويحفظ رابط الستريم في الكاش ٣ ساعات.
- `GET /oauth.html?code=..&state=..` — صفحة رجوع جوجل: بتحوّل للتطبيق على
  `com.tabsiratube.app:/oauth2redirect?code=..&state=..`
- `GET /health` — `{"ok":true,...}` للتأكد إن الخدمة شغالة.

## النشر (مرة واحدة)
```bash
cd server/worker
npm install -g wrangler        # أو استخدم npx wrangler
export CLOUDFLARE_API_TOKEN=... # التوكن (من الخزنة، مش في الشات ولا في الريبو)
export CLOUDFLARE_ACCOUNT_ID=e6140205a7958ff80c2c7c06dd8328b3
npx wrangler deploy
```
الناتج: `https://tabsiratube-stream.<account>.workers.dev`

## بعد النشر
1. جرّب: `curl -I https://<WORKER>/health` ثم
   `curl -r 0-1023 -o /tmp/x.mp4 -D - https://<WORKER>/v/Pxsp5KEV7WI` — لازم يرجع `206` و`content-type: video/mp4`.
2. سجّل `https://<WORKER>/oauth.html` كـredirect URI على الـOAuth Web client.
3. في التطبيق: الإعدادات ← الإعدادات المتقدمة ← «سيرفر التشغيل» ← الصق `https://<WORKER>` واحفظ.

## ملاحظة مهمة
Cloudflare Workers بتخرج من عناوين داتا سنتر. لو يوتيوب رفضها (403 / UNPLAYABLE) لازم نضيف
PO-token provider أو نستضيف الملفات. جرّب الخطوة 1 قبل أي حاجة تانية.
