
package com.zaax.booster;

import android.app.Activity;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

public class SplashActivity extends Activity {

    private final Handler handler = new Handler();

    private AudioTrack thunderTrack;
    private MediaPlayer monsterPlayer;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        getWindow().setStatusBarColor(0xFF000000);
        getWindow().setNavigationBarColor(0xFF000000);

        setContentView(R.layout.activity_splash);

        ImageView logo = findViewById(R.id.splash_logo);
        TextView title = findViewById(R.id.splash_title);
        TextView subtitle = findViewById(R.id.splash_subtitle);
        TextView creator = findViewById(R.id.splash_creator);

        // LOGO ZOOM IN SEKALI
        Animation zoom = AnimationUtils.loadAnimation(
                this, R.anim.zaax_zoom_in
        );
        logo.startAnimation(zoom);

        // JUDUL BOUNCE
        handler.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;

            title.setVisibility(View.VISIBLE);

            Animation bounce = AnimationUtils.loadAnimation(
                    this, R.anim.zaax_bounce
            );
            title.startAnimation(bounce);

        }, 700);

        // SUBTITLE FADE IN
        handler.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;

            subtitle.setVisibility(View.VISIBLE);

            Animation fade = AnimationUtils.loadAnimation(
                    this, R.anim.zaax_fade_in
            );
            subtitle.startAnimation(fade);

        }, 1200);

        // ZAAX X ALBY FADE IN
        handler.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;

            creator.setVisibility(View.VISIBLE);

            Animation fade = AnimationUtils.loadAnimation(
                    this, R.anim.zaax_fade_in
            );
            creator.startAnimation(fade);

        }, 1700);

        handler.postDelayed(this::startThunderSound, 250);
        handler.postDelayed(this::startMonsterVoice, 550);

        // MASUK DASHBOARD
        handler.postDelayed(() -> {
            if (isFinishing() || isDestroyed()) return;

            startActivity(new Intent(
                    SplashActivity.this,
                    MainActivity.class
            ));

            overridePendingTransition(
                    android.R.anim.fade_in,
                    android.R.anim.fade_out
            );

            finish();

        }, 6500);
    }

    private void startMonsterVoice() {
        if (isFinishing() || isDestroyed()) return;

        try {
            releaseMonster();

            monsterPlayer = MediaPlayer.create(
                    this, R.raw.zaax_monster
            );

            if (monsterPlayer != null) {
                monsterPlayer.setVolume(1f, 1f);
                monsterPlayer.setOnCompletionListener(
                        player -> releaseMonster()
                );
                monsterPlayer.start();
            }
        } catch (Exception e) {
            releaseMonster();
        }
    }

    private void startThunderSound() {
        if (isFinishing() || isDestroyed()) return;

        int sampleRate = 44100;
        int count = sampleRate * 3;

        short[] audio = new short[count];
        java.util.Random random = new java.util.Random();

        double lowPass = 0;
        double previousNoise = 0;
        double peak = 0;
        double[] mixed = new double[count];

        for (int i = 0; i < count; i++) {
            double t = (double) i / sampleRate;
            double noise = random.nextDouble() * 2 - 1;

            lowPass += 0.035 * (noise - lowPass);

            double crack = (noise - previousNoise)
                    * Math.exp(-t * 24) * 0.85;

            previousNoise = noise;

            double envelope = Math.exp(
                    -Math.max(0, t - 0.03) * 1.8
            );

            double rumble = lowPass * envelope * 2.5;

            double bass =
                    Math.sin(2 * Math.PI * 42 * t) * 0.22
                    + Math.sin(2 * Math.PI * 61 * t) * 0.14
                    + Math.sin(2 * Math.PI * 83 * t) * 0.09;

            double sound = crack + rumble + bass * envelope;

            sound *= Math.min(
                    1, Math.max(0, (3.0 - t) / 0.3)
            );

            mixed[i] = sound;
            peak = Math.max(peak, Math.abs(sound));
        }

        if (peak == 0) return;

        for (int i = 0; i < count; i++) {
            audio[i] = (short) (
                    Math.max(-1, Math.min(
                            1, mixed[i] / peak * 0.85
                    )) * 32767
            );
        }

        try {
            AudioAttributes attributes =
                    new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(
                                    AudioAttributes.CONTENT_TYPE_SONIFICATION
                            )
                            .build();

            AudioFormat format =
                    new AudioFormat.Builder()
                            .setEncoding(
                                    AudioFormat.ENCODING_PCM_16BIT
                            )
                            .setSampleRate(sampleRate)
                            .setChannelMask(
                                    AudioFormat.CHANNEL_OUT_MONO
                            )
                            .build();

            thunderTrack = new AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(count * 2)
                    .build();

            int written = thunderTrack.write(
                    audio, 0, audio.length
            );

            if (written == audio.length
                    && !isFinishing() && !isDestroyed()) {
                thunderTrack.setVolume(1f);
                thunderTrack.play();
            }

        } catch (Exception e) {
            releaseThunder();
        }
    }

    private void releaseMonster() {
        if (monsterPlayer != null) {
            try {
                if (monsterPlayer.isPlaying()) {
                    monsterPlayer.stop();
                }
                monsterPlayer.release();
            } catch (Exception ignored) {}

            monsterPlayer = null;
        }
    }

    private void releaseThunder() {
        if (thunderTrack != null) {
            try {
                if (thunderTrack.getPlayState()
                        == AudioTrack.PLAYSTATE_PLAYING) {
                    thunderTrack.stop();
                }
                thunderTrack.release();
            } catch (Exception ignored) {}

            thunderTrack = null;
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);

        releaseMonster();
        releaseThunder();

        super.onDestroy();
    }
}
