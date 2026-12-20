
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

    private final int BG = Color.rgb(5, 12, 20);
    private final int PANEL = Color.rgb(9, 23, 34);
    private final int PANEL2 = Color.rgb(13, 35, 47);
    private final int NEON = Color.rgb(20, 231, 195);
    private final int WHITE = Color.rgb(235, 248, 245);
    private final int MUTED = Color.rgb(139, 169, 161);

    private WindowManager wm;
    private FrameLayout panelRoot;
    private LinearLayout mainPanel;

    private TextView ramValue;
    private TextView cpuValue;
    private TextView fpsValue;
    private TextView statusText;
    private TextView sideTab;

    private WindowManager.LayoutParams panelParams;
    private WindowManager.LayoutParams tabParams;

    private boolean panelAdded;
    private boolean tabAdded;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable updater = new Runnable() {
        @Override
        public void run() {
            updateMetrics();
            if (panelAdded || tabAdded) {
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

        createPanel();
        createSideTab();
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

    private int getOverlayType() {
        if (Build.VERSION.SDK_INT >= 26) {
            return WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        }
        return WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void createPanel() {

        panelRoot = new FrameLayout(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);

        mainPanel = vertical();
        mainPanel.setPadding(
                dp(10), dp(8), dp(10), dp(8)
        );
        mainPanel.setBackground(shape(BG, 19, NEON));
        mainPanel.setElevation(dp(10));

        buildHeader();
        buildMonitorArea();
        buildCatalog();

        scroll.addView(
                mainPanel,
                new ScrollView.LayoutParams(-1, -2)
        );

        panelRoot.addView(
                scroll,
                new FrameLayout.LayoutParams(-1, -1)
        );

        int screenWidth = getResources()
                .getDisplayMetrics().widthPixels;

        int screenHeight = getResources()
                .getDisplayMetrics().heightPixels;

        int width = (int) (screenWidth * 0.94f);
        int height = (int) (screenHeight * 0.54f);

        panelParams = new WindowManager.LayoutParams(
                width,
                height,
                getOverlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
        );

        panelParams.gravity = Gravity.CENTER;
    }

    private void buildHeader() {

        LinearLayout header = horizontal();
        header.setPadding(0, 0, 0, dp(7));

        LinearLayout brand = vertical();

        TextView logo = label("ZAAX", 21, NEON, true);
        logo.setGravity(Gravity.LEFT);
        logo.setLetterSpacing(0.15f);

        TextView subtitle = label(
                "ULTIMATE GAMING PANEL V2",
                8,
                WHITE,
                true
        );
        subtitle.setGravity(Gravity.LEFT);

        brand.addView(logo);
        brand.addView(subtitle);

        header.addView(
                brand,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        header.addView(
                label("● LIVE", 8, NEON, true)
        );

        TextView minimize = label("－", 19, NEON, true);
        minimize.setBackground(shape(PANEL2, 30, NEON));
        minimize.setPadding(dp(9), dp(2), dp(9), dp(2));
        minimize.setOnClickListener(v -> hidePanel());

        LinearLayout.LayoutParams minParams =
                new LinearLayout.LayoutParams(-2, -2);
        minParams.setMargins(dp(7), 0, 0, 0);
        header.addView(minimize, minParams);

        TextView power = label("⏻", 19, WHITE, true);
        power.setBackground(shape(PANEL2, 30, NEON));
        power.setPadding(dp(9), dp(2), dp(9), dp(2));
        power.setOnClickListener(v -> stopSelf());

        LinearLayout.LayoutParams powerParams =
                new LinearLayout.LayoutParams(-2, -2);
        powerParams.setMargins(dp(5), 0, 0, 0);
        header.addView(power, powerParams);

        mainPanel.addView(header);

        header.setOnTouchListener(new View.OnTouchListener() {
            float startX;
            float startY;
            int originalX;
            int originalY;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                switch (event.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        startX = event.getRawX();
                        startY = event.getRawY();
                        originalX = panelParams.x;
                        originalY = panelParams.y;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        panelParams.x = originalX
                                + (int) (event.getRawX() - startX);
                        panelParams.y = originalY
                                + (int) (event.getRawY() - startY);

                        try {
                            if (panelAdded) {
                                wm.updateViewLayout(panelRoot, panelParams);
                            }
                        } catch (Exception ignored) {
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void buildMonitorArea() {

        LinearLayout area = horizontal();
        area.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout left = quickColumn(new String[][]{
                {"↕", "Drag"},
                {"♨", "Suhu Alert"},
                {"◎", "Sensitivitas"},
                {"▧", "Resolusi"},
                {"⊙", "Crosshair"},
                {"▥", "Monitor"}
        });

        LinearLayout center = vertical();
        center.setGravity(Gravity.CENTER);
        center.setPadding(dp(5), dp(8), dp(5), dp(8));
        center.setBackground(shape(PANEL2, 16, NEON));

        center.addView(
                label("FPS MONITOR", 9, NEON, true)
        );

        fpsValue = label("--", 29, WHITE, true);
        center.addView(fpsValue);

        center.addView(
                label("GAME FPS UNAVAILABLE", 7, MUTED, false)
        );

        space(center, 5);

        ramValue = label("RAM --", 10, NEON, true);
        cpuValue = label("CPU N/A", 10, NEON, true);

        center.addView(ramValue);
        center.addView(cpuValue);

        LinearLayout right = quickColumn(new String[][]{
                {"⌘", "Macro"},
                {"⌁", "Network"},
                {"⚡", "Turbo"},
                {"↻", "Refresh Rate"},
                {"▤", "Clean RAM"},
                {"↓", "Stable Aim"}
        });

        area.addView(
                left,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        LinearLayout.LayoutParams centerParams =
                new LinearLayout.LayoutParams(0, -2, 1);

        centerParams.setMargins(dp(5), 0, dp(5), 0);

        area.addView(center, centerParams);

        area.addView(
                right,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        mainPanel.addView(area);
    }

    private LinearLayout quickColumn(String[][] items) {

        LinearLayout column = vertical();

        for (String[] item : items) {

            LinearLayout button = horizontal();
            button.setGravity(Gravity.CENTER);
            button.setBackground(shape(PANEL, 10, NEON));
            button.setPadding(dp(2), dp(3), dp(2), dp(3));

            TextView icon = label(item[0], 15, NEON, true);
            TextView name = label(item[1], 8, WHITE, true);

            button.addView(icon);

            LinearLayout.LayoutParams nameParams =
                    new LinearLayout.LayoutParams(-2, -2);
            nameParams.setMargins(dp(4), 0, 0, 0);

            button.addView(name, nameParams);

            String feature = item[1];
            button.setOnClickListener(
                    v -> featureAction(feature)
            );

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(-1, dp(34));

            params.setMargins(dp(2), dp(2), dp(2), dp(2));

            column.addView(button, params);
        }

        return column;
    }

    private void buildCatalog() {

        LinearLayout heading = horizontal();

        TextView title = label(
                "KATALOG FITUR",
                10,
                NEON,
                true
        );
        title.setGravity(Gravity.LEFT);

        heading.addView(
                title,
                new LinearLayout.LayoutParams(0, -2, 1)
        );

        heading.addView(
                label("ZAAX V2", 8, MUTED, true)
        );

        LinearLayout.LayoutParams headingParams =
                new LinearLayout.LayoutParams(-1, -2);
        headingParams.setMargins(0, dp(8), 0, dp(5));

        mainPanel.addView(heading, headingParams);

        addGrid(mainPanel, new String[][]{
                {"⌘", "Macro"},
                {"⚙", "Pengaturan"},
                {"◎", "Sensitivitas"},
                {"▧", "Resolusi"},
                {"⊙", "Crosshair"},
                {"▥", "Monitor"},
                {"↗", "Ke Aplikasi"},
                {"⏻", "Matikan"},
                {"⚡", "Turbo"},
                {"60", "Refresh Rate"},
                {"▤", "Clean RAM"},
                {"▣", "Rekam"},
                {"▧", "Screenshot"},
                {"↕", "Drag"},
                {"♨", "Suhu Alert"},
                {"⌁", "Network"},
                {"↓", "Stable Aim"},
                {"◷", "Timer"}
        });

        statusText = label(
                "ZAAX × ALBY • GAMING SESSION",
                8,
                NEON,
                true
        );

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(-1, -2);
        statusParams.setMargins(0, dp(7), 0, dp(2));

        mainPanel.addView(statusText, statusParams);
    }

    private void addGrid(
            LinearLayout parent,
            String[][] items
    ) {

        for (int i = 0; i < items.length; i += 6) {

            LinearLayout row = horizontal();

            for (int j = i; j < Math.min(i + 6, items.length); j++) {

                String iconText = items[j][0];
                String name = items[j][1];

                LinearLayout item = vertical();
                item.setGravity(Gravity.CENTER);
                item.setBackground(shape(PANEL, 9, NEON));
                item.setPadding(dp(2), dp(3), dp(2), dp(3));

                item.addView(
                        label(iconText, 15, NEON, true)
                );

                item.addView(
                        label(name, 7, WHITE, true)
                );

                item.setOnClickListener(
                        v -> featureAction(name)
                );

                LinearLayout.LayoutParams params =
                        new LinearLayout.LayoutParams(0, dp(43), 1);

                params.setMargins(dp(2), dp(2), dp(2), dp(2));

                row.addView(item, params);
            }

            parent.addView(row);
        }
    }

    private void createSideTab() {

        sideTab = label("ZX", 12, NEON, true);
        sideTab.setBackground(shape(BG, 12, NEON));
        sideTab.setPadding(
                dp(9), dp(13), dp(9), dp(13)
        );
        sideTab.setElevation(dp(10));
        sideTab.setOnClickListener(v -> showPanel());

        tabParams = new WindowManager.LayoutParams(
                -2,
                -2,
                getOverlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
        );

        tabParams.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
    }

    private void showPanel() {
        try {
            if (!panelAdded) {
                wm.addView(panelRoot, panelParams);
                panelAdded = true;
            }

            if (tabAdded) {
                wm.removeView(sideTab);
                tabAdded = false;
            }
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "ZAAX PANEL ERROR",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void hidePanel() {
        try {
            if (panelAdded) {
                wm.removeView(panelRoot);
                panelAdded = false;
            }

            if (!tabAdded) {
                wm.addView(sideTab, tabParams);
                tabAdded = true;
            }
        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "ZAAX TAB ERROR",
                    Toast.LENGTH_SHORT
            ).show();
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
                        "Kelola aplikasi melalui pengaturan Android."
                );
                break;

            case "Macro":
            case "Stable Aim":
                statusText.setText(
                        name + " hanya informasi, bukan fitur cheat."
                );
                break;

            case "Screenshot":
            case "Rekam":
                statusText.setText(
                        "Gunakan fitur bawaan Android."
                );
                break;

            case "Network":
                statusText.setText(
                        "Pantau koneksi melalui ZAAX."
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

                if (info.totalMem > 0) {
                    long used = info.totalMem - info.availMem;

                    int percent = (int) (
                            used * 100 / info.totalMem
                    );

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

    private int dp(float value) {
        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    @Override
    public void onDestroy() {

        handler.removeCallbacksAndMessages(null);

        try {
            if (wm != null) {
                if (panelAdded && panelRoot != null) {
                    wm.removeView(panelRoot);
                }

                if (tabAdded && sideTab != null) {
                    wm.removeView(sideTab);
                }
            }
        } catch (Exception ignored) {
        }

        panelAdded = false;
        tabAdded = false;
        panelRoot = null;
        sideTab = null;

        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
