package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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
import java.util.HashSet;
import java.util.Set;

/** أسماء الله الحسنى: ٩٩، عربية، مش فاضية، مفيش تكرار، والمصدر مكتوب على الشاشة. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AsmaTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void thereAreExactlyNinetyNineArabicNamesWithNoDuplicates() {
        MainActivity a = activity();
        JSONArray list = AsmaScreen.names(a);
        assertEquals("عدد الأسماء", 99, list.length());
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject n = list.optJSONObject(i);
            String name = n == null ? "" : n.optString("name").trim();
            assertFalse("اسم فاضي في رقم " + (i + 1), name.isEmpty());
            assertEquals("الترقيم مش متسلسل", i + 1, n.optInt("number"));
            for (int c = 0; c < name.length(); c++) {
                char ch = name.charAt(c);
                boolean arabic = (ch >= 0x0600 && ch <= 0x06FF) || ch == ' ';
                assertTrue("حرف مش عربي في «" + name + "»", arabic);
            }
            assertTrue("اسم مكرر: " + name, seen.add(name));
        }
    }

    @Test
    public void theScreenShowsTheNamesAndTheSource() throws Exception {
        MainActivity a = activity();
        a.showPageForTests(20);
        View page = a.visiblePageForTests();
        assertTrue("الشاشة مفيهاش اسم", hasText(page, "الرَّحْمَنُ"));
        assertTrue("الشاشة مفيهاش المصدر", hasText(page, "aladhan.com"));
        assertTrue("العدد مش مكتوب", hasText(page, "تسعة وتسعون"));

        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        decor.draw(canvas);
        File dir = new File("build/screenshots");
        if (!dir.exists()) dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, "asma-1.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    private static boolean hasText(View v, String needle) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(needle)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasText(g.getChildAt(i), needle)) return true;
            }
        }
        return false;
    }
}
