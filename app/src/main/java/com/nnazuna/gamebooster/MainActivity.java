package com.nnazuna.gamebooster;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Collections;
import java.util.List;

import rikka.shizuku.Shizuku;

public class MainActivity extends AppCompatActivity {

    private ListView appListView;
    private List<ApplicationInfo> installedApps;
    private PackageManager packageManager;
    private String selectedPackageName = "";
    private int originalWidth, originalHeight, originalDpi;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (requestCode, grantResult) -> {
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(MainActivity.this, "Shizuku permission granted", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(MainActivity.this, "Shizuku permission denied", Toast.LENGTH_SHORT).show();
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        packageManager = getPackageManager();
        appListView = findViewById(R.id.appListView);

        Button applyBtn = findViewById(R.id.btnApplyResolution);
        Button resetBtn = findViewById(R.id.btnResetResolution);

        applyBtn.setOnClickListener(v -> showResolutionDialog());
        resetBtn.setOnClickListener(v -> resetResolution());

        Shizuku.addRequestPermissionResultListener(permissionListener);

        loadInstalledApps();
        readOriginalDisplay();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }

    private void loadInstalledApps() {
        installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA);
        Collections.sort(installedApps, new ApplicationInfo.DisplayNameComparator(packageManager));

        AppListAdapter adapter = new AppListAdapter(this, installedApps);
        appListView.setAdapter(adapter);

        appListView.setOnItemClickListener((parent, view, position, id) -> {
            ApplicationInfo appInfo = installedApps.get(position);
            selectedPackageName = appInfo.packageName;
            Toast.makeText(MainActivity.this,
                    "Selected: " + appInfo.loadLabel(packageManager), Toast.LENGTH_SHORT).show();
        });
    }

    private void readOriginalDisplay() {
        originalWidth = getResources().getDisplayMetrics().widthPixels;
        originalHeight = getResources().getDisplayMetrics().heightPixels;
        originalDpi = getResources().getDisplayMetrics().densityDpi;
    }

    private void ensureShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Shizuku is not running. Start Shizuku first.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(111);
        }
    }

    private void showResolutionDialog() {
        if (selectedPackageName.isEmpty()) {
            Toast.makeText(this, "Please select an app first.", Toast.LENGTH_SHORT).show();
            return;
        }

        ensureShizukuPermission();

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.resolution_dialog, null);
        builder.setView(dialogView);

        SeekBar seekBarWidth = dialogView.findViewById(R.id.seekBarWidth);
        SeekBar seekBarHeight = dialogView.findViewById(R.id.seekBarHeight);
        SeekBar seekBarDpi = dialogView.findViewById(R.id.seekBarDpi);
        TextView tvWidth = dialogView.findViewById(R.id.tvWidth);
        TextView tvHeight = dialogView.findViewById(R.id.tvHeight);
        TextView tvDpi = dialogView.findViewById(R.id.tvDpi);

        seekBarWidth.setMax(Math.max(originalWidth, 1920));
        seekBarHeight.setMax(Math.max(originalHeight, 2400));
        seekBarDpi.setMax(originalDpi * 2);

        seekBarWidth.setProgress(originalWidth);
        seekBarHeight.setProgress(originalHeight);
        seekBarDpi.setProgress(originalDpi);

        tvWidth.setText("Width: " + originalWidth);
        tvHeight.setText("Height: " + originalHeight);
        tvDpi.setText("DPI: " + originalDpi);

        seekBarWidth.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvWidth.setText("Width: " + progress);
            }
        });
        seekBarHeight.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvHeight.setText("Height: " + progress);
            }
        });
        seekBarDpi.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvDpi.setText("DPI: " + progress);
            }
        });

        builder.setTitle("Resolution for " + getAppLabel(selectedPackageName))
                .setPositiveButton("Apply", (dialog, which) -> applyResolution(
                        selectedPackageName,
                        seekBarWidth.getProgress(),
                        seekBarHeight.getProgress(),
                        seekBarDpi.getProgress()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String getAppLabel(String packageName) {
        try {
            ApplicationInfo info = packageManager.getApplicationInfo(packageName, 0);
            return packageManager.getApplicationLabel(info).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return packageName;
        }
    }

    private void applyResolution(String packageName, int width, int height, int dpi) {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            ensureShizukuPermission();
            Toast.makeText(this, "Grant Shizuku permission first.", Toast.LENGTH_SHORT).show();
            return;
        }

        String command = "wm size " + width + "x" + height
                + " && wm density " + dpi
                + " && monkey -p " + packageName + " -c android.intent.category.LAUNCHER 1";

        runShellCommand(command);
        Toast.makeText(this, "Applied " + width + "x" + height + " @ " + dpi + "dpi", Toast.LENGTH_LONG).show();
    }

    private void resetResolution() {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            ensureShizukuPermission();
            Toast.makeText(this, "Grant Shizuku permission first.", Toast.LENGTH_SHORT).show();
            return;
        }
        runShellCommand("wm size reset && wm density reset");
        Toast.makeText(this, "Resolution reset to default.", Toast.LENGTH_LONG).show();
    }

    private void runShellCommand(String command) {
        try {
            Shizuku.newProcess(new String[]{"sh", "-c", command}, null, null);
        } catch (Throwable t) {
            Toast.makeText(this, "Command failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override public void onStartTrackingTouch(SeekBar seekBar) { }
        @Override public void onStopTrackingTouch(SeekBar seekBar) { }
    }

    private class AppListAdapter extends ArrayAdapter<ApplicationInfo> {
        private final List<ApplicationInfo> apps;
        private final LayoutInflater inflater;

        AppListAdapter(Context context, List<ApplicationInfo> apps) {
            super(context, 0, apps);
            this.apps = apps;
            this.inflater = LayoutInflater.from(context);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = inflater.inflate(android.R.layout.simple_list_item_2, parent, false);
            }

            ApplicationInfo appInfo = apps.get(position);
            TextView appName = convertView.findViewById(android.R.id.text1);
            TextView packageNameView = convertView.findViewById(android.R.id.text2);

            appName.setText(appInfo.loadLabel(packageManager));
            packageNameView.setText(appInfo.packageName);

            return convertView;
        }
    }
}
