package com.logassistant.app.data;

import android.content.Context;
import android.os.Environment;
import android.os.StatFs;

/** Shared low-storage policy for foreground and scheduled captures. */
public final class StorageGuard {
    public static final long MIN_FREE_BYTES = 100L * 1024L * 1024L;
    private StorageGuard() { }

    public static long availableBytes(Context context) {
        java.io.File root = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (root == null) root = context.getFilesDir();
        return new StatFs(root.getAbsolutePath()).getAvailableBytes();
    }

    public static boolean hasEnough(Context context) {
        return availableBytes(context) >= MIN_FREE_BYTES;
    }
}
