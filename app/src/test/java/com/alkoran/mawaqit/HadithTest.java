package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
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
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * الأحاديث: سبعة أصول بنصوصها الكاملة، كتب مسمّاة بالعربي، بحث في النص،
 * ولوحة شرح الباب بمصدره أو «الشرح غير متاح» صريحة. وكل ده من غير شبكة.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HadithTest {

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
    }

    /** مفيش رقم إنجليزي في أي نص معروض. */
    private void noLatinDigits(View v) {
        if (v instanceof TextView) {
            String s = ((TextView) v).getText() == null ? "" : ((TextView) v).getText().toString();
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                assertTrue("رقم إنجليزي في: " + s.substring(0, Math.min(40, s.length())),
                        c < '0' || c > '9');
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) noLatinDigits(g.getChildAt(i));
        }
    }

    @Test
    public void collectionsBooksAndText() throws Exception {
        Activity a = activity();
        JSONArray cols = ContentUi.array(ContentUi.hadiths(a), "collections");
        assertEquals(7, cols.length());

        JSONObject bukhari = cols.optJSONObject(0);
        assertNotNull(bukhari);
        assertEquals("bukhari", bukhari.optString("id"));
        assertTrue(bukhari.optString("name").contains("البخاري"));

        List<HadithRepo.Item> first = HadithRepo.ofBook(a, "bukhari", 1);
        assertTrue("أحاديث بدء الوحي " + first.size(), first.size() >= 5);
        assertTrue(first.get(0).text.length() > 40);
        assertEquals(1, first.get(0).book);

        List<HadithRepo.Item> hits = HadithRepo.search(a, "muslim", "الصلاة", 20);
        System.out.println("DIAG hits=" + hits.size());
        assertTrue("بحث في مسلم", hits.size() > 0);
        assertEquals("muslim", hits.get(0).collection);
    }

    @Test
    public void everyBookHasANameInArabic() throws Exception {
        Activity a = activity();
        JSONArray cols = ContentUi.array(ContentUi.hadiths(a), "collections");
        for (int i = 0; i < cols.length(); i++) {
            JSONObject c = cols.optJSONObject(i);
            JSONArray bs = ContentUi.array(c, "books");
            for (int k = 0; k < bs.length(); k++) {
                String name = bs.optJSONObject(k).optString("name");
                assertTrue("اسم باب فاضي في " + c.optString("id"), name.trim().length() > 3);
                for (int j = 0; j < name.length(); j++) {
                    char ch = name.charAt(j);
                    assertTrue("اسم باب فيه حرف لاتيني: " + name,
                            !(ch >= 'A' && ch <= 'Z') && !(ch >= 'a' && ch <= 'z'));
                }
            }
        }
    }

    @Test
    public void sharhIsThereWhenItExistsAndSaysSoWhenItDoesNot() throws Exception {
        Activity a = activity();
        System.out.println("DIAG bukhari-1 sharh=" + HadithRepo.sharh(a, "bukhari", 1).length()
                + " src=[" + HadithRepo.sharhSource(a, "bukhari", 1) + "]"
                + " muslim47=" + HadithRepo.sharh(a, "muslim", 47).length()
                + " src47=[" + HadithRepo.sharhSource(a, "muslim", 47) + "]"
                + " b40=" + HadithRepo.sharh(a, "bukhari", 40).length());
        assertTrue("شرح بدء الوحي", HadithRepo.sharh(a, "bukhari", 1).length() > 500);
        assertTrue(HadithRepo.sharhSource(a, "bukhari", 1).contains("فتح الباري"));
        assertTrue("شرح كتاب العلم", HadithRepo.sharh(a, "muslim", 47).length() > 500);
        assertTrue(HadithRepo.sharhSource(a, "muslim", 47).contains("النووي"));
        assertEquals("باب مالوش شرح", 0, HadithRepo.sharh(a, "bukhari", 40).length());
    }

    @Test
    public void screensRender() throws Exception {
        Activity a = activity();
        View cols = layout(ContentScreens.hadithsPage(a));
        noLatinDigits(cols);
        shot(cols, "hadith-collections.png");

        JSONObject bukhari = ContentScreens.hadithCollection(a, "bukhari");
        assertNotNull(bukhari);
        View books = layout(ContentScreens.hadithBooksPage(a, bukhari));
        noLatinDigits(books);
        shot(books, "hadith-books.png");

        JSONObject book1 = ContentScreens.hadithBook(bukhari, 1);
        assertNotNull(book1);
        View withSharh = layout(ContentScreens.hadithBookPage(a, bukhari, book1));
        noLatinDigits(withSharh);
        shot(withSharh, "hadith-book-sharh.png");

        JSONObject book40 = ContentScreens.hadithBook(bukhari, 40);
        if (book40 != null) {
            View noSharh = layout(ContentScreens.hadithBookPage(a, bukhari, book40));
            shot(noSharh, "hadith-book-nosharh.png");
        }

        View sharh = layout(ContentScreens.sharhPage(a, "كتاب بدء الوحي",
                HadithRepo.sharh(a, "bukhari", 1), HadithRepo.sharhSource(a, "bukhari", 1)));
        shot(sharh, "hadith-sharh-text.png");

        View search = layout(ContentScreens.hadithSearchPage(a, "الصلاة"));
        shot(search, "hadith-search.png");
    }
}
