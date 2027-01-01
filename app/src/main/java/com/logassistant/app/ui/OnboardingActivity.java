package com.logassistant.app.ui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.logassistant.app.R;

public final class OnboardingActivity extends AppCompatActivity {
    private static final String PREFS = "log_assistant";
    private static final String KEY_DONE = "onboarding_done";
    private final String[] titles = {"欢迎使用日志助手", "先了解 ADB 模式", "Root 模式能做什么", "开始前的隐私提醒"};
    private final String[] bodies = {
            "日志助手把常见的 Android 日志采集流程做成了几个简单步骤。你可以采集系统日志、按应用过滤、持续观察问题，并把结果分享给开发者。\n\n整个应用开源，采集文件保存在应用专属目录。",
            "ADB 模式是推荐入口。Android 11 以上可以在开发者选项开启无线调试，再通过 ADB bridge 或 Shizuku 提供 shell 能力。\n\n如果设备或 ROM 限制了 shell 权限，受限项目会被明确记录，不会伪造成功。普通应用本身无法直接获得桌面 adb 的全部权限。",
            "Root 模式会在你确认后调用 su，尝试补充 dmesg、pstore、/proc/last_kmsg 等更底层信息。Root 不会默认开启，也不会绕过系统的授权弹窗。\n\n没有 root 时仍可正常使用 ADB 模式。",
            "日志可能包含通知内容、账号标识、网络地址和应用行为。分享前请打开采集目录检查内容。\n\n遇到问题时，先选择“基础诊断”，需要长时间观察再打开“持续模式”。"
    };
    private int page = 0;
    private TextView title;
    private TextView body;
    private TextView step;
    private Button back;
    private Button next;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_onboarding);
        title = findViewById(R.id.onboardingTitle);
        body = findViewById(R.id.onboardingBody);
        step = findViewById(R.id.onboardingStep);
        back = findViewById(R.id.btnOnboardingBack);
        next = findViewById(R.id.btnOnboardingNext);
        back.setOnClickListener(v -> { if (page > 0) { page--; render(); } });
        next.setOnClickListener(v -> {
            if (page < titles.length - 1) { page++; render(); }
            else finishOnboarding();
        });
        render();
    }

    private void render() {
        title.setText(titles[page]);
        body.setText(bodies[page]);
        step.setText(String.format("第 %d / %d 步", page + 1, titles.length));
        back.setEnabled(page > 0);
        next.setText(page == titles.length - 1 ? "进入日志助手" : "下一步");
    }

    private void finishOnboarding() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
