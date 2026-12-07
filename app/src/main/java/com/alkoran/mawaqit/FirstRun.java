package com.alkoran.mawaqit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;

/**
 * سؤال أول تشغيل: صوت الأذان. بيتسأل مرة واحدة بس، وبعد كده الاختيار بيفضل من الإعدادات.
 * الافتراضي قبل السؤال هو أذان التطبيق، عشان أول صلاة متطلعش صامتة.
 */
public final class FirstRun {

    public static final String KEY_ASKED = "adhan_asked";
    public static final String CHOICE_BUNDLED = "أذان التطبيق (أوفلاين)";
    public static final String CHOICE_DEVICE = "نغمة الجهاز";
    public static final String CHOICE_SILENT = "بدون صوت";

    private FirstRun() {}

    public static boolean asked(Context c) {
        return PrayerScheduler.prefs(c).getBoolean(KEY_ASKED, false);
    }

    static void markAsked(Context c) {
        PrayerScheduler.prefs(c).edit().putBoolean(KEY_ASKED, true).apply();
    }

    /** بيحفظ اختيار الصوت. مفصولة عن الشاشة عشان الاختبار يشتغل عليها لوحده. */
    public static void choose(Context c, int which) {
        if (which == 0) {
            PrayerScheduler.setSound(c, PrayerScheduler.bundledSound(c),
                    PrayerScheduler.BUNDLED_SOUND_NAME);
        } else if (which == 2) {
            PrayerScheduler.setSound(c, null, CHOICE_SILENT);
        } else {
            PrayerScheduler.setDeviceSound(c);
        }
    }

    /** شاشة أول تشغيل: أذان التطبيق / نغمة الجهاز / بدون صوت. */
    public static void showSoundChoiceIfFirstRun(final Activity a) {
        if (asked(a) || a.isFinishing()) return;
        markAsked(a);
        final String[] options = {CHOICE_BUNDLED, CHOICE_DEVICE, CHOICE_SILENT};
        new AlertDialog.Builder(a)
                .setTitle("صوت الأذان")
                .setItems(options, (d, which) -> choose(a, which))
                .show();
    }
}
