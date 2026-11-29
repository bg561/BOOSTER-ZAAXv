
package com.zaax.booster;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.provider.Settings;
import android.view.Display;
import android.widget.Button;
import android.widget.Toast;

import com.google.firebase.messaging.FirebaseMessaging;

import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private final int BG = Color.rgb(9, 10, 15);

    private final String[] gameNames = {
            "FREE FIRE",
            "FREE FIRE MAX"
    };

    private final String[] packages = {
            "com.dts.freefireth",
            "com.dts.freefiremax"
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        setContentView(R.layout.activity_main);

        FirebaseMessaging.getInstance()
                .subscribeToTopic("zaax_global");

        connectButton(R.id.btn_boost_game, "BOOST GAME");
        connectButton(R.id.btn_anti_lag, "ANTI LAG");
        connectButton(R.id.btn_boost_ping, "BOOST PING");
        connectButton(R.id.btn_pixel_graphics, "LOW GRAPHICS");
        connectButton(R.id.btn_gaming_monitor, "GAMING MONITOR");
        connectButton(R.id.btn_fast_touch, "FAST TOUCH");
        connectButton(R.id.btn_refresh_rate, "REFRESH RATE");
        connectButton(R.id.btn_device_info, "DEVICE INFO");
        connectButton(R.id.btn_cpu_info, "CPU INFO");
        connectButton(R.id.btn_resolution, "RESOLUTION");
        connectButton(R.id.btn_storage_info, "STORAGE INFO");
    }

    private void connectButton(int id, String name) {
        Button button = findViewById(id);
        button.setOnClickListener(v -> runFeature(name));
    }

    private void runFeature(String name) {
        switch (name) {
            case "ANTI LAG":
                antiLag();
                break;
            case "BOOST GAME":
                chooseGame();
                break;
            case "LOW GRAPHICS":
                lowGraphics();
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

    private void lowGraphics() {
        List<String> installed = new ArrayList<>();

        PackageManager pm = getPackageManager();

        for (int i = 0; i < packages.length; i++) {
            if (pm.getLaunchIntentForPackage(packages[i]) != null) {
                installed.add(gameNames[i]);
            }
        }

        if (installed.isEmpty()) {
            show("ZAAX LOW GRAPHICS",
                    "Free Fire atau Free Fire MAX belum terpasang.");
            return;
        }

        String[] options = installed.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("ZAAX LOW GRAPHICS")
                .setMessage(
                        "Pilih game untuk melihat profil grafis rendah."
                )
                .setItems(options, (dialog, which) -> {
                    String selected = options[which];

                    new AlertDialog.Builder(this)
                            .setTitle(selected + " - LOW PROFILE")
                            .setMessage(
                                    "REKOMENDASI PENGATURAN:\n\n" +
                                    "GRAPHICS: SMOOTH\n" +
                                    "HIGH RESOLUTION: OFF\n" +
                                    "SHADOW: OFF (jika tersedia)\n" +
                                    "HIGH FPS: sesuaikan kestabilan perangkat\n\n" +
                                    "Pengaturan ini harus diterapkan " +
                                    "secara manual di dalam game.\n\n" +
                                    "ZAAX tidak mengubah file game."
                            )
                            .setPositiveButton("OPEN GAME",
                                    (d, w) -> launchGame(selected))
                            .setNegativeButton("CLOSE", null)
                            .show();
                })
                .setNegativeButton("CLOSE", null)
                .show();
    }

    private void launchGame(String name) {
        for (int i = 0; i < gameNames.length; i++) {
            if (gameNames[i].equals(name)) {
                try {
                    Intent intent =
                            getPackageManager()
                                    .getLaunchIntentForPackage(packages[i]);

                    if (intent != null) {
                        startActivity(intent);
                    } else {
                        show("BOOST GAME", "Game tidak ditemukan.");
                    }
                } catch (Exception e) {
                    show("BOOST GAME", "Game tidak dapat dibuka.");
                }
                return;
            }
        }
    }

    private void chooseGame() {
        List<String> installed = new ArrayList<>();

        for (int i = 0; i < packages.length; i++) {
            if (getPackageManager()
                    .getLaunchIntentForPackage(packages[i]) != null) {
                installed.add(gameNames[i]);
            }
        }

        if (installed.isEmpty()) {
            show("BOOST GAME", "Free Fire belum terpasang.");
            return;
        }

        String[] options = installed.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("SELECT FREE FIRE")
                .setItems(options,
                        (dialog, which) -> launchGame(options[which]))
                .setNegativeButton("CLOSE", null)
                .show();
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
                    "TOTAL RAM: " + total + " MB\n" +
                    "USED RAM: " + used + " MB\n" +
                    "AVAILABLE RAM: " + available + " MB\n" +
                    "AVAILABLE: " + percent + "%\n\n" +
                    "STATUS: " + status +
                    "\n\nTutup aplikasi yang tidak digunakan " +
                    "melalui pengaturan Android bila diperlukan.");
        } catch (Exception e) {
            show("ANTI LAG", "Memory information unavailable.");
        }
    }

    private void testPing() {
        show("BOOST PING", "Testing internet response...");

        new Thread(() -> {
            long start = System.currentTimeMillis();
            String result;
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        "https://www.google.com/generate_204");

                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                int response = connection.getResponseCode();

                result = "INTERNET RESPONSE: " +
                        (System.currentTimeMillis() - start) +
                        " ms\nHTTP STATUS: " + response +
                        "\n\nIni bukan ping server game.";
            } catch (Exception e) {
                result = "Tes koneksi gagal atau timeout.";
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

            String output = result;
            runOnUiThread(() -> show("BOOST PING", output));
        }).start();
    }

    private void startGamingMonitor() {
        if (Build.VERSION.SDK_INT >= 23 &&
                !Settings.canDrawOverlays(this)) {

            new AlertDialog.Builder(this)
                    .setTitle("MONITOR PERMISSION")
                    .setMessage("Izinkan ZAAX menampilkan panel monitor.")
                    .setPositiveButton("ALLOW", (d, w) -> {
                        Intent intent = new Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    })
                    .setNegativeButton("CANCEL", null)
                    .show();
            return;
        }

        try {
            Intent service = new Intent(this, MonitorService.class);

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(service);
            } else {
                startService(service);
            }

            Toast.makeText(this, "MONITOR STARTING",
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            show("MONITOR", "Tidak dapat memulai monitor.");
        }
    }

    private void refreshInfo() {
        StringBuilder info = new StringBuilder();

        try {
            Display display = getWindowManager().getDefaultDisplay();

            info.append("CURRENT REFRESH RATE: ")
                    .append(String.format(Locale.US, "%.1f Hz",
                            display.getRefreshRate()));

            if (Build.VERSION.SDK_INT >= 23) {
                info.append("\n\nSUPPORTED MODES:");

                for (Display.Mode mode : display.getSupportedModes()) {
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
                "MODEL: " + Build.MODEL +
                "\nBRAND: " + Build.BRAND +
                "\nDEVICE: " + Build.DEVICE +
                "\nANDROID: " + Build.VERSION.RELEASE +
                "\nSDK: " + Build.VERSION.SDK_INT +
                "\nTOTAL RAM: " + memory.totalMem / 1048576 + " MB" +
                "\nAVAILABLE RAM: " + memory.availMem / 1048576 + " MB");
    }

    private void cpuInfo() {
        show("CPU INFORMATION",
                "PROCESSOR: " + Build.HARDWARE +
                "\nDEVICE: " + Build.DEVICE +
                "\nCPU CORES: " +
                Runtime.getRuntime().availableProcessors() +
                "\nARCHITECTURE: " + Build.SUPPORTED_ABIS[0] +
                "\n\nCPU CLOCK CONTROL IS RESTRICTED BY ANDROID.");
    }

    private void resolutionInfo() {
        int width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        float density = getResources().getDisplayMetrics().density;

        show("RESOLUTION INFORMATION",
                "SCREEN WIDTH: " + width + " px" +
                "\nSCREEN HEIGHT: " + height + " px" +
                "\nDENSITY: " +
                String.format(Locale.US, "%.2f", density));
    }

    private void storageInfo() {
        try {
            StatFs stat = new StatFs(
                    Environment.getDataDirectory().getPath());

            long total = stat.getTotalBytes();
            long free = stat.getAvailableBytes();

            show("STORAGE INFORMATION",
                    "TOTAL STORAGE: " + formatGB(total) +
                    "\nUSED STORAGE: " + formatGB(total - free) +
                    "\nAVAILABLE STORAGE: " + formatGB(free));
        } catch (Exception e) {
            show("STORAGE", "Information unavailable.");
        }
    }

    private String formatGB(long bytes) {
        return String.format(Locale.US, "%.2f GB",
                bytes / 1073741824.0);
    }

    private void openSettings(String action) {
        try {
            startActivity(new Intent(action));
        } catch (Exception e) {
            Toast.makeText(this, "Settings unavailable",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void show(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
