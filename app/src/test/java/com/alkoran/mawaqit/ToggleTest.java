package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * المفتاح المرسوم بإيدينا: الدايرة جوّه المسار في الحالتين، والمفتاح ما بيرسمش حاجة
 * بره المسار، والمفعّل بيقلب ناحية الشمال في الواجهة العربية.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ToggleTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void theThumbIsInsideTheTrackInBothStates() {
        Activity a = activity();
        for (boolean on : new boolean[]{false, true}) {
            Toggle t = draw(a, on);
            Bitmap first = render(t);
            assertTrue("المفتاح ما اترسمش", first.getWidth() > 0);
            RectF track = t.trackBounds();
            RectF thumb = t.thumbBounds();

            assertEquals("مسار المفتاح مش على حدود الـview", 0f, track.left, 0.5f);
            assertTrue("الدايرة فوق المسار: " + on, thumb.top > track.top + 1f);
            assertTrue("الدايرة تحت المسار: " + on, thumb.bottom < track.bottom - 1f);
            assertTrue("الدايرة طالعة من اليمين: " + on, thumb.right < track.right - 1f);
            assertTrue("الدايرة طالعة من الشمال: " + on, thumb.left > track.left + 1f);

            Bitmap bmp = first;
            int midY = bmp.getHeight() / 2;
            for (int x = 0; x < bmp.getWidth(); x++) {
                if (x >= track.left && x <= track.right) continue;
                assertEquals("في رسم بره المسار عند x=" + x, 0, bmp.getPixel(x, midY));
            }
            int cx = (int) ((thumb.left + thumb.right) / 2f);
            int cy = (int) ((thumb.top + thumb.bottom) / 2f);
            assertEquals("لون الدايرة غلط في الحالة " + on,
                    on ? Ui.SWITCH_THUMB : Ui.TEXT, bmp.getPixel(cx, cy));
            int trackX = (int) (track.left + 2);
            assertEquals("لون المسار غلط في الحالة " + on,
                    on ? Ui.SWITCH_TRACK_ON : Ui.SWITCH_TRACK_OFF, bmp.getPixel(trackX, midY));
        }
    }

    @Test
    public void theThumbFlipsToTheLeftWhenOnInArabic() {
        Activity a = activity();
        Toggle off = draw(a, false);
        Toggle on = draw(a, true);
        render(off);
        render(on);
        assertTrue("المقفول لازم تكون دايرته على اليمين",
                off.thumbBounds().centerX() > off.getWidth() / 2f);
        assertTrue("المفعّل لازم تكون دايرته على الشمال في العربي",
                on.thumbBounds().centerX() < on.getWidth() / 2f);
    }

    @Test
    public void clickingFlipsItAndTellsTheScreen() {
        Activity a = activity();
        Toggle t = new Toggle(a);
        final boolean[] told = {false};
        t.setOnChange((toggle, checked) -> told[0] = checked);
        t.performClick();
        assertTrue("المفتاح ما اتفاعلش مع الضغط", t.isChecked());
        assertTrue("الشاشة ما اتبلّغتش", told[0]);
        t.performClick();
        assertTrue("المفتاح ما رجعش زي ما كان", !t.isChecked());
    }

    private Toggle draw(Activity a, boolean on) {
        Toggle t = new Toggle(a);
        t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        t.setChecked(on);
        t.measure(View.MeasureSpec.makeMeasureSpec(Ui.dp(a, 52), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(Ui.dp(a, 32), View.MeasureSpec.EXACTLY));
        t.layout(0, 0, t.getMeasuredWidth(), t.getMeasuredHeight());
        return t;
    }

    private Bitmap render(View v) {
        Bitmap bmp = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        return bmp;
    }
}
