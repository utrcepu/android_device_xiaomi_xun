/*
 * SPDX-FileCopyrightText: 2026 utrcepu
 * SPDX-License-Identifier: Apache-2.0
 */

package org.utrcepu.xunbypass;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class BypassTileService extends TileService {
    @Override
    public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();
        BypassPrefs prefs = new BypassPrefs(this);
        boolean next = !prefs.isBypassNow();
        prefs.setBypassNow(next);
        BypassController.syncService(this);
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) return;
        BypassPrefs prefs = new BypassPrefs(this);
        BypassController.Status st = BypassController.evaluateAndApply(this, null);
        tile.setLabel(getString(R.string.bypass_tile_label));
        if (!st.plugged) {
            tile.setState(prefs.isBypassNow() ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            tile.setSubtitle(prefs.isBypassNow()
                    ? getString(R.string.tile_armed_unplugged)
                    : getString(R.string.status_unplugged));
        } else if (st.bypassActive) {
            tile.setState(Tile.STATE_ACTIVE);
            tile.setSubtitle(st.reason);
        } else if (st.safetyFloorHit) {
            tile.setState(Tile.STATE_INACTIVE);
            tile.setSubtitle(getString(R.string.tile_safety_floor, BypassPrefs.SAFETY_MIN_PCT));
        } else {
            tile.setState(Tile.STATE_INACTIVE);
            tile.setSubtitle(getString(R.string.status_charging));
        }
        tile.updateTile();
    }
}
