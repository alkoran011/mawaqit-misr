package com.alkoran.mawaqit;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The 604-page Madani mushaf layout. The words that get drawn, with their characters and
 * diacritics, come from content/quran-pages.txt itself (one word per record, with its ayah).
 * content/quran.json is a separate copy of the text used by other screens (ayah of the day,
 * search, tafsir, adhkar) and by the audit tests; nothing in the mushaf drawing reads it.
 */
public final class Mushaf {

    public static final int PAGES = 604;

    public static final class Word {
        public final String text;
        public final String ayah;      // "2:255"
        public final boolean end;      // the ayah number marker
        Word(String text, String ayah, boolean end) {
            this.text = text;
            this.ayah = ayah;
            this.end = end;
        }
    }

    public static final class Line {
        public final int n;
        public String title;           // surah name, when this line is a surah heading
        public String bismillah;       // bismillah text, when this line carries it
        public final List<Word> words = new ArrayList<>();
        Line(int n) { this.n = n; }
    }

    public static final class Page {
        public final int number;
        public int juz = 1;
        public String surahNames = "";
        public final List<Line> lines = new ArrayList<>();
        Page(int number) { this.number = number; }
    }

    private static List<Page> pages;
    private static final Map<Integer, Integer> surahPage = new HashMap<>();

    private Mushaf() {}

    /** Reads the layout once; later calls are free. */
    public static synchronized void load(Context c) {
        if (pages != null) return;
        List<Page> list = new ArrayList<>(PAGES + 4);
        String raw = ContentUi.read(c, "content/quran-pages.txt");
        Page cur = null;
        List<String> names = new ArrayList<>();
        for (String row : raw.split("\n")) {
            if (row.isEmpty()) continue;
            if (row.charAt(0) == '#') {
                String[] h = row.split("\t");
                if (h.length >= 3 && "#surah".equals(h[0])) {
                    try {
                        surahPage.put(Integer.parseInt(h[1]), Integer.parseInt(h[2]));
                    } catch (NumberFormatException ignored) { }
                }
                continue;
            }
            String[] f = row.split("\t", 5);
            if (f.length < 4) continue;
            int pageNo, lineNo, juz = 1;
            try {
                pageNo = Integer.parseInt(f[0]);
                lineNo = Integer.parseInt(f[1]);
                if (f.length >= 5) juz = Integer.parseInt(f[4]);
            } catch (NumberFormatException e) {
                continue;
            }
            if (cur == null || cur.number != pageNo) {
                if (cur != null) finish(cur, names);
                cur = new Page(pageNo);
                cur.juz = juz;
                names = new ArrayList<>();
                list.add(cur);
            }
            Line line = new Line(lineNo);
            String kind = f[2];
            if ("T".equals(kind)) {
                line.title = f[3];
                names.add(f[3]);
            } else if ("B".equals(kind)) {
                line.bismillah = f[3];
            } else if ("W".equals(kind)) {
                for (String tok : f[3].split("\u0001")) {
                    String[] t = tok.split("\u0002", 3);
                    if (t.length < 3) continue;
                    // علامة نهاية الآية (۝) في خط المجمع بتترسم وردة فاضية، والرقم بعده
                    // بيرسم وردة تانية برقمه جواها — فبنسيب الرقم لوحده عشان تطلع وردة واحدة
                    String word = t[0].replace("\u06DD", "");
                    line.words.add(new Word(word, t[1], "1".equals(t[2])));
                }
            }
            cur.lines.add(line);
        }
        if (cur != null) finish(cur, names);
        pages = list;
    }

    private static void finish(Page p, List<String> names) {
        StringBuilder sb = new StringBuilder();
        for (String n : names) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(n);
        }
        p.surahNames = sb.toString();
    }

    public static synchronized Page page(Context c, int number) {
        load(c);
        if (pages == null || pages.isEmpty()) return new Page(1);
        if (number < 1) number = 1;
        if (number > pages.size()) number = pages.size();
        return pages.get(number - 1);
    }

    private static final Map<String, Integer> ayahPage = new HashMap<>();

    /** الصفحة اللي فيها الآية دي، عشان التقليب يمشي مع الصوت. */
    public static synchronized int pageOfAyah(Context c, int surah, int ayah) {
        String key = surah + ":" + ayah;
        Integer hit = ayahPage.get(key);
        if (hit != null) return hit;
        load(c);
        if (pages == null) return 0;
        for (int i = pageOfSurahLoaded(surah) - 1; i < pages.size(); i++) {
            Page pg = pages.get(i);
            for (Line ln : pg.lines) {
                for (Word w : ln.words) {
                    if (key.equals(w.ayah)) {
                        ayahPage.put(key, pg.number);
                        return pg.number;
                    }
                }
            }
            if (pg.number > pageOfSurahLoaded(surah) + 40) break;
        }
        return 0;
    }

    /**
     * صفحة أول السورة. لازم تقرا الجدول الأول: قبل كده كانت الخريطة فاضية لأن `load`
     * ما اتناداتش، فكل سورة كانت بترجع صفحة ١ — يعني اختيار أي سورة كان بيفتح الفاتحة.
     */
    public static int pageOfSurah(Context c, int surah) {
        load(c);
        Integer p = surahPage.get(surah);
        return p == null ? 1 : p;
    }

    /** نسخة داخلية للمكان اللي الجدول فيه متحمّل بالفعل. */
    private static int pageOfSurahLoaded(int surah) {
        Integer p = surahPage.get(surah);
        return p == null ? 1 : p;
    }

    /**
     * الحزب والربع بتاع أول آية في الصفحة. الجدول في content/hizb.json: ٦٠ حزب و ٢٤٠ ربع
     * ببداية كل واحد بالسورة والآية، من واجهة Quran.com (api.quran.com/api/v4/hizbs).
     */
    private static int[] hizbSurah, hizbAyah, rubSurah, rubAyah;

    private static synchronized void loadHizb(Context c) {
        if (hizbSurah != null) return;
        List<Integer> hs = new ArrayList<>(), ha = new ArrayList<>();
        List<Integer> rs = new ArrayList<>(), ra = new ArrayList<>();
        try {
            org.json.JSONObject o = new org.json.JSONObject(ContentUi.read(c, "content/hizb.json"));
            org.json.JSONArray h = o.getJSONArray("hizb");
            for (int i = 0; i < h.length(); i++) {
                hs.add(h.getJSONObject(i).getInt("surah"));
                ha.add(h.getJSONObject(i).getInt("ayah"));
            }
            org.json.JSONArray r = o.getJSONArray("rub");
            for (int i = 0; i < r.length(); i++) {
                rs.add(r.getJSONObject(i).getInt("surah"));
                ra.add(r.getJSONObject(i).getInt("ayah"));
            }
        } catch (Exception e) {
            hs.clear(); ha.clear(); rs.clear(); ra.clear();
        }
        hizbSurah = new int[hs.size()];
        hizbAyah = new int[ha.size()];
        for (int i = 0; i < hs.size(); i++) { hizbSurah[i] = hs.get(i); hizbAyah[i] = ha.get(i); }
        rubSurah = new int[rs.size()];
        rubAyah = new int[ra.size()];
        for (int i = 0; i < rs.size(); i++) { rubSurah[i] = rs.get(i); rubAyah[i] = ra.get(i); }
    }

    /** أول آية في الصفحة: "سورة:آية" أو null لو الصفحة فاضية. */
    public static String firstAyah(Page p) {
        if (p == null) return null;
        for (Line ln : p.lines) {
            for (Word w : ln.words) {
                if (w.ayah != null) return w.ayah;
            }
        }
        return null;
    }

    /** رقم آخر بداية (حزب أو ربع) أصغر من أو تساوي الآية دي. */
    private static int indexOf(int[] surahs, int[] ayahs, int surah, int ayah) {
        int found = 0;
        for (int i = 0; i < surahs.length; i++) {
            if (surahs[i] < surah || (surahs[i] == surah && ayahs[i] <= ayah)) found = i + 1;
            else break;
        }
        return found;
    }

    /** الحزب ١..٦٠ اللي فيه أول آية في الصفحة (٠ لو الجدول مش موجود). */
    public static int hizbOf(Context c, Page p) {
        loadHizb(c);
        String a = firstAyah(p);
        if (a == null || hizbSurah.length == 0) return 0;
        String[] k = a.split(":");
        return indexOf(hizbSurah, hizbAyah, Integer.parseInt(k[0]), Integer.parseInt(k[1]));
    }

    /** الربع ١..٢٤٠ اللي فيه أول آية في الصفحة (٠ لو الجدول مش موجود). */
    public static int rubOf(Context c, Page p) {
        loadHizb(c);
        String a = firstAyah(p);
        if (a == null || rubSurah.length == 0) return 0;
        String[] k = a.split(":");
        return indexOf(rubSurah, rubAyah, Integer.parseInt(k[0]), Integer.parseInt(k[1]));
    }

    /* ---------- حدود الجزء بالسورة والآية (من نفس جدول الأحزاب) ---------- */

    /** عدد آيات سورة من بيانات المصحف نفسه. */
    public static int ayahCount(Context c, int surah) {
        try {
            org.json.JSONArray list = ContentUi.array(ContentUi.quran(c), "surahs");
            if (surah < 1 || surah > list.length()) return 0;
            return ContentUi.array(list.getJSONObject(surah - 1), "ayahs").length();
        } catch (Exception e) {
            return 0;
        }
    }

    /** أول آية في الجزء: بداية الحزب (٢×الجزء−١). {سورة، آية} أو null. */
    public static int[] juzStart(Context c, int juz) {
        loadHizb(c);
        int idx = (Math.max(1, Math.min(30, juz)) - 1) * 2;
        if (hizbSurah.length <= idx) return null;
        return new int[]{hizbSurah[idx], hizbAyah[idx]};
    }

    /** آخر آية في الجزء: اللي قبل بداية الجزء اللي بعده. {سورة، آية} أو null. */
    public static int[] juzEnd(Context c, int juz) {
        loadHizb(c);
        if (hizbSurah.length == 0) return null;
        if (juz >= 30) return new int[]{114, Math.max(1, ayahCount(c, 114))};
        int idx = Math.max(1, Math.min(30, juz)) * 2;
        if (hizbSurah.length <= idx) return null;
        return previousAyah(c, hizbSurah[idx], hizbAyah[idx]);
    }

    private static int[] previousAyah(Context c, int surah, int ayah) {
        if (ayah > 1) return new int[]{surah, ayah - 1};
        int s = surah - 1;
        while (s > 1 && ayahCount(c, s) <= 0) s--;
        int n = ayahCount(c, s);
        return new int[]{s, Math.max(1, n)};
    }

    /** الجزء اللي فيه الآية دي (١..٣٠) من جدول الأحزاب. */
    public static int juzOfAyah(Context c, String ayah) {
        int h = hizbOfAyah(c, ayah);
        return h <= 0 ? 0 : (h + 1) / 2;
    }

    /** الحزب اللي فيه الآية دي (١..٦٠). */
    public static int hizbOfAyah(Context c, String ayah) {
        loadHizb(c);
        if (ayah == null || hizbSurah.length == 0) return 0;
        int[] k = split(ayah);
        if (k == null) return 0;
        return indexOf(hizbSurah, hizbAyah, k[0], k[1]);
    }

    /** الربع اللي فيه الآية دي (١..٢٤٠). */
    public static int rubOfAyah(Context c, String ayah) {
        loadHizb(c);
        if (ayah == null || rubSurah.length == 0) return 0;
        int[] k = split(ayah);
        if (k == null) return 0;
        return indexOf(rubSurah, rubAyah, k[0], k[1]);
    }

    private static int[] split(String ayah) {
        int c = ayah.indexOf(':');
        if (c <= 0) return null;
        try {
            return new int[]{Integer.parseInt(ayah.substring(0, c).trim()),
                    Integer.parseInt(ayah.substring(c + 1).trim())};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Arabic-Indic digits, the way a printed mushaf numbers its pages. */
    public static String arabic(int n) {
        final char[] d = {'٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'};
        String s = Integer.toString(n);
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) sb.append(d[s.charAt(i) - '0']);
        return sb.toString();
    }
}
