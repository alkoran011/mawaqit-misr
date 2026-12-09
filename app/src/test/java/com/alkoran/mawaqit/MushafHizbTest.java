package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

/**
 * الحزب والربع اللي في الشريط العلوي لازم ييجوا من جدول حقيقي (٦٠ حزب و ٢٤٠ ربع)،
 * وكل بداية لازم تكون آية موجودة فعلاً في quran.json، والأرقام تمشي بالترتيب على ٦٠٤ صفحة.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class MushafHizbTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private JSONObject table() throws Exception {
        String raw = ContentUi.read(ctx(), "content/hizb.json");
        return new JSONObject(raw);
    }

    @Test
    public void theTableHasSixtyHizbsAndTwoHundredFortyQuarters() throws Exception {
        JSONObject o = table();
        JSONArray h = o.getJSONArray("hizb");
        JSONArray r = o.getJSONArray("rub");
        assertEquals("عدد الأحزاب", 60, h.length());
        assertEquals("عدد الأرباع", 240, r.length());
        assertEquals(1, h.getJSONObject(0).getInt("surah"));
        assertEquals(1, h.getJSONObject(0).getInt("ayah"));
        assertEquals("بداية الحزب الأخير", 87, h.getJSONObject(59).getInt("surah"));
        assertEquals(1, h.getJSONObject(59).getInt("ayah"));
        assertTrue("مصدر الجدول مش مذكور", o.getString("source").contains("quran.com"));
    }

    /** كل بداية حزب أو ربع لازم تكون آية موجودة في نص القرآن. */
    @Test
    public void everyStartIsARealAyah() throws Exception {
        Context c = ctx();
        JSONObject quran = new JSONObject(ContentUi.read(c, "content/quran.json"));
        JSONArray surahs = quran.getJSONArray("surahs");
        JSONObject o = table();
        for (String key : new String[]{"hizb", "rub"}) {
            JSONArray list = o.getJSONArray(key);
            for (int i = 0; i < list.length(); i++) {
                JSONObject e = list.getJSONObject(i);
                int s = e.getInt("surah");
                int a = e.getInt("ayah");
                JSONObject surah = surahs.getJSONObject(s - 1);
                int count = surah.getInt("ayah_count");
                assertTrue(key + " " + e.getInt("n") + ": السورة " + s + " مش موجودة", s >= 1 && s <= 114);
                assertTrue(key + " " + e.getInt("n") + ": الآية " + a + " أكبر من عدد آيات السورة " + s,
                        a >= 1 && a <= count);
            }
        }
    }

    /** على ٦٠٤ صفحة: الحزب والربع بيزيدوا بالترتيب، وأول صفحة حزب ١ وآخر صفحة حزب ٦٠. */
    @Test
    public void theNumbersClimbInOrderAcrossTheWholeMushaf() {
        Context c = ctx();
        Mushaf.load(c);
        int lastHizb = 0, lastRub = 0;
        Set<Integer> seenHizb = new HashSet<>();
        Set<Integer> seenRub = new HashSet<>();
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            Mushaf.Page page = Mushaf.page(c, p);
            int hizb = Mushaf.hizbOf(c, page);
            int rub = Mushaf.rubOf(c, page);
            assertTrue("صفحة " + p + ": الحزب مش معروف", hizb >= 1 && hizb <= 60);
            assertTrue("صفحة " + p + ": الربع مش معروف", rub >= 1 && rub <= 240);
            assertTrue("صفحة " + p + ": الحزب رجع لورا (" + lastHizb + " ← " + hizb + ")",
                    hizb >= lastHizb);
            assertTrue("صفحة " + p + ": الربع رجع لورا (" + lastRub + " ← " + rub + ")",
                    rub >= lastRub);
            lastHizb = hizb;
            lastRub = rub;
            seenHizb.add(hizb);
            seenRub.add(rub);
        }
        assertEquals("الحزب الأول", 1, Mushaf.hizbOf(c, Mushaf.page(c, 1)));
        assertEquals("الحزب الأخير", 60, Mushaf.hizbOf(c, Mushaf.page(c, 604)));
        assertEquals("مش كل الأحزاب ظهرت", 60, seenHizb.size());
        assertEquals("مش كل الأرباع ظهرت", 240, seenRub.size());
    }

    /** الشريط العلوي بيعرض الحزب والربع، والأرقام عربية. */
    @Test
    public void theTopBarShowsTheHizbInArabicDigits() throws Exception {
        String src = new String(Files.readAllBytes(
                new java.io.File("app/src/main/java/com/alkoran/mawaqit/MushafScreen.java").exists()
                        ? new java.io.File("app/src/main/java/com/alkoran/mawaqit/MushafScreen.java").toPath()
                        : new java.io.File("src/main/java/com/alkoran/mawaqit/MushafScreen.java").toPath()),
                StandardCharsets.UTF_8);
        assertTrue("الحزب مش ظاهر في الشريط", src.contains("Mushaf.hizbOf("));
        assertTrue("الحزب لازم يتكتب بحرف ح", src.contains("\" • ح \""));
        assertTrue("الأرقام لازم تتحول لعربي", src.contains("Mushaf.arabic(hizb)"));
        assertTrue("الشريط لازم يفضل فيه الجزء", src.contains("\" • الجزء \""));
    }
}
