package com.logassistant.app.domain;

public final class AppInfo {
    private final String label;
    private final String packageName;
    private final int uid;
    private final boolean system;

    public AppInfo(String label, String packageName, int uid, boolean system) {
        this.label = label;
        this.packageName = packageName;
        this.uid = uid;
        this.system = system;
    }

    public String getLabel() { return label; }
    public String getPackageName() { return packageName; }
    public int getUid() { return uid; }
    public boolean isSystem() { return system; }
    @Override public String toString() { return label + "\n" + packageName; }
}
