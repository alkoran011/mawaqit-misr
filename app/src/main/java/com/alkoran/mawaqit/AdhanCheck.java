package com.alkoran.mawaqit;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * فحص الأذان: بيقول للمستخدم بالظبط إيه اللي ناقص عشان يسمع الأذان، وكل سطر جنبه إصلاحه.
 *
 * الفحص بيقرأ حالة النظام الحقيقية (مش إعدادات التطبيق): إذن الإشعارات، صوت القناة
 * اللي النظام شايفه فعلًا، إذن المنبهات الدقيقة، الوضع الصامت، البطارية، وصوت المنبه.
 */
public final class AdhanCheck {

    public static final int FIX_NONE = 0;
    public static final int FIX_NOTIFICATIONS = 1;
    public static final int FIX_CHANNEL = 2;
    public static final int FIX_EXACT = 3;
    public static final int FIX_DND = 4;
    public static final int FIX_BATTERY = 5;
    public static final int FIX_VOLUME = 6;
    public static final int FIX_MASTER = 7;
    public static final int FIX_CHOOSE = 8;
    public static final int FIX_FULLSCREEN = 9;
    public static final int FIX_OEM = 10;

    public static final class Item {
        public final String label;
        public final boolean ok;
        public final String detail;
        public final int fix;
        public final String fixLabel;

        Item(String label, boolean ok, String detail, int fix, String fixLabel) {
            this.label = label;
            this.ok = ok;
            this.detail = detail;
            this.fix = fix;
            this.fixLabel = fixLabel;
        }
    }

    private AdhanCheck() {}

    public static List<Item> items(Context ctx) {
        List<Item> out = new ArrayList<>();
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);

        boolean notif = nm != null && nm.areNotificationsEnabled();
        out.add(new Item("الإشعارات مسموحة للتطبيق", notif,
                notif ? "مسموحة" : "مقفولة — التنبيه مش هيظهر خالص",
                notif ? FIX_NONE : FIX_NOTIFICATIONS, "افتح الإعدادات"));

        boolean master = PrayerScheduler.masterOn(ctx);
        out.add(new Item("تنبيه وقت الصلاة مفعّل", master,
                master ? "مفعّل" : "مقفول — مفيش تنبيه هييجي",
                master ? FIX_NONE : FIX_MASTER, "فعّله"));

        Uri wanted = PrayerScheduler.soundUriFor(ctx);
        boolean chosen = wanted != null;
        out.add(new Item("صوت الأذان مختار", chosen,
                chosen ? PrayerScheduler.soundName(ctx) : "الصوت الحالي «بدون صوت» — مفيش صوت هيطلع",
                chosen ? FIX_NONE : FIX_CHOOSE, "خلّيه أذان التطبيق"));

        String channelId = PrayerScheduler.channelFor(ctx, PrayerCalc.ASR);
        NotificationChannel ch = nm == null ? null : nm.getNotificationChannel(channelId);
        Uri actual = ch == null ? null : ch.getSound();
        boolean soundOk = ch != null && ch.getImportance() >= NotificationManager.IMPORTANCE_HIGH
                && sameUri(wanted, actual);
        String soundDetail;
        if (ch == null) {
            soundDetail = "القناة مش موجودة — هنعملها";
        } else if (!sameUri(wanted, actual)) {
            soundDetail = "صوت القناة القديم: " + describe(actual) + " — المفروض: " + describe(wanted);
        } else if (ch.getImportance() < NotificationManager.IMPORTANCE_HIGH) {
            soundDetail = "أهمية القناة " + ch.getImportance() + " (المفروض عالية)";
        } else {
            soundDetail = describe(actual);
        }
        out.add(new Item("صوت قناة التنبيه", soundOk, soundDetail,
                soundOk ? FIX_NONE : FIX_CHANNEL, "أعد بناء القناة"));

        boolean exact = true;
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager) ctx.getSystemService(Context.ALARM_SERVICE);
            exact = am != null && am.canScheduleExactAlarms();
        }
        out.add(new Item("التنبيه في وقته بالظبط", exact,
                exact ? "مسموح" : "غير مسموح — التنبيه ممكن يتأخر",
                exact ? FIX_NONE : FIX_EXACT, "اسمح"));

        boolean dnd = PrayerScheduler.canBypassDnd(ctx);
        out.add(new Item("يشتغل والموبايل صامت", dnd,
                dnd ? "مسموح — التنبيه بيخرق الصامت"
                        : "غير مسموح — في الصامت الكامل الصوت ممكن يتكتم",
                dnd ? FIX_NONE : FIX_DND, "اسمح"));

        Uri sound = PrayerScheduler.soundUriFor(ctx);
        boolean readable = readable(ctx, sound);
        out.add(new Item("ملف الأذان مقروء", readable,
                readable ? describe(sound) : "الملف مش مقروء — مفيش صوت هيطلع",
                readable ? FIX_NONE : FIX_CHOOSE, "خلّيه أذان التطبيق"));

        boolean battery = true;
        PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
        if (pm != null) battery = pm.isIgnoringBatteryOptimizations(ctx.getPackageName());
        out.add(new Item("البطارية مش موقفة التطبيق", battery,
                battery ? "التطبيق مستثنى من تحسين البطارية" : "محتاج تستثنيه عشان التنبيه ما يتأخرش",
                battery ? FIX_NONE : FIX_BATTERY, "اسمح"));

        // أندرويد ١٤+: إذن «الشاشة الكاملة» بقى لازم يتسمح يدوي. لو مرفوض، الصوت بيشتغل
        // لكن شاشة الأذان فوق القفل مش بتطلع.
        if (Build.VERSION.SDK_INT >= 34 && nm != null) {
            boolean full;
            try {
                full = nm.canUseFullScreenIntent();
            } catch (Exception e) {
                full = true;   // لو النظام مش بيرد، ما نزعجش المستخدم بسطر ناقص
            }
            out.add(new Item("شاشة الأذان فوق القفل", full,
                    full ? "مسموحة" : "غير مسموحة — الصوت هيشتغل بس الشاشة مش هتطلع",
                    full ? FIX_NONE : FIX_FULLSCREEN, "اسمح"));
        }

        // شركات الموبايلات بتمنع التطبيق من الشغل في الخلفية، والحل خطوات يدوية عندها
        String maker = maker();
        if (!maker.isEmpty()) {
            out.add(new Item("تشغيل مواقيتي في الخلفية — " + maker, true,
                    steps(maker), FIX_OEM, "افتح الإعدادات"));
        }

        out.add(clockItem(ctx));
        out.add(lastAttempt(ctx));

        AudioManager audio = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        int vol = audio == null ? 0 : audio.getStreamVolume(AudioManager.STREAM_ALARM);
        int max = audio == null ? 0 : audio.getStreamMaxVolume(AudioManager.STREAM_ALARM);
        int percent = max <= 0 ? 0 : Math.round(vol * 100f / max);
        boolean loud = vol > 0;
        out.add(new Item("صوت المنبه في الموبايل", loud,
                loud ? percent + "%" : "على صفر — الأذان مش هيتسمع",
                loud ? FIX_NONE : FIX_VOLUME, "زوّد الصوت"));

        return out;
    }

    /**
     * الساعة دلوقتي والصلاة الجاية والفرق بينهم — بيتحسب في لحظة العرض من ساعة الجهاز،
     * عشان لو العدّاد في الإشعار اتجمّد نعرف من الشاشة نفسها.
     */
    private static Item clockItem(Context ctx) {
        long now = System.currentTimeMillis();
        long[] np = PrayerScheduler.nextPrayer(ctx);
        int index = (int) np[0];
        long left = Math.max(0, np[1] - now);
        String text = "الساعة " + hhmm(now) + " • " + PrayerScheduler.PRAYERS[index] + " "
                + hhmm(np[1]) + " • باقي " + PrayerCalc.duration(left / 60000.0);
        return new Item("الساعة والصلاة الجاية", true, Ui.arabicDigits(text), FIX_NONE, "");
    }

    private static String hhmm(long ms) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ms);
        return PrayerCalc.hhmm(c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE));
    }

    /** آخر محاولة تشغيل أذان: خدمة ولا إشعار بس، ومن إمتى. */
    private static Item lastAttempt(Context ctx) {
        String last = PrayerScheduler.lastAdhan(ctx);
        long at = PrayerScheduler.lastAdhanAt(ctx);
        String when = at <= 0 ? ""
                : " — من " + Ui.arabicDigits(String.valueOf(Math.max(0,
                        (System.currentTimeMillis() - at) / 60000L))) + " دقيقة";
        if (last == null) {
            return new Item("آخر محاولة أذان", true, "لسه مافيش محاولة على الجهاز", FIX_NONE, "");
        }
        if ("playing".equals(last) || "service".equals(last)) {
            return new Item("آخر محاولة أذان", true,
                    "خدمة الأذان اشتغلت والصوت بدأ" + when, FIX_NONE, "");
        }
        if ("service-refused".equals(last)) {
            return new Item("آخر محاولة أذان", false,
                    "النظام رفض خدمة الأذان — اتشغّل إشعار بالصوت بس" + when, FIX_NONE, "");
        }
        if ("player-failed".equals(last)) {
            return new Item("آخر محاولة أذان", false,
                    "ملف الصوت مشتغلش — اتشغّل إشعار بالصوت بس" + when, FIX_NONE, "");
        }
        return new Item("آخر محاولة أذان", false,
                "الخدمة اترفضت فاتشغّل إشعار عادي" + when, FIX_NONE, "");
    }

    /** هل الملف اللي هنشغّله موجود ومقروء فعلًا؟ */
    private static boolean readable(Context ctx, Uri uri) {
        if (uri == null) return false;
        try {
            if ("android.resource".equals(uri.getScheme())) {
                int id = Integer.parseInt(String.valueOf(uri.getLastPathSegment()));
                ctx.getResources().getResourceName(id);
                java.io.InputStream in = ctx.getResources().openRawResource(id);
                int b = in.read();
                in.close();
                return b >= 0;
            }
            java.io.InputStream in = ctx.getContentResolver().openInputStream(uri);
            if (in == null) return false;
            int b = in.read();
            in.close();
            return b >= 0;
        } catch (Exception e) {
            return false;
        }
    }

    /** شاومي/ريد مي/بوكو: النظام بيقفل تنبيهات التطبيق لو البدء التلقائي مقفول، ومفيش طريقة نقراه. */
    public static boolean needsAutostartHint(Context ctx) {
        String m = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.toLowerCase();
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco");
    }

    /** كل حاجة تمام؟ */
    public static boolean ready(Context ctx) {
        for (Item i : items(ctx)) if (!i.ok) return false;
        return true;
    }

    /** أقل عدد من الحاجات الناقصة، للعرض في سطر واحد. */
    public static int problems(Context ctx) {
        int n = 0;
        for (Item i : items(ctx)) if (!i.ok) n++;
        return n;
    }

    private static boolean sameUri(Uri a, Uri b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return a.toString().equals(b.toString());
    }

    private static String describe(Uri u) {
        if (u == null) return "بدون صوت";
        String s = u.toString();
        if (s.startsWith("android.resource://")) return "أذان مضمّن في التطبيق";
        if (s.contains("mawaqit")) return "ملف أذان محفوظ في التطبيق";
        return "نغمة من الجهاز";
    }

    /** اسم الشركة بالعربي، وبس للماركات اللي معروفة إنها بتقتل التطبيقات. */
    static String maker() {
        String m = ((Build.MANUFACTURER == null ? "" : Build.MANUFACTURER) + " "
                + (Build.BRAND == null ? "" : Build.BRAND)).toLowerCase();
        if (m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) return "شاومي";
        if (m.contains("oppo") || m.contains("realme")) return "أوبو";
        if (m.contains("vivo") || m.contains("iqoo")) return "فيفو";
        if (m.contains("huawei") || m.contains("honor")) return "هواوي";
        if (m.contains("samsung")) return "سامسونج";
        if (m.contains("oneplus")) return "ون بلس";
        return "";
    }

    /** خطوات الجهاز اللي مع المستخدم، بلغته. */
    static String steps(String maker) {
        switch (maker) {
            case "شاومي":
                return "الإعدادات ← التطبيقات ← إدارة التطبيقات ← مواقيتي: فعّل «تشغيل تلقائي»، "
                        + "وخلّي «توفير البطارية» على «بدون قيود».";
            case "أوبو":
                return "الإعدادات ← التطبيقات ← مواقيتي ← استخدام البطارية: اختار «السماح بالتشغيل "
                        + "في الخلفية»، وفعّل «التشغيل التلقائي».";
            case "فيفو":
                return "الإعدادات ← التطبيقات ← مواقيتي ← التشغيل في الخلفية: فعّله، "
                        + "وفي «i Manager» ← إدارة التشغيل التلقائي فعّل مواقيتي.";
            case "هواوي":
                return "الإعدادات ← التطبيقات ← مواقيتي ← استهلاك الطاقة: اختار «إدارة يدوي»، "
                        + "وفعّل «تشغيل تلقائي» و«تشغيل في الخلفية».";
            case "سامسونج":
                return "الإعدادات ← العناية بالجهاز ← البطارية ← حدود استخدام الخلفية: "
                        + "شيل مواقيتي من «التطبيقات النائمة»، وخليها «بدون قيود».";
            case "ون بلس":
                return "الإعدادات ← التطبيقات ← مواقيتي ← البطارية: اختار «بدون قيود»، "
                        + "وفعّل «تشغيل تلقائي».";
            default:
                return "";
        }
    }

    /**
     * بيفتح شاشة التشغيل التلقائي عند الشركة لو موجودة، وإلا شاشة بيانات التطبيق
     * (منها البطارية والأذونات). كل حاجة في try/catch لأن الشاشات دي مش مضمونة.
     */
    static void openAutostart(android.app.Activity a) {
        String[][] known = {
                {"شاومي", "com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"},
                {"أوبو", "com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                {"فيفو", "com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
                {"هواوي", "com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"},
        };
        String maker = maker();
        for (String[] row : known) {
            if (!row[0].equals(maker)) continue;
            try {
                android.content.Intent i = new android.content.Intent();
                i.setComponent(new android.content.ComponentName(row[1], row[2]));
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return;
            } catch (Exception ignored) {
            }
        }
        try {
            android.content.Intent i = new android.content.Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            i.setData(Uri.parse("package:" + a.getPackageName()));
            a.startActivity(i);
        } catch (Exception e) {
            try {
                a.startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }
}
