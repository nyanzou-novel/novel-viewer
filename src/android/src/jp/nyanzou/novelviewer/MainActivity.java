package jp.nyanzou.novelviewer;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.provider.OpenableColumns;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.MimeTypeMap;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private static final int REQUEST_FILE_CHOOSER = 1001;
    private static final int REQUEST_SAVE_FILE = 1002;
    private static final int REQUEST_NATIVE_PICKER = 1003;

    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private String pendingSaveContent;
    private String currentUrl = "";
    private String pendingPickerKind = "book";
    private boolean pageLoaded = false;
    private boolean isResumed = false;
    private long lastBackPressedAt = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.rgb(44, 62, 80));
        window.setNavigationBarColor(Color.rgb(44, 62, 80));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(44, 62, 80));
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setAllowFileAccessFromFileURLs(false);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setTextZoom(100);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }
        CookieManager.getInstance().setAcceptCookie(true);

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        webView.setWebViewClient(new LocalWebViewClient());
        webView.setWebChromeClient(new ViewerChromeClient());
        webView.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String contentDisposition,
                                        String mimeType, long contentLength) {
                showToast("保存は本棚画面のバックアップ保存から行ってください");
            }
        });

        currentUrl = "https://novelviewer.local/index.html";
        if (savedInstanceState == null || webView.restoreState(savedInstanceState) == null
                || !webView.canGoBack()) {
            webView.loadUrl(currentUrl);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (webView != null) {
            webView.saveState(outState);
        }
    }

    @Override
    protected void onPause() {
        isResumed = false;
        if (webView != null) {
            webView.evaluateJavascript(
                    "window.__persistPosition && window.__persistPosition();", null);
            webView.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        isResumed = true;
        if (webView != null) {
            webView.onResume();
            notifyPickedFileIfReady();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidBridge");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.evaluateJavascript(
                    "window.__handleAndroidBack ? window.__handleAndroidBack() : false",
                    new android.webkit.ValueCallback<String>() {
                        @Override
                        public void onReceiveValue(String value) {
                            if (!"true".equals(value)) {
                                handleBackAfterJs();
                            }
                        }
                    });
            return;
        }
        handleBackAfterJs();
    }

    private void handleBackAfterJs() {
        long now = System.currentTimeMillis();
        if (now - lastBackPressedAt < 2000L) {
            super.onBackPressed();
        } else {
            lastBackPressedAt = now;
            showToast("もう一度戻ると終了します");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_FILE_CHOOSER) {
            if (filePathCallback == null) {
                showToast("ファイル選択を復元できませんでした。もう一度選んでください");
                return;
            }
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null) {
                result = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            }
            filePathCallback.onReceiveValue(result);
            filePathCallback = null;
            return;
        }

        if (requestCode == REQUEST_NATIVE_PICKER) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                copyPickedFile(data.getData());
            }
            return;
        }

        if (requestCode == REQUEST_SAVE_FILE) {
            if (pendingSaveContent == null) {
                pendingSaveContent = readPendingSaveFile();
            }
            if (resultCode != RESULT_OK || data == null || data.getData() == null
                    || pendingSaveContent == null) {
                pendingSaveContent = null;
                deletePendingSaveFile();
                return;
            }
            OutputStream output = null;
            try {
                output = getContentResolver().openOutputStream(data.getData());
                if (output == null) {
                    throw new IllegalStateException("output is null");
                }
                output.write(pendingSaveContent.getBytes("UTF-8"));
                output.flush();
                showToast("バックアップを保存しました");
            } catch (Exception e) {
                showToast("バックアップを保存できませんでした");
            } finally {
                pendingSaveContent = null;
                deletePendingSaveFile();
                if (output != null) {
                    try {
                        output.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        }
    }

    private void copyPickedFile(Uri uri) {
        java.io.InputStream input = null;
        FileOutputStream output = null;
        try {
            String name = "無題";
            Cursor cursor = getContentResolver().query(uri, null, null, null, null);
            if (cursor != null) {
                try {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index >= 0 && cursor.moveToFirst()) {
                        String value = cursor.getString(index);
                        if (value != null && value.length() > 0) name = value;
                    }
                } finally {
                    cursor.close();
                }
            }
            input = getContentResolver().openInputStream(uri);
            if (input == null) throw new IllegalStateException("input is null");
            File picked = new File(getFilesDir(), "picked-file.bin");
            output = new FileOutputStream(picked);
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) >= 0) {
                total += read;
                if (total > 50L * 1024L * 1024L) throw new IllegalStateException("too large");
                output.write(buffer, 0, read);
            }
            output.flush();
            String kind = getSharedPreferences("viewer", MODE_PRIVATE)
                    .getString("pendingPickerKind", pendingPickerKind);
            getSharedPreferences("viewer", MODE_PRIVATE).edit()
                    .putString("pickedName", name)
                    .putString("pickedKind", kind)
                    .putBoolean("pickedReady", true)
                    .apply();
            notifyPickedFileIfReady();
        } catch (Exception e) {
            showToast("選択したファイルを読み込めませんでした");
        } finally {
            if (input != null) try { input.close(); } catch (Exception ignored) {}
            if (output != null) try { output.close(); } catch (Exception ignored) {}
        }
    }

    private void notifyPickedFileIfReady() {
        if (webView == null || !pageLoaded || !isResumed) return;
        SharedPreferences prefs = getSharedPreferences("viewer", MODE_PRIVATE);
        if (!prefs.getBoolean("pickedReady", false)) return;
        prefs.edit().putBoolean("pickedReady", false).apply();
        webView.evaluateJavascript(
                "window.__nativeFilePicked && window.__nativeFilePicked();", null);
    }

    private File pendingSaveFile() {
        return new File(getFilesDir(), "pending-backup.json");
    }

    private void writePendingSaveFile(String content) {
        FileOutputStream output = null;
        try {
            output = new FileOutputStream(pendingSaveFile());
            output.write(content.getBytes("UTF-8"));
        } catch (Exception ignored) {
        } finally {
            if (output != null) {
                try { output.close(); } catch (Exception ignored) {}
            }
        }
    }

    private String readPendingSaveFile() {
        File file = pendingSaveFile();
        if (!file.exists() || file.length() > 50L * 1024L * 1024L) {
            return null;
        }
        FileInputStream input = null;
        try {
            byte[] bytes = new byte[(int) file.length()];
            input = new FileInputStream(file);
            int offset = 0;
            while (offset < bytes.length) {
                int read = input.read(bytes, offset, bytes.length - offset);
                if (read < 0) break;
                offset += read;
            }
            return new String(bytes, 0, offset, "UTF-8");
        } catch (Exception e) {
            return null;
        } finally {
            if (input != null) {
                try { input.close(); } catch (Exception ignored) {}
            }
        }
    }

    private void deletePendingSaveFile() {
        try { pendingSaveFile().delete(); } catch (Exception ignored) {}
    }

    private boolean isTrustedPage() {
        return currentUrl != null && currentUrl.startsWith("https://novelviewer.local/index.html");
    }

    private void showToast(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    public class AndroidBridge {
        @JavascriptInterface
        public String getClipboardText() {
            if (!isTrustedPage()) return "";
            try {
                ClipboardManager clipboard =
                        (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (clipboard == null || !clipboard.hasPrimaryClip()) {
                    return "";
                }
                ClipData clip = clipboard.getPrimaryClip();
                if (clip == null || clip.getItemCount() == 0) {
                    return "";
                }
                CharSequence text = clip.getItemAt(0).coerceToText(MainActivity.this);
                return text == null ? "" : text.toString();
            } catch (Exception e) {
                return "";
            }
        }

        @JavascriptInterface
        public void openFilePicker(final String kind) {
            if (!isTrustedPage()) return;
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    pendingPickerKind = "backup".equals(kind) ? "backup" : "book";
                    getSharedPreferences("viewer", MODE_PRIVATE).edit()
                            .putString("pendingPickerKind", pendingPickerKind).apply();
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("*/*");
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        startActivityForResult(intent, REQUEST_NATIVE_PICKER);
                    } catch (Exception e) {
                        showToast("ファイル選択を開けませんでした");
                    }
                }
            });
        }

        @JavascriptInterface
        public void saveTextFile(final String fileName, final String content) {
            if (!isTrustedPage() || content == null || content.length() > 50 * 1024 * 1024) return;
            writePendingSaveFile(content);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    pendingSaveContent = content;
                    Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("application/json");
                    intent.putExtra(Intent.EXTRA_TITLE, fileName);
                    try {
                        startActivityForResult(intent, REQUEST_SAVE_FILE);
                    } catch (Exception e) {
                        pendingSaveContent = null;
                        showToast("保存先を選べませんでした");
                    }
                }
            });
        }
    }

    private class LocalWebViewClient extends WebViewClient {
        // API 24以降で呼ばれる。コンパイル用SDKが23のため@Overrideは付けない。
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return handleUrl(request.getUrl());
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, String url) {
            return handleUrl(Uri.parse(url));
        }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            return serveAsset(request.getUrl());
        }

        @Override
        @SuppressWarnings("deprecation")
        public WebResourceResponse shouldInterceptRequest(WebView view, String url) {
            return serveAsset(Uri.parse(url));
        }

        private WebResourceResponse serveAsset(Uri uri) {
            if (uri == null || !"novelviewer.local".equals(uri.getHost())) {
                return null;
            }
            String path = uri.getPath();
            if (path == null || path.contains("..")) {
                return new WebResourceResponse("text/plain", "UTF-8", null);
            }
            if ("/picked-file".equals(path)) {
                try {
                    return new WebResourceResponse("application/octet-stream", null,
                            new FileInputStream(new File(getFilesDir(), "picked-file.bin")));
                } catch (Exception e) {
                    return new WebResourceResponse("text/plain", "UTF-8", null);
                }
            }
            if ("/picked-file-meta".equals(path)) {
                SharedPreferences prefs = getSharedPreferences("viewer", MODE_PRIVATE);
                String name = prefs.getString("pickedName", "無題");
                String kind = prefs.getString("pickedKind", "book");
                String json;
                try {
                    json = new org.json.JSONObject()
                            .put("name", name).put("kind", kind).toString();
                } catch (Exception e) {
                    json = "{\"name\":\"無題\",\"kind\":\"book\"}";
                }
                return new WebResourceResponse("application/json", "UTF-8",
                        new java.io.ByteArrayInputStream(json.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            }
            if ("/".equals(path)) path = "/index.html";
            String assetPath = path.startsWith("/") ? path.substring(1) : path;
            String mime = "application/octet-stream";
            if (assetPath.endsWith(".html")) mime = "text/html";
            else if (assetPath.endsWith(".js") || assetPath.endsWith(".mjs")) mime = "text/javascript";
            else if (assetPath.endsWith(".css")) mime = "text/css";
            else if (assetPath.endsWith(".json") || assetPath.endsWith(".webmanifest")) mime = "application/json";
            else if (assetPath.endsWith(".png")) mime = "image/png";
            else if (assetPath.endsWith(".txt")) mime = "text/plain";
            try {
                return new WebResourceResponse(mime, "UTF-8", getAssets().open(assetPath));
            } catch (Exception e) {
                return new WebResourceResponse("text/plain", "UTF-8", null);
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            super.onPageFinished(view, url);
            pageLoaded = true;
            notifyPickedFileIfReady();
        }

        @Override
        public void onPageStarted(WebView view, String url, android.graphics.Bitmap favicon) {
            currentUrl = url == null ? "" : url;
            super.onPageStarted(view, url, favicon);
        }

        private boolean handleUrl(Uri uri) {
            String url = uri == null ? "" : uri.toString();
            if (url.startsWith("https://novelviewer.local/")) {
                currentUrl = url;
                return false;
            }
            String scheme = uri == null ? "" : uri.getScheme();
            if ("https".equals(scheme) || "http".equals(scheme) || "mailto".equals(scheme)) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception e) {
                    showToast("リンクを開けませんでした");
                }
            }
            return true;
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request,
                                    WebResourceError error) {
            super.onReceivedError(view, request, error);
            if (request.isForMainFrame()) {
                showToast("画面を読み込めませんでした");
            }
        }
    }

    private class ViewerChromeClient extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> callback,
                                         FileChooserParams params) {
            if (filePathCallback != null) {
                filePathCallback.onReceiveValue(null);
            }
            filePathCallback = callback;

            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            ArrayList<String> mimeTypes = new ArrayList<String>();
            String[] acceptTypes = params.getAcceptTypes();
            if (acceptTypes != null) {
                for (String acceptType : acceptTypes) {
                    if (acceptType == null) {
                        continue;
                    }
                    String value = acceptType.trim().toLowerCase();
                    if (value.length() == 0) {
                        continue;
                    }
                    if (value.contains("/")) {
                        mimeTypes.add(value);
                    } else {
                        String extension = value.startsWith(".") ? value.substring(1) : value;
                        String mimeType = MimeTypeMap.getSingleton()
                                .getMimeTypeFromExtension(extension);
                        if (mimeType != null && !mimeTypes.contains(mimeType)) {
                            mimeTypes.add(mimeType);
                        }
                    }
                }
            }
            if (!mimeTypes.contains("application/octet-stream")) {
                mimeTypes.add("application/octet-stream");
            }
            if (!mimeTypes.isEmpty()) {
                intent.putExtra(Intent.EXTRA_MIME_TYPES,
                        mimeTypes.toArray(new String[mimeTypes.size()]));
            }

            try {
                startActivityForResult(intent, REQUEST_FILE_CHOOSER);
                return true;
            } catch (Exception e) {
                filePathCallback = null;
                showToast("ファイル選択を開けませんでした");
                return false;
            }
        }

        @Override
        public boolean onJsAlert(WebView view, String url, String message,
                                 final JsResult result) {
            new AlertDialog.Builder(MainActivity.this)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    result.confirm();
                                }
                            })
                    .setOnCancelListener(new DialogInterface.OnCancelListener() {
                        @Override
                        public void onCancel(DialogInterface dialog) {
                            result.cancel();
                        }
                    })
                    .show();
            return true;
        }

        @Override
        public boolean onJsConfirm(WebView view, String url, String message,
                                   final JsResult result) {
            new AlertDialog.Builder(MainActivity.this)
                    .setMessage(message)
                    .setPositiveButton(android.R.string.ok,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    result.confirm();
                                }
                            })
                    .setNegativeButton(android.R.string.cancel,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    result.cancel();
                                }
                            })
                    .setOnCancelListener(new DialogInterface.OnCancelListener() {
                        @Override
                        public void onCancel(DialogInterface dialog) {
                            result.cancel();
                        }
                    })
                    .show();
            return true;
        }

        @Override
        public boolean onJsPrompt(WebView view, String url, String message,
                                  String defaultValue, final JsPromptResult result) {
            final EditText input = new EditText(MainActivity.this);
            input.setSingleLine(true);
            input.setText(defaultValue == null ? "" : defaultValue);
            input.setSelection(input.getText().length());
            new AlertDialog.Builder(MainActivity.this)
                    .setMessage(message)
                    .setView(input)
                    .setPositiveButton(android.R.string.ok,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    result.confirm(input.getText().toString());
                                }
                            })
                    .setNegativeButton(android.R.string.cancel,
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface dialog, int which) {
                                    result.cancel();
                                }
                            })
                    .setOnCancelListener(new DialogInterface.OnCancelListener() {
                                @Override
                                public void onCancel(DialogInterface dialog) {
                                    result.cancel();
                                }
                            })
                    .show();
            return true;
        }
    }
}
