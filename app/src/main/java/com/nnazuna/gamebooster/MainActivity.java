package com.nnazuna.gamebooster;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import rikka.shizuku.Shizuku;
import rikka.shizuku.ShizukuBinderWrapper;
import rikka.shizuku.SystemServiceHelper;
// import android.os.IUserManager; // For AIDL interface

public class MainActivity extends AppCompatActivity {

    private ListView appListView;
    private List<ApplicationInfo> installedApps;
    private PackageManager packageManager;
    private String selectedPackageName = "";
    private int originalWidth, originalHeight, originalDpi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        packageManager = getPackageManager();
        appListView = findViewById(R.id.appListView);

        findViewById(R.id.btnApplyResolution).setOnClickListener(v -> showResolutionDialog());
        findViewById(R.id.btnResetResolution).setOnClickListener(v -> resetResolution());

        loadInstalledApps();
        getOriginalResolutionAndDPI();
    }

    private void loadInstalledApps() {
        installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA);
        Collections.sort(installedApps, new ApplicationInfo.DisplayNameComparator(packageManager));

        AppListAdapter adapter = new AppListAdapter(this, installedApps);
        appListView.setAdapter(adapter);

        appListView.setOnItemClickListener((parent, view, position, id) -> {
            ApplicationInfo appInfo = installedApps.get(position);
            selectedPackageName = appInfo.packageName;
            Toast.makeText(MainActivity.this, "Selected: " + appInfo.loadLabel(packageManager), Toast.LENGTH_SHORT).show();
        });
    }

    private void getOriginalResolutionAndDPI() {
        // This should ideally be fetched from wm utility or display metrics
        // For simplicity, hardcoding common 1080p density here for demonstration
        originalWidth = getResources().getDisplayMetrics().widthPixels;
        originalHeight = getResources().getDisplayMetrics().heightPixels;
        originalDpi = getResources().getDisplayMetrics().densityDpi;
        Toast.makeText(this, "Original: " + originalWidth + "x" + originalHeight + ", " + originalDpi + "dpi", Toast.LENGTH_LONG).show();
    }

    private void showResolutionDialog() {
        if (selectedPackageName.isEmpty()) {
            Toast.makeText(this, "Please select an app first.", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = getLayoutInflater().inflate(R.layout.resolution_dialog, null);
        builder.setView(dialogView);

        SeekBar seekBarWidth = dialogView.findViewById(R.id.seekBarWidth);
        SeekBar seekBarHeight = dialogView.findViewById(R.id.seekBarHeight);
        SeekBar seekBarDpi = dialogView.findViewById(R.id.seekBarDpi);
        TextView tvWidth = dialogView.findViewById(R.id.tvWidth);
        TextView tvHeight = dialogView.findViewById(R.id.tvHeight);
        TextView tvDpi = dialogView.findViewById(R.id.tvDpi);

        // Max values for seekers - adjust as needed
        seekBarWidth.setMax(originalWidth);
        seekBarHeight.setMax(originalHeight);
        seekBarDpi.setMax(originalDpi * 2); // Allow up to 2x original DPI

        seekBarWidth.setProgress(originalWidth);
        seekBarHeight.setProgress(originalHeight);
        seekBarDpi.setProgress(originalDpi);

        tvWidth.setText("Width: " + originalWidth);
        tvHeight.setText("Height: " + originalHeight);
        tvDpi.setText("DPI: " + originalDpi);

        seekBarWidth.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { tvWidth.setText("Width: " + progress); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        seekBarHeight.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { tvHeight.setText("Height: " + progress); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        seekBarDpi.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) { tvDpi.setText("DPI: " + progress); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });


        builder.setTitle("Set Resolution for " + packageManager.getApplicationLabel(installedApps.stream().filter(info -> info.packageName.equals(selectedPackageName)).findFirst().orElse(null)))
                .setPositiveButton("Apply", (dialog, which) -> {
                    int newWidth = seekBarWidth.getProgress();
                    int newHeight = seekBarHeight.getProgress();
                    int newDpi = seekBarDpi.getProgress();
                    applyResolution(selectedPackageName, newWidth, newHeight, newDpi);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void applyResolution(String packageName, int width, int height, int dpi) {
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            try {
                // IUserManager userManager = IUserManager.Stub.asInterface(SystemServiceHelper.get  ("user")); // Example for IUserManager
                Shizuku.newProcess(new String[]{"sh", "-c",
                        "settings put global window_size " + width + "x" + height + " && " +
                                "settings put global display_density " + dpi + " && " +
                                "am start -n " + packageName + "/" + packageManager.getLaunchIntentForPackage(packageName).getComponent().getClassName()},
                        null, null);

                Toast.makeText(this, "Applied " + width + "x" + height + ", " + dpi + "dpi for " + packageName, Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Failed to apply resolution: " + e.getMessage(), Toast.LENGTH_LONG).show();
                e.printStackTrace();
            }
        } else {
            Shizuku.requestPermission(111);
            Toast.makeText(this, "Shizuku permission not granted.", Toast.LENGTH_SHORT).show();
        }
    }

    private void resetResolution() {
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            try {
                Shizuku.newProcess(new String[]{"sh", "-c",
                        "settings put global window_size reset && settings put global display_density reset"},
                        null, null);
                Toast.makeText(this, "Resolution reset to default.", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Failed to reset resolution: " + e.getMessage(), Toast.LENGTH_LONG).show();
                e.printStackTrace();
            }
        } else {
            Shizuku.requestPermission(112);
            Toast.makeText(this, "Shizuku permission not granted.", Toast.LENGTH_SHORT).show();
        }
    }

    // Custom adapter for the app list
    private class AppListAdapter extends ArrayAdapter<ApplicationInfo> {
        private final List<ApplicationInfo> apps;
        private final LayoutInflater inflater;

        public AppListAdapter(Context context, List<ApplicationInfo> apps) {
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
            TextView packageName = convertView.findViewById(android.R.id.text2);
            // ImageView appIcon = convertView.findViewById(R.id.appIcon); // If you have a custom layout with icon

            appName.setText(appInfo.loadLabel(packageManager));
            packageName.setText(appInfo.packageName);
            // appIcon.setImageDrawable(appInfo.loadIcon(packageManager));

            return convertView;
        }
    }
}
