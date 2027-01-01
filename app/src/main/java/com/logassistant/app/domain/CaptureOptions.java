package com.logassistant.app.domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.List;
import java.util.ArrayList;

public final class CaptureOptions {
    public enum LogType { MAIN, SYSTEM, CRASH, EVENTS, RADIO, KERNEL, DROPBOX, BUGREPORT, PROCESSES, PACKAGES, MEMINFO, GFXINFO, BATTERY, NETWORK }
    public enum CaptureMode { INSTANT, HISTORY, CONTINUOUS }

    private final Set<LogType> types;
    private final String packageName;
    private final List<String> packageNames;
    private final boolean continuous;
    private final CaptureMode mode;
    private final long maxBytes;
    private final int maxMinutes;
    private final int lookbackMinutes;
    private final String historyScope;

    public CaptureOptions(Set<LogType> types, String packageName, boolean continuous, long maxBytes, int maxMinutes) {
        this(types, packageName == null || packageName.isBlank() ? java.util.Collections.emptyList() : java.util.Collections.singletonList(packageName), continuous ? CaptureMode.CONTINUOUS : CaptureMode.INSTANT, maxBytes, maxMinutes);
    }

    public CaptureOptions(Set<LogType> types, List<String> packageNames, CaptureMode mode, long maxBytes, int maxMinutes) {
        this(types, packageNames, mode, maxBytes, maxMinutes, 0, "");
    }

    public CaptureOptions(Set<LogType> types, List<String> packageNames, CaptureMode mode, long maxBytes, int maxMinutes, int lookbackMinutes, String historyScope) {
        this.types = Collections.unmodifiableSet(types.isEmpty() ? EnumSet.of(LogType.MAIN, LogType.SYSTEM, LogType.CRASH) : EnumSet.copyOf(types));
        List<String> valid = new ArrayList<>();
        if (packageNames != null) for (String pkg : packageNames) if (pkg != null && pkg.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) valid.add(pkg);
        this.packageNames = Collections.unmodifiableList(valid);
        this.packageName = valid.isEmpty() ? "" : valid.get(0);
        this.mode = mode == null ? CaptureMode.INSTANT : mode;
        this.continuous = this.mode == CaptureMode.CONTINUOUS;
        this.maxBytes = Math.max(5 * 1024 * 1024L, maxBytes);
        this.maxMinutes = Math.max(1, maxMinutes);
        this.lookbackMinutes = Math.max(0, lookbackMinutes);
        this.historyScope = historyScope == null ? "" : historyScope;
    }

    public Set<LogType> getTypes() { return types; }
    public String getPackageName() { return packageName; }
    public List<String> getPackageNames() { return packageNames; }
    public boolean isContinuous() { return continuous; }
    public CaptureMode getMode() { return mode; }
    public long getMaxBytes() { return maxBytes; }
    public int getMaxMinutes() { return maxMinutes; }
    public int getLookbackMinutes() { return lookbackMinutes; }
    public String getHistoryScope() { return historyScope; }
}
