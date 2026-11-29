package com.nnazuna.gamebooster;

import android.content.Context;
import android.content.SharedPreferences;

public final class BoostPrefs {
    public static final String PREF = "nna_gamebooster";
    public static final String LAST_PKG = "last_pkg";
    public static final String BOOSTER_ON = "booster_on";
    public static final String MONITOR_ON = "monitor_on";

    private BoostPrefs() {}

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    public static int[] profile(Context c, String pkg) {
        SharedPreferences p = prefs(c);
        if (!p.contains("w_" + pkg)) return null;
        return new int[]{
                p.getInt("w_" + pkg, 0),
                p.getInt("h_" + pkg, 0),
                p.getInt("d_" + pkg, 0)
        };
    }

    public static boolean dpiOnly(Context c, String pkg) {
        return prefs(c).getBoolean("dpi_only_" + pkg, false);
    }

    public static boolean bgBlocked(Context c, String pkg) {
        return prefs(c).getBoolean("bg_block_" + pkg, false);
    }

    public static void save(Context c, String pkg, int w, int h, int dpi, boolean dpiOnly, boolean bgBlock) {
        prefs(c).edit()
                .putInt("w_" + pkg, w)
                .putInt("h_" + pkg, h)
                .putInt("d_" + pkg, dpi)
                .putBoolean("dpi_only_" + pkg, dpiOnly)
                .putBoolean("bg_block_" + pkg, bgBlock)
                .putString(LAST_PKG, pkg)
                .putBoolean(BOOSTER_ON, true)
                .apply();
    }

    public static void clearActive(Context c) {
        prefs(c).edit().putBoolean(BOOSTER_ON, false).apply();
    }
}
