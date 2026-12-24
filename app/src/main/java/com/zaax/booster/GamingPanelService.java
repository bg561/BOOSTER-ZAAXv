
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
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Color;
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
    private final int PANEL = Color.rgb(5, 19, 27);
    private final int PANEL2 = Color.rgb(7, 28, 38);
    private final int NEON = Color.rgb(0, 224, 247);
    private final int WHITE = Color.rgb(235, 248, 250);
    private final int MUTED = Color.rgb(105, 143, 155);
    private final int GREEN = Color.rgb(0, 230, 170);

    private WindowManager wm;
    private WindowManager.LayoutParams windowParams;

    private FrameLayout overlay;
    private TextView ramValue;
    private TextView tempValue;
    private TextView statusText;

    private int panelWidth;
    private boolean minimized = false;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    private final String[][] features = {
            {"⚡", "BOOST GAME"},
            {"◇", "ANTI LAG"},
            {"⌁", "BOOST PING"},
            {"▥", "GAMING MONITOR"},
            {"⊙", "FAST TOUCH"},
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
                screenWidth - dp(18),
                dp(470)
        );

        overlay = new FrameLayout(this);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        windowParams = new WindowManager.LayoutParams(
                panelWidth,
                dp(184),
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

    // Bentuk khas ZX: horizontal shield dengan sudut tajam.
    private class ShieldPanel extends FrameLayout {

        private final Paint fill = new Paint(3);
        private final Paint border = new Paint(3);
        private final Paint detail = new Paint(3);
        private final Path path = new Path();

        public ShieldPanel() {
            super(GamingPanelService.this);
            setWillNotDraw(false);

            fill.setColor(BG);
            fill.setStyle(Paint.Style.FILL);

            border.setColor(NEON);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(dp(1.5f));

            detail.setColor(Color.argb(85, 0, 224, 247));
            detail.setStyle(Paint.Style.STROKE);
            detail.setStrokeWidth(dp(1));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float w = getWidth();
            float h = getHeight();

            float cut = dp(19);
            float corner = dp(10);

            path.reset();

            path.moveTo(cut + corner, 0);
            path.lineTo(w - cut - corner, 0);

            path.lineTo(w - corner, corner);
            path.lineTo(w, h * 0.35f);

            path.lineTo(w - dp(8), h * 0.82f);
            path.lineTo(w - cut, h);

            path.lineTo(cut, h);
            path.lineTo(dp(8), h * 0.82f);

            path.lineTo(0, h * 0.35f);
            path.lineTo(cut + corner, 0);

            path.close();

            canvas.drawPath(path, fill);
            canvas.drawPath(path, border);

            // Garis dekoratif bagian atas dan bawah.
            canvas.drawLine(
                    dp(40), dp(5),
                    w - dp(40), dp(5),
                    detail
            );

            canvas.drawLine(
                    dp(45), h - dp(5),
                    w - dp(45), h - dp(5),
                    detail
            );

            // Aksen sudut ZX.
            canvas.drawLine(
                    dp(15), h * 0.35f,
                    dp(27), h * 0.35f,
                    detail
            );

            canvas.drawLine(
                    w - dp(27), h * 0.35f,
                    w - dp(15), h * 0.35f,
                    detail
            );

            canvas.drawCircle(
                    w / 2f,
                    dp(5),
                    dp(2),
                    border
            );
        }
    }

    private void showPanel() {
        if (overlay == null || wm == null) return;

        minimized = false;
        overlay.removeAllViews();

        ShieldPanel shield = new ShieldPanel();

        LinearLayout content = vertical();
        content.setPadding(
                dp(25), dp(9), dp(25), dp(7)
        );

        buildHeader(content);
        addSpace(content, 6);

        buildFeatureGrid(content);
        addSpace(content, 3);

        statusText = label(
                "ZX  /  ZAAX PERFORMANCE SYSTEM",
                7,
                MUTED,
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
                        dp(184),
                        Gravity.CENTER
                )
        );

        attachOverlay();
        updateMetrics();
    }

    private void buildHeader(LinearLayout parent) {
        LinearLayout header = horizontal();
        header.setGravity(Gravity.CENTER_VERTICAL);

        // RAM kiri.
        LinearLayout ramBox = vertical();
        ramBox.setGravity(Gravity.CENTER);
        ramBox.setPadding(dp(5), dp(3), dp(5), dp(3));
        ramBox.setBackground(shape(PANEL2, 25, NEON));

        ramBox.addView(label(
                "RAM",
                7,
                MUTED,
                true
        ));

        ramValue = label(
                "--%",
                13,
                NEON,
                true
        );

        ramBox.addView(ramValue);

        header.addView(
                ramBox,
                new LinearLayout.LayoutParams(
                        dp(49),
                        dp(39)
                )
        );

        // Logo tengah.
        LinearLayout brand = vertical();
        brand.setGravity(Gravity.CENTER);

        TextView logo = label(
                "Z X",
                24,
                NEON,
                true
        );

        logo.setLetterSpacing(0.25f);
        brand.addView(logo);

        brand.addView(label(
                "BOOSTER ZAAX",
                7,
                WHITE,
                true
        ));

        LinearLayout.LayoutParams brandParams =
                new LinearLayout.LayoutParams(
                        0,
                        -2,
                        1
                );

        header.addView(brand, brandParams);

        // Drag panel lewat area logo.
        brand.setOnTouchListener(new View.OnTouchListener() {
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

        // Suhu perangkat.
        LinearLayout tempBox = vertical();
        tempBox.setGravity(Gravity.CENTER);
        tempBox.setPadding(dp(4), dp(3), dp(4), dp(3));
        tempBox.setBackground(shape(PANEL2, 25, NEON));

        tempBox.addView(label(
                "TEMP",
                7,
                MUTED,
                true
        ));

        tempValue = label(
                "--°",
                13,
                GREEN,
                true
        );

        tempBox.addView(tempValue);

        header.addView(
                tempBox,
                new LinearLayout.LayoutParams(
                        dp(49),
                        dp(39)
                )
        );

        // Minimize dan close di ujung kanan atas.
        LinearLayout controls = vertical();
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(dp(3), 0, 0, 0);

        LinearLayout controlRow = horizontal();
        controlRow.setGravity(Gravity.CENTER);

        TextView minimize = label(
                "−",
                18,
                NEON,
                true
        );

        minimize.setPadding(dp(4), 0, dp(4), 0);
        minimize.setOnClickListener(v -> minimizePanel());

        TextView close = label(
                "×",
                18,
                NEON,
                true
        );

        close.setPadding(dp(4), 0, dp(4), 0);
        close.setOnClickListener(v -> stopSelf());

        controlRow.addView(minimize);
        controlRow.addView(close);
        controls.addView(controlRow);

        header.addView(
                controls,
                new LinearLayout.LayoutParams(
                        dp(39),
                        dp(39)
                )
        );

        parent.addView(header);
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
                        dp(1), dp(2), dp(1), dp(2)
                );

                item.setBackground(shape(
                        PANEL,
                        9,
                        Color.rgb(0, 153, 178)
                ));

                TextView icon = label(
                        features[j][0],
                        15,
                        NEON,
                        true
                );

                TextView title = label(
                        name,
                        6,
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
                                dp(43),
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

            if (tempValue != null) {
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
                        tempValue.setText(
                                String.format(
                                        java.util.Locale.US,
                                        "%.1f°",
                                        temperature / 10f
                                )
                        );
                    } else {
                        tempValue.setText("--°");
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
                16,
                NEON,
                true
        );

        bubble.setBackground(shape(BG, 15, NEON));
        bubble.setPadding(
                dp(13), dp(8), dp(13), dp(8)
        );
        bubble.setElevation(dp(8));
        bubble.setOnClickListener(v -> showPanel());

        overlay.addView(
                bubble,
                new FrameLayout.LayoutParams(
                        -2,
                        -2,
                        Gravity.CENTER
                )
        );

        windowParams.width = dp(58);
        windowParams.height = dp(43);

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
        windowParams.height = dp(184);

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
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
