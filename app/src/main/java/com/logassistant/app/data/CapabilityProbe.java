package com.logassistant.app.data;

import com.logassistant.app.domain.CommandResult;
import com.logassistant.app.domain.CommandSpec;

import java.util.Arrays;

/** Records the practical ADB/shell ceiling of the current device and ROM in every capture. */
public final class CapabilityProbe {
    private CapabilityProbe() {}

    public static String run(CommandExecutor executor, boolean root) {
        StringBuilder report = new StringBuilder();
        report.append("日志助手能力探测\n生成时间=").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(new java.util.Date()))
                .append("\ntransport=").append(executor.getDisplayName()).append("\nrootRequested=").append(root).append("\n\n");
        probe(executor, report, "SDK", new CommandSpec("sdk", Arrays.asList("getprop", "ro.build.version.sdk"), false));
        probe(executor, report, "设备", new CommandSpec("device", Arrays.asList("getprop", "ro.product.manufacturer", "ro.product.model"), false));
        probe(executor, report, "shell-id", new CommandSpec("id", Arrays.asList("id"), false));
        probe(executor, report, "logcat-buffers", new CommandSpec("logcat-g", Arrays.asList("logcat", "-g"), false));
        probe(executor, report, "package-manager", new CommandSpec("packages", Arrays.asList("pm", "list", "packages", "-3"), false));
        probe(executor, report, "dropbox", new CommandSpec("dropbox", Arrays.asList("dumpsys", "dropbox", "--print"), false));
        if (root) {
            probe(executor, report, "kernel-dmesg", new CommandSpec("dmesg", Arrays.asList("dmesg", "-T"), true));
            probe(executor, report, "pstore", new CommandSpec("pstore", Arrays.asList("ls", "-la", "/sys/fs/pstore"), true));
            probe(executor, report, "last-kmsg", new CommandSpec("last-kmsg", Arrays.asList("ls", "-la", "/proc/last_kmsg"), true));
        }
        report.append("\n说明\n");
        report.append("1. logcat 缓冲区大小由 ROM 决定，-g 的结果是本机上限。\n");
        report.append("4. Android 11 及以上可尝试无线调试，Android 6–10 主要依赖 USB ADB 或 Shizuku。\n");
        report.append("2. shell 能看到的日志受 Android 版本、SELinux、厂商策略和应用 debuggable 状态影响。\n");
        report.append("3. 应用私有文件、加密数据和其他 UID 的受保护日志不会被伪造为可读。\n");
        return report.toString();
    }

    private static void probe(CommandExecutor executor, StringBuilder report, String label, CommandSpec command) {
        try {
            CommandResult result = executor.execute(command, 5000);
            report.append("[ ").append(result.isSuccess() ? "OK" : "FAIL").append(" ] ").append(label).append(" exit=").append(result.getExitCode()).append('\n');
            if (result.getExitCode() == 124) report.append("提示：该命令超过 5 秒未完成，已按超时处理。\n");
            String output = result.getStdout().trim();
            if (!output.isEmpty()) {
                int limit = Math.min(output.length(), 4000);
                report.append(output, 0, limit).append('\n');
                if (output.length() > limit) report.append("提示：该项目输出过长，已截断显示。\n");
            }
            if (!result.getStderr().isBlank()) report.append("stderr: ").append(result.getStderr().trim()).append('\n');
        } catch (Exception error) {
            report.append("[ ERROR ] ").append(label).append(' ').append(error.getMessage()).append('\n');
        }
    }
}
