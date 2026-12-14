package com.gathin.tvhome;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * The panel the remote's Settings button opens when {@code settings_key_panel} is on (HomeKeyService):
 * a few glass rows under the Settings pill, over Home or whatever app is playing. Translucent and in a
 * task of its own, so the app behind keeps running and Back returns to it. Pressing Settings again
 * closes the panel.
 */
public final class QuickSettingsActivity extends Activity {
    /**
     * The TV's own sleep timer, in global settings: the countdown in milliseconds, and the entry the
     * firmware's timer page shows selected, an index into {@link #SLEEP_MINUTES}. PowerService ticks it
     * down and sleeps the TV at zero; writing 0 cancels. Both need WRITE_SECURE_SETTINGS, which
     * build-and-install keeps with -RestoreKeyServices.
     */
    private static final String SLEEP_TIMER_MS = "power_sleep_timer";
    private static final String SLEEP_TIMER_ENTRY = "tv_timer_sleep_timer_entry_values";

    /** The firmware's own list (array/timer_sleep_timer_entries in the TV settings app), in minutes. */
    private static final int[] SLEEP_MINUTES = {0, 10, 20, 30, 40, 50, 60, 90, 120};

    private LinearLayout rows;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }


    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_quick_settings);
        if (getResources().getBoolean(R.bool.rtl_menu_bar)) {
            View panel = findViewById(R.id.panel);
            android.widget.FrameLayout.LayoutParams position =
                    (android.widget.FrameLayout.LayoutParams) panel.getLayoutParams();
            position.gravity = android.view.Gravity.TOP | android.view.Gravity.LEFT;
            int inset = position.getMarginEnd();
            position.setMarginEnd(0);
            position.setMargins(inset, position.topMargin, 0, position.bottomMargin);
            panel.setLayoutParams(position);
        }
        findViewById(R.id.scrim).setOnClickListener(v -> finish());
        rows = findViewById(R.id.rows);
        showRows();
        rows.getChildAt(0).requestFocus();
    }

    private void showRows() {
        rows.removeAllViews();
        addRow(R.drawable.ic_picture, R.string.quick_picture, 0, SystemSettings.displayIntent(this));
        addRow(R.drawable.ic_sound, R.string.quick_sound, 0, SystemSettings.soundIntent(this));
        addRow(R.drawable.ic_timer, R.string.quick_sleep_timer, sleepTimerStatus(), this::showSleepTimer);
        addRow(R.drawable.ic_settings, R.string.tv_settings, 0,
                SystemSettings.intent(this, Settings.ACTION_SETTINGS));
        addRow(R.drawable.ic_wifi, R.string.quick_network, 0,
                SystemSettings.intent(this, Settings.ACTION_WIFI_SETTINGS));
        addRow(R.drawable.ic_apps, R.string.quick_apps, R.string.quick_apps_hint,
                SystemSettings.intent(this, Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));
        // Through Home, so it rebuilds with the new choices when Launcher settings closes.
        addRow(R.drawable.ic_home_settings, R.string.launcher_settings, 0,
                new Intent(this, MainActivity.class).setAction(MainActivity.ACTION_LAUNCHER_SETTINGS));
    }

    /** The countdown the firmware's sleep timer is on, as the panel's row shows it. */
    private String sleepTimerStatus() {
        int minutes = Settings.Global.getInt(getContentResolver(), SLEEP_TIMER_MS, 0) / 60_000;
        return minutes <= 0 ? getString(R.string.quick_sleep_off)
                : getString(R.string.quick_sleep_minutes, minutes);
    }

    /** The firmware's own list, in the panel, for whoever wants a timer or to cancel one. */
    private void showSleepTimer() {
        rows.removeAllViews();
        for (int entry = 0; entry < SLEEP_MINUTES.length; entry++) {
            int minutes = SLEEP_MINUTES[entry];
            String title = minutes == 0 ? getString(R.string.quick_sleep_off)
                    : getString(R.string.quick_sleep_minutes, minutes);
            final int chosen = entry;
            addRow(R.drawable.ic_timer, title, null, () -> setSleepTimer(chosen));
        }
        rows.getChildAt(0).requestFocus();
    }

    private void setSleepTimer(int entry) {
        try {
            ContentResolver resolver = getContentResolver();
            Settings.Global.putInt(resolver, SLEEP_TIMER_ENTRY, entry);
            Settings.Global.putInt(resolver, SLEEP_TIMER_MS, SLEEP_MINUTES[entry] * 60_000);
        } catch (SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    /** Settings pressed again while the panel is up. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        finish();
    }

    /** Anything else taking the screen (Home, an app, a screensaver) closes the panel. */
    @Override
    @SuppressWarnings("deprecation")
    protected void onPause() {
        super.onPause();
        finish();
        overridePendingTransition(0, 0);
    }

    private void addRow(int icon, int title, int status, Intent target) {
        addRow(icon, getString(title), status == 0 ? null : getString(status), () -> open(target));
    }

    private void addRow(int icon, int title, CharSequence status, Runnable action) {
        addRow(icon, getString(title), status, action);
    }

    private void addRow(int icon, String title, CharSequence status, Runnable action) {
        View row = getLayoutInflater().inflate(R.layout.item_input, rows, false);
        ((ImageView) row.findViewById(R.id.icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.title)).setText(title);
        row.findViewById(R.id.dot).setVisibility(View.GONE);
        TextView hint = row.findViewById(R.id.status);
        if (status != null) hint.setText(status);
        else hint.setVisibility(View.GONE);
        row.setOnClickListener(v -> action.run());
        rows.addView(row);
    }

    private void open(Intent target) {
        try {
            startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
        }
        finish();
    }
}
