package com.logassistant.app.ui;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import androidx.core.app.RemoteInput;
import androidx.core.app.NotificationCompat;

import com.logassistant.app.R;

/** Receives the notification reply and keeps the code visible for the next Shizuku step. */
public final class AdbPairingReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!AdbAuthorization.ACTION_PAIRING_CODE.equals(intent.getAction())) return;
        CharSequence value = RemoteInput.getResultsFromIntent(intent) == null ? null
                : RemoteInput.getResultsFromIntent(intent).getCharSequence(AdbAuthorization.REMOTE_INPUT_KEY);
        String code = value == null ? "" : value.toString().trim();
        if (TextUtils.isEmpty(code)) return;
        context.getSharedPreferences("log_assistant", Context.MODE_PRIVATE).edit()
                .putString(AdbAuthorization.EXTRA_PAIRING_CODE, code).apply();
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(AdbAuthorization.NOTIFICATION_ID, new NotificationCompat.Builder(context, AdbAuthorization.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_app)
                    .setContentTitle("日志助手 · 已收到配对码")
                    .setContentText("配对码已收到，请回到 Shizuku 完成配对")
                    .setAutoCancel(true)
                    .build());
        }
    }
}
