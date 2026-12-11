package com.alkoran.mawaqit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * حارس كل ٦ ساعات: بيعيد جدولة تنبيهات الصلوات حتى لو التطبيق ما اتفتحش، عشان لو النظام
 * مسح المنبهات (توفير بطارية، تحديث، إعادة تشغيل) السلسلة ترجع لوحدها.
 */
public class WatchdogReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        PrayerScheduler.schedule(context);
        MawaqitWidget.refreshAll(context);
    }
}
