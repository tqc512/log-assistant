package com.logassistant.app.service;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.util.Log;

/** One-shot, user-visible scheduling. Repeating schedules can be added without changing capture code. */
public final class ScheduleReceiver extends BroadcastReceiver {
    private static final String ACTION_SCHEDULE = "com.logassistant.app.action.SCHEDULED_CAPTURE";
    private static final int REQUEST_CODE = 4201;

    public static void schedule(Context context, long triggerAtMillis, Intent captureIntent) {
        Intent scheduled = new Intent(context, ScheduleReceiver.class).setAction(ACTION_SCHEDULE);
        if (captureIntent.getExtras() != null) scheduled.putExtras(captureIntent.getExtras());
        PendingIntent pending = PendingIntent.getBroadcast(context, REQUEST_CODE, scheduled, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarm = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarm == null) return;
        if (Build.VERSION.SDK_INT >= 23) alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending);
        else alarm.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending);
    }

    @Override public void onReceive(Context context, Intent intent) {
        if (!ACTION_SCHEDULE.equals(intent.getAction())) return;
        StatFs stat = new StatFs(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS).getAbsolutePath());
        if (stat.getAvailableBytes() < 100L * 1024L * 1024L) {
            Log.w("LogAssistant", "scheduled capture skipped because available storage is below 100 MB: " + stat.getAvailableBytes() + " bytes");
            return;
        }
        Intent start = new Intent(context, LogCaptureService.class).setAction(LogCaptureService.ACTION_START);
        if (intent.getExtras() != null) start.putExtras(intent.getExtras());
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(start);
        else context.startService(start);
    }
}
