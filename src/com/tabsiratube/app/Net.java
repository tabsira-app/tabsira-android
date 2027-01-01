package com.tabsiratube.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Net {
    private static final String UA = "Mozilla/5.0 (Linux; Android 8.1) TabsiraTube/1.0";

    public static String get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", UA);
        c.setRequestProperty("Accept-Language", "ar,en;q=0.8");
        try {
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            if (in == null) throw new IOException("HTTP " + code);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return bo.toString("UTF-8");
        } finally {
            c.disconnect();
        }
    }

    public interface TextCallback { void onText(String body, String error); }

    public static void getAsync(final String url, final TextCallback cb) {
        Threads.io().execute(new Runnable() {
            public void run() {
                String body = null, err = null;
                try { body = get(url); } catch (Exception e) { err = e.getClass().getSimpleName() + ": " + e.getMessage(); }
                final String b = body, e2 = err;
                Threads.main().post(new Runnable() {
                    public void run() { cb.onText(b, e2); }
                });
            }
        });
    }

    /** Small memory + disk image cache with view recycling guard. */
    public static class Images {
        private static LruCache<String, Bitmap> mem;
        private static final Handler UI = new Handler(Looper.getMainLooper());
        private static File dir;

        private static void ensure() {
            if (mem != null) return;
            int kb = (int) (Runtime.getRuntime().maxMemory() / 1024 / 8);
            mem = new LruCache<String, Bitmap>(Math.max(kb, 8 * 1024)) {
                @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount() / 1024; }
            };
            dir = new File(App.ctx().getCacheDir(), "img");
            if (!dir.exists()) dir.mkdirs();
        }

        /** Cuts the black side bars YouTube bakes into vertical (shorts) thumbnails so the card fills like YouTube's. */
        private static Bitmap cropBars(Bitmap src) {
            try {
                int w = src.getWidth(), h = src.getHeight();
                int midY = h / 2;
                int left = 0, right = w - 1;
                while (left < w / 3 && isDark(src.getPixel(left, midY)) && isDark(src.getPixel(left, Math.max(0, midY - h / 4)))) left++;
                while (right > w * 2 / 3 && isDark(src.getPixel(right, midY)) && isDark(src.getPixel(right, Math.max(0, midY - h / 4)))) right--;
                if (right - left < w / 3) return src;
                int top = 0, bot = h - 1;
                int midX = (left + right) / 2;
                while (top < h / 3 && isDark(src.getPixel(midX, top)) && isDark(src.getPixel(Math.max(0, midX - w / 4), top))) top++;
                while (bot > h * 2 / 3 && isDark(src.getPixel(midX, bot)) && isDark(src.getPixel(Math.max(0, midX - w / 4), bot))) bot--;
                if (bot - top < h / 3) { top = 0; bot = h - 1; }
                if (left < w * 0.02 && w - right < w * 0.02 && top < h * 0.02 && h - bot < h * 0.02) return src;
                Bitmap out = Bitmap.createBitmap(src, left, top, right - left + 1, bot - top + 1);
                return out == src ? src : out;
            } catch (Exception e) { return src; }
        }

        /** Center-crops any poster to 9:16 without stretching it; never enlarges the source. */
        private static Bitmap crop916(Bitmap src) {
            try {
                int w = src.getWidth(), h = src.getHeight();
                int tw = Math.round(h * 9f / 16f);
                if (tw <= w) {
                    if (tw == w) return src;
                    int left = (w - tw) / 2;
                    return Bitmap.createBitmap(src, left, 0, tw, h);
                }
                int th = Math.round(w * 16f / 9f);
                int top = (h - th) / 2;
                if (top < 0) top = 0;
                if (top + th > h) th = h - top;
                return Bitmap.createBitmap(src, 0, top, w, th);
            } catch (Exception e) { return src; }
        }

        /** Highest quality first: YouTube answers a missing maxresdefault with a tiny placeholder, which we skip. */
        private static String[] qualityChain(String url) {
            if (url != null && url.contains("i.ytimg.com/vi/") && url.contains("#s916")) {
                String base = url.substring(0, url.indexOf("#s916"));
                base = base.substring(0, base.lastIndexOf('/') + 1);
                return new String[]{base + "oardefault.jpg", base + "oar2.jpg", base + "oar3.jpg",
                        base + "maxresdefault.jpg", base + "sddefault.jpg",
                        base + "hqdefault.jpg", base + "mqdefault.jpg"};
            }
            if (url != null && url.contains("i.ytimg.com/vi/") && url.endsWith("oar2.jpg")) {
                String base = url.substring(0, url.length() - "oar2.jpg".length());
                return new String[]{url, base + "sddefault.jpg", base + "hqdefault.jpg", base + "mqdefault.jpg"};
            }
            if (url != null && url.contains("i.ytimg.com/vi/") && url.endsWith("mqdefault.jpg")) {
                String base = url.substring(0, url.length() - "mqdefault.jpg".length());
                return new String[]{base + "hqdefault.jpg", url, base + "sddefault.jpg", base + "maxresdefault.jpg",
                        base + "default.jpg"};
            }
            return new String[]{url};
        }

        private static boolean isDark(int px) {
            int r = (px >> 16) & 0xFF, g = (px >> 8) & 0xFF, b = px & 0xFF;
            return r < 26 && g < 26 && b < 26;
        }

        public static void load(final String url, final ImageView iv) {
            ensure();
            if (url == null || url.length() == 0) { iv.setImageDrawable(null); return; }
            Bitmap b = mem.get(url);
            if (b != null) { iv.setImageBitmap(b); return; }
            iv.setImageDrawable(null);
            iv.setTag(url);
            final File f = new File(dir, Integer.toHexString(url.hashCode()) + ".jpg");
            Threads.io().execute(new Runnable() {
                public void run() {
                    Bitmap bmp = null;
                    if (f.exists()) {
                        BitmapFactory.Options o = new BitmapFactory.Options();
                        bmp = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
                    }
                    if (bmp == null) {
                        for (String cand : qualityChain(url)) {
                            try {
                                String fetchUrl = cand.indexOf('#') >= 0 ? cand.substring(0, cand.indexOf('#')) : cand;
                                HttpURLConnection c = (HttpURLConnection) new URL(fetchUrl).openConnection();
                                c.setConnectTimeout(15000);
                                c.setReadTimeout(20000);
                                c.setRequestProperty("User-Agent", UA);
                                InputStream in = c.getInputStream();
                                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                                byte[] buf = new byte[8192];
                                int n;
                                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                                in.close(); c.disconnect();
                                byte[] bytes = bo.toByteArray();
                                BitmapFactory.Options o = new BitmapFactory.Options();
                                Bitmap candBmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
                                boolean shortPoster = url.contains("#s916");
                                int minW = shortPoster ? 320 : 100;
                                if (candBmp == null || candBmp.getWidth() < minW) continue;
                                FileOutputStream out = new FileOutputStream(f);
                                out.write(bytes);
                                out.close();
                                bmp = candBmp;
                                break;
                            } catch (Exception ignored) { }
                        }
                    }
                    // A vertical poster is shown as it is; a landscape fallback is letterboxed, never cropped.
                    final Bitmap result = bmp == null ? null
                            : (url.contains("#s916") ? bmp : cropBars(bmp));
                    if (result == null) return;
                    mem.put(url, result);
                    UI.post(new Runnable() {
                        public void run() {
                            if (url.equals(iv.getTag())) {
                                if (url.contains("#s916")) {
                                    iv.setScaleType(result.getWidth() > result.getHeight()
                                            ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
                                }
                                iv.setImageBitmap(result);
                            }
                        }
                    });
                }
            });
        }
    }
}
