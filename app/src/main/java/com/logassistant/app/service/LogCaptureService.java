package com.logassistant.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.logassistant.app.R;
import com.logassistant.app.data.AdbBridge;
import com.logassistant.app.data.CommandExecutor;
import com.logassistant.app.data.RootCommandExecutor;
import com.logassistant.app.data.CapabilityProbe;
import com.logassistant.app.domain.CaptureOptions;
import com.logassistant.app.domain.CommandBuilder;
import com.logassistant.app.domain.CommandResult;
import com.logassistant.app.domain.CommandSpec;
import com.logassistant.app.domain.CaptureOptions.CaptureMode;
import com.logassistant.app.ui.MainActivity;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Foreground collector with rotation limits so continuous capture remains safe for storage. */
public final class LogCaptureService extends Service {
    public static final String ACTION_START = "com.logassistant.app.action.START_CAPTURE";
    public static final String ACTION_STOP = "com.logassistant.app.action.STOP_CAPTURE";
    public static final String ACTION_STATUS = "com.logassistant.app.action.CAPTURE_STATUS";
    public static final String EXTRA_ROOT = "root";
    public static final String EXTRA_CONTINUOUS = "continuous";
    public static final String EXTRA_PACKAGE = "package";
    public static final String EXTRA_PACKAGES = "packages";
    public static final String EXTRA_MODE = "capture_mode";
    public static final String EXTRA_LOOKBACK_MINUTES = "lookback_minutes";
    public static final String EXTRA_HISTORY_SCOPE = "history_scope";
    public static final String EXTRA_PRESET = "preset";
    public static final String EXTRA_TYPES = "types";
    public static final String EXTRA_MAX_MINUTES = "max_minutes";
    public static final String EXTRA_STATUS = "status";
    public static final String EXTRA_PATH = "path";
    public static final String EXTRA_BYTES = "bytes";
    private static final int NOTIFICATION_ID = 2201;
    private static final long CYCLE_DELAY_MS = 8000L;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final AtomicBoolean running = new AtomicBoolean(false);
    private File currentDirectory;

    public static Intent startIntent(android.content.Context context, boolean root, boolean continuous, String packageName, String preset, Set<CaptureOptions.LogType> types, int maxMinutes) {
        java.util.ArrayList<String> packages = new java.util.ArrayList<>();
        if (packageName != null && !packageName.isBlank()) packages.add(packageName);
        return startIntent(context, root, continuous ? CaptureMode.CONTINUOUS : CaptureMode.INSTANT, packages, preset, types, maxMinutes);
    }

    public static Intent startIntent(android.content.Context context, boolean root, CaptureMode mode, List<String> packages, String preset, Set<CaptureOptions.LogType> types, int maxMinutes) {
        Intent intent = new Intent(context, LogCaptureService.class).setAction(ACTION_START);
        intent.putExtra(EXTRA_ROOT, root);
        intent.putExtra(EXTRA_CONTINUOUS, mode == CaptureMode.CONTINUOUS);
        intent.putStringArrayListExtra(EXTRA_PACKAGES, new ArrayList<>(packages));
        intent.putExtra(EXTRA_PACKAGE, packages.isEmpty() ? "" : packages.get(0));
        intent.putExtra(EXTRA_MODE, mode.name());
        intent.putExtra(EXTRA_PRESET, preset);
        ArrayList<String> values = new ArrayList<>();
        for (CaptureOptions.LogType type : types) values.add(type.name());
        intent.putStringArrayListExtra(EXTRA_TYPES, values);
        intent.putExtra(EXTRA_MAX_MINUTES, maxMinutes);
        return intent;
    }

    @Override public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopCapture();
            return START_NOT_STICKY;
        }
        if (intent != null && ACTION_START.equals(intent.getAction()) && running.compareAndSet(false, true)) {
            boolean root = intent.getBooleanExtra(EXTRA_ROOT, false);
            boolean continuous = intent.getBooleanExtra(EXTRA_CONTINUOUS, false);
            String pkg = intent.getStringExtra(EXTRA_PACKAGE);
            ArrayList<String> packages = intent.getStringArrayListExtra(EXTRA_PACKAGES);
            String preset = intent.getStringExtra(EXTRA_PRESET);
            ArrayList<String> names = intent.getStringArrayListExtra(EXTRA_TYPES);
            int maxMinutes = intent.getIntExtra(EXTRA_MAX_MINUTES, 30);
            int lookbackMinutes = intent.getIntExtra(EXTRA_LOOKBACK_MINUTES, 0);
            String historyScope = intent.getStringExtra(EXTRA_HISTORY_SCOPE);
            String modeName = intent.getStringExtra(EXTRA_MODE);
            startForeground(NOTIFICATION_ID, buildNotification("准备中…", true));
            worker.submit(() -> collect(root, continuous, pkg, packages, preset, names, maxMinutes, modeName, lookbackMinutes, historyScope));
        }
        return START_NOT_STICKY;
    }

    private void collect(boolean root, boolean continuous, String pkg, ArrayList<String> packages, String preset, ArrayList<String> names, int maxMinutes, String modeName, int lookbackMinutes, String historyScope) {
        Set<CaptureOptions.LogType> types = EnumSet.noneOf(CaptureOptions.LogType.class);
        if (names != null) for (String name : names) try { types.add(CaptureOptions.LogType.valueOf(name)); } catch (IllegalArgumentException ignored) { }
        if (packages == null) {
            packages = new ArrayList<>();
            if (pkg != null && !pkg.isBlank()) packages.add(pkg);
        }
        CaptureMode mode;
        try { mode = CaptureMode.valueOf(modeName == null ? (continuous ? "CONTINUOUS" : "INSTANT") : modeName); } catch (IllegalArgumentException error) { mode = continuous ? CaptureMode.CONTINUOUS : CaptureMode.INSTANT; }
        CaptureOptions options = new CaptureOptions(types, packages, mode, 256L * 1024L * 1024L, maxMinutes, lookbackMinutes, historyScope);
        CommandExecutor executor = root ? new RootCommandExecutor() : AdbBridge.create(this);
        if (root && !((RootCommandExecutor) executor).hasRoot()) {
            sendStatus("Root 授权失败，请在 Magisk 或超级用户管理器中允许本应用", "", 0);
            running.set(false);
            stopForegroundCompat();
            stopSelf();
            return;
        }
        long started = System.currentTimeMillis();
        long deadline = started + options.getMaxMinutes() * 60_000L;
        try {
            currentDirectory = createCaptureDirectory(preset);
            writeMetadata(currentDirectory, root, options, executor.getDisplayName());
            writeText(new File(currentDirectory, "CAPABILITIES.txt"), CapabilityProbe.run(executor, root));
            int cycle = 0;
            while (running.get() && (options.isContinuous() ? System.currentTimeMillis() < deadline : cycle == 0)) {
                cycle++;
                for (CommandSpec command : CommandBuilder.forCapture(options, root)) {
                    if (!running.get()) break;
                    File output = new File(currentDirectory, String.format(Locale.US, "%02d-%s.log", cycle, command.getLabel()));
                    try (FileOutputStream stream = new FileOutputStream(output)) {
                        executor.stream(command, stream, Math.min(deadline, System.currentTimeMillis() + (options.isContinuous() ? CYCLE_DELAY_MS : 30_000L)));
                    } catch (Exception error) {
                        writeError(output, command, error);
                    }
                    sendStatus("正在采集 " + command.getLabel(), currentDirectory.getAbsolutePath(), directoryBytes(currentDirectory));
                    if (directoryBytes(currentDirectory) >= options.getMaxBytes()) {
                        writeText(new File(currentDirectory, "ROTATED.txt"), "达到安全大小限制，已停止本次采集。\n");
                        running.set(false);
                        break;
                    }
                }
                if (options.isContinuous() && running.get()) Thread.sleep(CYCLE_DELAY_MS);
            }
            writeText(new File(currentDirectory, "COMPLETE.txt"), "采集完成 " + new Date() + "\n");
            sendStatus("采集完成", currentDirectory.getAbsolutePath(), directoryBytes(currentDirectory));
        } catch (Exception error) {
            sendStatus("采集失败：" + error.getMessage(), currentDirectory == null ? "" : currentDirectory.getAbsolutePath(), 0);
        } finally {
            running.set(false);
            stopForegroundCompat();
            stopSelf();
        }
    }

    private void stopCapture() {
        running.set(false);
        sendStatus("正在停止…", currentDirectory == null ? "" : currentDirectory.getAbsolutePath(), currentDirectory == null ? 0 : directoryBytes(currentDirectory));
        stopForegroundCompat();
        stopSelf();
    }

    private void stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
    }

    private File createCaptureDirectory(String preset) throws IOException {
        File root = new File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS), "captures");
        if (!root.exists() && !root.mkdirs()) throw new IOException("无法创建采集目录");
        String time = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
        File directory = new File(root, time + "-" + (preset == null ? "capture" : preset));
        if (!directory.mkdirs()) throw new IOException("无法创建采集目录");
        return directory;
    }

    private void writeMetadata(File dir, boolean root, CaptureOptions options, String transport) throws IOException {
        String text = "日志助手采集\n时间=" + new Date() + "\n模式=" + (root ? "Root" : "ADB") + "\ntransport=" + transport + "\n目标应用=" + (options.getPackageNames().isEmpty() ? "全部" : options.getPackageNames()) + "\n采集类型=" + options.getMode() + "\n历史范围=" + options.getHistoryScope() + "\n回溯分钟=" + options.getLookbackMinutes() + "\n持续模式=" + options.isContinuous() + "\n日志类型=" + options.getTypes() + "\n说明=部分厂商 ROM 会限制 shell 可见的日志范围，失败项会保留 .log 文件并写入错误信息。\n";
        writeText(new File(dir, "README.txt"), text);
    }

    private void writeError(File output, CommandSpec command, Exception error) {
        try { writeText(output, "命令：" + command.asCommandLine() + "\n错误：" + error + "\n"); } catch (IOException ignored) { }
    }

    private void writeText(File file, String text) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) { writer.write(text); }
    }

    private long directoryBytes(File directory) {
        if (directory == null || !directory.exists()) return 0;
        File[] files = directory.listFiles();
        long total = 0;
        if (files != null) for (File file : files) total += file.isFile() ? file.length() : directoryBytes(file);
        return total;
    }

    private void sendStatus(String status, String path, long bytes) {
        Intent intent = new Intent(ACTION_STATUS).setPackage(getPackageName());
        intent.putExtra(EXTRA_STATUS, status);
        intent.putExtra(EXTRA_PATH, path);
        intent.putExtra(EXTRA_BYTES, bytes);
        sendBroadcast(intent);
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null && running.get()) manager.notify(NOTIFICATION_ID, buildNotification(status, true));
    }

    private Notification buildNotification(String text, boolean ongoing) {
        Intent stop = new Intent(this, LogCaptureService.class).setAction(ACTION_STOP);
        PendingIntent pending = PendingIntent.getService(this, 1, stop, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, getString(R.string.notification_channel))
                .setSmallIcon(R.drawable.ic_app)
                .setContentTitle(getString(R.string.notification_title))
                .setContentText(text)
                .setOngoing(ongoing)
                .setOnlyAlertOnce(true)
                .addAction(0, getString(R.string.notification_stop), pending)
                .build();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(getString(R.string.notification_channel), getString(R.string.notification_channel), NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    @Override public void onDestroy() { running.set(false); worker.shutdownNow(); super.onDestroy(); }
    @Nullable @Override public IBinder onBind(Intent intent) { return null; }
}
