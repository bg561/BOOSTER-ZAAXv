
package com.zaax.booster;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class GamingPanelService extends Service {

    private static final String CHANNEL = "zaax_gaming_panel";

    private final int BG = Color.rgb(2, 8, 13);
    private final int PANEL = Color.rgb(5, 19, 27);
    private final int PANEL2 = Color.rgb(8, 29, 38);
    private final int NEON = Color.rgb(0, 224, 247);
    private final int WHITE = Color.rgb(235, 248, 250);
    private final int MUTED = Color.rgb(110, 145, 157);
    private final int GREEN = Color.rgb(0, 230, 170);

    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private FrameLayout overlay;
    private LinearLayout content;

    private TextView ramValue;
    private TextView cpuValue;
    private TextView statusText;

    private int panelWidth;
    private int panelHeight;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final String[][] features = {
            {"⚡", "BOOST GAME"},
            {"◇", "ANTI LAG"},
            {"⌁", "BOOST PING"},
            {"▥", "GAMING MONITOR"},
            {"◎", "FAST TOUCH"},
            {"↻", "REFRESH RATE"},
            {"▣", "DEVICE INFO"},
            {"⌘", "CPU INFO"},
            {"▧", "RESOLUTION"},
            {"▤", "STORAGE INFO"}
    };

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
                        .setContentText("ZX Game Corner aktif")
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

        // Lebar 90% layar.
        panelWidth = (int) (screenWidth * 0.90f);

        // Panel pendek dan memanjang horizontal.
        panelHeight = dp(215);

        overlay = new FrameLayout(this);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        params = new WindowManager.LayoutParams(
                panelWidth,
                panelHeight,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );

        params.gravity =
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;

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

        overlay.removeAllViews();

        params.width = panelWidth;
        params.height = panelHeight;

        content = vertical();
        content.setPadding(
                dp(12), dp(9), dp(12), dp(7)
        );

        content.setBackground(shape(BG, 22, NEON));
        content.setElevation(dp(10));

        buildHeader();
        addSpace(content, 7);
        buildFeatures();
        addSpace(content, 3);

        statusText = label(
                "ZX  /  GAME CORNER",
                8,
                MUTED,
                true
        );
        content.addView(statusText);

        overlay.addView(
                content,
                new FrameLayout.LayoutParams(-1, -1)
        );

        attachOverlay();

        content.setTranslationY(dp(220));
        content.animate()
                .translationY(0)
                .setDuration(650)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        updateMetrics();
    }

    private void buildHeader() {
        LinearLayout header = horizontal();

        LinearLayout cpuBox = vertical();
        cpuBox.setGravity(Gravity.CENTER);
        cpuBox.setBackground(shape(PANEL2, 22, NEON));

        cpuBox.addView(label("CPU", 7, MUTED, true));

        cpuValue = label("N/A", 12, GREEN, true);
        cpuBox.addView(cpuValue);

        LinearLayout.LayoutParams metricParams =
                new LinearLayout.LayoutParams(dp(49), dp(39));

        header.addView(cpuBox, metricParams);

        LinearLayout brand = vertical();
        brand.setGravity(Gravity.CENTER);

        TextView logo = label("Z  X", 25, NEON, true);
        logo.setLetterSpacing(0.2f);
        brand.addView(logo);

        brand.addView(label(
                "BOOSTER ZAAX",
                7,
                WHITE,
                true
        ));

        header.addView(
                brand,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        LinearLayout ramBox = vertical();
        ramBox.setGravity(Gravity.CENTER);
        ramBox.setBackground(shape(PANEL2, 22, NEON));

        ramBox.addView(label("RAM", 7, MUTED, true));

        ramValue = label("--%", 12, NEON, true);
        ramBox.addView(ramValue);

        header.addView(
                ramBox,
                new LinearLayout.LayoutParams(dp(49), dp(39))
        );

        LinearLayout controls = horizontal();

        TextView minimize = label("−", 21, NEON, true);
        minimize.setPadding(dp(4), 0, dp(4), 0);
        minimize.setOnClickListener(v -> minimizePanel());

        TextView close = label("×", 21, NEON, true);
        close.setPadding(dp(4), 0, dp(4), 0);
        close.setOnClickListener(v -> stopSelf());

        controls.addView(minimize);
        controls.addView(close);

        header.addView(controls);

        // Geser panel melalui bagian tengah header.
        brand.setOnTouchListener(new View.OnTouchListener() {
            float startX, startY;
            int initialX, initialY;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = event.getRawX();
                        startY = event.getRawY();
                        initialX = params.x;
                        initialY = params.y;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        params.x = initialX
                                + (int) (event.getRawX() - startX);

                        params.y = initialY
                                - (int) (event.getRawY() - startY);

                        try {
                            wm.updateViewLayout(overlay, params);
                        } catch (Exception ignored) {
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        return true;
                }
                return false;
            }
        });

        content.addView(header);
    }

    private void buildFeatures() {
        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LinearLayout row = horizontal();

            for (int col = 0; col < 5; col++) {
                int index = rowIndex * 5 + col;

                String iconText = features[index][0];
                String name = features[index][1];

                LinearLayout item = vertical();
                item.setGravity(Gravity.CENTER);
                item.setPadding(
                        dp(1), dp(3), dp(1), dp(3)
                );

                item.setBackground(shape(
                        PANEL,
                        10,
                        Color.rgb(0, 145, 175)
                ));

                item.addView(label(
                        iconText,
                        18,
                        NEON,
                        true
                ));

                item.addView(label(
                        name,
                        6,
                        WHITE,
                        true
                ));

                item.setOnClickListener(
                        v -> featureAction(name)
                );

                LinearLayout.LayoutParams itemParams =
                        new LinearLayout.LayoutParams(
                                0,
                                dp(57),
                                1
                        );

                itemParams.setMargins(
                        dp(2), dp(2), dp(2), dp(2)
                );

                row.addView(item, itemParams);
            }

            content.addView(row);
        }
    }

    private void featureAction(String name) {
        if ("GAMING MONITOR".equals(name)) {
            try {
                Intent monitor = new Intent(
                        this,
                        MonitorService.class
                );

                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(monitor);
                } else {
                    startService(monitor);
                }

                setStatus("GAMING MONITOR AKTIF");
            } catch (Exception e) {
                setStatus("MONITOR GAGAL DIBUKA");
            }
            return;
        }

        try {
            Intent app = new Intent(this, MainActivity.class);
            app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            app.putExtra("zaax_requested_feature", name);
            startActivity(app);

            setStatus("MEMBUKA " + name);
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Tidak dapat membuka ZAAX",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void setStatus(String message) {
        if (statusText != null) {
            statusText.setText(message);
        }

        Toast.makeText(
                this,
                message,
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

                if (info.totalMem > 0) {
                    long used = info.totalMem - info.availMem;

                    int percent = (int) (
                            used * 100 / info.totalMem
                    );

                    ramValue.setText(percent + "%");
                }
            }

            if (cpuValue != null) {
                cpuValue.setText("N/A");
            }
        } catch (Exception ignored) {
        }
    }

    private void minimizePanel() {
        if (overlay == null || wm == null) return;

        overlay.removeAllViews();

        TextView bubble = label("ZX", 17, NEON, true);
        bubble.setBackground(shape(BG, 18, NEON));
        bubble.setPadding(
                dp(13), dp(8), dp(13), dp(8)
        );

        bubble.setOnClickListener(v -> showPanel());

        overlay.addView(
                bubble,
                new FrameLayout.LayoutParams(
                        -2, -2, Gravity.CENTER
                )
        );

        params.width = dp(58);
        params.height = dp(45);

        try {
            wm.updateViewLayout(overlay, params);
        } catch (Exception ignored) {
        }
    }

    private void attachOverlay() {
        if (overlay == null || wm == null) return;

        try {
            if (overlay.getParent() == null) {
                wm.addView(overlay, params);
            } else {
                wm.updateViewLayout(overlay, params);
            }
        } catch (Exception e) {
            stopSelf();
        }
    }

    private void addSpace(LinearLayout parent, int height) {
        View space = new View(this);

        parent.addView(
                space,
                new LinearLayout.LayoutParams(1, dp(height))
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
        content = null;

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
