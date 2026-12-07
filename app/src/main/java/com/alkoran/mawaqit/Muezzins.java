package com.alkoran.mawaqit;

import android.content.Context;
import android.net.Uri;

/**
 * المؤذنون: تسجيلات أذان حرة من ويكيميديا كومنز، كل واحد بترخيصه ومصدره مكتوبين في شاشة المصادر.
 * مفيش أي تسجيل ترخيصه مش واضح، ومفيش تسجيل لمؤذن معروف من غير إذن مكتوب.
 * الأسماء هنا أرقام مش أسماء مؤذنين، لأن ملفات المصدر مش مسمّية صاحب الصوت.
 */
public final class Muezzins {

    public static final class M {
        public final int raw;
        public final String name;
        public final String title;
        public final String licence;
        public final String author;
        public final String source;

        M(int raw, String name, String title, String licence, String author, String source) {
            this.raw = raw;
            this.name = name;
            this.title = title;
            this.licence = licence;
            this.author = author;
            this.source = source;
        }
    }

    public static final M[] LIST = {
            new M(R.raw.adhan_m1, "أذان ١", "Adhan.ogg", "CC0",
                    "Aishatu98",
                    "https://commons.wikimedia.org/wiki/File:Adhan.ogg"),
            new M(R.raw.adhan_m2, "أذان ٢", "Beautiful adhan.ogg", "CC0",
                    "مستخدم ويكيميديا كومنز",
                    "https://commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg"),
            new M(R.raw.adhan_m3, "أذان ٣", "Adhan wiki.oga", "CC BY-SA 3.0",
                    "Jarih",
                    "https://commons.wikimedia.org/wiki/File:Adhan_wiki.oga"),
            new M(R.raw.adhan_m4, "أذان ٤", "Azan.ogg", "CC BY-SA 4.0",
                    "مستخدم ويكيميديا كومنز",
                    "https://commons.wikimedia.org/wiki/File:Azan.ogg"),
            new M(R.raw.adhan_m5, "أذان ٥", "Islamic call to worship.oga", "CC BY-SA 4.0",
                    "مستخدم ويكيميديا كومنز",
                    "https://commons.wikimedia.org/wiki/File:Islamic_call_to_worship.oga"),
    };

    /** -1 معناها أذان التطبيق الأصلي. */
    public static final int APP_ADHAN = -1;

    private static final String KEY = "muezzin";

    private Muezzins() {}

    public static int index(Context c) {
        return PrayerScheduler.prefs(c).getInt(KEY, APP_ADHAN);
    }

    public static void setIndex(Context c, int i) {
        PrayerScheduler.prefs(c).edit().putInt(KEY, i).apply();
        PrayerScheduler.recreateChannels(c);
    }

    public static String name(Context c) {
        int i = index(c);
        return i >= 0 && i < LIST.length ? LIST[i].name : PrayerScheduler.BUNDLED_SOUND_NAME;
    }

    public static Uri sound(Context c) {
        int i = index(c);
        int raw = i >= 0 && i < LIST.length ? LIST[i].raw : R.raw.adhan;
        return Uri.parse("android.resource://" + c.getPackageName() + "/" + raw);
    }
}
