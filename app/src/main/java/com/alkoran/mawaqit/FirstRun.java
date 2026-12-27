package com.alkoran.mawaqit;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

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

    /** سؤال إذن الإشعارات بيتسأل مرة واحدة بس، ولو رفض ما بنسألش تاني. */
    public static final String KEY_NOTIF_ASKED = "notif_asked";

    public static boolean notificationsAsked(Context c) {
        return PrayerScheduler.prefs(c).getBoolean(KEY_NOTIF_ASKED, false);
    }

    static void markNotificationsAsked(Context c) {
        PrayerScheduler.prefs(c).edit().putBoolean(KEY_NOTIF_ASKED, true).apply();
    }

    /** أندرويد ١٣+ بس، والإذن لسه مش ممنوح، وما سألناش قبل كده. */
    public static boolean shouldAskNotifications(Activity a) {
        if (Build.VERSION.SDK_INT < 33) return false;
        if (notificationsAsked(a)) return false;
        return a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                != PackageManager.PERMISSION_GRANTED;
    }

    /**
     * أول تشغيل: نشرح ليه محتاجين إذن الإشعارات قبل ما نطلبه.
     * العلامة بتتكتب قبل الطلب، فلو المستخدم رفض مش هنسأله تاني.
     */
    public static void askNotificationsIfFirstRun(final Activity a) {
        if (a.isFinishing() || !shouldAskNotifications(a)) return;
        markNotificationsAsked(a);
        new AlertDialog.Builder(a)
                .setTitle("تنبيه وقت الصلاة")
                .setMessage("عشان مواقيتي ينبهك في وقت كل صلاة، محتاج إذن الإشعارات.\n\n"
                        + "الحساب كله بيحصل على جهازك، ومفيش أي بيانات بتطلع من التطبيق. "
                        + "وتقدر تقفله في أي وقت من إعدادات الموبايل.")
                .setPositiveButton("اسمح بالإشعارات", (d, w) -> a.requestPermissions(
                        new String[]{"android.permission.POST_NOTIFICATIONS"},
                        MainActivity.REQ_NOTIFICATIONS))
                .setNegativeButton("مش دلوقتي", null)
                .show();
    }

    /** سؤال إذن «التنبيه في وقته بالظبط»: مرة واحدة في أول تشغيل، وبيتفلتر لو الإذن ممنوح. */
    public static final String KEY_EXACT_ASKED = "exact_asked";

    public static boolean exactAsked(Context c) {
        return PrayerScheduler.prefs(c).getBoolean(KEY_EXACT_ASKED, false);
    }

    static void markExactAsked(Context c) {
        PrayerScheduler.prefs(c).edit().putBoolean(KEY_EXACT_ASKED, true).apply();
    }

    /**
     * من أندرويد ١٤ إذن المنبهات الدقيقة مرفوض افتراضيًا، ولو المستخدم ما سمحش
     * التنبيه ممكن يتأخر دقايق أو أكتر. بنسأله مرة واحدة وبنشرح ليه بالعربي.
     */
    public static void askExactAlarmIfFirstRun(final Activity a) {
        if (a.isFinishing() || exactAsked(a)) return;
        if (!PrayerScheduler.needsExact(a)) return;
        markExactAsked(a);
        new AlertDialog.Builder(a)
                .setTitle("عشان الأذان يضرب في وقته")
                .setMessage("أندرويد بيرفض افتراضيًا إن التطبيق يضبط تنبيه في الدقيقة بالظبط، "
                        + "ولما يرفض بيأخر التنبيه دقايق — وأحيانًا أكتر — عشان يوفّر بطارية.\n\n"
                        + "دوس «اسمح» وهتلاقي شاشة فيها «المنبهات والتذكيرات» فعّلها لمواقيتي.\n"
                        + "من غيرها الأذان هييجي، بس مش مضمون في وقته.")
                .setPositiveButton("اسمح", (d, w) -> PrayerScheduler.askExact(a))
                .setNegativeButton("بعدين", null)
                .show();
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
