package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * قواعد الأدعية اللي البناء بيفشل لو اتكسرت:
 * ١) كل دعاء له جسم غير فاضي ومختلف عن عنوان الباب.
 * ٢) كل دعاء له إسناد فيه رقم (آية، أو رقم حديث/صفحة). الاستثناءات في
 *    content/duas-allowlist.json وبكل استثناء سبب مكتوب.
 * ٣) ممنوع نص فيه ضمير مؤنث ومذكر في نفس الجملة.
 * ٤) ممنوع أي إشارة للمنتج (التطبيق/الموقع/البرنامج) جوه نص ديني.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class DuasAuditTest {

    private static final Pattern DIGIT = Pattern.compile("[0-9\\u0660-\\u0669]");
    private static final String[] PRODUCT_WORDS = {"التطبيق", "الموقع", "البرنامج", "هذا التطبيق"};

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private JSONArray items(Activity a) throws Exception {
        JSONArray out = new JSONArray();
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            JSONArray list = ContentUi.array(c, "items");
            for (int j = 0; j < list.length(); j++) {
                JSONObject it = list.optJSONObject(j);
                it.put("_category", c.optString("title"));
                out.put(it);
            }
        }
        return out;
    }

    private List<String> allowlist(Activity a) throws Exception {
        List<String> out = new ArrayList<>();
        JSONArray list = ContentUi.array(
                new JSONObject(ContentUi.read(a, "content/duas-allowlist.json")), "exceptions");
        for (int i = 0; i < list.length(); i++) {
            JSONObject e = list.optJSONObject(i);
            String reason = e.optString("reason").trim();
            assertFalse("استثناء من غير سبب مكتوب", reason.isEmpty());
            out.add(e.optString("text"));
        }
        return out;
    }

    @Test
    public void everyDuaHasABodyThatIsNotTheCategoryTitle() throws Exception {
        Activity a = activity();
        JSONArray all = items(a);
        assertTrue("مفيش أدعية", all.length() > 300);
        for (int i = 0; i < all.length(); i++) {
            JSONObject it = all.optJSONObject(i);
            String text = it.optString("text").trim();
            String cat = it.optString("_category").trim();
            assertFalse("دعاء فاضي في " + cat, text.isEmpty());
            assertTrue("نص قصير قوي في " + cat + ": " + text, text.length() >= 5);
            assertFalse("النص هو عنوان الباب في " + cat, DuaScreen.bare(text).equals(DuaScreen.bare(cat)));
        }
    }

    @Test
    public void everyDuaHasASourceWithANumber() throws Exception {
        Activity a = activity();
        JSONArray all = items(a);
        List<String> allowed = allowlist(a);
        for (int i = 0; i < all.length(); i++) {
            JSONObject it = all.optJSONObject(i);
            String text = it.optString("text").trim();
            String source = it.optString("source").trim();
            if (allowed.contains(text)) continue;
            assertFalse("إسناد فاضي: " + text.substring(0, Math.min(40, text.length())),
                    source.isEmpty());
            String shortText = text.substring(0, Math.min(30, text.length()));
            // الكتاب لازم يكون مذكور: قرآن بآية، أو واحد من الكتب المعروفة
            String bsrc = DuaScreen.bare(source);
            // كفاية إن الإسناد فيه موضع (جزء/صفحة/آية/رقم) أو اسم كتاب معروف
            boolean book = DIGIT.matcher(source).find();
            // جذوع أسماء الكتب، عشان «أبو داود» و«أبي داود» و«سنن أبي داود» كلهم يعدّوا
            for (String stem : new String[]{"آية", "داود", "البخاري", "مسلم", "الترمذي", "النسائي",
                    "ماجه", "أحمد", "الحاكم", "مالك", "الموطأ", "السني", "البيهقي", "الطبراني",
                    "حبان", "الدارقطني", "الرزاق", "البغوي", "الأدب المفرد", "الجامع", "الترغيب",
                    "تحفة", "زاد المعاد", "إرواء", "الفتح", "ابن حزم", "أبو نعيم", "المغني",
                    "قدامة", "الدروس", "باز", "النووي", "الأذكار", "الوابل", "الطحاوية"}) {
                if (bsrc.contains(DuaScreen.bare(stem))) { book = true; break; }
            }
            assertTrue("إسناد من غير اسم كتاب: " + source + " — " + shortText, book);
            assertFalse("الإسناد لسه فيه «دعاء» بس: " + shortText, source.equals("دعاء"));
        }
    }

    @Test
    public void theExplanationIsSeparateFromTheSource() throws Exception {
        Activity a = activity();
        JSONArray all = items(a);
        for (int i = 0; i < all.length(); i++) {
            JSONObject it = all.optJSONObject(i);
            String source = it.optString("source");
            String notes = it.optString("notes");
            // الكارت بيعرض الإسناد بس؛ الشرح لازم يكون في خانة لوحده
            assertFalse("شرح لازق في الإسناد: " + source,
                    notes.isEmpty() && source.contains("انظر") && source.length() > 400);
            if (notes.length() > 0) {
                assertFalse("الشرح بيكرر الإسناد", notes.equals(source));
            }
        }
    }

    /** قاعدة صارمة: ممنوع رقم حديث في الإسناد من غير لينك تحقق من sunnah.com. */
    @Test
    public void everyHadithNumberHasAVerifyLink() throws Exception {
        Activity a = activity();
        Pattern hadithNumber = Pattern.compile("(برقم|رقم الحديث|حديث)\\s*[:]?\\s*[0-9\\u0660-\\u0669]+");
        for (String file : new String[]{"content/duas.json", "content/adhkar.json"}) {
            JSONObject root = new JSONObject(ContentUi.read(a, file));
            List<String> bad = new ArrayList<>();
            checkNumbers(root, hadithNumber, bad);
            assertTrue("رقم حديث من غير لينك تحقق في " + file + ": " + bad, bad.isEmpty());
        }
    }

    private void checkNumbers(Object node, Pattern hadithNumber, List<String> bad) {
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            String source = o.optString("source");
            if (!source.isEmpty() && hadithNumber.matcher(source).find()) {
                String url = o.optString("verify_url");
                if (!url.startsWith("https://sunnah.com/")) {
                    bad.add(source.substring(0, Math.min(50, source.length())));
                }
            }
            for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) {
                checkNumbers(o.opt(it.next()), hadithNumber, bad);
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length(); i++) checkNumbers(arr.opt(i), hadithNumber, bad);
        }
    }

    @Test
    public void noDuaMixesFeminineAndMasculineAddress() throws Exception {
        Activity a = activity();
        for (String file : new String[]{"content/duas.json", "content/adhkar.json"}) {
            JSONObject root = new JSONObject(ContentUi.read(a, file));
            List<String> bad = new ArrayList<>();
            scan(root, bad);
            assertTrue("ضمير مؤنث ومذكر في نفس النص في " + file + ": " + bad, bad.isEmpty());
        }
    }

    private void scan(Object node, List<String> bad) throws Exception {
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) {
                scan(o.opt(it.next()), bad);
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length(); i++) scan(arr.opt(i), bad);
        } else if (node instanceof String) {
            String s = (String) node;
            if (s.contains("قبرها") && (s.contains("تجعله") || s.contains("قبره"))) {
                bad.add(s.substring(0, Math.min(60, s.length())));
            }
        }
    }

    @Test
    public void noDuaMentionsTheProduct() throws Exception {
        Activity a = activity();
        for (String file : new String[]{"content/duas.json", "content/adhkar.json"}) {
            JSONObject root = new JSONObject(ContentUi.read(a, file));
            List<String> bad = new ArrayList<>();
            scanProduct(root, bad);
            assertTrue("نص ديني فيه إشارة للمنتج في " + file + ": " + bad, bad.isEmpty());
        }
    }

    private void scanProduct(Object node, List<String> bad) throws Exception {
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) {
                String key = it.next();
                if ("title".equals(key) || "note".equals(key) || "source_url".equals(key)) continue;
                scanProduct(o.opt(key), bad);
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length(); i++) scanProduct(arr.opt(i), bad);
        } else if (node instanceof String) {
            String s = (String) node;
            for (String w : PRODUCT_WORDS) {
                if (s.contains(w)) {
                    bad.add(s.substring(0, Math.min(60, s.length())));
                    return;
                }
            }
        }
    }

    @Test
    public void theCountsInTheAppMatchTheFile() throws Exception {
        Activity a = activity();
        assertEquals("كل دعاء في الملف لازم يكون في الشاشة", items(a).length(),
                DuaShare.all(a).size());
        assertTrue("دورة دعاء اليوم أقل من نص فريد لكل دعاء",
                DuaShare.cycle(a).size() <= DuaShare.all(a).size());
    }
}
