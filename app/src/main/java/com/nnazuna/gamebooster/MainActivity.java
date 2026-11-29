package com.nnazuna.gamebooster;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import rikka.shizuku.Shizuku;

public class MainActivity extends AppCompatActivity {

    private ListView appListView;
    private List<ApplicationInfo> allApps = new ArrayList<>();
    private List<ApplicationInfo> filteredApps = new ArrayList<>();
    private PackageManager packageManager;
    private AppListAdapter adapter;
    
    private String selectedPackageName = "";
    private int originalWidth, originalHeight, originalDpi;
    private boolean showOnlyGames = true;
    private SharedPreferences prefs;

    private TextView tvStatus, tvDisplay, tvActiveProfile, tvSection;
    private TextView tabGames, tabAll;

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (requestCode, grantResult) -> {
                updateShizukuStatus();
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    readOriginalDisplay();
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        packageManager = getPackageManager();
        prefs = getSharedPreferences("nna_gamebooster", MODE_PRIVATE);
        initViews();
        setupListeners();

        Shizuku.addRequestPermissionResultListener(permissionListener);
        
        readOriginalDisplay();
        updateShizukuStatus();
        loadApps();
    }

    private void initViews() {
        appListView = findViewById(R.id.appListView);
        tvStatus = findViewById(R.id.tvStatus);
        tvDisplay = findViewById(R.id.tvDisplay);
        tvActiveProfile = findViewById(R.id.tvActiveProfile);
        tvSection = findViewById(R.id.tvSection);
        tabGames = findViewById(R.id.tabGames);
        tabAll = findViewById(R.id.tabAll);
    }

    private void setupListeners() {
        findViewById(R.id.btnApplyResolution).setOnClickListener(v -> showResolutionDialog());
        findViewById(R.id.btnResetResolution).setOnClickListener(v -> resetResolution());
        
        tabGames.setOnClickListener(v -> {
            showOnlyGames = true;
            updateTabs();
            filterApps("");
        });

        tabAll.setOnClickListener(v -> {
            showOnlyGames = false;
            updateTabs();
            filterApps("");
        });

        EditText etSearch = findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterApps(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        appListView.setOnItemClickListener((parent, view, position, id) -> {
            ApplicationInfo appInfo = filteredApps.get(position);
            selectedPackageName = appInfo.packageName;
            int[] saved = getSavedProfile(selectedPackageName);
            String label = appInfo.loadLabel(packageManager).toString();
            if (saved != null) {
                tvActiveProfile.setText("Terpilih: " + label + " • profil tersimpan " + saved[0] + "x" + saved[1] + " @ " + saved[2]);
            } else {
                tvActiveProfile.setText("Terpilih: " + label);
            }
            adapter.notifyDataSetChanged();
        });

        findViewById(R.id.chipHemat).setOnClickListener(v -> quickApply(0.7f));
        findViewById(R.id.chipSeimbang).setOnClickListener(v -> quickApply(0.85f));
        findViewById(R.id.chipMaksimal).setOnClickListener(v -> resetResolution());
    }

    private void updateTabs() {
        tabGames.setBackgroundResource(showOnlyGames ? R.drawable.bg_tab_selected : R.drawable.bg_tab);
        tabGames.setTextColor(ContextCompat.getColor(this, showOnlyGames ? R.color.bg : R.color.text_muted));
        
        tabAll.setBackgroundResource(!showOnlyGames ? R.drawable.bg_tab_selected : R.drawable.bg_tab);
        tabAll.setTextColor(ContextCompat.getColor(this, !showOnlyGames ? R.color.bg : R.color.text_muted));
        
        tvSection.setText(showOnlyGames ? "GAME TERDETEKSI" : "SEMUA APLIKASI");
    }

    private void updateShizukuStatus() {
        boolean active = Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        tvStatus.setText(active ? "SHIZUKU ON" : "SHIZUKU OFF");
        tvStatus.setBackgroundResource(active ? R.drawable.bg_pill_on : R.drawable.bg_pill_off);
        tvStatus.setTextColor(ContextCompat.getColor(this, active ? R.color.bg : R.color.text_muted));
    }

    private void loadApps() {
        new Thread(() -> {
            List<ApplicationInfo> apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA);
            Collections.sort(apps, new ApplicationInfo.DisplayNameComparator(packageManager));
            
            runOnUiThread(() -> {
                allApps.clear();
                allApps.addAll(apps);
                filterApps("");
            });
        }).start();
    }

    private void filterApps(String query) {
        filteredApps.clear();
        String lowerQuery = query.toLowerCase();
        
        for (ApplicationInfo app : allApps) {
            boolean isGame = (app.flags & ApplicationInfo.FLAG_IS_GAME) != 0 || 
                             app.category == ApplicationInfo.CATEGORY_GAME ||
                             app.packageName.contains("game") || 
                             app.packageName.contains("tencent") ||
                             app.packageName.contains("mobilelegend") ||
                             app.packageName.contains("genshin") ||
                             app.packageName.contains("freefire") ||
                             app.packageName.contains("pubg");

            if (showOnlyGames && !isGame) continue;
            
            if (query.isEmpty() || 
                app.loadLabel(packageManager).toString().toLowerCase().contains(lowerQuery) ||
                app.packageName.toLowerCase().contains(lowerQuery)) {
                filteredApps.add(app);
            }
        }
        
        if (adapter == null) {
            adapter = new AppListAdapter(this, filteredApps);
            appListView.setAdapter(adapter);
        } else {
            adapter.notifyDataSetChanged();
        }
    }

    private void readOriginalDisplay() {
        int[] nativeDisplay = readNativeDisplayFromShizuku();
        if (nativeDisplay != null) {
            originalWidth = nativeDisplay[0];
            originalHeight = nativeDisplay[1];
            originalDpi = nativeDisplay[2];
        } else {
            originalWidth = getResources().getDisplayMetrics().widthPixels;
            originalHeight = getResources().getDisplayMetrics().heightPixels;
            originalDpi = getResources().getDisplayMetrics().densityDpi;
        }
        tvDisplay.setText(originalWidth + "x" + originalHeight + " @ " + originalDpi);
    }

    private int[] readNativeDisplayFromShizuku() {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            return null;
        }
        Process p = null;
        try {
            p = Shizuku.newProcess(new String[]{"sh", "-c", "wm size && wm density"}, null, null);
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line;
            int w = -1, h = -1, d = -1;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("Physical size:")) {
                    String[] wh = line.substring("Physical size:".length()).trim().split("x");
                    if (wh.length == 2) {
                        w = parseIntSafe(wh[0]);
                        h = parseIntSafe(wh[1]);
                    }
                } else if (line.startsWith("Physical density:")) {
                    d = parseIntSafe(line.substring("Physical density:".length()).trim());
                }
            }
            p.waitFor();
            if (w > 0 && h > 0 && d > 0) {
                return new int[]{w, h, d};
            }
        } catch (Exception ignored) {
        } finally {
            if (p != null) {
                p.destroy();
            }
        }
        return null;
    }

    private int parseIntSafe(String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (Exception ignored) {
            return -1;
        }
    }

    private void showResolutionDialog() {
        if (selectedPackageName.isEmpty()) {
            Toast.makeText(this, "Pilih game dulu!", Toast.LENGTH_SHORT).show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this, R.style.Theme_NnaGameBooster);
        View v = getLayoutInflater().inflate(R.layout.resolution_dialog, null);
        builder.setView(v);

        TextView tvName = v.findViewById(R.id.tvDialogApp);
        TextView tvHint = v.findViewById(R.id.tvDialogHint);
        tvName.setText(getAppLabel(selectedPackageName));
        tvHint.setText(selectedPackageName);

        SeekBar sbW = v.findViewById(R.id.seekBarWidth);
        SeekBar sbH = v.findViewById(R.id.seekBarHeight);
        SeekBar sbD = v.findViewById(R.id.seekBarDpi);
        TextView tW = v.findViewById(R.id.tvWidth);
        TextView tH = v.findViewById(R.id.tvHeight);
        TextView tD = v.findViewById(R.id.tvDpi);

        int[] saved = getSavedProfile(selectedPackageName);
        int startW = saved != null ? saved[0] : originalWidth;
        int startH = saved != null ? saved[1] : originalHeight;
        int startD = saved != null ? saved[2] : originalDpi;

        sbW.setProgress(startW);
        sbH.setProgress(startH);
        sbD.setProgress(startD);

        sbW.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tW.setText("LEBAR: " + progress + " px");
            }
        });
        sbH.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tH.setText("TINGGI: " + progress + " px");
            }
        });
        sbD.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tD.setText("DPI: " + progress);
            }
        });

        // Initialize text
        tW.setText("LEBAR: " + startW + " px");
        tH.setText("TINGGI: " + startH + " px");
        tD.setText("DPI: " + startD);

        v.findViewById(R.id.presetHemat).setOnClickListener(view -> {
            sbW.setProgress((int)(originalWidth * 0.7));
            sbH.setProgress((int)(originalHeight * 0.7));
            sbD.setProgress((int)(originalDpi * 0.8));
        });
        v.findViewById(R.id.presetSeimbang).setOnClickListener(view -> {
            sbW.setProgress((int)(originalWidth * 0.85));
            sbH.setProgress((int)(originalHeight * 0.85));
            sbD.setProgress((int)(originalDpi * 0.9));
        });
        v.findViewById(R.id.presetMaksimal).setOnClickListener(view -> {
            sbW.setProgress(originalWidth);
            sbH.setProgress(originalHeight);
            sbD.setProgress(originalDpi);
        });

        builder.setPositiveButton("TERAPKAN", (dialog, which) -> {
            applyResolution(selectedPackageName, sbW.getProgress(), sbH.getProgress(), sbD.getProgress());
        });
        builder.setNegativeButton("BATAL", null);
        builder.show();
    }

    private void quickApply(float ratio) {
        if (selectedPackageName.isEmpty()) {
            Toast.makeText(this, "Pilih game dulu!", Toast.LENGTH_SHORT).show();
            return;
        }
        applyResolution(selectedPackageName, (int)(originalWidth * ratio), (int)(originalHeight * ratio), (int)(originalDpi * ratio));
    }

    private int[] getSavedProfile(String pkg) {
        if (!prefs.contains("w_" + pkg)) return null;
        return new int[]{
                prefs.getInt("w_" + pkg, originalWidth),
                prefs.getInt("h_" + pkg, originalHeight),
                prefs.getInt("d_" + pkg, originalDpi)
        };
    }

    private void saveProfile(String pkg, int w, int h, int d) {
        prefs.edit()
                .putInt("w_" + pkg, w)
                .putInt("h_" + pkg, h)
                .putInt("d_" + pkg, d)
                .apply();
    }

    private void applyResolution(String pkg, int w, int h, int d) {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(1);
            return;
        }
        String cmd = "wm size " + w + "x" + h + " && wm density " + d;
        try {
            Process p = Shizuku.newProcess(new String[]{"sh", "-c", cmd}, null, null);
            p.waitFor();
            saveProfile(pkg, w, h, d);
            Intent launchIntent = packageManager.getLaunchIntentForPackage(pkg);
            if (launchIntent != null) startActivity(launchIntent);
            tvDisplay.setText(w + "x" + h + " @ " + d);
            Toast.makeText(this, "Profil tersimpan • " + w + "x" + h + " @ " + d, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void resetResolution() {
        if (!Shizuku.pingBinder() || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(1);
            return;
        }
        try {
            Process p = Shizuku.newProcess(new String[]{"sh", "-c", "wm size reset && wm density reset"}, null, null);
            p.waitFor();
            readOriginalDisplay();
            Toast.makeText(this, "Resolusi dikembalikan!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal reset", Toast.LENGTH_SHORT).show();
        }
    }

    private String getAppLabel(String pkg) {
        try {
            return packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) { return pkg; }
    }

    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override public void onStopTrackingTouch(SeekBar seekBar) {}
    }

    private class AppListAdapter extends ArrayAdapter<ApplicationInfo> {
        AppListAdapter(Context context, List<ApplicationInfo> apps) {
            super(context, 0, apps);
        }

        @NonNull
        @Override
        public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.list_app_item, parent, false);
            }

            ApplicationInfo info = getItem(position);
            ImageView icon = convertView.findViewById(R.id.ivAppIcon);
            TextView name = convertView.findViewById(R.id.tvAppName);
            TextView pkg = convertView.findViewById(R.id.tvPackage);
            View badge = convertView.findViewById(R.id.tvBadge);

            TextView tvSaved = convertView.findViewById(R.id.tvSavedProfile);

            name.setText(info.loadLabel(packageManager));
            pkg.setText(info.packageName);
            icon.setImageDrawable(info.loadIcon(packageManager));
            
            boolean isGame = (info.flags & ApplicationInfo.FLAG_IS_GAME) != 0 || 
                             info.category == ApplicationInfo.CATEGORY_GAME ||
                             info.packageName.contains("game");
            badge.setVisibility(isGame ? View.VISIBLE : View.GONE);

            int[] saved = getSavedProfile(info.packageName);
            if (saved != null) {
                tvSaved.setVisibility(View.VISIBLE);
                tvSaved.setText(saved[0] + "x" + saved[1] + " @ " + saved[2]);
            } else {
                tvSaved.setVisibility(View.GONE);
            }

            convertView.setBackgroundResource(info.packageName.equals(selectedPackageName) ? 
                    R.drawable.bg_item_selected : R.drawable.bg_list_item);

            return convertView;
        }
    }

    @Override protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }
}
