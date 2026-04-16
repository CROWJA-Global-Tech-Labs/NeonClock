package com.crowja.neonclock;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * Lightweight in-process alarm scheduling.
 * NOTE: this is intentionally NOT AlarmManager — it relies on the MainActivity's running
 * Handler to detect when fireAt is reached. Acceptable for an "always-on bedside clock"
 * use case where the screen is kept on. A future improvement could add AlarmManager + RECEIVE_BOOT
 * for true background firing.
 */
public final class AlarmStore {

    private static final String PREFS = "neonclock_prefs";
    private static final String KEY_ALARM_AT = "alarm_at_ms"; // 0 = disabled
    private static final String KEY_LAST_FIRED = "alarm_last_fired_ms";

    private AlarmStore() {}

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void scheduleOneShot(Context c, long fireAtMs) {
        prefs(c).edit().putLong(KEY_ALARM_AT, fireAtMs).putLong(KEY_LAST_FIRED, 0L).apply();
    }

    public static void clear(Context c) {
        prefs(c).edit().putLong(KEY_ALARM_AT, 0L).apply();
    }

    public static long getFireAt(Context c) {
        return prefs(c).getLong(KEY_ALARM_AT, 0L);
    }

    /** Returns true if alarm should fire NOW (within 1500ms tolerance) and not already fired. */
    public static boolean shouldFire(Context c, long now) {
        long at = prefs(c).getLong(KEY_ALARM_AT, 0L);
        if (at <= 0) return false;
        long lastFired = prefs(c).getLong(KEY_LAST_FIRED, 0L);
        if (now >= at && now - at < 1500L && lastFired != at) {
            prefs(c).edit().putLong(KEY_LAST_FIRED, at).apply();
            return true;
        }
        return false;
    }

    public static Intent overlayIntent(Context c) {
        return new Intent(c, AlarmOverlayActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }
}
