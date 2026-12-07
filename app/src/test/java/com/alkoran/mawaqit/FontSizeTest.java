package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.HeaderViewListAdapter;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * حجم خط النصوص الطويلة: الضغط على «كبير» بيكبّر نص الحديث والدعاء فعلًا،
 * والاختيار بيتحفظ.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class FontSizeTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void theHadithTextGrowsWhenTheChipIsPressed() throws Exception {
        Activity a = activity();
        TextSize.set(a, 1f);

        JSONObject doc = ContentUi.hadiths(a);
        JSONObject col = ContentUi.array(doc, "collections").optJSONObject(0);
        JSONObject book = ContentUi.array(col, "books").optJSONObject(0);
        assertNotNull(col);
        assertNotNull(book);

        View page = ContentScreens.hadithBookPage(a, col, book);
        a.setContentView(page);   // الصورة بتتصور من شجرة الواجهة الحقيقية
        ListView list = find(page, ListView.class);
        assertNotNull("قايمة الأحاديث مش موجودة", list);
        HeaderViewListAdapter header = (HeaderViewListAdapter) list.getAdapter();
        BaseAdapter adapter = (BaseAdapter) header.getWrappedAdapter();
        float before = biggestText(adapter.getView(0, null, list));

        TextView big = findText(page, "كبير");
        assertNotNull("زرار «كبير» مش موجود في شاشة الأحاديث", big);
        big.performClick();

        assertEquals("الاختيار ما اتحفظش", 1.3f, TextSize.scale(a), 0.01f);
        float after = biggestText(adapter.getView(0, null, list));
        assertTrue("حجم نص الحديث ما كبرش: " + before + " ← " + after,
                after > before * 1.15f);
        shot(a.getWindow().getDecorView(), "hadith-size-big.png");
    }

    @Test
    public void theDuaTextGrowsWithTheChoice() {
        Activity a = activity();
        FrameLayout host = new FrameLayout(a);
        TextSize.set(a, 1f);
        float before = biggestText(DuaScreen.duaCard(a, "دعاء للاختبار", "مرجع", "", host));
        TextSize.set(a, 1.3f);
        float after = biggestText(DuaScreen.duaCard(a, "دعاء للاختبار", "مرجع", "", host));
        assertTrue("حجم نص الدعاء ما كبرش: " + before + " ← " + after,
                after > before * 1.15f);
    }

    @Test
    public void theChipsSaveTheChoiceAndTellTheScreen() {
        Activity a = activity();
        TextSize.set(a, 1f);
        final boolean[] told = {false};
        View row = TextSize.chips(a, () -> told[0] = true);
        assertNotNull("عنوان الشريط مش موجود", findText(row, "حجم الخط"));
        TextView big = findText(row, "كبير");
        assertNotNull("زرار «كبير» مش موجود", big);
        big.performClick();
        assertEquals("الاختيار ما اتحفظش", 1.3f, TextSize.scale(a), 0.01f);
        assertTrue("الشاشة ما اتنبهتش إن الحجم اتغير", told[0]);
    }

    /** صورة للشاشة بعد التكبير، عشان الفرق يبان بالعين مش بالكود بس. */
    private void shot(View v, String name) throws Exception {
        int w = 1080, h = 2160;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    private static float biggestText(View v) {
        float max = 0f;
        if (v instanceof TextView) max = ((TextView) v).getTextSize();
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                max = Math.max(max, biggestText(g.getChildAt(i)));
            }
        }
        return max;
    }

    private static TextView findText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findText(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static <T extends View> T find(View v, Class<T> type) {
        if (type.isInstance(v)) return type.cast(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                T found = find(g.getChildAt(i), type);
                if (found != null) return found;
            }
        }
        return null;
    }
}
