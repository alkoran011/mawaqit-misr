package com.alkoran.mawaqit;

import android.content.Context;
import android.content.SharedPreferences;

/** Where the reader stopped, and the ayah he marked. Both survive closing the app. */
public final class QuranReader {

    private static final String LAST_PAGE = "mushaf_page";
    private static final String MARK_AYAH = "mushaf_mark_ayah";
    private static final String MARK_PAGE = "mushaf_mark_page";

    private QuranReader() {}

    private static SharedPreferences p(Context c) {
        return PrayerScheduler.prefs(c);
    }

    public static int lastPage(Context c) {
        int page = p(c).getInt(LAST_PAGE, 1);
        return page < 1 ? 1 : (page > Mushaf.PAGES ? Mushaf.PAGES : page);
    }

    public static void setLastPage(Context c, int page) {
        p(c).edit().putInt(LAST_PAGE, page).apply();
    }

    /** "2:255" or null. */
    public static String mark(Context c) {
        String s = p(c).getString(MARK_AYAH, null);
        return s == null || s.isEmpty() ? null : s;
    }

    public static int markPage(Context c) {
        return p(c).getInt(MARK_PAGE, 0);
    }

    public static void setMark(Context c, String ayah, int page) {
        p(c).edit().putString(MARK_AYAH, ayah).putInt(MARK_PAGE, page).apply();
    }

    public static void clearMark(Context c) {
        p(c).edit().remove(MARK_AYAH).remove(MARK_PAGE).apply();
    }

    /** "البقرة ٢٥٥" for the chip on screen. */
    public static String markLabel(Context c) {
        String mark = mark(c);
        if (mark == null) return "";
        String[] parts = mark.split(":");
        if (parts.length != 2) return "";
        try {
            int surah = Integer.parseInt(parts[0]);
            int ayah = Integer.parseInt(parts[1]);
            return surahName(c, surah) + " " + Mushaf.arabic(ayah);
        } catch (NumberFormatException e) {
            return "";
        }
    }

    public static String surahName(Context c, int surah) {
        org.json.JSONArray list = ContentUi.array(ContentUi.quran(c), "surahs");
        org.json.JSONObject s = list.optJSONObject(surah - 1);
        return s == null ? "" : s.optString("name");
    }

    /** عدد آيات سورة، من الحزمة المتحققة نفسها. */
    public static int ayahCount(Context c, int surah) {
        org.json.JSONObject s = ContentUi.array(ContentUi.quran(c), "surahs").optJSONObject(surah - 1);
        return s == null ? 0 : ContentUi.array(s, "ayahs").length();
    }

    /** Text of one ayah exactly as it stands in the verified package. */
    public static String ayahText(Context c, String key) {
        String[] parts = key.split(":");
        if (parts.length != 2) return "";
        try {
            int surah = Integer.parseInt(parts[0]);
            int ayah = Integer.parseInt(parts[1]);
            org.json.JSONObject s = ContentUi.array(ContentUi.quran(c), "surahs").optJSONObject(surah - 1);
            if (s == null) return "";
            org.json.JSONObject a = ContentUi.array(s, "ayahs").optJSONObject(ayah - 1);
            return a == null ? "" : a.optString("text");
        } catch (NumberFormatException e) {
            return "";
        }
    }
}
