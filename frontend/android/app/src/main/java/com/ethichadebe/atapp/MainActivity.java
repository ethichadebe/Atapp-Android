package com.ethichadebe.atapp;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import androidx.core.content.ContextCompat;
import com.getcapacitor.BridgeActivity;

/**
 * The app: the website's React app in a WebView (Capacitor), plus what only an
 * Android app can do — the launcher icon follows the dancer, a morning
 * notification with the art of the day, a home-screen widget.
 */
public class MainActivity extends BridgeActivity {

    /** Set by the widget's slides and the notification: the artwork to open on. */
    static final String EXTRA_OBJECT_ID = "com.ethichadebe.atapp.OBJECT_ID";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(AtappPlugin.class);
        super.onCreate(savedInstanceState);
        DailyWorker.createChannel(this);
        Daily.schedule(this);
        Daily.refreshNow(this);
        askForNotificationsOnce();
        openArtFrom(getIntent());
    }

    /** The app was already open: a widget or notification tap arrives here. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        openArtFrom(intent);
    }

    /**
     * Keep the tapped artwork until the React app takes it (AtappPlugin
     * takeOpenArt), and tell the page there's one waiting. The page also asks
     * when it starts and whenever the app comes back, so a tap is never lost
     * to timing: a cold start, a page still loading, a paused WebView.
     */
    private void openArtFrom(Intent intent) {
        int objectId = intent == null ? -1 : intent.getIntExtra(EXTRA_OBJECT_ID, -1);
        if (objectId <= 0) return;
        intent.removeExtra(EXTRA_OBJECT_ID);
        AtappPlugin.keepOpenArt(this, objectId);
        if (getBridge() != null) getBridge().triggerWindowJSEvent("atappopenart");
    }

    @Override
    public void onStop() {
        super.onStop();
        // The app is out of sight: now the launcher icon can change.
        if (!isChangingConfigurations()) IconSwitcher.applyPending(this);
    }

    /** Android 13+ asks before an app may notify. Ask once; the user can change it in Settings. */
    private void askForNotificationsOnce() {
        if (Build.VERSION.SDK_INT < 33) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return;
        SharedPreferences prefs = getSharedPreferences("atapp.asked", MODE_PRIVATE);
        if (prefs.getBoolean("notifications", false)) return;
        prefs.edit().putBoolean("notifications", true).apply();
        requestPermissions(new String[] { Manifest.permission.POST_NOTIFICATIONS }, 1);
    }
}
