package com.logassistant.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.logassistant.app.data.WirelessAdbCommandExecutor;

/** Bottom glass-style sheet for the app's direct wireless ADB pairing path. */
public final class WirelessAdbDialog {
    private WirelessAdbDialog() { }

    public static void show(Activity activity, Runnable onConnected) {
        float density = activity.getResources().getDisplayMetrics().density;
        int margin = dp(density, 18);
        LinearLayout shell = new LinearLayout(activity);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(density, 20), dp(density, 18), dp(density, 20), dp(density, 10));
        GradientDrawable glass = new GradientDrawable();
        glass.setColor(Color.argb(242, 247, 249, 255));
        glass.setCornerRadius(dp(density, 28));
        glass.setStroke(dp(density, 1), Color.argb(180, 255, 255, 255));
        shell.setBackground(glass);
        shell.setElevation(dp(density, 20));

        TextView title = label(activity, "直接连接本机无线 ADB", 22, true, density);
        shell.addView(title, wrap());
        TextView guide = label(activity,
                "这条路径由日志助手自己完成无线调试配对，Shizuku 不参与。先在开发者选项打开无线调试，再点击“使用配对码配对设备”，把页面上的地址、配对端口和 6 位配对码填到这里。配对成功后，再填写无线调试主页面显示的连接端口。",
                13, false, density);
        guide.setTextColor(Color.rgb(82, 91, 111));
        guide.setPadding(0, dp(density, 6), 0, dp(density, 12));
        shell.addView(guide, wrap());

        EditText host = field(activity, "设备 IP 地址，例如 192.168.1.20", InputType.TYPE_CLASS_PHONE, density);
        EditText pairingPort = field(activity, "配对端口，例如 37755", InputType.TYPE_CLASS_NUMBER, density);
        EditText pairingCode = field(activity, "6 位配对码", InputType.TYPE_CLASS_NUMBER, density);
        EditText connectPort = field(activity, "连接端口，例如 37123", InputType.TYPE_CLASS_NUMBER, density);
        shell.addView(host, rowParams(density));
        shell.addView(pairingPort, rowParams(density));
        shell.addView(pairingCode, rowParams(density));
        shell.addView(connectPort, rowParams(density));

        TextView status = label(activity, "尚未连接。配对码只在本次连接中使用，不会保存。", 12, false, density);
        status.setTextColor(Color.rgb(82, 91, 111));
        shell.addView(status, rowParams(density));

        LinearLayout actions = new LinearLayout(activity);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        MaterialButton settings = new MaterialButton(activity);
        settings.setText("打开系统设置");
        settings.setTextSize(12);
        settings.setOnClickListener(v -> AdbAuthorization.openWirelessDebugging(activity));
        actions.addView(settings, new LinearLayout.LayoutParams(0, dp(density, 48), 1));
        MaterialButton connect = new MaterialButton(activity);
        connect.setText("连接并授权");
        connect.setTextSize(12);
        LinearLayout.LayoutParams connectParams = new LinearLayout.LayoutParams(0, dp(density, 48), 1);
        connectParams.leftMargin = dp(density, 8);
        actions.addView(connect, connectParams);
        shell.addView(actions, rowParams(density));

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(shell);
        dialog.setCanceledOnTouchOutside(true);
        connect.setOnClickListener(v -> {
            connect.setEnabled(false);
            settings.setEnabled(false);
            status.setText("正在完成 SPAKE2 配对并连接 adbd…");
            int pair = parsePort(pairingPort.getText().toString());
            int connectValue = parsePort(connectPort.getText().toString());
            WirelessAdbCommandExecutor.pairAndSave(activity,
                    host.getText().toString().trim(), pair,
                    pairingCode.getText().toString().trim(), connectValue,
                    new WirelessAdbCommandExecutor.PairCallback() {
                        @Override public void onResult(boolean success, String message) {
                            activity.runOnUiThread(() -> {
                                status.setText(message);
                                connect.setEnabled(true);
                                settings.setEnabled(true);
                                if (success) {
                                    dialog.dismiss();
                                    if (onConnected != null) onConnected.run();
                                }
                            });
                        }
                    });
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
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();
        window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.BOTTOM);
        }
    }

    private static EditText field(Activity activity, String hint, int type, float density) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setInputType(type);
        input.setPadding(dp(density, 14), 0, dp(density, 14), 0);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.argb(120, 255, 255, 255));
        background.setCornerRadius(dp(density, 16));
        background.setStroke(dp(density, 1), Color.argb(100, 82, 91, 111));
        input.setBackground(background);
        return input;
    }

    private static TextView label(Activity activity, String text, int size, boolean bold, float density) {
        TextView view = new TextView(activity);
        view.setText(text);
        view.setTextSize(size);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return view;
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams rowParams(float density) {
        LinearLayout.LayoutParams params = wrap();
        params.topMargin = dp(density, 8);
        return params;
    }

    private static int parsePort(String text) {
        try { return Integer.parseInt(text.trim()); } catch (Exception ignored) { return 0; }
    }

    private static int dp(float density, int value) { return (int) (value * density + .5f); }
}
