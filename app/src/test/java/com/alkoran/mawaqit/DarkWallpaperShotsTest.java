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
            assertShotsDiffer(new File("build/screenshots"),
                    new String[]{"dark-wp-none.png", "dark-wp-0.png", "dark-wp-1.png",
                            "dark-wp-2.png", "dark-wp-3.png", "dark-wp-4.png", "dark-wp-5.png"});
        } finally {
            Ui.applyWallpaper(app, -1);
            Ui.setMode(app, Ui.MODE_AUTO);
        }
    }

    /** حماية من نفس الغلطة: لو كل الصور طلعت متطابقة يبقى الخلفية مش بتتطبق. */
    private static void assertShotsDiffer(File dir, String[] names) throws Exception {
        java.util.Set<String> hashes = new java.util.HashSet<>();
        for (String n : names) {
            File f = new File(dir, n);
            assertTrue(n, f.length() > 5000);
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] d = md.digest(java.nio.file.Files.readAllBytes(f.toPath()));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            hashes.add(sb.toString());
        }
        assertTrue("الخلفيات كلها طلعت نفس الصورة — الخلفية مش بتتطبق على الرئيسية",
                hashes.size() >= names.length - 1);
    }
}
