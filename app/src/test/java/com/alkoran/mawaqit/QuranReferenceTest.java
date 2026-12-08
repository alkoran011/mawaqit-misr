package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * الآية اللي في «عن التطبيق» بتتقارن بنص مرجعي خارجي محفوظ في
 * app/src/test/resources/quran-41-12-reference.json، مش بملف quran.json بتاع التطبيق،
 * عشان لو الملف نفسه فيه غلط الفحص يمسكه.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class QuranReferenceTest {

    private static final int W = 1080;
    private static final int H = 2160;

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
                    || (c >= 0x06D6 && c <= 0x06ED) || c == 0x0640) {
                continue;
            }
            if (c == 0x0671 || c == 0x0622 || c == 0x0623 || c == 0x0625) c = 0x0627;
            if (c == 0x0649) c = 0x064A;
            b.append(c);
        }
        return b.toString().trim();
    }

    /** النص اللي بين علامتي التنصيص التانية والثالثة في سطر معنى الاسم. */
    static String quotedAyah(String line) {
        int first = line.indexOf('\u00AB');
        int second = line.indexOf('\u00AB', first + 1);
        int close = line.indexOf('\u00BB', second + 1);
        assertTrue("علامات التنصيص حوالين الآية مش موجودة", first >= 0 && second > first && close > second);
        return line.substring(second + 1, close);
    }

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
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
    public void theAyahInTheAppMatchesAnOutsideReference() throws Exception {
        JSONObject ref = reference();
        String expected = skeleton(ref.getString("text_uthmani"));
        assertTrue("المرجع نفسه فيه واو مكررة", !expected.contains("\u0648\u0648"));

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();

        // ١) ملف القرآن جوه التطبيق
        String local = localAyah(a);
        assertNotNull("سورة فصلت ١٢ مش موجودة في quran.json", local);
        assertEquals("quran.json مختلف عن النص المرجعي", expected, skeleton(local));

        // ٢) النص الظاهر على الشاشة
        View about = AboutScreen.create(a);
        about.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        about.layout(0, 0, W, H);
        List<TextView> views = new ArrayList<>();
        collect(about, views);
        String shown = null;
        for (TextView t : views) {
            String s = String.valueOf(t.getText());
            if (s.contains("\u0633\u0648\u0631\u0629 \u0641\u0635\u0644\u062a")) shown = s;
        }
        assertNotNull("سطر الآية مش ظاهر على الشاشة", shown);
        assertEquals("الشاشة مش بتعرض النص المتوقع حرفيًا", AboutScreen.T_NAME, shown);

        String ayah = quotedAyah(shown);
        String shownSkeleton = skeleton(ayah);

        // ٣) الكود بوينتس للنص المعروض، مطبوعة في لوج البناء قبل أي فحص
        StringBuilder cp = new StringBuilder();
        int waws = 0;
        for (int i = 0; i < ayah.length(); i++) {
            char c = ayah.charAt(i);
            if (c == '\u0648') waws++;
            cp.append(String.format(Locale.US, "U+%04X ", (int) c));
        }
        System.out.println("AYAH-SHOWN: " + ayah);
        System.out.println("AYAH-CODEPOINTS: " + cp);
        System.out.println("AYAH-SKELETON: " + shownSkeleton);
        System.out.println("AYAH-WAW-COUNT: " + waws);

        assertTrue("المقطع المعروض مش موجود حرفيًا جوّه النص المرجعي: " + shownSkeleton,
                expected.contains(shownSkeleton));
        assertTrue("المقطع لازم يبدأ بـ«وزينا» بواو واحدة: " + shownSkeleton,
                shownSkeleton.startsWith("وزينا"));
        assertTrue("المقطع لازم ينتهي بـ«بمصبيح»: " + shownSkeleton,
                shownSkeleton.endsWith("بمصبيح"));
        assertFalse("في واو مكررة في الآية المعروضة", shownSkeleton.contains("\u0648\u0648"));
        assertEquals("أول حرف في المقطع لازم يكون واو", '\u0648', ayah.charAt(0));
        assertTrue("تاني حرف واو كمان — يبقى في واو مكررة", ayah.charAt(1) != '\u0648');

        // ٣) الكود بوينتس للنص المعروض، مطبوعة في لوج البناء
        StringBuilder cp = new StringBuilder();
        int waws = 0;
        for (int i = 0; i < ayah.length(); i++) {
            char c = ayah.charAt(i);
            if (c == '\u0648') waws++;
            cp.append(String.format(Locale.US, "U+%04X ", (int) c));
        }
        System.out.println("AYAH-SHOWN: " + ayah);
        System.out.println("AYAH-CODEPOINTS: " + cp);
        System.out.println("AYAH-SKELETON: " + skeleton(ayah));
        System.out.println("AYAH-WAW-COUNT: " + waws);
    }
}
