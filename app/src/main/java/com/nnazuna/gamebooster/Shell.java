package com.nnazuna.gamebooster;

import android.content.pm.PackageManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import rikka.shizuku.Shizuku;

public final class Shell {
    private Shell() {}

    public static boolean available() {
        try {
            return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String run(String command) {
        if (!available()) return null;
        Process p = null;
        try {
            p = Shizuku.newProcess(new String[]{"sh", "-c", command}, null, null);
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                if (out.length() > 0) out.append('\n');
                out.append(line);
            }
            int exit = p.waitFor();
            return exit == 0 ? out.toString() : null;
        } catch (Exception ignored) {
            return null;
        } finally {
            if (p != null) p.destroy();
        }
    }

    public static boolean runBool(String command) {
        return run(command) != null;
    }
}
