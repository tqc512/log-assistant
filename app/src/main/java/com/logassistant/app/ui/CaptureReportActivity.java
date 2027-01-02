package com.logassistant.app.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.WindowCompat;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.logassistant.app.R;
import com.logassistant.app.data.CaptureHistory;
import com.logassistant.app.data.ThemePreference;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Historical capture browser with per-file export, multi-select and rename actions. */
public final class CaptureReportActivity extends PredictiveBackActivity {
    private static final long DOUBLE_TAP_TIMEOUT_MS = 320L;
    private static final Comparator<File> NEWEST_FILE_FIRST = new Comparator<File>() {
        @Override public int compare(File left, File right) {
            int byTime = Long.compare(right.lastModified(), left.lastModified());
            return byTime != 0 ? byTime : left.getName().compareToIgnoreCase(right.getName());
        }
    };

    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Set<String> selectedPaths = new LinkedHashSet<>();
    private final Map<String, MaterialCardView> visibleCards = new HashMap<>();
    private final Map<String, TextView> visibleNames = new HashMap<>();
    private TextView summary;
    private LinearLayout filesContainer;
    private MaterialToolbar toolbar;
    private MaterialCardView selectionBar;
    private TextView selectionCount;
    private MaterialButton shareSelected;
    private CaptureHistory.Entry latest;
    private String lastNameClickPath = "";
    private long lastNameClickAt;
    private Runnable pendingSingleTap;

    @Override protected void onCreate(Bundle state) {
        ThemePreference.apply(this);
        super.onCreate(state);
        setContentView(R.layout.activity_capture_report);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(findViewById(R.id.captureReportRoot));

        toolbar = findViewById(R.id.captureReportToolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        summary = findViewById(R.id.txtCaptureReportSummary);
        filesContainer = findViewById(R.id.captureReportFilesContainer);
        selectionBar = findViewById(R.id.captureSelectionBar);
        selectionCount = findViewById(R.id.txtCaptureSelectionCount);
        shareSelected = findViewById(R.id.btnShareSelectedLogs);
        shareSelected.setOnClickListener(v -> shareSelectedLogs());
        findViewById(R.id.btnCancelLogSelection).setOnClickListener(v -> clearSelection());
        findViewById(R.id.btnCopyCapturePath).setOnClickListener(v -> copyLatestPath());
        findViewById(R.id.btnRefreshCaptureManifest).setOnClickListener(v -> loadHistory());
        loadHistory();
    }

    @Override public void onBackPressed() {
        if (!selectedPaths.isEmpty()) {
            clearSelection();
            return;
        }
        super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (pendingSingleTap != null) mainHandler.removeCallbacks(pendingSingleTap);
        background.shutdownNow();
        super.onDestroy();
    }

    private void loadHistory() {
        selectedPaths.clear();
        visibleCards.clear();
        visibleNames.clear();
        updateSelectionBar();
        background.submit(() -> {
            List<CaptureHistory.Entry> entries = CaptureHistory.list(this);
            List<HistoryGroup> groups = new ArrayList<>();
            int fileCount = 0;
            long totalBytes = 0L;
            for (CaptureHistory.Entry entry : entries) {
                List<LogItem> items = new ArrayList<>();
                collectFiles(entry.getDirectory(), "", items);
                groups.add(new HistoryGroup(entry, items));
                fileCount += items.size();
                totalBytes += entry.getBytes();
            }
            final int displayedFileCount = fileCount;
            final long displayedBytes = totalBytes;
            runOnUiThread(() -> {
                if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) return;
                latest = entries.isEmpty() ? null : entries.get(0);
                if (entries.isEmpty()) {
                    summary.setText("还没有采集记录");
                    showEmptyFiles("完成一次采集后，所有日志会按时间倒序显示在这里。每次新的采集都会排在最上方。");
                    return;
                }
                CaptureHistory.Entry newest = entries.get(0);
                String capturedAt = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                        .format(new java.util.Date(newest.getCapturedAt()));
                summary.setText("共 " + entries.size() + " 次采集 · " + displayedFileCount + " 个日志文件 · " + formatBytes(displayedBytes)
                        + "\n最新采集：" + newest.getDirectory().getName() + " · " + capturedAt
                        + " · " + (newest.isComplete() ? "已完成" : "进行中或未完成"));
                renderHistory(groups);
            });
        });
    }

    private static void collectFiles(File directory, String prefix, List<LogItem> result) {
        File[] children = directory.listFiles();
        if (children == null) return;
        Arrays.sort(children, NEWEST_FILE_FIRST);
        for (File child : children) {
            if (child.isDirectory()) collectFiles(child, prefix + child.getName() + "/", result);
            else if (child.isFile()) result.add(new LogItem(child, prefix + child.getName()));
        }
    }

    private void renderHistory(List<HistoryGroup> groups) {
        filesContainer.removeAllViews();
        visibleCards.clear();
        visibleNames.clear();
        int shown = 0;
        int number = 0;
        for (HistoryGroup group : groups) {
            number++;
            addGroupHeader(group, number);
            for (LogItem item : group.files) {
                addFileRow(item, group.entry.getDirectory().getName());
                shown++;
            }
        }
        if (shown == 0) showEmptyFiles("采集目录存在，但里面还没有可见日志文件。");
    }

    private void addGroupHeader(HistoryGroup group, int number) {
        TextView header = new TextView(this);
        CaptureHistory.Entry entry = group.entry;
        header.setText("第 " + number + " 次采集 · " + entry.getDirectory().getName()
                + "\n" + (entry.isComplete() ? "已完成" : "进行中或未完成") + " · " + formatBytes(entry.getBytes()));
        header.setTextColor(ContextCompat.getColor(this, android.R.color.secondary_text_light));
        header.setTextSize(12f);
        header.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        header.setPadding(dp(8), dp(12), dp(8), dp(6));
        filesContainer.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void addFileRow(LogItem item, String captureName) {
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

        LinearLayout textColumn = new LinearLayout(this);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        textColumn.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = new TextView(this);
        name.setText(item.displayPath);
        name.setTextColor(ContextCompat.getColor(this, android.R.color.primary_text_light));
        name.setTextSize(14f);
        name.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
        name.setContentDescription("日志名称 " + item.displayPath + "，单击打开，双击重命名，长按多选");
        TextView details = new TextView(this);
        details.setText(captureName + " · " + formatBytes(item.file.length()));
        details.setTextColor(ContextCompat.getColor(this, android.R.color.secondary_text_light));
        details.setTextSize(11f);
        details.setTypeface(android.graphics.Typeface.MONOSPACE);
        textColumn.addView(name, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        textColumn.addView(details, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        row.addView(textColumn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MaterialButton export = new MaterialButton(this);
        export.setText("分享");
        export.setTextSize(12f);
        export.setMinHeight(dp(40));
        export.setMinimumHeight(dp(40));
        export.setPadding(dp(10), 0, dp(10), 0);
        export.setContentDescription("分享 " + item.displayPath);
        export.setOnClickListener(v -> shareFile(item.file));
        row.addView(export, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));

        View.OnLongClickListener selectListener = v -> {
            toggleSelection(item);
            return true;
        };
        card.setOnLongClickListener(selectListener);
        name.setOnLongClickListener(selectListener);
        card.setOnClickListener(v -> {
            if (!selectedPaths.isEmpty()) toggleSelection(item);
            else openFileViewer(item.file);
        });
        name.setOnClickListener(v -> handleNameClick(item));
        card.addView(row, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        filesContainer.addView(card, cardParams);
        visibleCards.put(item.file.getAbsolutePath(), card);
        visibleNames.put(item.file.getAbsolutePath(), name);
    }

    private void handleNameClick(LogItem item) {
        if (!selectedPaths.isEmpty()) {
            toggleSelection(item);
            return;
        }
        long now = SystemClock.uptimeMillis();
        String path = item.file.getAbsolutePath();
        if (path.equals(lastNameClickPath) && now - lastNameClickAt <= DOUBLE_TAP_TIMEOUT_MS) {
            if (pendingSingleTap != null) mainHandler.removeCallbacks(pendingSingleTap);
            pendingSingleTap = null;
            lastNameClickPath = "";
            lastNameClickAt = 0L;
            renameFile(item);
            return;
        }
        lastNameClickPath = path;
        lastNameClickAt = now;
        if (pendingSingleTap != null) mainHandler.removeCallbacks(pendingSingleTap);
        pendingSingleTap = () -> {
            pendingSingleTap = null;
            if (!isFinishing()) openFileViewer(item.file);
        };
        mainHandler.postDelayed(pendingSingleTap, DOUBLE_TAP_TIMEOUT_MS + 30L);
    }

    private void toggleSelection(LogItem item) {
        String path = item.file.getAbsolutePath();
        if (selectedPaths.contains(path)) selectedPaths.remove(path);
        else selectedPaths.add(path);
        updateSelectionBar();
        MaterialCardView card = visibleCards.get(path);
        TextView name = visibleNames.get(path);
        boolean selected = selectedPaths.contains(path);
        if (card != null) {
            card.setStrokeWidth(dp(selected ? 2 : 1));
            card.setStrokeColor(ContextCompat.getColor(this, selected ? R.color.brand_primary : R.color.brand_surface_variant));
        }
        if (name != null) name.setText((selected ? "✓ " : "") + item.displayPath);
    }

    private void updateSelectionBar() {
        boolean hasSelection = !selectedPaths.isEmpty();
        selectionBar.setVisibility(hasSelection ? View.VISIBLE : View.GONE);
        selectionCount.setText("已选 " + selectedPaths.size() + " 个日志");
        shareSelected.setEnabled(hasSelection);
        toolbar.setTitle(hasSelection ? "已选 " + selectedPaths.size() + " 项" : "日志历史");
    }

    private void clearSelection() {
        selectedPaths.clear();
        updateSelectionBar();
        for (Map.Entry<String, MaterialCardView> entry : visibleCards.entrySet()) {
            entry.getValue().setStrokeWidth(dp(1));
            entry.getValue().setStrokeColor(ContextCompat.getColor(this, R.color.brand_surface_variant));
        }
        for (Map.Entry<String, TextView> entry : visibleNames.entrySet()) {
            String path = entry.getKey();
            LogItem item = findVisibleItem(path);
            if (item != null) entry.getValue().setText(item.displayPath);
        }
    }

    private LogItem findVisibleItem(String path) {
        TextView nameView = visibleNames.get(path);
        if (nameView == null) return null;
        String value = nameView.getText().toString();
        if (value.startsWith("✓ ")) value = value.substring(2);
        return new LogItem(new File(path), value);
    }

    private void shareSelectedLogs() {
        List<File> files = new ArrayList<>();
        for (String path : selectedPaths) {
            File file = new File(path);
            if (file.isFile()) files.add(file);
        }
        if (files.isEmpty()) {
            Toast.makeText(this, "选中的日志已经不存在", Toast.LENGTH_SHORT).show();
            clearSelection();
            loadHistory();
            return;
        }
        shareFiles(files);
    }

    private void shareFile(File file) {
        if (!file.isFile()) {
            Toast.makeText(this, "文件已经不存在", Toast.LENGTH_SHORT).show();
            loadHistory();
            return;
        }
        shareFiles(Collections.singletonList(file));
    }

    private void shareFiles(List<File> files) {
        try {
            ArrayList<Uri> uris = new ArrayList<>();
            for (File file : files) {
                if (file.isFile()) uris.add(FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file));
            }
            if (uris.isEmpty()) {
                Toast.makeText(this, "没有可分享的日志文件", Toast.LENGTH_SHORT).show();
                return;
            }
            boolean multiple = uris.size() > 1;
            Intent send = new Intent(multiple ? Intent.ACTION_SEND_MULTIPLE : Intent.ACTION_SEND)
                    .setType(multiple ? "*/*" : mimeType(files.get(0)))
                    .putExtra(Intent.EXTRA_SUBJECT, "日志助手日志" + (multiple ? "（" + uris.size() + " 个文件）" : "文件"))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            ClipData clipData = ClipData.newRawUri("日志助手日志文件", uris.get(0));
            if (multiple) send.putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris);
            else send.putExtra(Intent.EXTRA_STREAM, uris.get(0));
            for (int index = 1; index < uris.size(); index++) clipData.addItem(new ClipData.Item(uris.get(index)));
            send.setClipData(clipData);
            startActivity(Intent.createChooser(send, multiple ? "分享多个日志文件" : "分享日志文件"));
        } catch (Exception error) {
            Toast.makeText(this, "无法分享日志：" + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void renameFile(LogItem item) {
        if (!item.file.isFile()) {
            Toast.makeText(this, "文件已经不存在", Toast.LENGTH_SHORT).show();
            loadHistory();
            return;
        }
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setSelectAllOnFocus(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setText(item.file.getName());
        input.setSelection(input.length());
        int horizontalPadding = dp(24);
        input.setPadding(horizontalPadding, dp(4), horizontalPadding, dp(4));
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("重命名日志")
                .setMessage("只修改文件名，不会改变日志内容。文件名不能包含路径分隔符。")
                .setView(input)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            String error = validateFileName(name);
            if (error != null) {
                input.setError(error);
                return;
            }
            File target = new File(item.file.getParentFile(), name);
            if (target.exists() && !target.equals(item.file)) {
                input.setError("这个名称已经存在");
                return;
            }
            String oldPath = item.file.getAbsolutePath();
            if (!item.file.equals(target) && !item.file.renameTo(target)) {
                input.setError("重命名失败，请稍后重试");
                return;
            }
            selectedPaths.remove(oldPath);
            selectedPaths.add(target.getAbsolutePath());
            dialog.dismiss();
            Toast.makeText(this, "日志名称已修改", Toast.LENGTH_SHORT).show();
            loadHistory();
        }));
        dialog.show();
    }

    private static String validateFileName(String name) {
        if (name.length() == 0) return "请输入日志名称";
        if (".".equals(name) || "..".equals(name)) return "这个名称不能使用";
        for (int index = 0; index < name.length(); index++) {
            char character = name.charAt(index);
            if (character < 32 || character == '/' || character == '\\') return "名称不能包含路径分隔符";
        }
        return null;
    }

    private void openFileViewer(File file) {
        if (!file.isFile()) {
            Toast.makeText(this, "文件已经不存在", Toast.LENGTH_SHORT).show();
            loadHistory();
            return;
        }
        startActivity(new Intent(this, LogFileViewerActivity.class)
                .putExtra(LogFileViewerActivity.EXTRA_FILE_PATH, file.getAbsolutePath()));
    }

    private void copyLatestPath() {
        if (latest == null) {
            Toast.makeText(this, "还没有可复制的采集目录", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("日志助手采集目录", latest.getDirectory().getAbsolutePath()));
        Toast.makeText(this, "最新采集目录路径已复制", Toast.LENGTH_SHORT).show();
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

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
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

    private static String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static final class LogItem {
        final File file;
        final String displayPath;

        LogItem(File file, String displayPath) {
            this.file = file;
            this.displayPath = displayPath;
        }
    }

    private static final class HistoryGroup {
        final CaptureHistory.Entry entry;
        final List<LogItem> files;

        HistoryGroup(CaptureHistory.Entry entry, List<LogItem> files) {
            this.entry = entry;
            this.files = files;
        }
    }
}
