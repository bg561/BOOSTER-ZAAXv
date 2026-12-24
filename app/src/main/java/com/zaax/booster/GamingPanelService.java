
package com.zaax.booster;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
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
import android.widget.HorizontalScrollView;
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
    private WindowManager.LayoutParams windowParams;

    private FrameLayout overlay;
    private ShieldPanel shield;

    private TextView cpuValue;
    private TextView ramValue;
    private TextView statusText;

    private int panelWidth;
    private int panelHeight;

    private boolean minimized = false;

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

        panelWidth = screenWidth - dp(8);
        panelHeight = dp(190);

        overlay = new FrameLayout(this);

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        windowParams = new WindowManager.LayoutParams(
                panelWidth,
                panelHeight,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
        );

        windowParams.gravity =
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;

        windowParams.y = dp(5);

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

    // Bentuk panel ZX dengan sisi miring.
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

            detail.setColor(Color.argb(100, 0, 224, 247));
            detail.setStyle(Paint.Style.STROKE);
            detail.setStrokeWidth(dp(1));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);

            float w = getWidth();
            float h = getHeight();

            float cut = dp(28);
            float top = dp(12);

            path.reset();

            path.moveTo(cut, top);
            path.lineTo(w - cut, top);
            path.lineTo(w - dp(8), dp(35));
            path.lineTo(w, h * 0.52f);
            path.lineTo(w - dp(20), h - dp(4));
            path.lineTo(dp(20), h - dp(4));
            path.lineTo(0, h * 0.52f);
            path.lineTo(dp(8), dp(35));
            path.close();

            canvas.drawPath(path, fill);
            canvas.drawPath(path, border);

            // Garis aksen futuristik ZX.
            canvas.drawLine(
                    dp(45), dp(17),
                    dp(95), dp(17),
                    detail
            );

            canvas.drawLine(
                    w - dp(95), dp(17),
                    w - dp(45), dp(17),
                    detail
            );

            canvas.drawLine(
                    dp(35), h - dp(9),
                    w - dp(35), h - dp(9),
                    detail
            );

            canvas.drawCircle(
                    w / 2f,
                    dp(12),
                    dp(2),
                    border
            );
        }
    }

    private void showPanel() {
        if (overlay == null || wm == null) return;

        minimized = false;
        overlay.removeAllViews();

        shield = new ShieldPanel();

        LinearLayout content = vertical();
        content.setPadding(
                dp(25), dp(17), dp(25), dp(10)
        );

        buildHeader(content);
        addSpace(content, 7);
        buildFeatureNavigation(content);
        addSpace(content, 5);

        statusText = label(
                "ZX  /  GAME CORNER",
                8,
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
                        panelHeight,
                        Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                )
        );

        attachOverlay();
        updateMetrics();

        // Animasi naik perlahan dari bawah layar.
        shield.setTranslationY(dp(210));
        shield.animate()
                .translationY(0)
                .setDuration(650)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void buildHeader(LinearLayout parent) {
        LinearLayout header = horizontal();
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout cpuBox = vertical();
        cpuBox.setGravity(Gravity.CENTER);
        cpuBox.setPadding(dp(7), dp(3), dp(7), dp(3));
        cpuBox.setBackground(shape(PANEL2, 20, NEON));

        cpuBox.addView(label(
                "CPU",
                7,
                MUTED,
                true
        ));

        cpuValue = label(
                "N/A",
                12,
                GREEN,
                true
        );

        cpuBox.addView(cpuValue);

        header.addView(
                cpuBox,
                new LinearLayout.LayoutParams(
                        dp(54),
                        dp(37)
                )
        );

        LinearLayout brand = vertical();
        brand.setGravity(Gravity.CENTER);

        TextView logo = label(
                "Z X",
                25,
                NEON,
                true
        );

        logo.setLetterSpacing(0.25f);
        brand.addView(logo);

        brand.addView(label(
                "ZAAX PERFORMANCE",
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

        LinearLayout ramBox = vertical();
        ramBox.setGravity(Gravity.CENTER);
        ramBox.setPadding(dp(7), dp(3), dp(7), dp(3));
        ramBox.setBackground(shape(PANEL2, 20, NEON));

        ramBox.addView(label(
                "RAM",
                7,
                MUTED,
                true
        ));

        ramValue = label(
                "--%",
                12,
                NEON,
                true
        );

        ramBox.addView(ramValue);

        header.addView(
                ramBox,
                new LinearLayout.LayoutParams(
                        dp(54),
                        dp(37)
                )
        );

        LinearLayout controls = vertical();
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(dp(4), 0, 0, 0);

        LinearLayout controlRow = horizontal();

        TextView minimize = label(
                "−",
                17,
                NEON,
                true
        );

        minimize.setPadding(dp(4), 0, dp(4), 0);
        minimize.setOnClickListener(v -> minimizePanel());

        TextView close = label(
                "×",
                17,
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
                        dp(37)
                )
        );

        // Geser panel lewat area logo.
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
                                initialY - (int) (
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

        parent.addView(header);
    }

    // Navigasi fitur horizontal yang bisa digeser.
    private void buildFeatureNavigation(LinearLayout parent) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setFillViewport(false);

        LinearLayout items = horizontal();
        items.setGravity(Gravity.CENTER_VERTICAL);

        for (String[] feature : features) {
            final String name = feature[1];

            LinearLayout item = vertical();
            item.setGravity(Gravity.CENTER);
            item.setPadding(
                    dp(5), dp(5), dp(5), dp(5)
            );
            item.setBackground(shape(
                    PANEL,
                    10,
                    Color.rgb(0, 145, 175)
            ));

            TextView icon = label(
                    feature[0],
                    19,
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
                            dp(86),
                            dp(57)
                    );

            params.setMargins(
                    dp(3), dp(2), dp(3), dp(2)
            );

            items.addView(item, params);
        }

        scroll.addView(items);
        parent.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(62)
                )
        );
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

            // CPU load game tidak tersedia dari API umum.
            if (cpuValue != null) {
                cpuValue.setText("N/A");
            }

        } catch (Exception ignored) {
        }
    }

    private void minimizePanel() {
        if (overlay == null || wm == null) return;

        minimized = true;

        if (shield != null) {
            shield.animate()
                    .translationY(dp(220))
                    .setDuration(250)
                    .withEndAction(() -> showBubble())
                    .start();
        } else {
            showBubble();
        }
    }

    private void showBubble() {
        if (overlay == null || wm == null) return;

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
        windowParams.height = panelHeight;
        windowParams.gravity =
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;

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
        shield = null;

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
