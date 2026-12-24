
package com.zaax.booster;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class GamingPanelService extends Service {

    private static final String CHANNEL = "zaax_gaming_panel";

    private final int BG = Color.rgb(2, 8, 13);
    private final int PANEL = Color.rgb(5, 19, 25);
    private final int PANEL2 = Color.rgb(8, 29, 36);
    private final int NEON = Color.rgb(0, 224, 247);
    private final int WHITE = Color.rgb(235, 248, 250);
    private final int MUTED = Color.rgb(145, 174, 184);
    private final int GREEN = Color.rgb(0, 230, 170);

    private WindowManager wm;
    private WindowManager.LayoutParams windowParams;

    private FrameLayout overlay;
    private LinearLayout mainPanel;

    private TextView ramValue;
    private TextView batteryValue;
    private TextView statusText;

    private boolean minimized = false;
    private int panelWidth;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final String[][] features = {
            {"⚡", "BOOST GAME"},
            {"◈", "ANTI LAG"},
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
                screenWidth - dp(12),
                dp(420)
        );

        overlay = new FrameLayout(this);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        windowParams = new WindowManager.LayoutParams(
                panelWidth,
                dp(230),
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

    /*
     * Custom panel berbentuk perisai futuristik.
     */
    private class ShieldPanel extends FrameLayout {

        private final Paint fillPaint = new Paint(3);
        private final Paint strokePaint = new Paint(3);
        private final Path panelPath = new Path();

        public ShieldPanel() {
            super(GamingPanelService.this);
            setWillNotDraw(false);

            fillPaint.setColor(BG);
            fillPaint.setStyle(Paint.Style.FILL);

            strokePaint.setColor(NEON);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(dp(1.5f));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float w = getWidth();
            float h = getHeight();
            float point = dp(23);
            float curve = dp(12);

            panelPath.reset();

            panelPath.moveTo(point + curve, 0);
            panelPath.lineTo(w - point - curve, 0);

            panelPath.quadTo(
                    w - point, 0,
                    w - point + curve, curve
            );

            panelPath.lineTo(w, h / 2f);

            panelPath.lineTo(w - point + curve, h - curve);

            panelPath.quadTo(
                    w - point, h,
                    w - point - curve, h
            );

            panelPath.lineTo(point + curve, h);

            panelPath.quadTo(
                    point, h,
                    point - curve, h - curve
            );

            panelPath.lineTo(0, h / 2f);
            panelPath.lineTo(point - curve, curve);

            panelPath.quadTo(
                    point, 0,
                    point + curve, 0
            );

            panelPath.close();

            canvas.drawPath(panelPath, fillPaint);
            canvas.drawPath(panelPath, strokePaint);
        }
    }

    private void showPanel() {
        if (overlay == null || wm == null) return;

        minimized = false;
        overlay.removeAllViews();

        ShieldPanel shield = new ShieldPanel();

        LinearLayout content = vertical();
        content.setPadding(
                dp(23), dp(12), dp(23), dp(10)
        );

        buildHeader(content);
        addSpace(content, 8);

        buildFeatureGrid(content);
        addSpace(content, 5);

        statusText = label(
                "ZAAX × ALBY  •  GAMING SESSION",
                8,
                NEON,
                true
        );

        content.addView(statusText);

        shield.addView(
                content,
                new FrameLayout.LayoutParams(
                        -1,
                        -1
                )
        );

        overlay.addView(
                shield,
                new FrameLayout.LayoutParams(
                        panelWidth,
                        dp(230),
                        Gravity.CENTER
                )
        );

        attachOverlay();
        updateMetrics();
    }

    private void buildHeader(LinearLayout parent) {
        LinearLayout header = horizontal();
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout ramBox = vertical();
        ramBox.setGravity(Gravity.CENTER);
        ramBox.setPadding(dp(5), dp(4), dp(5), dp(4));
        ramBox.setBackground(shape(PANEL2, 30, NEON));

        ramBox.addView(label(
                "RAM",
                8,
                MUTED,
                true
        ));

        ramValue = label(
                "--%",
                14,
                NEON,
                true
        );

        ramBox.addView(ramValue);

        header.addView(
                ramBox,
                new LinearLayout.LayoutParams(
                        dp(58),
                        dp(48)
                )
        );

        LinearLayout center = vertical();
        center.setGravity(Gravity.CENTER);

        TextView logo = label(
                "Z X",
                27,
                NEON,
                true
        );

        logo.setLetterSpacing(0.22f);
        center.addView(logo);

        TextView subtitle = label(
                "BOOSTER ZAAX",
                8,
                WHITE,
                true
        );

        center.addView(subtitle);

        logo.setOnTouchListener(new View.OnTouchListener() {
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
                                initialX + (int) (
                                        event.getRawX() - startX
                                );

                        windowParams.y =
                                initialY + (int) (
                                        event.getRawY() - startY
                                );

                        try {
                            wm.updateViewLayout(
                                    overlay,
                                    windowParams
                            );
                        } catch (Exception ignored) {
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        return true;
                }

                return false;
            }
        });

        header.addView(
                center,
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1
                )
        );

        LinearLayout right = vertical();
        right.setGravity(Gravity.CENTER);
        right.setPadding(dp(5), dp(4), dp(5), dp(4));
        right.setBackground(shape(PANEL2, 30, NEON));

        right.addView(label(
                "BAT",
                8,
                MUTED,
                true
        ));

        batteryValue = label(
                "--°",
                14,
                GREEN,
                true
        );

        right.addView(batteryValue);

        header.addView(
                right,
                new LinearLayout.LayoutParams(
                        dp(58),
                        dp(48)
                )
        );

        LinearLayout controls = horizontal();
        controls.setGravity(Gravity.CENTER);

        TextView minimize = label(
                "−",
                19,
                NEON,
                true
        );

        minimize.setPadding(dp(5), 0, dp(5), 0);
        minimize.setOnClickListener(v -> minimizePanel());

        TextView close = label(
                "×",
                19,
                NEON,
                true
        );

        close.setPadding(dp(5), 0, dp(5), 0);
        close.setOnClickListener(v -> stopSelf());

        controls.addView(minimize);
        controls.addView(close);

        LinearLayout.LayoutParams controlParams =
                new LinearLayout.LayoutParams(
                        -2,
                        -2
                );

        controlParams.gravity = Gravity.CENTER;
        controlParams.topMargin = dp(2);

        parent.addView(header);
        parent.addView(controls, controlParams);
    }

    private void buildFeatureGrid(LinearLayout parent) {
        for (int i = 0; i < features.length; i += 5) {
            LinearLayout row = horizontal();
            row.setGravity(Gravity.CENTER);

            for (int j = i;
                 j < Math.min(i + 5, features.length);
                 j++) {

                final String name = features[j][1];

                LinearLayout item = vertical();
                item.setGravity(Gravity.CENTER);
                item.setPadding(
                        dp(2), dp(4), dp(2), dp(4)
                );

                item.setBackground(shape(
                        PANEL,
                        9,
                        NEON
                ));

                TextView icon = label(
                        features[j][0],
                        17,
                        NEON,
                        true
                );

                TextView title = label(
                        name,
                        7,
                        WHITE,
                        true
                );

                item.addView(icon);
                item.addView(title);

                item.setOnClickListener(
                        v -> featureAction(name)
                );

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(
                                0,
                                dp(54),
                                1
                        );

                params.setMargins(
                        dp(2),
                        dp(2),
                        dp(2),
                        dp(2)
                );

                row.addView(item, params);
            }

            parent.addView(row);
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
                setStatus("MONITOR TIDAK DAPAT DIMULAI");
            }

            return;
        }

        /*
         * Fitur lainnya tetap tersedia melalui MainActivity.
         * Extra ini dapat digunakan MainActivity untuk membuka
         * fitur yang dipilih jika penanganan extra ditambahkan.
         */
        try {
            Intent app = new Intent(
                    this,
                    MainActivity.class
            );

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

            if (batteryValue != null) {
                Intent battery = registerReceiver(
                        null,
                        new IntentFilter(Intent.ACTION_BATTERY_CHANGED)
                );

                if (battery != null) {
                    int temperature = battery.getIntExtra(
                            BatteryManager.EXTRA_TEMPERATURE,
                            -1
                    );

                    if (temperature >= 0) {
                        batteryValue.setText(
                                String.format(
                                        java.util.Locale.US,
                                        "%.1f°",
                                        temperature / 10f
                                )
                        );
                    } else {
                        batteryValue.setText("--°");
                    }
                }
            }

        } catch (Exception ignored) {
        }
    }

    private void minimizePanel() {
        if (overlay == null || wm == null) return;

        minimized = true;
        overlay.removeAllViews();

        TextView bubble = label(
                "ZX",
                17,
                NEON,
                true
        );

        bubble.setBackground(shape(BG, 16, NEON));
        bubble.setPadding(
                dp(15), dp(10), dp(15), dp(10)
        );
        bubble.setElevation(dp(10));
        bubble.setOnClickListener(v -> showPanel());

        overlay.addView(
                bubble,
                new FrameLayout.LayoutParams(
                        -2,
                        -2,
                        Gravity.CENTER
                )
        );

        windowParams.width = dp(65);
        windowParams.height = dp(48);

        try {
            wm.updateViewLayout(
                    overlay,
                    windowParams
            );
        } catch (Exception ignored) {
        }
    }

    private void attachOverlay() {
        if (overlay == null || wm == null) return;

        windowParams.width = panelWidth;
        windowParams.height = dp(230);

        try {
            if (overlay.getParent() == null) {
                wm.addView(overlay, windowParams);
            } else {
                wm.updateViewLayout(
                        overlay,
                        windowParams
                );
            }
        } catch (Exception e) {
            stopSelf();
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

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
