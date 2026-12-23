package com.terrariaeditor.app;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;
import android.util.Log;
import android.webkit.JavascriptInterface;

import com.terrariaeditor.core.EditorSession;
import com.terrariaeditor.core.PlrCodec;
import com.terrariaeditor.core.PlrFormatException;
import com.terrariaeditor.core.PlayerParser;
import com.terrariaeditor.core.PlayerSave;
import com.terrariaeditor.core.PlayerSerializer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The only surface exposed to the local WebView UI. It reads the game's
 * Android/data/com.and.games505.Terraria folder through user-authorized
 * Shizuku, or a folder explicitly chosen through SAF. Arbitrary filesystem
 * paths are never accepted from JavaScript.
 */
public final class EditorBridge {
    private static final String TAG = "TerrariaEditor";
    private static final String[] COLOR_KEYS = {
            "hair", "skin", "eye", "shirt", "undershirt", "pants", "shoe"
    };
    private static final int[] FLOAT_POWER_IDS = {8, 12, 14};
    private static final int[] BOOL_POWER_IDS = {0, 5, 9, 10, 11, 13};
    private static final int MAX_ITEM_ID = 6195;
    private static final int MAX_PREFIX = 97;
    private static final int MAX_STACK = 9999;
    private static final long MAX_PLAY_TICKS = 3_600_000_000_000_000L; // 100,000 hours

    private final MainActivity activity;
    private final SharedPreferences prefs;
    private EditorSession session;
    private int originalInputBytes;
    private final List<SaveEntry> entries = new ArrayList<>();
    private boolean scanned;
    private String scanReason = "";
    private String scanPathLabel = "";
    private String resolvedBackend = "";
    private boolean shizukuPermissionRequested;
    private SaveEntry loadedEntry;
    private String loadedSource = ""; // shizuku | manual | single
    private String loadedSingleUri = ""; // current SAF document for source == single

    private static final class SaveEntry {
        String key;
        String name;
        String locator; // absolute path for Shizuku, document URI for manual
        String source;
        boolean world;
        boolean valid;
        String playerName = "";
        String reason = "";
        int difficulty;
        byte[] bytes;
    }

    private static final class DocumentItem {
        String name;
        String documentId;
        String locator;
        boolean directory;
    }

    EditorBridge(MainActivity activity) {
        this.activity = activity;
        this.prefs = activity.getSharedPreferences(MainActivity.PREFS_NAME, 0);
    }

    // ---------------------------------------------------------------------
    // File open / save (SAF is owned by MainActivity)
    // ---------------------------------------------------------------------

    @JavascriptInterface
    public synchronized String getState() {
        return stateJson();
    }

    @JavascriptInterface
    public synchronized String saveAs() {
        if (session == null) {
            return errorJson("请先打开一个存档。");
        }
        try {
            // Shizuku-opened saves stay in the game directory and get written
            // next to the source; manual/SAF saves use Android's create dialog.
            if ("shizuku".equals(loadedSource) && useShizukuBackend()) {
                JSONObject result = new JSONObject();
                result.put("ok", true);
                result.put("needName", true);
                result.put("suggestedName", suggestedShizukuName(session.getFileName()));
                String locator = loadedEntry != null ? loadedEntry.locator : "";
                result.put("directory", parentDirectory(locator));
                return result.toString();
            }
            String suggested = suggestedFileName(session.getFileName());
            activity.runOnUiThread(() -> activity.launchSavePicker(suggested));
            JSONObject result = new JSONObject();
            result.put("ok", true);
            result.put("picker", true);
            return result.toString();
        } catch (Exception e) {
            return errorJson(safeMessage(e));
        }
    }

    /** Called on the UI thread after the open-document picker returns. */
    synchronized void onFilePicked(byte[] encryptedFile, String displayName, String uriString) {
        try {
            EditorSession loaded = EditorSession.load(encryptedFile,
                    displayName == null || displayName.trim().isEmpty() ? "player.plr" : displayName);
            session = loaded;
            loadedEntry = null;
            loadedSource = "single";
            loadedSingleUri = uriString == null ? "" : uriString;
            originalInputBytes = encryptedFile.length;
            dispatchState();
        } catch (PlrFormatException e) {
            Log.w(TAG, "Rejected player file", e);
            activity.dispatchNativeError(e.getMessage());
        }
    }

    /** Called on the UI thread with a freshly opened SAF output stream. */
    synchronized void saveTo(OutputStream out, String displayName, String uriString) {
        if (session == null) {
            activity.dispatchNativeError("当前没有已打开的存档。");
            return;
        }
        try {
            byte[] bytes = session.previewEncrypted();
            out.write(bytes);
            out.flush();
            String newName = displayName == null || displayName.trim().isEmpty()
                    ? suggestedFileName(session.getFileName()) : displayName;
            session.markSaved();
            session.setFileName(newName);
            originalInputBytes = bytes.length;
            // After the system save dialog, the freshly created document is
            // the current file. A later "overwrite" must target that URI, not
            // the old read-only source entry.
            loadedEntry = null;
            loadedSource = "single";
            loadedSingleUri = uriString == null ? "" : uriString;
            refreshEntries(false);
            dispatchState();
        } catch (Exception e) {
            Log.e(TAG, "Save failed", e);
            activity.dispatchNativeError("保存失败：" + safeMessage(e));
        }
    }

    @JavascriptInterface
    public synchronized String resetUnsaved() {
        if (session == null) {
            return errorJson("当前没有已打开的存档。");
        }
        try {
            session.resetUnsaved();
            return okJson();
        } catch (Exception e) {
            return errorJson(safeMessage(e));
        }
    }

    private static String suggestedFileName(String current) {
        String name = current == null ? "player" : current;
        if (name.toLowerCase(Locale.ROOT).endsWith(".plr")) {
            name = name.substring(0, name.length() - 4);
        }
        return name + "-edited.plr";
    }

    private static String suggestedShizukuName(String current) {
        return suggestedFileName(current);
    }

    private static String parentDirectory(String path) {
        if (path == null) return "";
        int slash = path.lastIndexOf('/');
        return slash > 0 ? path.substring(0, slash) : "";
    }

    // ---------------------------------------------------------------------
    // Home file list, Shizuku/manual backends and settings
    // ---------------------------------------------------------------------

    @JavascriptInterface
    public synchronized String refreshFiles() {
        refreshEntries(true);
        return okJson();
    }

    @JavascriptInterface
    public synchronized String openListedFile(String key) {
        SaveEntry found = null;
        for (SaveEntry entry : entries) {
            if (entry.key.equals(key)) {
                found = entry;
                break;
            }
        }
        if (found == null) {
            return errorJson("文件列表已更新，请刷新后重试。");
        }
        if (!found.valid) {
            return errorJson(found.reason.isEmpty() ? "无效的存档文件。" : found.reason);
        }
        try {
            byte[] bytes = found.bytes != null ? found.bytes : readEntryBytes(found);
            EditorSession loaded = EditorSession.load(bytes, found.name);
            session = loaded;
            loadedEntry = found;
            loadedSource = found.source;
            loadedSingleUri = "";
            originalInputBytes = bytes.length;
            return okJson();
        } catch (Exception e) {
            return errorJson("打开存档失败：" + safeMessage(e));
        }
    }

    @JavascriptInterface
    public synchronized String closeFile() {
        if (session != null && session.isDirty()) {
            try {
                session.resetUnsaved();
            } catch (PlrFormatException e) {
                Log.w(TAG, "Could not reset unsaved edits before closing", e);
            }
        }
        session = null;
        loadedEntry = null;
        loadedSource = "";
        loadedSingleUri = "";
        originalInputBytes = 0;
        return okJson();
    }

    @JavascriptInterface
    public void chooseSaveFolder() {
        activity.runOnUiThread(activity::launchFolderPicker);
    }

    @JavascriptInterface
    public void openFile() {
        activity.runOnUiThread(activity::launchOpenPicker);
    }

    @JavascriptInterface
    public void openShizukuApp() {
        activity.runOnUiThread(activity::openShizukuManager);
    }

    @JavascriptInterface
    public void openGithub() {
        activity.runOnUiThread(() -> {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/Awake1mg/Terraria-Editor")));
            } catch (Exception e) {
                activity.dispatchNativeError("无法打开 GitHub：" + safeMessage(e));
            }
        });
    }

    /** Called on the UI thread after ACTION_OPEN_DOCUMENT_TREE returns. */
    synchronized void onFolderPicked(Uri treeUri) {
        if (treeUri == null) return;
        prefs.edit()
                .putString("tree_uri", treeUri.toString())
                .putString("tree_label", friendlyTreeLabel(treeUri))
                .putString("rw_mode", "manual")
                .apply();
        shizukuPermissionRequested = false;
        refreshEntries(false);
        dispatchState();
    }

    @JavascriptInterface
    public synchronized String requestShizukuPermission() {
        if (!ShizukuShell.isInstalled(activity)) {
            return errorJson("未安装 Shizuku。请先安装并启动 Shizuku。");
        }
        if (!ShizukuShell.isBinderAlive()) {
            return errorJson("Shizuku 服务未运行。请先打开 Shizuku 并启动服务。");
        }
        shizukuPermissionRequested = true;
        activity.runOnUiThread(ShizukuShell::requestPermission);
        return okJson();
    }

    synchronized void onShizukuPermissionResult(boolean granted) {
        shizukuPermissionRequested = false;
        refreshEntries(false);
        dispatchState();
    }

    synchronized void onShizukuStateChanged() {
        refreshEntries(false);
        dispatchState();
    }

    synchronized void onThemeConfigChanged() {
        dispatchState();
    }

    @JavascriptInterface
    public synchronized String setSetting(String key, String value) {
        try {
            if ("use_mode".equals(key)) {
                if (!"auto".equals(value) && !"manualOnly".equals(value)) {
                    return errorJson("未知的使用方式。");
                }
                prefs.edit().putString("use_mode", value).apply();
                shizukuPermissionRequested = false;
                refreshEntries(true);
            } else if ("rw_mode".equals(key)) {
                if (!"shizuku".equals(value) && !"manual".equals(value)) {
                    return errorJson("未知的读写模式。");
                }
                prefs.edit().putString("rw_mode", value).apply();
                shizukuPermissionRequested = false;
                refreshEntries(true);
            } else if ("theme".equals(key)) {
                if (!"system".equals(value) && !"light".equals(value) && !"dark".equals(value)) {
                    return errorJson("未知的主题设置。");
                }
                prefs.edit().putString("theme", value).apply();
                final boolean dark = "dark".equals(effectiveTheme());
                activity.runOnUiThread(() -> activity.applyThemeChrome(dark));
            } else {
                return errorJson("未知设置项：" + key);
            }
            return okJson();
        } catch (Exception e) {
            return errorJson(safeMessage(e));
        }
    }

    @JavascriptInterface
    public synchronized String completeOnboarding(String rwMode) {
        try {
            if (!"shizuku".equals(rwMode) && !"manual".equals(rwMode)) {
                return errorJson("请选择有效的读写模式。");
            }
            prefs.edit()
                    .putString("rw_mode", rwMode)
                    .putString("use_mode", "auto")
                    .putBoolean("onboarded", true)
                    .apply();
            shizukuPermissionRequested = false;
            refreshEntries(true);
            return okJson();
        } catch (Exception e) {
            return errorJson(safeMessage(e));
        }
    }

    @JavascriptInterface
    public synchronized String saveShizukuAs(String rawName, boolean overwrite) {
        if (session == null) {
            return errorJson("请先打开一个存档。");
        }
        if (!"shizuku".equals(loadedSource) || loadedEntry == null) {
            return errorJson("当前存档不是通过 Shizuku 打开的，请使用系统保存对话框。");
        }
        try {
            String name = rawName == null ? "" : rawName.trim();
            if (name.isEmpty() || name.length() > 120) {
                return errorJson("文件名长度需在 1 到 120 个字符之间。");
            }
            for (int i = 0; i < name.length(); i++) {
                if (Character.isISOControl(name.charAt(i))) {
                    return errorJson("文件名不能包含控制字符。");
                }
            }
            if (name.contains("/") || name.contains("\\") || name.equals(".") || name.equals("..")) {
                return errorJson("文件名不能包含路径分隔符。");
            }
            if (!name.toLowerCase(Locale.ROOT).endsWith(".plr")) {
                name += ".plr";
            }
            String directory = parentDirectory(loadedEntry.locator);
            if (directory.isEmpty()) {
                return errorJson("无法确定原存档目录。");
            }
            String target = directory + "/" + name;
            if (!overwrite && ShizukuShell.exists(target)) {
                return existsJson("同名文件已存在：" + name);
            }
            byte[] bytes = session.previewEncrypted();
            ShizukuShell.writeFile(target, bytes);
            byte[] verify = ShizukuShell.readFile(target);
            if (!Arrays.equals(bytes, verify)) {
                throw new IOException("写入后的字节校验不一致。");
            }
            session.markSaved();
            session.setFileName(name);
            originalInputBytes = bytes.length;
            loadedSource = "shizuku";
            refreshEntries(false);
            loadedEntry = findEntryByLocator(target);
            return okJson();
        } catch (Exception e) {
            Log.e(TAG, "Shizuku save failed", e);
            return errorJson("保存失败：" + safeMessage(e));
        }
    }

    private SaveEntry findEntryByLocator(String locator) {
        for (SaveEntry entry : entries) {
            if (locator.equals(entry.locator)) return entry;
        }
        return null;
    }

    /**
     * Write back to the file that is currently open. For a Shizuku-opened
     * save this is the .plr beside it in the game folder; for a manual folder
     * or single-file save it is the persisted SAF document URI. The caller
     * shows an explicit destructive confirmation before invoking this.
     */
    @JavascriptInterface
    public synchronized String overwriteSave() {
        if (session == null) {
            return errorJson("请先打开一个存档。");
        }
        if (!session.isDirty()) {
            return errorJson("当前没有未保存的修改。");
        }
        try {
            byte[] bytes = session.previewEncrypted();
            if ("shizuku".equals(loadedSource) && loadedEntry != null) {
                String target = loadedEntry.locator;
                ShizukuShell.writeFile(target, bytes);
                byte[] verify = ShizukuShell.readFile(target);
                if (!Arrays.equals(bytes, verify)) {
                    throw new IOException("写入后的字节校验不一致。");
                }
                session.markSaved();
                originalInputBytes = bytes.length;
                refreshEntries(false);
                loadedEntry = findEntryByLocator(target);
                return okJson();
            }
            if ("manual".equals(loadedSource) && loadedEntry != null) {
                String locator = loadedEntry.locator;
                writeContentUri(locator, bytes);
                session.markSaved();
                originalInputBytes = bytes.length;
                refreshEntries(false);
                loadedEntry = findEntryByLocator(locator);
                return okJson();
            }
            if ("single".equals(loadedSource) && !loadedSingleUri.isEmpty()) {
                writeContentUri(loadedSingleUri, bytes);
                session.markSaved();
                originalInputBytes = bytes.length;
                return okJson();
            }
            return errorJson("当前存档没有可覆盖写入的位置，请使用“另存为”。");
        } catch (Exception e) {
            Log.e(TAG, "Overwrite save failed", e);
            return errorJson("覆盖保存失败：" + safeMessage(e));
        }
    }

    private void writeContentUri(String locator, byte[] bytes) throws IOException {
        Uri uri = Uri.parse(locator);
        try (OutputStream out = activity.getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) throw new IOException("无法打开可写入的文档。");
            out.write(bytes);
            out.flush();
        }
        byte[] verify = readContentUri(uri);
        if (!Arrays.equals(bytes, verify)) {
            throw new IOException("写入后的字节校验不一致。");
        }
    }

    private boolean manualTreeAvailable() {
        String uri = prefs.getString("tree_uri", "");
        return uri != null && !uri.isEmpty();
    }

    private String manualTreeLabel() {
        return prefs.getString("tree_label", "已选择目录");
    }

    private boolean useShizukuBackend() {
        return !"manualOnly".equals(prefs.getString("use_mode", "auto"))
                && "shizuku".equals(prefs.getString("rw_mode", "shizuku"));
    }

    private boolean systemDark() {
        int mode = activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    private String effectiveTheme() {
        String value = prefs.getString("theme", "system");
        if ("light".equals(value) || "dark".equals(value)) return value;
        return systemDark() ? "dark" : "light";
    }

    private static String friendlyTreeLabel(Uri treeUri) {
        try {
            String id = DocumentsContract.getTreeDocumentId(treeUri);
            if (id.startsWith("primary:")) {
                String tail = id.substring("primary:".length());
                return tail.isEmpty() ? "内部存储" : "内部存储/" + tail;
            }
            return id;
        } catch (Exception e) {
            return "已选择目录";
        }
    }

    private synchronized void refreshEntries(boolean requestPermissionIfNeeded) {
        entries.clear();
        scanned = true;
        scanReason = "";
        scanPathLabel = "";
        resolvedBackend = "";

        boolean automatic = !"manualOnly".equals(prefs.getString("use_mode", "auto"));
        boolean shizukuSelected = "shizuku".equals(prefs.getString("rw_mode", "shizuku"));
        boolean wantShizuku = automatic && shizukuSelected;
        boolean installed = ShizukuShell.isInstalled(activity);
        boolean alive = ShizukuShell.isBinderAlive();
        boolean granted = alive && ShizukuShell.hasPermission();
        boolean tree = manualTreeAvailable();

        if (wantShizuku) {
            if (alive && granted) {
                resolvedBackend = "Shizuku";
                scanPathLabel = ShizukuShell.GAME_DIR;
                scanShizuku();
                if (entries.isEmpty() && scanReason.isEmpty()) {
                    scanReason = "已通过 Shizuku 读取游戏存档目录，但没有找到 .plr 玩家存档。";
                }
                return;
            }
            if (alive) {
                if (requestPermissionIfNeeded && !shizukuPermissionRequested) {
                    shizukuPermissionRequested = true;
                    activity.runOnUiThread(ShizukuShell::requestPermission);
                }
                if (tree) {
                    resolvedBackend = "手动选择";
                    scanPathLabel = manualTreeLabel();
                    scanManual();
                    if (entries.isEmpty() && scanReason.isEmpty()) {
                        scanReason = "Shizuku 尚未授权，所选目录中也没有找到 .plr 玩家存档。";
                    }
                    return;
                }
                resolvedBackend = "Shizuku";
                scanPathLabel = ShizukuShell.GAME_DIR;
                scanReason = "Shizuku 已连接，但还没有授权本应用读取游戏存档目录。";
                return;
            }
            if (tree) {
                resolvedBackend = "手动选择";
                scanPathLabel = manualTreeLabel();
                scanManual();
                if (entries.isEmpty() && scanReason.isEmpty()) {
                    scanReason = "Shizuku 不可用，所选目录中也没有找到 .plr 玩家存档。";
                }
                return;
            }
            resolvedBackend = "Shizuku";
            scanPathLabel = ShizukuShell.GAME_DIR;
            scanReason = installed
                    ? "Shizuku 服务未运行。请先打开 Shizuku 并启动服务，或改用手动选择存档目录。"
                    : "未安装 Shizuku，且尚未选择手动存档目录。";
            return;
        }

        resolvedBackend = "手动选择";
        if (!tree) {
            scanPathLabel = "尚未选择存档目录";
            scanReason = "尚未选择存档目录。请选择包含 .plr 存档的文件夹。";
            return;
        }
        scanPathLabel = manualTreeLabel();
        scanManual();
        if (entries.isEmpty() && scanReason.isEmpty()) {
            scanReason = "所选目录中没有找到 .plr 玩家存档。";
        }
    }

    private void scanShizuku() {
        try {
            List<String> paths = ShizukuShell.listGameSavePaths();
            int index = 0;
            for (String path : paths) {
                SaveEntry entry = new SaveEntry();
                entry.key = "s" + (index++);
                entry.name = baseName(path);
                entry.locator = path;
                entry.source = "shizuku";
                if (!entry.name.toLowerCase(Locale.ROOT).endsWith(".plr")) {
                    continue;
                }
                try {
                    byte[] bytes = ShizukuShell.readFile(path);
                    EditorSession loaded = EditorSession.load(bytes, entry.name);
                    entry.valid = true;
                    entry.bytes = bytes;
                    entry.playerName = loaded.getPlayer().name;
                    entry.difficulty = loaded.getPlayer().difficulty;
                } catch (Exception e) {
                    entry.valid = false;
                    entry.reason = "无法解析这个存档：" + safeMessage(e);
                }
                entries.add(entry);
            }
        } catch (Exception e) {
            scanReason = "读取游戏存档目录失败：" + safeMessage(e);
        }
    }

    private void scanManual() {
        try {
            Uri treeUri = Uri.parse(prefs.getString("tree_uri", ""));
            String rootId = DocumentsContract.getTreeDocumentId(treeUri);
            List<DocumentItem> docs = new ArrayList<>();
            collectDocuments(treeUri, rootId, 0, docs);
            int index = 0;
            for (DocumentItem doc : docs) {
                SaveEntry entry = new SaveEntry();
                entry.key = "m" + (index++);
                entry.name = doc.name;
                entry.locator = doc.locator;
                entry.source = "manual";
                if (!doc.name.toLowerCase(Locale.ROOT).endsWith(".plr")) {
                    continue;
                }
                try {
                    byte[] bytes = readManualDocument(doc.locator);
                    EditorSession loaded = EditorSession.load(bytes, entry.name);
                    entry.valid = true;
                    entry.bytes = bytes;
                    entry.playerName = loaded.getPlayer().name;
                    entry.difficulty = loaded.getPlayer().difficulty;
                } catch (Exception e) {
                    entry.valid = false;
                    entry.reason = "无法解析这个存档：" + safeMessage(e);
                }
                entries.add(entry);
            }
        } catch (Exception e) {
            scanReason = "读取所选目录失败：" + safeMessage(e);
        }
    }

    private void collectDocuments(Uri treeUri, String parentId, int depth, List<DocumentItem> out) {
        if (out.size() >= 300) return;
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId);
        String[] projection = {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
        };
        try (Cursor cursor = activity.getContentResolver().query(children, projection, null, null, null)) {
            if (cursor == null) return;
            while (cursor.moveToNext() && out.size() < 300) {
                String id = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                if (name == null) continue;
                boolean dir = DocumentsContract.Document.MIME_TYPE_DIR.equals(mime);
                if (dir) {
                    if (depth < 1 && !name.startsWith(".")) {
                        collectDocuments(treeUri, id, depth + 1, out);
                    }
                } else if (isCandidateSaveName(name)) {
                    DocumentItem item = new DocumentItem();
                    item.name = name;
                    item.documentId = id;
                    item.locator = DocumentsContract.buildDocumentUriUsingTree(treeUri, id).toString();
                    out.add(item);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Manual folder scan failed", e);
        }
    }

    private static boolean isCandidateSaveName(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".plr");
    }

    private static String baseName(String path) {
        int slash = path.lastIndexOf('/');
        return slash >= 0 ? path.substring(slash + 1) : path;
    }

    private byte[] readEntryBytes(SaveEntry entry) throws IOException {
        if (entry.bytes != null) return entry.bytes;
        if ("shizuku".equals(entry.source)) return ShizukuShell.readFile(entry.locator);
        return readManualDocument(entry.locator);
    }

    private byte[] readManualDocument(String locator) throws IOException {
        return readContentUri(Uri.parse(locator));
    }

    private byte[] readContentUri(Uri uri) throws IOException {
        try (InputStream in = activity.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("无法读取所选文档。");
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int total = 0;
            int n;
            while ((n = in.read(chunk)) != -1) {
                total += n;
                if (total > 8 * 1024 * 1024) {
                    throw new IOException("文件超过 8 MB，已拒绝读取。");
                }
                buffer.write(chunk, 0, n);
            }
            return buffer.toByteArray();
        }
    }

    // ---------------------------------------------------------------------
    // Editing API
    // ---------------------------------------------------------------------

    @JavascriptInterface
    public synchronized String update(String op, String payloadText) {
        if (session == null) {
            return errorJson("请先打开一个存档。");
        }
        try {
            JSONObject payload = payloadText == null || payloadText.trim().isEmpty()
                    ? new JSONObject() : new JSONObject(payloadText);
            byte[] before = session.previewPlaintext();
            applyUpdate(op, payload, session.getPlayer());
            byte[] after = session.previewPlaintext();
            if (!Arrays.equals(before, after)) {
                session.markDirty();
            }
            return okJson();
        } catch (Exception e) {
            Log.w(TAG, "Edit rejected: " + op, e);
            return errorJson(safeMessage(e));
        }
    }

    private static void applyUpdate(String op, JSONObject o, PlayerSave p)
            throws JSONException, PlrFormatException {
        if (op == null) {
            throw new IllegalArgumentException("未知操作。");
        }
        switch (op) {
            case "identity":
                updateIdentity(o, p);
                break;
            case "vitals":
                updateVitals(o, p);
                break;
            case "playtime":
                long ticks = longField(o, "ticks", 0L, MAX_PLAY_TICKS);
                p.playTimeTicks = ticks;
                break;
            case "flags":
                updateFlags(o, p);
                break;
            case "appearance":
                updateAppearance(o, p);
                break;
            case "item":
                updateItem(o, p);
                break;
            case "power":
                updatePower(o, p);
                break;
            case "buff":
                updateBuff(o, p);
                break;
            case "preset":
                applyPreset(stringField(o, "id"), p);
                break;
            default:
                throw new IllegalArgumentException("未知操作：" + op);
        }
    }

    private static void updateIdentity(JSONObject o, PlayerSave p) throws JSONException {
        String rawName = stringField(o, "name");
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("玩家名不能为空。");
        }
        if (name.codePointCount(0, name.length()) > 20) {
            throw new IllegalArgumentException("玩家名最多 20 个字符（中文或英文均按 1 个字符计）。");
        }
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i))) {
                throw new IllegalArgumentException("玩家名不能包含换行或控制字符。");
            }
        }
        int difficulty = intField(o, "difficulty", 0, 3);
        int team = intField(o, "team", 0, 6);
        p.name = name;
        p.difficulty = difficulty;
        p.team = team;
    }

    private static void updateVitals(JSONObject o, PlayerSave p) throws JSONException {
        int lifeMax = intField(o, "lifeMax", 1, 500);
        int life = intField(o, "life", 1, lifeMax);
        int manaMax = intField(o, "manaMax", 0, 200);
        int mana = intField(o, "mana", 0, manaMax);
        p.statsSet(life, lifeMax, mana, manaMax);
    }

    private static void updateFlags(JSONObject o, PlayerSave p) throws JSONException {
        boolean unlocked = boolField(o, "unlockedBiomeTorches", p.unlockedBiomeTorches);
        boolean cartUnlocked = boolField(o, "superCartUnlocked", p.getSuperCartUnlocked());
        boolean extra = boolField(o, "extraAccessory", p.extraAccessory);
        boolean bread = boolField(o, "ateArtisanBread", p.ateArtisanBread);
        boolean crystal = boolField(o, "usedAegisCrystal", p.usedAegisCrystal);
        boolean fruit = boolField(o, "usedAegisFruit", p.usedAegisFruit);
        boolean arcane = boolField(o, "usedArcaneCrystal", p.usedArcaneCrystal);
        boolean galaxy = boolField(o, "usedGalaxyPearl", p.usedGalaxyPearl);
        boolean gummy = boolField(o, "usedGummyWorm", p.usedGummyWorm);
        boolean ambrosia = boolField(o, "usedAmbrosia", p.usedAmbrosia);
        boolean dd2 = boolField(o, "downedDD2", p.downedDD2EventAnyDifficulty);
        int angler = intField(o, "anglerQuestsFinished", 0, 10_000);
        int tax = intField(o, "taxMoney", 0, 1_000_000_000);
        int golfer = intField(o, "golferScoreAccumulated", 0, 1_000_000_000);
        int deathsPve = intField(o, "deathsPve", 0, 1_000_000_000);
        int deathsPvp = intField(o, "deathsPvp", 0, 1_000_000_000);

        p.extraAccessory = extra;
        p.unlockedBiomeTorches = unlocked;
        // The separate enable toggles were removed from the UI. Turning an
        // unlock on now enables it immediately; turning it off disables both.
        p.usingBiomeTorches = unlocked;
        p.ateArtisanBread = bread;
        p.usedAegisCrystal = crystal;
        p.usedAegisFruit = fruit;
        p.usedArcaneCrystal = arcane;
        p.usedGalaxyPearl = galaxy;
        p.usedGummyWorm = gummy;
        p.usedAmbrosia = ambrosia;
        p.downedDD2EventAnyDifficulty = dd2;
        p.setSuperCartUnlocked(cartUnlocked);
        p.setSuperCartEnabled(cartUnlocked);
        p.anglerQuestsFinished = angler;
        p.taxMoney = tax;
        p.golferScoreAccumulated = golfer;
        p.deathsPve = deathsPve;
        p.deathsPvp = deathsPvp;
    }

    private static void updateAppearance(JSONObject o, PlayerSave p) throws JSONException {
        int hair = intField(o, "hairStyle", 0, 227);
        int hairDye = intField(o, "hairDye", 0, 255);
        int skin = intField(o, "skinVariant", 0, 9);
        int hideMisc = intField(o, "hideMisc", 0, 255);
        JSONArray hide = o.getJSONArray("hideVisibleAccessory");
        if (hide.length() != p.hideVisibleAccessory.length) {
            throw new IllegalArgumentException("隐藏饰品外观列表长度应为 10。");
        }
        boolean[] hideValues = new boolean[hide.length()];
        for (int i = 0; i < hide.length(); i++) {
            if (!(hide.get(i) instanceof Boolean)) {
                throw new IllegalArgumentException("隐藏饰品外观标记必须是布尔值。");
            }
            hideValues[i] = hide.getBoolean(i);
        }
        JSONObject colors = o.getJSONObject("colors");
        PlayerSave.Color[] checked = new PlayerSave.Color[7];
        for (int i = 0; i < COLOR_KEYS.length; i++) {
            JSONArray rgb = colors.getJSONArray(COLOR_KEYS[i]);
            if (rgb.length() != 3) {
                throw new IllegalArgumentException("颜色必须是 [R, G, B]。");
            }
            int r = jsonInt(rgb.get(0), "R", 0, 255);
            int g = jsonInt(rgb.get(1), "G", 0, 255);
            int b = jsonInt(rgb.get(2), "B", 0, 255);
            checked[i] = new PlayerSave.Color(r, g, b);
        }
        p.hairStyle = hair;
        p.hairDye = hairDye;
        p.skinVariant = skin;
        p.hideMisc = hideMisc;
        System.arraycopy(hideValues, 0, p.hideVisibleAccessory, 0, hideValues.length);
        System.arraycopy(checked, 0, p.colors, 0, checked.length);
    }

    private static void updateItem(JSONObject o, PlayerSave p) throws JSONException {
        String section = stringField(o, "section");
        int index = intField(o, "index", 0, 1000);
        int id = intField(o, "id", 0, MAX_ITEM_ID);
        int prefix = intField(o, "prefix", 0, MAX_PREFIX);
        boolean favorite = boolField(o, "fav", false);
        int stack;
        PlayerSave.Item target;
        boolean storesStack;
        boolean storesFavorite;

        switch (section) {
            case "inventory":
                target = at(p.inventory, index);
                storesStack = true;
                storesFavorite = true;
                break;
            case "armor":
                target = at(p.armor, index);
                storesStack = false;
                storesFavorite = true;
                break;
            case "dye":
                target = at(p.dye, index);
                storesStack = false;
                storesFavorite = true;
                break;
            case "miscEquips":
                target = at(p.miscEquips, index);
                storesStack = false;
                storesFavorite = false;
                break;
            case "miscDyes":
                target = at(p.miscDyes, index);
                storesStack = false;
                storesFavorite = false;
                break;
            case "bank1":
                target = at(p.bank1, index);
                storesStack = true;
                storesFavorite = false;
                break;
            case "bank2":
                target = at(p.bank2, index);
                storesStack = true;
                storesFavorite = false;
                break;
            case "bank3":
                target = at(p.bank3, index);
                storesStack = true;
                storesFavorite = false;
                break;
            case "bank4":
                target = at(p.bank4, index);
                storesStack = true;
                storesFavorite = true;
                break;
            case "loadoutArmor":
            case "loadoutDye": {
                int loadout = intField(o, "loadout", 0, 2);
                target = section.equals("loadoutArmor")
                        ? at(p.loadouts[loadout].armor, index)
                        : at(p.loadouts[loadout].dye, index);
                storesStack = true;
                storesFavorite = true;
                break;
            }
            default:
                throw new IllegalArgumentException("未知物品栏位：" + section);
        }

        if (id == 0) {
            target.id = 0;
            target.stack = 0;
            target.prefix = 0;
            target.favorite = false;
            return;
        }
        stack = storesStack ? intField(o, "stack", 1, MAX_STACK) : 1;
        target.id = id;
        target.stack = stack;
        target.prefix = prefix;
        target.favorite = storesFavorite && favorite;
    }

    private static PlayerSave.Item at(PlayerSave.Item[] array, int index) {
        if (index < 0 || index >= array.length) {
            throw new IllegalArgumentException("槽位超出范围：" + index + "。");
        }
        return array[index];
    }

    private static void updatePower(JSONObject o, PlayerSave p) throws JSONException {
        int id = intField(o, "id", 0, 65535);
        boolean floatPower = contains(FLOAT_POWER_IDS, id);
        boolean boolPower = contains(BOOL_POWER_IDS, id);
        if (!floatPower && !boolPower) {
            throw new IllegalArgumentException("不支持的旅途能力 ID：" + id + "。");
        }
        PlayerSave.PowerEntry entry = p.findPower(id);
        if (entry == null) {
            entry = new PlayerSave.PowerEntry(id, 0);
            p.journeyPowers.add(entry);
        }
        if (floatPower) {
            if (!o.has("value") || !(o.opt("value") instanceof Number)) {
                throw new IllegalArgumentException("旅途能力数值格式无效。");
            }
            double raw = ((Number) o.opt("value")).doubleValue();
            if (Double.isNaN(raw) || Double.isInfinite(raw) || raw < 0.0 || raw > 1.0) {
                throw new IllegalArgumentException("旅途能力数值需在 0 到 1 之间。");
            }
            entry.setFloat((float) raw);
        } else {
            if (!(o.opt("enabled") instanceof Boolean)) {
                throw new IllegalArgumentException("旅途能力开关必须是布尔值。");
            }
            entry.setBoolean(o.optBoolean("enabled"));
        }
    }

    private static void updateBuff(JSONObject o, PlayerSave p) throws JSONException {
        int slot = intField(o, "slot", 0, p.buffs.length - 1);
        int id = intField(o, "id", 0, 9999);
        if (id == 0) {
            p.buffs[slot].id = 0;
            p.buffs[slot].timeTicks = 0;
            return;
        }
        int seconds = intField(o, "seconds", 1, 1_000_000);
        long ticks = (long) seconds * 60L;
        p.buffs[slot].id = id;
        p.buffs[slot].timeTicks = (int) ticks;
    }

    private static void applyPreset(String id, PlayerSave p) {
        if ("heal".equals(id)) {
            p.statLife = p.statLifeMax;
            p.statMana = p.statManaMax;
        } else if ("unlockAll".equals(id)) {
            p.extraAccessory = true;
            p.unlockedBiomeTorches = true;
            p.usingBiomeTorches = true;
            p.ateArtisanBread = true;
            p.usedAegisCrystal = true;
            p.usedAegisFruit = true;
            p.usedArcaneCrystal = true;
            p.usedGalaxyPearl = true;
            p.usedGummyWorm = true;
            p.usedAmbrosia = true;
            p.downedDD2EventAnyDifficulty = true;
            p.setSuperCartUnlocked(true);
            p.setSuperCartEnabled(true);
        } else {
            throw new IllegalArgumentException("未知预设：" + id);
        }
    }

    // ---------------------------------------------------------------------
    // State JSON
    // ---------------------------------------------------------------------

    private JSONObject settingsJson() throws JSONException {
        JSONObject settings = new JSONObject();
        settings.put("useMode", prefs.getString("use_mode", "auto"));
        settings.put("rwMode", prefs.getString("rw_mode", "shizuku"));
        settings.put("onboarded", prefs.getBoolean("onboarded", false));
        settings.put("theme", prefs.getString("theme", "system"));
        settings.put("effectiveTheme", effectiveTheme());
        settings.put("systemDark", systemDark());
        settings.put("manualFolderLabel", prefs.getString("tree_label", ""));
        settings.put("hasManualFolder", manualTreeAvailable());
        settings.put("gameDir", ShizukuShell.GAME_DIR);
        JSONObject authModes = new JSONObject();
        boolean legacySaf = Build.VERSION.SDK_INT < Build.VERSION_CODES.R;
        // Android 11+ blocks SAF grants for Android/data and Android/obb, so the
        // one-time app-directory SAF modes are offered only on older devices.
        authModes.put("safDataFolder", legacySaf);
        authModes.put("safSingleFolder", legacySaf);
        authModes.put("root", rootAvailable());
        authModes.put("androidSdk", Build.VERSION.SDK_INT);
        settings.put("authModes", authModes);
        boolean installed = ShizukuShell.isInstalled(activity);
        boolean alive = ShizukuShell.isBinderAlive();
        boolean authorized = alive && ShizukuShell.hasPermission();
        JSONObject shizuku = new JSONObject();
        shizuku.put("installed", installed);
        shizuku.put("binderAlive", alive);
        shizuku.put("authorized", authorized);
        shizuku.put("uid", ShizukuShell.uid());
        shizuku.put("status", ShizukuShell.statusLabel(activity));
        shizuku.put("rationale", ShizukuShell.shouldShowRationale());
        settings.put("shizuku", shizuku);
        return settings;
    }

    private static boolean rootAvailable() {
        String[] paths = {"/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su"};
        for (String path : paths) {
            if (new File(path).exists()) return true;
        }
        return false;
    }

    private JSONObject homeJson() throws JSONException {
        JSONObject home = new JSONObject();
        home.put("scanned", scanned);
        home.put("reason", scanReason == null ? "" : scanReason);
        home.put("pathLabel", scanPathLabel == null ? "" : scanPathLabel);
        home.put("backend", resolvedBackend == null ? "" : resolvedBackend);
        home.put("gameDir", ShizukuShell.GAME_DIR);
        JSONArray array = new JSONArray();
        for (SaveEntry entry : entries) {
            JSONObject o = new JSONObject();
            o.put("key", entry.key);
            o.put("name", entry.name);
            o.put("valid", entry.valid);
            o.put("world", entry.world);
            o.put("playerName", entry.playerName == null ? "" : entry.playerName);
            o.put("difficulty", entry.difficulty);
            o.put("reason", entry.reason == null ? "" : entry.reason);
            o.put("source", entry.source == null ? "" : entry.source);
            array.put(o);
        }
        home.put("entries", array);
        return home;
    }

    private String stateJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("appVersion", "0.1");
            root.put("settings", settingsJson());
            root.put("home", homeJson());
            if (session == null) {
                root.put("loaded", false);
                return root.toString();
            }
            PlayerSave p = session.getPlayer();
            byte[] preview = session.previewEncrypted();
            byte[] plain = session.previewPlaintext();
            root.put("loaded", true);

            JSONObject meta = new JSONObject();
            meta.put("fileName", session.getFileName());
            meta.put("name", p.name);
            meta.put("version", p.version);
            meta.put("versionLabel", p.version == 326 ? "Terraria 1.4.6 移动版" : "Terraria 1.4.6 PC");
            meta.put("formatLabel", session.isPkcs7() ? "AES-128-CBC · PKCS#7" : "AES-128-CBC · 无填充");
            meta.put("source", loadedSource);
            meta.put("fileRevision", (p.fileRevision + (session.isDirty() ? 1L : 0L)) & 0xffffffffL);
            meta.put("favorite", p.getFavorite());
            meta.put("dirty", session.isDirty());
            meta.put("sha256", EditorSession.sha256Hex(preview));
            meta.put("inputBytes", originalInputBytes);
            meta.put("canonicalBytes", preview.length);
            meta.put("plainBytes", plain.length);
            meta.put("trailingZeroBytes", session.getTrailingZeroBytes());
            meta.put("spawnPoints", p.spawnPoints.size());
            meta.put("sacrifices", p.creativeSacrifices.size());
            root.put("meta", meta);

            JSONObject player = new JSONObject();
            player.put("name", p.name);
            player.put("difficulty", p.difficulty);
            player.put("team", p.team);
            player.put("playTimeTicks", p.playTimeTicks);
            player.put("hairStyle", p.hairStyle);
            player.put("hairDye", p.hairDye);
            player.put("hideMisc", p.hideMisc);
            player.put("skinVariant", p.skinVariant);
            player.put("hideVisibleAccessory", boolArray(p.hideVisibleAccessory));

            JSONObject colors = new JSONObject();
            for (int i = 0; i < COLOR_KEYS.length; i++) {
                JSONArray rgb = new JSONArray();
                rgb.put(p.colors[i].r);
                rgb.put(p.colors[i].g);
                rgb.put(p.colors[i].b);
                colors.put(COLOR_KEYS[i], rgb);
            }
            player.put("colors", colors);

            JSONObject stats = new JSONObject();
            stats.put("life", p.statLife);
            stats.put("lifeMax", p.statLifeMax);
            stats.put("mana", p.statMana);
            stats.put("manaMax", p.statManaMax);
            player.put("stats", stats);

            JSONObject flags = new JSONObject();
            flags.put("extraAccessory", p.extraAccessory);
            flags.put("unlockedBiomeTorches", p.unlockedBiomeTorches);
            flags.put("usingBiomeTorches", p.usingBiomeTorches);
            flags.put("ateArtisanBread", p.ateArtisanBread);
            flags.put("usedAegisCrystal", p.usedAegisCrystal);
            flags.put("usedAegisFruit", p.usedAegisFruit);
            flags.put("usedArcaneCrystal", p.usedArcaneCrystal);
            flags.put("usedGalaxyPearl", p.usedGalaxyPearl);
            flags.put("usedGummyWorm", p.usedGummyWorm);
            flags.put("usedAmbrosia", p.usedAmbrosia);
            flags.put("downedDD2", p.downedDD2EventAnyDifficulty);
            flags.put("superCartUnlocked", p.getSuperCartUnlocked());
            flags.put("superCartEnabled", p.getSuperCartEnabled());
            flags.put("taxMoney", p.taxMoney);
            flags.put("anglerQuestsFinished", p.anglerQuestsFinished);
            flags.put("golferScoreAccumulated", p.golferScoreAccumulated);
            flags.put("deathsPve", p.deathsPve);
            flags.put("deathsPvp", p.deathsPvp);
            player.put("flags", flags);

            JSONArray powers = new JSONArray();
            for (PlayerSave.PowerEntry entry : p.journeyPowers) {
                JSONObject power = new JSONObject();
                power.put("id", entry.id);
                power.put("float", entry.isFloatPower());
                if (entry.isFloatPower()) {
                    power.put("value", entry.floatValue());
                } else {
                    power.put("enabled", entry.booleanValue());
                }
                powers.put(power);
            }
            player.put("journeyPowers", powers);

            player.put("armor", itemsJson(p.armor));
            player.put("dye", itemsJson(p.dye));
            player.put("inventory", itemsJson(p.inventory));
            player.put("miscEquips", itemsJson(p.miscEquips));
            player.put("miscDyes", itemsJson(p.miscDyes));
            player.put("bank1", itemsJson(p.bank1));
            player.put("bank2", itemsJson(p.bank2));
            player.put("bank3", itemsJson(p.bank3));
            player.put("bank4", itemsJson(p.bank4));
            player.put("currentLoadoutIndex", p.currentLoadoutIndex);
            JSONArray loadouts = new JSONArray();
            for (PlayerSave.Loadout loadout : p.loadouts) {
                JSONObject l = new JSONObject();
                l.put("armor", itemsJson(loadout.armor));
                l.put("dye", itemsJson(loadout.dye));
                l.put("hide", boolArray(loadout.hide));
                loadouts.put(l);
            }
            player.put("loadouts", loadouts);

            JSONArray buffs = new JSONArray();
            for (PlayerSave.Buff buff : p.buffs) {
                JSONObject b = new JSONObject();
                b.put("id", buff.id);
                b.put("timeTicks", buff.timeTicks);
                buffs.put(b);
            }
            player.put("buffs", buffs);
            player.put("dead", p.dead);
            player.put("voiceVariant", p.voiceVariant);
            player.put("anglerQuestsFinished", p.anglerQuestsFinished);

            root.put("player", player);
            return root.toString();
        } catch (Exception e) {
            Log.e(TAG, "Could not build state", e);
            return errorJson("无法生成编辑器状态：" + safeMessage(e));
        }
    }

    private static JSONArray itemsJson(PlayerSave.Item[] items) throws JSONException {
        JSONArray array = new JSONArray();
        for (PlayerSave.Item item : items) {
            JSONObject o = new JSONObject();
            o.put("id", item.id);
            o.put("stack", item.stack);
            o.put("prefix", item.prefix);
            o.put("fav", item.favorite);
            o.put("hasStack", item.hasStack);
            array.put(o);
        }
        return array;
    }

    private static JSONArray boolArray(boolean[] values) {
        JSONArray array = new JSONArray();
        for (boolean value : values) {
            array.put(value);
        }
        return array;
    }

    private String okJson() {
        try {
            JSONObject result = new JSONObject();
            result.put("ok", true);
            result.put("state", new JSONObject(stateJson()));
            return result.toString();
        } catch (JSONException e) {
            return errorJson("无法生成编辑器状态：" + safeMessage(e));
        }
    }

    private String errorJson(String message) {
        try {
            JSONObject result = new JSONObject();
            result.put("ok", false);
            result.put("error", message == null ? "操作失败。" : message);
            return result.toString();
        } catch (JSONException e) {
            return "{\"ok\":false,\"error\":\"操作失败\"}";
        }
    }

    private String existsJson(String message) throws JSONException {
        JSONObject result = new JSONObject();
        result.put("ok", false);
        result.put("exists", true);
        result.put("error", message == null ? "同名文件已存在。" : message);
        return result.toString();
    }

    // ---------------------------------------------------------------------
    // Validation helpers
    // ---------------------------------------------------------------------

    private static boolean contains(int[] values, int wanted) {
        for (int value : values) {
            if (value == wanted) {
                return true;
            }
        }
        return false;
    }

    private static String stringField(JSONObject o, String key) throws JSONException {
        if (!o.has(key) || o.isNull(key)) {
            return "";
        }
        Object value = o.get(key);
        if (!(value instanceof String)) {
            throw new IllegalArgumentException(key + " 必须是文本。");
        }
        return (String) value;
    }

    private static boolean boolField(JSONObject o, String key, boolean fallback)
            throws JSONException {
        Object value = o.opt(key);
        if (value == null) {
            return fallback;
        }
        if (!(value instanceof Boolean)) {
            throw new IllegalArgumentException(key + " 必须是布尔值。");
        }
        return (Boolean) value;
    }

    private static int intField(JSONObject o, String key, int min, int max)
            throws JSONException {
        if (!o.has(key) || o.isNull(key)) {
            throw new IllegalArgumentException("缺少字段：" + key);
        }
        return jsonInt(o.get(key), key, min, max);
    }

    private static int jsonInt(Object value, String key, int min, int max) {
        if (!(value instanceof Number)) {
            throw new IllegalArgumentException(key + " 必须是整数。");
        }
        double d = ((Number) value).doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d) || d != Math.rint(d)) {
            throw new IllegalArgumentException(key + " 必须是整数。");
        }
        if (d < min || d > max) {
            throw new IllegalArgumentException(key + " 需在 " + min + " 到 " + max + " 之间。");
        }
        return (int) d;
    }

    private static long longField(JSONObject o, String key, long min, long max)
            throws JSONException {
        if (!o.has(key) || o.isNull(key) || !(o.get(key) instanceof Number)) {
            throw new IllegalArgumentException(key + " 必须是整数。");
        }
        double d = ((Number) o.get(key)).doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d) || d != Math.rint(d) || d < min || d > max) {
            throw new IllegalArgumentException("数值超出允许范围：" + key);
        }
        return (long) d;
    }

    private static String safeMessage(Throwable t) {
        String message = t.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return t.getClass().getSimpleName();
        }
        return message;
    }

    private void dispatchState() {
        activity.dispatchNativeState(stateJson());
    }
}
