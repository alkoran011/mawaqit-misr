package com.alkoran.mawaqit;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.RemoteViews;

import java.util.Calendar;

/**
 * Schedules one alarm per prayer per day, plus an optional earlier reminder,
 * and turns those alarms into notifications.
 * All times are computed on the device; nothing here touches the network.
 */
public final class PrayerScheduler {

    public static final String PREFS = "mawaqit";
    public static final String KEY_MASTER = "notif_master";
    public static final String KEY_CITY = "city";
    public static final String KEY_METHOD = "method";
    public static final String KEY_SOUND = "sound_uri";
    public static final String KEY_SOUND_NAME = "sound_name";
    /**
     * معرّفات القنوات. النظام بيثبّت صوت القناة وأهميتها أول مرة تتخلق، وأي نداء تاني
     * لـ createNotificationChannel بنفس المعرّف بيتجاهل الصوت الجديد. عشان كده المعرّف
     * بيتغيّر مع كل تغيير في الصوت (جيل جديد)، والقنوات القديمة بتتشال.
     */
    public static final String CHANNEL = "prayer_times_v2";
    public static final String CHANNEL_FAJR = "prayer_fajr_v2";
    public static final String CHANNEL_NEXT = "next_prayer_v2";
    /** قناة الشروق: تنبيه عادي بنغمة الجهاز، من غير أذان. */
    public static final String CHANNEL_SUNRISE = "sunrise_v2";
    /** قناة صامتة: إشعار الأذان اللي بيشغّل الصوت بنفسه. */
    public static final String CHANNEL_ADHAN = "adhan_playing";
    private static final String[] LEGACY_CHANNELS = {
            "prayer_times", "prayer_fajr", "next_prayer", "adhan_playing", "sunrise"
    };
    private static final String KEY_CHANNEL_VERSION = "channel_version";
    private static final String KEY_CHANNEL_GEN = "channel_gen";
    private static final int CHANNEL_VERSION = 2;
    public static final String EXTRA_PRAYER = "prayer";
    public static final String EXTRA_LABEL = "label";
    public static final String EXTRA_PRE = "pre";
    public static final String EXTRA_PRE_MIN = "pre_min";

    public static final String[] PRAYERS = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    public static final int[] PRE_CHOICES = {0, 5, 10, 15, 30};
    private static final int DAYS_AHEAD = 3;
    private static final int CODE_PRAYER = 0;      // 0..29
    private static final int CODE_PRE = 100;       // 100..129

    private PrayerScheduler() {}

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static double lat(Context ctx) {
        return Double.longBitsToDouble(prefs(ctx).getLong("lat", Double.doubleToLongBits(30.0444)));
    }

    public static double lon(Context ctx) {
        return Double.longBitsToDouble(prefs(ctx).getLong("lon", Double.doubleToLongBits(31.2357)));
    }

    public static String city(Context ctx) {
        return prefs(ctx).getString(KEY_CITY, "القاهرة");
    }

    public static int method(Context ctx) {
        return prefs(ctx).getInt(KEY_METHOD, 0);
    }

    public static String methodName(Context ctx) {
        int m = Math.max(0, Math.min(PrayerCalc.METHOD_NAMES.length - 1, method(ctx)));
        return PrayerCalc.METHOD_NAMES[m];
    }

    /** صامت لكل صلاة لوحدها: الإشعار بيظهر من غير صوت ولا اهتزاز. */
    public static final String KEY_SILENT = "prayer_silent_";
    public static final String CHANNEL_SILENT = "prayer_silent";

    public static boolean prayerSilent(Context ctx, int index) {
        return prefs(ctx).getBoolean(KEY_SILENT + index, false);
    }

    public static void setPrayerSilent(Context ctx, int index, boolean silent) {
        prefs(ctx).edit().putBoolean(KEY_SILENT + index, silent).apply();
    }

    public static boolean masterOn(Context ctx) {
        return prefs(ctx).getBoolean(KEY_MASTER, false);
    }

    /** كل الصلوات مفعّلة افتراضيًا ما عدا الشروق: هو تنبيه اختياري مش صلاة. */
    public static boolean prayerOn(Context ctx, int index) {
        return prefs(ctx).getBoolean("notif_" + index, index != PrayerCalc.SUNRISE);
    }

    public static void setPrayerOn(Context ctx, int index, boolean on) {
        prefs(ctx).edit().putBoolean("notif_" + index, on).apply();
    }

    /** Manual adjustment in minutes for one prayer (positive = later). */
    public static int offset(Context ctx, int index) {
        return prefs(ctx).getInt("off_" + index, 0);
    }

    public static void setOffset(Context ctx, int index, int minutes) {
        prefs(ctx).edit().putInt("off_" + index, Math.max(-15, Math.min(15, minutes))).apply();
    }

    public static int[] offsets(Context ctx) {
        int[] out = new int[6];
        for (int i = 0; i < 6; i++) out[i] = offset(ctx, i);
        return out;
    }

    /** Minutes before the prayer for the earlier reminder; 0 means no reminder. */
    public static int preMinutes(Context ctx, int index) {
        return prefs(ctx).getInt("pre_" + index, 0);
    }

    public static void setPreMinutes(Context ctx, int index, int minutes) {
        prefs(ctx).edit().putInt("pre_" + index, minutes).apply();
    }

    public static String soundName(Context ctx) {
        String n = prefs(ctx).getString(KEY_SOUND_NAME, null);
        if (n != null && !n.isEmpty()) return n;
        return BUNDLED_SOUND_NAME;
    }

    /**
     * الصوت المختار: أذان التطبيق لو المستخدم لسه ما اختارش، ونغمة منبه الجهاز لو اختار
     * «نغمة الجهاز»، وnull بس لو اختار «بدون صوت».
     */
    public static Uri soundUriFor(Context ctx) {
        String s = prefs(ctx).getString(KEY_SOUND, null);
        if (s == null) return bundledSound(ctx);
        if (s.isEmpty()) return null;
        if (DEVICE_SOUND.equals(s)) {
            Uri alarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            return alarm != null ? alarm : RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        }
        Uri parsed = Uri.parse(s);
        // معرّف المورد بيتغيّر مع كل بناء، فالرابط المحفوظ من نسخة قديمة ممكن يشاور على مورد
        // تاني أو مش موجود خالص — وساعتها الصوت بيسكت والتنبيه بييجي لوحده. بنرجع لأذان
        // التطبيق المختار دلوقتي بدل ما نمشي على معرّف قديم.
        if ("android.resource".equals(parsed.getScheme())) return bundledSound(ctx);
        return parsed;
    }

    public static boolean hasCustomSound(Context ctx) {
        String s = prefs(ctx).getString(KEY_SOUND, null);
        return s != null && !s.isEmpty();
    }

    /** الأذان المضمّن في التطبيق: أوفلاين، من غير نت ومن غير ملف من الجهاز. */
    public static final String BUNDLED_SOUND_NAME = "أذان التطبيق";

    public static Uri bundledSound(Context ctx) {
        return Muezzins.sound(ctx);
    }

    /** نغمة الإشعار الافتراضية بتاعة الجهاز بدل أذان التطبيق. */
    public static final String DEVICE_SOUND = "device";

    public static void setDeviceSound(Context ctx) {
        prefs(ctx).edit().putString(KEY_SOUND, DEVICE_SOUND)
                .putString(KEY_SOUND_NAME, "نغمة الجهاز").apply();
        recreateChannels(ctx);
    }

    public static boolean usingBundledSound(Context ctx) {
        String s = prefs(ctx).getString(KEY_SOUND, null);
        if (s == null) return true;
        return s.equals(bundledSound(ctx).toString());
    }

    /** Saves the chosen sound and rebuilds the notification channels so it takes effect. */
    public static void setSound(Context ctx, Uri uri, String name) {
        prefs(ctx).edit()
                .putString(KEY_SOUND, uri == null ? "" : uri.toString())
                .putString(KEY_SOUND_NAME, name)
                .apply();
        recreateChannels(ctx);
    }

    /** Times in minutes after local midnight for the day that contains `when`, with manual offsets. */
    public static double[] timesFor(Context ctx, long when) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(when);
        double tz = c.getTimeZone().getOffset(when) / 3600000.0;
        double[] t = PrayerCalc.times(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH), lat(ctx), lon(ctx), tz, method(ctx));
        int[] off = offsets(ctx);
        for (int i = 0; i < 6; i++) t[i] += off[i];
        return t;
    }

    public static void initChannel(Context ctx) {
        initChannels(ctx);
    }

    public static void initChannels(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        // مرة واحدة بعد التحديث: القنوات اللي اتخلقت بنسخة قديمة صوتها متجمّد عند النظام
        if (prefs(ctx).getInt(KEY_CHANNEL_VERSION, 0) != CHANNEL_VERSION) {
            wipeChannels(ctx, nm);
            prefs(ctx).edit().putInt(KEY_CHANNEL_VERSION, CHANNEL_VERSION).apply();
        }
        createChannels(ctx, nm);
    }

    /** معرّف القناة الحالي: بيتغيّر لما الصوت يتغيّر عشان النظام ما يثبّتش صوت قديم. */
    public static String channelId(Context ctx, String base) {
        int gen = prefs(ctx).getInt(KEY_CHANNEL_GEN, 0);
        return gen == 0 ? base : base + "_g" + gen;
    }

    public static String channelFor(Context ctx, int index) {
        if (index == PrayerCalc.SUNRISE) return channelId(ctx, CHANNEL_SUNRISE);
        return index == PrayerCalc.FAJR ? channelId(ctx, CHANNEL_FAJR) : channelId(ctx, CHANNEL);
    }

    /** هل المستخدم سامح التطبيق يخرق الوضع الصامت/عدم الإزعاج؟ */
    public static boolean canBypassDnd(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm != null && nm.isNotificationPolicyAccessGranted();
    }

    // -------------------------------------------------- آخر محاولة أذان (للتشخيص)

    public static final String KEY_LAST_ADHAN = "last_adhan";
    public static final String KEY_LAST_ADHAN_AT = "last_adhan_at";

    /** بيسجّل آخر نتيجة لمحاولة تشغيل الأذان عشان تظهر في «فحص الأذان». */
    public static void noteAdhan(Context ctx, String what) {
        prefs(ctx).edit().putString(KEY_LAST_ADHAN, what)
                .putLong(KEY_LAST_ADHAN_AT, System.currentTimeMillis()).apply();
    }

    public static String lastAdhan(Context ctx) {
        return prefs(ctx).getString(KEY_LAST_ADHAN, null);
    }

    public static long lastAdhanAt(Context ctx) {
        return prefs(ctx).getLong(KEY_LAST_ADHAN_AT, 0L);
    }

    /** بيمسح كل القنوات اللي التطبيق عملها في أي جيل، عشان يبدأ من صفحة بيضا. */
    private static void wipeChannels(Context ctx, NotificationManager nm) {
        for (String id : LEGACY_CHANNELS) {
            try { nm.deleteNotificationChannel(id); } catch (Exception ignored) { }
        }
        int gen = prefs(ctx).getInt(KEY_CHANNEL_GEN, 0);
        for (int g = 0; g <= gen; g++) {
            String suffix = g == 0 ? "" : "_g" + g;
            for (String base : new String[]{CHANNEL, CHANNEL_FAJR, CHANNEL_NEXT, CHANNEL_SUNRISE, CHANNEL_SILENT}) {
                try { nm.deleteNotificationChannel(base + suffix); } catch (Exception ignored) { }
            }
        }
    }

    private static void createChannels(Context ctx, NotificationManager nm) {
        Uri sound = soundUriFor(ctx);
        // USAGE_ALARM: الأذان بيطلع على مسار المنبه، فمش بيتكتم لما الإشعارات تبقى صامتة.
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        // خرق الصامت بيرجع لقنوات الصلاة: الإشعار هو المسار الاحتياطي لو خدمة الأذان اترفضت،
        // ولو ما خرقش الصامت يبقى الاحتياطي سكوت تام على موبايل في الوضع الصامت.
        boolean bypass = canBypassDnd(ctx);
        NotificationChannel ch = new NotificationChannel(channelId(ctx, CHANNEL), "مواقيت الصلاة",
                NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("تنبيه عند دخول وقت كل صلاة");
        ch.enableVibration(false);
        ch.setShowBadge(true);
        ch.setSound(sound, attrs);
        ch.setBypassDnd(bypass);
        nm.createNotificationChannel(ch);

        NotificationChannel fajr = new NotificationChannel(channelId(ctx, CHANNEL_FAJR), "تنبيه الفجر",
                NotificationManager.IMPORTANCE_HIGH);
        fajr.setDescription("تنبيه الفجر بصوت أعلى واهتزاز، لأنه وقت نوم");
        fajr.enableVibration(true);
        fajr.setVibrationPattern(new long[]{0, 400, 250, 400});
        fajr.setShowBadge(true);
        fajr.setSound(sound, attrs);
        fajr.setBypassDnd(bypass);
        nm.createNotificationChannel(fajr);

        // قناة صامتة: للصلوات اللي المستخدم مختار لها «صامت» — الإشعار بيظهر من غير صوت
        NotificationChannel quiet = new NotificationChannel(channelId(ctx, CHANNEL_SILENT),
                "تنبيه صامت", NotificationManager.IMPORTANCE_DEFAULT);
        quiet.setDescription("إشعار صلاة من غير صوت — للصلوات اللي مختار لها «صامت»");
        quiet.setSound(null, null);
        quiet.enableVibration(false);
        quiet.setShowBadge(true);
        nm.createNotificationChannel(quiet);

        // إشعار الصلاة القادمة: صامت وما بيزعجش، عشان يفضل في الشريط من غير صوت ولا اهتزاز
        NotificationChannel next = new NotificationChannel(channelId(ctx, CHANNEL_NEXT), "الصلاة القادمة",
                NotificationManager.IMPORTANCE_LOW);
        next.setDescription("إشعار ثابت فيه الصلاة القادمة والوقت الباقي عليها");
        next.setSound(null, null);
        next.enableVibration(false);
        next.setShowBadge(false);
        nm.createNotificationChannel(next);

        // الشروق مش صلاة ومفيش أذان ليه: تنبيه عادي بنغمة الإشعارات
        Uri tone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        if (tone == null) tone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        NotificationChannel sunrise = new NotificationChannel(channelId(ctx, CHANNEL_SUNRISE), "الشروق",
                NotificationManager.IMPORTANCE_HIGH);
        sunrise.setDescription("تنبيه بطلوع الشمس (انتهى وقت الفجر) — من غير أذان");
        sunrise.setSound(tone, new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build());
        sunrise.enableVibration(true);
        sunrise.setShowBadge(true);
        sunrise.setBypassDnd(bypass);
        nm.createNotificationChannel(sunrise);

        // قناة الأذان اللي بيشغّل الصوت بنفسه: صامتة، عشان الصوت يطلع مرة واحدة بس من المشغّل
        NotificationChannel adhan = new NotificationChannel(CHANNEL_ADHAN, "الأذان (شغّال)",
                NotificationManager.IMPORTANCE_HIGH);
        adhan.setDescription("إشعار ثابت طول ما الأذان شغّال، فيه زرار إيقاف");
        adhan.setSound(null, null);
        adhan.enableVibration(false);
        adhan.setShowBadge(false);
        nm.createNotificationChannel(adhan);
    }

    /**
     * بيغيّر صوت القنوات فعلًا: بيعمل جيل جديد بمعرّف جديد (لأن النظام بيثبّت صوت القناة
     * القديمة) وبعدين بيمسح الأجيال القديمة.
     */
    public static void recreateChannels(Context ctx) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        int gen = prefs(ctx).getInt(KEY_CHANNEL_GEN, 0);
        prefs(ctx).edit().putInt(KEY_CHANNEL_GEN, gen + 1).apply();
        createChannels(ctx, nm);
        for (int g = 0; g <= gen; g++) {
            String suffix = g == 0 ? "" : "_g" + g;
            for (String base : new String[]{CHANNEL, CHANNEL_FAJR, CHANNEL_NEXT}) {
                try { nm.deleteNotificationChannel(base + suffix); } catch (Exception ignored) { }
            }
        }
    }

    /** Cancel and re-create the alarms for the next days, for the prayers that are switched on. */
    public static void schedule(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        // الحارس اليومي بيتسلّح قبل أي شرط: لو النظام مسح منبهات التطبيق (توفير بطارية،
        // تحديث، إعادة تشغيل) بيرجع يجدول لوحده من غير ما المستخدم يفتح التطبيق.
        armWatchdog(ctx);
        cancelAll(ctx);
        if (!masterOn(ctx)) return;

        showNext(ctx);

        boolean exact = true;
        if (Build.VERSION.SDK_INT >= 31) exact = am.canScheduleExactAlarms();
        long now = System.currentTimeMillis();

        Calendar day = Calendar.getInstance();
        for (int d = 0; d < DAYS_AHEAD; d++) {
            double[] t = timesFor(ctx, day.getTimeInMillis());
            Calendar start = Calendar.getInstance();
            start.setTimeInMillis(day.getTimeInMillis());
            start.set(Calendar.HOUR_OF_DAY, 0);
            start.set(Calendar.MINUTE, 0);
            start.set(Calendar.SECOND, 0);
            start.set(Calendar.MILLISECOND, 0);
            long startMs = start.getTimeInMillis();

            for (int i = 0; i < 6; i++) {
                // الشروق مش صلاة، بس المستخدم ممكن يفعّل تنبيه بيه (افتراضيًا مقفول)
                if (!prayerOn(ctx, i)) continue;

                long at = startMs + Math.round(t[i] * 60000.0);
                if (at > now + 5000) {
                    arm(ctx, am, exact, at, CODE_PRAYER + d * 10 + i, i, false, 0);
                }

                int pre = preMinutes(ctx, i);
                if (pre > 0) {
                    long preAt = at - pre * 60000L;
                    if (preAt > now + 5000) {
                        arm(ctx, am, exact, preAt, CODE_PRE + d * 10 + i, i, true, pre);
                    }
                }
            }
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    // ---------------------------------------------- إذن «التنبيه في وقته المضبوط»

    /**
     * هل النظام بيسمح بمنبهات دقيقة؟ من أندرويد ١٢ الإذن ده ممكن يبقى مرفوض،
     * ومن أندرويد ١٤ هو مرفوض افتراضيًا لأي تطبيق targetSdk 33+.
     */
    public static boolean exactAllowed(Context ctx) {
        if (Build.VERSION.SDK_INT < 31) return true;
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        return am != null && am.canScheduleExactAlarms();
    }

    /** محتاج المستخدم يسمح بالمنبهات الدقيقة. */
    public static boolean needsExact(Context ctx) {
        return Build.VERSION.SDK_INT >= 31 && !exactAllowed(ctx);
    }

    /** بيفتح شاشة النظام اللي فيها السماح. */
    public static void askExact(Activity a) {
        if (Build.VERSION.SDK_INT < 31) return;
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            i.setData(android.net.Uri.parse("package:" + a.getPackageName()));
            a.startActivity(i);
        } catch (Exception e) {
            try {
                a.startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }

    /** كود الحارس اليومي، بعيد عن أكواد الصلوات (0..29) والتذكيرات (100..129). */
    public static final int WATCHDOG_CODE = 900;
    /** كل ٦ ساعات: أقصر من نافذة الـ٣ أيام بكتير، وخفيف على النظام. */
    public static final long WATCHDOG_INTERVAL_MS = 6 * 60 * 60 * 1000L;

    /**
     * حارس بيتكرر كل ٦ ساعات وبيعيد الجدولة، عشان لو النظام مسح منبهات التطبيق السلسلة
     * ترجع لوحدها. بنلغي القديم قبل ما نحط الجديد عشان مايتكررش مع كل فتحة للتطبيق.
     */
    public static void armWatchdog(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = PendingIntent.getBroadcast(ctx, WATCHDOG_CODE,
                new Intent(ctx, WatchdogReceiver.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long first = System.currentTimeMillis() + WATCHDOG_INTERVAL_MS;
        try {
            am.cancel(pi);
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, first, pi);
        } catch (Exception e) {
            try {
                am.set(AlarmManager.RTC_WAKEUP, first, pi);
            } catch (Exception ignored) {
            }
        }
    }

    private static void arm(Context ctx, AlarmManager am, boolean exact, long at, int code,
                            int index, boolean pre, int preMin) {
        Intent intent = new Intent(ctx, PrayerAlarmReceiver.class)
                .putExtra(EXTRA_PRAYER, index)
                .putExtra(EXTRA_LABEL, PRAYERS[index])
                .putExtra(EXTRA_PRE, pre)
                .putExtra(EXTRA_PRE_MIN, preMin);
        PendingIntent pi = PendingIntent.getBroadcast(ctx, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (exact) {
            // setAlarmClock is the only alarm type the system keeps exact in Doze and after a
            // reboot of the app process; it also shows the upcoming alarm in the status bar.
            PendingIntent show = PendingIntent.getActivity(ctx, code,
                    new Intent(ctx, MainActivity.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pi);
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    public static void cancelAll(Context ctx) {
        AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int d = 0; d < DAYS_AHEAD; d++) {
            for (int i = 0; i < 6; i++) {
                Intent intent = new Intent(ctx, PrayerAlarmReceiver.class);
                for (int code : new int[]{CODE_PRAYER + d * 10 + i, CODE_PRE + d * 10 + i}) {
                    PendingIntent pi = PendingIntent.getBroadcast(ctx, code, intent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                    am.cancel(pi);
                }
            }
        }
    }

    public static void showNow(Context ctx, int index, boolean pre, int preMin) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        initChannels(ctx);

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(ctx, 100 + index, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String time = PrayerCalc.hhmm(timesFor(ctx, System.currentTimeMillis())[index]);
        String title = pre
                ? "اقتربت صلاة " + PRAYERS[index]
                : "حان الآن وقت صلاة " + PRAYERS[index];
        String text = pre
                ? "بعد " + preMin + " دقيقة — " + time + " • " + city(ctx)
                : city(ctx) + " — " + time;

        boolean silent = prayerSilent(ctx, index);
        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(ctx, silent ? channelId(ctx, CHANNEL_SILENT) : channelFor(ctx, index))
                : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(content)
                .setAutoCancel(true)
                .setCategory(pre ? Notification.CATEGORY_REMINDER : Notification.CATEGORY_ALARM)
                .setPriority(pre ? Notification.PRIORITY_DEFAULT : Notification.PRIORITY_MAX)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (silent) {
            // صامت: مفيش شاشة أذان فوق القفل ومفيش صوت — إشعار عادي بس
            b.setPriority(Notification.PRIORITY_DEFAULT);
        } else if (!pre) {
            // full-screen intent: the adhan screen comes up over the lock screen like a call.
            b.setFullScreenIntent(content, true);
        }
        nm.notify((pre ? 300 : 200) + index, b.build());
    }

    // -------------------------------------------------- الصلاة القادمة (إشعار ثابت)

    public static final String KEY_NEXT_ON = "next_notif_on";
    public static final int ID_NEXT = 100;

    public static boolean nextNotificationOn(Context ctx) {
        return prefs(ctx).getBoolean(KEY_NEXT_ON, true);
    }

    public static void setNextNotificationOn(Context ctx, boolean on) {
        prefs(ctx).edit().putBoolean(KEY_NEXT_ON, on).apply();
        if (on) showNext(ctx); else cancelNext(ctx);
    }

    public static void cancelNext(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(ID_NEXT);
    }

    /** الصلاة القادمة وكم باقي عليها، في إشعار ثابت بيحدث مع كل جدولة. */
    /** فهرس الصلاة القادمة وميعادها بالمللي: {الفهرس، الميعاد}. */
    public static long[] nextPrayer(Context ctx) {
        long now = System.currentTimeMillis();
        double[] t = timesFor(ctx, now);
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        long startMs = start.getTimeInMillis();
        for (int i = 0; i < 6; i++) {
            if (i == PrayerCalc.SUNRISE) continue;
            long when = startMs + Math.round(t[i] * 60000.0);
            if (when > now) return new long[]{i, when};
        }
        // بعد العشاء: الفجر بتاع بكرة. بنمشي على اليوم اللي بعده بالتقويم مش +٢٤ ساعة،
        // عشان ليلة تغيير التوقيت الصيفي اليوم بيبقى ٢٣ أو ٢٥ ساعة.
        Calendar tomorrow = Calendar.getInstance();
        tomorrow.add(Calendar.DAY_OF_MONTH, 1);
        tomorrow.set(Calendar.HOUR_OF_DAY, 0);
        tomorrow.set(Calendar.MINUTE, 0);
        tomorrow.set(Calendar.SECOND, 0);
        tomorrow.set(Calendar.MILLISECOND, 0);
        long tomorrowStart = tomorrow.getTimeInMillis();
        double[] t2 = timesFor(ctx, tomorrowStart);
        return new long[]{PrayerCalc.FAJR,
                tomorrowStart + Math.round(t2[PrayerCalc.FAJR] * 60000.0)};
    }

    /**
     * أساس عدّاد الإشعار: «دلوقتي» على ساعة elapsedRealtime + الباقي على الصلاة.
     * العدّاد بيعرض (الأساس − الوقت الحالي)، فبيقل لوحده من غير إعادة نشر.
     */
    public static long countdownBase(long nowMs, long prayerAtMs) {
        return android.os.SystemClock.elapsedRealtime() + Math.max(0, prayerAtMs - nowMs);
    }

    /** الباقي اللي العدّاد هيعرضه بعد ما يعدّي elapsedSinceNow مللي من دلوقتي. */
    public static long countdownLeft(long base, long elapsedSinceNow) {
        return Math.max(0, base - android.os.SystemClock.elapsedRealtime() - elapsedSinceNow);
    }

    public static void showNext(Context ctx) {
        if (!nextNotificationOn(ctx)) return;
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        initChannels(ctx);

        long now = System.currentTimeMillis();
        double[] t = timesFor(ctx, now);
        long[] np = nextPrayer(ctx);
        int next = (int) np[0];
        long at = np[1];

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(ctx, 401, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // العدّاد جوه RemoteViews بيتحرك لوحده. قبل كده كان نص ثابت اتكتب وقت النشر وفضل
        // واقف: الساعة ٣:٤٠ والإشعار بيقول «باقي ٢:١٨» لأن الحساب اتعمل ٢:٣٦.
        RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.notif_next);
        String title = Ui.arabicDigits("الصلاة القادمة: " + PRAYERS[next] + " "
                + PrayerCalc.hhmm(t[next]));
        views.setTextViewText(R.id.notif_title, title);
        views.setTextViewText(R.id.notif_city, city(ctx));
        views.setChronometer(R.id.notif_chrono, countdownBase(now, at), null, true);
        if (Build.VERSION.SDK_INT >= 24) views.setChronometerCountDown(R.id.notif_chrono, true);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(ctx, channelId(ctx, CHANNEL_NEXT))
                : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setCustomContentView(views)
                .setContentIntent(content)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_STATUS)
                .setPriority(Notification.PRIORITY_LOW);
        // القديم بيتشال قبل الجديد عشان مايفضلش إشعار قديم معلّق بنفس المعرّف
        nm.cancel(ID_NEXT);
        nm.notify(ID_NEXT, b.build());
    }

    /**
     * إشعار الأذان اللي بيشغّل الصوت بنفسه (خدمة الأذان): قناة صامتة + زرار إيقاف.
     * الصوت هنا مش مسؤولية النظام، عشان كده مفيش احتمال إنه يطلع ساكت.
     */
    public static Notification adhanNotification(Context ctx, int index, boolean pre, int preMin,
                                                boolean preview) {
        index = Math.max(0, Math.min(5, index));
        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(ctx, 700 + index, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stopIntent = new Intent(ctx, AdhanService.class).setAction(AdhanService.ACTION_STOP);
        PendingIntent stop = PendingIntent.getService(ctx, 800 + index, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String time = PrayerCalc.hhmm(timesFor(ctx, System.currentTimeMillis())[index]);
        String title = preview
                ? "تجربة صوت الأذان — " + soundName(ctx)
                : (pre ? "اقتربت صلاة " + PRAYERS[index] : "حان الآن وقت صلاة " + PRAYERS[index]);
        String text = preview
                ? "الأذان شغّال دلوقتي. لو مش سامع حاجة، زوّد صوت المنبه في الموبايل."
                : (pre ? "بعد " + preMin + " دقيقة — " + time + " • " + city(ctx)
                       : city(ctx) + " — " + time);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(ctx, CHANNEL_ADHAN)
                : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(Ui.arabicDigits(title))
                .setContentText(Ui.arabicDigits(text))
                .setContentIntent(content)
                .setOngoing(true)
                .setAutoCancel(false)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_ALARM)
                .setPriority(Notification.PRIORITY_MAX)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(R.drawable.ic_notification, "إيقاف الأذان", stop);
        if (!pre && !preview) {
            b.setFullScreenIntent(content, true);
        }
        return b.build();
    }

    public static final int ID_SUNRISE = 210;

    /**
     * تنبيه الشروق: إشعار بنغمة عادية (مفيش أذان للشروق، الشروق مش صلاة).
     * بيقول للمستخدم إن وقت الفجر خلص.
     */
    public static void showSunrise(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        initChannels(ctx);

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(ctx, 402, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String time = PrayerCalc.hhmm(timesFor(ctx, System.currentTimeMillis())[PrayerCalc.SUNRISE]);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(ctx, channelFor(ctx, PrayerCalc.SUNRISE))
                : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(Ui.arabicDigits("طلعت الشمس — انتهى وقت صلاة الفجر"))
                .setContentText(Ui.arabicDigits(time + " • " + city(ctx)))
                .setContentIntent(content)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setPriority(Notification.PRIORITY_HIGH)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        nm.notify(ID_SUNRISE, b.build());
    }

    /** Posts a sample notification for the next prayer, so the user can hear the chosen sound. */
    public static void showTest(Context ctx) {
        double[] t = timesFor(ctx, System.currentTimeMillis());
        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        long startMs = start.getTimeInMillis();
        long now = System.currentTimeMillis();
        int next = PrayerCalc.FAJR;
        for (int i = 0; i < 6; i++) {
            if (i == PrayerCalc.SUNRISE) continue;
            if (startMs + Math.round(t[i] * 60000.0) > now) { next = i; break; }
        }
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        initChannels(ctx);

        Intent open = new Intent(ctx, MainActivity.class);
        PendingIntent content = PendingIntent.getActivity(ctx, 400, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(ctx, channelFor(ctx, next))
                : new Notification.Builder(ctx);
        b.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("تجربة تنبيه — صلاة " + PRAYERS[next])
                .setContentText(Ui.arabicDigits("هذا هو شكل التنبيه وصوته: " + PrayerCalc.hhmm(t[next])))
                .setContentIntent(content)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER);
        nm.notify(500, b.build());
    }
}
