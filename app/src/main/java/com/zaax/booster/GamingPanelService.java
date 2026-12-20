
package com.zaax.booster;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class GamingPanelService extends Service {

    private static final String CHANNEL = "zaax_gaming_panel";

    private final int BG = Color.rgb(2, 9, 17);
    private final int PANEL = Color.rgb(5, 20, 29);
    private final int PANEL2 = Color.rgb(8, 31, 41);
    private final int NEON = Color.rgb(0, 224, 247);
    private final int WHITE = Color.rgb(235, 248, 250);
    private final int MUTED = Color.rgb(145, 174, 184);

    private WindowManager wm;
    private FrameLayout overlay;
    private TextView ramValue;
    private TextView cpuValue;
    private TextView fpsValue;
    private TextView statusText;

    private final android.os.Handler handler =
            new android.os.Handler(android.os.Looper.getMainLooper());

    private final Runnable updater = new Runnable() {
        @Override
        public void run() {
            updateMetrics();

            if (overlay != null) {
                handler.postDelayed(this, 2000);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();

        createChannel();

        Notification notification = new Notification.Builder(
                this, CHANNEL)
                .setContentTitle("BOOSTER ZAAX")
                .setContentText("ZAAX Gaming Panel aktif")
                .setSmallIcon(android.R.drawable.ic_menu_info_details)
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                    2,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            );
        } else {
            startForeground(2, notification);
        }

        if (Build.VERSION.SDK_INT >= 23
                && !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        createPanel();
        handler.post(updater);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL,
                            "ZAAX Gaming Panel",
                            NotificationManager.IMPORTANCE_LOW
                    );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER);
        text.setTypeface(
                Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL
        );
        return text;
    }

    private LinearLayout vertical() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout horizontal() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private void createPanel() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(190, 0, 5, 12));

        overlay.setOnClickListener(v -> stopSelf());

        LinearLayout main = vertical();
        main.setPadding(dp(14), dp(14), dp(14), dp(12));
        main.setBackground(shape(BG, 22, NEON));
        main.setElevation(dp(15));
        main.setOnClickListener(v -> {});

        FrameLayout.LayoutParams mainParams =
                new FrameLayout.LayoutParams(
                        -1,
                        -2,
                        Gravity.CENTER
                );

        mainParams.setMargins(dp(9), dp(10), dp(9), dp(10));

        overlay.addView(main, mainParams);

        // HEADER

        LinearLayout header = horizontal();

        LinearLayout brand = vertical();

        TextView logo = label("ZAAX", 29, NEON, true);
        logo.setGravity(Gravity.LEFT);
        logo.setLetterSpacing(0.12f);
        brand.addView(logo);

        TextView subtitle = label(
                "GAMING PANEL V2",
                10,
                WHITE,
                true
        );
        subtitle.setGravity(Gravity.LEFT);
        brand.addView(subtitle);

        header.addView(
                brand,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        TextView ready = label("● SYSTEM READY", 9, Color.GREEN, true);
        header.addView(ready);

        TextView close = label("✕", 21, NEON, true);
        close.setBackground(shape(PANEL2, 30, NEON));
        close.setPadding(dp(11), dp(5), dp(11), dp(5));
        close.setOnClickListener(v -> stopSelf());

        LinearLayout.LayoutParams closeParams =
                new LinearLayout.LayoutParams(-2, -2);
        closeParams.setMargins(dp(10), 0, 0, 0);
        header.addView(close, closeParams);

        main.addView(header);
        space(main, 14);

        // HERO MONITOR

        LinearLayout monitor = vertical();
        monitor.setGravity(Gravity.CENTER);
        monitor.setPadding(dp(10), dp(13), dp(10), dp(13));
        monitor.setBackground(shape(PANEL2, 18, NEON));

        TextView fpsTitle = label("FPS MONITOR", 10, NEON, true);
        monitor.addView(fpsTitle);

        fpsValue = label("--", 38, WHITE, true);
        monitor.addView(fpsValue);

        monitor.addView(label(
                "GAME FPS UNAVAILABLE",
                8,
                MUTED,
                false
        ));

        space(monitor, 12);

        LinearLayout metrics = horizontal();
        metrics.setGravity(Gravity.CENTER);

        ramValue = label("RAM --", 12, NEON, true);
        cpuValue = label("CPU --", 12, NEON, true);

        metrics.addView(ramValue,
                new LinearLayout.LayoutParams(0, -2, 1));
        metrics.addView(cpuValue,
                new LinearLayout.LayoutParams(0, -2, 1));

        monitor.addView(metrics);
        main.addView(monitor);

        space(main, 17);

        // TOP FEATURES

        addSection(main, "ZAAX QUICK CONTROL");

        addGrid(main, new String[][]{
                {"☝", "Drag"},
                {"♨", "Suhu Alert"},
                {"◎", "Sensitivitas"},
                {"▧", "Resolusi"},
                {"⊙", "Crosshair"},
                {"▥", "Monitor"},
                {"⌁", "Network"},
                {"⚡", "Turbo"},
                {"◉", "Refresh Rate"}
        });

        space(main, 15);

        // CATALOG

        LinearLayout catalogHeader = horizontal();

        TextView catalog = label(
                "KATALOG FITUR",
                12,
                NEON,
                true
        );
        catalog.setGravity(Gravity.LEFT);

        catalogHeader.addView(
                catalog,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        catalogHeader.addView(label(
                "ZAAX V2",
                9,
                MUTED,
                true
        ));

        main.addView(catalogHeader);
        space(main, 10);

        addGrid(main, new String[][]{
                {"⌘", "Macro"},
                {"⚙", "Pengaturan"},
                {"▣", "Ke Aplikasi"},
                {"⏻", "Matikan"},
                {"↻", "Refresh Rate"},
                {"▤", "Clean RAM"},
                {"▣", "Rekam"},
                {"▧", "Screenshot"},
                {"◉", "Stable Aim"},
                {"♨", "Suhu Alert"},
                {"◌", "Blok Notif"},
                {"◷", "Timer"}
        });

        space(main, 13);

        statusText = label(
                "ZAAX × ALBY  •  GAMING SESSION",
                10,
                NEON,
                true
        );

        main.addView(statusText);

        int screenHeight = getResources()
                .getDisplayMetrics().heightPixels;

        int maxHeight = Math.min(
                dp(620),
                (int) (screenHeight * 0.88f)
        );

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(main);

        FrameLayout.LayoutParams scrollParams =
                new FrameLayout.LayoutParams(
                        -1,
                        maxHeight,
                        Gravity.CENTER
                );

        overlay.addView(scroll, scrollParams);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params =
                new WindowManager.LayoutParams(
                        -1,
                        -1,
                        type,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                        PixelFormat.TRANSLUCENT
                );

        params.gravity = Gravity.CENTER;

        try {
            wm.addView(overlay, params);
        } catch (Exception e) {
            stopSelf();
        }
    }

    private void addSection(LinearLayout parent, String title) {
        TextView text = label(title, 11, NEON, true);
        text.setGravity(Gravity.LEFT);
        parent.addView(text);
        space(parent, 8);
    }

    private void addGrid(LinearLayout parent, String[][] items) {
        for (int i = 0; i < items.length; i += 3) {
            LinearLayout row = horizontal();

            for (int j = i; j < Math.min(i + 3, items.length); j++) {
                final String name = items[j][1];

                LinearLayout item = vertical();
                item.setGravity(Gravity.CENTER);
                item.setPadding(dp(3), dp(9), dp(3), dp(9));
                item.setBackground(shape(PANEL, 13, NEON));

                TextView icon = label(
                        items[j][0],
                        22,
                        NEON,
                        true
                );

                item.addView(icon);

                TextView title = label(
                        name,
                        9,
                        WHITE,
                        true
                );

                item.addView(title);

                item.setOnClickListener(v -> featureAction(name));

                LinearLayout.LayoutParams itemParams =
                        new LinearLayout.LayoutParams(0, dp(67), 1);

                itemParams.setMargins(dp(3), dp(3), dp(3), dp(3));

                row.addView(item, itemParams);
            }

            parent.addView(row);
        }
    }

    private void featureAction(String name) {
        switch (name) {
            case "Matikan":
                stopSelf();
                return;

            case "Ke Aplikasi":
                Intent home = new Intent(this, MainActivity.class);
                home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(home);
                stopSelf();
                return;

            case "Clean RAM":
                statusText.setText(
                        "Gunakan fitur Android untuk mengelola aplikasi."
                );
                break;

            case "Macro":
            case "Stable Aim":
                statusText.setText(
                        name + " hanya informasi. Tidak menjalankan cheat."
                );
                break;

            case "Screenshot":
            case "Rekam":
                statusText.setText(
                        "Gunakan fitur screenshot atau rekam bawaan Android."
                );
                break;

            case "Network":
                statusText.setText(
                        "Network: pantau koneksi melalui ZAAX."
                );
                break;

            default:
                statusText.setText(name + " • ZAAX CONTROL");
                break;
        }

        Toast.makeText(
                this,
                name + " • ZAAX",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void updateMetrics() {
        try {
            ActivityManager manager =
                    (ActivityManager) getSystemService(ACTIVITY_SERVICE);

            if (manager != null && ramValue != null) {
                ActivityManager.MemoryInfo info =
                        new ActivityManager.MemoryInfo();

                manager.getMemoryInfo(info);

                long used = info.totalMem - info.availMem;

                int percent = (int) (
                        used * 100 / info.totalMem
                );

                ramValue.setText("RAM " + percent + "%");
            }

            // CPU/FPS game tidak tersedia melalui API overlay biasa.
            if (cpuValue != null) {
                cpuValue.setText("CPU N/A");
            }

            if (fpsValue != null) {
                fpsValue.setText("--");
            }

        } catch (Exception ignored) {
        }
    }

    private void space(LinearLayout parent, int height) {
        View view = new View(this);
        parent.addView(
                view,
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        if (wm != null && overlay != null) {
            try {
                wm.removeView(overlay);
            } catch (Exception ignored) {
            }
        }

        overlay = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
