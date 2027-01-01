package com.logassistant.app.domain;

import java.util.EnumSet;
import java.util.Set;

public enum LogPreset {
    BASIC("基础诊断", "常见问题的低负担采集", EnumSet.of(CaptureOptions.LogType.MAIN, CaptureOptions.LogType.SYSTEM, CaptureOptions.LogType.CRASH)),
    FULL("完整日志", "尽量覆盖 logcat 与系统状态", EnumSet.of(CaptureOptions.LogType.MAIN, CaptureOptions.LogType.SYSTEM, CaptureOptions.LogType.CRASH, CaptureOptions.LogType.EVENTS, CaptureOptions.LogType.RADIO, CaptureOptions.LogType.PROCESSES, CaptureOptions.LogType.PACKAGES, CaptureOptions.LogType.MEMINFO, CaptureOptions.LogType.BATTERY, CaptureOptions.LogType.NETWORK)),
    CRASH("崩溃与 ANR", "定位闪退、卡死和 ANR", EnumSet.of(CaptureOptions.LogType.MAIN, CaptureOptions.LogType.SYSTEM, CaptureOptions.LogType.CRASH, CaptureOptions.LogType.DROPBOX, CaptureOptions.LogType.PROCESSES)),
    NETWORK("网络问题", "网络连接、DNS 和无线状态", EnumSet.of(CaptureOptions.LogType.MAIN, CaptureOptions.LogType.SYSTEM, CaptureOptions.LogType.RADIO, CaptureOptions.LogType.NETWORK)),
    BATTERY("电量与性能", "电池、内存、图形和进程状态", EnumSet.of(CaptureOptions.LogType.MAIN, CaptureOptions.LogType.SYSTEM, CaptureOptions.LogType.PROCESSES, CaptureOptions.LogType.MEMINFO, CaptureOptions.LogType.GFXINFO, CaptureOptions.LogType.BATTERY));

    private final String title;
    private final String description;
    private final Set<CaptureOptions.LogType> types;

    LogPreset(String title, String description, Set<CaptureOptions.LogType> types) {
        this.title = title;
        this.description = description;
        this.types = types;
    }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Set<CaptureOptions.LogType> getTypes() { return types; }
}
