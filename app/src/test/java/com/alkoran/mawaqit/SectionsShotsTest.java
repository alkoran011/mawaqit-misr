package com.alkoran.mawaqit;

import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** صور الشاشات الجديدة من الفيوهات نفسها: الورد، الخلفيات، تقويم الصلاة، فهرس القرآن. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SectionsShotsTest {

    private static final int W = 1080, H = 2160;

    @Test
    public void everyNewSectionDraws() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        int[][] pages = {{23, 0}, {24, 0}, {22, 0}, {4, 0}};
        String[] names = {"wird.png", "wallpapers.png", "prayer-calendar.png", "quran-hub.png"};
        for (int i = 0; i < pages.length; i++) {
            a.showPageForTests(pages[i][0]);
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
            FileOutputStream out = new FileOutputStream(new File(dir, names[i]));
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            assertTrue(names[i], new File(dir, names[i]).length() > 5000);
        }
    }

    /** الرئيسية بكل خلفية: بنصوّرها عشان نتأكد بالعين إن الكروت والنصوص لسه مقروءة. */
    @Test
    public void homeWithEveryWallpaper() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.showPageForTests(0);
        int[] list = {-1, 0, 1, 2, 3, 4, 5};
        for (int w : list) {
            Ui.applyWallpaper(a, w);
            View decor = a.getWindow().getDecorView();
            Ui.paintBackground(decor);
            decor.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, W, H);
            Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.drawColor(Ui.BG);
            decor.draw(canvas);
            File dir = new File("build/screenshots");
            assertTrue(dir.exists() || dir.mkdirs());
            String name = w < 0 ? "wp-none.png" : "wp-" + w + ".png";
            FileOutputStream out = new FileOutputStream(new File(dir, name));
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            assertTrue(name, new File(dir, name).length() > 5000);
        }
    }
}
