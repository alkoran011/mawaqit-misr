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

    /** هل المستخدم قرأ قبل كده وحفظ صفحة؟ */
    public static boolean hasSaved(Context c) {
        return p(c).contains(LAST_PAGE);
    }

    public static int lastPage(Context c) {
        int page = p(c).getInt(LAST_PAGE, 1);
        return page < 1 ? 1 : (page > Mushaf.PAGES ? Mushaf.PAGES : page);
    }

    public static void setLastPage(Context c, int page) {
        p(c).edit().putInt(LAST_PAGE, page).apply();
    }

    /* ---------- حدود القراءة: الجزء أو السورة اللي المستخدم اختارها ---------- */
    public static final String SCOPE_FIRST = "mushaf_scope_first";
    public static final String SCOPE_LAST = "mushaf_scope_last";
    public static final String SCOPE_LABEL = "mushaf_scope_label";
    /** مفتاح النطاق: "j:8" جزء، "s:110" سورة — بيخلّي «التالي» يكمّل للي بعده. */
    public static final String SCOPE_KEY = "mushaf_scope_key";

    /** أول صفحة في الحدود، ٠ يعني مفيش حدود (المصحف كله). */
    public static int scopeFirst(Context c) {
        return p(c).getInt(SCOPE_FIRST, 0);
    }

    public static int scopeLast(Context c) {
        return p(c).getInt(SCOPE_LAST, 0);
    }

    public static String scopeLabel(Context c) {
        String s = p(c).getString(SCOPE_LABEL, "");
        return s == null ? "" : s;
    }

    public static boolean hasScope(Context c) {
        return scopeFirst(c) > 0 && scopeLast(c) >= scopeFirst(c);
    }

    public static void setScope(Context c, int first, int last, String label) {
        setScope(c, first, last, label, "");
    }

    public static void setScope(Context c, int first, int last, String label, String key) {
        p(c).edit().putInt(SCOPE_FIRST, first).putInt(SCOPE_LAST, last)
                .putString(SCOPE_LABEL, label == null ? "" : label)
                .putString(SCOPE_KEY, key == null ? "" : key).apply();
    }

    public static String scopeKey(Context c) {
        String s = p(c).getString(SCOPE_KEY, "");
        return s == null ? "" : s;
    }

    /* حدود الآيات نفسها: الصفحات بتحدد مساحة العرض، والآيات بتحدد اللي بيتقص منها
       على صفحتي الحدود، عشان ما يظهرش من السورة أو الجزء اللي جنبها حاجة. */
    public static final String SCOPE_FROM_SURAH = "mushaf_scope_from_surah";
    public static final String SCOPE_FROM_AYAH = "mushaf_scope_from_ayah";
    public static final String SCOPE_TO_SURAH = "mushaf_scope_to_surah";
    public static final String SCOPE_TO_AYAH = "mushaf_scope_to_ayah";

    public static void setAyahScope(Context c, int fromSurah, int fromAyah,
                                    int toSurah, int toAyah) {
        p(c).edit()
                .putInt(SCOPE_FROM_SURAH, fromSurah).putInt(SCOPE_FROM_AYAH, fromAyah)
                .putInt(SCOPE_TO_SURAH, toSurah).putInt(SCOPE_TO_AYAH, toAyah).apply();
    }

    public static int scopeFromSurah(Context c) { return p(c).getInt(SCOPE_FROM_SURAH, 0); }
    public static int scopeFromAyah(Context c) { return p(c).getInt(SCOPE_FROM_AYAH, 0); }
    public static int scopeToSurah(Context c) { return p(c).getInt(SCOPE_TO_SURAH, 0); }
    public static int scopeToAyah(Context c) { return p(c).getInt(SCOPE_TO_AYAH, 0); }

    public static boolean hasAyahScope(Context c) {
        return scopeFromSurah(c) > 0 && scopeToSurah(c) > 0;
    }

    public static void clearScope(Context c) {
        p(c).edit().remove(SCOPE_FIRST).remove(SCOPE_LAST).remove(SCOPE_LABEL)
                .remove(SCOPE_KEY)
                .remove(SCOPE_FROM_SURAH).remove(SCOPE_FROM_AYAH)
                .remove(SCOPE_TO_SURAH).remove(SCOPE_TO_AYAH).apply();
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

    /**
     * نص الآية للعرض والمشاركة: البسملة في أول السورة مش جزء من الآية ١ (غير الفاتحة)،
     * فبنشيلها من النص المعروض بس — بيانات quran.json زي ما هي، مفيش أي تعديل عليها.
     */
    public static String ayahTextForDisplay(Context c, String key) {
        String t = ayahText(c, key);
        if (t.isEmpty()) return t;
        String[] parts = key.split(":");
        if (parts.length != 2) return t;
        try {
            int surah = Integer.parseInt(parts[0]);
            int ayah = Integer.parseInt(parts[1]);
            if (surah == 1 || ayah != 1) return t;
            String basmala = ayahText(c, "1:1");
            if (!basmala.isEmpty() && t.startsWith(basmala)) {
                String rest = t.substring(basmala.length()).trim();
                return rest.isEmpty() ? t : rest;
            }
        } catch (NumberFormatException ignored) { }
        return t;
    }

    /**
     * آية اليوم: بتتغيّر كل يوم وبتلف على المصحف كله، ونصها بيتقرأ من الحزمة المتحققة نفسها
     * (quran.json — Tanzil) بكود، مش مكتوب في الليّاوت. بترجع "سورة:آية|اسم السورة|النص".
     */
    public static String ayahOfTheDay(Context c) {
        org.json.JSONArray list = ContentUi.array(ContentUi.quran(c), "surahs");
        int total = 0;
        for (int i = 0; i < list.length(); i++) total += ContentUi.array(list.optJSONObject(i), "ayahs").length();
        if (total <= 0) return "";
        int idx = (int) Math.floorMod(java.time.LocalDate.now().toEpochDay(), (long) total);
        for (int i = 0; i < list.length(); i++) {
            org.json.JSONObject s = list.optJSONObject(i);
            int n = ContentUi.array(s, "ayahs").length();
            if (idx < n) {
                org.json.JSONObject a = ContentUi.array(s, "ayahs").optJSONObject(idx);
                return (i + 1) + ":" + (idx + 1) + "|" + s.optString("name") + "|" + a.optString("text");
            }
            idx -= n;
        }
        return "";
    }
}
