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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * مراجعة المصحف كله: الـ٦٠٤ صفحة، كل سطر فيها. لكل صفحة بنقيس:
 * السطور ممتدة من الهامش لليهامش، مفيش سطر طالع بره، عدد السطور زي المطبوع،
 * وبلوك النص واخد الصفحة من فوق لتحت. وصور حقيقية لصفحات نموذجية.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafAllPagesTest {

    private static final int W = 1080, H = 2160;
    private static final int[] SHOT_PAGES = {1, 2, 3, 50, 100, 200, 300, 400, 500, 603, 604};

    private MushafView render(Activity a, int page) {
        MushafView v = new MushafView(a);
        v.setPage(Mushaf.page(a, page));
        FrameLayout parent = new FrameLayout(a);
        parent.addView(v, new FrameLayout.LayoutParams(W, H));
        parent.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, W, H);
        // الاختبار ده بيقيس صفحة واحدة، فبنقفل السكرول المتصل عشان يبقى سريع
        v.setContinuousForTests(false);
        return v;
    }

    /** حبر الصفحة: بكسل أغمق من الورق، مقياس صغير عشان يبقى سريع. */
    private int inkOf(MushafView v) {
        int sw = W / 4, sh = H / 4;
        Bitmap bmp = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.scale(0.25f, 0.25f);
        v.draw(c);
        int[] px = new int[sw * sh];
        bmp.getPixels(px, 0, sw, 0, 0, sw, sh);
        int ink = 0;
        for (int p : px) {
            int r = (p >> 16) & 0xFF, g = (p >> 8) & 0xFF, b = p & 0xFF;
            if ((r + g + b) / 3 < 170) ink++;
        }
        return ink;
    }

    @Test
    public void allSixHundredFourPagesAreLaidOutClean() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        StringBuilder report = new StringBuilder();
        int problems = 0;
        int minShare = 100, maxShare = 0;
        for (int page = 1; page <= Mushaf.PAGES; page++) {
            MushafView v = render(a, page);
            StringBuilder bad = new StringBuilder();
            float[] fill = v.lineFillForTests();
            int lines = 0, tight = 0;
            for (float f : fill) {
                if (f <= 0f) continue;
                lines++;
                if (f < 0.93f) tight++;
                if (f > 1.02f) bad.append(" سطر طالع بره الهامش(").append(String.format("%.2f", f)).append(")");
            }
            if (lines < 3) bad.append(" سطور قليلة(").append(lines).append(")");
            if (tight > 0) bad.append(" سطور مش ممتدة(").append(tight).append(")");
            if (v.lineCountForTests() > 16) bad.append(" سطور أكتر من ١٥(").append(v.lineCountForTests()).append(")");
            int share = Math.round(v.blockShareForTests() * 100);
            minShare = Math.min(minShare, share);
            maxShare = Math.max(maxShare, share);
            if (share < 70) bad.append(" النص واخد ").append(share).append("% من الصفحة");
            boolean shoot = false;
            for (int s : SHOT_PAGES) if (s == page) shoot = true;
            if (shoot) {
                int ink = inkOf(v);
                if (ink < 300) bad.append(" الصفحة شبه فاضية(حبر=").append(ink).append(")");
                Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                v.draw(new Canvas(bmp));
                FileOutputStream out = new FileOutputStream(new File(dir, "mushaf-page-" + page + ".png"));
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                out.close();
            }
            if (bad.length() > 0) {
                problems++;
                report.append("صفحة ").append(page).append(":").append(bad).append("\n");
            }
        }
        String summary = "صفحات: " + Mushaf.PAGES + " • صفحات فيها مشكلة: " + problems
                + " • أقل نسبة امتلاء: " + minShare + "% • أعلى نسبة: " + maxShare + "%\n";
        Files.write(new File(dir, "mushaf-pages-report.txt").toPath(),
                (summary + report).getBytes(StandardCharsets.UTF_8));
        assertTrue("مشاكل تنسيق في المصحف:\n" + summary + report, problems == 0);
    }
}
