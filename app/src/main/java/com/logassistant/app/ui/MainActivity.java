package com.logassistant.app.ui;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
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
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.EditText;
import android.text.InputType;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.WindowCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.logassistant.app.R;
import com.logassistant.app.data.AppRepository;
import com.logassistant.app.data.RootCommandExecutor;
import com.logassistant.app.data.ShizukuCommandExecutor;
import com.logassistant.app.data.WirelessAdbCommandExecutor;
import com.logassistant.app.domain.AppInfo;
import com.logassistant.app.domain.CaptureOptions;
import com.logassistant.app.domain.CaptureOptions.CaptureMode;
import com.logassistant.app.domain.LogPreset;
import com.logassistant.app.service.LogCaptureService;
import com.logassistant.app.service.ScheduleReceiver;
import com.logassistant.app.service.WirelessAdbPairingService;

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
    private View contentRoot;
    private boolean rootMode;
    private boolean capturing;
    private MaterialButton appScopeButton;
    private Spinner presetSpinner;
    private Spinner captureModeSpinner;
    private Spinner futureDurationSpinner;
    private CompactRangeSlider pastRangeSeekBar;
    private TextView pastRangeLabel;
    private SwitchMaterial continuous;
    private MaterialButton captureButton;
    private TextView connection;
    private TextView status;
    private TextView path;
    private TextView selectedAppsText;
    private MaterialButtonToggleGroup modeGroup;
    private View pastPanel;
    private View futurePanel;
    private View nowPanel;
    private CaptureMode uiMode = CaptureMode.HISTORY;
    private int customFutureMinutes = 30;
    private int pastHours = 1;
    private boolean pastInfinite;
    private boolean durationDialogShowing;
    private final BroadcastReceiver statusReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            if (WirelessAdbPairingService.ACTION_STATUS_CHANGED.equals(intent.getAction())) {
                if (!rootMode && connection != null) {
                    connection.setText("● 无线 ADB 已连接，采集会直接使用 adbd shell");
                    connection.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.brand_primary));
                }
                return;
            }
            if (!LogCaptureService.ACTION_STATUS.equals(intent.getAction())) return;
            String message = intent.getStringExtra(LogCaptureService.EXTRA_STATUS);
            String directory = intent.getStringExtra(LogCaptureService.EXTRA_PATH);
            long bytes = intent.getLongExtra(LogCaptureService.EXTRA_BYTES, 0);
            status.setText(message + (bytes > 0 ? "\n已写入 " + formatBytes(bytes) : ""));
            path.setText(directory == null ? "" : directory);
            path.setVisibility(directory == null || directory.isEmpty() ? View.GONE : View.VISIBLE);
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
        contentRoot = getLayoutInflater().inflate(R.layout.activity_main, null, false);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(contentRoot);
        if (Build.VERSION.SDK_INT >= 24) {
            setContentView(LogAssistantGlassHostKt.createLogAssistantGlassView(this, contentRoot, 0, index -> {
                onGlassModeSelected(index);
                return kotlin.Unit.INSTANCE;
            }));
        } else {
            LiquidGlassBottomBar fallbackBar = new LiquidGlassBottomBar(this);
            fallbackBar.setSelectedIndex(0);
            fallbackBar.setOnModeSelectedListener(this::onGlassModeSelected);
            float density = getResources().getDisplayMetrics().density;
            android.widget.FrameLayout.LayoutParams fallbackParams = new android.widget.FrameLayout.LayoutParams(-1, (int) (56 * density));
            fallbackParams.gravity = android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL;
            fallbackParams.leftMargin = (int) (18 * density);
            fallbackParams.rightMargin = (int) (18 * density);
            fallbackParams.bottomMargin = (int) (4 * density);
            ((android.widget.FrameLayout) contentRoot).addView(fallbackBar, fallbackParams);
            setContentView(contentRoot);
        }
        bindViews(contentRoot);
        configureMode();
        configurePresets();
        loadApps();
        requestNotificationPermissionIfNeeded();
    }

    private void bindViews(View root) {
        appScopeButton = root.findViewById(R.id.appScopeButton);
        presetSpinner = root.findViewById(R.id.presetSpinner);
        captureModeSpinner = root.findViewById(R.id.captureModeSpinner);
        pastRangeSeekBar = root.findViewById(R.id.pastRangeSeekBar);
        pastRangeLabel = root.findViewById(R.id.pastRangeLabel);
        futureDurationSpinner = root.findViewById(R.id.futureDurationSpinner);
        continuous = root.findViewById(R.id.switchContinuous);
        captureButton = root.findViewById(R.id.btnCapture);
        connection = root.findViewById(R.id.txtConnection);
        status = root.findViewById(R.id.txtStatus);
        path = root.findViewById(R.id.txtPath);
        selectedAppsText = root.findViewById(R.id.txtSelectedApps);
        modeGroup = root.findViewById(R.id.modeGroup);
        pastPanel = root.findViewById(R.id.pastPanel);
        futurePanel = root.findViewById(R.id.futurePanel);
        nowPanel = root.findViewById(R.id.nowPanel);
        root.findViewById(R.id.btnAbout).setOnClickListener(v -> showAboutDialog());
        captureButton.setOnClickListener(v -> toggleCapture());
        root.findViewById(R.id.btnRefreshApps).setOnClickListener(v -> loadApps());
        root.findViewById(R.id.btnChooseApps).setOnClickListener(v -> chooseApps());
        appScopeButton.setOnClickListener(v -> chooseApps());
        root.findViewById(R.id.btnSchedule).setOnClickListener(v -> scheduleCapture());
        root.findViewById(R.id.btnWirelessHelp).setOnClickListener(v -> showWirelessGuide());
        root.findViewById(R.id.btnShare).setOnClickListener(v -> shareLatest());
    }

    private void onGlassModeSelected(int index) {
        if (index == 0) setCaptureMode(CaptureMode.HISTORY);
        else if (index == 1) setCaptureMode(CaptureMode.CONTINUOUS);
        else setCaptureMode(CaptureMode.INSTANT);
    }

    private void configureMode() {
        modeGroup.check(R.id.modeAdb);
        modeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            rootMode = checkedId == R.id.modeRoot;
            if (rootMode) checkRootAsync();
            else {
                connection.setText(WirelessAdbCommandExecutor.isConfigured(this)
                        ? "● 无线 ADB 已连接，采集会直接使用 adbd shell"
                        : (ShizukuCommandExecutor.isReady()
                        ? "● Shizuku 已授权，采集会使用 UID 2000 shell"
                        : "● 尚未建立 ADB / Shizuku shell 通道"));
                connection.setTextColor(ContextCompat.getColor(this, R.color.brand_primary));
            }
        });
    }

    private void configurePresets() {
        captureModeSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Arrays.asList("过去", "未来", "现在")));
        pastRangeSeekBar.setMax(25);
        pastRangeSeekBar.setProgress(1);
        updatePastRange(1);
        pastRangeSeekBar.setOnRangeChangeListener((progress, fromUser) -> updatePastRange(progress));
        pastRangeSeekBar.setOnLongClickListener(v -> { showPastHoursDialog(); return true; });
        pastRangeLabel.setOnLongClickListener(v -> { showPastHoursDialog(); return true; });
        futureDurationSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Arrays.asList("持续 30 分钟", "持续 1 小时", "持续 2 小时", "持续 6 小时", "持续到手动停止（最长 24 小时）", "自定义时长")));
        futureDurationSpinner.setSelection(0);
        futureDurationSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                if (position == 5 && !durationDialogShowing) {
                    durationDialogShowing = true;
                    showCustomDurationDialog(() -> durationDialogShowing = false);
                }
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        List<String> labels = new ArrayList<>();
        for (LogPreset preset : LogPreset.values()) labels.add(preset.getTitle() + "  ·  " + preset.getDescription());
        presetSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        presetSpinner.setSelection(0);
        setCaptureMode(CaptureMode.HISTORY);
    }

    private void updatePastRange(int progress) {
        if (progress >= 25) {
            pastInfinite = true;
            pastRangeLabel.setText("无限");
            return;
        }
        pastInfinite = false;
        pastHours = Math.max(1, progress);
        pastRangeLabel.setText(pastHours + " 小时");
    }

    private void showPastHoursDialog() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("小时，例如 36");
        input.setText(pastInfinite ? "" : String.valueOf(pastHours));
        new AlertDialog.Builder(this).setTitle("输入过去的小时数").setMessage("可以输入任意正整数。需要全部保留日志时，把滑块拉到最右边的“无限”。").setView(input).setNegativeButton("取消", null).setPositiveButton("应用", (dialog, which) -> {
            try {
                int value = Math.max(1, Integer.parseInt(input.getText().toString().trim()));
                pastHours = value;
                pastInfinite = false;
                pastRangeLabel.setText(value + " 小时");
                pastRangeSeekBar.setProgress(Math.min(24, value));
            } catch (NumberFormatException ignored) { }
        }).show();
    }

    private void setCaptureMode(CaptureMode mode) {
        uiMode = mode;
        pastPanel.setVisibility(mode == CaptureMode.HISTORY ? View.VISIBLE : View.GONE);
        futurePanel.setVisibility(mode == CaptureMode.CONTINUOUS ? View.VISIBLE : View.GONE);
        nowPanel.setVisibility(mode == CaptureMode.INSTANT ? View.VISIBLE : View.GONE);
        continuous.setChecked(mode == CaptureMode.CONTINUOUS);
        captureModeSpinner.setSelection(mode == CaptureMode.HISTORY ? 0 : mode == CaptureMode.CONTINUOUS ? 1 : 2);
    }

    private void loadApps() {
        status.setText("正在读取应用列表…");
        background.submit(() -> {
            List<AppInfo> loaded = AppRepository.list(this);
            runOnUiThread(() -> {
                apps.clear();
                apps.addAll(loaded);
                selectedPackages.clear();
                appScopeButton.setText("全部应用（系统日志）");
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
        new AlertDialog.Builder(this)
                .setTitle("选择 ADB 授权方式")
                .setMessage("Android 11 以上支持无线调试。系统无线调试路径由日志助手自己完成配对，端点由 mDNS 自动发现。开始监听后，请在系统设置中点击“使用配对码配对设备”，再直接在日志助手的状态栏通知中输入 6 位配对码。关闭页面不会中断监听，配对码不会交给 Shizuku。你也可以选择 Shizuku，由 Shizuku 把已经获得的 shell 能力授权给日志助手。")
                .setNegativeButton("关闭", null)
                .setNeutralButton("从 Shizuku 获取", (dialog, which) -> {
                    if (!AdbAuthorization.openShizuku(this)) Toast.makeText(this, "没有找到 Shizuku，请先安装官方版本", Toast.LENGTH_LONG).show();
                })
                .setPositiveButton("设置无线 ADB", (dialog, which) -> WirelessAdbDialog.show(this, () -> {
                    connection.setText("● 无线 ADB 已连接，采集会直接使用 adbd shell");
                    connection.setTextColor(ContextCompat.getColor(this, R.color.brand_primary));
                }))
                .show();
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("开源与第三方声明")
                .setMessage("日志助手采用 AGPL-3.0-or-later 开源。底栏的同源实现来自 LiquidGlassBar，它的 NOTICE 记录了 KernelSU FloatingBottomBar、Lens 和拖拽交互的来源。当前 APK 在 Android 6.0 上使用兼容 Java 绘制，在 Android 7.0 以上保持相同的拖拽和选中胶囊交互。\n\nLiquidGlassBar\nhttps://github.com/wzhdgithub/LiquidGlassBar\n\nKernelSU\nhttps://github.com/tiann/KernelSU\n\nKadb 与 Kadb mDNS\nhttps://github.com/flyfishxu/Kadb\nhttps://github.com/flyfishxu/Kadb/blob/main/docs/mdns.md\n\nShizuku RemoteInput 配对交互参考\nhttps://github.com/RikkaApps/Shizuku/blob/master/manager/src/main/java/moe/shizuku/manager/adb/AdbPairingService.kt\n\nShizuku API\nhttps://github.com/RikkaApps/Shizuku-API/blob/master/README.md")
                .setNegativeButton("打开 LiquidGlassBar", (dialog, which) -> openUrl("https://github.com/wzhdgithub/LiquidGlassBar"))
                .setNeutralButton("打开 KernelSU", (dialog, which) -> openUrl("https://github.com/tiann/KernelSU"))
                .setPositiveButton("知道了", null)
                .show();
    }

    private void openUrl(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception ignored) { Toast.makeText(this, url, Toast.LENGTH_LONG).show(); }
    }

    private void toggleCapture() {
        if (capturing) {
            startService(new Intent(this, LogCaptureService.class).setAction(LogCaptureService.ACTION_STOP));
            return;
        }
        Intent intent = buildCaptureIntent(uiMode);
        ContextCompat.startForegroundService(this, intent);
        capturing = true;
        status.setText("正在启动采集…");
        updateCaptureButton();
    }

    private Intent buildCaptureIntent(CaptureMode mode) {
        LogPreset preset = LogPreset.values()[Math.max(0, presetSpinner.getSelectedItemPosition())];
        List<String> packages = new ArrayList<>(selectedPackages);
        Set<CaptureOptions.LogType> types = EnumSet.copyOf(preset.getTypes());
        if (rootMode) types.add(CaptureOptions.LogType.KERNEL);
        int maxMinutes = mode == CaptureMode.CONTINUOUS ? futureDurationMinutes() : 1;
        int lookback = 0;
        String scope = "";
        if (mode == CaptureMode.HISTORY) {
            lookback = pastInfinite ? 0 : pastHours * 60;
            scope = pastInfinite ? "无限：设备保留的全部日志" : "最近 " + pastHours + " 小时";
        } else if (mode == CaptureMode.INSTANT) {
            lookback = 5;
            scope = "最近 5 分钟";
        } else {
            scope = "持续未来日志";
        }
        Intent intent = LogCaptureService.startIntent(this, rootMode, mode, packages, preset.name().toLowerCase(), types, maxMinutes);
        intent.putExtra(LogCaptureService.EXTRA_LOOKBACK_MINUTES, lookback);
        intent.putExtra(LogCaptureService.EXTRA_HISTORY_SCOPE, scope);
        return intent;
    }

    private int futureDurationMinutes() {
        switch (futureDurationSpinner.getSelectedItemPosition()) {
            case 1: return 60;
            case 2: return 120;
            case 3: return 360;
            case 4: return 1440;
            case 5: return customFutureMinutes;
            default: return 30;
        }
    }

    private void chooseApps() {
        if (apps.isEmpty()) { Toast.makeText(this, "应用列表还没读取完", Toast.LENGTH_SHORT).show(); return; }
        AppScopeDialog.show(this, apps, selectedPackages, packages -> {
            selectedPackages.clear();
            selectedPackages.addAll(packages);
            if (selectedPackages.isEmpty()) {
                appScopeButton.setText("全部应用（系统日志）");
                selectedAppsText.setText("当前按全部应用采集");
            } else {
                appScopeButton.setText("已选 " + selectedPackages.size() + " 个应用");
                selectedAppsText.setText("已选择 " + selectedPackages.size() + " 个应用，将分别采集进程日志");
            }
        });
    }

    private void scheduleCapture() {
        if (futureDurationSpinner.getSelectedItemPosition() == 5) {
            showCustomDurationDialog(() -> scheduleCaptureAt(futureDurationMinutes()));
            return;
        }
        scheduleCaptureAt(futureDurationMinutes());
    }

    private void scheduleCaptureAt(int durationMinutes) {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.MINUTE, 5);
        DatePickerDialog dateDialog = new DatePickerDialog(this, (view, year, month, day) -> {
            TimePickerDialog timeDialog = new TimePickerDialog(this, (timeView, hour, minute) -> {
                Calendar trigger = Calendar.getInstance();
                trigger.set(year, month, day, hour, minute, 0);
                if (trigger.getTimeInMillis() <= System.currentTimeMillis()) { Toast.makeText(this, "请选择未来的时间", Toast.LENGTH_LONG).show(); return; }
                Intent capture = buildCaptureIntent(CaptureMode.CONTINUOUS);
                capture.putExtra(LogCaptureService.EXTRA_MAX_MINUTES, durationMinutes);
                ScheduleReceiver.schedule(this, trigger.getTimeInMillis(), capture);
                status.setText("已安排在 " + String.format("%04d-%02d-%02d %02d:%02d", year, month + 1, day, hour, minute) + " 采集");
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true);
            timeDialog.show();
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        dateDialog.show();
    }

    private void showCustomDurationDialog(Runnable after) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("分钟，例如 45");
        input.setText(String.valueOf(customFutureMinutes));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("自定义持续时间").setMessage("请输入采集分钟数，最多 1440 分钟（24 小时）。").setView(input).setNegativeButton("取消", null).setPositiveButton("保存", (dialogInterface, which) -> {
            try { customFutureMinutes = Math.max(1, Math.min(1440, Integer.parseInt(input.getText().toString().trim()))); } catch (NumberFormatException ignored) { customFutureMinutes = 30; }
            if (after != null) after.run();
        }).create();
        dialog.setOnDismissListener(ignored -> durationDialogShowing = false);
        dialog.show();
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
        filter.addAction(WirelessAdbPairingService.ACTION_STATUS_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(statusReceiver, filter, RECEIVER_NOT_EXPORTED);
        else registerReceiver(statusReceiver, filter);
        if (!rootMode && WirelessAdbCommandExecutor.isConfigured(this)) {
            connection.setText("● 无线 ADB 已连接，采集会直接使用 adbd shell");
            connection.setTextColor(ContextCompat.getColor(this, R.color.brand_primary));
        }
    }

    @Override protected void onStop() {
        try { unregisterReceiver(statusReceiver); } catch (IllegalArgumentException ignored) { }
        super.onStop();
    }

    @Override protected void onDestroy() { background.shutdownNow(); super.onDestroy(); }
}
