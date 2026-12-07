package com.alkoran.mawaqit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * القبلة: مجسم الكعبة بيترسم في النهاري والليلي، ومعاه سهم اتجاه القبلة،
 * من غير أي صور ولا ملفات من بره.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QiblaTest {

    private static final int W = 900;
    private static final int H = 900;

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

    @Test
    public void kaabaRendersInDayAndNight() throws Exception {
        Activity a = activity();
        QiblaView day = new QiblaView(a);
        day.setQibla(136.0);
        day.setBackgroundColor(Ui.BG);
        assertNotNull(day);
        layout(day);
        shot(day, "qibla-day.png");

        RuntimeEnvironment.setQualifiers("+night");
        Activity nightActivity = Robolectric.buildActivity(MainActivity.class).setup().get();
        QiblaView night = new QiblaView(nightActivity);
        night.setQibla(136.0);
        night.setBackgroundColor(Ui.BG);
        layout(night);
        shot(night, "qibla-night.png");
    }
}
