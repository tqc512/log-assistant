package com.logassistant.app.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Build;
import android.Manifest;
import android.content.pm.PackageManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.logassistant.app.R;

public final class OnboardingActivity extends AppCompatActivity {
    private static final String PREFS = "log_assistant";
    private static final String KEY_DONE = "onboarding_done";
    private static final int REQUEST_NOTIFICATION = 100;
    private static final int REQUEST_STORAGE = 101;
    private final String[] titles = {"欢迎使用日志助手", "权限检查：通知优先", "ADB shell 通道", "Root 模式能做什么", "开始前的隐私提醒"};
    private final String[] bodies = {
            "日志助手把常见的 Android 日志采集流程做成了几个简单步骤。你可以采集系统日志、按应用过滤、持续观察问题，并把结果分享给开发者。\n\n整个应用开源，采集文件保存在应用专属目录。",
            "通知权限是第一项检查。Android 13 及以上必须允许“日志助手”发送通知，持续采集的停止按钮、状态和无线调试引导都会放在通知栏。拒绝后仍可打开应用，但持续采集体验会受影响。\n\n下面是 ADB shell 通道，它不是普通 Android 运行时权限。",
            "ADB 模式是推荐入口。专业名称是“无线调试 / ADB shell 通道”。Android 11 以上可以在开发者选项开启无线调试，再通过已配对的 Shizuku 或外部 ADB bridge 提供 shell 能力。\n\n普通 APK 不能自己伪造桌面 adb 授权，设备或 ROM 限制的项目会明确写入能力报告。",
            "Root 模式会在你确认后调用 su，尝试补充 dmesg、pstore、/proc/last_kmsg 等更底层信息。Root 不会默认开启，也不会绕过系统的授权弹窗。\n\n没有 root 时仍可正常使用 ADB 模式。",
            "日志可能包含通知内容、账号标识、网络地址和应用行为。分享前请打开采集目录检查内容。\n\n存储方面，Android 10 及以上使用应用专属目录，不需要广泛存储权限。Android 6–9 只在需要写入共享目录时请求“照片和文件”权限。应用列表使用系统包可见性能力，不会读取应用私有数据。"
    };
    private int page = 0;
    private TextView title;
    private TextView body;
    private TextView step;
    private Button back;
    private Button next;
    private boolean permissionPageEntered;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_onboarding);
        title = findViewById(R.id.onboardingTitle);
        body = findViewById(R.id.onboardingBody);
        step = findViewById(R.id.onboardingStep);
        back = findViewById(R.id.btnOnboardingBack);
        next = findViewById(R.id.btnOnboardingNext);
        back.setOnClickListener(v -> { if (page > 0) { page--; render(); } });
        next.setOnClickListener(v -> {
            if (page < titles.length - 1) { page++; render(); }
            else finishOnboarding();
        });
        render();
    }

    private void render() {
        title.setText(titles[page]);
        body.setText(bodies[page]);
        step.setText(String.format("第 %d / %d 步", page + 1, titles.length));
        back.setEnabled(page > 0);
        next.setText(page == titles.length - 1 ? "进入日志助手" : "下一步");
        if (page == 1 && !permissionPageEntered) {
            permissionPageEntered = true;
            requestNotificationThenStorage();
        }
    }

    private void requestNotificationThenStorage() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATION);
        } else requestStorageIfNeeded();
    }

    private void requestStorageIfNeeded() {
        if (Build.VERSION.SDK_INT >= 23 && Build.VERSION.SDK_INT <= 28 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQUEST_STORAGE);
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATION) requestStorageIfNeeded();
    }

    private void finishOnboarding() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
