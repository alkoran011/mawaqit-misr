package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * بوابة الكوربس: البناء بيفشل لو ملف المحتوى نفسه بايظ.
 *
 * القواعد (كلها متفق عليها):
 * - الغلاف فيه format و source باسم المصدر.
 * - counts مطابقة لعدد الأقسام والعناصر الموجودين فعلًا.
 * - كل عنصر: id مش مكرر، section مطابق للقسم اللي جواه، نص مش فاضي، repeat عدد صحيح >= ١،
 *   و book و number و verify_url موجودين، واللينك مطابق للرقم.
 * - ممنوع grade بنص فاضي. يا إما مش موجود (المصدر مش بيصنّف)، يا إما موجود بقيمة منقولة من المصدر.
 * - ممنوع نصين متطابقين جوه القسم الواحد.
 * - التكرار بين أقسام مختلفة مسموح (الكتاب بيكرر الذكر في أبواب)، وبيتطبع في اللوج.
 *
 * الملفات القديمة (adhkar-json/1 و duas-json/1) بتتخطى الفحص الصارم لحد ما الكوربس المتحقق ينزل مكانها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CorpusTest {

    private static final String[] FILES = {"content/adhkar.json", "content/duas.json"};

    /** نص مطبّع ← مكانه، لكشف التكرار بين الأقسام (مسموح، بيتطبع بس). */
    private final Map<String, String> seenTexts = new HashMap<>();

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    @Test
    public void theCorpusIsCompleteConsistentAndSourcedForEveryItem() {
        List<String> fails = new ArrayList<>();
        Map<String, String> seenIds = new HashMap<>();
        List<String> crossSectionRepeats = new ArrayList<>();

        for (String name : FILES) {
            JSONObject doc = parse(name);
            if (doc == null) {
                fail("ملف المحتوى مش موجود أو مش JSON صحيح: " + name);
                continue;
            }
            String format = doc.optString("format", "");
            JSONArray sections = doc.optJSONArray("sections");
            if (sections == null) sections = doc.optJSONArray("categories");
            assertNotNull("مفيش أقسام في " + name, sections);

            if (format.startsWith("adhkar-json/") || format.startsWith("duas-json/")) {
                // ملف قديم: بنتأكد إنه مقروء بس، والفحص الصارم بيتفعّل مع الكوربس المتحقق
                assertTrue(name + ": ملف قديم فاضي", sections.length() > 0);
                continue;
            }

            if (format.isEmpty()) fails.add(name + ": الغلاف مفيهوش format");
            JSONObject src = doc.optJSONObject("source");
            if (src == null || src.optString("name", "").isEmpty()) {
                fails.add(name + ": الغلاف مفيهوش source.name");
            }

            JSONObject counts = doc.optJSONObject("counts");
            if (counts == null) {
                fails.add(name + ": مفيش counts في الغلاف");
            }

            int items = 0;
            Map<String, String> sectionTexts = new HashMap<>();
            for (int i = 0; i < sections.length(); i++) {
                JSONObject sec = sections.optJSONObject(i);
                if (sec == null) {
                    fails.add(name + ": قسم رقم " + i + " مش كائن JSON");
                    continue;
                }
                String sid = sec.optString("id", "");
                if (sid.isEmpty()) fails.add(name + ": قسم بدون id (رقم " + i + ")");
                if (sec.optString("title", "").isEmpty()) {
                    fails.add(name + ": القسم " + sid + " بدون عنوان");
                }
                sectionTexts.clear();
                JSONArray list = sec.optJSONArray("items");
                if (list == null) list = new JSONArray();
                for (int j = 0; j < list.length(); j++) {
                    JSONObject it = list.optJSONObject(j);
                    items++;
                    if (it == null) {
                        fails.add(name + "/" + sid + ": عنصر مش كائن JSON");
                        continue;
                    }
                    check(name, sid, it, fails, seenIds, crossSectionRepeats, sectionTexts);
                }
            }

            if (counts != null) {
                if (counts.optInt("sections", -1) != sections.length()) {
                    fails.add(name + ": counts.sections=" + counts.optInt("sections", -1)
                            + " والموجود " + sections.length());
                }
                if (counts.optInt("items", -1) != items) {
                    fails.add(name + ": counts.items=" + counts.optInt("items", -1)
                            + " والموجود " + items);
                }
            }
        }

        if (!crossSectionRepeats.isEmpty()) {
            System.out.println("تكرار نص بين أقسام مختلفة (مسموح): " + crossSectionRepeats.size());
            for (String s : crossSectionRepeats) System.out.println("  - " + s);
        }

        if (!fails.isEmpty()) {
            StringBuilder b = new StringBuilder("الكوربس بايظ، البناء مش هيطلع:\n");
            for (String f : fails) b.append("  - ").append(f).append('\n');
            fail(b.toString());
        }
    }

    private void check(String file, String section, JSONObject it, List<String> fails,
                       Map<String, String> seenIds, List<String> crossSectionRepeats,
                       Map<String, String> sectionTexts) {
        String id = it.optString("id", "");
        if (id.isEmpty()) {
            fails.add(file + "/" + section + ": عنصر بدون id");
            return;
        }
        if (seenIds.containsKey(id)) {
            fails.add(id + ": id مكرر (شوف " + seenIds.get(id) + ")");
        }
        seenIds.put(id, file + "/" + section);

        if (!section.equals(it.optString("section", ""))) {
            fails.add(id + ": حقل section=" + it.optString("section", "<none>")
                    + " مش مطابق للقسم " + section);
        }
        String text = it.optString("text", "").trim();
        if (text.isEmpty()) fails.add(id + ": النص فاضي");

        if (!it.has("repeat") || it.optInt("repeat", 0) < 1) {
            fails.add(id + ": repeat=" + it.opt("repeat") + " (لازم عدد صحيح >= ١)");
        }

        JSONObject src = it.optJSONObject("source");
        if (src == null) {
            fails.add(id + ": مفيش source");
            return;
        }
        String book = src.optString("book", "");
        String number = src.optString("number", "");
        String url = src.optString("verify_url", "");
        if (book.isEmpty()) fails.add(id + ": source.book فاضي");
        if (number.isEmpty()) fails.add(id + ": source.number فاضي");
        else if (!number.matches("\\d+")) fails.add(id + ": source.number=" + number + " مش أرقام");
        if (url.isEmpty()) {
            fails.add(id + ": source.verify_url فاضي");
        } else {
            if (!url.startsWith("https://")) fails.add(id + ": verify_url مش https: " + url);
            if (!number.isEmpty() && !url.endsWith(":" + number)) {
                fails.add(id + ": verify_url " + url + " مش مطابق للرقم " + number);
            }
        }
        if (src.has("grade") && src.optString("grade", "").trim().isEmpty()) {
            fails.add(id + ": grade بنص فاضي (يا يتشال الحقل يا يتكتب بالنص من المصدر)");
        }

        String norm = text.replaceAll("\\s+", " ");
        if (sectionTexts.containsKey(norm)) {
            fails.add(id + ": نفس نص " + sectionTexts.get(norm) + " جوه نفس القسم");
        } else {
            sectionTexts.put(norm, id);
        }
        String where = seenTexts.get(norm);
        if (where == null) {
            seenTexts.put(norm, file + "/" + section + "/" + id);
        } else if (!where.startsWith(file + "/" + section + "/")) {
            crossSectionRepeats.add(id + " = " + where);
        }
    }

    private JSONObject parse(String name) {
        String raw = ContentUi.read(ctx(), name);
        if (raw.isEmpty()) return null;
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            return null;
        }
    }

    @Test
    public void everyVerifiedItemCarriesANumberAndAVerifyLink() {
        for (String name : FILES) {
            JSONObject doc = parse(name);
            if (doc == null) continue;
            String format = doc.optString("format", "");
            if (format.startsWith("adhkar-json/") || format.startsWith("duas-json/")) continue;
            JSONArray sections = doc.optJSONArray("sections");
            if (sections == null) sections = doc.optJSONArray("categories");
            if (sections == null) continue;
            for (int i = 0; i < sections.length(); i++) {
                JSONArray list = sections.optJSONObject(i).optJSONArray("items");
                if (list == null) continue;
                for (int j = 0; j < list.length(); j++) {
                    JSONObject src = list.optJSONObject(j).optJSONObject("source");
                    assertNotNull(name + ": عنصر بدون source", src);
                    assertTrue(name + ": عنصر بدون verify_url",
                            src.optString("verify_url", "").startsWith("https://"));
                }
            }
        }
    }

    @Test
    public void theEnvelopeCountsMatchWhatIsActuallyInTheFile() {
        for (String name : FILES) {
            JSONObject doc = parse(name);
            if (doc == null) continue;
            if (doc.optString("format", "").startsWith("adhkar-json/")
                    || doc.optString("format", "").startsWith("duas-json/")) continue;
            JSONObject counts = doc.optJSONObject("counts");
            JSONArray sections = doc.optJSONArray("sections");
            assertNotNull(name + ": مفيش counts", counts);
            assertNotNull(name + ": مفيش أقسام", sections);
            int items = 0;
            for (int i = 0; i < sections.length(); i++) {
                JSONArray list = sections.optJSONObject(i).optJSONArray("items");
                items += list == null ? 0 : list.length();
            }
            assertEquals(name + ": counts.sections", sections.length(), counts.optInt("sections"));
            assertEquals(name + ": counts.items", items, counts.optInt("items"));
        }
    }
}
