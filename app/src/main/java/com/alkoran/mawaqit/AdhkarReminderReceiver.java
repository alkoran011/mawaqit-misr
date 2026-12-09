package com.alkoran.mawaqit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** تنبيه ذكر وصل وقته: يعرض الإشعار ويظبّط بكرة تاني. */
public class AdhkarReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        String kind = intent.getStringExtra(AdhkarReminders.EXTRA_KIND);
        if (kind != null && AdhkarReminders.on(context, kind)) {
            AdhkarReminders.show(context, kind);
        }
        AdhkarReminders.schedule(context);
    }
}
