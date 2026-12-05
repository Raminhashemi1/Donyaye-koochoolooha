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
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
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
    // Lazy single bilingual TTS instance: do not bind speech services during cold start.
    private TextToSpeech textToSpeech;
    private volatile boolean ttsReady = false;
    private volatile boolean ttsFailed = false;
    private volatile boolean ttsInitializing = false;
    private volatile float speechRate = 1.0f;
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

        // TTS is initialized only after the user requests speech, not during app launch.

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
                String[] acceptedTypes = params == null ? new String[0] : params.getAcceptTypes();
                java.util.LinkedHashSet<String> mimeTypes = new java.util.LinkedHashSet<>();
                if (acceptedTypes != null) {
                    for (String type : acceptedTypes) {
                        if (type != null && !type.trim().isEmpty()) mimeTypes.add(type.trim());
                    }
                }
                if (mimeTypes.isEmpty()) {
                    picker.setType("*/*");
                } else if (mimeTypes.size() == 1) {
                    picker.setType(mimeTypes.iterator().next());
                } else {
                    picker.setType("*/*");
                    picker.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes.toArray(new String[0]));
                }
                picker.putExtra(Intent.EXTRA_LOCAL_ONLY, true);
                picker.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, false);
                picker.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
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
            if (selected == null && resultCode == RESULT_OK && data != null && data.getClipData() != null
                    && data.getClipData().getItemCount() > 0) {
                selected = data.getClipData().getItemAt(0).getUri();
            }
            if (selected != null && data != null
                    && (data.getFlags() & Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION) != 0) {
                try {
                    getContentResolver().takePersistableUriPermission(selected,
                            data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION));
                } catch (SecurityException error) {
                    android.util.Log.w("LittleWorldFiles", "Provider did not grant persistable image access", error);
                }
            }
            android.util.Log.i("LittleWorldFiles", "WebView file selection result=" + resultCode + ", uriSelected=" + (selected != null));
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
        ttsInitializing = false;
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
            if (ttsFailed) retrySpeechEngine();
            synchronized (AppBridge.class) {
                pendingSpeech = text;
                pendingLanguage = language;
            }
            reportSpeechState("queued");
            ensureTtsInitialized();
            if (ttsReady) flushPendingSpeech();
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
            speechRate = safeRate;
            runOnUiThread(() -> {
                if (textToSpeech != null && ttsReady) textToSpeech.setSpeechRate(safeRate);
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
        public void retrySpeechEngine() {
            runOnUiThread(() -> {
                if (ttsInitializing || isFinishing() || isDestroyed()) return;
                if (textToSpeech != null) {
                    try { textToSpeech.stop(); textToSpeech.shutdown(); } catch (Exception ignored) {}
                    textToSpeech = null;
                }
                ttsReady = false;
                ttsFailed = false;
                ttsInitializing = false;
                reportSpeechState("initializing");
                ensureTtsInitialized();
            });
        }

        @JavascriptInterface
        public String getSpeechStatus() {
            if (ttsReady && textToSpeech != null) return "ready";
            return ttsFailed ? "unavailable" : (ttsInitializing ? "initializing" : "not_started");
        }

        @JavascriptInterface
        public void stopSpeaking() {
            synchronized (AppBridge.class) {
                pendingSpeech = null;
                pendingLanguage = null;
            }
            runOnUiThread(() -> {
                if (textToSpeech != null) textToSpeech.stop();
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

    private void ensureTtsInitialized() {
        runOnUiThread(() -> {
            if (ttsInitializing || ttsReady || ttsFailed || isFinishing() || isDestroyed()) return;
            ttsInitializing = true;
            try {
                textToSpeech = new TextToSpeech(MainActivity.this, status -> {
                    ttsInitializing = false;
                    ttsReady = status == TextToSpeech.SUCCESS;
                    ttsFailed = !ttsReady;
                    android.util.Log.i("LittleWorldTTS", "TinyAva lazy init status=" + status);
                    if (ttsReady) {
                        textToSpeech.setSpeechRate(speechRate);
                        textToSpeech.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                            @Override public void onStart(String utteranceId) { reportSpeechState("started"); }
                            @Override public void onDone(String utteranceId) { reportSpeechState("done"); }
                            @Override public void onError(String utteranceId) {
                                android.util.Log.e("LittleWorldTTS", "Utterance failed: " + utteranceId);
                                reportSpeechState("synthesis_error");
                            }
                            @Override public void onError(String utteranceId, int errorCode) {
                                android.util.Log.e("LittleWorldTTS", "Utterance failed: " + utteranceId + ", code=" + errorCode);
                                reportSpeechState("synthesis_error");
                            }
                        });
                        reportSpeechState("ready");
                        flushPendingSpeech();
                    } else {
                        reportSpeechState("engine_error");
                        android.util.Log.e("LittleWorldTTS", "Bundled TinyAva TTS initialization failed: " + status);
                    }
                }, getPackageName());
            } catch (Throwable error) {
                ttsInitializing = false;
                ttsFailed = true;
                android.util.Log.e("LittleWorldTTS", "Could not initialize bundled TinyAva TTS", error);
                reportSpeechState("engine_error");
            }
        });
    }

    private void reportSpeechState(String state) {
        runOnUiThread(() -> {
            if (webView != null) {
                webView.evaluateJavascript("window.onNativeSpeechStatus && window.onNativeSpeechStatus('" + state + "')", null);
            }
        });
    }

    private void flushPendingSpeech() {
        String queuedText;
        String queuedLanguage;
        synchronized (AppBridge.class) {
            if (pendingSpeech == null) return;
            if (!ttsReady || textToSpeech == null) return;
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
            TextToSpeech engine = textToSpeech;
            if (engine == null || !ttsReady) return;
            try {
                engine.setSpeechRate(speechRate);
                Locale locale = Locale.forLanguageTag(languageTag == null ? "fa-IR" : languageTag);
                int availability = engine.setLanguage(locale);
                android.util.Log.i("LittleWorldTTS", "TinyAva setLanguage(" + locale + ")=" + availability);
                if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
                    String languageName = languageTag != null && languageTag.toLowerCase(Locale.ROOT).startsWith("en") ? "انگلیسی" : "فارسی";
                    reportSpeechState("language_error");
                    Toast.makeText(MainActivity.this,
                            "مدل گفتار داخلی برای زبان " + languageName + " در دسترس نیست.",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                String voiceName;
                if (languageTag != null && languageTag.toLowerCase(Locale.ROOT).startsWith("en")) {
                    voiceName = "en-US-maya-local";
                } else {
                    com.donyayekoochoolooha.tts.data.AvaPersianVoice selected =
                            ((com.donyayekoochoolooha.tts.TinyAvaApp) getApplication()).getSettingsStore().getState().getValue().getPersianVoice();
                    voiceName = selected == com.donyayekoochoolooha.tts.data.AvaPersianVoice.MANA
                            ? "fa-IR-mana-local" : "fa-IR-parisa-local";
                }
                Voice selectedVoice = null;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    if (engine.getVoices() != null) {
                        for (Voice candidate : engine.getVoices()) {
                            if (voiceName.equals(candidate.getName())) { selectedVoice = candidate; break; }
                        }
                    }
                    // If the framework's voice-list snapshot is stale, request only the
                    // exact bundled female voice name. TinyAvaTtsService validates it;
                    // never fall back to an arbitrary device/default (possibly male) voice.
                    if (selectedVoice == null) {
                        Locale selectedLocale = voiceName.startsWith("en-") ? Locale.US : Locale.forLanguageTag("fa-IR");
                        selectedVoice = new Voice(voiceName, selectedLocale, Voice.QUALITY_VERY_HIGH,
                                Voice.LATENCY_VERY_LOW, false, java.util.Collections.emptySet());
                    }
                }
                if (selectedVoice == null || engine.setVoice(selectedVoice) == TextToSpeech.ERROR) {
                    android.util.Log.e("LittleWorldTTS", "Required bundled voice is unavailable: " + voiceName);
                    reportSpeechState("voice_missing");
                    return;
                }
                android.util.Log.i("LittleWorldTTS", "Selected bundled female voice: " + voiceName);
                int result;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "little-world-" + (languageTag != null && languageTag.toLowerCase(Locale.ROOT).startsWith("en") ? "english" : "persian"));
                } else {
                    //noinspection deprecation
                    result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null);
                }
                if (result == TextToSpeech.ERROR) {
                    reportSpeechState("synthesis_error");
                    Toast.makeText(MainActivity.this, "موتور گفتار نتوانست صدا را پخش کند.", Toast.LENGTH_LONG).show();
                }
            } catch (Exception error) {
                android.util.Log.e("LittleWorldTTS", "Speech playback failed", error);
                reportSpeechState("synthesis_error");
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
