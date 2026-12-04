package com.donyayekoochoolooha;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int FILE_PICKER_REQUEST = 2011;
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private TextToSpeech textToSpeech;
    private TextToSpeech englishToSpeech;
    private volatile boolean ttsReady = false;
    private volatile boolean ttsFailed = false;
    private volatile boolean englishTtsReady = false;
    private volatile boolean englishTtsFailed = false;
    private String pendingSpeech;
    private String pendingLanguage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.setBackgroundColor(0xFFFFF8E9);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        settings.setSupportMultipleWindows(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }

        textToSpeech = new TextToSpeech(this, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            ttsFailed = !ttsReady;
            android.util.Log.i("LittleWorldTTS", "TinyAva Persian TTS init status=" + status);
            flushPendingSpeech();
        }, getPackageName());

        // Both Persian and English are synthesized by the bundled TinyAva engine.
        englishToSpeech = new TextToSpeech(this, status -> {
            englishTtsReady = status == TextToSpeech.SUCCESS;
            englishTtsFailed = !englishTtsReady;
            android.util.Log.i("LittleWorldTTS", "TinyAva English init status=" + status);
            flushPendingSpeech();
        }, getPackageName());

        webView.addJavascriptInterface(new AppBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return routeUrl(request.getUrl());
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = callback;
                Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                picker.addCategory(Intent.CATEGORY_OPENABLE);
                picker.setType("application/json");
                try {
                    startActivityForResult(picker, FILE_PICKER_REQUEST);
                    return true;
                } catch (Exception error) {
                    filePathCallback = null;
                    Toast.makeText(MainActivity.this, "انتخاب فایل ممکن نشد.", Toast.LENGTH_SHORT).show();
                    return false;
                }
            }
        });

        if (savedInstanceState != null) webView.restoreState(savedInstanceState);
        else webView.loadUrl("file:///android_asset/index.html");
    }

    private boolean routeUrl(Uri uri) {
        String scheme = uri.getScheme();
        if ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, uri));
            } catch (Exception error) {
                Toast.makeText(this, "مرورگر برای باز کردن پیوند پیدا نشد.", Toast.LENGTH_SHORT).show();
            }
            return true;
        }
        if ("file".equalsIgnoreCase(scheme)) {
            String path = uri.getPath();
            return path == null || !path.startsWith("/android_asset/");
        }
        return !"about".equalsIgnoreCase(scheme);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_PICKER_REQUEST && filePathCallback != null) {
            Uri selected = resultCode == RESULT_OK && data != null ? data.getData() : null;
            filePathCallback.onReceiveValue(selected == null ? null : new Uri[]{selected});
            filePathCallback = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (webView != null) webView.saveState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (filePathCallback != null) {
            filePathCallback.onReceiveValue(null);
            filePathCallback = null;
        }
        if (textToSpeech != null) {
            textToSpeech.stop();
            textToSpeech.shutdown();
            textToSpeech = null;
            ttsReady = false;
            ttsFailed = true;
        }
        if (englishToSpeech != null) {
            englishToSpeech.stop();
            englishToSpeech.shutdown();
            englishToSpeech = null;
            englishTtsReady = false;
            englishTtsFailed = true;
        }
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidBridge");
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    public final class AppBridge {
        @JavascriptInterface
        public boolean speakText(String text, String languageTag) {
            if (text == null || text.trim().isEmpty()) return false;
            String language = languageTag == null ? "fa-IR" : languageTag;
            boolean english = language.toLowerCase(Locale.ROOT).startsWith("en");
            boolean ready = english ? englishTtsReady : ttsReady;
            boolean failed = english ? englishTtsFailed : ttsFailed;
            if (failed) return false;
            if (!ready) {
                synchronized (AppBridge.class) {
                    pendingSpeech = text;
                    pendingLanguage = language;
                }
                return true;
            }
            speakNative(text, language);
            return true;
        }

        @JavascriptInterface
        public void setSpeechAgeBand(int ageBand) {
            try {
                ((com.donyayekoochoolooha.tts.TinyAvaApp) getApplication())
                        .setSpeechAgeBand(ageBand);
            } catch (Exception error) {
                android.util.Log.w("LittleWorldTTS", "Cannot update speech age band", error);
            }
        }

        @JavascriptInterface
        public void setSpeechRate(float rate) {
            float safeRate = Math.max(0.65f, Math.min(1.15f, rate));
            runOnUiThread(() -> {
                if (textToSpeech != null && ttsReady) textToSpeech.setSpeechRate(safeRate);
                if (englishToSpeech != null && englishTtsReady) englishToSpeech.setSpeechRate(safeRate);
            });
        }

        @JavascriptInterface
        public void setPersianVoice(String voiceName) {
            runOnUiThread(() -> {
                try {
                    com.donyayekoochoolooha.tts.TinyAvaApp app =
                            (com.donyayekoochoolooha.tts.TinyAvaApp) getApplication();
                    com.donyayekoochoolooha.tts.data.AvaPersianVoice selected =
                            "MANA".equalsIgnoreCase(voiceName)
                                    ? com.donyayekoochoolooha.tts.data.AvaPersianVoice.MANA
                                    : com.donyayekoochoolooha.tts.data.AvaPersianVoice.PARISA;
                    app.getSettingsStore().update(current -> current.copy(selected, current.getSpeed(),
                            current.getPitchSemitones(), current.getPitchRange(), current.getConvertNumbers(),
                            current.getEnableEnglishVoice(), current.getConvertEnglishUi(),
                            current.getEnablePhraseCache(), current.getThemeMode(), current.getCustomDictionary()));
                } catch (Exception error) {
                    android.util.Log.e("LittleWorldTTS", "Cannot save Persian voice preference", error);
                }
            });
        }

        @JavascriptInterface
        public String getSpeechStatus() {
            if (ttsReady && englishTtsReady && textToSpeech != null && englishToSpeech != null) return "ready";
            return (ttsFailed || englishTtsFailed) ? "unavailable" : "initializing";
        }

        @JavascriptInterface
        public void requestInstallTtsData() {
            runOnUiThread(() -> {
                try {
                    Intent install = new Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA);
                    if (install.resolveActivity(getPackageManager()) != null) startActivity(install);
                    else Toast.makeText(MainActivity.this, "تنظیمات نصب صدای گفتار در این دستگاه پیدا نشد.", Toast.LENGTH_LONG).show();
                } catch (Exception error) {
                    Toast.makeText(MainActivity.this, "باز کردن نصب صدای گفتار ممکن نشد.", Toast.LENGTH_LONG).show();
                }
            });
        }

        @JavascriptInterface
        public void stopSpeaking() {
            synchronized (AppBridge.class) {
                pendingSpeech = null;
                pendingLanguage = null;
            }
            runOnUiThread(() -> {
                if (textToSpeech != null) textToSpeech.stop();
                if (englishToSpeech != null) englishToSpeech.stop();
            });
        }

        @JavascriptInterface
        public void printPage() {
            runOnUiThread(() -> {
                PrintManager printManager = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                if (printManager == null || webView == null) {
                    Toast.makeText(MainActivity.this, "چاپ در این دستگاه در دسترس نیست.", Toast.LENGTH_SHORT).show();
                    return;
                }
                String jobName = getString(com.donyayekoochoolooha.R.string.app_name);
                PrintDocumentAdapter adapter = webView.createPrintDocumentAdapter(jobName);
                PrintAttributes attributes = new PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                        .build();
                printManager.print(jobName, adapter, attributes);
            });
        }

        @JavascriptInterface
        public void shareJson(String json, String filename) {
            runOnUiThread(() -> shareBackup(json, filename));
        }
    }

    private void flushPendingSpeech() {
        String queuedText;
        String queuedLanguage;
        synchronized (AppBridge.class) {
            if (pendingSpeech == null) return;
            boolean english = pendingLanguage != null && pendingLanguage.toLowerCase(Locale.ROOT).startsWith("en");
            if (english ? !englishTtsReady : !ttsReady) return;
            queuedText = pendingSpeech;
            queuedLanguage = pendingLanguage;
            pendingSpeech = null;
            pendingLanguage = null;
        }
        speakNative(queuedText, queuedLanguage);
    }

    private void speakNative(String text, String languageTag) {
        runOnUiThread(() -> {
            if (isFinishing()) return;
            boolean english = languageTag != null && languageTag.toLowerCase(Locale.ROOT).startsWith("en");
            TextToSpeech engine = english ? englishToSpeech : textToSpeech;
            boolean ready = english ? englishTtsReady : ttsReady;
            if (engine == null || !ready) return;
            try {
                Locale locale = Locale.forLanguageTag(languageTag == null ? "fa-IR" : languageTag);
                int availability = engine.setLanguage(locale);
                android.util.Log.i("LittleWorldTTS", (english ? "System" : "AvaCore") + " setLanguage(" + locale + ")=" + availability);
                if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
                    String languageName = english ? "انگلیسی" : "فارسی";
                    Toast.makeText(MainActivity.this,
                            "صدای " + languageName + " در موتور انتخاب‌شده نصب یا پشتیبانی نمی‌شود. موتور گفتار دستگاه و داده زبان را بررسی کنید.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                int result;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "little-world-" + (english ? "english" : "persian"));
                } else {
                    //noinspection deprecation
                    result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null);
                }
                if (result == TextToSpeech.ERROR) {
                    Toast.makeText(MainActivity.this, "موتور گفتار نتوانست صدا را پخش کند.", Toast.LENGTH_LONG).show();
                }
            } catch (Exception error) {
                android.util.Log.e("LittleWorldTTS", "Speech playback failed", error);
                Toast.makeText(MainActivity.this, "پخش صدا انجام نشد.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void shareBackup(String json, String filename) {
        try {
            File directory = new File(getCacheDir(), "shared");
            if (!directory.exists() && !directory.mkdirs()) throw new IllegalStateException("Cannot create backup directory");
            String safeName = (filename == null ? "little-world-backup.json" : filename).replaceAll("[^A-Za-z0-9._-]", "_");
            if (!safeName.toLowerCase().endsWith(".json")) safeName += ".json";
            File file = new File(directory, safeName);
            try (FileOutputStream output = new FileOutputStream(file)) {
                output.write((json == null ? "" : json).getBytes(StandardCharsets.UTF_8));
            }
            Uri contentUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/json");
            share.putExtra(Intent.EXTRA_STREAM, contentUri);
            share.setClipData(ClipData.newUri(getContentResolver(), "JSON backup", contentUri));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(share, "ذخیره یا اشتراک‌گذاری نسخه پشتیبان"));
        } catch (Exception error) {
            Toast.makeText(this, "ساخت فایل پشتیبان ممکن نشد.", Toast.LENGTH_LONG).show();
        }
    }
}
