package com.logassistant.app.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Builds conservative, documented commands. Every command is best-effort and may be unavailable on a vendor ROM. */
public final class CommandBuilder {
    private CommandBuilder() {}

    public static List<CommandSpec> forCapture(CaptureOptions options, boolean root) {
        List<CommandSpec> result = new ArrayList<>();
        List<String> packages = options.getPackageNames().isEmpty() ? java.util.Collections.singletonList("") : options.getPackageNames();
        for (CaptureOptions.LogType type : options.getTypes()) {
            boolean packageScoped = type == CaptureOptions.LogType.MAIN || type == CaptureOptions.LogType.SYSTEM || type == CaptureOptions.LogType.CRASH || type == CaptureOptions.LogType.EVENTS || type == CaptureOptions.LogType.RADIO || type == CaptureOptions.LogType.MEMINFO || type == CaptureOptions.LogType.GFXINFO || type == CaptureOptions.LogType.BATTERY;
            for (String pkg : packageScoped ? packages : java.util.Collections.singletonList("")) {
                String suffix = pkg.isEmpty() ? "" : "-" + pkg.replace('.', '_');
                switch (type) {
                    case MAIN -> result.add(logcat("main", pkg, options.getMode(), suffix, options.getLookbackMinutes()));
                    case SYSTEM -> result.add(logcat("system", pkg, options.getMode(), suffix, options.getLookbackMinutes()));
                    case CRASH -> result.add(logcat("crash", pkg, options.getMode(), suffix, options.getLookbackMinutes()));
                    case EVENTS -> result.add(logcat("events", pkg, options.getMode(), suffix, options.getLookbackMinutes()));
                    case RADIO -> result.add(logcat("radio", pkg, options.getMode(), suffix, options.getLookbackMinutes()));
                    case KERNEL -> result.add(new CommandSpec("kernel", Arrays.asList("dmesg", "-T"), true));
                    case DROPBOX -> result.add(new CommandSpec("dropbox", Arrays.asList("dumpsys", "dropbox", "--print"), false));
                    case BUGREPORT -> result.add(new CommandSpec("bugreport", Arrays.asList("bugreportz"), false));
                    case PROCESSES -> result.add(new CommandSpec("processes", Arrays.asList("dumpsys", "activity", "processes"), false));
                    case PACKAGES -> result.add(new CommandSpec("packages", Arrays.asList("pm", "list", "packages", "-f"), false));
                    case MEMINFO -> result.add(new CommandSpec("meminfo" + suffix, pkg.isEmpty() ? Arrays.asList("dumpsys", "meminfo") : Arrays.asList("dumpsys", "meminfo", pkg), false));
                    case GFXINFO -> result.add(new CommandSpec("gfxinfo" + suffix, pkg.isEmpty() ? Arrays.asList("dumpsys", "gfxinfo") : Arrays.asList("dumpsys", "gfxinfo", pkg), false));
                    case BATTERY -> result.add(new CommandSpec("battery" + suffix, pkg.isEmpty() ? Arrays.asList("dumpsys", "batterystats", "--charged") : Arrays.asList("dumpsys", "batterystats", "--charged", pkg), false));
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

    private static CommandSpec logcat(String buffer, String packageName, CaptureOptions.CaptureMode mode, String suffix, int lookbackMinutes) {
        List<String> args = new ArrayList<>(Arrays.asList("logcat", "-b", buffer, "-v", "threadtime"));
        if (mode != CaptureOptions.CaptureMode.CONTINUOUS) args.add("-d");
        else args.addAll(Arrays.asList("-T", "1"));
        if (mode != CaptureOptions.CaptureMode.CONTINUOUS && lookbackMinutes > 0) {
            String since = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date(System.currentTimeMillis() - lookbackMinutes * 60_000L));
            // ShellCommandExecutor joins the structured arguments into a shell line. Quote the
            // timestamp because logcat expects the date and time as one argument.
            args.addAll(Arrays.asList("-T", "'" + since + "'"));
        }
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
