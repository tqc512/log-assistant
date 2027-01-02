package com.logassistant.app.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.WindowCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.logassistant.app.R;
import com.logassistant.app.data.CaptureHistory;
import com.logassistant.app.data.ThemePreference;

import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Shows each captured file with direct export and long-press viewing actions. */
public final class CaptureReportActivity extends PredictiveBackActivity {
    private static final Comparator<File> FILE_NAME_COMPARATOR = new Comparator<File>() {
        @Override public int compare(File left, File right) {
            return left.getName().compareToIgnoreCase(right.getName());
        }
    };
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private TextView summary;
    private LinearLayout filesContainer;
    private CaptureHistory.Entry latest;

    @Override protected void onCreate(Bundle state) {
        ThemePreference.apply(this);
        super.onCreate(state);
        setContentView(R.layout.activity_capture_report);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(findViewById(R.id.captureReportRoot));
        ((MaterialToolbar) findViewById(R.id.captureReportToolbar)).setNavigationOnClickListener(v -> finish());
        summary = findViewById(R.id.txtCaptureReportSummary);
        filesContainer = findViewById(R.id.captureReportFilesContainer);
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
                    latest = null;
                    summary.setText("还没有采集记录");
                    showEmptyFiles("完成一次采集后，这里会列出每个日志文件。点击右侧“导出”分享，长按文件行打开查看器。");
                    return;
                }
                latest = entries.get(0);
                String capturedAt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                        .format(new java.util.Date(latest.getDirectory().lastModified()));
                summary.setText("目录：" + latest.getDirectory().getName() +
                        "\n采集时间：" + capturedAt +
                        "\n状态：" + (latest.isComplete() ? "已完成" : "进行中或未完成") +
                        " · 总大小 " + formatBytes(latest.getBytes()));
                renderFiles(latest.getDirectory());
            });
        });
    }

    private void renderFiles(File directory) {
        filesContainer.removeAllViews();
        File[] children = directory.listFiles();
        if (children == null || children.length == 0) {
            showEmptyFiles("没有可见日志文件");
            return;
        }
        Arrays.sort(children, FILE_NAME_COMPARATOR);
        int count = addFileRows(children, "");
        if (count == 0) showEmptyFiles("没有可见日志文件");
    }

    private int addFileRows(File[] children, String prefix) {
        int count = 0;
        for (File child : children) {
            if (child.isDirectory()) {
                File[] nested = child.listFiles();
                if (nested == null) continue;
                Arrays.sort(nested, FILE_NAME_COMPARATOR);
                count += addFileRows(nested, prefix + child.getName() + "/");
            } else if (child.isFile()) {
                addFileRow(child, prefix + child.getName());
                count++;
            }
        }
        return count;
    }

    private void addFileRow(File file, String displayPath) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardElevation(0f);
        card.setRadius(dp(18));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(ContextCompat.getColor(this, R.color.brand_surface_variant));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = dp(8);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(8), dp(8), dp(8));
        TextView label = new TextView(this);
        label.setText(displayPath + "\n" + formatBytes(file.length()));
        label.setTextColor(ContextCompat.getColor(this, android.R.color.primary_text_light));
        label.setTextSize(13f);
        label.setTypeface(android.graphics.Typeface.MONOSPACE);
        label.setLineSpacing(0f, 1.15f);
        label.setGravity(Gravity.CENTER_VERTICAL);
        label.setContentDescription("长按打开 " + displayPath);
        row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialButton export = new MaterialButton(this);
        export.setText("导出");
        export.setTextSize(12f);
        export.setMinHeight(dp(40));
        export.setMinimumHeight(dp(40));
        export.setPadding(dp(10), 0, dp(10), 0);
        export.setContentDescription("导出 " + displayPath);
        export.setOnClickListener(v -> shareFile(file));
        row.addView(export, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));

        View.OnLongClickListener openListener = v -> {
            openFileViewer(file);
            return true;
        };
        card.setOnLongClickListener(openListener);
        label.setOnLongClickListener(openListener);
        card.addView(row, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        filesContainer.addView(card, cardParams);
    }

    private void showEmptyFiles(String message) {
        filesContainer.removeAllViews();
        TextView empty = new TextView(this);
        empty.setText(message);
        empty.setTextColor(ContextCompat.getColor(this, android.R.color.secondary_text_light));
        empty.setTextSize(13f);
        empty.setPadding(dp(8), dp(14), dp(8), dp(14));
        filesContainer.addView(empty, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void openFileViewer(File file) {
        if (!file.isFile()) {
            Toast.makeText(this, "文件已经不存在", Toast.LENGTH_SHORT).show();
            loadLatest();
            return;
        }
        Intent intent = new Intent(this, LogFileViewerActivity.class)
                .putExtra(LogFileViewerActivity.EXTRA_FILE_PATH, file.getAbsolutePath());
        startActivity(intent);
    }

    private void shareFile(File file) {
        if (!file.isFile()) {
            Toast.makeText(this, "文件已经不存在", Toast.LENGTH_SHORT).show();
            loadLatest();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType(mimeType(file))
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_SUBJECT, "日志助手日志文件 " + file.getName())
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri("日志助手日志文件", uri));
            startActivity(Intent.createChooser(send, "导出日志文件"));
        } catch (Exception error) {
            Toast.makeText(this, "无法导出文件：" + error.getMessage(), Toast.LENGTH_LONG).show();
        }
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
        Arrays.sort(children, FILE_NAME_COMPARATOR);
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
        Arrays.sort(nested, FILE_NAME_COMPARATOR);
        for (File child : nested) appendManifestEntry(result, child, prefix + file.getName() + "/");
    }

    private static String mimeType(File file) {
        String name = file.getName().toLowerCase(Locale.US);
        if (name.endsWith(".json")) return "application/json";
        if (name.endsWith(".xml")) return "application/xml";
        if (name.endsWith(".html") || name.endsWith(".htm")) return "text/html";
        if (name.endsWith(".csv")) return "text/csv";
        if (name.endsWith(".zip")) return "application/zip";
        return "text/plain";
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
