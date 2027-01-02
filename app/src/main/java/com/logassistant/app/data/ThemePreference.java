package com.logassistant.app.data;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

/** Persists the user's light or dark Material 3 preference. */
public final class ThemePreference {
    private static final String PREFS = "log_assistant_theme";
    private static final String DARK = "dark";

    private ThemePreference() { }

    public static boolean isDark(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(DARK, false);
    }

    public static void apply(Context context) {
        AppCompatDelegate.setDefaultNightMode(isDark(context)
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    public static boolean toggle(Context context) {
        boolean dark = !isDark(context);
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(DARK, dark).commit();
        apply(context);
        return dark;
    }
}
