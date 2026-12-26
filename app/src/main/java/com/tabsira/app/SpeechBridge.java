package com.tabsira.app;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONObject;
import java.util.ArrayList;

/**
 * تعرّف صوت أصلي (SpeechRecognizer) للتسميع داخل نسخة أندرويد،
 * لأن Web Speech API غير مدعوم في WebView.
 */
public class SpeechBridge {

    private final MainActivity activity;
    private final WebView web;
    private SpeechRecognizer recognizer;

    SpeechBridge(MainActivity activity, WebView web) {
        this.activity = activity;
        this.web = web;
    }

    @JavascriptInterface
    public boolean available() {
        return SpeechRecognizer.isRecognitionAvailable(activity);
    }

    @JavascriptInterface
    public void start(final String lang) {
        activity.runOnUiThread(new Runnable() {
            @Override public void run() {
                try {
                    if (recognizer == null) {
                        recognizer = SpeechRecognizer.createSpeechRecognizer(activity);
                        recognizer.setRecognitionListener(listener);
                    }
                    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang == null ? "ar-SA" : lang);
                    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang == null ? "ar-SA" : lang);
                    i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                    i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
                    i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, activity.getPackageName());
                    recognizer.startListening(i);
                } catch (Exception e) {
                    sendError("تعذّر تشغيل التعرّف الصوتي على الجهاز");
                }
            }
        });
    }

    @JavascriptInterface
    public void stop() {
        activity.runOnUiThread(new Runnable() {
            @Override public void run() {
                try { if (recognizer != null) recognizer.stopListening(); } catch (Exception ignored) { }
            }
        });
    }

    private void sendError(String msg) {
        web.post(new Runnable() {
            @Override public void run() {
                web.evaluateJavascript("window.Tasmee && window.Tasmee.onNativeError(" + JSONObject.quote(msg) + ")", null);
            }
        });
    }

    private void sendResult(final String text) {
        web.post(new Runnable() {
            @Override public void run() {
                web.evaluateJavascript("window.Tasmee && window.Tasmee.onNative(" + JSONObject.quote(text) + ")", null);
            }
        });
    }

    private final RecognitionListener listener = new RecognitionListener() {
        @Override public void onReadyForSpeech(Bundle p) { }
        @Override public void onBeginningOfSpeech() { }
        @Override public void onRmsChanged(float v) { }
        @Override public void onBufferReceived(byte[] b) { }
        @Override public void onEndOfSpeech() { }
        @Override public void onEvent(int t, Bundle b) { }

        @Override public void onPartialResults(Bundle partial) {
            ArrayList<String> r = partial.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (r != null && !r.isEmpty()) { /* معاينة فقط، النتيجة النهائية تصل في onResults */ }
        }

        @Override public void onResults(Bundle results) {
            ArrayList<String> r = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            sendResult(r != null && !r.isEmpty() ? r.get(0) : "");
        }

        @Override public void onError(int error) {
            String m;
            switch (error) {
                case SpeechRecognizer.ERROR_NO_MATCH:
                case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                    m = "مسِمعتش صوت — جرّب تاني واقرأ بصوت أوضح"; break;
                case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                    m = "لازم تسمح للتطبيق باستخدام المايكروفون"; break;
                case SpeechRecognizer.ERROR_NETWORK:
                case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                case SpeechRecognizer.ERROR_SERVER:
                    m = "خدمة التعرّف على الجهاز محتاجة إنترنت أو حزمة عربي أوفلاين"; break;
                case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                    m = "التعرّف مشغول — استنى لحظة وجرّب"; break;
                default:
                    m = "تعذّر السمع — جرّب تاني";
            }
            sendError(m);
        }
    };
}
