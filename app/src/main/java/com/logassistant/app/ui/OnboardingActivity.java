package com.logassistant.app.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Build;
import android.Manifest;
import android.content.pm.PackageManager;
import android.widget.Button;
import android.widget.TextView;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.net.Uri;

import androidx.appcompat.app.AppCompatActivity;

import com.logassistant.app.R;
import com.logassistant.app.data.ThemePreference;
import com.logassistant.app.data.ShizukuCommandExecutor;
import com.logassistant.app.data.WirelessAdbCommandExecutor;
import androidx.core.view.WindowCompat;
import rikka.shizuku.Shizuku;

public final class OnboardingActivity extends AppCompatActivity {
    private static final String PREFS = "log_assistant";
    private static final String KEY_DONE = "onboarding_done";
    private static final int REQUEST_NOTIFICATION = 100;
    private static final int REQUEST_STORAGE = 101;
    private final String[] titles = {"开始使用：先完成授权", "Root 模式能做什么", "日志采集怎么选", "隐私与存储", "完成前的检查"};
    private final String[] bodies = {
            "通知权限必须先允许，日志助手会用通知栏显示持续采集状态，也会在通知栏接收无线调试配对码。\n\nAndroid 11 及以上有两条入口。第一条由日志助手自己通过 mDNS 发现无线调试端点，点击“使用配对码配对设备”后，直接在日志助手的状态栏通知中输入 6 位配对码。离开页面不会中断监听，配对码不会交给 Shizuku。第二条打开 Shizuku，在 Shizuku 获得 shell 能力后请求授权给日志助手。",
            "Root 模式会在你确认后调用 su，尝试补充 dmesg、pstore、/proc/last_kmsg 等更底层信息。Root 不会默认开启，也不会绕过系统的授权弹窗。\n\n没有 root 时仍可正常使用 ADB 或 Shizuku 模式。",
            "过去读取已经发生的日志，未来持续记录后续变化，现在抓取最近几分钟的快照。\n\n底栏可以拖动切换，应用对象可以选择全局、单个或多个应用，时间范围和日志预设都可以继续细分。",
            "日志可能包含通知内容、账号标识、网络地址和应用行为。分享前请打开采集目录检查内容。\n\n开始采集前会检查应用可用空间，低于 100 MB 时会先提醒你。Android 10 及以上使用应用专属目录。Android 6–9 只在需要写入共享目录时请求“照片和文件”权限。",
            "项目完全开源，采用 AGPL-3.0-or-later。采集能力会受 Android 版本、厂商 ROM、SELinux 和目标应用权限限制。能力报告会把成功和失败的项目分别记录下来。"
    };
    private int page = 0;
    private TextView title;
    private TextView body;
    private TextView step;
    private Button back;
    private Button next;
    private LinearLayout adbActions;
    private Button wirelessPair;
    private Button shizuku;
    private TextView adbStatus;
    private boolean permissionPageEntered;
    private static final int REQUEST_SHIZUKU = 200;
    private final Shizuku.OnRequestPermissionResultListener shizukuPermissionListener =
            (requestCode, grantResult) -> runOnUiThread(() -> {
                if (requestCode != REQUEST_SHIZUKU) return;
                Toast.makeText(this, grantResult == PackageManager.PERMISSION_GRANTED
                        ? "Shizuku 已授权，日志助手会优先使用 ADB shell"
                        : "Shizuku 权限未授予，仍可继续使用有限的本地 shell", Toast.LENGTH_LONG).show();
                render();
            });

    @Override protected void onCreate(Bundle state) {
        ThemePreference.apply(this);
        super.onCreate(state);
        setContentView(R.layout.activity_onboarding);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(findViewById(R.id.onboardingRoot));
        title = findViewById(R.id.onboardingTitle);
        body = findViewById(R.id.onboardingBody);
        step = findViewById(R.id.onboardingStep);
        back = findViewById(R.id.btnOnboardingBack);
        next = findViewById(R.id.btnOnboardingNext);
        adbActions = findViewById(R.id.adbActions);
        wirelessPair = findViewById(R.id.btnWirelessPair);
        shizuku = findViewById(R.id.btnShizuku);
        adbStatus = findViewById(R.id.txtAdbStatus);
        back.setOnClickListener(v -> { if (page > 0) { page--; render(); } });
        next.setOnClickListener(v -> {
            if (page < titles.length - 1) { page++; render(); }
            else finishOnboarding();
        });
        wirelessPair.setOnClickListener(v -> WirelessAdbDialog.show(this, this::render));
        shizuku.setOnClickListener(v -> {
            if (!AdbAuthorization.openShizuku(this)) {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("需要先安装 Shizuku")
                        .setMessage("Shizuku 会先通过系统无线调试获得自己的 shell 能力，日志助手再向 Shizuku 请求把这项能力授权给本应用。安装后回到这里，点击“从 Shizuku 获取”。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("打开下载页", (dialog, which) -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/RikkaApps/Shizuku/releases"))))
                        .show();
            } else requestShizukuPermissionIfPossible();
        });
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener);
        Shizuku.addBinderReceivedListenerSticky(this::requestShizukuPermissionIfPossible);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        requestShizukuPermissionIfPossible();
        if (page == 0) render();
    }

    private void requestShizukuPermissionIfPossible() {
        try {
            if (ShizukuCommandExecutor.isBinderReceived() && !ShizukuCommandExecutor.hasPermission()) {
                ShizukuCommandExecutor.requestPermission(REQUEST_SHIZUKU);
            }
        } catch (Throwable ignored) { }
    }

    @Override protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener);
        super.onDestroy();
    }

    private void render() {
        title.setText(titles[page]);
        body.setText(bodies[page]);
        step.setText(String.format("第 %d / %d 步", page + 1, titles.length));
        back.setEnabled(page > 0);
        next.setText(page == titles.length - 1 ? "进入日志助手" : "下一步");
        adbActions.setVisibility(page == 0 ? View.VISIBLE : View.GONE);
        if (page == 0 && !permissionPageEntered) {
            permissionPageEntered = true;
            requestNotificationThenStorage();
        }
        if (page == 0) {
            adbStatus.setText(WirelessAdbCommandExecutor.isConfigured(this)
                    ? "● 无线 ADB 已连接，采集会直接使用 adbd shell"
                    : (ShizukuCommandExecutor.isReady()
                    ? "● Shizuku 已授权，采集会使用 UID 2000 shell"
                    : (ShizukuCommandExecutor.isBinderReceived()
                    ? "● 已发现 Shizuku，正在等待日志助手授权"
                    : "● 尚未建立 ADB / Shizuku shell 通道")));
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
