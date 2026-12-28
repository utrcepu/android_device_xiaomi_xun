/*
 * SPDX-FileCopyrightText: 2026 utrcepu
 * SPDX-License-Identifier: Apache-2.0
 */

package org.utrcepu.xunbypass;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.UserHandle;
import android.service.quicksettings.TileService;

public class BypassReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        BypassPrefs prefs = new BypassPrefs(context);
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            // Reset manual force-bypass on reboot so user never forgets it was enabled
            prefs.setBypassNow(false);
            prefs.setWasPctBypassing(false);
            prefs.setWasTempBypassing(false);
            BypassController.syncService(context);
        } else if (Intent.ACTION_POWER_CONNECTED.equals(action)) {
            BypassController.syncService(context);
        } else if (Intent.ACTION_POWER_DISCONNECTED.equals(action)) {
            context.stopServiceAsUser(new Intent(context, BypassService.class), UserHandle.CURRENT);
            BypassController.forceRestoreCharging(context);
        }
        TileService.requestListeningState(context,
                new ComponentName(context, BypassTileService.class));
    }
}
