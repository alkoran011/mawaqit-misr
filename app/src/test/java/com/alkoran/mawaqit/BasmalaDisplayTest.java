package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * البسملة في أول السورة مش جزء من الآية ١ (غير الفاتحة): ما تظهرش ملزوقة في العرض
 * والمشاركة والنسخ، وبيانات quran.json نفسها ما تتلمسش.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class BasmalaDisplayTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void ayahOneDoesNotShowTheBasmalaGluedToIt() {
        Activity a = activity();
        String basmala = QuranReader.ayahText(a, "1:1");
        assertTrue("الفاتحة آية ١ المفروض تكون البسملة نفسها", basmala.length() > 10);

        for (int surah : new int[]{2, 3, 4, 9, 55, 114}) {
            String raw = QuranReader.ayahText(a, surah + ":1");
            String shown = QuranReader.ayahTextForDisplay(a, surah + ":1");
            assertFalse("البسملة لسه ملزوقة في السورة " + surah, shown.startsWith(basmala));
            assertTrue("العرض فضي في السورة " + surah, shown.length() > 2);
            if (surah != 9) {
                assertTrue("الداتا اتغيرت في السورة " + surah, raw.startsWith(basmala));
                assertEquals("الباقي بعد البسملة اتغير في السورة " + surah,
                        raw.substring(basmala.length()).trim(), shown);
            }
        }
        assertEquals("الفاتحة آية ١ لازم تفضل زي ما هي", basmala, QuranReader.ayahTextForDisplay(a, "1:1"));
        assertEquals("آية ٢ ما المفروضش تتأثر", QuranReader.ayahText(a, "2:2"),
                QuranReader.ayahTextForDisplay(a, "2:2"));
    }

    @Test
    public void theAlfiyyaSitsInItsOwnFileSoItCanBePulledOut() throws Exception {
        Activity a = activity();
        java.io.File base = new java.io.File("src/main/assets/content/mutoon.json");
        if (!base.exists()) base = new java.io.File("app/src/main/assets/content/mutoon.json");
        String raw = new String(java.nio.file.Files.readAllBytes(base.toPath()),
                java.nio.charset.StandardCharsets.UTF_8);
        assertFalse("الألفية لازم تكون بره mutoon.json", raw.contains("alfiyya"));
        java.io.File own = new java.io.File(base.getParentFile(), "matn-alfiyya.json");
        assertTrue("ملف الألفية المستقل مش موجود", own.exists());

        org.json.JSONArray matns = ContentUi.array(ContentUi.mutoon(a), "matns");
        boolean found = false;
        int verses = 0;
        for (int i = 0; i < matns.length(); i++) {
            org.json.JSONObject m = matns.optJSONObject(i);
            if (m != null && "alfiyya".equals(m.optString("id"))) {
                found = true;
                verses = m.optInt("verse_count");
            }
        }
        assertTrue("الألفية مش ظاهرة في قايمة المتون بعد الضم", found);
        assertEquals("عدد أبيات الألفية بعد الضم", 1002, verses);
    }
}
