package com.logassistant.app.data;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import com.logassistant.app.domain.AppInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class AppRepository {
    private AppRepository() {}

    public static List<AppInfo> list(Context context) {
        PackageManager pm = context.getPackageManager();
        List<PackageInfo> packages = pm.getInstalledPackages(PackageManager.GET_META_DATA);
        List<AppInfo> result = new ArrayList<>();
        for (PackageInfo packageInfo : packages) {
            ApplicationInfo info = packageInfo.applicationInfo;
            if (info == null) continue;
            boolean system = (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            String label = String.valueOf(pm.getApplicationLabel(info));
            result.add(new AppInfo(label, info.packageName, info.uid, system));
        }
        Collections.sort(result, new Comparator<AppInfo>() {
            @Override public int compare(AppInfo left, AppInfo right) {
                int byLabel = left.getLabel().compareToIgnoreCase(right.getLabel());
                return byLabel != 0 ? byLabel : left.getPackageName().compareTo(right.getPackageName());
            }
        });
        return result;
    }
}
