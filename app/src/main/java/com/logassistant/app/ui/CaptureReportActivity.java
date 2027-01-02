package com.logassistant.app.ui;

import android.content.Intent;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.logassistant.app.R;
import com.logassistant.app.data.ThemePreference;
import com.logassistant.app.data.CaptureHistory;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shows a safe manifest of the newest capture before raw logs are shared. */
public final class CaptureReportActivity extends AppCompatActivity {
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private TextView summary;
    private TextView files;
    private CaptureHistory.Entry latest;

    @Override protected void onCreate(Bundle state) {
        ThemePreference.apply(this);
        super.onCreate(state);
        setContentView(R.layout.activity_capture_report);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(findViewById(R.id.captureReportRoot));
        ((MaterialToolbar) findViewById(R.id.captureReportToolbar)).setNavigationOnClickListener(v -> finish());
        summary = findViewById(R.id.txtCaptureReportSummary);
        files = findViewById(R.id.txtCaptureReportFiles);
        findViewById(R.id.btnShareCaptureManifest).setOnClickListener(v -> shareManifest());
        findViewById(R.id.btnCopyCapturePath).setOnClickListener(v -> copyPath());
        findViewById(R.id.btnRefreshCaptureManifest).setOnClickListener(v -> loadLatest());
        loadLatest();
    }

    @Override protected void onDestroy() {
        background.shutdownNow();
        super.onDestroy();
    }

    private void loadLatest() {
        background.submit(() -> {
            List<CaptureHistory.Entry> entries = CaptureHistory.list(this);
            runOnUiThread(() -> {
                if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) return;
                if (entries.isEmpty()) {
                    summary.setText("还没有采集记录");
                    files.setText("完成一次采集后，这里会列出文件清单。");
                    return;
                }
                latest = entries.get(0);
                String capturedAt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                        .format(new java.util.Date(latest.getDirectory().lastModified()));
                summary.setText("目录：" + latest.getDirectory().getName() +
                        "\n采集时间：" + capturedAt +
                        "\n状态：" + (latest.isComplete() ? "已完成" : "进行中或未完成") +
                        " · 总大小 " + formatBytes(latest.getBytes()));
                files.setText(manifestText(latest.getDirectory()));
            });
        });
    }

    private void shareManifest() {
        if (latest == null) {
            Toast.makeText(this, "还没有可分享的采集清单", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "日志助手采集清单 " + latest.getDirectory().getName());
        intent.putExtra(Intent.EXTRA_TEXT, manifestText(latest.getDirectory()));
        startActivity(Intent.createChooser(intent, "分享采集清单"));
    }

    private void copyPath() {
        if (latest == null) {
            Toast.makeText(this, "还没有可复制的采集目录", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("日志助手采集目录", latest.getDirectory().getAbsolutePath()));
        Toast.makeText(this, "采集目录路径已复制", Toast.LENGTH_SHORT).show();
    }

    private static String manifestText(File directory) {
        StringBuilder result = new StringBuilder();
        result.append("日志助手采集清单\n目录：").append(directory.getName()).append('\n');
        File[] children = directory.listFiles();
        if (children == null || children.length == 0) return result.append("没有可见文件").toString();
        java.util.Arrays.sort(children, new java.util.Comparator<File>() {
            @Override public int compare(File left, File right) { return left.getName().compareTo(right.getName()); }
        });
        for (File child : children) appendManifestEntry(result, child, "");
        return result.toString();
    }

    private static void appendManifestEntry(StringBuilder result, File file, String prefix) {
        if (file.isFile()) {
            result.append("• ").append(prefix).append(file.getName()).append(" · ").append(formatBytes(file.length())).append('\n');
            return;
        }
        File[] nested = file.listFiles();
        if (nested == null) return;
        java.util.Arrays.sort(nested, new java.util.Comparator<File>() {
            @Override public int compare(File left, File right) { return left.getName().compareTo(right.getName()); }
        });
        for (File child : nested) appendManifestEntry(result, child, prefix + file.getName() + "/");
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
