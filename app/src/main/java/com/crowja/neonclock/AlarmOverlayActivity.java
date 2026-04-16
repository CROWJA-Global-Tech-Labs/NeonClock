package com.crowja.neonclock;

import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Fullscreen alarm overlay with neon SNOOZE / DISMISS buttons.
 * Rings the system default alarm tone for up to 60s, then auto-dismisses.
 */
public class AlarmOverlayActivity extends AppCompatActivity {

    public static final long RING_DURATION_MS = 60_000L;
    public static final long SNOOZE_MS = 5 * 60_000L;

    private Ringtone ringtone;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoStop = this::dismiss;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                        | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        setContentView(R.layout.activity_alarm_overlay);

        TextView timeNow = findViewById(R.id.alarm_time_now);
        timeNow.setText(new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
        timeNow.setShadowLayer(28f, 0f, 0f, 0xFFFF003C);

        Button snooze = findViewById(R.id.btn_snooze);
        Button dismiss = findViewById(R.id.btn_dismiss);
        snooze.setOnClickListener(v -> {
            long fireAt = System.currentTimeMillis() + SNOOZE_MS;
            AlarmStore.scheduleOneShot(this, fireAt);
            dismiss();
        });
        dismiss.setOnClickListener(v -> dismiss());

        startRinging();
        handler.postDelayed(autoStop, RING_DURATION_MS);
    }

    private void startRinging() {
        try {
            Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
            ringtone = RingtoneManager.getRingtone(this, uri);
            if (ringtone != null) ringtone.play();
        } catch (Exception ignored) {}
    }

    private void dismiss() {
        try { if (ringtone != null && ringtone.isPlaying()) ringtone.stop(); } catch (Exception ignored) {}
        handler.removeCallbacks(autoStop);
        finish();
        overridePendingTransition(0, android.R.anim.fade_out);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try { if (ringtone != null && ringtone.isPlaying()) ringtone.stop(); } catch (Exception ignored) {}
        handler.removeCallbacksAndMessages(null);
    }

    @Override
    public void onBackPressed() { /* swallow — must use buttons */ }
}
