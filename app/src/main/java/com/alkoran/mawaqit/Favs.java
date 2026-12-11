package com.alkoran.mawaqit;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * المفضلة: آيات وأدعية وأحاديث محفوظة على الجهاز. كل مفتاح بيبدأ بنوع المحتوى:
 * «ayah|سورة|آية» أو «dua|القسم|المرجع» أو «hadith|المجموعة|الكتاب|الرقم».
 * المفاتيح القديمة (٣ أجزاء بلا نوع) بتتقري كأحاديث، فالمحفوظ قبل التوسّع مايضيعش.
 */
public final class Favs {

    private static final String KEY = "favs";

    private Favs() {}

    public static final String KIND_HADITH = "hadith";
    public static final String KIND_AYAH = "ayah";
    public static final String KIND_DUA = "dua";

    public static String ref(String collection, int book, String number) {
        return KIND_HADITH + "|" + collection + "|" + book + "|" + number;
    }

    public static String ayah(int surah, int ayah) {
        return KIND_AYAH + "|" + surah + "|" + ayah;
    }

    public static String dua(String category, String reference) {
        return KIND_DUA + "|" + category + "|" + reference;
    }

    /** نوع المفتاح. أي مفتاح قديم بلا نوع بيتعامل كحديث. */
    public static String kind(String ref) {
        String[] p = ref == null ? new String[0] : ref.split("\\|");
        if (p.length >= 2
                && (KIND_AYAH.equals(p[0]) || KIND_DUA.equals(p[0]) || KIND_HADITH.equals(p[0]))) {
            return p[0];
        }
        return KIND_HADITH;
    }

    public static List<String> all(Context c) {
        List<String> out = new ArrayList<>();
        String raw = PrayerScheduler.prefs(c).getString(KEY, "");
        if (raw.isEmpty()) return out;
        for (String line : raw.split("\n")) {
            if (line.trim().length() > 0) out.add(line.trim());
        }
        return out;
    }

    public static boolean has(Context c, String ref) {
        return all(c).contains(ref);
    }

    /** بيضيف أو بيشيل؛ بيرجع true لو الحديث بقى محفوظ. */
    public static boolean toggle(Context c, String ref) {
        List<String> list = all(c);
        boolean now;
        if (list.contains(ref)) {
            list.remove(ref);
            now = false;
        } else {
            list.add(0, ref);
            now = true;
        }
        StringBuilder sb = new StringBuilder();
        for (String r : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(r);
        }
        PrayerScheduler.prefs(c).edit().putString(KEY, sb.toString()).apply();
        return now;
    }

    public static void remove(Context c, String ref) {
        List<String> list = all(c);
        if (!list.remove(ref)) return;
        StringBuilder sb = new StringBuilder();
        for (String r : list) {
            if (sb.length() > 0) sb.append('\n');
            sb.append(r);
        }
        PrayerScheduler.prefs(c).edit().putString(KEY, sb.toString()).apply();
    }
}
