package com.logassistant.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Persists the last beginner-friendly capture choices without persisting credentials. */
public final class CaptureProfileStore {
    private static final String PREFS = "log_assistant_profile";
    private static final String MODE = "mode";
    private static final String PRESET = "preset";
    private static final String FUTURE_DURATION = "future_duration";
    private static final String FUTURE_DURATION_V2 = "future_duration_v2";
    private static final String CUSTOM_MINUTES = "custom_minutes";
    private static final String PAST_HOURS = "past_hours";
    private static final String PAST_INFINITE = "past_infinite";
    private static final String PACKAGES = "packages";

    private CaptureProfileStore() { }

    public static Profile load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String serialized = prefs.getString(PACKAGES, "");
        List<String> packages = new ArrayList<>();
        if (serialized != null && !serialized.isEmpty()) {
            for (String value : serialized.split("\\n")) {
                if (value.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) packages.add(value);
            }
        }
        int storedFutureDuration = clamp(prefs.getInt(FUTURE_DURATION, 0), 0, 5);
        if (!prefs.getBoolean(FUTURE_DURATION_V2, false)) {
            // 10.0.2 inserted two finer-grained positions. Keep the old
            // meanings for existing users while moving them to the new order.
            storedFutureDuration = migrateFutureDuration(storedFutureDuration);
            prefs.edit().putInt(FUTURE_DURATION, storedFutureDuration).putBoolean(FUTURE_DURATION_V2, true).apply();
        }
        return new Profile(
                clamp(prefs.getInt(MODE, 0), 0, 2),
                Math.max(0, prefs.getInt(PRESET, 0)),
                clamp(storedFutureDuration, 0, 7),
                clamp(prefs.getInt(CUSTOM_MINUTES, 30), 1, 1440),
                Math.max(1, prefs.getInt(PAST_HOURS, 1)),
                prefs.getBoolean(PAST_INFINITE, false),
                packages
        );
    }

    public static void save(Context context, Profile profile) {
        if (profile == null) return;
        StringBuilder packages = new StringBuilder();
        for (String value : profile.packageNames) {
            if (value == null || !value.matches("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+")) continue;
            if (packages.length() > 0) packages.append('\n');
            packages.append(value);
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt(MODE, clamp(profile.modeIndex, 0, 2))
                .putInt(PRESET, Math.max(0, profile.presetPosition))
                .putInt(FUTURE_DURATION, clamp(profile.futureDurationPosition, 0, 7))
                .putBoolean(FUTURE_DURATION_V2, true)
                .putInt(CUSTOM_MINUTES, clamp(profile.customFutureMinutes, 1, 1440))
                .putInt(PAST_HOURS, Math.max(1, profile.pastHours))
                .putBoolean(PAST_INFINITE, profile.pastInfinite)
                .putString(PACKAGES, packages.toString())
                // The profile is tiny and must survive an immediate process stop.
                .commit();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int migrateFutureDuration(int oldPosition) {
        switch (oldPosition) {
            case 3: return 4; // old 6 h -> new position 4
            case 4: return 6; // old 24 h -> new position 6
            case 5: return 7; // old custom -> new custom position
            default: return oldPosition;
        }
    }

    public static final class Profile {
        public final int modeIndex;
        public final int presetPosition;
        public final int futureDurationPosition;
        public final int customFutureMinutes;
        public final int pastHours;
        public final boolean pastInfinite;
        public final List<String> packageNames;

        public Profile(int modeIndex, int presetPosition, int futureDurationPosition,
                       int customFutureMinutes, int pastHours, boolean pastInfinite,
                       List<String> packageNames) {
            this.modeIndex = modeIndex;
            this.presetPosition = presetPosition;
            this.futureDurationPosition = futureDurationPosition;
            this.customFutureMinutes = customFutureMinutes;
            this.pastHours = pastHours;
            this.pastInfinite = pastInfinite;
            this.packageNames = Collections.unmodifiableList(new ArrayList<>(packageNames == null ? Collections.emptyList() : packageNames));
        }
    }
}
