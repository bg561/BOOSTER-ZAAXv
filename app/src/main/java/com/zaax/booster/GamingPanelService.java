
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
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class GamingPanelService extends Service {

    private static final String CHANNEL = "zaax_gaming_panel";

    private final int BG = Color.rgb(3, 12, 19);
    private final int PANEL = Color.rgb(7, 25, 35);
    private final int PANEL2 = Color.rgb(10, 37, 48);
    private final int NEON = Color.rgb(20, 231, 195);
    private final int WHITE = Color.rgb(235, 248, 245);
    private final int MUTED = Color.rgb(139, 169, 161);

    private WindowManager wm;
    private WindowManager.LayoutParams windowParams;

    private FrameLayout overlay;
    private LinearLayout mainPanel;
    private LinearLayout catalog;
    private TextView ramValue;
    private TextView cpuValue;
    private TextView fpsValue;
    private TextView statusText;

    private boolean minimized = false;
    private boolean catalogOpen = false;

    private int panelWidth;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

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

        Notification notification =
                new Notification.Builder(this, CHANNEL)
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

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        int screenWidth = getResources()
                .getDisplayMetrics().widthPixels;

        panelWidth = Math.min(
                screenWidth - dp(24),
                dp(380)
        );

        overlay = new FrameLayout(this);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        windowParams = new WindowManager.LayoutParams(
                panelWidth,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
        );

        windowParams.gravity =
                Gravity.TOP | Gravity.CENTER_HORIZONTAL;

        windowParams.y = dp(65);

        showPanel();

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

    private int dp(float value) {
        return (int) (value * getResources()
                .getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(
            int color,
            int radius,
            int stroke
    ) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private TextView label(
            String value,
            int size,
            int color,
            boolean bold
    ) {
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

    private void showPanel() {
        if (overlay == null || wm == null) return;

        minimized = false;
        catalogOpen = false;

        overlay.removeAllViews();

        mainPanel = vertical();
        mainPanel.setPadding(
                dp(12), dp(10), dp(12), dp(10)
        );
        mainPanel.setBackground(shape(BG, 19, NEON));
        mainPanel.setElevation(dp(12));
        mainPanel.setOnClickListener(v -> {});

        buildHeader();
        addSpace(mainPanel, 9);

        buildMonitor();
        addSpace(mainPanel, 9);

        addSection(mainPanel, "ZAAX QUICK CONTROL");

        addGrid(mainPanel, new String[][]{
                {"↕", "Drag"},
                {"♨", "Suhu Alert"},
                {"◎", "Sensitivitas"},
                {"▧", "Resolusi"},
                {"⊙", "Crosshair"},
                {"▥", "Monitor"}
        });

        addSpace(mainPanel, 8);

        TextView zxButton = label("Z X", 17, NEON, true);
        zxButton.setLetterSpacing(0.15f);
        zxButton.setPadding(dp(23), dp(7), dp(23), dp(7));
        zxButton.setBackground(shape(PANEL2, 12, NEON));
        zxButton.setOnClickListener(v -> toggleCatalog());

        LinearLayout zxHolder = horizontal();
        zxHolder.setGravity(Gravity.CENTER);
        zxHolder.addView(zxButton);

        mainPanel.addView(zxHolder);

        catalog = vertical();
        catalog.setVisibility(View.GONE);

        addSpace(catalog, 10);
        addSection(catalog, "KATALOG FITUR ZAAX");

        addGrid(catalog, new String[][]{
                {"⌘", "Macro"},
                {"⚙", "Pengaturan"},
                {"⌁", "Network"},
                {"⚡", "Turbo"},
                {"↻", "Refresh Rate"},
                {"▤", "Clean RAM"},
                {"◉", "Stable Aim"},
                {"▣", "Screenshot"},
                {"▧", "Rekam"},
                {"◌", "Blok Notif"},
                {"◷", "Timer"},
                {"⌂", "Ke Aplikasi"}
        });

        addSpace(catalog, 8);

        TextView closeCatalog =
                label("TUTUP KATALOG", 10, MUTED, true);

        closeCatalog.setPadding(0, dp(7), 0, dp(4));
        closeCatalog.setOnClickListener(v -> toggleCatalog());

        catalog.addView(closeCatalog);
        mainPanel.addView(catalog);

        addSpace(mainPanel, 7);

        statusText = label(
                "ZAAX × ALBY  •  GAMING SESSION",
                9,
                NEON,
                true
        );

        mainPanel.addView(statusText);

        overlay.addView(
                mainPanel,
                new FrameLayout.LayoutParams(
                        -1,
                        -2,
                        Gravity.CENTER
                )
        );

        attachOverlay();
        updateMetrics();
    }

    private void buildHeader() {
        LinearLayout header = horizontal();

        LinearLayout brand = vertical();

        TextView logo = label("Z A A X", 22, NEON, true);
        logo.setGravity(Gravity.LEFT);
        brand.addView(logo);

        TextView subtitle = label(
                "ULTIMATE BOOSTER V2",
                8,
                WHITE,
                true
        );
        subtitle.setGravity(Gravity.LEFT);
        brand.addView(subtitle);

        header.addView(
                brand,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        TextView live = label("● LIVE", 9, NEON, true);
        header.addView(live);

        TextView minimize = label("−", 23, NEON, true);
        minimize.setPadding(dp(12), 0, dp(12), 0);
        minimize.setOnClickListener(v -> minimizePanel());

        LinearLayout.LayoutParams minParams =
                new LinearLayout.LayoutParams(-2, -2);
        minParams.setMargins(dp(5), 0, 0, 0);
        header.addView(minimize, minParams);

        TextView close = label("×", 22, NEON, true);
        close.setPadding(dp(10), 0, dp(10), 0);
        close.setOnClickListener(v -> stopSelf());

        LinearLayout.LayoutParams closeParams =
                new LinearLayout.LayoutParams(-2, -2);
        closeParams.setMargins(dp(3), 0, 0, 0);
        header.addView(close, closeParams);

        header.setOnTouchListener(new View.OnTouchListener() {
            float startX;
            float startY;
            int initialX;
            int initialY;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = event.getRawX();
                        startY = event.getRawY();
                        initialX = windowParams.x;
                        initialY = windowParams.y;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        windowParams.x =
                                initialX + (int) (event.getRawX() - startX);

                        windowParams.y =
                                initialY + (int) (event.getRawY() - startY);

                        try {
                            wm.updateViewLayout(
                                    overlay,
                                    windowParams
                            );
                        } catch (Exception ignored) {
                        }
                        return true;
                }
                return false;
            }
        });

        mainPanel.addView(header);
    }

    private void buildMonitor() {
        LinearLayout monitor = vertical();

        monitor.setGravity(Gravity.CENTER);
        monitor.setPadding(
                dp(10), dp(9), dp(10), dp(9)
        );
        monitor.setBackground(shape(PANEL2, 15, NEON));

        monitor.addView(label(
                "FPS MONITOR",
                10,
                NEON,
                true
        ));

        fpsValue = label("--", 31, WHITE, true);
        monitor.addView(fpsValue);

        monitor.addView(label(
                "GAME FPS UNAVAILABLE",
                8,
                MUTED,
                false
        ));

        addSpace(monitor, 5);

        LinearLayout metrics = horizontal();
        metrics.setGravity(Gravity.CENTER);

        ramValue = label("RAM --", 11, NEON, true);
        cpuValue = label("CPU N/A", 11, NEON, true);

        metrics.addView(
                ramValue,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        metrics.addView(
                cpuValue,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        monitor.addView(metrics);
        mainPanel.addView(monitor);
    }

    private void toggleCatalog() {
        if (catalog == null) return;

        catalogOpen = !catalogOpen;

        catalog.setVisibility(
                catalogOpen ? View.VISIBLE : View.GONE
        );

        try {
            wm.updateViewLayout(overlay, windowParams);
        } catch (Exception ignored) {
        }
    }

    private void minimizePanel() {
        if (overlay == null || wm == null) return;

        minimized = true;
        overlay.removeAllViews();

        TextView bubble = label("ZX", 17, NEON, true);
        bubble.setBackground(shape(BG, 16, NEON));
        bubble.setPadding(
                dp(15), dp(10), dp(15), dp(10)
        );
        bubble.setElevation(dp(10));
        bubble.setOnClickListener(v -> showPanel());

        FrameLayout.LayoutParams bubbleParams =
                new FrameLayout.LayoutParams(-2, -2);

        overlay.addView(bubble, bubbleParams);

        windowParams.width = dp(65);
        windowParams.height = dp(48);

        try {
            wm.updateViewLayout(overlay, windowParams);
        } catch (Exception ignored) {
        }
    }

    private void attachOverlay() {
        if (overlay == null || wm == null) return;

        windowParams.width = panelWidth;
        windowParams.height =
                WindowManager.LayoutParams.WRAP_CONTENT;

        try {
            if (overlay.getParent() == null) {
                wm.addView(overlay, windowParams);
            } else {
                wm.updateViewLayout(overlay, windowParams);
            }
        } catch (Exception e) {
            stopSelf();
        }
    }

    private void addSection(
            LinearLayout parent,
            String title
    ) {
        TextView text = label(title, 10, NEON, true);
        text.setGravity(Gravity.LEFT);
        parent.addView(text);
        addSpace(parent, 5);
    }

    private void addGrid(
            LinearLayout parent,
            String[][] items
    ) {
        for (int i = 0; i < items.length; i += 3) {
            LinearLayout row = horizontal();

            for (int j = i;
                 j < Math.min(i + 3, items.length);
                 j++) {

                final String name = items[j][1];

                LinearLayout item = vertical();
                item.setGravity(Gravity.CENTER);
                item.setPadding(
                        dp(3), dp(5), dp(3), dp(5)
                );
                item.setBackground(shape(PANEL, 10, NEON));

                TextView icon = label(
                        items[j][0],
                        18,
                        NEON,
                        true
                );

                TextView title = label(
                        name,
                        8,
                        WHITE,
                        true
                );

                item.addView(icon);
                item.addView(title);

                item.setOnClickListener(
                        v -> featureAction(name)
                );

                LinearLayout.LayoutParams itemParams =
                        new LinearLayout.LayoutParams(
                                0,
                                dp(54),
                                1
                        );

                itemParams.setMargins(
                        dp(3), dp(3), dp(3), dp(3)
                );

                row.addView(item, itemParams);
            }

            parent.addView(row);
        }
    }

    private void featureAction(String name) {
        if ("Ke Aplikasi".equals(name)) {
            Intent home = new Intent(
                    this,
                    MainActivity.class
            );

            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
            stopSelf();
            return;
        }

        if ("Matikan".equals(name)) {
            stopSelf();
            return;
        }

        String message;

        switch (name) {
            case "Clean RAM":
                message = "Gunakan pengelolaan aplikasi Android.";
                break;

            case "Macro":
            case "Stable Aim":
                message = name
                        + " hanya informasi. Tidak menjalankan cheat.";
                break;

            case "Screenshot":
            case "Rekam":
                message = "Gunakan fitur bawaan Android.";
                break;

            case "Network":
                message = "Pantau koneksi melalui ZAAX.";
                break;

            default:
                message = name + " • ZAAX CONTROL";
                break;
        }

        if (statusText != null) {
            statusText.setText(message);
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
                    (ActivityManager) getSystemService(
                            ACTIVITY_SERVICE
                    );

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

            if (cpuValue != null) {
                cpuValue.setText("CPU N/A");
            }

            if (fpsValue != null) {
                fpsValue.setText("--");
            }

        } catch (Exception ignored) {
        }
    }

    private void addSpace(
            LinearLayout parent,
            int height
    ) {
        View space = new View(this);

        parent.addView(
                space,
                new LinearLayout.LayoutParams(
                        1,
                        dp(height)
                )
        );
    }

    @Override
    public int onStartCommand(
            Intent intent,
            int flags,
            int startId
    ) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        if (wm != null && overlay != null) {
            try {
                if (overlay.getParent() != null) {
                    wm.removeView(overlay);
                }
            } catch (Exception ignored) {
            }
        }

        overlay = null;
        mainPanel = null;
        catalog = null;

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
