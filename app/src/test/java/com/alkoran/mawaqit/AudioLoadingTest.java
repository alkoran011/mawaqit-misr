package com.alkoran.mawaqit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * مؤشر «بيتحمّل» لصوت التلاوة: نفس مكوّن الحالات الموحّد (كارت + عنوان + سطر توضيحي)
 * ومعاه مؤشر دوّار، وبيبان على أول تشغيل بس.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AudioLoadingTest {

    private static final int W = 1080;

    @Test
    public void loadingStateHasSpinnerAndText() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        LinearLayout card = Ui.loadingState(a, "بيتحمّل الصوت…", "أول مرة بس، وبعد كده بيشتغل من غير نت");
        assertNotNull("الحالة من غير خلفية", card.getBackground());
        ProgressBar pb = null;
        boolean title = false, sub = false;
        for (int i = 0; i < card.getChildCount(); i++) {
            View ch = card.getChildAt(i);
            if (ch instanceof ProgressBar) pb = (ProgressBar) ch;
            if (ch instanceof TextView) {
                String s = ((TextView) ch).getText().toString();
                if (s.contains("بيتحمّل")) title = true;
                if (s.contains("من غير نت")) sub = true;
            }
        }
        assertNotNull("مفيش مؤشر تحميل", pb);
        assertTrue("مفيش عنوان", title);
        assertTrue("مفيش سطر التوضيح", sub);

        LinearLayout empty = Ui.emptyState(a, "مفيش حاجة", null);
        assertTrue("پادينج الحالة مش زي الحالة الموحدة",
                card.getPaddingTop() == empty.getPaddingTop()
                        && card.getPaddingLeft() == empty.getPaddingLeft());
        assertTrue("الحالة مش فيها مؤشر زيادة على الكارت الموحد",
                card.getChildCount() >= empty.getChildCount() + 1);

        card.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.AT_MOST));
        card.layout(0, 0, W, card.getMeasuredHeight());
        assertTrue("الكارت مطبش", card.getMeasuredHeight() > 60);

        Bitmap bmp = Bitmap.createBitmap(W, card.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        cv.drawColor(0xFF0B1B2B);
        card.draw(cv);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        File out = new File(dir, "loading-audio.png");
        FileOutputStream fo = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
        assertTrue("الصورة فاضية", out.length() > 3000);
    }
}
