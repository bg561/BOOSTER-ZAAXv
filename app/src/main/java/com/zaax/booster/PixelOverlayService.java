
package com.zaax.booster;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

public class PixelOverlayService extends Service {

    public static final String ACTION_STOP =
            "com.zaax.booster.STOP_PIXEL_EFFECT";

    private static final String CHANNEL =
            "zaax_pixel_effect";

    private WindowManager windowManager;
    private View pixelView;

    @Override
    public void onCreate() {
        super.onCreate();

        createNotification();

        Notification notification =
                new Notification.Builder(this, CHANNEL)
                        .setContentTitle("ZAAX GRAPHIC MC")
                        .setContentText("Transparent mode active")
                        .setSmallIcon(android.R.drawable.ic_menu_view)
                        .setOngoing(true)
                        .build();

        startForeground(2001, notification);

        windowManager = (WindowManager)
                getSystemService(WINDOW_SERVICE);
    }

    @Override
    public int onStartCommand(
            Intent intent, int flags, int startId) {

        if (intent != null &&
                ACTION_STOP.equals(intent.getAction())) {
            stopEffect();
            return START_NOT_STICKY;
        }

        if (pixelView == null) {
            pixelView = new View(this);
            pixelView.setBackgroundColor(Color.TRANSPARENT);
            pixelView.setAlpha(1f);

            WindowManager.LayoutParams params =
                    new WindowManager.LayoutParams(
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.MATCH_PARENT,
                            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                    | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                            PixelFormat.TRANSLUCENT
                    );

            params.gravity = Gravity.TOP | Gravity.START;

            try {
                windowManager.addView(pixelView, params);
            } catch (Exception e) {
                pixelView = null;
                stopSelf();
            }
        }

        return START_NOT_STICKY;
    }

    private void createNotification() {
        if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.O) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL,
                            "ZAAX Graphic MC",
                            NotificationManager.IMPORTANCE_LOW
                    );

            NotificationManager manager =
                    getSystemService(NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    private void stopEffect() {
        removeOverlay();
        stopForeground(true);
        stopSelf();
    }

    private void removeOverlay() {
        if (pixelView != null && windowManager != null) {
            try {
                windowManager.removeView(pixelView);
            } catch (Exception ignored) {
            }

            pixelView = null;
        }
    }

    @Override
    public void onDestroy() {
        removeOverlay();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
