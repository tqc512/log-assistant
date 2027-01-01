package com.logassistant.app.data;

import android.content.pm.PackageManager;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;

import com.logassistant.app.domain.CommandSpec;

/**
 * Runs the same read-only shell commands through a granted Shizuku shell (UID 2000)
 * or Sui/root backend. Shizuku 13 keeps the process bridge private while it is being
 * retired in favour of UserService, so this adapter is isolated and has a clean fallback.
 */
public final class ShizukuCommandExecutor extends ShellCommandExecutor {
    private static final Method NEW_PROCESS = findNewProcess();

    public ShizukuCommandExecutor() { super(false); }

    public static boolean isReady() {
        try {
            return !Shizuku.isPreV11()
                    && Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isBinderReceived() {
        try { return Shizuku.pingBinder(); } catch (Throwable ignored) { return false; }
    }

    public static void requestPermission(int requestCode) {
        Shizuku.requestPermission(requestCode);
    }

    public static boolean hasPermission() {
        try { return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED; }
        catch (Throwable ignored) { return false; }
    }

    @Override protected Process startProcess(CommandSpec command) throws IOException {
        if (NEW_PROCESS == null) throw new IOException("当前 Shizuku 版本不支持远程 shell");
        try {
            return (Process) NEW_PROCESS.invoke(null, new Object[]{
                    new String[]{"sh", "-c", command.asCommandLine()}, null, null
            });
        } catch (InvocationTargetException error) {
            Throwable cause = error.getCause() == null ? error : error.getCause();
            throw new IOException("Shizuku shell 启动失败：" + cause.getMessage(), cause);
        } catch (ReflectiveOperationException | SecurityException error) {
            throw new IOException("Shizuku shell 启动失败：" + error.getMessage(), error);
        }
    }

    @Override public boolean isAvailable() { return isReady() && NEW_PROCESS != null; }

    @Override public String getDisplayName() {
        try {
            return "Shizuku shell（UID " + Shizuku.getUid() + "）";
        } catch (Throwable ignored) {
            return "Shizuku shell";
        }
    }

    private static Method findNewProcess() {
        try {
            Method method = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            method.setAccessible(true);
            return method;
        } catch (Throwable ignored) {
            return null;
        }
    }
}
