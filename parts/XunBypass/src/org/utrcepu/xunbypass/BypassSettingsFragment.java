/*
 * SPDX-FileCopyrightText: 2026 utrcepu
 * SPDX-License-Identifier: Apache-2.0
 */

package org.utrcepu.xunbypass;

import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.TileService;

import androidx.appcompat.app.AlertDialog;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SeekBarPreference;
import androidx.preference.SwitchPreferenceCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class BypassSettingsFragment extends PreferenceFragmentCompat
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    private static final String KEY_STATUS = "bypass_live_status";
    private static final String KEY_PICK_APPS = "app_trigger_pick";
    private static final long STATUS_REFRESH_MS = 2000L;

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService mEvalExecutor = Executors.newSingleThreadExecutor();
    private BypassPrefs mPrefs;
    private Preference mStatusPref;
    private Preference mPickAppsPref;
    private SwitchPreferenceCompat mBypassNowPref;
    private SeekBarPreference mPctLimitPref;
    private SeekBarPreference mTempLimitPref;

    private final Runnable mStatusTick = new Runnable() {
        @Override
        public void run() {
            refreshStatus();
            mHandler.postDelayed(this, STATUS_REFRESH_MS);
        }
    };

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        getPreferenceManager().setSharedPreferencesName(BypassPrefs.PREFS_NAME);
        setPreferencesFromResource(R.xml.bypass_preferences, rootKey);
        mPrefs = new BypassPrefs(requireContext());

        mStatusPref = findPreference(KEY_STATUS);
        mPickAppsPref = findPreference(KEY_PICK_APPS);
        mBypassNowPref = findPreference(BypassPrefs.KEY_BYPASS_NOW);
        mPctLimitPref = findPreference(BypassPrefs.KEY_PCT_LIMIT);
        mTempLimitPref = findPreference(BypassPrefs.KEY_TEMP_LIMIT);

        if (mPctLimitPref != null) {
            mPctLimitPref.setSummary(getString(R.string.pct_limit_summary, mPrefs.getPctLimit()));
        }
        if (mTempLimitPref != null) {
            mTempLimitPref.setSummary(getString(R.string.temp_limit_summary, mPrefs.getTempLimit()));
        }
        if (mPickAppsPref != null) {
            mPickAppsPref.setOnPreferenceClickListener(pref -> {
                showAppPickerDialog();
                return true;
            });
            updateAppPickerSummary();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        mPrefs.raw().registerOnSharedPreferenceChangeListener(this);
        if (mBypassNowPref != null) {
            mBypassNowPref.setChecked(mPrefs.isBypassNow());
        }
        updateAppPickerSummary();
        mHandler.post(mStatusTick);
    }

    @Override
    public void onPause() {
        mHandler.removeCallbacks(mStatusTick);
        mPrefs.raw().unregisterOnSharedPreferenceChangeListener(this);
        super.onPause();
    }

    @Override
    public void onDestroy() {
        mEvalExecutor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key == null) return;
        if (BypassPrefs.KEY_PCT_LIMIT.equals(key) && mPctLimitPref != null) {
            mPctLimitPref.setSummary(getString(R.string.pct_limit_summary, mPrefs.getPctLimit()));
        } else if (BypassPrefs.KEY_TEMP_LIMIT.equals(key) && mTempLimitPref != null) {
            mTempLimitPref.setSummary(getString(R.string.temp_limit_summary, mPrefs.getTempLimit()));
        } else if (BypassPrefs.KEY_APP_TRIGGER_PACKAGES.equals(key)) {
            updateAppPickerSummary();
        }
        if (BypassPrefs.KEY_LINEAGE_CC_PAUSED.equals(key)
                || BypassPrefs.KEY_WAS_PCT_BYPASSING.equals(key)
                || BypassPrefs.KEY_WAS_TEMP_BYPASSING.equals(key)) {
            return;
        }
        BypassController.syncService(requireContext());
        TileService.requestListeningState(requireContext(),
                new ComponentName(requireContext(), BypassTileService.class));
        refreshStatus();
    }

    private void refreshStatus() {
        if (mStatusPref == null || !isAdded()) return;
        final android.content.Context appCtx = requireContext().getApplicationContext();
        mEvalExecutor.execute(() -> {
            BypassController.Status st = BypassController.evaluateAndApply(appCtx, null);
            mHandler.post(() -> {
                if (mStatusPref == null || !isAdded()) return;
                String stateTitle;
                if (!st.plugged) {
                    stateTitle = getString(R.string.status_unplugged);
                } else if (st.bypassActive) {
                    stateTitle = getString(R.string.status_bypass_active);
                } else if (st.safetyFloorHit) {
                    stateTitle = getString(R.string.status_safety_floor, BypassPrefs.SAFETY_MIN_PCT);
                } else {
                    stateTitle = getString(R.string.status_charging);
                }
                mStatusPref.setTitle(stateTitle);

                String halState;
                if (!st.halAvailable) {
                    halState = getString(R.string.hal_unavailable);
                } else if (st.halChargingEnabled == null) {
                    halState = getString(R.string.hal_unknown);
                } else if (st.halChargingEnabled) {
                    halState = getString(R.string.hal_enabled);
                } else {
                    halState = getString(R.string.hal_bypass);
                }

                String flowLine = "";
                if (st.plugged) {
                    if (st.currentMa < -20) {
                        flowLine = "\n" + getString(R.string.current_flow_shortfall, st.currentMa);
                    } else if (st.currentMa > 20) {
                        flowLine = "\n" + getString(R.string.current_flow_charging, st.currentMa);
                    } else {
                        flowLine = "\n" + getString(R.string.current_flow_bypass);
                    }
                }

                String bbcInfo = st.bbcStatus.isEmpty() ? "" : ("  •  SC89890H: " + st.bbcStatus);
                String fccInfo = st.fccMaxMa >= 0 ? ("  •  FCC max: " + st.fccMaxMa) : "";
                String summary = String.format(Locale.US,
                        "%s\n%d%%  •  %.1f°C  •  %d mA  •  %d mV\nHAL: %s%s%s%s\n%s",
                        st.reason,
                        st.batteryPct,
                        st.tempC,
                        st.currentMa,
                        st.voltageMv,
                        halState,
                        bbcInfo,
                        fccInfo,
                        flowLine,
                        getString(R.string.bypass_charger_tip));
                mStatusPref.setSummary(summary);
            });
        });
    }

    private void updateAppPickerSummary() {
        if (mPickAppsPref == null) return;
        Set<String> pkgs = mPrefs.getAppTriggerPackages();
        if (pkgs.isEmpty()) {
            mPickAppsPref.setSummary(R.string.app_trigger_pick_none);
        } else {
            mPickAppsPref.setSummary(getString(R.string.app_trigger_pick_count, pkgs.size()));
        }
    }

    private void showAppPickerDialog() {
        PackageManager pm = requireContext().getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);

        List<AppEntry> entries = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        String selfPkg = requireContext().getPackageName();
        for (ResolveInfo ri : resolved) {
            if (ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(selfPkg) || !seen.add(pkg)) continue;
            String label = ri.loadLabel(pm).toString();
            entries.add(new AppEntry(pkg, label));
        }
        Collections.sort(entries, Comparator.comparing(a -> a.label.toLowerCase(Locale.ROOT)));

        CharSequence[] labels = new CharSequence[entries.size()];
        boolean[] checked = new boolean[entries.size()];
        Set<String> selected = mPrefs.getAppTriggerPackages();
        for (int i = 0; i < entries.size(); i++) {
            labels[i] = entries.get(i).label + "\n" + entries.get(i).pkg;
            checked[i] = selected.contains(entries.get(i).pkg);
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.app_trigger_pick_title)
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    String pkg = entries.get(which).pkg;
                    if (isChecked) {
                        selected.add(pkg);
                    } else {
                        selected.remove(pkg);
                    }
                })
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    mPrefs.setAppTriggerPackages(selected);
                    updateAppPickerSummary();
                    BypassController.syncService(requireContext());
                    refreshStatus();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private static final class AppEntry {
        final String pkg;
        final String label;

        AppEntry(String pkg, String label) {
            this.pkg = pkg;
            this.label = label;
        }
    }
}
