package com.terrariaeditor.app;

import android.content.Context;
import android.content.pm.PackageManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuRemoteProcess;

/**
 * Thin, offline-only wrapper around Shizuku's deprecated-but-still-working
 * newProcess API (Shizuku API 13.1.0). It is used for exactly two jobs:
 * reading/listing the game-owned Android/data directory, and writing a new
 * player file next to the current one. Everything runs with the user's
 * explicit Shizuku grant; no shell command is accepted from JavaScript.
 */
final class ShizukuShell {
    static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";
    static final String GAME_PACKAGE = "com.and.games505.Terraria";
    static final String GAME_DIR = "/sdcard/Android/data/" + GAME_PACKAGE;
    static final int PERMISSION_REQUEST_CODE = 4201;
    private static final int MAX_READ_BYTES = 8 * 1024 * 1024;

    private ShizukuShell() {
    }

    static final class ExecResult {
        final int exitCode;
        final byte[] stdout;
        final String stderr;

        ExecResult(int exitCode, byte[] stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
        }
    }

    static boolean isInstalled(Context context) {
        try {
            context.getPackageManager().getPackageInfo(SHIZUKU_PACKAGE, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static boolean isBinderAlive() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean hasPermission() {
        try {
            return isBinderAlive()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean shouldShowRationale() {
        try {
            return Shizuku.shouldShowRequestPermissionRationale();
        } catch (Throwable t) {
            return false;
        }
    }

    static int uid() {
        try {
            return hasPermission() ? Shizuku.getUid() : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    /** Must be safe to call from a background bridge thread; Shizuku binds to the Activity. */
    static void requestPermission() {
        try {
            if (isBinderAlive()) {
                Shizuku.requestPermission(PERMISSION_REQUEST_CODE);
            }
        } catch (Throwable ignored) {
        }
    }

    static String statusLabel(Context context) {
        if (!isBinderAlive()) {
            return isInstalled(context) ? "Shizuku 服务未运行" : "未安装 Shizuku";
        }
        if (!hasPermission()) {
            return "已连接 · 尚未授权";
        }
        int uid = uid();
        if (uid == 0) {
            return "已授权 · Root";
        }
        return "已授权 · ADB / Shell";
    }

    /**
     * List only player .plr files under Players inside the exact game directory
     * requested by the user. World files are deliberately not displayed. Paths
     * are NUL-delimited so spaces and Chinese file names survive intact.
     */
    static List<String> listGameSavePaths() throws IOException {
        String script = "d=" + GAME_DIR + "/Players; "
                + "if [ -d \"$d\" ]; then find \"$d\" -maxdepth 1 -type f "
                + "-name '*.plr' -print0 2>/dev/null; fi";
        ExecResult result = run(new String[] {"/system/bin/sh", "-c", script}, null,
                MAX_READ_BYTES, 12_000);
        List<String> paths = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= result.stdout.length; i++) {
            if (i == result.stdout.length || result.stdout[i] == 0) {
                if (i > start) {
                    paths.add(new String(result.stdout, start, i - start, StandardCharsets.UTF_8));
                }
                start = i + 1;
            }
        }
        return paths;
    }

    static byte[] readFile(String path) throws IOException {
        ExecResult result = run(new String[] {"/system/bin/cat", path}, null,
                MAX_READ_BYTES, 15_000);
        if (result.exitCode != 0) {
            throw new IOException("Shizuku 读取失败：" + concise(result.stderr));
        }
        return result.stdout;
    }

    /** Write bytes to an explicit path next to the source player file. */
    static void writeFile(String path, byte[] bytes) throws IOException {
        ExecResult result = run(
                new String[] {"/system/bin/sh", "-c", "cat > \"$1\"", "sh", path},
                bytes, 64 * 1024, 15_000);
        if (result.exitCode != 0) {
            throw new IOException("Shizuku 写入失败：" + concise(result.stderr));
        }
    }

    static boolean exists(String path) {
        try {
            ExecResult result = run(
                    new String[] {"/system/bin/sh", "-c", "[ -e \"$1\" ]", "sh", path},
                    null, 1024, 5_000);
            return result.exitCode == 0;
        } catch (IOException e) {
            return false;
        }
    }

    private static ExecResult run(String[] command, byte[] stdin, int maxOutput, int timeoutMs)
            throws IOException {
        if (!hasPermission()) {
            throw new IOException("尚未获得 Shizuku 授权。");
        }
        final ShizukuRemoteProcess process;
        try {
            process = Shizuku.newProcess(command, null, null);
        } catch (Throwable t) {
            throw new IOException("无法启动 Shizuku 进程：" + t.getMessage());
        }
        if (process == null) {
            throw new IOException("Shizuku 没有返回进程。");
        }

        final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        final ByteArrayOutputStream stderr = new ByteArrayOutputStream();
        final IOException[] readErrors = new IOException[2];
        Thread outReader = new Thread(() -> drain(process.getInputStream(), stdout, maxOutput, readErrors, 0),
                "shizuku-stdout");
        Thread errReader = new Thread(() -> drain(process.getErrorStream(), stderr, 256 * 1024, readErrors, 1),
                "shizuku-stderr");
        outReader.start();
        errReader.start();
        try {
            OutputStream in = process.getOutputStream();
            if (stdin != null) {
                in.write(stdin);
            }
            in.flush();
            in.close();
        } catch (IOException e) {
            try {
                process.destroy();
            } catch (Throwable ignored) {
            }
            throw new IOException("无法向 Shizuku 进程写入数据：" + e.getMessage());
        }
        final boolean finished;
        try {
            finished = process.waitForTimeout(Math.max(1000, timeoutMs), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            process.destroy();
            throw new IOException("Shizuku 操作被中断。");
        }
        if (!finished) {
            try {
                process.destroy();
            } catch (Throwable ignored) {
            }
            throw new IOException("Shizuku 操作超时。");
        }
        try {
            outReader.join(1500);
            errReader.join(1500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (readErrors[0] != null) {
            throw readErrors[0];
        }
        if (readErrors[1] != null) {
            throw readErrors[1];
        }
        int exit;
        try {
            exit = process.exitValue();
        } catch (Throwable t) {
            exit = finished ? 0 : -1;
        }
        return new ExecResult(exit, stdout.toByteArray(),
                new String(stderr.toByteArray(), StandardCharsets.UTF_8));
    }

    private static void drain(InputStream input, ByteArrayOutputStream output, int max,
                              IOException[] errors, int index) {
        byte[] buffer = new byte[8192];
        int total = 0;
        try (InputStream in = input) {
            int n;
            while ((n = in.read(buffer)) != -1) {
                total += n;
                if (total > max) {
                    errors[index] = new IOException("Shizuku 输出超过允许大小。");
                    return;
                }
                output.write(buffer, 0, n);
            }
        } catch (IOException e) {
            errors[index] = new IOException("读取 Shizuku 输出失败：" + e.getMessage());
        }
    }

    private static String concise(String text) {
        if (text == null) {
            return "未知错误";
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return "未知错误";
        }
        return trimmed.length() > 220 ? trimmed.substring(0, 220) : trimmed;
    }
}
