
package com.zaax.booster;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Process;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.firebase.messaging.FirebaseMessaging;

import java.io.BufferedReader;
import java.io.FileReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

public class MainActivity extends Activity {

    // BLACK x CYAN V2.0 THEME
    private final int BG = Color.rgb(4, 8, 14);
    private final int PANEL = Color.rgb(9, 18, 27);
    private final int PANEL2 = Color.rgb(12, 27, 39);
    private final int NEON = Color.rgb(0, 229, 255);
    private final int WHITE = Color.rgb(255, 255, 255);
    private final int MUTED = Color.rgb(145, 174, 190);

    private final Handler handler = new Handler();

    private TextView cpuValue, cpuDetail;
    private TextView ramValue, ramDetail;
    private TextView storageValue, storageDetail;
    private TextView networkValue, networkStatus;
    private TextView serviceInfo;

    private ProgressBar ramBar, storageBar;

    private final String[] gameNames = {
            "FREE FIRE",
            "FREE FIRE MAX"
    };

    private final String[] gamePackages = {
            "com.dts.freefireth",
            "com.dts.freefiremax"
    };

    private final String[] featureNames = {
            "BOOST GAME", "ANTI LAG",
            "BOOST PING", "GAMING MONITOR",
            "FAST TOUCH", "REFRESH RATE",
            "DEVICE INFO", "CPU INFO",
            "RESOLUTION", "STORAGE INFO"
    };

    private final String[] featureIcons = {
            "⚡", "◈", "⌁", "▣", "✦",
            "◉", "▤", "⌘", "▧", "▥"
    };

    private final Runnable updateTask = new Runnable() {
        @Override
        public void run() {
            updateDashboard();
            handler.postDelayed(this, 2000);
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        if (Build.VERSION.SDK_INT >= 21) {
            getWindow().setNavigationBarDividerColor(PANEL);
        }

        FirebaseMessaging.getInstance()
                .subscribeToTopic("zaax_global");

        buildDashboard();
        updateDashboard();
    }

    // ZAAX DIALOG THEME

    private AlertDialog.Builder zaaxDialog(String title) {
        return new AlertDialog.Builder(
                this,
                android.R.style.Theme_Material_Dialog_Alert
        ).setTitle(title);
    }

    private void styleDialog(AlertDialog dialog) {
        dialog.setOnShowListener(d -> {

            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(
                        round(PANEL2, 22));
            }

            int titleId = getResources().getIdentifier(
                    "alertTitle", "id", "android");

            TextView titleView =
                    dialog.findViewById(titleId);

            TextView messageView =
                    dialog.findViewById(android.R.id.message);

            if (titleView != null) {
                titleView.setTextColor(NEON);
                titleView.setTypeface(
                        Typeface.DEFAULT, Typeface.BOLD);
            }

            if (messageView != null) {
                messageView.setTextColor(WHITE);
                messageView.setTextSize(15);
            }

            Button positive = dialog.getButton(
                    AlertDialog.BUTTON_POSITIVE);

            Button negative = dialog.getButton(
                    AlertDialog.BUTTON_NEGATIVE);

            Button neutral = dialog.getButton(
                    AlertDialog.BUTTON_NEUTRAL);

            if (positive != null) {
                positive.setTextColor(NEON);
            }

            if (negative != null) {
                negative.setTextColor(NEON);
            }

            if (neutral != null) {
                neutral.setTextColor(NEON);
            }

            if (dialog.getListView() != null) {
                dialog.getListView().setBackgroundColor(PANEL2);
                dialog.getListView().setDivider(
                        new android.graphics.drawable.ColorDrawable(
                                Color.rgb(25, 65, 82)));
                dialog.getListView().setDividerHeight(dp(1));
            }
        });
    }

    private void show(String title, String message) {
        AlertDialog dialog = zaaxDialog(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    // MAIN DASHBOARD

    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(28));

        scroll.addView(root);
        setContentView(scroll);

        // HEADER

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);

        TextView logo = text("ZAAX", 32, NEON, true);
        logo.setLetterSpacing(0.10f);

        TextView version = text(
                "ULTIMATE BOOSTER  •  VERSION 2.0",
                10, MUTED, true);

        brand.addView(logo);
        brand.addView(version);

        header.addView(brand,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView badge = text(
                "● SYSTEM READY", 10, NEON, true);

        badge.setPadding(dp(12), dp(10), dp(12), dp(10));
        badge.setBackground(round(PANEL2, 30));

        header.addView(badge);
        root.addView(header);

        addSpace(root, 22);

        // HERO CARD

        LinearLayout hero = card(PANEL2);
        hero.setPadding(dp(20), dp(20), dp(20), dp(20));

        hero.addView(text(
                "ZAAX PERFORMANCE", 13, NEON, true));

        addSpace(hero, 10);

        hero.addView(text(
                "DEVICE MONITORING", 23, WHITE, true));

        addSpace(hero, 5);

        hero.addView(text(
                "Real-time device information and gaming tools",
                12, MUTED, false));

        addSpace(hero, 18);

        serviceInfo = text(
                "PID " + Process.myPid()
                        + "  •  UID " + Process.myUid(),
                11, NEON, true);

        View line = new View(this);
        line.setBackgroundColor(Color.rgb(25, 80, 100));

        hero.addView(line,
                new LinearLayout.LayoutParams(-1, dp(1)));

        addSpace(hero, 12);
        hero.addView(serviceInfo);
        root.addView(hero);

        addSpace(root, 25);

        // LIVE MONITORING

        addSection(root, "LIVE MONITORING",
                "Device performance");

        addSpace(root, 13);

        // CPU CARD

        LinearLayout cpuCard = card(PANEL);
        cpuCard.setPadding(dp(18), dp(17), dp(18), dp(17));

        cpuCard.addView(text(
                "◉  PROCESSOR", 13, WHITE, true));

        addSpace(cpuCard, 15);

        cpuValue = text("-- GHz", 34, NEON, true);
        cpuCard.addView(cpuValue);

        cpuDetail = text(
                "Reading processor frequency...",
                11, MUTED, false);

        cpuCard.addView(cpuDetail);
        addSpace(cpuCard, 15);
        root.addView(cpuCard);

        addSpace(root, 12);

        // RAM CARD

        LinearLayout ramCard = card(PANEL);
        ramCard.setPadding(dp(18), dp(17), dp(18), dp(17));

        ramCard.addView(text(
                "▣  MEMORY USAGE", 13, WHITE, true));

        addSpace(ramCard, 12);

        ramValue = text("--%", 29, NEON, true);
        ramCard.addView(ramValue);

        ramDetail = text(
                "Reading memory...", 11, MUTED, false);

        ramCard.addView(ramDetail);
        addSpace(ramCard, 12);

        ramBar = progressBar();
        ramCard.addView(ramBar);
        root.addView(ramCard);

        addSpace(root, 12);

        // STORAGE CARD

        LinearLayout storageCard = card(PANEL);
        storageCard.setPadding(
                dp(18), dp(17), dp(18), dp(17));

        storageCard.addView(text(
                "▤  STORAGE", 13, WHITE, true));

        addSpace(storageCard, 12);

        storageValue = text("--%", 29, NEON, true);
        storageCard.addView(storageValue);

        storageDetail = text(
                "Reading storage...", 11, MUTED, false);

        storageCard.addView(storageDetail);
        addSpace(storageCard, 12);

        storageBar = progressBar();
        storageCard.addView(storageBar);
        root.addView(storageCard);

        addSpace(root, 12);

        // NETWORK CARD

        LinearLayout networkCard = card(PANEL);
        networkCard.setPadding(
                dp(18), dp(17), dp(18), dp(17));

        LinearLayout networkHeader = new LinearLayout(this);
        networkHeader.setGravity(Gravity.CENTER_VERTICAL);

        networkHeader.addView(text(
                "⌁  NETWORK", 14, WHITE, true),
                new LinearLayout.LayoutParams(0, -2, 1));

        networkStatus = text(
                "CHECKING", 10, NEON, true);

        networkHeader.addView(networkStatus);
        networkCard.addView(networkHeader);

        addSpace(networkCard, 16);

        networkValue = text(
                "NETWORK --", 21, NEON, true);

        networkCard.addView(networkValue);
        addSpace(networkCard, 5);

        networkCard.addView(text(
                "Gunakan BOOST PING untuk menguji respons internet.",
                11, MUTED, false));

        root.addView(networkCard);

        addSpace(root, 27);

        // CONTROL CENTER

        addSection(root, "ZAAX CONTROL CENTER",
                "Gaming tools and device settings");

        addSpace(root, 13);

        for (int i = 0; i < featureNames.length; i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);

            Button first = featureButton(
                    featureIcons[i], featureNames[i]);

            row.addView(first,
                    new LinearLayout.LayoutParams(0, dp(64), 1));

            View spacer = new View(this);

            row.addView(spacer,
                    new LinearLayout.LayoutParams(dp(10), 1));

            if (i + 1 < featureNames.length) {
                Button second = featureButton(
                        featureIcons[i + 1],
                        featureNames[i + 1]);

                row.addView(second,
                        new LinearLayout.LayoutParams(0, dp(64), 1));
            }

            root.addView(row);
            addSpace(root, 10);
        }

        addSpace(root, 15);

        TextView footer = text(
                "POWERED BY ZAAX  •  ZAAX × ALBY",
                11, MUTED, true);

        footer.setGravity(Gravity.CENTER);
        root.addView(footer);
    }

    // LIVE MONITORING

    private void updateDashboard() {
        try {
            updateCpu();
            updateRam();
            updateStorage();
            updateNetwork();
        } catch (Exception ignored) {
        }
    }

    private void updateCpu() {
        try {
            long current = readCpuFrequency(
                    "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq");

            long maximum = readCpuFrequency(
                    "/sys/devices/system/cpu/cpu0/cpufreq/scaling_max_freq");

            if (current > 0) {
                cpuValue.setText(String.format(
                        Locale.US, "%.2f GHz",
                        current / 1000000.0));

                if (maximum > 0) {
                    cpuDetail.setText(String.format(
                            Locale.US,
                            "Maximum reported: %.2f GHz",
                            maximum / 1000000.0));
                } else {
                    cpuDetail.setText(
                            "Current frequency • CPU 0");
                }
            } else {
                cpuValue.setText("N/A");
                cpuDetail.setText(
                        "Frequency unavailable on this device");
            }
        } catch (Exception e) {
            cpuValue.setText("N/A");
            cpuDetail.setText("CPU frequency unavailable");
        }
    }

    private long readCpuFrequency(String path) {
        try (BufferedReader reader =
                     new BufferedReader(new FileReader(path))) {
            String value = reader.readLine();

            if (value != null) {
                return Long.parseLong(value.trim());
            }
        } catch (Exception ignored) {
        }

        return 0;
    }

    private void updateRam() {
        ActivityManager manager =
                (ActivityManager) getSystemService(ACTIVITY_SERVICE);

        ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();

        manager.getMemoryInfo(memory);

        long total = memory.totalMem;
        long available = memory.availMem;
        long used = Math.max(0, total - available);

        int percent = total > 0
                ? (int) (used * 100 / total) : 0;

        ramValue.setText(percent + "%");

        ramDetail.setText(
                formatGB(used) + " used  /  "
                        + formatGB(total) + " total");

        ramBar.setProgress(percent);
    }

    private void updateStorage() {
        try {
            StatFs stat = new StatFs(
                    Environment.getDataDirectory().getPath());

            long total = stat.getTotalBytes();
            long free = stat.getAvailableBytes();
            long used = Math.max(0, total - free);

            int percent = total > 0
                    ? (int) (used * 100 / total) : 0;

            storageValue.setText(percent + "%");

            storageDetail.setText(
                    formatGB(used) + " used  /  "
                            + formatGB(total) + " total");

            storageBar.setProgress(percent);
        } catch (Exception e) {
            storageValue.setText("N/A");
            storageDetail.setText(
                    "Storage information unavailable");
        }
    }

    private void updateNetwork() {
        try {
            ConnectivityManager manager =
                    (ConnectivityManager) getSystemService(
                            CONNECTIVITY_SERVICE);

            Network network = manager.getActiveNetwork();

            NetworkCapabilities capabilities =
                    manager.getNetworkCapabilities(network);

            boolean connected = capabilities != null
                    && capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET);

            if (connected) {
                networkStatus.setText("CONNECTED");
                networkValue.setText("NETWORK ONLINE");
            } else {
                networkStatus.setText("OFFLINE");
                networkValue.setText("NO CONNECTION");
            }
        } catch (Exception e) {
            networkStatus.setText("UNKNOWN");
            networkValue.setText("NETWORK UNAVAILABLE");
        }
    }

    // DASHBOARD COMPONENTS

    private Button featureButton(String icon, String name) {
        Button button = new Button(this);

        button.setText(icon + "  " + name);
        button.setTextColor(WHITE);
        button.setTextSize(11);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(5), 0, dp(5), 0);
        button.setBackground(round(PANEL2, 16));

        button.setOnClickListener(v -> runFeature(name));

        return button;
    }

    private void addSection(
            LinearLayout parent,
            String title,
            String subtitle) {

        parent.addView(text(
                "▌ " + title, 16, NEON, true));

        addSpace(parent, 4);

        parent.addView(text(
                subtitle, 11, MUTED, false));
    }

    private LinearLayout card(int color) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackground(round(color, 22));
        return layout;
    }

    private TextView text(
            String value, int size, int color, boolean bold) {

        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);

        view.setTypeface(
                Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL);

        return view;
    }

    private ProgressBar progressBar() {
        ProgressBar bar = new ProgressBar(
                this, null,
                android.R.attr.progressBarStyleHorizontal);

        bar.setMax(100);
        bar.setProgress(0);

        bar.setProgressTintList(
                ColorStateList.valueOf(NEON));

        bar.setProgressBackgroundTintList(
                ColorStateList.valueOf(
                        Color.rgb(24, 55, 69)));

        return bar;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1),
                Color.rgb(0, 95, 120));
        return drawable;
    }

    private void addSpace(LinearLayout parent, int height) {
        View space = new View(this);

        parent.addView(space,
                new LinearLayout.LayoutParams(1, dp(height)));
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private String formatGB(long bytes) {
        return String.format(Locale.US, "%.2f GB",
                bytes / 1073741824.0);
    }

    // FEATURES

    private void runFeature(String name) {
        switch (name) {
            case "ANTI LAG":
                antiLag();
                break;
            case "BOOST GAME":
                showGameChoices();
                break;
            case "BOOST PING":
                testPing();
                break;
            case "GAMING MONITOR":
                startGamingMonitor();
                break;
            case "FAST TOUCH":
                openSettings(Settings.ACTION_SETTINGS);
                break;
            case "REFRESH RATE":
                refreshInfo();
                break;
            case "DEVICE INFO":
                deviceInfo();
                break;
            case "CPU INFO":
                cpuInfo();
                break;
            case "RESOLUTION":
                resolutionInfo();
                break;
            case "STORAGE INFO":
                storageInfo();
                break;
        }
    }

    private void showGameChoices() {
        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.select_dialog_item,
                        gameNames) {

                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            android.view.ViewGroup parent) {

                        TextView item = (TextView) super.getView(
                                position, convertView, parent);

                        item.setTextColor(WHITE);
                        item.setTextSize(15);
                        item.setPadding(
                                dp(22), dp(14), dp(22), dp(14));

                        return item;
                    }
                };

        AlertDialog dialog = zaaxDialog("ZAAX GAME BOOSTER")
                .setAdapter(adapter, (d, which) -> {
                    launchGame(
                            gamePackages[which],
                            gameNames[which]);
                })
                .setNegativeButton("CLOSE", null)
                .create();

        styleDialog(dialog);
        dialog.show();
    }

    private void launchGame(
            String packageName, String gameName) {

        try {
            Intent intent = getPackageManager()
                    .getLaunchIntentForPackage(packageName);

            if (intent == null) {
                show("GAME NOT FOUND",
                        gameName + " belum terpasang "
                                + "atau tidak dapat ditemukan.");
                return;
            }

            startActivity(intent);
        } catch (Exception e) {
            show("BOOST GAME",
                    gameName + " tidak dapat dibuka.");
        }
    }

    private void antiLag() {
        try {
            ActivityManager manager =
                    (ActivityManager) getSystemService(ACTIVITY_SERVICE);

            ActivityManager.MemoryInfo memory =
                    new ActivityManager.MemoryInfo();

            manager.getMemoryInfo(memory);

            long total = memory.totalMem / 1048576;
            long available = memory.availMem / 1048576;
            long used = Math.max(0, total - available);

            int percent = total > 0
                    ? (int) (available * 100 / total) : 0;

            String status = memory.lowMemory || percent < 15
                    ? "LOW MEMORY WARNING"
                    : percent < 30
                    ? "MEMORY MODERATE"
                    : "MEMORY AVAILABLE";

            show("ZAAX ANTI LAG",
                    "TOTAL RAM: " + total + " MB\n"
                            + "USED RAM: " + used + " MB\n"
                            + "AVAILABLE RAM: " + available + " MB\n"
                            + "AVAILABLE: " + percent + "%\n\n"
                            + "STATUS: " + status
                            + "\n\nTutup aplikasi yang tidak digunakan "
                            + "melalui pengaturan Android bila diperlukan.");

        } catch (Exception e) {
            show("ANTI LAG",
                    "Memory information unavailable.");
        }
    }

    private void testPing() {
        show("BOOST PING",
                "Testing internet response...");

        new Thread(() -> {
            long start = System.currentTimeMillis();
            String result;
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        "https://www.google.com/generate_204");

                connection = (HttpURLConnection)
                        url.openConnection();

                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                int response = connection.getResponseCode();

                result = "INTERNET RESPONSE: "
                        + (System.currentTimeMillis() - start)
                        + " ms\nHTTP STATUS: " + response
                        + "\n\nIni bukan ping server game.";

            } catch (Exception e) {
                result = "Tes koneksi gagal atau timeout.";
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

            String output = result;

            runOnUiThread(() ->
                    show("BOOST PING", output));

        }).start();
    }

    private void startGamingMonitor() {
        if (Build.VERSION.SDK_INT >= 23
                && !Settings.canDrawOverlays(this)) {

            AlertDialog dialog =
                    zaaxDialog("MONITOR PERMISSION")
                            .setMessage(
                                    "Izinkan ZAAX menampilkan panel monitor.")
                            .setPositiveButton("ALLOW", (d, w) -> {
                                Intent intent = new Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:" + getPackageName()));

                                startActivity(intent);
                            })
                            .setNegativeButton("CANCEL", null)
                            .create();

            styleDialog(dialog);
            dialog.show();
            return;
        }

        try {
            Intent service =
                    new Intent(this, MonitorService.class);

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(service);
            } else {
                startService(service);
            }

            Toast.makeText(this, "MONITOR STARTING",
                    Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            show("MONITOR",
                    "Tidak dapat memulai monitor.");
        }
    }

    private void refreshInfo() {
        StringBuilder info = new StringBuilder();

        try {
            android.view.Display display =
                    getWindowManager().getDefaultDisplay();

            info.append("CURRENT REFRESH RATE: ")
                    .append(String.format(
                            Locale.US, "%.1f Hz",
                            display.getRefreshRate()));

            if (Build.VERSION.SDK_INT >= 23) {
                info.append("\n\nSUPPORTED MODES:");

                for (android.view.Display.Mode mode :
                        display.getSupportedModes()) {

                    info.append("\n")
                            .append(mode.getPhysicalWidth())
                            .append(" x ")
                            .append(mode.getPhysicalHeight())
                            .append(" - ")
                            .append(mode.getRefreshRate())
                            .append(" Hz");
                }
            }
        } catch (Exception e) {
            info.append("Information unavailable.");
        }

        show("REFRESH RATE", info.toString());
    }

    private void deviceInfo() {
        ActivityManager manager =
                (ActivityManager) getSystemService(ACTIVITY_SERVICE);

        ActivityManager.MemoryInfo memory =
                new ActivityManager.MemoryInfo();

        manager.getMemoryInfo(memory);

        show("DEVICE INFORMATION",
                "MODEL: " + Build.MODEL
                        + "\nBRAND: " + Build.BRAND
                        + "\nDEVICE: " + Build.DEVICE
                        + "\nANDROID: " + Build.VERSION.RELEASE
                        + "\nSDK: " + Build.VERSION.SDK_INT
                        + "\nTOTAL RAM: "
                        + memory.totalMem / 1048576 + " MB"
                        + "\nAVAILABLE RAM: "
                        + memory.availMem / 1048576 + " MB");
    }

    private void cpuInfo() {
        show("CPU INFORMATION",
                "PROCESSOR: " + Build.HARDWARE
                        + "\nDEVICE: " + Build.DEVICE
                        + "\nCPU CORES: "
                        + Runtime.getRuntime()
                        .availableProcessors()
                        + "\nARCHITECTURE: "
                        + Build.SUPPORTED_ABIS[0]
                        + "\n\nCPU CLOCK CONTROL IS RESTRICTED BY ANDROID.");
    }

    private void resolutionInfo() {
        int width =
                getResources().getDisplayMetrics().widthPixels;

        int height =
                getResources().getDisplayMetrics().heightPixels;

        float density =
                getResources().getDisplayMetrics().density;

        show("RESOLUTION INFORMATION",
                "SCREEN WIDTH: " + width + " px"
                        + "\nSCREEN HEIGHT: " + height + " px"
                        + "\nDENSITY: "
                        + String.format(Locale.US, "%.2f", density));
    }

    private void storageInfo() {
        try {
            StatFs stat = new StatFs(
                    Environment.getDataDirectory().getPath());

            long total = stat.getTotalBytes();
            long free = stat.getAvailableBytes();

            show("STORAGE INFORMATION",
                    "TOTAL STORAGE: " + formatGB(total)
                            + "\nUSED STORAGE: "
                            + formatGB(total - free)
                            + "\nAVAILABLE STORAGE: "
                            + formatGB(free));

        } catch (Exception e) {
            show("STORAGE",
                    "Information unavailable.");
        }
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            Toast.makeText(this, "Settings unavailable",
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.removeCallbacks(updateTask);
        handler.post(updateTask);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(updateTask);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
