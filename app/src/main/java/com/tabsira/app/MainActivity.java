package com.tabsira.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.AssetFileDescriptor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import android.webkit.WebView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewClientCompat;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_PERMS = 101;
    private static final String START_URL = "https://appassets.androidplatform.net/assets/index.html";
    private WebView web;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web.setWebViewClient(new WebViewClientCompat() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, @NonNull WebResourceRequest req) {
                String path = req.getUrl().getPath();
                // فيديوهات المناظر: WebViewAssetLoader مش بيدعم Range، فبنخدمها هنا بـ206
                if (path != null && path.startsWith("/assets/scenes/")) {
                    WebResourceResponse r = serveScene(path.substring("/assets/".length()),
                            req.getRequestHeaders().get("Range"));
                    if (r != null) return r;
                }
                return loader.shouldInterceptRequest(req.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, @NonNull WebResourceRequest req) {
                String u = req.getUrl().toString();
                // أي لينك خارجي (يوتيوب وغيره) يفتح في المتصفح/التطبيق المناسب
                if (u.startsWith("https://appassets.androidplatform.net")) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
                } catch (Exception e) { }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        for (String res : request.getResources()) {
                            if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(res)
                                    && ContextCompat.checkSelfPermission(MainActivity.this,
                                        Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                request.grant(new String[]{res});
                                return;
                            }
                        }
                        request.deny();
                    }
                });
            }
        });

        web.addJavascriptInterface(new WebAppBridge(this), "NativeBridge");
        web.addJavascriptInterface(new SpeechBridge(this, web), "NativeSpeech");
        web.loadUrl(START_URL);
        askPermissions();
    }

    private WebResourceResponse serveScene(String rel, String rangeHeader) {
        try {
            AssetFileDescriptor fd = getAssets().openFd(rel);
            long total = fd.getLength();
            long start = 0, end = total - 1;
            boolean partial = false;
            if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                String r = rangeHeader.substring(6).split(",")[0].trim();
                int dash = r.indexOf('-');
                if (dash > 0) {
                    String a = r.substring(0, dash), b = r.substring(dash + 1);
                    if (a.length() > 0) start = Long.parseLong(a);
                    if (b.length() > 0) end = Math.min(Long.parseLong(b), total - 1);
                    partial = true;
                }
            }
            if (start > end) { start = 0; end = total - 1; partial = false; }
            FileInputStream in = new FileInputStream(fd.getFileDescriptor());
            long skip = fd.getStartOffset() + start, done = 0;
            while (done < skip) { long n = in.skip(skip - done); if (n <= 0) break; done += n; }
            long len = end - start + 1;
            Map<String, String> h = new HashMap<>();
            h.put("Accept-Ranges", "bytes");
            h.put("Content-Length", String.valueOf(len));
            h.put("Cache-Control", "max-age=86400");
            if (partial) h.put("Content-Range", "bytes " + start + "-" + end + "/" + total);
            return new WebResourceResponse("video/mp4", null, partial ? 206 : 200, "OK", h,
                    new LimitedStream(in, len));
        } catch (Exception e) {
            return null;
        }
    }

    private static class LimitedStream extends InputStream {
        private final InputStream in;
        private long left;
        LimitedStream(InputStream in, long len) { this.in = in; this.left = len; }
        @Override public int read() throws java.io.IOException {
            if (left <= 0) return -1;
            int b = in.read();
            if (b >= 0) left--;
            return b;
        }
        @Override public int read(byte[] buf, int off, int len) throws java.io.IOException {
            if (left <= 0) return -1;
            int n = in.read(buf, off, (int) Math.min(len, left));
            if (n > 0) left -= n;
            return n;
        }
        @Override public void close() throws java.io.IOException { in.close(); }
    }

    private void askPermissions() {
        java.util.ArrayList<String> need = new java.util.ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.RECORD_AUDIO);
        }
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, "android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            need.add("android.permission.POST_NOTIFICATIONS");
        }
        if (!need.isEmpty()) {
            ActivityCompat.requestPermissions(this, need.toArray(new String[0]), REQ_PERMS);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && web != null && web.canGoBack()) {
            web.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
