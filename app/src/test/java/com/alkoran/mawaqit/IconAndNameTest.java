package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** اسم التطبيق «هدى» والأيقونة الجديدة في مكانها بكل الكثافات. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class IconAndNameTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    @Test
    public void theAppIsCalledHuda() {
        Context c = ctx();
        assertEquals("هدى", c.getString(R.string.app_name));
        assertTrue("كلام «من نحن» لسه فيه الاسم القديم", AboutScreen.T_FREE.startsWith("هدى"));
        assertFalse(AboutScreen.T_FREE.contains("مواقيتي"));
    }

    @Test
    public void theAdaptiveIconHasItsLayers() {
        Context c = ctx();
        Drawable launcher = c.getDrawable(R.mipmap.ic_launcher);
        assertTrue("أيقونة التطبيق مش موجودة", launcher != null);
        assertTrue("أيقونة الجولة مش موجودة", c.getDrawable(R.mipmap.ic_launcher_round) != null);
        assertTrue("طبقة المقدمة مش موجودة", c.getDrawable(R.mipmap.ic_launcher_foreground) != null);
        assertTrue("الطبقة الأحادية مش موجودة", c.getDrawable(R.mipmap.ic_launcher_monochrome) != null);
    }

    @Test
    public void theIconIsTheWordAndNotAnEmptySquare() {
        Context c = ctx();
        Bitmap fg = BitmapFactory.decodeResource(c.getResources(), R.mipmap.ic_launcher_foreground);
        assertTrue("مفيش صورة للمقدمة", fg != null && fg.getWidth() > 100);
        int painted = 0;
        for (int y = 0; y < fg.getHeight(); y += 4) {
            for (int x = 0; x < fg.getWidth(); x += 4) {
                if ((fg.getPixel(x, y) >>> 24) > 40) painted++;
            }
        }
        int total = (fg.getWidth() / 4) * (fg.getHeight() / 4);
        assertTrue("الأيقونة فاضية", painted > total / 40);
        assertTrue("الأيقونة مليانة حبر زيادة", painted < total / 2);

        Bitmap notif = BitmapFactory.decodeResource(c.getResources(), R.drawable.ic_notification);
        assertTrue("أيقونة الإشعار مش موجودة", notif != null && notif.getWidth() >= 48);
    }
}
