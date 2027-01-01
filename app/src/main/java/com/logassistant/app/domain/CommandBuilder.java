package com.logassistant.app.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Builds conservative, documented commands. Every command is best-effort and may be unavailable on a vendor ROM. */
public final class CommandBuilder {
    private CommandBuilder() {}

    public static List<CommandSpec> forCapture(CaptureOptions options, boolean root) {
        List<CommandSpec> result = new ArrayList<>();
        List<String> packages = options.getPackageNames().isEmpty() ? java.util.Collections.singletonList("") : options.getPackageNames();
        for (CaptureOptions.LogType type : options.getTypes()) {
            boolean packageScoped = type == CaptureOptions.LogType.MAIN || type == CaptureOptions.LogType.SYSTEM || type == CaptureOptions.LogType.CRASH || type == CaptureOptions.LogType.EVENTS || type == CaptureOptions.LogType.RADIO;
            for (String pkg : packageScoped ? packages : java.util.Collections.singletonList("")) {
                String suffix = pkg.isEmpty() ? "" : "-" + pkg.replace('.', '_');
                switch (type) {
                    case MAIN -> result.add(logcat("main", pkg, options.getMode(), suffix));
                    case SYSTEM -> result.add(logcat("system", pkg, options.getMode(), suffix));
                    case CRASH -> result.add(logcat("crash", pkg, options.getMode(), suffix));
                    case EVENTS -> result.add(logcat("events", pkg, options.getMode(), suffix));
                    case RADIO -> result.add(logcat("radio", pkg, options.getMode(), suffix));
                    case KERNEL -> result.add(new CommandSpec("kernel", Arrays.asList("dmesg", "-T"), true));
                    case DROPBOX -> result.add(new CommandSpec("dropbox", Arrays.asList("dumpsys", "dropbox", "--print"), false));
                    case BUGREPORT -> result.add(new CommandSpec("bugreport", Arrays.asList("bugreportz"), false));
                    case PROCESSES -> result.add(new CommandSpec("processes", Arrays.asList("dumpsys", "activity", "processes"), false));
                    case PACKAGES -> result.add(new CommandSpec("packages", Arrays.asList("pm", "list", "packages", "-f"), false));
                    case MEMINFO -> result.add(new CommandSpec("meminfo", Arrays.asList("dumpsys", "meminfo"), false));
                    case GFXINFO -> result.add(new CommandSpec("gfxinfo", Arrays.asList("dumpsys", "gfxinfo"), false));
                    case BATTERY -> result.add(new CommandSpec("battery", Arrays.asList("dumpsys", "batterystats", "--charged"), false));
                    case NETWORK -> result.add(new CommandSpec("network", Arrays.asList("dumpsys", "connectivity"), false));
                }
            }
        }
        if (root) {
            result.add(new CommandSpec("kernel-buffer", Arrays.asList("cat", "/sys/fs/pstore/console-ramoops"), true));
            result.add(new CommandSpec("last-kmsg", Arrays.asList("cat", "/proc/last_kmsg"), true));
        }
        return result;
    }

    private static CommandSpec logcat(String buffer, String packageName, CaptureOptions.CaptureMode mode, String suffix) {
        List<String> args = new ArrayList<>(Arrays.asList("logcat", "-b", buffer, "-v", "threadtime"));
        if (mode != CaptureOptions.CaptureMode.CONTINUOUS) args.add("-d");
        else args.addAll(Arrays.asList("-T", "1"));
        args.addAll(Arrays.asList("-f", "-"));
        if (!packageName.isEmpty()) {
            args.add("--pid");
            args.add("$(pidof " + packageName + ")");
        }
        return new CommandSpec("logcat-" + buffer + suffix, args, false);
    }

    private static String safePackage(String packageName) {
        if (packageName == null || packageName.isBlank() || !packageName.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) return "";
        return packageName;
    }
}
