/*
 * SPDX-FileCopyrightText: 2026 utrcepu
 * SPDX-License-Identifier: Apache-2.0
 */

package org.utrcepu.xunbypass;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public final class BypassPrefs {
    public static final String PREFS_NAME = "xun_bypass_prefs";

    public static final String KEY_BYPASS_NOW = "bypass_now";
    public static final String KEY_PCT_ENABLED = "pct_enabled";
    public static final String KEY_PCT_LIMIT = "pct_limit";
    public static final String KEY_TEMP_ENABLED = "temp_enabled";
    public static final String KEY_TEMP_LIMIT = "temp_limit";
    public static final String KEY_SCREEN_ON_ENABLED = "screen_on_enabled";
    public static final String KEY_APP_TRIGGER_ENABLED = "app_trigger_enabled";
    public static final String KEY_APP_TRIGGER_PACKAGES = "app_trigger_packages";
    public static final String KEY_LINEAGE_CC_PAUSED = "lineage_cc_paused";
    public static final String KEY_WAS_PCT_BYPASSING = "was_pct_bypassing";
    public static final String KEY_WAS_TEMP_BYPASSING = "was_temp_bypassing";

    public static final int SAFETY_MIN_PCT = 15;
    public static final int DEFAULT_PCT_LIMIT = 80;
    public static final int PCT_HYSTERESIS = 2;
    public static final int DEFAULT_TEMP_LIMIT = 40;
    public static final int TEMP_HYSTERESIS = 2;

    private final SharedPreferences mPrefs;

    public BypassPrefs(Context context) {
        mPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isBypassNow() {
        return mPrefs.getBoolean(KEY_BYPASS_NOW, false);
    }

    public void setBypassNow(boolean enabled) {
        mPrefs.edit().putBoolean(KEY_BYPASS_NOW, enabled).apply();
    }

    public boolean isPctEnabled() {
        return mPrefs.getBoolean(KEY_PCT_ENABLED, false);
    }

    public int getPctLimit() {
        return clamp(mPrefs.getInt(KEY_PCT_LIMIT, DEFAULT_PCT_LIMIT), 20, 95);
    }

    public boolean isTempEnabled() {
        return mPrefs.getBoolean(KEY_TEMP_ENABLED, false);
    }

    public int getTempLimit() {
        return clamp(mPrefs.getInt(KEY_TEMP_LIMIT, DEFAULT_TEMP_LIMIT), 36, 45);
    }

    public boolean isScreenOnEnabled() {
        return mPrefs.getBoolean(KEY_SCREEN_ON_ENABLED, false);
    }

    public boolean isAppTriggerEnabled() {
        return mPrefs.getBoolean(KEY_APP_TRIGGER_ENABLED, false);
    }

    public Set<String> getAppTriggerPackages() {
        return new HashSet<>(mPrefs.getStringSet(KEY_APP_TRIGGER_PACKAGES, new HashSet<>()));
    }

    public void setAppTriggerPackages(Set<String> pkgs) {
        mPrefs.edit().putStringSet(KEY_APP_TRIGGER_PACKAGES, new HashSet<>(pkgs)).apply();
    }

    public boolean isLineageCcPaused() {
        return mPrefs.getBoolean(KEY_LINEAGE_CC_PAUSED, false);
    }

    public void setLineageCcPaused(boolean paused) {
        mPrefs.edit().putBoolean(KEY_LINEAGE_CC_PAUSED, paused).apply();
    }

    public boolean wasPctBypassing() {
        return mPrefs.getBoolean(KEY_WAS_PCT_BYPASSING, false);
    }

    public void setWasPctBypassing(boolean active) {
        if (wasPctBypassing() == active) return;
        mPrefs.edit().putBoolean(KEY_WAS_PCT_BYPASSING, active).apply();
    }

    public boolean wasTempBypassing() {
        return mPrefs.getBoolean(KEY_WAS_TEMP_BYPASSING, false);
    }

    public void setWasTempBypassing(boolean active) {
        if (wasTempBypassing() == active) return;
        mPrefs.edit().putBoolean(KEY_WAS_TEMP_BYPASSING, active).apply();
    }

    public boolean hasAnyActiveRule() {
        return isBypassNow()
                || isPctEnabled()
                || isTempEnabled()
                || isScreenOnEnabled()
                || (isAppTriggerEnabled() && !getAppTriggerPackages().isEmpty());
    }

    public SharedPreferences raw() {
        return mPrefs;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
