package com.logassistant.app.ui;

import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.core.view.WindowCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.logassistant.app.R;
import com.logassistant.app.data.ThemePreference;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Small in-app text viewer used by the long-press action in the capture list. */
public final class LogFileViewerActivity extends PredictiveBackActivity {
    public static final String EXTRA_FILE_PATH = "log_file_path";
    private static final int MAX_VIEW_BYTES = 2 * 1024 * 1024;
    private final ExecutorService background = Executors.newSingleThreadExecutor();
    private File file;
    private TextView content;

    @Override protected void onCreate(Bundle state) {
        ThemePreference.apply(this);
        super.onCreate(state);
        setContentView(R.layout.activity_log_file_viewer);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(findViewById(R.id.logFileViewerRoot));
        MaterialToolbar toolbar = findViewById(R.id.logFileViewerToolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        content = findViewById(R.id.txtLogFileViewer);
        String path = getIntent().getStringExtra(EXTRA_FILE_PATH);
        file = new File(path == null ? "" : path);
        if (file.isFile()) {
            toolbar.setTitle(file.getName());
            findViewById(R.id.btnShareViewedLog).setOnClickListener(v -> shareFile());
            loadFile();
        } else {
            toolbar.setTitle("文件不存在");
            content.setText("这个日志文件已经被删除或清理。\n\n请返回采集清单刷新列表。");
            findViewById(R.id.btnShareViewedLog).setEnabled(false);
        }
    }

    @Override protected void onDestroy() {
        background.shutdownNow();
        super.onDestroy();
    }

    private void loadFile() {
        content.setText("正在读取文件…");
        background.submit(() -> {
            String text;
            try {
                text = readText(file);
            } catch (Exception error) {
                text = "读取失败：" + error.getMessage();
            }
            String result = text;
            runOnUiThread(() -> {
                if (isFinishing() || (android.os.Build.VERSION.SDK_INT >= 17 && isDestroyed())) return;
                content.setText(result);
            });
        });
    }

    private static String readText(File source) throws Exception {
        StringBuilder result = new StringBuilder();
        char[] buffer = new char[8192];
        int totalBytes = 0;
        try (Reader reader = new InputStreamReader(new FileInputStream(source), StandardCharsets.UTF_8)) {
            int count;
            while ((count = reader.read(buffer)) != -1) {
                result.append(buffer, 0, count);
                totalBytes += count * 3;
                if (totalBytes >= MAX_VIEW_BYTES) {
                    result.append("\n\n[日志过大，查看器只显示前 2 MiB。点击底部按钮可以导出完整文件。]");
                    break;
                }
            }
        }
        return result.toString();
    }

    private void shareFile() {
        if (file == null || !file.isFile()) {
            Toast.makeText(this, "文件已经不存在", Toast.LENGTH_SHORT).show();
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

    private static String mimeType(File file) {
        String name = file.getName().toLowerCase(Locale.US);
        if (name.endsWith(".json")) return "application/json";
        if (name.endsWith(".xml")) return "application/xml";
        if (name.endsWith(".html") || name.endsWith(".htm")) return "text/html";
        if (name.endsWith(".csv")) return "text/csv";
        return "text/plain";
    }
}
