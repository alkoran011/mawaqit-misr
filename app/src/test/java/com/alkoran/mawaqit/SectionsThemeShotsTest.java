package com.alkoran.mawaqit;

import static org.junit.Assert.assertTrue;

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

/** الأقسام في الفاتح والغامق: نفس الشاشة مرتين، عشان أي لون مش متسق يبان. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SectionsThemeShotsTest {

    private static final int W = 1080, H = 2160;

    @Test
    public void sectionsInLightAndDark() throws Exception {
        int[][] pages = {{12, 0}, {7, 0}, {20, 0}};
        String[] names = {"fiqh", "zakat", "asma"};
        for (boolean dark : new boolean[]{false, true}) {
            Ui.applyTheme(RuntimeEnvironment.getApplication(), Ui.THEME_CURRENT, dark);
            MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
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
                String name = names[i] + (dark ? "-dark" : "-light") + ".png";
                File dir = new File("build/screenshots");
                assertTrue(dir.exists() || dir.mkdirs());
                FileOutputStream out = new FileOutputStream(new File(dir, name));
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                out.close();
                assertTrue(name, new File(dir, name).length() > 5000);
            }
        }
        Ui.applyTheme(RuntimeEnvironment.getApplication(), Ui.THEME_CURRENT, true);
    }
}
