package com.alkoran.mawaqit;

import android.content.Context;

/**
 * القراء المتاحون للتشغيل: القائمة من واجهة quran.com المعروفة (api.quran.com v4)،
 * والاسم بالعربي زي ما هي بترجعه. اختيار القارئ محفوظ ويفضل بعد ما يقفل التطبيق.
 */
public final class Reciters {

    /** {id في quran.com, الاسم بالعربي, الاسم الإنجليزي} */
    public static final String[][] LIST = {
        {"7", "مشاري راشد العفاسي", "Mishari Rashid al-Afasy"},
        {"2", "عبد الباسط عبد الصمد (مرتل)", "AbdulBaset AbdulSamad"},
        {"1", "عبد الباسط عبد الصمد (مجود)", "AbdulBaset AbdulSamad"},
        {"6", "محمود خليل الحصري", "Mahmoud Khalil Al-Husary"},
        {"12", "محمود خليل الحصري (المعلم)", "Mahmoud Khalil Al-Husary"},
        {"9", "محمد صديق المنشاوي (مرتل)", "Mohamed Siddiq al-Minshawi"},
        {"8", "محمد صديق المنشاوي (مجود)", "Mohamed Siddiq al-Minshawi"},
        {"4", "أبو بكر الشاطري", "Abu Bakr al-Shatri"},
        {"3", "عبد الرحمن السديس", "Abdur-Rahman as-Sudais"},
        {"10", "سعود الشريم", "Sa`ud ash-Shuraym"},
        {"11", "محمد الطبلاوي", "Mohamed al-Tablawi"},
        {"5", "هاني الرفاعي", "Hani ar-Rifai"},
    };

    private static final String KEY = "reciter_id";
    private static final String DEFAULT_ID = "7";

    private Reciters() {}

    public static String id(Context c) {
        return PrayerScheduler.prefs(c).getString(KEY, DEFAULT_ID);
    }

    public static void setId(Context c, String id) {
        PrayerScheduler.prefs(c).edit().putString(KEY, id).apply();
    }

    public static String name(Context c) {
        return nameOf(id(c));
    }

    public static String nameOf(String id) {
        for (String[] r : LIST) if (r[0].equals(id)) return r[1];
        return LIST[0][1];
    }

    /** رابط طلب رابط صوت آية واحدة من الواجهة. */
    public static String ayahLookupUrl(String reciterId, int surah, int ayah) {
        return "https://api.quran.com/api/v4/recitations/" + reciterId
                + "/by_ayah/" + surah + ":" + ayah + "?fields=url";
    }

    /** رابط طلب صوت سورة كاملة من الواجهة. */
    public static String surahLookupUrl(String reciterId, int surah) {
        return "https://api.quran.com/api/v4/chapter_recitations/" + reciterId + "/" + surah;
    }

    /** كل ملفات الصوت بتتقدم من نفس السيرفر المعروف. */
    public static String absolute(String relative) {
        if (relative == null || relative.isEmpty()) return null;
        if (relative.startsWith("http://") || relative.startsWith("https://")) return relative;
        return "https://verses.quran.com/" + relative;
    }
}
