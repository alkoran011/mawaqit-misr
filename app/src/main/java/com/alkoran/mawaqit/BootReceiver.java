package com.alkoran.mawaqit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Re-arms the alarms after a reboot or a clock/timezone change. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        PrayerScheduler.schedule(context);
        AdhkarReminders.schedule(context);
        MawaqitWidget.refreshAll(context);
    }
}
