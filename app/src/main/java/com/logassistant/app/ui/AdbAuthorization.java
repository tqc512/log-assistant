package com.logassistant.app.ui;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

/** User-facing ADB/Shizuku setup entry points modelled after Shizuku's onboarding flow. */
public final class AdbAuthorization {
    private static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";

    private AdbAuthorization() { }

    public static void openWirelessDebugging(Activity activity) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS);
        intent.putExtra(":settings:fragment_args_key", "toggle_adb_wireless");
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException error) {
            activity.startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    public static boolean openShizuku(Activity activity) {
        PackageManager pm = activity.getPackageManager();
        Intent launch = pm.getLaunchIntentForPackage(SHIZUKU_PACKAGE);
        if (launch == null) return false;
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(launch);
        return true;
    }
}
