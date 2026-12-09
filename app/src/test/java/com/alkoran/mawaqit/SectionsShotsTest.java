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
        int[][] pages = {{23, 0}, {24, 0}, {22, 0}, {4, 0}, {7, 0}};
        String[] names = {"wird.png", "wallpapers.png", "prayer-calendar.png", "quran-hub.png", "zakat.png"};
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

    /** الرئيسية بكل خلفية: نشيل الأكتيفيتي ونبني واحد جديد لكل خلفية،
     *  لأن الخلفية بتترسم وقت بناء الشاشة نفسها. */
    @Test
    public void homeWithEveryWallpaper() throws Exception {
        android.app.Application app = org.robolectric.RuntimeEnvironment.getApplication();
        int[] list = {-1, 0, 1, 2, 3, 4, 5};
        for (int w : list) {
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
            String name = w < 0 ? "wp-none.png" : "wp-" + w + ".png";
            FileOutputStream out = new FileOutputStream(new File(dir, name));
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
            assertTrue(name, new File(dir, name).length() > 5000);
            a.finish();
        }
        assertShotsDiffer(new File("build/screenshots"),
                new String[]{"wp-none.png", "wp-0.png", "wp-1.png", "wp-2.png",
                        "wp-3.png", "wp-4.png", "wp-5.png"});
        Ui.applyWallpaper(app, -1);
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

    /** الزكاة من تحت خالص: كارت «أصل القاعدة» بالنص والمصدر. */
    @Test
    public void zakatSourceCardIsVisible() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.showPageForTests(7);
        View page = a.visiblePageForTests();
        android.widget.ScrollView sc = findScroll(page);
        assertTrue("مفيش ScrollView في شاشة الزكاة", sc != null);
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, W, H);
        sc.fullScroll(View.FOCUS_DOWN);
        decor.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        decor.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "zakat-source.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, "zakat-source.png").length() > 5000);
    }

    /** حالة «فاضي»: المنشورات على جهاز جديد مفيهاش ولا منشور. */
    @Test
    public void emptyStateShot() throws Exception {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.showPageForTests(15);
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
        FileOutputStream out = new FileOutputStream(new File(dir, "empty-posts.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, "empty-posts.png").length() > 5000);
    }

    private static android.widget.ScrollView findScroll(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView found = findScroll(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }
}
