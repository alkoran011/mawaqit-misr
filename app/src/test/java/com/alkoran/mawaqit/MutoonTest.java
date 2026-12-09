package com.alkoran.mawaqit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * المتون: كل متن بنصه من مصدره، أبياته كاملة (صدر وعجز)، وعدد أبياته زي ما هو في المصدر،
 * والشاشات بتفتح من غير سطر مقطوع ومن غير رقم إنجليزي.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MutoonTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private View layout(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        return v;
    }

    private void shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static boolean hasLatinDigit(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }

    @Test
    public void everyMatnIsCompleteAndCarriesItsSource() {
        Activity a = activity();
        JSONArray matns = ContentUi.array(ContentUi.mutoon(a), "matns");
        assertTrue("عدد المتون " + matns.length(), matns.length() >= 2);

        Set<String> ids = new HashSet<>();
        int total = 0;
        for (int i = 0; i < matns.length(); i++) {
            JSONObject m = matns.optJSONObject(i);
            assertNotNull(m);
            String id = m.optString("id");
            assertTrue("متن من غير معرّف", ids.add(id));
            assertTrue(id + " من غير عنوان", m.optString("title").length() > 0);
            assertTrue(id + " من غير مؤلف", m.optString("author").length() > 0);
            assertTrue(id + " من غير باب", m.optString("category").length() > 0);
            assertTrue(id + " من غير مصدر", m.optString("source").length() > 0);
            assertTrue(id + " من غير رابط مصدر", m.optString("source_url").startsWith("https://"));

            int counted = 0;
            JSONArray sections = ContentUi.array(m, "sections");
            assertTrue(id + " من غير أبواب", sections.length() > 0);
            Set<String> lines = new HashSet<>();
            for (int s = 0; s < sections.length(); s++) {
                JSONObject sec = sections.optJSONObject(s);
                assertNotNull(sec);
                JSONArray verses = ContentUi.array(sec, "verses");
                assertTrue(id + " فيه باب فاضي", verses.length() > 0);
                for (int v = 0; v < verses.length(); v++) {
                    JSONObject verse = verses.optJSONObject(v);
                    assertNotNull(verse);
                    String sadr = verse.optString("sadr").trim();
                    String ajuz = verse.optString("ajuz").trim();
                    assertTrue(id + " بيت من غير صدر", sadr.length() > 0);
                    assertTrue(id + " بيت من غير عجز", ajuz.length() > 0);
                    assertTrue(id + " رقم إنجليزي في بيت", !hasLatinDigit(sadr) && !hasLatinDigit(ajuz));
                    assertTrue(id + " بيت مكرر: " + sadr, lines.add(sadr + "|" + ajuz));
                    counted++;
                }
            }
            assertTrue(id + " عدد الأبيات مش مطابق: " + counted + " / " + m.optInt("verse_count", 0),
                    counted == m.optInt("verse_count", 0));
            total += counted;
        }

        // العددان اللي في المصدر نفسه: تحفة الأطفال ٦١ بيت، والبيقونية ٣٤ بيت
        for (int i = 0; i < matns.length(); i++) {
            JSONObject m = matns.optJSONObject(i);
            if ("tuhfa".equals(m.optString("id"))) assertTrue("تحفة الأطفال " + m.optInt("verse_count", 0), m.optInt("verse_count", 0) == 61);
            if ("bayquni".equals(m.optString("id"))) assertTrue("البيقونية " + m.optInt("verse_count", 0), m.optInt("verse_count", 0) == 34);
        }
        assertTrue("إجمالي الأبيات " + total, total >= 95);
    }

    /** ألفية ابن مالك: ١٠٠٢ بيت من OpenITI، مفيش بيت ناقص نصفه ولا علامة صفحة، وصورة من الشاشة. */
    @Test
    public void alfiyyaIsComplete() throws Exception {
        Activity a = activity();
        JSONArray matns = ContentUi.array(ContentUi.mutoon(a), "matns");
        JSONObject alf = null;
        for (int i = 0; i < matns.length(); i++) {
            JSONObject m = matns.optJSONObject(i);
            if (m != null && "alfiyya".equals(m.optString("id"))) alf = m;
        }
        assertNotNull("ألفية ابن مالك مش موجودة في المتون", alf);
        org.junit.Assert.assertEquals("عدد أبيات الألفية", 1002, alf.optInt("verse_count"));
        JSONArray secs = alf.getJSONArray("sections");
        int count = 0;
        for (int i = 0; i < secs.length(); i++) {
            JSONArray vs = secs.getJSONObject(i).getJSONArray("verses");
            for (int k = 0; k < vs.length(); k++) {
                JSONObject v = vs.getJSONObject(k);
                assertTrue("بيت ناقص في «" + secs.getJSONObject(i).optString("title") + "»",
                        v.optString("sadr").length() > 3 && v.optString("ajuz").length() > 3);
                assertTrue("علامة صفحة في النص",
                        !v.optString("sadr").contains("PageV") && !v.optString("ajuz").contains("PageV"));
                count++;
            }
        }
        org.junit.Assert.assertEquals("مجموع الأبيات المقروءة", 1002, count);
        assertTrue("أبواب الألفية " + secs.length(), secs.length() >= 70);
        View page = layout(ContentScreens.matnPage(a, alf));
        List<TextView> texts = new ArrayList<>();
        collect(page, texts);
        boolean first = false;
        for (TextView t : texts) {
            String s = t.getText() == null ? "" : t.getText().toString();
            if (s.contains("قال محمد هو ابن مالك")) first = true;
            assertTrue("رقم إنجليزي في صفحة الألفية: " + s, !hasLatinDigit(s));
        }
        assertTrue("أول بيت في الألفية مش ظاهر", first);
        shot(page, "matn-alfiyya.png");
    }

    @Test
    public void mutoonListAndOneMatnRender() throws Exception {
        Activity a = activity();
        View page = layout(ContentScreens.mutoonPage(a));
        shot(page, "mutoon-list.png");

        JSONArray matns = ContentUi.array(ContentUi.mutoon(a), "matns");
        JSONObject tuhfa = null;
        for (int i = 0; i < matns.length(); i++) {
            JSONObject m = matns.optJSONObject(i);
            if (m != null && "tuhfa".equals(m.optString("id"))) tuhfa = m;
        }
        assertNotNull("متن تحفة الأطفال مش موجود", tuhfa);

        View matn = layout(ContentScreens.matnPage(a, tuhfa));
        List<TextView> texts = new ArrayList<>();
        collect(matn, texts);
        boolean title = false, firstVerse = false;
        for (TextView t : texts) {
            String s = t.getText() == null ? "" : t.getText().toString();
            if (s.contentEquals("تحفة الأطفال")) title = true;
            if (s.contains("يَقُولُ رَاجِي رَحمةِ الْغَفُورِ")) firstVerse = true;
            assertTrue("رقم إنجليزي في صفحة المتن: " + s, !hasLatinDigit(s));
        }
        assertTrue("عنوان المتن مش ظاهر", title);
        assertTrue("أول بيت مش ظاهر", firstVerse);
        shot(matn, "matn-tuhfa.png");

        // كل بيت على سطرين: الصدر سطر والعجز سطر، عشان مفيش سطر يتقطع
        for (TextView t : texts) {
            String s = t.getText() == null ? "" : t.getText().toString();
            if (s.contains("\n")) {
                assertTrue("بيت من غير سطرين", s.split("\n").length == 2);
            }
        }
    }
}
