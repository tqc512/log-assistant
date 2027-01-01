package com.logassistant.app.ui;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Build;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.logassistant.app.R;
import com.logassistant.app.data.AppRepository;
import com.logassistant.app.data.RootCommandExecutor;
import com.logassistant.app.domain.AppInfo;
import com.logassistant.app.domain.CaptureOptions;
import com.logassistant.app.domain.CaptureOptions.CaptureMode;
import com.logassistant.app.domain.LogPreset;
import com.logassistant.app.service.LogCaptureService;
import com.logassistant.app.service.ScheduleReceiver;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends AppCompatActivity {
    private static final String PREFS = "log_assistant";
    private static final String KEY_DONE = "onboarding_done";
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final List<AppInfo> apps = new ArrayList<>();
    private final List<String> selectedPackages = new ArrayList<>();
    private boolean rootMode;
    private boolean capturing;
    private Spinner appSpinner;
    private Spinner presetSpinner;
    private Spinner captureModeSpinner;
    private SwitchMaterial continuous;
    private MaterialButton captureButton;
    private TextView connection;
    private TextView status;
    private TextView path;
    private TextView selectedAppsText;
    private MaterialButtonToggleGroup modeGroup;
    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (!LogCaptureService.ACTION_STATUS.equals(intent.getAction())) return;
            String message = intent.getStringExtra(LogCaptureService.EXTRA_STATUS);
            String directory = intent.getStringExtra(LogCaptureService.EXTRA_PATH);
            long bytes = intent.getLongExtra(LogCaptureService.EXTRA_BYTES, 0);
            status.setText(message + (bytes > 0 ? "\n已写入 " + formatBytes(bytes) : ""));
            path.setText(directory == null ? "" : directory);
            capturing = message != null && (message.startsWith("正在") || message.contains("准备"));
            updateCaptureButton();
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (!prefs.getBoolean(KEY_DONE, false)) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        bindViews();
        configureMode();
        configurePresets();
        loadApps();
        requestNotificationPermissionIfNeeded();
    }

    private void bindViews() {
        appSpinner = findViewById(R.id.appSpinner);
        presetSpinner = findViewById(R.id.presetSpinner);
        captureModeSpinner = findViewById(R.id.captureModeSpinner);
        continuous = findViewById(R.id.switchContinuous);
        captureButton = findViewById(R.id.btnCapture);
        connection = findViewById(R.id.txtConnection);
        status = findViewById(R.id.txtStatus);
        path = findViewById(R.id.txtPath);
        selectedAppsText = findViewById(R.id.txtSelectedApps);
        modeGroup = findViewById(R.id.modeGroup);
        captureButton.setOnClickListener(v -> toggleCapture());
        findViewById(R.id.btnRefreshApps).setOnClickListener(v -> loadApps());
        findViewById(R.id.btnChooseApps).setOnClickListener(v -> chooseApps());
        findViewById(R.id.btnSchedule).setOnClickListener(v -> scheduleCapture());
        findViewById(R.id.btnWirelessHelp).setOnClickListener(v -> showWirelessGuide());
        findViewById(R.id.btnShare).setOnClickListener(v -> shareLatest());
    }

    private void configureMode() {
        modeGroup.check(R.id.modeAdb);
        modeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            rootMode = checkedId == R.id.modeRoot;
            if (rootMode) checkRootAsync();
            else {
                connection.setText("● ADB bridge 待用");
                connection.setTextColor(ContextCompat.getColor(this, R.color.brand_primary));
            }
        });
    }

    private void configurePresets() {
        captureModeSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Arrays.asList("瞬时日志（当前快照）", "历史日志（读取缓冲区）", "持续日志（未来日志）")));
        captureModeSpinner.setSelection(0);
        captureModeSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) { continuous.setChecked(position == 2); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        List<String> labels = new ArrayList<>();
        for (LogPreset preset : LogPreset.values()) labels.add(preset.getTitle() + "  ·  " + preset.getDescription());
        presetSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        presetSpinner.setSelection(0);
    }

    private void loadApps() {
        status.setText("正在读取应用列表…");
        background.submit(() -> {
            List<AppInfo> loaded = AppRepository.list(this);
            runOnUiThread(() -> {
                apps.clear();
                apps.addAll(loaded);
                List<String> labels = new ArrayList<>();
                labels.add("全部应用（系统日志）");
                for (AppInfo app : apps) labels.add(app.getLabel() + "\n" + app.getPackageName());
                appSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
                selectedPackages.clear();
                selectedAppsText.setText("当前按全部应用采集");
                status.setText("已读取 " + apps.size() + " 个应用。请选择目标后开始采集。");
            });
        });
    }

    private void checkRootAsync() {
        connection.setText("● 正在检测 Root 授权…");
        background.submit(() -> {
            boolean granted = new RootCommandExecutor().hasRoot();
            runOnUiThread(() -> {
                connection.setText(granted ? "● Root 已授权" : "● 未获得 Root，点击后会再次请求");
                connection.setTextColor(ContextCompat.getColor(this, granted ? R.color.brand_secondary : R.color.brand_error));
                if (!granted) new AlertDialog.Builder(this).setTitle("Root 模式不可用").setMessage("设备没有授予 su 权限。你仍然可以切回 ADB 模式，或者在 Magisk/超级用户管理器中允许日志助手后重试。\n\nRoot 模式会尝试读取 dmesg、pstore 和 /proc/last_kmsg，部分 ROM 仍可能拒绝访问。").setPositiveButton("知道了", null).show();
            });
        });
    }

    private void showWirelessGuide() {
        new AlertDialog.Builder(this).setTitle("打开无线调试").setMessage("1. 打开系统设置 → 关于手机，连续点击版本号开启开发者选项。\n\n2. 进入开发者选项 → 无线调试，打开开关。\n\n3. Android 11 以上可以使用“使用配对码配对设备”。配对后仍需要 Shizuku 或外部 ADB bridge 提供 shell 通道，普通 APK 不能伪造桌面 adb 的授权。\n\n4. 回到日志助手后先运行一次基础诊断，查看 CAPABILITIES.txt 中的实际权限。").setNegativeButton("知道了", null).setPositiveButton("打开设置", (dialog, which) -> {
            try { startActivity(new Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS")); }
            catch (Exception ignored) { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
        }).show();
    }

    private void toggleCapture() {
        if (capturing) {
            startService(new Intent(this, LogCaptureService.class).setAction(LogCaptureService.ACTION_STOP));
            return;
        }
        LogPreset preset = LogPreset.values()[Math.max(0, presetSpinner.getSelectedItemPosition())];
        List<String> packages = new ArrayList<>(selectedPackages);
        if (packages.isEmpty() && appSpinner.getSelectedItemPosition() > 0 && appSpinner.getSelectedItemPosition() - 1 < apps.size()) packages.add(apps.get(appSpinner.getSelectedItemPosition() - 1).getPackageName());
        Set<CaptureOptions.LogType> types = EnumSet.copyOf(preset.getTypes());
        if (rootMode) types.add(CaptureOptions.LogType.KERNEL);
        CaptureMode mode = captureModeSpinner.getSelectedItemPosition() == 2 ? CaptureMode.CONTINUOUS : (captureModeSpinner.getSelectedItemPosition() == 1 ? CaptureMode.HISTORY : CaptureMode.INSTANT);
        Intent intent = LogCaptureService.startIntent(this, rootMode, mode, packages, preset.name().toLowerCase(), types, 30);
        ContextCompat.startForegroundService(this, intent);
        capturing = true;
        status.setText("正在启动采集…");
        updateCaptureButton();
    }

    private void chooseApps() {
        if (apps.isEmpty()) { Toast.makeText(this, "应用列表还没读取完", Toast.LENGTH_SHORT).show(); return; }
        String[] labels = new String[apps.size()];
        boolean[] checked = new boolean[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            labels[i] = apps.get(i).getLabel() + "\n" + apps.get(i).getPackageName();
            checked[i] = selectedPackages.contains(apps.get(i).getPackageName());
        }
        new AlertDialog.Builder(this).setTitle("选择一个或多个应用").setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
            String pkg = apps.get(which).getPackageName();
            if (isChecked && !selectedPackages.contains(pkg)) selectedPackages.add(pkg);
            if (!isChecked) selectedPackages.remove(pkg);
        }).setNegativeButton("取消", null).setPositiveButton("应用", (dialog, which) -> {
            selectedAppsText.setText(selectedPackages.isEmpty() ? "当前按全部应用采集" : "已选择 " + selectedPackages.size() + " 个应用，将分别采集进程日志");
        }).show();
    }

    private void scheduleCapture() {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MINUTE, 5);
        DatePickerDialog dateDialog = new DatePickerDialog(this, (view, year, month, day) -> {
            TimePickerDialog timeDialog = new TimePickerDialog(this, (timeView, hour, minute) -> {
                Calendar trigger = Calendar.getInstance();
                trigger.set(year, month, day, hour, minute, 0);
                if (trigger.getTimeInMillis() <= System.currentTimeMillis()) { Toast.makeText(this, "请选择未来的时间", Toast.LENGTH_LONG).show(); return; }
                LogPreset preset = LogPreset.values()[Math.max(0, presetSpinner.getSelectedItemPosition())];
                List<String> packages = new ArrayList<>(selectedPackages);
                if (packages.isEmpty() && appSpinner.getSelectedItemPosition() > 0 && appSpinner.getSelectedItemPosition() - 1 < apps.size()) packages.add(apps.get(appSpinner.getSelectedItemPosition() - 1).getPackageName());
                Set<CaptureOptions.LogType> types = EnumSet.copyOf(preset.getTypes());
                if (rootMode) types.add(CaptureOptions.LogType.KERNEL);
                CaptureMode mode = captureModeSpinner.getSelectedItemPosition() == 2 ? CaptureMode.CONTINUOUS : (captureModeSpinner.getSelectedItemPosition() == 1 ? CaptureMode.HISTORY : CaptureMode.INSTANT);
                ScheduleReceiver.schedule(this, trigger.getTimeInMillis(), LogCaptureService.startIntent(this, rootMode, mode, packages, preset.name().toLowerCase(), types, 30));
                status.setText("已安排在 " + String.format("%04d-%02d-%02d %02d:%02d", year, month + 1, day, hour, minute) + " 采集");
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true);
            timeDialog.show();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        dateDialog.show();
    }

    private void updateCaptureButton() {
        captureButton.setText(capturing ? R.string.stop_capture : R.string.start_capture);
        captureButton.setIconResource(capturing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play);
    }

    private void shareLatest() {
        File latest = latestCapture();
        if (latest == null) {
            Toast.makeText(this, "还没有可分享的采集目录", Toast.LENGTH_SHORT).show();
            return;
        }
        background.submit(() -> {
            try {
                File shareDir = new File(getCacheDir(), "shared");
                if (!shareDir.exists()) shareDir.mkdirs();
                File archive = ArchiveUtils.zip(latest, new File(shareDir, latest.getName() + ".zip"));
                Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", archive);
                runOnUiThread(() -> {
                    Intent send = new Intent(Intent.ACTION_SEND).setType("application/zip").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(send, "分享日志压缩包"));
                });
            } catch (Exception error) {
                runOnUiThread(() -> Toast.makeText(this, "压缩失败：" + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private File latestCapture() {
        File root = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "captures");
        File[] directories = root.listFiles(File::isDirectory);
        if (directories == null || directories.length == 0) return null;
        Arrays.sort(directories, Comparator.comparingLong(File::lastModified).reversed());
        return directories[0];
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1001);
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024f);
        return String.format("%.1f MB", bytes / 1024f / 1024f);
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(LogCaptureService.ACTION_STATUS);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(statusReceiver, filter, RECEIVER_NOT_EXPORTED);
        else registerReceiver(statusReceiver, filter);
    }

    @Override protected void onStop() {
        try { unregisterReceiver(statusReceiver); } catch (IllegalArgumentException ignored) { }
        super.onStop();
    }

    @Override protected void onDestroy() { background.shutdownNow(); super.onDestroy(); }
}
