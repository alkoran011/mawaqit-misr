package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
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
import java.util.regex.Pattern;

/**
 * شروح المتون: كل شرح باسم مؤلفه ومصدره ورابطه وترخيصه، ونصه حرفي من ويكي مصدر،
 * وأي باب مالوش شرح بيقول «الشرح غير متاح» صراحة.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SharhTest {

    private static final int W = 1080;
    private static final int H = 2160;
    private static final Pattern LATIN_DIGIT = Pattern.compile("[0-9]");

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
        int colors = 0;
        Bitmap small = Bitmap.createScaledBitmap(bmp, 60, 120, false);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (int y = 0; y < 120; y++) {
            for (int x = 0; x < 60; x++) seen.add(small.getPixel(x, y));
        }
        colors = seen.size();
        assertTrue("الصورة فاضية: " + name + " ألوان " + colors, colors > 5);
    }

    private static ScrollView findScroller(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView found = findScroller(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findContaining(View v, String part) {
        if (v instanceof TextView && ((TextView) v).getText().toString().contains(part)) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findContaining(g.getChildAt(i), part);
                if (found != null) return found;
            }
        }
        return null;
    }

    private View frame(Activity a, View page) {
        FrameLayout f = new FrameLayout(a);
        f.addView(page, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(f);
        return f;
    }

    @Test
    public void everySharhSectionHasItsOwnSourceAndText() throws Exception {
        Activity a = activity();
        JSONObject data = ContentUi.sharhMatns(a);
        assertNotNull("ملف الشروح مش موجود", data);
        JSONArray books = ContentUi.array(data, "books");
        assertEquals("عدد كتب الشرح", 1, books.length());
        JSONObject book = books.optJSONObject(0);
        assertTrue("اسم الشارح ناقص", book.optString("author").contains("ابن عقيل"));
        assertTrue("المتن مش مذكور", book.optString("matn").contains("ألفية ابن مالك"));
        assertTrue("سطر الترخيص ناقص", book.optString("licence").length() > 20);

        JSONArray sections = ContentUi.array(book, "sections");
        assertEquals("عدد أبواب الشرح", 6, sections.length());
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            assertTrue("باب من غير عنوان", sec.optString("title").length() > 3);
            assertTrue("رابط المصدر ناقص: " + sec.optString("title"),
                    sec.optString("source_url").startsWith("https://ar.wikisource.org/wiki/"));
            JSONArray blocks = ContentUi.array(sec, "blocks");
            assertTrue("باب فاضي: " + sec.optString("title"), blocks.length() > 10);
            int chars = 0;
            for (int k = 0; k < blocks.length(); k++) {
                JSONObject b = blocks.optJSONObject(k);
                JSONArray v = b.optJSONArray("v");
                if (v != null) {
                    assertTrue("بيت ناقص الصدر", v.optString(0).length() > 5);
                    assertTrue("بيت ناقص العجز", v.optString(1).length() > 3);
                } else {
                    chars += b.optString("t").length();
                }
            }
            assertTrue("شرح قصير أوي: " + sec.optString("title"), chars > 1000);
            String all = blocks.toString();
            assertTrue("بقايا تنسيق ويكي في " + sec.optString("title"),
                    !all.contains("[[") && !all.contains("{{") && !all.contains("<ref"));
            assertTrue("أرقام إنجليزية في " + sec.optString("title"), !LATIN_DIGIT.matcher(all).find());
        }
    }

    @Test
    public void sharhScreensOpenAndShowTheSource() throws Exception {
        Activity a = activity();

        View books = frame(a, ContentScreens.sharhBooksPage(a));
        assertNotNull("اسم كتاب الشرح مش ظاهر", findContaining(books, "شرح ابن عقيل على ألفية ابن مالك"));
        assertNotNull("المتن اللي الشرح بيشرحه مش ظاهر", findContaining(books, "ألفية ابن مالك"));
        shot(books, "sharh-books.png");

        JSONObject book = ContentUi.array(ContentUi.sharhMatns(a), "books").optJSONObject(0);
        View chapters = frame(a, ContentScreens.sharhBookPage(a, book));
        for (String t : new String[]{"الكلام وما يتألف منه", "المعرب والمبني", "النكرة والمعرفة",
                "العلم", "اسم الإشارة", "الموصول"}) {
            assertNotNull("باب مش ظاهر: " + t, findContaining(chapters, t));
        }
        shot(chapters, "sharh-chapters.png");

        JSONObject sec = ContentUi.array(book, "sections").optJSONObject(0);
        View page = frame(a, ContentScreens.sharhSectionPage(a, book, sec));
        assertNotNull("أبيات المتن مش ظاهرة", findContaining(page, "كلامنا لفظ مفيد كاستقم"));
        assertNotNull("كلام الشارح مش ظاهر", findContaining(page, "المصدر: شرح ابن عقيل"));
        assertNotNull("رابط المصدر مش ظاهر", findContaining(page, "ar.wikisource.org"));
        assertNotNull("ترخيص الشرح مش ظاهر", findContaining(page, "المؤلف في الملك العام"));
        shot(page, "sharh-section.png");
        ScrollView sc = findScroller(page);
        assertNotNull("مفيش تمرير في صفحة الشرح", sc);
        sc.scrollTo(0, 100000);
        page.invalidate();
        shot(page, "sharh-source.png");
    }

    @Test
    public void matnWithoutSharhSaysSo() throws Exception {
        Activity a = activity();
        JSONObject matns = ContentUi.mutoon(a);
        JSONObject tuhfa = ContentUi.array(matns, "matns").optJSONObject(0);
        View page = frame(a, ContentScreens.matnPage(a, tuhfa));
        assertNotNull("سطر «الشرح غير متاح» مش ظاهر", findContaining(page, "الشرح غير متاح"));
    }
}
