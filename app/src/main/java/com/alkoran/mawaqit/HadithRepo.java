package com.alkoran.mawaqit;

import android.content.Context;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * نص الأحاديث داخل الـAPK: كل أصل في ملف سطر لكل حديث (رقم الكتاب، رقم الحديث، النص).
 * القراءة سطرًا سطرًا عشان مفيش تحميل للملف كله في الذاكرة، ومفيش شبكة خالص.
 */
public final class HadithRepo {

    /** حديث واحد زي ما هو في المصدر، بلا أي تغيير في نصه. */
    public static final class Item {
        public final String collection;
        public final int book;
        public final String number;
        public final String text;

        Item(String collection, int book, String number, String text) {
            this.collection = collection;
            this.book = book;
            this.number = number;
            this.text = text;
        }
    }

    public static final String[] ALL = {"bukhari", "muslim", "abudawud", "tirmidhi",
            "nasai", "ibnmajah", "malik"};

    private static JSONObject sharhIndex;

    private HadithRepo() {}

    static BufferedReader open(Context c, String collection) {
        try {
            return new BufferedReader(new InputStreamReader(
                    c.getAssets().open("content/hadith-text/" + collection + ".txt"),
                    StandardCharsets.UTF_8), 1 << 16);
        } catch (Exception e) {
            return null;
        }
    }

    private static Item parse(String line, String collection) {
        int a = line.indexOf('\t');
        if (a < 0) return null;
        int b = line.indexOf('\t', a + 1);
        if (b < 0) return null;
        try {
            return new Item(collection, Integer.parseInt(line.substring(0, a)),
                    line.substring(a + 1, b), line.substring(b + 1));
        } catch (Exception e) {
            return null;
        }
    }

    /** حديث واحد برقمه داخل كتاب. */
    public static Item byNumber(Context c, String collection, int book, String number) {
        for (Item it : ofBook(c, collection, book)) {
            if (it.number.equals(number)) return it;
        }
        return null;
    }

    /** كل أحاديث كتاب واحد بترتيبها. */
    public static List<Item> ofBook(Context c, String collection, int book) {
        List<Item> out = new ArrayList<>();
        BufferedReader r = open(c, collection);
        if (r == null) return out;
        String key = String.valueOf(book) + "\t";
        try {
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.startsWith(key)) continue;
                Item it = parse(line, collection);
                if (it != null) out.add(it);
            }
            r.close();
        } catch (Exception ignored) {
        }
        return out;
    }

    /** نص من غير تشكيل ولا همزات، عشان البحث يلاقي الكلمة مهما كان شكل رسمها. */
    static String bare(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x064B && c <= 0x0652) continue;   // التشكيل
            if (c == 0x0670 || c == 0x0640) continue;   // ألف خنجرية وتطويل
            if (c == 'أ' || c == 'إ' || c == 'آ') c = 'ا';
            else if (c == 'ى') c = 'ي';
            else if (c == 'ة') c = 'ه';
            sb.append(c);
        }
        return sb.toString();
    }

    /** بحث في نص الحديث. collection فاضي معناها السبعة كلهم. */
    public static List<Item> search(Context c, String collection, String query, int limit) {
        List<Item> out = new ArrayList<>();
        String needle = bare(query == null ? "" : query.trim());
        if (needle.isEmpty()) return out;
        String[] cols = (collection == null || collection.isEmpty()) ? ALL : new String[]{collection};
        for (String col : cols) {
            BufferedReader r = open(c, col);
            if (r == null) continue;
            try {
                String line;
                while ((line = r.readLine()) != null) {
                    if (!bare(line).contains(needle)) continue;
                    Item it = parse(line, col);
                    if (it == null) continue;
                    out.add(it);
                    if (out.size() >= limit) {
                        r.close();
                        return out;
                    }
                }
                r.close();
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    /** شرح الباب من ويكي مصدر، أو نص فاضي لو مش متاح. */
    public static String sharh(Context c, String collection, int book) {
        return ContentUi.read(c, "content/sharh/" + collection + "-" + book + ".txt").trim();
    }

    /** اسم الشرح ومصدره زي ما هيتكتب في اللوحة الجانبية. */
    public static String sharhSource(Context c, String collection, int book) {
        if (sharhIndex == null) {
            try {
                sharhIndex = new JSONObject(ContentUi.read(c, "content/sharh/index.json"));
            } catch (Exception e) {
                sharhIndex = new JSONObject();
            }
        }
        JSONObject it = sharhIndex.optJSONObject("items") == null ? null
                : sharhIndex.optJSONObject("items").optJSONObject(collection + "-" + book);
        return it == null ? "" : it.optString("source");
    }

    /** عدد أحاديث أصل واحد، لعدّاد الواجهة. */
    public static int count(Context c, String collection) {
        BufferedReader r = open(c, collection);
        if (r == null) return 0;
        int n = 0;
        try {
            while (r.readLine() != null) n++;
            r.close();
        } catch (Exception ignored) {
        }
        return n;
    }
}
