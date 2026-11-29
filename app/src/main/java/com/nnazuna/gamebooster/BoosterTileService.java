package com.nnazuna.gamebooster;

import android.content.Intent;
import android.graphics.drawable.Icon;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class BoosterTileService extends TileService {

    @Override public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override public void onTileAdded() {
        super.onTileAdded();
        updateTile();
    }

    @Override public void onTileRemoved() {
        super.onTileRemoved();
    }

    @Override public void onClick() {
        super.onClick();
        boolean on = !BoostPrefs.prefs(this).getBoolean(BoostPrefs.BOOSTER_ON, false);
        BoostPrefs.prefs(this).edit().putBoolean(BoostPrefs.BOOSTER_ON, on).apply();

        Intent intent = new Intent(this, BoosterService.class);
        intent.setAction(BoosterService.ACTION_TOGGLE);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) return;

        boolean on = BoostPrefs.prefs(this).getBoolean(BoostPrefs.BOOSTER_ON, false);
        tile.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(on ? "Booster: ON" : "Booster: OFF");
        tile.setIcon(Icon.createWithResource(this, on ? R.drawable.ic_stat_boost : R.drawable.ic_launcher));
        tile.setContentDescription("NnaGameBooster");
        tile.updateTile();
    }
}
