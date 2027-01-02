package com.logassistant.app.ui;

import android.content.Intent;
import android.content.ClipData;
import android.net.Uri;
import android.os.Build;
import android.os.StatFs;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import android.content.pm.PackageInfo;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.content.FileProvider;

import com.logassistant.app.R;
import com.logassistant.app.data.ThemePreference;
import com.logassistant.app.data.CaptureHistory;
import com.logassistant.app.data.CapabilityProbe;
import com.logassistant.app.data.CommandExecutor;
import com.logassistant.app.data.ShellCommandExecutor;
import com.logassistant.app.data.StorageGuard;
import com.logassistant.app.data.RootCommandExecutor;
import com.logassistant.app.data.ShizukuCommandExecutor;
import com.logassistant.app.data.WirelessAdbCommandExecutor;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Beginner-friendly capability and local capture-storage dashboard. */
public final class DiagnosticsActivity extends AppCompatActivity {
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private TextView deviceSummary;
    private TextView channelSummary;
    private TextView storageSummary;
    private TextView latestSummary;
    private TextView recentSummary;
    private String lastCapabilityReport;

    @Override protected void onCreate(Bundle state) {
        ThemePreference.apply(this);
        super.onCreate(state);
        setContentView(R.layout.activity_diagnostics);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(findViewById(R.id.diagnosticsRoot));
        ((com.google.android.material.appbar.MaterialToolbar) findViewById(R.id.diagnosticsToolbar)).setNavigationOnClickListener(v -> finish());
        deviceSummary = findViewById(R.id.txtDeviceSummary);
        channelSummary = findViewById(R.id.txtChannelSummary);
        storageSummary = findViewById(R.id.txtStorageSummary);
        latestSummary = findViewById(R.id.txtLatestSummary);
        recentSummary = findViewById(R.id.txtRecentSummary);
        findViewById(R.id.btnRefreshDiagnostics).setOnClickListener(v -> refresh());
        findViewById(R.id.btnClearCompleted).setOnClickListener(v -> confirmClearCompleted());
        findViewById(R.id.btnOpenCaptureReport).setOnClickListener(v -> startActivity(new Intent(this, CaptureReportActivity.class)));
        findViewById(R.id.btnShareDiagnostics).setOnClickListener(v -> shareDiagnostics());
        findViewById(R.id.btnProbeCapabilities).setOnClickListener(v -> probeCapabilities());
        findViewById(R.id.btnExportDiagnosticBundle).setOnClickListener(v -> exportDiagnosticBundle());
        refresh();
    }

    @Override protected void onDestroy() {
        background.shutdownNow();
        super.onDestroy();
    }

    private void refresh() {
        deviceSummary.setText("正在读取设备信息…");
        channelSummary.setText("正在检查授权通道…");
        storageSummary.setText("正在统计采集目录…");
        latestSummary.setText("正在读取最新采集…");
        recentSummary.setText("正在读取最近记录…");
        background.submit(() -> {
            List<CaptureHistory.Entry> entries = CaptureHistory.list(this);
            long bytes = CaptureHistory.totalBytes(this);
            boolean root = new RootCommandExecutor().hasRoot();
            boolean shizuku = ShizukuCommandExecutor.isReady();
            boolean wireless = WirelessAdbCommandExecutor.isConfigured(this);
            runOnUiThread(() -> {
                if (isFinishing() || (Build.VERSION.SDK_INT >= 17 && isDestroyed())) return;
                String appVersion = "未知";
                try { appVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) { }
                deviceSummary.setText("日志助手 " + appVersion + "\nAndroid " + Build.VERSION.RELEASE + " · API " + Build.VERSION.SDK_INT +
                        "\n应用最低支持 API 23，当前构建目标 API 35。采集能力会按系统版本和厂商策略自动降级。");
                channelSummary.setText("无线 ADB：" + (wireless ? "已配置" : "未配置") +
                        "\nShizuku：" + (shizuku ? "已授权" : "未授权") +
                        "\nRoot：" + (root ? "已获得 su" : "未获得 su"));
                int completeCount = 0;
                for (CaptureHistory.Entry entry : entries) if (entry.isComplete()) completeCount++;
                String refreshedAt = new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault()).format(new java.util.Date());
                long freeBytes = StorageGuard.availableBytes(this);
                java.io.File diagnosticsDir = new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS), "diagnostics");
                int capabilityReports = diagnosticsDir.listFiles((dir, name) -> name.startsWith("adb-capability-") && name.endsWith(".txt")) == null ? 0 : diagnosticsDir.listFiles((dir, name) -> name.startsWith("adb-capability-") && name.endsWith(".txt")).length;
                storageSummary.setText("共 " + entries.size() + " 次采集 · 占用 " + formatBytes(bytes) +
                        "\n已完成 " + completeCount + " 次 · 未完成 " + (entries.size() - completeCount) + " 次" +
                        "\n应用可用空间：" + formatBytes(freeBytes) +
                        "\n能力报告：" + capabilityReports + " 份" +
                        (freeBytes < StorageGuard.MIN_FREE_BYTES ? "\n建议：先清理已完成采集" : "") +
                        "\n本次扫描：" + refreshedAt +
                        "\n清理操作只会删除带有 COMPLETE.txt 的完整目录。");
                if (entries.isEmpty()) latestSummary.setText("还没有采集记录");
                else {
                    CaptureHistory.Entry latest = entries.get(0);
                    java.io.File largest = largestFile(latest.getDirectory());
                    latestSummary.setText("最新目录：" + latest.getDirectory().getName() +
                            "\n状态：" + (latest.isComplete() ? "已完成" : "进行中或未完成") +
                            " · 大小 " + formatBytes(latest.getBytes()) +
                            " · 文件数 " + countFiles(latest.getDirectory()) +
                            (largest == null ? "" : "\n最大文件：" + largest.getName() + " · " + formatBytes(largest.length())));
                }
                if (entries.isEmpty()) {
                    recentSummary.setText("还没有更多记录");
                } else {
                    StringBuilder list = new StringBuilder("最近记录\n");
                    int limit = Math.min(5, entries.size());
                    for (int i = 0; i < limit; i++) {
                        CaptureHistory.Entry entry = entries.get(i);
                        String time = new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
                                .format(new java.util.Date(entry.getDirectory().lastModified()));
                        list.append(i + 1).append(". ").append(time).append(" · ").append(entry.getDirectory().getName())
                                .append(" · ").append(entry.isComplete() ? "已完成" : "未完成")
                                .append(" · ").append(formatBytes(entry.getBytes())).append('\n');
                    }
                    recentSummary.setText(list.toString().trim());
                }
            });
        });
    }

    private void exportDiagnosticBundle() {
        Toast.makeText(this, "正在生成安全诊断包…", Toast.LENGTH_SHORT).show();
        background.submit(() -> {
            try {
                java.io.File staging = new java.io.File(getCacheDir(), "diagnostic-bundle");
                deleteRecursively(staging);
                if (!staging.mkdirs()) throw new java.io.IOException("无法创建临时目录");
                java.io.File summary = new java.io.File(staging, "summary.txt");
                String text = "日志助手安全诊断包\n生成时间：" + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(new java.util.Date()) +
                        "\n\n" + deviceSummary.getText() + "\n\n" + channelSummary.getText() + "\n\n" + storageSummary.getText() +
                        "\n\n" + latestSummary.getText() + "\n\n" + recentSummary.getText();
                try (java.io.FileOutputStream output = new java.io.FileOutputStream(summary)) {
                    output.write(text.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                }
                java.io.File reports = new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS), "diagnostics");
                java.io.File[] capabilityReports = reports.listFiles((dir, name) -> name.startsWith("adb-capability-") && name.endsWith(".txt"));
                if (capabilityReports != null) {
                    java.io.File reportDir = new java.io.File(staging, "capability-reports");
                    reportDir.mkdirs();
                    for (java.io.File report : capabilityReports) copyFile(report, new java.io.File(reportDir, report.getName()));
                }
                java.io.File destination = new java.io.File(getCacheDir(), "shared/log-assistant-diagnostic-bundle.zip");
                java.io.File shared = destination.getParentFile();
                if (!shared.exists()) shared.mkdirs();
                ArchiveUtils.zip(staging, destination);
                Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", destination);
                runOnUiThread(() -> {
                    Intent send = new Intent(Intent.ACTION_SEND).setType("application/zip")
                            .putExtra(Intent.EXTRA_STREAM, uri)
                            .putExtra(Intent.EXTRA_SUBJECT, "日志助手安全诊断包")
                            .putExtra(Intent.EXTRA_TEXT, "该诊断包只包含能力探测报告和采集摘要，不自动包含原始日志正文。")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    send.setClipData(android.content.ClipData.newRawUri("日志助手安全诊断包", uri));
                    Toast.makeText(this, "诊断包已生成：" + formatBytes(destination.length()), Toast.LENGTH_SHORT).show();
                    startActivity(Intent.createChooser(send, "分享安全诊断包"));
                });
            } catch (Exception error) {
                runOnUiThread(() -> Toast.makeText(this, "诊断包生成失败：" + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private static void deleteRecursively(java.io.File file) {
        if (file == null || !file.exists()) return;
        java.io.File[] children = file.listFiles();
        if (children != null) for (java.io.File child : children) deleteRecursively(child);
        file.delete();
    }

    /** Uses stream APIs available on the app's Android 6.0 minimum API. */
    private static void copyFile(java.io.File source, java.io.File destination) throws java.io.IOException {
        try (java.io.InputStream input = new java.io.FileInputStream(source);
             java.io.OutputStream output = new java.io.FileOutputStream(destination)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        }
    }

    private void probeCapabilities() {
        Toast.makeText(this, "正在运行只读能力探测…", Toast.LENGTH_SHORT).show();
        background.submit(() -> {
            CommandExecutor executor;
            boolean root = new RootCommandExecutor().hasRoot();
            if (root) executor = new RootCommandExecutor();
            else {
                CommandExecutor wirelessExecutor = WirelessAdbCommandExecutor.createIfConfigured(this);
                executor = wirelessExecutor != null ? wirelessExecutor
                        : (ShizukuCommandExecutor.isReady() ? new ShizukuCommandExecutor() : new ShellCommandExecutor(false));
            }
            String report = CapabilityProbe.run(executor, root);
            java.io.File reportFile = saveCapabilityReport(report);
            String savedPath = reportFile == null ? "未保存到文件" : reportFile.getAbsolutePath();
            int okCount = countOccurrences(report, "[ OK ]");
            int failCount = countOccurrences(report, "[ FAIL ]") + countOccurrences(report, "[ ERROR ]");
            runOnUiThread(() -> {
                if (isFinishing() || (Build.VERSION.SDK_INT >= 17 && isDestroyed())) return;
                lastCapabilityReport = report;
                TextView output = new TextView(this);
                output.setText(report);
                output.setTextIsSelectable(true);
                output.setPadding(32, 24, 32, 24);
                output.setTextSize(12);
                new AlertDialog.Builder(this)
                        .setTitle("ADB 能力探测结果 · 成功 " + okCount + " · 受限 " + failCount)
                        .setMessage("结果来自当前授权通道，只读执行，不会修改系统。\n已保存：" + savedPath)
                        .setView(output)
                        .setNeutralButton("复制", (dialog, which) -> {
                            android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("ADB 能力探测", lastCapabilityReport));
                            Toast.makeText(this, "探测报告已复制", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("分享", (dialog, which) -> {
                            Intent share = new Intent(Intent.ACTION_SEND);
                            share.setType("text/plain");
                            share.putExtra(Intent.EXTRA_SUBJECT, "日志助手 ADB 能力探测");
                            share.putExtra(Intent.EXTRA_TEXT, lastCapabilityReport);
                            startActivity(Intent.createChooser(share, "分享能力探测报告"));
                        })
                        .setPositiveButton("关闭", null)
                        .show();
            });
        });
    }

    private static int countOccurrences(String text, String token) {
        int count = 0;
        int offset = 0;
        while ((offset = text.indexOf(token, offset)) >= 0) { count++; offset += token.length(); }
        return count;
    }

    private java.io.File saveCapabilityReport(String report) {
        try {
            java.io.File directory = new java.io.File(getExternalFilesDir(android.os.Environment.DIRECTORY_DOCUMENTS), "diagnostics");
            if (!directory.exists() && !directory.mkdirs()) return null;
            java.io.File[] oldReports = directory.listFiles((dir, name) -> name.startsWith("adb-capability-") && name.endsWith(".txt"));
            long cutoff = System.currentTimeMillis() - 30L * 24L * 60L * 60L * 1000L;
            if (oldReports != null) for (java.io.File old : oldReports) if (old.lastModified() < cutoff) old.delete();
            String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US).format(new java.util.Date());
            java.io.File file = new java.io.File(directory, "adb-capability-" + stamp + ".txt");
            try (java.io.FileOutputStream output = new java.io.FileOutputStream(file)) {
                output.write(report.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
            return file;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void confirmClearCompleted() {
        new AlertDialog.Builder(this)
                .setTitle("清理已完成采集")
                .setMessage("会删除带有 COMPLETE.txt 的完整采集目录。进行中或未完成的目录会保留。此操作无法撤销。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清理", (dialog, which) -> background.submit(() -> {
                    int count = CaptureHistory.deleteCompleted(this);
                    runOnUiThread(() -> {
                        Toast.makeText(this, "已清理 " + count + " 个目录", Toast.LENGTH_SHORT).show();
                        refresh();
                    });
                })).show();
    }

    private void shareDiagnostics() {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "日志助手诊断报告");
        String version = "未知";
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            version = info.versionName;
        } catch (Exception ignored) { }
        String generatedAt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(new java.util.Date());
        intent.putExtra(Intent.EXTRA_TEXT, "日志助手诊断报告\n生成时间：" + generatedAt + "\n应用版本：" + version + "\n\n" +
                deviceSummary.getText() + "\n\n" + channelSummary.getText() + "\n\n" +
                storageSummary.getText() + "\n\n" + latestSummary.getText() + "\n\n" + recentSummary.getText());
        startActivity(Intent.createChooser(intent, "分享诊断报告"));
    }

    private static int countFiles(java.io.File directory) {
        java.io.File[] children = directory.listFiles();
        if (children == null) return 0;
        int total = 0;
        for (java.io.File child : children) total += child.isDirectory() ? countFiles(child) : 1;
        return total;
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static java.io.File largestFile(java.io.File directory) {
        java.io.File result = null;
        java.io.File[] children = directory.listFiles();
        if (children == null) return null;
        for (java.io.File child : children) {
            java.io.File candidate = child.isDirectory() ? largestFile(child) : child;
            if (candidate != null && (result == null || candidate.length() > result.length())) result = candidate;
        }
        return result;
    }
}
