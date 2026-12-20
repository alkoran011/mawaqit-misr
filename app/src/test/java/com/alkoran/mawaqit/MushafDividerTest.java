package com.alkoran.mawaqit;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * الفاصل بين الصفحتين في السحب المتصل: خط ذهبي وفي نصه رقم الصفحة اللي بتبدأ تحته.
 * الصور بتتصوّر عند حد الصفحة بالظبط (نص الشاشة) عشان الفاصل يبان.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafDividerTest {

    private static final int W = 1080;
    private static final int H = 2160;
    /** الصفحة اللي في صورة محمد: ٢٢١، والحد اللي بينها وبين ٢٢٢. */
    private static final int PAGE = 221;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private MushafView view(Activity a, boolean continuous, boolean dividers) {
        MushafView v = new MushafView(a);
        v.setPage(Mushaf.page(a, PAGE));
        FrameLayout parent = new FrameLayout(a);
        parent.addView(v, new FrameLayout.LayoutParams(W, H));
        parent.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, W, H);
        v.setContinuousForTests(continuous);
        v.setPageDividersForTests(dividers);
        // ارتفاع الصفحة = ارتفاع الشاشة، فالسحب لنص صفحة بيخلّي الحد في نص الشاشة
        v.scrollToForTests(H / 2f);
        return v;
    }

    private Bitmap shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
        return bmp;
    }

    /** بكسلات ذهبية في شريط رفيع حوالين حد الصفحة (نص الشاشة). */
    private int goldAtBoundary(Bitmap bmp) {
        int count = 0;
        for (int y = H / 2 - 4; y <= H / 2 + 4; y++) {
            for (int x = 0; x < W; x++) {
                int c = bmp.getPixel(x, y);
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                if (r > 100 && r - b > 25 && g > b) count++;
            }
        }
        return count;
    }

    @Test
    public void theSeamBetweenTwoPagesCarriesAGoldLineAndThePageNumber() throws Exception {
        Activity a = activity();

        Bitmap withDivider = shot(view(a, true, true), "mushaf-divider-on.png");
        Bitmap without = shot(view(a, true, false), "mushaf-divider-off.png");

        int on = goldAtBoundary(withDivider);
        int off = goldAtBoundary(without);
        assertTrue("الفاصل مش ظاهر: ذهبي على الحد = " + on + "، من غيره = " + off,
                on > off + 150);
    }

    @Test
    public void singlePageModeHasNoDivider() throws Exception {
        Activity a = activity();

        Bitmap one = shot(view(a, false, true), "mushaf-divider-single-page.png");
        Bitmap off = shot(view(a, true, false), "mushaf-divider-off.png");
        int single = goldAtBoundary(one);
        int none = goldAtBoundary(off);
        assertTrue("وضع الصفحة الواحدة لازم يبقى من غير فاصل: " + single + " مقابل " + none,
                single < none + 150);
    }
}
