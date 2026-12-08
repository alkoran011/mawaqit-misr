package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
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
 * الفقه: أربع كتب، كل باب ليه مسائله بنصها من المصدر، ومفيش باب فاضي ولا رقم إنجليزي.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FiqhTest {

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
    public void everyBookHasItsChaptersAndItsSource() {
        Activity a = activity();
        JSONArray books = ContentUi.array(ContentUi.fiqh(a), "books");
        assertTrue("عدد كتب الفقه " + books.length(), books.length() >= 18);

        Set<String> ids = new HashSet<>();
        int chapters = 0, items = 0, withTwoImams = 0;
        int malik = 0, hanafi = 0, shafii = 0, hanbali = 0;
        for (int i = 0; i < books.length(); i++) {
            JSONObject b = books.optJSONObject(i);
            assertNotNull(b);
            assertTrue("كتاب من غير معرّف", ids.add(b.optString("id")));
            assertTrue("كتاب من غير عنوان", b.optString("title").length() > 3);
            assertTrue("كتاب من غير مؤلف", b.optString("author").length() > 3);
            assertTrue("كتاب من غير مصدر", b.optString("source").length() > 3);
            assertTrue("كتاب من غير رابط", b.optString("source_url").startsWith("https://"));

            JSONArray chs = ContentUi.array(b, "chapters");
            assertTrue(b.optString("id") + " من غير أبواب", chs.length() > 3);
            assertEquals(b.optString("id") + " عدد الأبواب مش مطابق",
                    chs.length(), b.optInt("chapter_count", 0));
            int inBook = 0;
            for (int c = 0; c < chs.length(); c++) {
                JSONObject ch = chs.optJSONObject(c);
                assertNotNull(ch);
                assertTrue("باب من غير عنوان", ch.optString("title").trim().length() > 0);
                assertEquals("ترقيم الأبواب", c + 1, ch.optInt("n", -1));
                JSONArray its = ContentUi.array(ch, "items");
                assertTrue("باب فاضي: " + ch.optString("title"), its.length() > 0);
                for (int k = 0; k < its.length(); k++) {
                    JSONObject it = its.optJSONObject(k);
                    assertNotNull(it);
                    String text = it.optString("text").trim();
                    assertTrue("مسألة فاضية في " + ch.optString("title"), text.length() > 30);
                    assertTrue("رقم إنجليزي في نص الفقه", !hasLatinDigit(text));
                    JSONArray imams = ContentUi.array(it, "imams");
                    if (imams.length() >= 2) withTwoImams++;
                    for (int m = 0; m < imams.length(); m++) {
                        String name = imams.optString(m);
                        if ("مالك".equals(name)) malik++;
                        if ("أبو حنيفة".equals(name)) hanafi++;
                        if ("الشافعي".equals(name)) shafii++;
                        if ("أحمد".equals(name)) hanbali++;
                    }
                    items++; inBook++;
                }
                chapters++;
            }
            assertEquals(b.optString("id") + " عدد المسائل مش مطابق", inBook, b.optInt("item_count", 0));
        }
        assertTrue("عدد الأبواب " + chapters, chapters >= 400);
        assertTrue("عدد المسائل " + items, items >= 1100);
        // أقوال الأئمة لازم تكون موجودة في النصوص نفسها
        assertTrue("مالك " + malik, malik >= 200);
        assertTrue("أبو حنيفة " + hanafi, hanafi >= 150);
        assertTrue("الشافعي " + shafii, shafii >= 150);
        assertTrue("أحمد " + hanbali, hanbali >= 100);
        assertTrue("مسائل فيها قولين أو أكتر: " + withTwoImams,
                withTwoImams * 100 / items >= 50);
    }

    /** فقه المرأة وفتاوى المرأة: موجودين، بنصوصهم ومصادرهم، ومفيش حرف من عندنا. */
    @Test
    public void womensFiqhAndFatwasAreThere() throws Exception {
        Activity a = activity();
        JSONArray books = ContentUi.array(ContentUi.fiqh(a), "books");
        JSONObject women = null, fatwas = null;
        for (int i = 0; i < books.length(); i++) {
            JSONObject b = books.optJSONObject(i);
            if (b == null) continue;
            if ("women-fiqh".equals(b.optString("id"))) women = b;
            if ("women-fatwas".equals(b.optString("id"))) fatwas = b;
        }
        assertNotNull("فقه المرأة مش موجود", women);
        assertNotNull("فتاوى المرأة مش موجودة", fatwas);

        for (JSONObject b : new JSONObject[]{women, fatwas}) {
            assertTrue("كتاب من غير مصدر", b.optString("source").length() > 5);
            assertTrue("كتاب من غير رابط مصدر", b.optString("source_url").startsWith("https://"));
            JSONArray chs = ContentUi.array(b, "chapters");
            assertTrue(b.optString("id") + " أبواب قليلة", chs.length() >= 4);
            int items = 0;
            for (int c = 0; c < chs.length(); c++) {
                JSONObject ch = chs.optJSONObject(c);
                JSONArray its = ContentUi.array(ch, "items");
                assertTrue("باب فاضي: " + ch.optString("title"), its.length() > 0);
                for (int k = 0; k < its.length(); k++) {
                    String text = its.optJSONObject(k).optString("text").trim();
                    assertTrue("مسألة فاضية", text.length() > 30);
                    assertTrue("رقم إنجليزي في النص", !hasLatinDigit(text));
                    assertTrue("مسألة من غير نسبة للمصدر في أولها", 
                            k > 0 || text.contains("ar.wikisource.org") || text.contains("ويكي مصدر")
                                    || text.contains("binbaz.org.sa") || text.contains("alifta.gov.sa"));
                    items++;
                }
            }
            assertEquals(b.optString("id") + " عدد المسائل مش مطابق", items, b.optInt("item_count", 0));
            assertTrue(b.optString("id") + " مسائل قليلة", items >= 20);
        }

        Set<String> womenTitles = new HashSet<>();
        JSONArray wchs = ContentUi.array(women, "chapters");
        for (int c = 0; c < wchs.length(); c++) womenTitles.add(wchs.optJSONObject(c).optString("title"));
        assertTrue("باب صيام الحامل مش موجود", womenTitles.contains("صيام الحامل والمرضع"));
        assertTrue("باب حج المرأة مش موجود", womenTitles.contains("حج المرأة"));
        assertTrue("أبواب فقه المرأة قليلة: " + womenTitles.size(), womenTitles.size() >= 10);

        shot(layout(ContentScreens.fiqhPage(a)), "fiqh-books-women.png");
        shot(layout(ContentScreens.bookPage(a, women)), "fiqh-women-chapters.png");
        JSONArray chs = ContentUi.array(women, "chapters");
        shot(layout(ContentScreens.chapterPage(a, chs.optJSONObject(0))), "fiqh-women-chapter.png");
        JSONObject hajjWomen = null, pregWomen = null;
        for (int c = 0; c < chs.length(); c++) {
            JSONObject ch = chs.optJSONObject(c);
            if ("حج المرأة".contentEquals(ch.optString("title"))) hajjWomen = ch;
            if ("صيام الحامل والمرضع".contentEquals(ch.optString("title"))) pregWomen = ch;
        }
        assertNotNull("باب حج المرأة مش موجود", hajjWomen);
        assertNotNull("باب صيام الحامل مش موجود", pregWomen);
        View hajjView = layout(ContentScreens.chapterPage(a, hajjWomen));
        assertTrue("نص باب حج المرأة مش ظاهر", hajjView != null);
        shot(hajjView, "fiqh-women-hajj.png");
        JSONObject mosqueWomen = null;
        for (int c = 0; c < chs.length(); c++) {
            JSONObject ch = chs.optJSONObject(c);
            if ("صلاة المرأة في المسجد".contentEquals(ch.optString("title"))) mosqueWomen = ch;
        }
        assertNotNull("باب صلاة المرأة في المسجد مش موجود", mosqueWomen);
        View mosqueView = layout(ContentScreens.chapterPage(a, mosqueWomen));
        assertTrue("نص باب صلاة المرأة في المسجد مش ظاهر", mosqueView != null);
        shot(mosqueView, "fiqh-women-mosque.png");
        JSONObject hijab = null;
        for (int c = 0; c < chs.length(); c++) {
            JSONObject ch = chs.optJSONObject(c);
            if ("الحجاب".contentEquals(ch.optString("title"))) hijab = ch;
        }
        assertNotNull("باب الحجاب مش موجود", hijab);
        JSONArray hijabItems = ContentUi.array(hijab, "items");
        assertTrue("مسائل باب الحجاب قليلة: " + hijabItems.length(), hijabItems.length() >= 6);
        for (int k = 0; k < hijabItems.length(); k++) {
            String text = hijabItems.optJSONObject(k).optString("text");
            assertTrue("فتوى من غير نسبة للموقع",
                    text.contains("binbaz.org.sa") || text.contains("shamela.ws"));
            assertTrue("فتوى من غير رقم", text.contains("فتوى رقم"));
        }
        View hijabView = layout(ContentScreens.chapterPage(a, hijab));
        assertTrue("نص باب الحجاب مش ظاهر", hijabView != null);
        shot(hijabView, "fiqh-women-hijab.png");

    }

    @Test
    public void theFiqhScreensRender() throws Exception {
        Activity a = activity();
        shot(layout(ContentScreens.fiqhPage(a)), "fiqh-books.png");

        JSONArray books = ContentUi.array(ContentUi.fiqh(a), "books");
        JSONObject taharah = null;
        for (int i = 0; i < books.length(); i++) {
            JSONObject b = books.optJSONObject(i);
            if (b != null && "taharah".equals(b.optString("id"))) taharah = b;
        }
        assertNotNull("كتاب الطهارة مش موجود", taharah);
        View book = layout(ContentScreens.bookPage(a, taharah));
        shot(book, "fiqh-chapters.png");

        JSONArray chs = ContentUi.array(taharah, "chapters");
        JSONObject wudu = null;
        for (int i = 0; i < chs.length(); i++) {
            JSONObject ch = chs.optJSONObject(i);
            if (ch != null && ch.optString("title").contains("الوضوء")) wudu = ch;
        }
        assertNotNull("باب الوضوء مش موجود", wudu);
        View chapter = layout(ContentScreens.chapterPage(a, wudu));
        List<TextView> texts = new ArrayList<>();
        collect(chapter, texts);
        assertTrue("نص الباب مش ظاهر", texts.size() > 3);
        shot(chapter, "fiqh-chapter.png");

        // شاشة فاضية مش بتقع
        assertNotNull(ContentScreens.bookPage(a, new JSONObject()));
        assertNotNull(ContentScreens.chapterPage(a, new JSONObject()));
    }
}
