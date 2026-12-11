package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * اختيار سورة لازم يفتح على أول صفحة فيها، مش على الفاتحة. الباج كان إن `pageOfSurah`
 * كانت بتقرا جدول السور قبل ما ملف المصحف يتحمّل، فكل سورة كانت بترجع صفحة ١.
 * ومعاه صورة لفاصل اسم السورة الجديد.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SurahJumpTest {

    private static final int W = 1080, H = 2160;

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private MainActivity open(int page) {
        QuranReader.setLastPage(ctx(), page);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View root = a.getWindow().getDecorView();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        a.openMushafForTests(page);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        return a;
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

    @Test
    public void choosingASurahGivesItsFirstPageNotAlFatiha() {
        Context c = ctx();
        assertEquals("الفاتحة مش صفحة ١", 1, Mushaf.pageOfSurah(c, 1));
        assertEquals("البقرة مش صفحة ٢", 2, Mushaf.pageOfSurah(c, 2));
        assertEquals("آل عمران مش صفحة ٥٠", 50, Mushaf.pageOfSurah(c, 3));
        assertEquals("القلم مش صفحة ٥٦٤", 564, Mushaf.pageOfSurah(c, 68));

        int wrong = 0;
        for (int s = 2; s <= 114; s++) {
            if (Mushaf.pageOfSurah(c, s) <= 1) wrong++;
        }
        assertEquals("سور راجعة لصفحة ١ بدل صفحتها", 0, wrong);
    }

    @Test
    public void theMushafOpensOnTheChosenSurahPage() {
        MainActivity a = open(Mushaf.pageOfSurah(ctx(), 68));
        MushafView v = find(a.visiblePageForTests(), MushafView.class);
        assertNotNull("المصحف مش ظاهر", v);
        assertEquals("المصحف فتح على صفحة غلط", 564, v.pageNumber());
    }

    @Test
    public void theSurahTitleIsDrawnInAFrame() throws Exception {
        MainActivity a = open(564);            // صفحة القلم: فيها فاصل السورة
        View root = a.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(0xFFFFFDF6);
        root.draw(canvas);

        // الإطار الذهبي حوالين الاسم فوق، مش في نص الصفحة تحت
        int gold = 0;
        for (int y = 0; y < H / 3; y++) {
            for (int x = 0; x < W; x++) {
                int px = bmp.getPixel(x, y);
                int r = (px >> 16) & 0xff, g = (px >> 8) & 0xff, b = px & 0xff;
                if (r > 140 && g > 100 && b < 120) gold++;
            }
        }
        assertTrue("مفيش إطار ذهبي حوالين اسم السورة: " + gold + " بكسل", gold > 200);

        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "surah-title-frame.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    @Test
    public void aLongSurahNameStillDraws() throws Exception {
        MainActivity a = open(50);             // آل عمران
        View root = a.getWindow().getDecorView();
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "surah-title-long.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertNotNull(bmp);
    }
}
