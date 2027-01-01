package com.logassistant.app.ui;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

import androidx.core.app.NotificationCompat;
import androidx.core.app.RemoteInput;

import com.logassistant.app.R;

/** User-facing ADB/Shizuku setup entry points modelled after Shizuku's onboarding flow. */
public final class AdbAuthorization {
    public static final String ACTION_PAIRING_CODE = "com.logassistant.app.action.PAIRING_CODE";
    public static final String EXTRA_PAIRING_CODE = "pairing_code";
    public static final String REMOTE_INPUT_KEY = "log_assistant_pairing_code";
    public static final String CHANNEL_ID = "adb_authorization";
    public static final int NOTIFICATION_ID = 4101;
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
        postPairingReminder(activity);
    }

    public static boolean openShizuku(Activity activity) {
        PackageManager pm = activity.getPackageManager();
        Intent launch = pm.getLaunchIntentForPackage(SHIZUKU_PACKAGE);
        if (launch == null) return false;
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity.startActivity(launch);
        postShizukuReminder(activity);
        return true;
    }

    public static void postPairingReminder(Context context) {
        ensureChannel(context);
        Intent reply = new Intent(context, AdbPairingReceiver.class).setAction(ACTION_PAIRING_CODE);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_MUTABLE;
        PendingIntent pending = PendingIntent.getBroadcast(context, 4101, reply, flags);
        RemoteInput input = new RemoteInput.Builder(REMOTE_INPUT_KEY)
                .setLabel("把配对码交给 Shizuku")
                .build();
        NotificationCompat.Action action = new NotificationCompat.Action.Builder(0, "输入配对码", pending)
                .addRemoteInput(input)
                .build();
        Notification notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_app)
                .setContentTitle("日志助手 · 无线调试授权")
                .setContentText("打开开发者选项 → 无线调试 → 使用配对码配对设备")
                .setStyle(new NotificationCompat.BigTextStyle().bigText("在开发者选项的无线调试页面点击“使用配对码配对设备”。这条通知只负责把配对码交给 Shizuku，普通 APK 不能凭空获得 adbd shell。若要让日志助手执行 ADB shell，请安装 Shizuku 并使用“从 Shizuku 获取”。"))
                .addAction(action)
                .setOngoing(true)
                .setAutoCancel(false)
                .build();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) manager.notify(NOTIFICATION_ID, notification);
    }

    private static void postShizukuReminder(Context context) {
        ensureChannel(context);
        Notification notification = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_app)
                .setContentTitle("日志助手 · 请在 Shizuku 中配对")
                .setContentText("在 Shizuku 中点击配对，系统验证码会出现在 Shizuku 通知栏")
                .setStyle(new NotificationCompat.BigTextStyle().bigText("日志助手会在检测到 Shizuku 授权后自动优先使用 Shizuku shell。首次配对和每次重启后的启动需要在 Shizuku 中完成。"))
                .setOngoing(false)
                .setAutoCancel(true)
                .build();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) manager.notify(NOTIFICATION_ID + 1, notification);
    }

    private static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "ADB 授权", NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription("无线调试配对和 Shizuku 授权提示");
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }
}
