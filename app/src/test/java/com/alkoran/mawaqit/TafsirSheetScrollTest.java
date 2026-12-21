package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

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
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * شيت الآية في المصحف: لازم تقدر تقرا التفسير لآخره، أي طول.
 *
 * محمد بعت سكرين شوت ليوسف ٤ والنص واقف عند حد الكارت. الاختبار ده بيعيد الشاشة
 * على مقاس ٣٦٠×٧٢٠ dp وبيتحرك زي المستخدم بالظبط: بينزل بالشيت لحد كارت التفسير،
 * وبعدين بينزل جوه الكارت لحد آخر سطر — وبيتأكد إن آخر سطر ظاهر فعلاً.
 *
 * النص منقول من المصدر نفسه (quran.com، تفسير ابن كثير، رقم ١٤) ومحفوظ في
 * app/src/test/resources/tafsir — مش مكتوب بالإيد.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w360dp-h720dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TafsirSheetScrollTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @After
    public void reset() {
        TafsirText.clearLoaderForTests();
        TafsirCard.setDefaultSourceForTests(null);
    }

    @Test
    public void theYusufTafsirCanBeReadToItsLastLine() throws Exception {
        checkWholeTafsirIsReachable(12, 4, "tafsir/ibnkathir-12-4.txt", "12-4");
    }

    @Test
    public void theLongestTafsirInTheMushafCanBeReadToItsLastLine() throws Exception {
        checkWholeTafsirIsReachable(24, 31, "tafsir/ibnkathir-24-31.txt", "longest");
    }

    // ------------------------------------------------------------------ core

    private void checkWholeTafsirIsReachable(int surah, int ayah, String fixture, String tag)
            throws Exception {
        String text = fixture(fixture);
        Context c = ctx();
        TafsirText.save(c, TafsirSources.IBN_KATHIR, surah, ayah, text);
        TafsirCard.setDefaultSourceForTests(TafsirSources.IBN_KATHIR);

        View sheet = openSheet(activity(), surah + ":" + ayah);
        TextView body = (TextView) byDescription(sheet, "نص التفسير");
        ScrollView scroller = (ScrollView) byDescription(sheet, "نص التفسير المتحرك");
        View card = byDescription(sheet, "كارت التفسير");
        assertNotNull("كارت التفسير مش موجود", card);
        assertNotNull("نص التفسير مش جوه صندوق بيتحرك", scroller);
        assertNotNull(body);

        // النص كامل جوه العنصر، ومفيش سطر متقطوع بنقط
        assertEquals("نص التفسير ناقص", text.length(), body.getText().toString().length());
        assertFalse("فيه نقط قطع في النص", body.getText().toString().contains("…"));
        for (int line = 0; line < body.getLayout().getLineCount(); line++) {
            assertEquals("سطر مقطوع بنقط: " + line, 0, body.getLayout().getEllipsisCount(line));
        }

        Bitmap top = draw(sheet, "tafsir-sheet-" + tag + "-1-top.png");

        // ١) الشيت نفسه بيتنقل لحد كارت التفسير
        ScrollView outer = outerScroller(card);
        assertNotNull("الشيت مش جوه صندوق بيتحرك", outer);
        int outerRange = outer.getChildAt(0).getHeight() - outer.getHeight();
        assertTrue("الشيت مش بيتحرك: المحتوى " + outer.getChildAt(0).getHeight()
                + " والمساحة " + outer.getHeight(), outerRange > 0);

        int cardOffset = offsetIn(card, outer.getChildAt(0));
        outer.scrollTo(0, Math.min(outerRange, Math.max(0, cardOffset - 20)));
        int cardTopInView = cardOffset - outer.getScrollY();
        int cardBottomInView = cardTopInView + card.getHeight();
        assertTrue("كارت التفسير مش ظاهر بعد النزول: " + cardTopInView,
                cardTopInView >= 0);
        assertTrue("آخر الكارت مش ظاهر بعد النزول: " + cardBottomInView + " من " + outer.getHeight(),
                cardBottomInView <= outer.getHeight() + 1);

        Bitmap atCard = draw(sheet, "tafsir-sheet-" + tag + "-2-card.png");
        assertTrue("النزول ماغيّرش الصورة", diff(top, atCard) > 2000);

        // ٢) الصندوق جوه الكارت محدد الارتفاع والنص أطول منه
        assertTrue("صندوق التفسير أخد الشاشة: " + scroller.getHeight(),
                scroller.getHeight() <= H * 0.45f);
        assertTrue("النص مش محتاج تمرير: " + body.getHeight() + " جوه " + scroller.getHeight(),
                body.getHeight() > scroller.getHeight());

        // ٣) التمرير لآخر النص بيوصل لآخر سطر فعلاً
        int range = scroller.getChildAt(0).getHeight() - scroller.getHeight();
        scroller.scrollTo(0, range);
        int lastLine = body.getLayout().getLineCount() - 1;
        int bottomVisible = Math.min(body.getHeight() - 1, range + scroller.getHeight() - 1);
        assertEquals("آخر سطر في التفسير مش بيوصل له بالتمرير: "
                        + body.getLayout().getLineForVertical(bottomVisible) + " من "
                        + body.getLayout().getLineCount(),
                lastLine, body.getLayout().getLineForVertical(bottomVisible));

        Bitmap atEnd = draw(sheet, "tafsir-sheet-" + tag + "-3-end.png");
        assertTrue("التمرير جوه الكارت ماغيّرش الصورة", diff(atCard, atEnd) > 2000);
    }

    // ------------------------------------------------------------------ helpers

    private View openSheet(MainActivity a, String ayahKey) {
        MushafScreen.openAyahForTests(a, ayahKey, 187, () -> { });
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("شيت الآية مش ظاهر", dialog);
        View sheet = dialog.getWindow().getDecorView();
        sheet.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        sheet.layout(0, 0, W, H);
        return sheet;
    }

    /** أول ScrollView فوق الكارت: صندوق الشيت نفسه. */
    private static ScrollView outerScroller(View card) {
        View cur = card;
        while (cur != null) {
            if (cur.getParent() instanceof ScrollView) return (ScrollView) cur.getParent();
            cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
        }
        return null;
    }

    /** مكان العنصر جوه محتوى الصندوق اللي بيتحرك. */
    private static int offsetIn(View v, View contentRoot) {
        int y = 0;
        View cur = v;
        while (cur != null && cur != contentRoot) {
            y += cur.getTop();
            cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
        }
        return y;
    }

    private static int diff(Bitmap a, Bitmap b) {
        int count = 0;
        for (int y = 0; y < a.getHeight(); y += 2) {
            for (int x = 0; x < a.getWidth(); x += 2) {
                if (a.getPixel(x, y) != b.getPixel(x, y)) count++;
            }
        }
        return count;
    }

    private static View byDescription(View v, String desc) {
        if (desc.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = byDescription(g.getChildAt(i), desc);
                if (found != null) return found;
            }
        }
        return null;
    }

    private String fixture(String name) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(name)) {
            assertNotNull("ملف النص مش موجود: " + name, in);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8).trim();
        }
    }

    /** رسم الشيت زي ما هو دلوقتي، من غير أي إعادة قياس (عشان التمرير يفضل زي ما هو). */
    private Bitmap draw(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        v.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue("الصورة فاضية", new File(dir, name).length() > 5000);
        return bmp;
    }
}
