package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * ملف القرآن جوه التطبيق بيتقارن بنص مرجعي خارجي محفوظ في
 * app/src/test/resources/quran-41-12-reference.json، عشان أي خطأ في الملف يمسكه البناء.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class QuranReferenceTest {

    private static String readStream(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static JSONObject reference() throws Exception {
        InputStream in = QuranReferenceTest.class.getClassLoader()
                .getResourceAsStream("quran-41-12-reference.json");
        assertNotNull("الملف المرجعي مش موجود في resources", in);
        return new JSONObject(readStream(in));
    }

    /** الحروف بس: شيل الحركات والتطويل والتشكيل، ووحّد أشكال الألف والياء. */
    static String skeleton(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 0x0610 && c <= 0x061A) || (c >= 0x064B && c <= 0x065F)
                    || (c >= 0x06D6 && c <= 0x06ED) || c == 0x0640 || c == 0x0670) {
                continue;
            }
            if (c == 0x0671 || c == 0x0622 || c == 0x0623 || c == 0x0625) c = 0x0627;
            if (c == 0x0649) c = 0x064A;
            b.append(c);
        }
        return b.toString().trim();
    }

    private static String localAyah(Context c) {
        JSONObject quran = ContentUi.quran(c);
        assertNotNull("quran.json مش مقروء", quran);
        JSONArray surahs = quran.optJSONArray("surahs");
        assertNotNull(surahs);
        for (int i = 0; i < surahs.length(); i++) {
            JSONObject s = surahs.optJSONObject(i);
            if (s == null || s.optInt("number") != 41) continue;
            JSONArray ayahs = s.optJSONArray("ayahs");
            if (ayahs == null) continue;
            for (int j = 0; j < ayahs.length(); j++) {
                JSONObject ay = ayahs.optJSONObject(j);
                if (ay != null && ay.optInt("number") == 12) return ay.optString("text");
            }
        }
        return null;
    }

    @Test
    public void theQuranFileMatchesAnOutsideReference() throws Exception {
        String expected = skeleton(reference().getString("text_uthmani"));
        assertTrue("المرجع نفسه فيه واو مكررة", !expected.contains("\u0648\u0648"));

        Context c = Robolectric.buildActivity(MainActivity.class).setup().get();
        String local = localAyah(c);
        assertNotNull("سورة فصلت ١٢ مش موجودة في quran.json", local);
        assertEquals("quran.json مختلف عن النص المرجعي", expected, skeleton(local));
    }
}
