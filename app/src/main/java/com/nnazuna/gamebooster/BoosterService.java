package com.nnazuna.gamebooster;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BoosterService extends Service {
    public static final String ACTION_TOGGLE = "com.nnazuna.gamebooster.TOGGLE";
    public static final String ACTION_START = "com.nnazuna.gamebooster.START";
    public static final String ACTION_STOP = "com.nnazuna.gamebooster.STOP";
    private static final String CHANNEL = "nna_booster";
    private static final int NOTIF_ID = 1001;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            updateStats();
            handler.postDelayed(this, 2000);
        }
    };

    private WindowManager windowManager;
    private TextView fpsView;
    private boolean overlayAdded;
    private int lastFrames = -1;
    private long lastFrameTime = 0;
    private long lastThermalAction = 0;

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        startForeground(NOTIF_ID, buildNotification("Booster aktif"));
        handler.post(ticker);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            String action = intent.getAction();
            if (ACTION_STOP.equals(action)) {
                stopSelf();
            } else if (ACTION_TOGGLE.equals(action)) {
                boolean on = !BoostPrefs.prefs(this).getBoolean(BoostPrefs.BOOSTER_ON, false);
                BoostPrefs.prefs(this).edit().putBoolean(BoostPrefs.BOOSTER_ON, on).apply();
                updateStats();
            } else if (ACTION_START.equals(action)) {
                BoostPrefs.prefs(this).edit().putBoolean(BoostPrefs.BOOSTER_ON, true).apply();
            }
        }
        return START_STICKY;
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "NnaGameBooster", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Status monitoring dan overlay booster");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
    }

    private Notification buildNotification(String text) {
        Intent open = new Intent(this, MainActivity.class);
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0;
        PendingIntent pi = PendingIntent.getActivity(this, 0, open, flags | PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_boost)
                .setContentTitle("NnaGameBooster")
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .build();
    }

    private void updateStats() {
        int temp = readThermal();
        int fps = readFps();
        String summary = String.format(Locale.getDefault(), "Suhu %d°C • FPS %s", temp, fps > 0 ? String.valueOf(fps) : "—");
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(NOTIF_ID, buildNotification(summary));

        if (overlayAdded && fpsView != null) {
            fpsView.setText("NNA • " + (fps > 0 ? fps + " FPS" : "FPS —") + " • " + temp + "°C");
        }

        if (temp >= 45 && BoostPrefs.prefs(this).getBoolean(BoostPrefs.BOOSTER_ON, false)) {
            if (System.currentTimeMillis() - lastThermalAction > 60000) {
                applyThermalGuard();
                lastThermalAction = System.currentTimeMillis();
            }
        }

        boolean wantOverlay = BoostPrefs.prefs(this).getBoolean("overlay_on", false);
        if (wantOverlay && !overlayAdded) addOverlay();
        if (!wantOverlay && overlayAdded) removeOverlay();
    }

    private int readThermal() {
        String out = Shell.run("cat /sys/class/thermal/thermal_zone*/temp 2>/dev/null");
        if (out == null) return -1;
        int max = -1;
        for (String line : out.split("\\r?\\n")) {
            try {
                int v = Integer.parseInt(line.trim());
                int c = v >= 1000 ? v / 1000 : v;
                if (c > max) max = c;
            } catch (Exception ignored) {}
        }
        return max;
    }

    private int readFps() {
        String pkg = BoostPrefs.prefs(this).getString(BoostPrefs.LAST_PKG, "");
        if (pkg == null || pkg.isEmpty()) return -1;
        String out = Shell.run("dumpsys gfxinfo " + pkg);
        if (out == null) return -1;
        Matcher m = Pattern.compile("Total frames rendered:\\s*(\\d+)").matcher(out);
        if (!m.find()) return -1;
        int frames;
        try { frames = Integer.parseInt(m.group(1)); } catch (Exception e) { return -1; }
        long now = System.currentTimeMillis();
        if (lastFrames < 0 || lastFrameTime == 0) {
            lastFrames = frames;
            lastFrameTime = now;
            return -1;
        }
        long elapsed = now - lastFrameTime;
        if (elapsed < 500) return -1;
        int fps = (int) ((frames - lastFrames) * 1000L / elapsed);
        lastFrames = frames;
        lastFrameTime = now;
        return Math.max(0, Math.min(fps, 240));
    }

    private void applyThermalGuard() {
        String pkg = BoostPrefs.prefs(this).getString(BoostPrefs.LAST_PKG, "");
        int[] profile = BoostPrefs.profile(this, pkg);
        if (pkg == null || pkg.isEmpty() || profile == null) return;
        int w = (int)(profile[0] * 0.7f);
        int h = (int)(profile[1] * 0.7f);
        int d = (int)(profile[2] * 0.8f);
        Shell.run("wm size " + w + "x" + h + " && wm density " + d);
        Toast.makeText(this, "Thermal guard: resolusi diturunkan", Toast.LENGTH_LONG).show();
    }

    private void addOverlay() {
        if (!Settings.canDrawOverlays(this) || overlayAdded) return;
        fpsView = new TextView(this);
        fpsView.setBackgroundColor(0x99000000);
        fpsView.setTextColor(0xFF38E8B0);
        fpsView.setTextSize(12f);
        fpsView.setPadding(12, 6, 12, 6);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 16;
        lp.y = 120;
        try {
            windowManager.addView(fpsView, lp);
            overlayAdded = true;
        } catch (Exception ignored) {}
    }

    private void removeOverlay() {
        if (!overlayAdded) return;
        try { windowManager.removeView(fpsView); } catch (Exception ignored) {}
        fpsView = null;
        overlayAdded = false;
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(ticker);
        removeOverlay();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    public static void start(Context c) {
        Intent i = new Intent(c, BoosterService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) c.startForegroundService(i);
        else c.startService(i);
    }

    public static void stop(Context c) {
        c.stopService(new Intent(c, BoosterService.class));
    }
}
