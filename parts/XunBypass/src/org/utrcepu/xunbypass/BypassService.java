/*
 * SPDX-FileCopyrightText: 2026 utrcepu
 * SPDX-License-Identifier: Apache-2.0
 */

package org.utrcepu.xunbypass;

import android.app.ActivityTaskManager;
import android.app.Service;
import android.app.TaskStackListener;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.RemoteException;
import android.service.quicksettings.TileService;
import android.util.Log;

/**
 * Event-driven service running ONLY while charger is connected and at least one
 * Bypass Charging rule is enabled. Stops itself and restores normal charging
 * immediately on unplug or when all rules are turned off.
 */
public class BypassService extends Service {
    private static final String TAG = "XunBypassService";

    private Handler mHandler;
    private boolean mReceiversRegistered = false;
    private boolean mTaskListenerRegistered = false;

    private final BroadcastReceiver mEventReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            String action = intent.getAction();
            if (Intent.ACTION_POWER_DISCONNECTED.equals(action)) {
                BypassController.forceRestoreCharging(context);
                requestTileUpdate();
                stopSelf();
                return;
            }
            BypassController.evaluateAndApply(context,
                    Intent.ACTION_BATTERY_CHANGED.equals(action) ? intent : null);
            updateTaskListenerState();
            requestTileUpdate();
        }
    };

    private final TaskStackListener mTaskListener = new TaskStackListener() {
        @Override
        public void onTaskStackChanged() throws RemoteException {
            mHandler.post(() -> {
                BypassController.evaluateAndApply(BypassService.this, null);
                requestTileUpdate();
            });
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        mHandler = new Handler(Looper.getMainLooper());
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        registerReceiver(mEventReceiver, filter);
        mReceiversRegistered = true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        BypassPrefs prefs = new BypassPrefs(this);
        if (!BypassController.isPlugged(this) || !prefs.hasAnyActiveRule()) {
            BypassController.forceRestoreCharging(this);
            requestTileUpdate();
            stopSelf();
            return START_NOT_STICKY;
        }
        BypassController.evaluateAndApply(this, null);
        updateTaskListenerState();
        requestTileUpdate();
        return START_STICKY;
    }

    private void updateTaskListenerState() {
        BypassPrefs prefs = new BypassPrefs(this);
        boolean want = prefs.isAppTriggerEnabled() && !prefs.getAppTriggerPackages().isEmpty();
        if (want && !mTaskListenerRegistered) {
            try {
                ActivityTaskManager.getService().registerTaskStackListener(mTaskListener);
                mTaskListenerRegistered = true;
            } catch (Exception e) {
                Log.w(TAG, "registerTaskStackListener failed", e);
            }
        } else if (!want && mTaskListenerRegistered) {
            unregisterTaskListener();
        }
    }

    private void unregisterTaskListener() {
        if (!mTaskListenerRegistered) return;
        try {
            ActivityTaskManager.getService().unregisterTaskStackListener(mTaskListener);
        } catch (Exception e) {
            Log.w(TAG, "unregisterTaskStackListener failed", e);
        }
        mTaskListenerRegistered = false;
    }

    private void requestTileUpdate() {
        TileService.requestListeningState(this,
                new ComponentName(this, BypassTileService.class));
    }

    @Override
    public void onDestroy() {
        unregisterTaskListener();
        if (mReceiversRegistered) {
            unregisterReceiver(mEventReceiver);
            mReceiversRegistered = false;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
