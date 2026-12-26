package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * شريط «فيه نسخة أحدث»: بيظهر لما فيه نسخة أحدث فعلًا، بيتقفل وخلاص، بيسكت تمامًا
 * لو مفيش نت، وبيسأل مرة واحدة كل ٢٤ ساعة بالكتير. ومابيغطيش أي حاجة في الشاشة.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class UpdateCheckTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    @Before
    public void cleanPrefs() {
        ctx().getSharedPreferences("mawaqit", Context.MODE_PRIVATE).edit().clear().commit();
    }

    @After
    public void reset() {
        UpdateCheck.clearForTests();
    }

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void idle(int rounds) {
        for (int i = 0; i < rounds; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            try {
                Thread.sleep(20);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Test
    public void noBarWhenTheInstalledVersionIsTheLatest() {
        UpdateCheck.setInstalledForTests(1515);
        UpdateCheck.setLoaderForTests(() -> 1515);
        MainActivity a = activity();
        idle(20);

        assertEquals("الشريط ظهر من غير تحديث", View.GONE, bar(a).getVisibility());
    }

    @Test
    public void barShowsForANewerVersionAndClosingItHidesItForGood() throws Exception {
        UpdateCheck.setInstalledForTests(1515);
        UpdateCheck.setLoaderForTests(() -> 1600);

        MainActivity a = activity();
        idle(40);
        View bar = bar(a);
        assertEquals("الشريط مش ظاهر مع إن فيه نسخة أحدث", View.VISIBLE, bar.getVisibility());
        assertNotNull("نص الشريط مش موجود", findText(bar, "فيه نسخة أحدث"));

        // الشريط بياخد مساحته لوحده: فوق الشريط السفلي ومش فوق المحتوى
        View root = (View) bar.getParent();
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        View content = ((ViewGroup) root).getChildAt(0);
        View nav = ((ViewGroup) root).getChildAt(((ViewGroup) root).getChildCount() - 1);
        assertTrue("الشريط فوق المحتوى", content.getBottom() <= bar.getTop() + 1);
        assertTrue("الشريط فوق الشريط السفلي", bar.getBottom() <= nav.getTop() + 1);
        // صورة الشريط نفسه زي ما هو مرسوم في التخطيط
        shotBar(bar);

        // الإغلاق: بيتقفل ومش بيرجع تاني لنفس النسخة
        TextView close = findText(bar, "✕");
        assertNotNull("زرار إغلاق الشريط مش موجود", close);
        close.performClick();
        assertEquals("الشريط ماقفلش", View.GONE, bar.getVisibility());

        MainActivity next = activity();
        idle(40);
        assertEquals("الشريط رجع تاني بعد ما المستخدم قفله",
                View.GONE, bar(next).getVisibility());
    }

    @Test
    public void withNoNetworkItStaysSilent() {
        UpdateCheck.setInstalledForTests(1515);
        UpdateCheck.setLoaderForTests(() -> {
            throw new java.io.IOException("no network");
        });
        MainActivity a = activity();
        idle(30);
        assertEquals("الشريط ظهر من غير نت", View.GONE, bar(a).getVisibility());
    }

    @Test
    public void asksAtMostOnceADay() {
        UpdateCheck.setInstalledForTests(1515);
        AtomicInteger calls = new AtomicInteger();
        UpdateCheck.setLoaderForTests(() -> {
            calls.incrementAndGet();
            return 1515;
        });

        activity();
        idle(30);
        activity();
        idle(30);

        assertEquals("التطبيق سأل عن التحديث أكتر من مرة في نفس اليوم", 1, calls.get());
    }

    // ------------------------------------------------------------------ helpers

    /** شريط التحديث في الشاشة الرئيسية (مش في أي قسم تاني). */
    private View bar(MainActivity a) {
        View root = a.getWindow().getDecorView();
        View found = byDescription(root, "شريط التحديث");
        assertNotNull("شريط التحديث مش موجود في الشاشة", found);
        return found;
    }

    /** صورة الشريط لوحده بعرض الشاشة، بنفس رسم التطبيق. */
    private void shotBar(View bar) throws Exception {
        int h = Math.max(bar.getHeight(), 1);
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                W, h, android.graphics.Bitmap.Config.RGB_565);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
        canvas.drawColor(Ui.BG);
        canvas.translate((W - bar.getWidth()) / 2f, 0);
        bar.draw(canvas);
        java.io.File dir = new java.io.File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        java.io.FileOutputStream out = new java.io.FileOutputStream(
                new java.io.File(dir, "update-bar.png"));
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue("الصورة فاضية", new java.io.File(dir, "update-bar.png").length() > 1000);
    }

    /** صورة الشاشة كاملة زي ما المستخدم شايفها. */
    private void shot(View v, String name) throws Exception {
        // RGB مش ARGB: خلفية النافذة شفافة، والبايت الشفاف بيطلع أسود في الصورة
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                W, H, android.graphics.Bitmap.Config.RGB_565);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bmp);
        canvas.drawColor(Ui.BG);
        v.draw(canvas);
        java.io.File dir = new java.io.File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        java.io.FileOutputStream out = new java.io.FileOutputStream(new java.io.File(dir, name));
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue("الصورة فاضية", new java.io.File(dir, name).length() > 5000);
    }

    private static View byDescription(View v, String desc) {
        if (desc.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = byDescription(g.getChildAt(i), desc);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static TextView findText(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(text)) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView hit = findText(g.getChildAt(i), text);
                if (hit != null) return hit;
            }
        }
        return null;
    }
}
