package com.logassistant.app.data;

import android.content.Context;

/**
 * ADB transport seam. On Android, an APK cannot magically become the desktop adb client.
 * If Shizuku is granted, this uses its UID 2000 shell. Otherwise it uses a local app
 * shell as a limited diagnostic fallback and labels that limitation in the UI.
 */
public final class AdbBridge {
    private AdbBridge() {}

    public static CommandExecutor create(Context context) {
        CommandExecutor wireless = WirelessAdbCommandExecutor.createIfConfigured(context);
        if (wireless != null) return wireless;
        if (ShizukuCommandExecutor.isReady()) return new ShizukuCommandExecutor();
        return new ShellCommandExecutor(false);
    }
}
