package com.logassistant.app.data;

import android.content.Context;

/**
 * ADB transport seam. On Android, an APK cannot magically become the desktop adb client.
 * This implementation uses the local shell bridge and exposes the exact seam where a
 * Shizuku or wireless-debugging transport can be plugged in without changing the UI/service.
 */
public final class AdbBridge {
    private AdbBridge() {}

    public static CommandExecutor create(Context context) {
        return new ShellCommandExecutor(false);
    }
}
