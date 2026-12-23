package com.terrariaeditor.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Locale;

import rikka.shizuku.Shizuku;

/**
 * One full-screen WebView hosts the offline editor UI. Native code owns the
 * game-folder/repository access (Shizuku or SAF), the save parser/validation
 * and the Shizuku permission listeners. No remote web content is loaded.
 */
public final class MainActivity extends Activity {
    static final String PREFS_NAME = "terraria_editor_prefs";
    private static final String TAG = "TerrariaEditor";
    private static final int REQ_OPEN = 4101;
    private static final int REQ_SAVE = 4102;
    private static final int REQ_TREE = 4103;
    private static final String HOME_URL = "file:///android_asset/index.html";
    private static final int DARK_BACKGROUND = Color.rgb(7, 17, 15);
    private static final int LIGHT_BACKGROUND = Color.rgb(247, 248, 245);

    private WebView webView;
    private FrameLayout root;
    private EditorBridge bridge;
    private boolean pageReady;
    private Handler mainHandler;
    private Shizuku.OnBinderReceivedListener binderReceivedListener;
    private Shizuku.OnBinderDeadListener binderDeadListener;
    private Shizuku.OnRequestPermissionResultListener permissionResultListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureWindow();

        root = new FrameLayout(this);
        root.setBackgroundColor(DARK_BACKGROUND);
        webView = new WebView(this);
        webView.setBackgroundColor(DARK_BACKGROUND);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        // The page itself is a file:// document; allow it to load the local
        // item-sprite PNG/GIF subresources from /android_asset. Network loads
        // stay blocked and universal access stays disabled.
        settings.setAllowFileAccessFromFileURLs(true);
        settings.setAllowUniversalAccessFromFileURLs(false);
        settings.setBlockNetworkLoads(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setTextZoom(100);
        WebView.setWebContentsDebuggingEnabled(true);

        bridge = new EditorBridge(this);
        webView.addJavascriptInterface(bridge, "TerrariaNative");
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true; // The editor is fully offline; never navigate away to a URL.
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (uri != null && "https".equals(uri.getScheme())
                        && "appassets.local".equals(uri.getHost())) {
                    String path = uri.getPath();
                    if (path != null && (path.startsWith("/spr_") || path.startsWith("/buff_") || path.startsWith("/tab_") || path.equals("/guide_placeholder.png") || path.equals("/save_floppy.png"))) {
                        String name = path.substring(1);
                        String lower = name.toLowerCase(Locale.ROOT);
                        boolean png = lower.endsWith(".png");
                        boolean gif = lower.endsWith(".gif");
                        boolean sprite = (png || gif) && name.matches("spr_[0-9]{1,4}\\.(png|gif)");
                        boolean buffIcon = png && name.matches("buff_[0-9]{1,4}\\.png");
                        boolean tabIcon = png && name.matches("tab_[a-z]+\\.png");
                        boolean guidePlaceholder = png && "guide_placeholder.png".equals(name);
                        boolean saveFloppy = png && "save_floppy.png".equals(name);
                        if (!name.contains("..") && (sprite || buffIcon || tabIcon || guidePlaceholder || saveFloppy)) {
                            try {
                                InputStream in = getAssets().open(name);
                                WebResourceResponse response = new WebResourceResponse(
                                        gif ? "image/gif" : "image/png", null, in);
                                HashMap<String, String> headers = new HashMap<>();
                                headers.put("Cache-Control", "public, max-age=31536000, immutable");
                                headers.put("Access-Control-Allow-Origin", "*");
                                response.setResponseHeaders(headers);
                                return response;
                            } catch (IOException e) {
                                Log.w(TAG, "Sprite asset missing: " + name, e);
                            }
                        }
                    }
                    return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found",
                            null, new ByteArrayInputStream(new byte[0]));
                }
                return super.shouldInterceptRequest(view, request);
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage message) {
                Log.d(TAG, "JS " + message.messageLevel() + " @" + message.sourceId()
                        + ":" + message.lineNumber() + " — " + message.message());
                return true;
            }
        });
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
        applyInsets(root);
        applyThemeChrome(isInitialDark());
        registerShizukuListeners();
        // Always start from the native session. If Android recreated this
        // Activity after killing the process, the in-memory editor session is
        // gone as well; restoring an old WebView page would show stale fields.
        // Configuration changes are handled by android:configChanges.
        webView.loadUrl(HOME_URL);
    }

    private void registerShizukuListeners() {
        mainHandler = new Handler(Looper.getMainLooper());
        binderReceivedListener = () -> {
            if (bridge != null) bridge.onShizukuStateChanged();
        };
        binderDeadListener = () -> {
            if (bridge != null) bridge.onShizukuStateChanged();
        };
        permissionResultListener = (requestCode, grantResult) -> {
            if (bridge != null) {
                bridge.onShizukuPermissionResult(grantResult == PackageManager.PERMISSION_GRANTED);
            }
        };
        try {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener, mainHandler);
            Shizuku.addBinderDeadListener(binderDeadListener, mainHandler);
            Shizuku.addRequestPermissionResultListener(permissionResultListener, mainHandler);
        } catch (Throwable t) {
            Log.w(TAG, "Shizuku listener registration failed", t);
        }
    }

    private boolean isInitialDark() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, 0);
        String pref = prefs.getString("theme", "system");
        if ("dark".equals(pref)) return true;
        if ("light".equals(pref)) return false;
        int mode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    private void configureWindow() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
            window.setStatusBarContrastEnforced(false);
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
    }

    /** Applies the chosen light/dark theme to system bars and WebView chrome. */
    public void applyThemeChrome(boolean dark) {
        int bg = dark ? DARK_BACKGROUND : LIGHT_BACKGROUND;
        Window window = getWindow();
        window.setStatusBarColor(bg);
        window.setNavigationBarColor(bg);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        decor.setSystemUiVisibility(flags);
        if (root != null) root.setBackgroundColor(bg);
        if (webView != null) webView.setBackgroundColor(bg);
    }

    private void applyInsets(View insetRoot) {
        // Android 15 enforces edge-to-edge for apps targeting API 35 regardless
        // of target SDK. Older releases already fit the content view.
        if (Build.VERSION.SDK_INT >= 35) {
            insetRoot.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.ime());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                return insets;
            });
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyThemeChrome(isInitialDark());
        if (bridge != null) bridge.onThemeConfigChanged();
    }

    public void launchOpenPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_LOCAL_ONLY, true);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_OPEN);
        } catch (Exception e) {
            dispatchNativeError("无法打开系统文件选择器：" + e.getMessage());
        }
    }

    public void launchSavePicker(String suggestedName) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(Intent.EXTRA_TITLE, suggestedName);
        try {
            startActivityForResult(intent, REQ_SAVE);
        } catch (Exception e) {
            dispatchNativeError("无法打开系统保存对话框：" + e.getMessage());
        }
    }

    public void launchFolderPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_TREE);
        } catch (Exception e) {
            dispatchNativeError("无法打开文件夹选择器：" + e.getMessage());
        }
    }

    public void openShizukuManager() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(ShizukuShell.SHIZUKU_PACKAGE);
            if (launch != null) {
                startActivity(launch);
            } else {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://shizuku.rikka.app/download/")));
            }
        } catch (Exception e) {
            dispatchNativeError("无法打开 Shizuku：" + e.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_OPEN) {
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception e) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {
                }
            }
            handleOpenUri(uri);
        } else if (requestCode == REQ_SAVE) {
            handleSaveUri(uri, data);
        } else if (requestCode == REQ_TREE) {
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Exception e) {
                try {
                    getContentResolver().takePersistableUriPermission(uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {
                }
            }
            bridge.onFolderPicked(uri);
        }
    }

    private void handleOpenUri(Uri uri) {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IOException("无法读取所选文件。");
            }
            byte[] file = readLimited(in, 8 * 1024 * 1024);
            String name = queryDisplayName(uri, "player.plr");
            bridge.onFilePicked(file, name, uri.toString());
        } catch (Exception e) {
            Log.w(TAG, "Open failed", e);
            dispatchNativeError("打开存档失败：" + safeMessage(e));
        }
    }

    private void handleSaveUri(Uri uri, Intent data) {
        String name = null;
        try {
            name = queryDisplayName(uri, "player-edited.plr");
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) {
                    throw new IOException("无法打开输出文件。");
                }
                bridge.saveTo(out, name, uri.toString());
            }
        } catch (Exception e) {
            Log.w(TAG, "Save failed", e);
            dispatchNativeError("保存失败：" + safeMessage(e));
        }
    }

    private static byte[] readLimited(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int total = 0;
        int n;
        while ((n = in.read(chunk)) != -1) {
            total += n;
            if (total > limit) {
                throw new IOException("文件超过 8 MB，已拒绝读取。");
            }
            buffer.write(chunk, 0, n);
        }
        return buffer.toByteArray();
    }

    private String queryDisplayName(Uri uri, String fallback) {
        String[] projection = {OpenableColumns.DISPLAY_NAME};
        try (Cursor cursor = getContentResolver().query(uri, projection, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String value = cursor.getString(index);
                    if (value != null && !value.trim().isEmpty()) {
                        return value;
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Display name lookup failed", e);
        }
        String last = uri.getLastPathSegment();
        if (last != null && !last.trim().isEmpty()) {
            int slash = last.lastIndexOf('/');
            return slash >= 0 ? last.substring(slash + 1) : last;
        }
        return fallback;
    }

    public void dispatchNativeState(String stateJson) {
        runOnUiThread(() -> {
            if (webView == null) return;
            String script = "window.__onNativeState && window.__onNativeState("
                    + JSONObject.quote(stateJson) + ");";
            webView.evaluateJavascript(script, null);
        });
    }

    public void dispatchNativeError(String message) {
        runOnUiThread(() -> {
            if (webView == null) return;
            String safe = message == null ? "操作失败。" : message;
            String script = "window.__onNativeError && window.__onNativeError("
                    + JSONObject.quote(safe) + ");";
            webView.evaluateJavascript(script, null);
        });
    }

    @Override
    public void onBackPressed() {
        if (webView == null || !pageReady) {
            super.onBackPressed();
            return;
        }
        // Return a real JavaScript boolean. evaluateJavascript delivers strings
        // JSON-encoded (including quotes), while booleans arrive unquoted.
        webView.evaluateJavascript(
                "!!(window.__handleBack && window.__handleBack())",
                value -> {
                    if (!"true".equals(value)) {
                        finish();
                    }
                });
    }

    @Override
    protected void onDestroy() {
        try {
            if (binderReceivedListener != null) Shizuku.removeBinderReceivedListener(binderReceivedListener);
            if (binderDeadListener != null) Shizuku.removeBinderDeadListener(binderDeadListener);
            if (permissionResultListener != null) Shizuku.removeRequestPermissionResultListener(permissionResultListener);
        } catch (Throwable ignored) {
        }
        if (webView != null) {
            webView.removeJavascriptInterface("TerrariaNative");
            webView.loadUrl("about:blank");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    private static String safeMessage(Throwable t) {
        String message = t.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return t.getClass().getSimpleName();
        }
        return message;
    }
}
