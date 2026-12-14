package com.alkoran.mawaqit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires at prayer time (or before it): posts the notification, then re-arms tomorrow. */
public class PrayerAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int index = intent.getIntExtra(PrayerScheduler.EXTRA_PRAYER, -1);
        boolean pre = intent.getBooleanExtra(PrayerScheduler.EXTRA_PRE, false);
        int preMin = intent.getIntExtra(PrayerScheduler.EXTRA_PRE_MIN, 0);
        if (index >= 0 && index < 6 && PrayerScheduler.masterOn(context)
                && PrayerScheduler.prayerOn(context, index)) {
            if (index == PrayerCalc.SUNRISE) {
                // الشروق مش صلاة: تنبيه بنغمة عادية، مفيش أذان
                PrayerScheduler.showSunrise(context);
            } else if (PrayerScheduler.prayerSilent(context, index)) {
                // صلاة مختار لها «صامت»: إشعار بس، من غير خدمة أذان ولا صوت
                PrayerScheduler.noteAdhan(context, "silent");
                PrayerScheduler.showNow(context, index, pre, preMin);
            } else {
                // الأذان بيتشغّل من التطبيق نفسه (خدمة في المقدمة) عشان يكمّل لآخره ويطلع على
                // مسار المنبه. لو النظام رفض تشغيل الخدمة، بنرجع للإشعار العادي بصوته.
                boolean started = !pre && AdhanService.start(context, index, false, preMin, false);
                PrayerScheduler.noteAdhan(context, started ? "service" : "notification");
                if (!started) {
                    PrayerScheduler.showNow(context, index, pre, preMin);
                }
            }
        }
        PrayerScheduler.schedule(context);
        MawaqitWidget.refreshAll(context);
    }
}
