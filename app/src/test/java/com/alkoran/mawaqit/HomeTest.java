package com.alkoran.mawaqit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * الرئيسية الجديدة بالكود الحقيقي: كارت الصلاة، الخمس صلوات، التاريخ الهجري المحسوب،
 * شريط الأقسام، وآية اليوم اللي بتتقرأ من quran.json. والصورة بتترسم بالفيوهات نفسها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HomeTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void theHomeScreenIsTheApprovedOne() {
        MainActivity a = activity();
        View home = a.visiblePageForTests();

        // المداخل التلاتة الكبيرة القديمة اتشالت من الرئيسية
        assertFalse("لسه فيه مدخل القرآن الكبير", hasText(home, "آخر صفحة"));
        assertFalse("لسه فيه زرار كل الأقسام", hasText(home, "كل الأقسام"));

        // شريط الأقسام: خمسة عناصر بسطر واحد
        String[] grid = {"السبحة", "أسماء الله", "الأدعية", "وردك اليومي", "الخلفيات",
                "الزكاة", "الفقه", "الأحاديث", "قصص الأنبياء", "المتون",
                "تقويم الصلاة", "أدعية قرآنية", "الصلاة على النبي", "من نحن", "التفاعل"};
        for (String s : grid) assertTrue("خلية ناقصة في الشبكة: " + s, hasText(home, s));
        assertFalse("لسه فيه المزيد", hasText(home, "المزيد"));
        assertFalse("فهرس القرآن لسه في الشبكة", hasText(home, "فهرس القرآن"));

        // الخمس صلوات في سطر (الشروق مش صلاة)
        String[] five = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
        for (String s : five) assertTrue("صلاة ناقصة في السطر: " + s, hasText(home, s));
        assertFalse("الشروق اتحط في سطر الصلوات", hasText(home, "الشروق"));

        // التاريخ الهجري محسوب بتقويم أم القرى
        java.time.chrono.HijrahDate h = java.time.chrono.HijrahDate.now();
        String day = Ui.arabicDigits(String.valueOf(h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)));
        String dateLine = a.homeDateTextForTests();
        assertFalse("سطر التاريخ فاضي", dateLine.isEmpty());
        assertTrue("اليوم الهجري غلط: «" + dateLine + "»", dateLine.startsWith(day));
        assertTrue("مفيش هجري في السطر: «" + dateLine + "»", dateLine.contains("هـ"));

        // آية اليوم من الحزمة المتحققة
        String raw = QuranReader.ayahOfTheDay(a);
        String[] parts = raw.split("\\|", 3);
        assertTrue("آية اليوم فاضية", parts.length == 3 && parts[2].length() > 5);
        assertTrue("نص آية اليوم مش هو نص quran.json", hasText(home, parts[2]));
    }

    @Test
    public void theSectionsScreenHasTheSevenSections() {
        MainActivity a = activity();
        a.showPageForTests(19);
        View page = a.visiblePageForTests();
        String[] big = {"الزكاة", "الفقه", "الأحاديث", "قصص الأنبياء", "المتون"};
        for (String s : big) assertTrue("قسم ناقص: " + s, hasText(page, s));
        String[] small = {"من نحن", "التفاعل"};
        for (String s : small) assertTrue("قسم جانبي ناقص: " + s, hasText(page, s));
    }

    @Test
    public void theHomeScreenDrawsAndTheScreenshotIsWritten() throws Exception {
        MainActivity a = activity();
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        decor.draw(canvas);
        File dir = new File("build/screenshots");
        if (!dir.exists()) dir.mkdirs();
        FileOutputStream out = new FileOutputStream(new File(dir, "home-1.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(bmp.getWidth() == W);

        // صورة شاشة الأقسام كمان
        a.showPageForTests(19);
        View decor2 = a.getWindow().getDecorView();
        decor2.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        decor2.layout(0, 0, W, H);
        Bitmap bmp2 = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c2 = new Canvas(bmp2);
        c2.drawColor(Ui.BG);
        decor2.draw(c2);
        FileOutputStream out2 = new FileOutputStream(new File(dir, "sections-1.png"));
        bmp2.compress(Bitmap.CompressFormat.PNG, 100, out2);
        out2.close();
    }

    private static boolean hasText(View v, String needle) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(needle)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasText(g.getChildAt(i), needle)) return true;
            }
        }
        return false;
    }
}
