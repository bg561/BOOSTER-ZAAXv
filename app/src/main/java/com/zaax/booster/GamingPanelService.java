
package com.zaax.booster;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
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
    private final int PANEL = Color.rgb(7, 23, 32);
    private final int PANEL2 = Color.rgb(10, 34, 44);
    private final int NEON = Color.rgb(20, 231, 195);
    private final int WHITE = Color.rgb(235, 248, 245);
    private final int MUTED = Color.rgb(139, 169, 161);

    private WindowManager wm;
    private FrameLayout root;
    private TextView ramValue;
    private TextView cpuValue;
    private TextView fpsValue;
    private TextView statusText;
    private LinearLayout catalog;
    private TextView menuButton;
    private TextView miniBubble;

    private boolean catalogOpen = false;
    private boolean minimized = false;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable updater = new Runnable() {
        @Override
        public void run() {
            updateMetrics();

            if (root != null || miniBubble != null) {
                handler.postDelayed(this, 2000);
            }
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();

        createChannel();

        Notification notification = new Notification.Builder(this, CHANNEL)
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

        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            stopSelf();
            return;
        }

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);

        showPanel();
        handler.post(updater);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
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

    private GradientDrawable shape(int color, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        view.setTypeface(
                Typeface.DEFAULT,
                bold ? Typeface.BOLD : Typeface.NORMAL
        );
        return view;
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
        if (root != null) return;

        removeBubble();
        minimized = false;

        root = new FrameLayout(this);
        root.setBackground(shape(BG, 19, NEON));
        root.setElevation(dp(12));

        LinearLayout content = vertical();
        content.setPadding(dp(10), dp(7), dp(10), dp(5));

        FrameLayout.LayoutParams contentParams =
                new FrameLayout.LayoutParams(-1, -2);

        root.addView(content, contentParams);

        buildHeader(content);
        buildMainArea(content);
        buildMenuButton(content);
        buildCatalog(content);

        int width = WindowManager.LayoutParams.MATCH_PARENT;
        int height = WindowManager.LayoutParams.WRAP_CONTENT;

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params =
                new WindowManager.LayoutParams(
                        width,
                        height,
                        type,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                        PixelFormat.TRANSLUCENT
                );

        params.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        params.y = dp(20);

        try {
            wm.addView(root, params);
        } catch (Exception e) {
            root = null;
            stopSelf();
        }
    }

    private void buildHeader(LinearLayout parent) {
        LinearLayout header = horizontal();

        TextView logo = text("Z A A X", 20, NEON, true);
        logo.setGravity(Gravity.LEFT);
        logo.setLetterSpacing(0.14f);

        header.addView(logo,
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView live = text("● LIVE", 9, NEON, true);
        header.addView(live);

        TextView minimize = text("—", 22, NEON, true);
        minimize.setBackground(shape(PANEL2, 30, NEON));
        minimize.setPadding(dp(12), 0, dp(12), 0);

        LinearLayout.LayoutParams minParams =
                new LinearLayout.LayoutParams(-2, dp(34));
        minParams.setMargins(dp(8), 0, dp(5), 0);

        header.addView(minimize, minParams);
        minimize.setOnClickListener(v -> minimizePanel());

        TextView close = text("×", 23, NEON, true);
        close.setBackground(shape(PANEL2, 30, NEON));
        close.setPadding(dp(10), 0, dp(10), 0);

        header.addView(close,
                new LinearLayout.LayoutParams(-2, dp(34)));

        close.setOnClickListener(v -> stopSelf());

        parent.addView(header);

        TextView subtitle = text(
                "ULTIMATE GAMING PANEL V2",
                8,
                WHITE,
                true
        );
        subtitle.setGravity(Gravity.LEFT);
        parent.addView(subtitle);

        space(parent, 8);
    }

    private void buildMainArea(LinearLayout parent) {
        LinearLayout body = horizontal();
        body.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout left = vertical();
        LinearLayout center = vertical();
        LinearLayout right = vertical();

        String[][] leftItems = {
                {"↕", "Drag"},
                {"♨", "Suhu"},
                {"◎", "Sensitivitas"},
                {"▧", "Resolusi"},
                {"⊙", "Crosshair"},
                {"▥", "Monitor"}
        };

        String[][] rightItems = {
                {"⌘", "Macro"},
                {"⌁", "Network"},
                {"ϟ", "Turbo"},
                {"↻", "Refresh"},
                {"▤", "Clean RAM"},
                {"↓", "Stable Aim"}
        };

        buildSideGrid(left, leftItems);
        buildSideGrid(right, rightItems);
        buildMonitor(center);

        body.addView(left,
                new LinearLayout.LayoutParams(0, -2, 1.15f));

        LinearLayout.LayoutParams centerParams =
                new LinearLayout.LayoutParams(0, -2, 0.9f);
        centerParams.setMargins(dp(5), 0, dp(5), 0);

        body.addView(center, centerParams);

        body.addView(right,
                new LinearLayout.LayoutParams(0, -2, 1.15f));

        parent.addView(body);
    }

    private void buildSideGrid(
            LinearLayout parent,
            String[][] items
    ) {
        for (int i = 0; i < items.length; i += 3) {
            LinearLayout row = horizontal();

            for (int j = i; j < Math.min(i + 3, items.length); j++) {
                String icon = items[j][0];
                String name = items[j][1];

                LinearLayout tile = vertical();
                tile.setGravity(Gravity.CENTER);
                tile.setPadding(dp(1), dp(2), dp(1), dp(2));

                TextView symbol = text(icon, 18, NEON, true);
                symbol.setBackground(new HexDrawable(NEON, PANEL));
                tile.addView(symbol,
                        new LinearLayout.LayoutParams(dp(39), dp(36)));

                TextView title = text(name, 8, WHITE, true);
                title.setMaxLines(1);
                tile.addView(title);

                tile.setOnClickListener(v -> featureAction(name));

                row.addView(tile,
                        new LinearLayout.LayoutParams(0, dp(58), 1));
            }

            parent.addView(row);
        }
    }

    private void buildMonitor(LinearLayout parent) {
        LinearLayout monitor = vertical();
        monitor.setGravity(Gravity.CENTER);
        monitor.setPadding(dp(3), dp(8), dp(3), dp(8));
        monitor.setBackground(shape(PANEL2, 100, NEON));

        monitor.addView(text("FPS", 9, MUTED, true));

        fpsValue = text("--", 30, WHITE, true);
        monitor.addView(fpsValue);

        monitor.addView(text("GAME FPS", 7, MUTED, false));

        space(monitor, 5);

        ramValue = text("RAM --", 10, NEON, true);
        cpuValue = text("CPU N/A", 10, NEON, true);

        monitor.addView(ramValue);
        monitor.addView(cpuValue);

        parent.addView(monitor,
                new LinearLayout.LayoutParams(-1, dp(132)));
    }

    private void buildMenuButton(LinearLayout parent) {
        LinearLayout holder = horizontal();
        holder.setGravity(Gravity.CENTER);
        holder.setPadding(0, dp(5), 0, dp(2));

        menuButton = text("⠿", 23, NEON, true);
        menuButton.setBackground(shape(PANEL2, 12, NEON));
        menuButton.setPadding(dp(18), dp(1), dp(18), dp(1));

        menuButton.setOnClickListener(v -> toggleCatalog());

        holder.addView(menuButton,
                new LinearLayout.LayoutParams(-2, dp(32)));

        parent.addView(holder);
    }

    private void buildCatalog(LinearLayout parent) {
        catalog = vertical();
        catalog.setVisibility(View.GONE);
        catalog.setPadding(dp(4), dp(7), dp(4), dp(4));
        catalog.setBackground(shape(PANEL, 12, NEON));

        TextView title = text(
                "KATALOG FITUR ZAAX",
                10,
                NEON,
                true
        );
        title.setGravity(Gravity.LEFT);
        catalog.addView(title);

        space(catalog, 5);

        String[][] items = {
                {"⌘", "Macro"},
                {"⚙", "Pengaturan"},
                {"◎", "Sensitivitas"},
                {"▧", "Resolusi"},
                {"⊙", "Crosshair"},
                {"▥", "Monitor"},
                {"↗", "Ke Aplikasi"},
                {"⏻", "Matikan"},
                {"ϟ", "Turbo"},
                {"60", "Refresh Rate"},
                {"▤", "Clean RAM"},
                {"▣", "Rekam"},
                {"▧", "Screenshot"},
                {"↕", "Drag"},
                {"♨", "Suhu Alert"},
                {"⌁", "Network"},
                {"◉", "Blok Notif"},
                {"◷", "Timer"},
                {"↓", "Stable Aim"}
        };

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout grid = vertical();

        for (int i = 0; i < items.length; i += 6) {
            LinearLayout row = horizontal();

            for (int j = i; j < Math.min(i + 6, items.length); j++) {
                String icon = items[j][0];
                String name = items[j][1];

                LinearLayout tile = vertical();
                tile.setGravity(Gravity.CENTER);
                tile.setPadding(dp(1), dp(4), dp(1), dp(4));

                TextView symbol = text(icon, 16, NEON, true);
                symbol.setBackground(new HexDrawable(NEON, PANEL2));

                tile.addView(symbol,
                        new LinearLayout.LayoutParams(dp(34), dp(31)));

                TextView label = text(name, 7, WHITE, true);
                label.setMaxLines(1);
                tile.addView(label);

                tile.setOnClickListener(v -> featureAction(name));

                row.addView(tile,
                        new LinearLayout.LayoutParams(0, dp(54), 1));
            }

            grid.addView(row);
        }

        scroll.addView(grid);

        catalog.addView(scroll,
                new LinearLayout.LayoutParams(-1, dp(112)));

        statusText = text(
                "ZAAX × ALBY  •  READY",
                9,
                NEON,
                true
        );

        catalog.addView(statusText);

        parent.addView(catalog);
    }

    private void toggleCatalog() {
        if (catalog == null) return;

        catalogOpen = !catalogOpen;

        catalog.setVisibility(
                catalogOpen ? View.VISIBLE : View.GONE
        );

        if (menuButton != null) {
            menuButton.setText(catalogOpen ? "×" : "⠿");
        }

        updateWindowSize();
    }

    private void updateWindowSize() {
        if (root == null || wm == null) return;

        try {
            WindowManager.LayoutParams params =
                    (WindowManager.LayoutParams) root.getLayoutParams();

            params.height = WindowManager.LayoutParams.WRAP_CONTENT;
            wm.updateViewLayout(root, params);
        } catch (Exception ignored) {
        }
    }

    private void minimizePanel() {
        if (root == null) return;

        try {
            wm.removeView(root);
        } catch (Exception ignored) {
        }

        root = null;
        catalog = null;
        menuButton = null;
        minimized = true;

        showBubble();
    }

    private void showBubble() {
        if (miniBubble != null) return;

        miniBubble = text("ZX", 16, NEON, true);
        miniBubble.setBackground(shape(BG, 50, NEON));
        miniBubble.setElevation(dp(10));

        miniBubble.setOnClickListener(v -> {
            removeBubble();
            showPanel();
        });

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams params =
                new WindowManager.LayoutParams(
                        dp(55),
                        dp(55),
                        type,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                        PixelFormat.TRANSLUCENT
                );

        params.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        params.x = dp(5);

        try {
            wm.addView(miniBubble, params);
        } catch (Exception e) {
            miniBubble = null;
            stopSelf();
        }
    }

    private void removeBubble() {
        if (miniBubble != null) {
            try {
                wm.removeView(miniBubble);
            } catch (Exception ignored) {
            }

            miniBubble = null;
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
                showStatus("Gunakan pengelola aplikasi Android untuk RAM.");
                break;

            case "Macro":
            case "Stable Aim":
                showStatus(name + " hanya informasi. Tidak menjalankan cheat.");
                break;

            case "Screenshot":
            case "Rekam":
                showStatus("Gunakan fitur rekam bawaan Android.");
                break;

            case "Network":
                showStatus("Pantau koneksi melalui fitur ZAAX.");
                break;

            case "Suhu":
            case "Suhu Alert":
                showStatus("Pemantauan suhu perangkat.");
                break;

            default:
                showStatus(name + " • ZAAX CONTROL");
                break;
        }

        Toast.makeText(
                this,
                name + " • ZAAX",
                Toast.LENGTH_SHORT
        ).show();
    }

    private void showStatus(String message) {
        if (statusText != null) {
            statusText.setText(message);
        }
    }

    private void updateMetrics() {
        try {
            ActivityManager manager =
                    (ActivityManager) getSystemService(ACTIVITY_SERVICE);

            if (manager != null && ramValue != null) {
                ActivityManager.MemoryInfo info =
                        new ActivityManager.MemoryInfo();

                manager.getMemoryInfo(info);

                if (info.totalMem > 0) {
                    long used = info.totalMem - info.availMem;
                    int percent = (int) (used * 100 / info.totalMem);

                    ramValue.setText("RAM " + percent + "%");
                }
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

    private void space(LinearLayout parent, int height) {
        View view = new View(this);

        parent.addView(
                view,
                new LinearLayout.LayoutParams(1, dp(height))
        );
    }

    private class HexDrawable extends Drawable {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final int borderColor;
        private final int fillColor;

        HexDrawable(int borderColor, int fillColor) {
            this.borderColor = borderColor;
            this.fillColor = fillColor;
        }

        @Override
        public void draw(Canvas canvas) {
            float w = getBounds().width();
            float h = getBounds().height();

            path.reset();
            path.moveTo(w * 0.25f, 0);
            path.lineTo(w * 0.75f, 0);
            path.lineTo(w, h * 0.5f);
            path.lineTo(w * 0.75f, h);
            path.lineTo(w * 0.25f, h);
            path.lineTo(0, h * 0.5f);
            path.close();

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(fillColor);
            canvas.drawPath(path, paint);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1.3f));
            paint.setColor(borderColor);
            canvas.drawPath(path, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        if (wm != null) {
            if (root != null) {
                try {
                    wm.removeView(root);
                } catch (Exception ignored) {
                }
            }

            removeBubble();
        }

        root = null;
        catalog = null;
        miniBubble = null;

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
