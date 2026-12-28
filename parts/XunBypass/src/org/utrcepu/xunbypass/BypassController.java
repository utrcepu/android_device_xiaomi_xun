/*
 * SPDX-FileCopyrightText: 2026 utrcepu
 * SPDX-License-Identifier: Apache-2.0
 */

package org.utrcepu.xunbypass;

import android.app.ActivityTaskManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.IBinder;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.UserHandle;
import android.util.Log;

import vendor.lineage.health.IChargingControl;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Set;

/**
 * Evaluates Bypass Charging rules and drives vendor.lineage.health.IChargingControl
 * (SC89890H NVDC AC bypass via /sys/class/power_supply/bbc/current_now).
 *
 * Zero polling loop: invoked on battery/screen/task events and Settings/QS actions.
 */
public final class BypassController {
    private static final String TAG = "XunBypass";
    private static final String HAL_SERVICE = IChargingControl.DESCRIPTOR + "/default";
    private static final Uri LINEAGE_SETTINGS_URI = Uri.parse("content://lineagesettings");
    private static final String KEY_CHARGING_CONTROL_ENABLED = "charging_control_enabled";
    private static final String SYSFS_BBC_STATUS = "/sys/class/power_supply/bbc/status";
    private static final String SYSFS_BAT_FCC_MAX =
            "/sys/class/power_supply/battery/constant_charge_current_max";

    public static final class Status {
        public final boolean plugged;
        public final boolean bypassActive;
        public final boolean safetyFloorHit;
        public final boolean halAvailable;
        public final Boolean halChargingEnabled;
        public final String bbcStatus;
        public final int fccMaxMa;
        public final int batteryPct;
        public final float tempC;
        public final int currentMa;
        public final int voltageMv;
        public final String reason;

        Status(boolean plugged, boolean bypassActive, boolean safetyFloorHit,
                boolean halAvailable, Boolean halChargingEnabled,
                String bbcStatus, int fccMaxMa,
                int batteryPct, float tempC, int currentMa, int voltageMv, String reason) {
            this.plugged = plugged;
            this.bypassActive = bypassActive;
            this.safetyFloorHit = safetyFloorHit;
            this.halAvailable = halAvailable;
            this.halChargingEnabled = halChargingEnabled;
            this.bbcStatus = bbcStatus;
            this.fccMaxMa = fccMaxMa;
            this.batteryPct = batteryPct;
            this.tempC = tempC;
            this.currentMa = currentMa;
            this.voltageMv = voltageMv;
            this.reason = reason;
        }
    }

    private static IChargingControl sHal;
    private static volatile boolean sLastBypassActive = false;
    private static volatile String sLastReason = "";

    private BypassController() {}

    private static synchronized IChargingControl getHal() {
        if (sHal != null && sHal.asBinder().isBinderAlive()) {
            return sHal;
        }
        IBinder binder = ServiceManager.getService(HAL_SERVICE);
        if (binder == null) {
            sHal = null;
            return null;
        }
        sHal = IChargingControl.Stub.asInterface(binder);
        return sHal;
    }

    private static boolean setHalChargingEnabled(boolean enabled) {
        IChargingControl hal = getHal();
        if (hal == null) {
            Log.w(TAG, "IChargingControl service unavailable");
            return false;
        }
        try {
            hal.setChargingEnabled(enabled);
            return true;
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "setChargingEnabled(" + enabled + ") failed", e);
            sHal = null;
            return false;
        }
    }

    private static Boolean getHalChargingEnabled() {
        IChargingControl hal = getHal();
        if (hal == null) {
            return null;
        }
        try {
            return hal.getChargingEnabled();
        } catch (RemoteException | RuntimeException e) {
            Log.w(TAG, "getChargingEnabled() failed", e);
            sHal = null;
            return null;
        }
    }

    private static int getLineageCcEnabled(Context context) {
        try {
            ContentResolver cr = context.getContentResolver();
            Bundle res = cr.call(LINEAGE_SETTINGS_URI, "GET_system",
                    KEY_CHARGING_CONTROL_ENABLED, null);
            if (res != null && res.containsKey("value")) {
                String val = res.getString("value");
                return val != null ? Integer.parseInt(val) : 0;
            }
        } catch (Exception e) {
            Log.w(TAG, "Failed to read Lineage charging_control_enabled", e);
        }
        return 0;
    }

    private static void setLineageCcEnabled(Context context, int value) {
        try {
            Bundle args = new Bundle();
            args.putString("value", Integer.toString(value));
            context.getContentResolver().call(LINEAGE_SETTINGS_URI, "PUT_system",
                    KEY_CHARGING_CONTROL_ENABLED, args);
        } catch (Exception e) {
            Log.w(TAG, "Failed to write Lineage charging_control_enabled=" + value, e);
        }
    }

    private static String getTopPackageName() {
        try {
            ActivityTaskManager.RootTaskInfo info =
                    ActivityTaskManager.getService().getFocusedRootTaskInfo();
            if (info != null && info.topActivity != null) {
                return info.topActivity.getPackageName();
            }
        } catch (Exception e) {
            Log.w(TAG, "getFocusedRootTaskInfo failed", e);
        }
        return null;
    }

    private static String resolveAppLabel(Context context, String pkg) {
        if (pkg == null) return "";
        try {
            PackageManager pm = context.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private static Intent readBatteryIntent(Context context) {
        return context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    public static boolean isPlugged(Context context) {
        Intent bi = readBatteryIntent(context);
        return bi != null && bi.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    public static synchronized Status evaluateAndApply(Context context, Intent batteryIntent) {
        BypassPrefs prefs = new BypassPrefs(context);
        if (batteryIntent == null) {
            batteryIntent = readBatteryIntent(context);
        }

        boolean plugged = false;
        int pct = 0;
        float tempC = 0f;
        int voltageMv = 0;
        if (batteryIntent != null) {
            plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
            int level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (level >= 0 && scale > 0) {
                pct = Math.round((level * 100f) / scale);
            }
            tempC = batteryIntent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
            voltageMv = batteryIntent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        }

        BatteryManager bm = context.getSystemService(BatteryManager.class);
        int currentMa = 0;
        if (bm != null) {
            currentMa = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) / 1000;
        }

        boolean shouldBypass = false;
        boolean safetyHit = false;
        String reason = context.getString(R.string.status_charging);

        if (!plugged) {
            prefs.setWasPctBypassing(false);
            prefs.setWasTempBypassing(false);
            reason = context.getString(R.string.status_unplugged);
        } else if (pct <= BypassPrefs.SAFETY_MIN_PCT) {
            safetyHit = prefs.hasAnyActiveRule();
            prefs.setWasPctBypassing(false);
            prefs.setWasTempBypassing(false);
            reason = context.getString(R.string.status_safety_floor, BypassPrefs.SAFETY_MIN_PCT);
        } else if (prefs.isBypassNow()) {
            shouldBypass = true;
            reason = context.getString(R.string.reason_manual);
        } else {
            // Evaluate app trigger first so gaming bypass activates immediately
            if (prefs.isAppTriggerEnabled()) {
                Set<String> pkgs = prefs.getAppTriggerPackages();
                if (!pkgs.isEmpty()) {
                    String topPkg = getTopPackageName();
                    if (topPkg != null && pkgs.contains(topPkg)) {
                        shouldBypass = true;
                        reason = context.getString(R.string.reason_app,
                                resolveAppLabel(context, topPkg));
                    }
                }
            }
            if (!shouldBypass && prefs.isScreenOnEnabled()) {
                PowerManager pm = context.getSystemService(PowerManager.class);
                if (pm != null && pm.isInteractive()) {
                    shouldBypass = true;
                    reason = context.getString(R.string.reason_screen_on);
                }
            }
            if (prefs.isTempEnabled()) {
                int tempLimit = prefs.getTempLimit();
                boolean prevTemp = prefs.wasTempBypassing();
                boolean hitTemp = prevTemp
                        ? tempC > (tempLimit - BypassPrefs.TEMP_HYSTERESIS)
                        : tempC >= tempLimit;
                if (hitTemp != prevTemp) {
                    prefs.setWasTempBypassing(hitTemp);
                }
                if (!shouldBypass && hitTemp) {
                    shouldBypass = true;
                    reason = context.getString(R.string.reason_temp, tempLimit);
                }
            } else {
                prefs.setWasTempBypassing(false);
            }
            if (prefs.isPctEnabled()) {
                int pctLimit = prefs.getPctLimit();
                boolean prevPct = prefs.wasPctBypassing();
                boolean hitPct = prevPct
                        ? pct > (pctLimit - BypassPrefs.PCT_HYSTERESIS)
                        : pct >= pctLimit;
                if (hitPct != prevPct) {
                    prefs.setWasPctBypassing(hitPct);
                }
                if (!shouldBypass && hitPct) {
                    shouldBypass = true;
                    reason = context.getString(R.string.reason_pct, pctLimit);
                }
            } else {
                prefs.setWasPctBypassing(false);
            }
        }

        // Prevent built-in LineageOS ChargingControl Toggle from fighting XunBypass
        if (shouldBypass) {
            if (!prefs.isLineageCcPaused() && getLineageCcEnabled(context) != 0) {
                prefs.setLineageCcPaused(true);
                setLineageCcEnabled(context, 0);
                Log.i(TAG, "Paused built-in Lineage ChargingControl while bypass active");
            }
            // Re-assert false on every event to counter SC89890H/nopmi_chg voter resets
            setHalChargingEnabled(false);
        } else {
            if (sLastBypassActive) {
                setHalChargingEnabled(true);
            }
            if (prefs.isLineageCcPaused()) {
                prefs.setLineageCcPaused(false);
                setLineageCcEnabled(context, 1);
                Log.i(TAG, "Restored built-in Lineage ChargingControl");
            }
        }

        sLastBypassActive = shouldBypass;
        sLastReason = reason;

        boolean halAvail = getHal() != null;
        Boolean halEnabled = halAvail ? getHalChargingEnabled() : null;
        String bbcStatus = readSysfsString(SYSFS_BBC_STATUS);
        int fccMaxMa = readSysfsInt(SYSFS_BAT_FCC_MAX, -1);
        return new Status(plugged, shouldBypass, safetyHit, halAvail, halEnabled,
                bbcStatus, fccMaxMa, pct, tempC, currentMa, voltageMv, reason);
    }

    private static String readSysfsString(String path) {
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line = br.readLine();
            return line != null ? line.trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private static int readSysfsInt(String path, int fallback) {
        String s = readSysfsString(path);
        if (s.isEmpty()) return fallback;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static void forceRestoreCharging(Context context) {
        BypassPrefs prefs = new BypassPrefs(context);
        prefs.setWasPctBypassing(false);
        prefs.setWasTempBypassing(false);
        setHalChargingEnabled(true);
        if (prefs.isLineageCcPaused()) {
            prefs.setLineageCcPaused(false);
            setLineageCcEnabled(context, 1);
        }
        sLastBypassActive = false;
        sLastReason = "";
    }

    public static boolean isLastBypassActive() {
        return sLastBypassActive;
    }

    public static String getLastReason() {
        return sLastReason;
    }

    public static void syncService(Context context) {
        BypassPrefs prefs = new BypassPrefs(context);
        Intent svc = new Intent(context, BypassService.class);
        if (isPlugged(context) && prefs.hasAnyActiveRule()) {
            context.startForegroundServiceAsUser(svc, UserHandle.CURRENT);
        } else {
            context.stopServiceAsUser(svc, UserHandle.CURRENT);
            forceRestoreCharging(context);
        }
    }
}
