package com.crowja.neonclock;

import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.crowja.neonclock.databinding.ActivityMainBinding;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * NeonClock — cyberpunk bedside digital clock.
 * Renders glowing neon numerals over a vaporwave perspective grid, ticks every 1000ms,
 * supports 4 themes, 12/24h format, and a one-shot in-app alarm.
 */
public class MainActivity extends AppCompatActivity {

    private static final String PREFS = "neonclock_prefs";
    private static final String KEY_THEME = "neonclock_theme";
    private static final String KEY_FORMAT_24H = "neonclock_24h";
    private static final String BANNER_UNIT = "ca-app-pub-3940256099942544/6300978111";

    private ActivityMainBinding b;
    private SharedPreferences prefs;
    private AdGate adGate;

    private Typeface neonFont;
    private int themeIndex = 0;
    private boolean is24h = true;

    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            renderClock();
            // re-align to the next whole second to keep colon pulse crisp
            long delay = 1000L - (System.currentTimeMillis() % 1000L);
            ticker.postDelayed(this, delay);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        themeIndex = prefs.getInt(KEY_THEME, 0);
        is24h = prefs.getBoolean(KEY_FORMAT_24H, true);

        // Custom Orbitron font for big numerals
        try {
            neonFont = Typeface.createFromAsset(getAssets(), "fonts/Orbitron-Bold.ttf");
        } catch (Exception ignored) { neonFont = Typeface.MONOSPACE; }
        b.clockHours.setTypeface(neonFont);
        b.clockMinutes.setTypeface(neonFont);
        b.clockColon.setTypeface(neonFont);
        b.clockSeconds.setTypeface(neonFont);
        b.dateLine.setTypeface(neonFont);
        b.ampm.setTypeface(neonFont);

        // Pulse the hours digit every second
        AlphaAnimation pulse = new AlphaAnimation(1.0f, 0.85f);
        pulse.setDuration(500);
        pulse.setRepeatMode(Animation.REVERSE);
        pulse.setRepeatCount(Animation.INFINITE);
        b.clockHours.startAnimation(pulse);

        // AdMob
        MobileAds.initialize(this, status -> {});
        AdView banner = new AdView(this);
        banner.setAdUnitId(BANNER_UNIT);
        banner.setAdSize(AdSize.BANNER);
        b.adContainer.addView(banner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        banner.loadAd(new AdRequest.Builder().build());
        adGate = new AdGate(this);

        buildThemeChips();
        applyTheme();
        updateFormatButton();
        updateAlarmButton();

        b.btnFormat.setOnClickListener(v -> {
            is24h = !is24h;
            prefs.edit().putBoolean(KEY_FORMAT_24H, is24h).apply();
            updateFormatButton();
            renderClock();
        });

        b.btnAlarm.setOnClickListener(v -> {
            long existing = AlarmStore.getFireAt(this);
            if (existing > 0 && existing > System.currentTimeMillis()) {
                AlarmStore.clear(this);
                updateAlarmButton();
                Toast.makeText(this, R.string.toast_alarm_cleared, Toast.LENGTH_SHORT).show();
                return;
            }
            openAlarmPicker();
        });

        // Tap screen to temporarily reveal system bars for 3s
        b.getRoot().setOnClickListener(v -> revealBarsBriefly());

        hideSystemBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ticker.removeCallbacks(tick);
        ticker.post(tick);
        hideSystemBars();
    }

    @Override
    protected void onPause() {
        super.onPause();
        ticker.removeCallbacks(tick);
    }

    private void renderClock() {
        long now = System.currentTimeMillis();
        Date d = new Date(now);

        String hours;
        if (is24h) {
            hours = new SimpleDateFormat("HH", Locale.US).format(d);
            b.ampm.setVisibility(View.GONE);
        } else {
            hours = new SimpleDateFormat("hh", Locale.US).format(d);
            String ampm = new SimpleDateFormat("a", Locale.US).format(d);
            b.ampm.setText(ampm);
            b.ampm.setVisibility(View.VISIBLE);
        }
        String minutes = new SimpleDateFormat("mm", Locale.US).format(d);
        String seconds = ":" + new SimpleDateFormat("ss", Locale.US).format(d);
        String date = new SimpleDateFormat("EEE dd MMM yyyy", Locale.US).format(d).toUpperCase(Locale.US);

        b.clockHours.setText(hours);
        b.clockMinutes.setText(minutes);
        b.clockSeconds.setText(seconds);
        b.dateLine.setText(date);

        // colon blink: visible on even seconds, dimmed on odd
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(now);
        int sec = cal.get(Calendar.SECOND);
        b.clockColon.setAlpha(sec % 2 == 0 ? 1f : 0.35f);

        // alarm fire check
        if (AlarmStore.shouldFire(this, now)) {
            startActivity(AlarmStore.overlayIntent(this));
        }
    }

    private void applyTheme() {
        ThemePalette p = ThemePalette.get(themeIndex);
        b.clockHours.setTextColor(p.primary);
        b.clockMinutes.setTextColor(p.primary);
        b.clockColon.setTextColor(p.secondary);
        b.clockSeconds.setTextColor(p.secondary);
        b.ampm.setTextColor(p.tertiary);
        b.dateLine.setTextColor((p.tertiary & 0x00FFFFFF) | 0x99000000);

        b.clockHours.setShadowLayer(28f, 0f, 0f, p.primary);
        b.clockMinutes.setShadowLayer(28f, 0f, 0f, p.primary);
        b.clockColon.setShadowLayer(20f, 0f, 0f, p.secondary);
        b.clockSeconds.setShadowLayer(14f, 0f, 0f, p.secondary);
        b.ampm.setShadowLayer(12f, 0f, 0f, p.tertiary);
        b.dateLine.setShadowLayer(8f, 0f, 0f, p.tertiary);

        b.btnFormat.setTextColor(p.secondary);
        b.btnAlarm.setTextColor(p.secondary);

        b.grid.setNeonColors(p.primary, p.secondary);

        // refresh the chip stroke highlights
        refreshChipSelection();
    }

    private void buildThemeChips() {
        b.chipRow.removeAllViews();
        int sizePx = (int) (38 * getResources().getDisplayMetrics().density);
        int marginPx = (int) (8 * getResources().getDisplayMetrics().density);
        for (int i = 0; i < ThemePalette.COUNT; i++) {
            final int idx = i;
            ThemePalette p = ThemePalette.get(i);
            View chip = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sizePx, sizePx);
            lp.setMargins(marginPx, 0, marginPx, 0);
            chip.setLayoutParams(lp);

            // simple two-tone background built on the fly: solid primary with secondary stroke
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            gd.setColor(p.primary);
            gd.setStroke((int) (3 * getResources().getDisplayMetrics().density), p.secondary);
            chip.setBackground(gd);
            chip.setContentDescription(getString(R.string.cd_theme_chip));
            chip.setTag(idx);
            chip.setOnClickListener(v -> {
                if (themeIndex == idx) return;
                themeIndex = idx;
                prefs.edit().putInt(KEY_THEME, themeIndex).apply();
                applyTheme();
                if (adGate != null) adGate.onThemeChanged(this);
            });
            b.chipRow.addView(chip);
        }
    }

    private void refreshChipSelection() {
        float density = getResources().getDisplayMetrics().density;
        for (int i = 0; i < b.chipRow.getChildCount(); i++) {
            View chip = b.chipRow.getChildAt(i);
            ThemePalette p = ThemePalette.get(i);
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            gd.setColor(p.primary);
            int strokeColor = (i == themeIndex) ? Color.WHITE : p.secondary;
            int strokeWidth = (int) ((i == themeIndex ? 4 : 2) * density);
            gd.setStroke(strokeWidth, strokeColor);
            chip.setBackground(gd);
            chip.setScaleX(i == themeIndex ? 1.15f : 1f);
            chip.setScaleY(i == themeIndex ? 1.15f : 1f);
        }
    }

    private void updateFormatButton() {
        b.btnFormat.setText(is24h ? R.string.format_24h : R.string.format_12h);
    }

    private void updateAlarmButton() {
        long fireAt = AlarmStore.getFireAt(this);
        if (fireAt > 0 && fireAt > System.currentTimeMillis()) {
            String hhmm = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(fireAt));
            b.btnAlarm.setText(hhmm + " ✕");
        } else {
            b.btnAlarm.setText(R.string.set_alarm);
        }
    }

    private void openAlarmPicker() {
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        int minute = c.get(Calendar.MINUTE);
        TimePickerDialog dlg = new TimePickerDialog(this,
                android.R.style.Theme_DeviceDefault_Dialog_Alert,
                (view, h, m) -> {
                    Calendar cal = Calendar.getInstance();
                    cal.set(Calendar.HOUR_OF_DAY, h);
                    cal.set(Calendar.MINUTE, m);
                    cal.set(Calendar.SECOND, 0);
                    cal.set(Calendar.MILLISECOND, 0);
                    if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
                        cal.add(Calendar.DAY_OF_MONTH, 1);
                    }
                    AlarmStore.scheduleOneShot(this, cal.getTimeInMillis());
                    updateAlarmButton();
                    String hhmm = String.format(Locale.US, "%02d:%02d", h, m);
                    Toast.makeText(this, getString(R.string.toast_alarm_set, hhmm), Toast.LENGTH_SHORT).show();
                }, hour, minute, is24h);
        dlg.show();
    }

    private void hideSystemBars() {
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), b.getRoot());
        c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        c.hide(WindowInsetsCompat.Type.systemBars());
    }

    private void revealBarsBriefly() {
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), b.getRoot());
        c.show(WindowInsetsCompat.Type.systemBars());
        b.getRoot().postDelayed(this::hideSystemBars, 3000L);
    }
}
