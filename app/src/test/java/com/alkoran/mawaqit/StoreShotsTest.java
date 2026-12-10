package com.alkoran.mawaqit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.File;
import java.io.FileOutputStream;

/**
 * لقطات صفحة المتجر: موبايل + تابلت ٧ و١٠ بوصة، بمقاسات جوجل.
 *
 * الصور بتترسم بفيوهات التطبيق نفسها (NATIVE graphics) مش بصور مركّبة، عشان اللي
 * بيتحط في المتجر يكون نفس اللي المستخدم بيشوفه.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StoreShotsTest {

    private static final int[][] PHONE = {{1080, 1920}};
    private static final int[][] TAB_7 = {{1200, 1920}};
    private static final int[][] TAB_10 = {{1600, 2560}};

    /** تفسير ابن كثير لسورة القارعة آية ١، منقول كامل من المصدر (quran.com tafsir 14). */
    private static final String IBN_KATHIR =
            "مكية\n\nالقارعة من أسماء القيامة كالحاقة والطامة والصاخة والغاشية وغير ذلك.";


    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private MainActivity activity() {
        // العلامة لازم تتظبط قبل بناء الشاشات، لأن شاشة التفسير بتتقرا وقت الإنشاء
        QuranReader.setMark(ApplicationProvider.getApplicationContext(), "101:1", 600);
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @After
    public void reset() {
        TafsirText.clearLoaderForTests();
        TafsirCard.setDefaultSourceForTests(null);
    }

    @Test
    public void phoneScreenshotsForTheStore() throws Exception {
        Context c = ctx();
        TafsirText.save(c, TafsirSources.IBN_KATHIR, 101, 1, IBN_KATHIR);
        MainActivity a = activity();
        int w = PHONE[0][0], h = PHONE[0][1];

        shot(a, 0, w, h, "phone-01-home.png");
        shot(a, 1, w, h, "phone-02-times.png");
        shot(a, 2, w, h, "phone-03-qibla.png");
        shot(a, 3, w, h, "phone-04-adhkar.png");
        shot(a, 25, w, h, "phone-05-tafsir.png");
        // شيت الآية وتفسيرها جوه القرآن، بمقاس جوجل نفسه
        MushafScreen.openAyahForTests(a, "101:1", 600, () -> { });
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(dialog);
        fixedShot(dialog.getWindow().getDecorView(), w, h, "phone-06-ayah-tafsir.png");
    }

    @Test
    public void tabletScreenshotsForTheStore() throws Exception {
        Context c = ctx();
        TafsirText.save(c, TafsirSources.IBN_KATHIR, 101, 1, IBN_KATHIR);
        MainActivity a = activity();

        for (int[] size : TAB_7) {
            shot(a, 0, size[0], size[1], "tablet7-01-home.png");
            shot(a, 3, size[0], size[1], "tablet7-02-adhkar.png");
            shot(a, 25, size[0], size[1], "tablet7-03-tafsir.png");
            shot(a, 2, size[0], size[1], "tablet7-04-qibla.png");
        }
        for (int[] size : TAB_10) {
            shot(a, 0, size[0], size[1], "tablet10-01-home.png");
            shot(a, 3, size[0], size[1], "tablet10-02-adhkar.png");
            shot(a, 25, size[0], size[1], "tablet10-03-tafsir.png");
            shot(a, 2, size[0], size[1], "tablet10-04-qibla.png");
        }
    }

    private void shot(MainActivity a, int page, int w, int h, String name) throws Exception {
        a.showPageForTests(page);
        // شاشة التفسير بقت فهرس سور: بنفتح السورة عشان اللقطة تبان فيها السورة بآياتها
        if (page == 25) TafsirScreen.showSurahForTests(a, 101);
        capture(a, w, h, name);
    }

    private void capture(MainActivity a, int w, int h, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        decor.draw(canvas);
        write(bmp, name);
    }

    private void fixedShot(View v, int w, int h, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        v.draw(canvas);
        write(bmp, name);
    }

    private void tallShot(View v, int w, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(v.getMeasuredHeight(), 1920);
        v.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        v.draw(canvas);
        write(bmp, name);
    }

    private void write(Bitmap bmp, String name) throws Exception {
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue("الصورة فاضية: " + name, new File(dir, name).length() > 5000);
    }
}
