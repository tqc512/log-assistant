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
import com.logassistant.app.R;
import com.logassistant.app.data.AppRepository;
import com.logassistant.app.data.CaptureHistory;
import com.logassistant.app.data.CaptureProfileStore;
import com.logassistant.app.data.RootCommandExecutor;
import com.logassistant.app.data.ShizukuCommandExecutor;
import com.logassistant.app.data.WirelessAdbCommandExecutor;
import com.logassistant.app.data.ThemePreference;
import com.logassistant.app.data.StorageGuard;
import com.logassistant.app.domain.AppInfo;
import com.logassistant.app.domain.CaptureOptions;
import com.logassistant.app.domain.CaptureOptions.CaptureMode;
import com.logassistant.app.domain.LogPreset;
import com.logassistant.app.service.LogCaptureService;
import com.logassistant.app.service.ScheduleReceiver;
import com.logassistant.app.service.WirelessAdbPairingService;

import java.io.File;
import java.io.IOException;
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
    private CompactRangeSlider futureDurationSeekBar;
    private TextView futureDurationLabel;
    private CompactRangeSlider pastRangeSeekBar;
    private TextView pastRangeLabel;
    private MaterialButton captureButton;
    private TextView connection;
    private TextView status;
    private TextView path;
    private TextView selectedAppsText;
    private TextView recentSummary;
    private MaterialButtonToggleGroup modeGroup;
    private View pastPanel;
    private View futurePanel;
    private View nowPanel;
    private CaptureMode uiMode = CaptureMode.HISTORY;
    private int customFutureMinutes = 30;
    private int pastHours = 1;
    private boolean pastInfinite;
    private boolean durationDialogShowing;
    private CaptureProfileStore.Profile savedProfile;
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
            if ("采集完成".equals(message) || (message != null && message.startsWith("采集失败"))) refreshRecentCaptureSummary();
        }
    };

    @Override protected void onCreate(Bundle state) {
        ThemePreference.apply(this);
        super.onCreate(state);
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        savedProfile = CaptureProfileStore.load(this);
        if (!prefs.getBoolean(KEY_DONE, false)) {
            startActivity(new Intent(this, OnboardingActivity.class));
            finish();
            return;
        }
        contentRoot = getLayoutInflater().inflate(R.layout.activity_main, null, false);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(contentRoot);
        setContentView(LogAssistantMaterialHostKt.createLogAssistantMaterialView(this, contentRoot, savedProfile.modeIndex, index -> {
            onMaterialModeSelected(index);
            return kotlin.Unit.INSTANCE;
        }));
        bindViews(contentRoot);
        selectedPackages.addAll(savedProfile.packageNames);
        configureMode();
        configurePresets();
        loadApps();
        refreshRecentCaptureSummary();
        requestNotificationPermissionIfNeeded();
    }

    private void bindViews(View root) {
        appScopeButton = root.findViewById(R.id.appScopeButton);
        presetSpinner = root.findViewById(R.id.presetSpinner);
        captureModeSpinner = root.findViewById(R.id.captureModeSpinner);
        pastRangeSeekBar = root.findViewById(R.id.pastRangeSeekBar);
        pastRangeLabel = root.findViewById(R.id.pastRangeLabel);
        futureDurationSeekBar = root.findViewById(R.id.futureDurationSeekBar);
        futureDurationLabel = root.findViewById(R.id.futureDurationLabel);
        captureButton = root.findViewById(R.id.btnCapture);
        connection = root.findViewById(R.id.txtConnection);
        status = root.findViewById(R.id.txtStatus);
        path = root.findViewById(R.id.txtPath);
        selectedAppsText = root.findViewById(R.id.txtSelectedApps);
        recentSummary = root.findViewById(R.id.txtRecentSummary);
        modeGroup = root.findViewById(R.id.modeGroup);
        pastPanel = root.findViewById(R.id.pastPanel);
        futurePanel = root.findViewById(R.id.futurePanel);
        nowPanel = root.findViewById(R.id.nowPanel);
        root.findViewById(R.id.btnSettings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        captureButton.setOnClickListener(v -> toggleCapture());
        root.findViewById(R.id.btnRefreshApps).setOnClickListener(v -> loadApps());
        root.findViewById(R.id.btnChooseApps).setOnClickListener(v -> chooseApps());
        appScopeButton.setOnClickListener(v -> chooseApps());
        root.findViewById(R.id.btnSchedule).setOnClickListener(v -> scheduleCapture());
        root.findViewById(R.id.btnWirelessHelp).setOnClickListener(v -> showWirelessGuide());
        root.findViewById(R.id.btnShare).setOnClickListener(v -> shareLatest());
        root.findViewById(R.id.btnRefreshHistory).setOnClickListener(v -> refreshRecentCaptureSummary());
    }

    private void onMaterialModeSelected(int index) {
        if (index == 0) setCaptureMode(CaptureMode.HISTORY);
        else if (index == 1) setCaptureMode(CaptureMode.CONTINUOUS);
        else setCaptureMode(CaptureMode.INSTANT);
    }

    private void startCaptureService() {
        Intent intent = buildCaptureIntent(uiMode);
        ContextCompat.startForegroundService(this, intent);
        capturing = true;
        status.setText("正在启动采集…");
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
        CaptureProfileStore.Profile initialProfile = savedProfile;
        captureModeSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Arrays.asList("过去", "未来", "现在")));
        pastRangeSeekBar.setMax(25);
        pastRangeSeekBar.setProgress(1);
        updatePastRange(1);
        pastRangeSeekBar.setOnRangeChangeListener((progress, fromUser) -> updatePastRange(progress));
        pastRangeSeekBar.setOnLongClickListener(v -> { showPastHoursDialog(); return true; });
        pastRangeLabel.setOnLongClickListener(v -> { showPastHoursDialog(); return true; });
        futureDurationSeekBar.setMax(7);
        futureDurationSeekBar.setOnRangeChangeListener((progress, fromUser) -> updateFutureDuration(progress));
        futureDurationSeekBar.setOnLongClickListener(v -> {
            if (!durationDialogShowing) {
                durationDialogShowing = true;
                showCustomDurationDialog(() -> durationDialogShowing = false);
            }
            return true;
        });
        futureDurationLabel.setOnLongClickListener(v -> {
            if (!durationDialogShowing) {
                durationDialogShowing = true;
                showCustomDurationDialog(() -> durationDialogShowing = false);
            }
            return true;
        });
        futureDurationSeekBar.setProgress(Math.min(initialProfile.futureDurationPosition, 7));
        updateFutureDuration(futureDurationSeekBar.getProgress());
        List<String> labels = new ArrayList<>();
        for (LogPreset preset : LogPreset.values()) labels.add(preset.getTitle() + "  ·  " + preset.getDescription());
        presetSpinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels));
        presetSpinner.setSelection(Math.min(initialProfile.presetPosition, Math.max(0, labels.size() - 1)));
        presetSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) { saveProfile(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });
        pastHours = initialProfile.pastHours;
        pastInfinite = initialProfile.pastInfinite;
        pastRangeSeekBar.setProgress(pastInfinite ? 25 : Math.min(24, pastHours));
        pastRangeLabel.setText(pastInfinite ? "无限" : pastHours + " 小时");
        customFutureMinutes = initialProfile.customFutureMinutes;
        setCaptureMode(initialProfile.modeIndex == 0 ? CaptureMode.HISTORY : initialProfile.modeIndex == 1 ? CaptureMode.CONTINUOUS : CaptureMode.INSTANT);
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
        saveProfile();
    }

    private void updateFutureDuration(int progress) {
        String label;
        switch (progress) {
            case 1: label = "持续 1 小时"; break;
            case 2: label = "持续 2 小时"; break;
            case 3: label = "持续 6 小时"; break;
            case 4: label = "持续 24 小时"; break;
            case 5: label = "持续 4 小时"; break;
            case 6: label = "持续 12 小时"; break;
            case 7: label = "自定义 · " + customFutureMinutes + " 分钟"; break;
            default: label = "持续 30 分钟"; break;
        }
        futureDurationLabel.setText(label);
        saveProfile();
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
                saveProfile();
            } catch (NumberFormatException ignored) { }
        }).show();
    }

    private void setCaptureMode(CaptureMode mode) {
        uiMode = mode;
        if (pastPanel.getParent() instanceof android.view.ViewGroup) {
            android.transition.AutoTransition transition = new android.transition.AutoTransition();
            transition.setDuration(220L);
            android.transition.TransitionManager.beginDelayedTransition((android.view.ViewGroup) pastPanel.getParent(), transition);
        }
        pastPanel.setVisibility(mode == CaptureMode.HISTORY ? View.VISIBLE : View.GONE);
        futurePanel.setVisibility(mode == CaptureMode.CONTINUOUS ? View.VISIBLE : View.GONE);
        nowPanel.setVisibility(mode == CaptureMode.INSTANT ? View.VISIBLE : View.GONE);
        captureModeSpinner.setSelection(mode == CaptureMode.HISTORY ? 0 : mode == CaptureMode.CONTINUOUS ? 1 : 2);
        saveProfile();
    }

    private void loadApps() {
        status.setText("正在读取应用列表…");
        background.submit(() -> {
            List<AppInfo> loaded = AppRepository.list(this);
            runOnUiThread(() -> {
                if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) return;
                apps.clear();
                apps.addAll(loaded);
                updateScopeSummary();
                status.setText("已读取 " + apps.size() + " 个应用。请选择目标后开始采集。");
            });
        });
    }

    private void checkRootAsync() {
        connection.setText("● 正在检测 Root 授权…");
        background.submit(() -> {
            boolean granted = new RootCommandExecutor().hasRoot();
            runOnUiThread(() -> {
                if (!rootMode || isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) return;
                if (!granted) rootMode = false;
                connection.setText(granted ? "● Root 已授权" : "● 未获得 Root，已切回 ADB 模式");
                connection.setTextColor(ContextCompat.getColor(this, granted ? R.color.brand_secondary : R.color.brand_primary));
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

    private void toggleCapture() {
        if (capturing) {
            startService(new Intent(this, LogCaptureService.class).setAction(LogCaptureService.ACTION_STOP));
            return;
        }
        long freeBytes = StorageGuard.availableBytes(this);
        if (freeBytes < StorageGuard.MIN_FREE_BYTES) {
            new AlertDialog.Builder(this)
                    .setTitle("存储空间不足")
                    .setMessage("当前应用可用空间约 " + formatBytes(freeBytes) + "，持续采集可能很快中断。建议先清理旧采集，再开始。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("仍然开始", (dialog, which) -> startCaptureService())
                    .show();
            return;
        }
        startCaptureService();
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
        switch (futureDurationSeekBar.getProgress()) {
            case 1: return 60;
            case 2: return 120;
            case 3: return 360;
            case 4: return 1440;
            case 5: return 240;
            case 6: return 720;
            case 7: return customFutureMinutes;
            default: return 30;
        }
    }

    private void chooseApps() {
        if (apps.isEmpty()) { Toast.makeText(this, "应用列表还没读取完", Toast.LENGTH_SHORT).show(); return; }
        AppScopeDialog.show(this, apps, selectedPackages, packages -> {
            selectedPackages.clear();
            selectedPackages.addAll(packages);
            updateScopeSummary();
        });
    }

    private void updateScopeSummary() {
        if (appScopeButton == null || selectedAppsText == null) return;
        if (selectedPackages.isEmpty()) {
            appScopeButton.setText("全部应用（系统日志）");
            selectedAppsText.setText("当前按全部应用采集");
        } else {
            appScopeButton.setText("已选 " + selectedPackages.size() + " 个应用");
            selectedAppsText.setText("已选择 " + selectedPackages.size() + " 个应用，将分别采集进程日志");
        }
        saveProfile();
    }

    private void saveProfile() {
        if (savedProfile == null || presetSpinner == null || futureDurationSeekBar == null) return;
        int mode = uiMode == CaptureMode.HISTORY ? 0 : uiMode == CaptureMode.CONTINUOUS ? 1 : 2;
        savedProfile = new CaptureProfileStore.Profile(
                mode,
                Math.max(0, presetSpinner.getSelectedItemPosition()),
                Math.max(0, futureDurationSeekBar.getProgress()),
                customFutureMinutes,
                pastHours,
                pastInfinite,
                selectedPackages
        );
        CaptureProfileStore.save(this, savedProfile);
    }

    private void refreshRecentCaptureSummary() {
        if (recentSummary == null) return;
        background.submit(() -> {
            List<CaptureHistory.Entry> entries = CaptureHistory.list(this);
            runOnUiThread(() -> {
                if (isFinishing() || (Build.VERSION.SDK_INT >= 17 && isDestroyed())) return;
                if (entries.isEmpty()) {
                    recentSummary.setText("还没有采集记录");
                    return;
                }
                CaptureHistory.Entry latest = entries.get(0);
                String state = latest.isComplete() ? "已完成" : "进行中或未完成";
                recentSummary.setText("共 " + entries.size() + " 次 · 最新 " + latest.getDirectory().getName() + " · " + state + " · " + formatBytes(latest.getBytes()) + "\n可用空间：" + formatBytes(StorageGuard.availableBytes(this)));
            });
        });
    }

    private void scheduleCapture() {
        if (futureDurationSeekBar.getProgress() == 7) {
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
            futureDurationSeekBar.setProgress(7);
            updateFutureDuration(7);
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
        new AlertDialog.Builder(this)
                .setTitle("分享最新采集")
                .setMessage("将压缩并分享最新目录\n文件数：" + countFiles(latest) + "\n大小：" + formatBytes(directoryBytes(latest)) + "\n\n日志可能包含通知内容、账号标识和网络地址，请确认接收方可信。")
                .setNegativeButton("取消", null)
                .setPositiveButton("继续分享", (dialog, which) -> {
                    Toast.makeText(this, "正在压缩采集目录…", Toast.LENGTH_SHORT).show();
                    background.submit(() -> {
            try {
                File shareDir = new File(getCacheDir(), "shared");
                if (!shareDir.exists()) shareDir.mkdirs();
                File[] oldArchives = shareDir.listFiles((dir, name) -> name.endsWith(".zip"));
                long cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L;
                if (oldArchives != null) for (File old : oldArchives) if (old.lastModified() < cutoff) old.delete();
                File archive = ArchiveUtils.zip(latest, new File(shareDir, latest.getName() + ".zip"));
                if (!archive.isFile() || archive.length() == 0L) throw new IOException("压缩包为空");
                Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", archive);
                runOnUiThread(() -> {
                    Intent send = new Intent(Intent.ACTION_SEND).setType("application/zip")
                            .putExtra(Intent.EXTRA_STREAM, uri)
                            .putExtra(Intent.EXTRA_SUBJECT, "日志助手采集 " + latest.getName())
                            .putExtra(Intent.EXTRA_TEXT, "日志助手采集压缩包\n目录：" + latest.getName() + "\n生成时间：" + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(new java.util.Date()) + "\n请在分享前确认其中没有不希望外传的隐私信息。")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    send.setClipData(android.content.ClipData.newRawUri("日志助手采集", uri));
                    Toast.makeText(this, "压缩完成：" + formatBytes(archive.length()), Toast.LENGTH_SHORT).show();
                    startActivity(Intent.createChooser(send, "分享日志压缩包"));
                });
            } catch (Exception error) {
                runOnUiThread(() -> Toast.makeText(this, "压缩失败：" + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
                }).show();
    }

    private static long directoryBytes(File directory) {
        File[] children = directory.listFiles();
        if (children == null) return 0L;
        long total = 0L;
        for (File child : children) total += child.isDirectory() ? directoryBytes(child) : child.length();
        return total;
    }

    private static int countFiles(File directory) {
        File[] children = directory.listFiles();
        if (children == null) return 0;
        int total = 0;
        for (File child : children) total += child.isDirectory() ? countFiles(child) : 1;
        return total;
    }

    private File latestCapture() {
        File root = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "captures");
        File[] directories = root.listFiles(File::isDirectory);
        if (directories == null || directories.length == 0) return null;
        Arrays.sort(directories, new Comparator<File>() {
            @Override public int compare(File left, File right) {
                return Long.compare(right.lastModified(), left.lastModified());
            }
        });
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
        ContextCompat.registerReceiver(this, statusReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
        if (!rootMode && WirelessAdbCommandExecutor.isConfigured(this)) {
            connection.setText("● 无线 ADB 已连接，采集会直接使用 adbd shell");
            connection.setTextColor(ContextCompat.getColor(this, R.color.brand_primary));
        }
    }

    @Override protected void onStop() {
        try { unregisterReceiver(statusReceiver); } catch (IllegalArgumentException ignored) { }
        saveProfile();
        super.onStop();
    }

    @Override protected void onDestroy() { background.shutdownNow(); super.onDestroy(); }
}
