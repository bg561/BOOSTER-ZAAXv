
package com.zaax.booster;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Handler;
import android.speech.tts.TextToSpeech;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.Locale;

public class SplashActivity extends Activity {

    private final Handler handler = new Handler();

    private ToneGenerator tone;
    private TextToSpeech tts;
    private boolean soundReady = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(0xFF090909);
        getWindow().setNavigationBarColor(0xFF090909);

        setContentView(R.layout.activity_splash);

        ImageView logo = findViewById(R.id.splash_logo);
        TextView title = findViewById(R.id.splash_title);
        TextView subtitle = findViewById(R.id.splash_subtitle);
        TextView creator = findViewById(R.id.splash_creator);

        Animation zoom = AnimationUtils.loadAnimation(
                this, R.anim.zaax_zoom_in);

        Animation fade = AnimationUtils.loadAnimation(
                this, R.anim.zaax_fade_in);

        Animation bounce = AnimationUtils.loadAnimation(
                this, R.anim.zaax_bounce);

        logo.startAnimation(zoom);

        handler.postDelayed(() -> {
            title.startAnimation(bounce);
            subtitle.startAnimation(fade);
            creator.startAnimation(fade);
        }, 700);

        startZaaxSound();

        handler.postDelayed(() -> {
            startActivity(new Intent(
                    SplashActivity.this,
                    MainActivity.class));

            overridePendingTransition(
                    android.R.anim.fade_in,
                    android.R.anim.fade_out);

            finish();
        }, 4500);
    }

    private void startZaaxSound() {
        try {
            tone = new ToneGenerator(
                    AudioManager.STREAM_MUSIC, 90);

            tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 250);

            handler.postDelayed(() -> {
                if (tone != null) {
                    tone.startTone(
                            ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,
                            350);
                }
            }, 300);

        } catch (Exception ignored) {
        }

        try {
            tts = new TextToSpeech(
                    getApplicationContext(), status -> {

                if (status == TextToSpeech.SUCCESS) {
                    int result = tts.setLanguage(
                            new Locale("id", "ID"));

                    if (result == TextToSpeech.LANG_MISSING_DATA ||
                            result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(Locale.US);
                    }

                    tts.setSpeechRate(0.85f);
                    tts.setPitch(0.75f);

                    handler.postDelayed(() -> {
                        if (!isFinishing() && tts != null) {
                            tts.speak(
                                    "ZAAX!",
                                    TextToSpeech.QUEUE_FLUSH,
                                    null,
                                    "ZAAX_INTRO");
                        }
                    }, 850);
                }
            });

        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        if (tone != null) {
            tone.stopTone();
            tone.release();
            tone = null;
        }

        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }

        super.onDestroy();
    }
}
