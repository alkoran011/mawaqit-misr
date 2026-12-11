package com.alkoran.mawaqit;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * بحث موحّد في كل أقسام المحتوى: آيات، أحاديث، فقه، أدعية، متون، قصص.
 * كله من الملفات اللي جوه التطبيق، من غير أي طلب نت، والنص بيظهر زي ما هو من مصدره.
 */
public final class UnifiedSearch {

    /** نتيجة واحدة: نوعها، عنوانها، نصها، ومصدرها. */
    public static final class Hit {
        public final String kind;
        public final String title;
        public final String text;
        public final String source;
        public final String collection;
        public final int book;
        public final String number;

        Hit(String kind, String title, String text, String source) {
            this(kind, title, text, source, "", 0, "");
        }

        Hit(String kind, String title, String text, String source,
            String collection, int book, String number) {
            this.kind = kind;
            this.title = title;
            this.text = text;
            this.source = source;
            this.collection = collection;
            this.book = book;
            this.number = number;
        }
    }

    private static final String QURAN_SOURCE = "القرآن الكريم — مصحف التنزيل (Tanzil Uthmani 1.1)";
    private static final String HADITH_SOURCE = "فوز أحمد — hadith-api (Unlicense)";

    private UnifiedSearch() {}

    /**
     * كل النتايج بالترتيب: آيات، أحاديث، فقه، أدعية، متون، قصص. perKind = أقصى عدد لكل قسم.
     * بنجرّب الكلمة زي ما هي وبـ«ال» وبدونها، وبعدين بنشيل المكرر: «الصلاة» تلاقي «صلاة»
     * و«صلاة» تلاقي «الصلاة»، من غير ما نحوّر الكلمة نفسها.
     */
    public static List<Hit> search(Context c, String query, int perKind) {
        String q = norm(query);
        List<Hit> out = new ArrayList<>();
        if (q.length() < 2) return out;
        List<String> keys = new ArrayList<>();
        for (String v : variants(q)) {
            for (Hit h : searchOne(c, v, perKind)) {
                String key = h.kind + "|" + h.title + "|" + h.text;
                if (keys.contains(key)) continue;
                keys.add(key);
                out.add(h);
            }
        }
        return out;
    }

    /**
     * صور البحث. «ال» بتتضاف لو الكلمة مش بادئة بيها، وبتتشال لو بادئة بيها وباقيها ٣ حروف
     * على الأقل — عشان «الله» و«الذي» اللام فيهم أصلية مش أداة تعريف، فمابنشيلهاش.
     */
    static String[] variants(String q) {
        if (q == null || q.isEmpty()) return new String[0];
        if (q.startsWith("ال") && q.length() >= 5) {
            return new String[]{q, q.substring(2)};
        }
        return new String[]{q, "ال" + q};
    }

    /** بحث بصورة واحدة من صور الكلمة. */
    private static List<Hit> searchOne(Context c, String q, int perKind) {
        List<Hit> out = new ArrayList<>();
        out.addAll(quran(c, q, perKind));
        out.addAll(hadith(c, q, perKind));
        out.addAll(fiqh(c, q, perKind));
        out.addAll(duas(c, q, perKind));
        out.addAll(mutoon(c, q, perKind));
        out.addAll(stories(c, q, perKind));
        return out;
    }

    /** نص البحث بدون تشكيل، وموحّد الهمزات ورسم المصحف، عشان الكلمة تتلاقى بأي رسم. */
    static String norm(String s) {
        if (s == null) return "";
        String b = HadithRepo.bare(s.trim());
        StringBuilder sb = new StringBuilder(b.length());
        for (int i = 0; i < b.length(); i++) {
            char ch = b.charAt(i);
            if (ch == '\u0671') ch = 'ا';      // ألف الوصل في رسم المصحف
            if (ch == '\u0621') continue;       // همزة لوحدها
            sb.append(ch);
        }
        return sb.toString();
    }

    /** أرقام عربية للعرض. */
    static String ar(int n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            b.append(ch >= '0' && ch <= '9' ? (char) ('٠' + (ch - '0')) : ch);
        }
        return b.toString();
    }

    private static List<Hit> quran(Context c, String q, int perKind) {
        List<Hit> out = new ArrayList<>();
        JSONArray surahs = ContentUi.array(ContentUi.quran(c), "surahs");
        for (int i = 0; i < surahs.length() && out.size() < perKind; i++) {
            JSONObject s = surahs.optJSONObject(i);
            if (s == null) continue;
            JSONArray ayahs = ContentUi.array(s, "ayahs");
            for (int j = 0; j < ayahs.length(); j++) {
                JSONObject ay = ayahs.optJSONObject(j);
                if (ay == null) continue;
                String text = ay.optString("text");
                if (!norm(text).contains(q)) continue;
                out.add(new Hit("آية", "سورة " + s.optString("name") + "، آية "
                        + ar(ay.optInt("number")), text, QURAN_SOURCE));
                if (out.size() >= perKind) break;
            }
        }
        return out;
    }

    private static List<Hit> hadith(Context c, String q, int perKind) {
        List<Hit> out = new ArrayList<>();
        Map<String, String> names = new HashMap<>();
        JSONArray cols = ContentUi.array(ContentUi.hadiths(c), "collections");
        for (int i = 0; i < cols.length(); i++) {
            JSONObject col = cols.optJSONObject(i);
            if (col != null) names.put(col.optString("id"), col.optString("name"));
        }
        for (HadithRepo.Item it : HadithRepo.search(c, "", q, perKind)) {
            String name = names.containsKey(it.collection) ? names.get(it.collection) : it.collection;
            out.add(new Hit("حديث", name + "، حديث " + ar(parse(it.number)), it.text,
                    HADITH_SOURCE, it.collection, it.book, it.number));
        }
        return out;
    }

    private static List<Hit> fiqh(Context c, String q, int perKind) {
        List<Hit> out = new ArrayList<>();
        JSONArray books = ContentUi.array(ContentUi.fiqh(c), "books");
        for (int i = 0; i < books.length() && out.size() < perKind; i++) {
            JSONObject book = books.optJSONObject(i);
            if (book == null) continue;
            String bookTitle = book.optString("title");
            String src = book.optString("author") + " — " + book.optString("source");
            JSONArray chapters = ContentUi.array(book, "chapters");
            for (int j = 0; j < chapters.length() && out.size() < perKind; j++) {
                JSONObject ch = chapters.optJSONObject(j);
                if (ch == null) continue;
                String chTitle = ch.optString("title");
                JSONArray items = ContentUi.array(ch, "items");
                for (int k = 0; k < items.length(); k++) {
                    JSONObject it = items.optJSONObject(k);
                    if (it == null) continue;
                    String text = it.optString("text");
                    String head = it.optString("title");
                    if (!norm(text).contains(q) && !norm(head).contains(q)
                            && !norm(chTitle).contains(q)) continue;
                    String title = bookTitle + (chTitle.isEmpty() ? "" : " — " + chTitle);
                    if (!head.isEmpty()) title = title + " — " + head;
                    out.add(new Hit("فقه", title, text, src));
                    if (out.size() >= perKind) break;
                }
            }
        }
        return out;
    }

    private static List<Hit> duas(Context c, String q, int perKind) {
        List<Hit> out = new ArrayList<>();
        JSONArray cats = ContentUi.array(ContentUi.duas(c), "categories");
        for (int i = 0; i < cats.length() && out.size() < perKind; i++) {
            JSONObject cat = cats.optJSONObject(i);
            if (cat == null) continue;
            JSONArray items = ContentUi.array(cat, "items");
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                if (it == null) continue;
                String text = it.optString("text");
                String ref = it.optString("reference");
                if (!norm(text).contains(q) && !norm(ref).contains(q)) continue;
                out.add(new Hit("دعاء", "دعاء — " + cat.optString("title"), text,
                        ref.isEmpty() ? "دعاء" : ref));
                if (out.size() >= perKind) break;
            }
        }
        return out;
    }

    private static List<Hit> mutoon(Context c, String q, int perKind) {
        List<Hit> out = new ArrayList<>();
        JSONArray matns = ContentUi.array(ContentUi.mutoon(c), "matns");
        for (int i = 0; i < matns.length() && out.size() < perKind; i++) {
            JSONObject m = matns.optJSONObject(i);
            if (m == null) continue;
            String src = m.optString("author") + " — " + m.optString("source");
            JSONArray sections = ContentUi.array(m, "sections");
            for (int j = 0; j < sections.length() && out.size() < perKind; j++) {
                JSONObject sec = sections.optJSONObject(j);
                if (sec == null) continue;
                JSONArray verses = ContentUi.array(sec, "verses");
                for (int k = 0; k < verses.length(); k++) {
                    JSONObject v = verses.optJSONObject(k);
                    if (v == null) continue;
                    String line = v.optString("sadr") + " … " + v.optString("ajuz");
                    if (!norm(line).contains(q)) continue;
                    out.add(new Hit("متن", m.optString("title") + "، بيت "
                            + ar(v.optInt("n")), line, src));
                    if (out.size() >= perKind) break;
                }
            }
        }
        return out;
    }

    private static List<Hit> stories(Context c, String q, int perKind) {
        List<Hit> out = new ArrayList<>();
        JSONArray list = ContentUi.array(ContentUi.stories(c), "stories");
        for (int i = 0; i < list.length() && out.size() < perKind; i++) {
            JSONObject s = list.optJSONObject(i);
            if (s == null) continue;
            String title = s.optString("title");
            if (!norm(title).contains(q)) continue;
            int verses = ContentUi.array(s, "verses").length();
            out.add(new Hit("قصة", "قصة " + title,
                    "آيات القصة مجموعة في مكان واحد: " + ar(verses) + " آية.", QURAN_SOURCE));
        }
        return out;
    }

    private static int parse(String number) {
        try {
            return Integer.parseInt(number.trim());
        } catch (Exception e) {
            return 0;
        }
    }
}
