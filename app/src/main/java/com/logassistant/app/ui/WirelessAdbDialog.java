package com.logassistant.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.Manifest;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.logassistant.app.service.WirelessAdbPairingService;

/** Explains the notification-based wireless ADB pairing flow. */
public final class WirelessAdbDialog {
    private WirelessAdbDialog() { }

    public static void show(Activity activity, Runnable onConnected) {
        float density = activity.getResources().getDisplayMetrics().density;
        LinearLayout shell = new LinearLayout(activity);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(density, 20), dp(density, 18), dp(density, 20), dp(density, 12));
        GradientDrawable glass = new GradientDrawable();
        glass.setColor(Color.argb(242, 247, 249, 255));
        glass.setCornerRadius(dp(density, 28));
        glass.setStroke(dp(density, 1), Color.argb(180, 255, 255, 255));
        shell.setBackground(glass);
        shell.setElevation(dp(density, 20));

        shell.addView(label(activity, "连接无线 ADB", 22, true, density), wrap());
        TextView guide = label(activity,
                "日志助手会自动发现无线调试端点。请先打开开发者选项中的“无线调试”，再点击“使用配对码配对设备”。配对码会出现在日志助手的系统通知中，直接在通知栏输入即可。关闭这个页面不会中断监听。若设备或虚拟机不广播 mDNS，可以在通知中使用“输入端点”，填写 IP:配对端口:连接端口。",
                13, false, density);
        guide.setTextColor(Color.rgb(82, 91, 111));
        guide.setPadding(0, dp(density, 7), 0, dp(density, 10));
        shell.addView(guide, wrap());

        TextView notice = label(activity,
                "请保持通知权限已允许。配对码只在通知操作中短暂使用，日志助手不会把它写入页面或保存。",
                12, false, density);
        notice.setTextColor(Color.rgb(82, 91, 111));
        notice.setPadding(0, 0, 0, dp(density, 7));
        shell.addView(notice, wrap());

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        MaterialButton settings = new MaterialButton(activity);
        settings.setText("打开系统设置");
        settings.setTextSize(12);
        settings.setOnClickListener(v -> AdbAuthorization.openWirelessDebugging(activity));
        actions.addView(settings, new LinearLayout.LayoutParams(0, dp(density, 48), 1));

        MaterialButton start = new MaterialButton(activity);
        start.setText("开始监听配对");
        start.setTextSize(12);
        LinearLayout.LayoutParams startParams = new LinearLayout.LayoutParams(0, dp(density, 48), 1);
        startParams.leftMargin = dp(density, 8);
        actions.addView(start, startParams);
        shell.addView(actions, rowParams(density));

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(shell);
        dialog.setCanceledOnTouchOutside(true);
        start.setOnClickListener(v -> {
            try {
                if (android.os.Build.VERSION.SDK_INT >= 33
                        && activity.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    android.widget.Toast.makeText(activity,
                            "请先在引导中允许通知权限，配对码需要从状态栏通知输入",
                            android.widget.Toast.LENGTH_LONG).show();
                    return;
                }
                WirelessAdbPairingService.start(activity);
                android.widget.Toast.makeText(activity,
                        "已开始监听。请在通知栏输入配对码", android.widget.Toast.LENGTH_LONG).show();
                dialog.dismiss();
                // Pairing completes in the foreground service after this dialog closes.
            } catch (RuntimeException error) {
                android.widget.Toast.makeText(activity,
                        "无法启动无线 ADB 监听，请先允许通知权限", android.widget.Toast.LENGTH_LONG).show();
            }
        });

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams attrs = window.getAttributes();
            attrs.dimAmount = 0.16f;
            attrs.gravity = Gravity.BOTTOM;
            attrs.width = WindowManager.LayoutParams.MATCH_PARENT;
            attrs.height = WindowManager.LayoutParams.WRAP_CONTENT;
            window.setAttributes(attrs);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();
        window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
        }
    }

    private static TextView label(Activity activity, String text, int size, boolean bold, float density) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(size);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return view;
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams rowParams(float density) {
        LinearLayout.LayoutParams params = wrap();
        params.topMargin = dp(density, 8);
        return params;
    }

    private static int dp(float density, int value) {
        return (int) (value * density + .5f);
    }
}
