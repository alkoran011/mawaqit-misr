package com.alkoran.mawaqit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires at prayer time: posts the notification, then re-arms tomorrow. */
public class PrayerAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int index = intent.getIntExtra(PrayerScheduler.EXTRA_PRAYER, -1);
        if (index >= 0 && index < 6 && PrayerScheduler.masterOn(context) && PrayerScheduler.prayerOn(context, index)) {
            PrayerScheduler.showNow(context, index);
        }
        PrayerScheduler.schedule(context);
        MawaqitWidget.refreshAll(context);
    }
}
