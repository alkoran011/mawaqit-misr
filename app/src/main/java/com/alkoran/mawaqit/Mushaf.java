package com.alkoran.mawaqit;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The 604-page Madani mushaf layout. Every character comes from the Tanzil text in
 * content/quran.json; this file only says which line of which page each word sits on.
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
        for (int i = pageOfSurah(surah) - 1; i < pages.size(); i++) {
            Page pg = pages.get(i);
            for (Line ln : pg.lines) {
                for (Word w : ln.words) {
                    if (key.equals(w.ayah)) {
                        ayahPage.put(key, pg.number);
                        return pg.number;
                    }
                }
            }
            if (pg.number > pageOfSurah(surah) + 40) break;
        }
        return 0;
    }

    public static int pageOfSurah(int surah) {
        Integer p = surahPage.get(surah);
        return p == null ? 1 : p;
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
