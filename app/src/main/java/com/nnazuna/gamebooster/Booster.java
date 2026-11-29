package com.nnazuna.gamebooster;

import android.content.Context;
import android.content.Intent;

public final class Booster {
    private Booster() {}

    public static boolean applyProfile(Context c, String pkg, int w, int h, int dpi,
                                       boolean dpiOnly, boolean bgBlock) {
        String cmd = dpiOnly ? "wm density " + dpi : "wm size " + w + "x" + h + " && wm density " + dpi;
        if (!Shell.runBool(cmd)) return false;
        if (bgBlock) {
            Shell.run("cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND ignore");
            Shell.run("cmd appops set " + pkg + " RUN_IN_BACKGROUND ignore");
        } else {
            Shell.run("cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND allow");
            Shell.run("cmd appops set " + pkg + " RUN_IN_BACKGROUND allow");
        }
        BoostPrefs.save(c, pkg, w, h, dpi, dpiOnly, bgBlock);
        Intent launch = c.getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(launch);
        }
        return true;
    }

    public static boolean reset(Context c) {
        if (!Shell.runBool("wm size reset && wm density reset")) return false;
        String pkg = BoostPrefs.prefs(c).getString(BoostPrefs.LAST_PKG, "");
        if (pkg != null && !pkg.isEmpty()) {
            Shell.run("cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND allow");
            Shell.run("cmd appops set " + pkg + " RUN_IN_BACKGROUND allow");
        }
        BoostPrefs.clearActive(c);
        return true;
    }
}
