package com.alkoran.mawaqit;

import static org.junit.Assert.assertTrue;

import android.app.Application;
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

/** الرئيسية في الوضع الغامق بكل خلفية: نتأكد بالعين إن الكلام لسه مقروء. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DarkWallpaperShotsTest {

    private static final int W = 1080, H = 2160;

    @Test
    public void homeWithEveryWallpaperInDarkMode() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        Ui.setMode(app, Ui.MODE_DARK);
        try {
            for (int w = -1; w < Ui.WALLPAPERS.length; w++) {
                Ui.applyWallpaper(app, w);
                MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
                a.showPageForTests(0);
                View decor = a.getWindow().getDecorView();
                decor.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
                decor.layout(0, 0, W, H);
                Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bmp);
                canvas.drawColor(Ui.BG);
                decor.draw(canvas);
                File dir = new File("build/screenshots");
                assertTrue(dir.exists() || dir.mkdirs());
                String name = w < 0 ? "dark-wp-none.png" : "dark-wp-" + w + ".png";
                FileOutputStream out = new FileOutputStream(new File(dir, name));
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                out.close();
                assertTrue(name, new File(dir, name).length() > 5000);
            }
        } finally {
            Ui.applyWallpaper(app, -1);
            Ui.setMode(app, Ui.MODE_AUTO);
        }
    }
}
