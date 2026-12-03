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
    private volatile boolean ttsReady = false;
    private volatile boolean ttsFailed = false;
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
            android.util.Log.i("LittleWorldTTS", "AvaCore init status=" + status);
            if (ttsReady) {
                String queuedText;
                String queuedLanguage;
                synchronized (AppBridge.class) {
                    queuedText = pendingSpeech;
                    queuedLanguage = pendingLanguage;
                    pendingSpeech = null;
                    pendingLanguage = null;
                }
                if (queuedText != null) speakNative(queuedText, queuedLanguage);
            }
        }, "com.github.opscalehub.avacore");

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
            if (text == null || text.trim().isEmpty() || ttsFailed) return false;
            String language = languageTag == null ? "fa-IR" : languageTag;
            if (!ttsReady || textToSpeech == null) {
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
        public String getSpeechStatus() {
            if (ttsReady && textToSpeech != null) return "ready";
            return ttsFailed ? "unavailable" : "initializing";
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
            runOnUiThread(() -> { if (textToSpeech != null) textToSpeech.stop(); });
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

    private void speakNative(String text, String languageTag) {
        runOnUiThread(() -> {
            if (textToSpeech == null || !ttsReady || isFinishing()) return;
            try {
                Locale locale = Locale.forLanguageTag(languageTag == null ? "fa-IR" : languageTag);
                int availability = textToSpeech.setLanguage(locale);
                android.util.Log.i("LittleWorldTTS", "AvaCore setLanguage(" + locale + ")=" + availability);
                if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
                    Toast.makeText(MainActivity.this,
                            "صدای " + locale.getDisplayLanguage(new Locale("fa")) + " نصب نیست. از دکمه بررسی صدا، نصب داده گفتار را انجام دهید.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                int result;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    result = textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, "little-world-voice");
                } else {
                    //noinspection deprecation
                    result = textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null);
                }
                if (result == TextToSpeech.ERROR) {
                    Toast.makeText(MainActivity.this, "موتور گفتار نتوانست صدا را پخش کند.", Toast.LENGTH_LONG).show();
                }
            } catch (Exception error) {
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
