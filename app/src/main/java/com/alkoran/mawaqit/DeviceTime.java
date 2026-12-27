package com.alkoran.mawaqit;

import android.content.Context;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * سطر التوقيت اللي المستخدم بيشوفه في الإعدادات: اسم المنطقة الزمنية وفرقها عن جرينتش
 * في اللحظة دي، عشان لو ساعة الموبايل أو منطقته غلط يبان من الشاشة نفسها.
 *
 * المواقيت نفسها بتتحسب من منطقة الجهاز الزمنية لكل يوم على حدة (PrayerScheduler.timesFor)،
 * فالتوقيت الصيفي بيتحسب لوحده من غير أي إعداد في التطبيق.
 */
public final class DeviceTime {

    private DeviceTime() {}

    /** مثال: "Africa/Cairo · GMT+2". */
    public static String zoneLine(Context c) {
        return zoneLine(TimeZone.getDefault(), System.currentTimeMillis());
    }

    static String zoneLine(TimeZone tz, long when) {
        if (tz == null) tz = TimeZone.getDefault();
        int minutes = tz.getOffset(when) / 60000;
        int abs = Math.abs(minutes);
        String sign = minutes < 0 ? "-" : "+";
        String hh = String.valueOf(abs / 60);
        String mm = abs % 60 < 10 ? "0" + (abs % 60) : String.valueOf(abs % 60);
        return tz.getID() + " · GMT" + sign + hh + ":" + mm;
    }

    /** شرح مختصر بيتكتب تحت السطر: هل التوقيت الصيفي شغّال دلوقتي؟ */
    public static String daylightNote(TimeZone tz, long when) {
        if (tz == null) tz = TimeZone.getDefault();
        boolean summer = tz.inDaylightTime(new java.util.Date(when));
        return summer ? "التوقيت الصيفي شغّال دلوقتي" : "التوقيت الشتوي";
    }

    /** نص جاهز للسطر التحتي: «مثال: التوقيت الصيفي شغّال دلوقتي · GMT+3». */
    public static String detail(Context c) {
        TimeZone tz = TimeZone.getDefault();
        long now = System.currentTimeMillis();
        return daylightNote(tz, now) + " · GMT" + offsetShort(tz, now);
    }

    static String offsetShort(TimeZone tz, long when) {
        int minutes = tz.getOffset(when) / 60000;
        int abs = Math.abs(minutes);
        String sign = minutes < 0 ? "-" : "+";
        return sign + (abs / 60) + (abs % 60 == 0 ? "" : ":" + (abs % 60));
    }

    /** أول ساعة في اليوم بمنطقة الجهاز — بتستخدم في حساب «فجر بكرة» حول التوقيت الصيفي. */
    static long startOfNextDay(Calendar from) {
        Calendar c = (Calendar) from.clone();
        c.add(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}
