package com.crowja.neonclock;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.util.Log;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

/**
 * Frequency-capped interstitial wrapper.
 * - Min 60s between shows
 * - Session gate: skip the first 2 theme-change events, then show on the 3rd onwards
 * - Pre-loads a fresh ad after each show
 */
public class AdGate {

    private static final String TAG = "AdGate";
    private static final String INTERSTITIAL_UNIT = "ca-app-pub-3940256099942544/1033173712";
    private static final long MIN_INTERVAL_MS = 60_000L;
    private static final int SESSION_GATE_THRESHOLD = 2;

    private final Context appContext;
    private InterstitialAd loaded;
    private boolean loading;
    private long lastShownAt;
    private int themeChangeCount;

    public AdGate(Context ctx) {
        this.appContext = ctx.getApplicationContext();
        preload();
    }

    public void preload() {
        if (loaded != null || loading) return;
        loading = true;
        InterstitialAd.load(appContext, INTERSTITIAL_UNIT, new AdRequest.Builder().build(),
                new InterstitialAdLoadCallback() {
                    @Override public void onAdLoaded(InterstitialAd ad) { loaded = ad; loading = false; }
                    @Override public void onAdFailedToLoad(LoadAdError e) {
                        loaded = null; loading = false;
                        Log.w(TAG, "interstitial load fail: " + e.getMessage());
                    }
                });
    }

    public void onThemeChanged(Activity activity) {
        themeChangeCount++;
        if (themeChangeCount <= SESSION_GATE_THRESHOLD) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastShownAt < MIN_INTERVAL_MS) return;
        if (loaded == null) { preload(); return; }
        loaded.setFullScreenContentCallback(new FullScreenContentCallback() {
            @Override public void onAdDismissedFullScreenContent() { loaded = null; preload(); }
            @Override public void onAdFailedToShowFullScreenContent(com.google.android.gms.ads.AdError e) {
                loaded = null; preload();
            }
        });
        lastShownAt = now;
        loaded.show(activity);
    }
}
