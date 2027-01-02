package com.logassistant.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.logassistant.app.R;
import com.logassistant.app.data.ThemePreference;

/** Material 3 second-level settings page for project metadata and open-source notices. */
public final class SettingsActivity extends AppCompatActivity {
    private static final String PROJECT_URL = "https://github.com/tqc512/log-assistant";
    private static final String LICENSE_URL = PROJECT_URL + "/blob/main/LICENSE";
    private static final String KADB_URL = "https://github.com/flyfishxu/Kadb";
    private static final String KADB_MDNS_URL = "https://github.com/flyfishxu/Kadb/blob/main/docs/mdns.md";
    private static final String SHIZUKU_URL = "https://shizuku.rikka.app/";
    private static final String MATERIAL3_URL = "https://developer.android.com/develop/ui/compose/designsystems/material3";

    @Override protected void onCreate(Bundle state) {
        ThemePreference.apply(this);
        super.onCreate(state);
        setContentView(R.layout.activity_settings);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        SystemBars.install(findViewById(R.id.settingsRoot));

        android.widget.TextView version = findViewById(R.id.txtVersion);
        try {
            android.content.pm.PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            version.setText("版本 " + info.versionName + "\n开源协议：AGPL-3.0-or-later");
        } catch (Exception ignored) { }

        MaterialToolbar toolbar = findViewById(R.id.settingsToolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        findViewById(R.id.btnProjectRepository).setOnClickListener(v -> openUrl(PROJECT_URL));
        findViewById(R.id.btnLicense).setOnClickListener(v -> openUrl(LICENSE_URL));
        findViewById(R.id.btnDiagnostics).setOnClickListener(v -> startActivity(new Intent(this, DiagnosticsActivity.class)));
        android.widget.TextView themeButton = findViewById(R.id.btnThemeToggle);
        themeButton.setText(ThemePreference.isDark(this) ? "切换为浅色界面" : "切换为深色界面");
        findViewById(R.id.btnThemeToggle).setOnClickListener(v -> {
            boolean dark = ThemePreference.toggle(this);
            Toast.makeText(this, dark ? "已切换为深色界面" : "已切换为浅色界面", Toast.LENGTH_SHORT).show();
            recreate();
        });
        findViewById(R.id.btnKadb).setOnClickListener(v -> openUrl(KADB_URL));
        findViewById(R.id.btnKadbMdns).setOnClickListener(v -> openUrl(KADB_MDNS_URL));
        findViewById(R.id.btnShizuku).setOnClickListener(v -> openUrl(SHIZUKU_URL));
        findViewById(R.id.btnMaterial3).setOnClickListener(v -> openUrl(MATERIAL3_URL));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception ignored) {
            Toast.makeText(this, url, Toast.LENGTH_LONG).show();
        }
    }
}
