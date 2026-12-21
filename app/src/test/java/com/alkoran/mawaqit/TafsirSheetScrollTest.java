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
 * شيت الآية في المصحف: نص التفسير لازم يتنقل جوه الكارت، والكارت يبقى بارتفاع
 * محدود عشان الأزرار تحته تفضل ظاهرة، وآخر سطر يوصل له بالتمرير.
 *
 * محمد بعت سكرين شوت لسورة يوسف آية ٤ والنص مقطوع عند حد الكارت؛ الاختبار ده
 * بيعيد نفس الشاشة على مقاس شاشة حقيقية (٣٦٠×٧٢٠ dp) ويتأكد إن النص كله
 * متاح، مش بس موجود جوه TextView.
 *
 * النص في الاختبار منقول من المصدر نفسه (quran.com، تفسير ابن كثير، رقم ١٤)
 * ومحفوظ في app/src/test/resources/tafsir — مش مكتوب بالإيد.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w360dp-h720dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TafsirSheetScrollTest {

    private static final int W = 1080;
    private static final int H = 2160; // ٣٦٠×٧٢٠ dp على xxhdpi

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

    // ------------------------------------------------------------ يوسف ٤ (سكرين شوت محمد)

    @Test
    public void theYusufTafsirScrollsInsideTheCardInsteadOfBeingCut() throws Exception {
        String text = fixture("tafsir/ibnkathir-12-4.txt");
        Context c = ctx();
        TafsirText.save(c, TafsirSources.IBN_KATHIR, 12, 4, text);
        TafsirCard.setDefaultSourceForTests(TafsirSources.IBN_KATHIR);

        View sheet = openSheet(activity(), "12:4");

        TextView body = (TextView) byDescription(sheet, "نص التفسير");
        ScrollView scroller = (ScrollView) byDescription(sheet, "نص التفسير المتحرك");
        View card = byDescription(sheet, "كارت التفسير");
        assertNotNull("كارت التفسير مش موجود", card);
        assertNotNull("نص التفسير مش جوه صندوق بيتحرك", scroller);
        assertNotNull(body);

        // النص كامل جوه العنصر، مفيش نقط قطع
        assertEquals("نص التفسير ناقص", text.length(), body.getText().toString().length());
        assertFalse("فيه نقط قطع في النص", body.getText().toString().contains("…"));
        for (int line = 0; line < body.getLayout().getLineCount(); line++) {
            assertEquals("سطر مقطوع بنقط: " + line, 0, body.getLayout().getEllipsisCount(line));
        }

        // الصندوق بارتفاع محدود (مش الشاشة كلها) والنص أطول منه
        assertTrue("صندوق التفسير أخد الشاشة: " + scroller.getHeight(),
                scroller.getHeight() <= H * 0.45f);
        assertTrue("النص مش محتاج تمرير: " + body.getHeight() + " جوه " + scroller.getHeight(),
                body.getHeight() > scroller.getHeight());

        // الأزرار تحت الكارت، مش فوقه
        View close = ((AlertDialog) ShadowAlertDialog.getLatestAlertDialog())
                .getButton(AlertDialog.BUTTON_NEGATIVE);
        assertNotNull("زرار الإغلاق مش موجود", close);
        int cardBottom = topIn(card, sheet) + card.getHeight();
        int buttonsTop = topIn(close, sheet);
        assertTrue("الأزرار فوق الكارت: الأزرار " + buttonsTop + " والكارت لآخره " + cardBottom,
                buttonsTop >= cardBottom);

        shot(sheet, "tafsir-sheet-12-4-top.png");

        // التمرير لآخر النص بيوصل لآخر سطر فعلاً
        assertReachesLastLine(body, scroller);
        shot(sheet, "tafsir-sheet-12-4-bottom.png");
    }

    // ------------------------------------------------------------ أطول تفسير في المصحف

    @Test
    public void theLongestTafsirInTheMushafStillReachesItsLastLine() throws Exception {
        String text = fixture("tafsir/ibnkathir-24-31.txt");
        Context c = ctx();
        TafsirText.save(c, TafsirSources.IBN_KATHIR, 24, 31, text);
        TafsirCard.setDefaultSourceForTests(TafsirSources.IBN_KATHIR);

        View sheet = openSheet(activity(), "24:31");

        TextView body = (TextView) byDescription(sheet, "نص التفسير");
        ScrollView scroller = (ScrollView) byDescription(sheet, "نص التفسير المتحرك");
        assertNotNull(body);
        assertNotNull(scroller);
        assertEquals("أطول تفسير ناقص في الشيت", text.length(), body.getText().toString().length());

        assertTrue("صندوق التفسير أخد الشاشة: " + scroller.getHeight(),
                scroller.getHeight() <= H * 0.45f);
        assertTrue("أطول تفسير مش محتاج تمرير", body.getHeight() > scroller.getHeight() * 3);

        shot(sheet, "tafsir-sheet-longest-top.png");
        assertReachesLastLine(body, scroller);
        shot(sheet, "tafsir-sheet-longest-bottom.png");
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

    /** بيتأكد إن التمرير لآخر النص بيخلي آخر سطر ظاهر على الشاشة. */
    private void assertReachesLastLine(TextView body, ScrollView scroller) {
        int range = scroller.getChildAt(0).getHeight() - scroller.getHeight();
        assertTrue("مفيش مسافة تمرير", range > 0);
        scroller.scrollTo(0, range);
        scroller.layout(scroller.getLeft(), scroller.getTop(),
                scroller.getRight(), scroller.getBottom());
        body.layout(body.getLeft(), body.getTop(), body.getRight(), body.getBottom());

        int lastLine = body.getLayout().getLineCount() - 1;
        int bottomVisible = Math.min(body.getHeight() - 1, range + scroller.getHeight() - 1);
        int lineAtBottom = body.getLayout().getLineForVertical(bottomVisible);
        assertEquals("آخر سطر في التفسير مش بيوصل له بالتمرير: " + lineAtBottom
                        + " من " + body.getLayout().getLineCount(),
                lastLine, lineAtBottom);
    }

    private static int topIn(View v, View root) {
        int y = 0;
        View cur = v;
        while (cur != null && cur != root) {
            y += cur.getTop();
            if (!(cur.getParent() instanceof View)) break;
            cur = (View) cur.getParent();
        }
        return y;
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

    private void shot(View v, String name) throws Exception {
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
    }
}
