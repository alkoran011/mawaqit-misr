package com.alkoran.mawaqit;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** المفضلة: أحاديث محفوظة على الجهاز، بصيغة «المجموعة|الكتاب|رقم الحديث». */
public final class Favs {

    private static final String KEY = "favs";

    private Favs() {}

    public static String ref(String collection, int book, String number) {
        return collection + "|" + book + "|" + number;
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
