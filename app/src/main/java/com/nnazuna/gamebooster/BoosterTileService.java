package com.nnazuna.gamebooster;

import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.service.quicksettings.TileService;

public class BoosterTileService extends TileService {
    private boolean boosted = false;

    @Override public void onStartListening() {
        super.onStartListening();
        boosted = BoostPrefs.prefs(this).getBoolean(BoostPrefs.BOOSTER_ON, false);
        updateTile();
    }

    @Override public void onTileAdded() {
        super.onTileAdded();
        updateTile();
    }

    @Override public void onTileRemoved() {
        super.onTileRemoved();
        updateTile();
    }

    private void updateTile() {
        Intent toggle = new Intent(this, BoosterService.class);
        toggle.setAction(BoosterService.ACTION_TOGGLE);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT |
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
        PendingIntent pi = PendingIntent.getService(this, 0, toggle, flags);

        Icon icon = Icon.createWithResource(this, boosted ? R.drawable.ic_stat_boost : R.drawable.ic_launcher);
        setState(boosted ? TileService.STATE_ACTIVE : TileService.STATE_INACTIVE, boosted ? "Booster: ON" : "Booster: OFF", pi, icon, "NnaGameBooster", "Klik untuk toggle");
    }
}
