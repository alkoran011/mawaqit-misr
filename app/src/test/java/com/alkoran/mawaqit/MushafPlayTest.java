package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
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
import java.util.regex.Pattern;

/**
 * التلاوة المتواصلة: الآية اللي بتتقرا بتتعلّم على الصفحة، والصفحة بتمشي مع الصوت،
 * ولو النت قطع بنقف بهدوء عند الآية اللي وصلناها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafPlayTest {

    private static final int W = 1080;
    private static final int H = 2160;
    private static final Pattern LATIN_DIGIT = Pattern.compile("[0-9]");

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private MushafView page(Activity a, int number) {
        MushafView v = new MushafView(a);
        v.setPage(Mushaf.page(a, number));
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        return v;
    }

    private Bitmap draw(View v) {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        return bmp;
    }

    @Test
    public void everyAyahKnowsItsPageSoThePageCanFollowTheVoice() {
        Activity a = activity();
        assertEquals("صفحة آية الكرسي", 42, Mushaf.pageOfAyah(a, 2, 255));
        assertEquals("أول صفحة", 1, Mushaf.pageOfAyah(a, 1, 1));

        int page = Mushaf.pageOfAyah(a, 2, 255);
        Mushaf.Page p = Mushaf.page(a, page);
        boolean found = false;
        for (Mushaf.Line line : p.lines) {
            for (Mushaf.Word w : line.words) {
                if ("2:255".equals(w.ayah)) found = true;
            }
        }
        assertTrue("الآية مش على الصفحة اللي رجعها البحث", found);
    }

    @Test
    public void theAyahBeingRecitedIsMarkedOnThePage() throws Exception {
        Activity a = activity();
        MushafView v = page(a, 1);
        assertTrue("آية الفاتحة مش ظاهرة على أول صفحة", v.showsAyah("1:2"));
        assertFalse("آية من سورة تانية ظاهرة على أول صفحة", v.showsAyah("2:255"));

        Bitmap before = draw(v);
        v.setPlaying("1:2");
        assertEquals("الآية اللي بتتقرا مش متسجلة", "1:2", v.playing());
        Bitmap after = draw(v);

        int changed = 0;
        for (int y = 0; y < H; y += 3) {
            for (int x = 0; x < W; x += 3) {
                if (before.getPixel(x, y) != after.getPixel(x, y)) changed++;
            }
        }
        assertTrue("مفيش تعليم ظهر على الآية (بكسل متغير: " + changed + ")", changed > 200);

        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "mushaf-playing.png"));
        after.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, "mushaf-playing.png").length() > 5000);

        v.setPlaying(null);
        Bitmap cleared = draw(v);
        int left = 0;
        for (int y = 0; y < H; y += 3) {
            for (int x = 0; x < W; x += 3) {
                if (before.getPixel(x, y) != cleared.getPixel(x, y)) left++;
            }
        }
        assertTrue("التعليم فضل بعد ما الصوت وقف: " + left, left < 50);
    }

    @Test
    public void aZoomedPageMovesSoTheRecitedAyahStaysInView() throws Exception {
        Activity a = activity();
        MushafView v = page(a, 1);
        float flat = v.panYForTests();
        v.setZoom(2f);
        v.focusAyah("1:7");
        float low = v.panYForTests();
        v.focusAyah("1:1");
        float high = v.panYForTests();
        assertTrue("الصفحة المكبّرة مش بتتحرك مع الآية (من " + low + " لـ " + high + ")",
                Math.abs(low - high) > 50);
        assertTrue("الآية الأخيرة مش بتظهر في وسط الشاشة", low < 0);
        v.focusAyah("1:7");
        assertTrue("الآية مش متوسّطة أفقيًا على التكبير (panX=" + v.panXForTests() + ")",
                Math.abs(v.panXForTests()) > 50);
        assertEquals("على الحجم العادي مفيش زحزحة", 0f, flat, 0.01f);

        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        v.setZoom(2f);
        v.focusAyah("1:7");
        v.setPlaying("1:7");
        Bitmap bmp = draw(v);
        FileOutputStream out = new FileOutputStream(new File(dir, "mushaf-playing-zoom.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, "mushaf-playing-zoom.png").length() > 5000);
    }

    @Test
    public void theSequenceMovesToTheNextAyahAndStopsAtTheEnd() {
        assertEquals(6, Player.nextAyah(5, 7));
        assertEquals(-1, Player.nextAyah(7, 7));
        assertEquals(-1, Player.nextAyah(9, 7));
    }

    @Test
    public void whenTheNetworkDropsWePauseCalmlyAtTheAyahWeReached() {
        String message = Player.pauseMessage(2, 255);
        assertTrue("الرسالة مش بتقول إن النت قطع: " + message, message.contains("النت قطع"));
        assertTrue("الرسالة مش بتقول وقفنا فين: " + message, message.contains("٢٥٥"));
        assertTrue("الرسالة مفيهاش طريقة نكمّل", message.contains("كمّل من هنا"));
        assertFalse("أرقام إنجليزية في الرسالة", LATIN_DIGIT.matcher(message).find());
        assertNotNull(message);
    }
}
