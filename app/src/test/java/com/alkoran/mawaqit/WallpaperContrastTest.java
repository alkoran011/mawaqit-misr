package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Color;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * الخلفيات لازم تفضل مقروءة: بنحسب نسبة التباين بين لون النص ولون الخلفية
 * في كل اتجاه وفي الوضعين (فاتح وغامق) لكل خلفية، وبالافتراضي كمان.
 * لو حد رجّع خلفية غامقة على وضع فاتح، البناء يفشل.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class WallpaperContrastTest {

    private static double lum(int c) {
        int[] v = {Color.red(c), Color.green(c), Color.blue(c)};
        double[] ch = new double[3];
        for (int i = 0; i < 3; i++) {
            double s = v[i] / 255.0;
            ch[i] = s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * ch[0] + 0.7152 * ch[1] + 0.0722 * ch[2];
    }

    private static double contrast(int a, int b) {
        double la = lum(a), lb = lum(b);
        double hi = Math.max(la, lb), lo = Math.min(la, lb);
        return (hi + 0.05) / (lo + 0.05);
    }

    @Test
    public void everyWallpaperKeepsTextReadable() {
        Application app = RuntimeEnvironment.getApplication();
        for (int theme = Ui.THEME_CURRENT; theme <= Ui.THEME_C; theme++) {
            for (int mode = 0; mode < 2; mode++) {
                boolean isDark = mode == 1;
                Ui.applyTheme(app, theme, isDark);
                for (int w = -1; w < Ui.WALLPAPERS.length; w++) {
                    Ui.applyWallpaper(app, w);
                    int top = Ui.wallpaperPair(w)[0];
                    int bottom = Ui.wallpaperPair(w)[1];
                    String where = "الاتجاه " + theme + (isDark ? " غامق" : " فاتح")
                            + " والخلفية " + w;
                    assertTrue(where + ": تباين النص فوق " + Math.round(contrast(Ui.TEXT, top)),
                            contrast(Ui.TEXT, top) >= 4.5);
                    assertTrue(where + ": تباين النص تحت " + Math.round(contrast(Ui.TEXT, bottom)),
                            contrast(Ui.TEXT, bottom) >= 4.5);
                    assertTrue(where + ": تباين النص الثانوي " + Math.round(contrast(Ui.MUTED, top)),
                            contrast(Ui.MUTED, top) >= 3.0);
                }
            }
        }
    }

    @Test
    public void wallpapersCanBeCleared() {
        Application app = RuntimeEnvironment.getApplication();
        Ui.applyWallpaper(app, 4);
        assertEquals(4, Ui.wallpaper);
        Ui.applyWallpaper(app, -1);
        assertEquals("مفيش طريقة ترجّع الخلفية الافتراضية", -1, Ui.wallpaper);
        assertEquals(4, Ui.clampWallpaper(4));
        assertEquals(-1, Ui.clampWallpaper(-5));
    }
}
