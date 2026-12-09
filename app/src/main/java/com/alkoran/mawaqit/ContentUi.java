package com.alkoran.mawaqit;

import android.content.Context;
import android.content.res.AssetManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Reads the verified content package that ships inside the APK. No network anywhere. */
public final class ContentUi {

    private static JSONObject quran;
    private static JSONObject adhkar;
    private static JSONObject duas;
    private static JSONObject hadiths;
    private static JSONObject stories;
    private static JSONObject storiesSections;
    private static JSONObject mutoon;
    private static JSONObject sharhMatns;
    private static JSONObject fiqh;
    private static JSONObject index;
    private static JSONObject salawat;

    private ContentUi() {}

    public static String read(Context c, String name) {
        try {
            AssetManager am = c.getAssets();
            InputStream in = am.open(name);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private static JSONObject parse(String text) {
        try {
            return new JSONObject(text);
        } catch (Exception e) {
            return null;
        }
    }

    public static synchronized JSONObject quran(Context c) {
        if (quran == null) quran = parse(read(c, "content/quran.json"));
        return quran;
    }

    /**
     * الأقسام الظاهرة من ملف: أي قسم معلَّم `hidden` بيتشال من الشاشات والبحث.
     * مستخدم في «أدعية للمتوفى» في الأذكار: موجود في الملف، مستخفي لحد ما دفعتُه تخلص.
     */
    public static JSONArray visibleSections(JSONObject doc) {
        JSONArray all = array(doc, "sections");
        JSONArray out = new JSONArray();
        for (int i = 0; i < all.length(); i++) {
            JSONObject s = all.optJSONObject(i);
            if (s == null || s.optBoolean("hidden", false)) continue;
            out.put(s);
        }
        return out;
    }

    public static synchronized JSONObject adhkar(Context c) {
        if (adhkar == null) adhkar = parse(read(c, "content/adhkar.json"));
        return adhkar;
    }

    public static synchronized JSONObject salawat(Context c) {
        if (salawat == null) salawat = parse(read(c, "content/salawat.json"));
        return salawat;
    }

    public static synchronized JSONObject duas(Context c) {
        if (duas == null) duas = parse(read(c, "content/duas.json"));
        return duas;
    }

    public static synchronized JSONObject hadiths(Context c) {
        if (hadiths == null) hadiths = parse(read(c, "content/hadiths.json"));
        return hadiths;
    }

    /** قصص القرآن: آيات من المصحف نفسه مجموعة بترتيب القصة، من غير أي سرد. */
    public static synchronized JSONObject stories(Context c) {
        if (stories == null) stories = parse(read(c, "content/stories.json"));
        return stories;
    }

    /** المتون: أبيات محفوظة بنصها من مصدرها، من غير أي إضافة من عندنا. */
    public static synchronized JSONObject storiesSections(Context c) {
        if (storiesSections == null) {
            storiesSections = parse(read(c, "content/stories-sections.json"));
        }
        return storiesSections;
    }

    public static synchronized JSONObject sharhMatns(Context c) {
        if (sharhMatns == null) sharhMatns = parse(read(c, "content/sharh-matns.json"));
        return sharhMatns;
    }

    public static synchronized JSONObject mutoon(Context c) {
        if (mutoon == null) {
            mutoon = parse(read(c, "content/mutoon.json"));
            // الألفية في ملف مستقل بترخيص مختلف (CC BY-NC-SA)، عشان تتشال لوحدها لو احتاج الأمر.
            mergeMatns(mutoon, parse(read(c, "content/matn-alfiyya.json")));
        }
        return mutoon;
    }

    /** ضم متون ملف إضافي على قايمة المتون الأساسية. */
    private static void mergeMatns(JSONObject base, JSONObject extra) {
        try {
            org.json.JSONArray a = base.optJSONArray("matns");
            org.json.JSONArray b = extra == null ? null : extra.optJSONArray("matns");
            if (a == null || b == null) return;
            for (int i = 0; i < b.length(); i++) {
                JSONObject m = b.optJSONObject(i);
                if (m != null) a.put(m);
            }
            base.put("matns", a);
        } catch (Exception ignored) { }
    }

    /** الفقه بالمذاهب: نصوص من «بداية المجتهد» لمذاهب الفقهاء، من مصدرها. */
    public static synchronized JSONObject fiqh(Context c) {
        if (fiqh == null) fiqh = parse(read(c, "content/fiqh.json"));
        return fiqh;
    }

    public static synchronized JSONObject surahIndex(Context c) {
        if (index == null) index = parse(read(c, "content/surah-index.json"));
        return index;
    }

    public static JSONArray array(JSONObject o, String key) {
        if (o == null) return new JSONArray();
        JSONArray a = o.optJSONArray(key);
        return a == null ? new JSONArray() : a;
    }

    public static JSONObject object(JSONObject o, String key) {
        return o == null ? null : o.optJSONObject(key);
    }
}
