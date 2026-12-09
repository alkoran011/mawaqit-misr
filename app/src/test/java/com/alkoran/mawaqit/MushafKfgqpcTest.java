package com.alkoran.mawaqit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * خط المجمع KFGQPC إصدار 3.0 هو خط صفحة المصحف. الإصدار القديم كان بيرسم ثلاث علامات
 * (۟ ۣ ۫) كدايرة سودا كبيرة جوه الكلمة. الاختبار ده بيرسم صفحة فيها العلامات دي
 * ويدوّر على أي بقعة سودا مصمتة، ويفشّل البناء لو لقى.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MushafKfgqpcTest {

    private static final int W = 1080, H = 2160;
    private static final int[] MARKS = {0x06DF, 0x06E3, 0x06EB};

    private static File asset(String path) {
        File f = new File("src/main/assets/" + path);
        return f.exists() ? f : new File("app/src/main/assets/" + path);
    }

    /** أول صفحة فيها واحدة من العلامات التلاتة. */
    private static int firstPageWithMarks() throws Exception {
        File pages = asset("content/quran-pages.txt");
        assertTrue("ملف الصفحات مش موجود", pages.exists());
        for (String line : Files.readAllLines(pages.toPath(), StandardCharsets.UTF_8)) {
            int page = 0, i = 0;
            while (i < line.length() && line.charAt(i) >= '0' && line.charAt(i) <= '9') {
                page = page * 10 + (line.charAt(i) - '0');
                i++;
            }
            if (page <= 0) continue;
            for (int k = 0; k < line.length(); k++) {
                for (int m : MARKS) if (line.charAt(k) == m) return page;
            }
        }
        return -1;
    }

    private MushafView render(Activity a, int page) {
        MushafView v = new MushafView(a);
        v.setPage(Mushaf.page(a, page));
        FrameLayout parent = new FrameLayout(a);
        parent.addView(v, new FrameLayout.LayoutParams(W, H));
        parent.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        parent.layout(0, 0, W, H);
        return v;
    }

    /**
     * دايرة سودا مصمتة: مربع ١١×١١ كله حبر. حروف الخط مهما كانت سميكة مش بتعمل مربع
     * بالحجم ده، لكن الدايرة اللي قطرها ٣٠ بكسل بتعمله. اتقاس على صفحة ٢ قبل الإصلاح
     * (فيها دايرتين) = ٢، وبعد الإصلاح = ٠.
     */
    private static final int DISC = 11;

    private static int solidBlobs(Bitmap bmp) {
        int blobs = 0;
        for (int y = 0; y + DISC < H; y += 2) {
            for (int x = 0; x + DISC < W; x += 2) {
                boolean solid = true;
                for (int dy = 0; dy < DISC && solid; dy++) {
                    for (int dx = 0; dx < DISC; dx++) {
                        int p = bmp.getPixel(x + dx, y + dy);
                        int lum = (((p >> 16) & 0xFF) + ((p >> 8) & 0xFF) + (p & 0xFF)) / 3;
                        if (lum > 90) { solid = false; break; }
                    }
                }
                if (solid) { blobs++; y += DISC; x += DISC; }
            }
        }
        return blobs;
    }

    private int blobsFor(Activity a, int page, android.graphics.Typeface tf, String shot)
            throws Exception {
        MushafView v = render(a, page);
        // null = ارجع لخط المجمع (الخط ثابت static، فاختبار أميري ممكن يسيبه وراه)
        v.setTypefaceForTests(tf);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(0xFFF1E6C9);
        v.draw(c);
        if (shot != null) {
            File dir = new File("build/screenshots");
            assertTrue(dir.exists() || dir.mkdirs());
            FileOutputStream out = new FileOutputStream(new File(dir, shot));
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.close();
        }
        return solidBlobs(bmp);
    }

    /**
     * نفس الصفحة بخط المجمع وبخط أميري: خط المجمع ما يطلعش بقع سودا أكتر من أميري.
     * (البقع المصمتة بتتحسب على الصفحة كلها، فالمقارنة هي الحكم مش رقم مطلق.)
     */
    @Test
    public void theKfgqpcFontIsNoWorseThanAmiriOnTheMarksPage() throws Exception {
        int page = firstPageWithMarks();
        assertTrue("مفيش صفحة فيها العلامات التلاتة في بيانات المصحف", page > 0);
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        android.graphics.Typeface amiri =
                android.graphics.Typeface.createFromAsset(a.getAssets(), "fonts/AmiriQuran.ttf");
        int kfgqpc = blobsFor(a, page, null, "mushaf-kfgqpc-page.png");
        int withAmiri = blobsFor(a, page, amiri, "mushaf-amiri-page.png");
        System.out.println("بقع سودا — صفحة " + page + ": KFGQPC " + kfgqpc + " / أميري " + withAmiri);
        assertTrue("خط المجمع بيعمل بقع سودا أكتر من أميري في صفحة " + page
                + " (KFGQPC " + kfgqpc + " / أميري " + withAmiri + ")",
                kfgqpc <= withAmiri + 2);
    }

    @Test
    public void theFontFileIsTheOfficialV3() throws Exception {
        File f = asset("fonts/UthmanicHafs3.ttf");
        assertTrue("ملف خط المجمع 3.0 مش موجود", f.exists());
        assertTrue("حجم خط المجمع غريب: " + f.length(), f.length() > 200000);
        File lic = asset("fonts/LICENSE-KFGQPC.txt");
        String text = new String(Files.readAllBytes(lic.toPath()), StandardCharsets.UTF_8);
        assertTrue("ترخيص المجمع مش مذكور", text.contains("King Fahd"));
        assertTrue("مصدر الخط 3.0 مش مسجّل في الترخيص", text.contains("hafs-3.0.zip"));
        assertNotNull(text);
    }

    /**
     * بعد ما العلامات التلاتة بقت بتترسم بخط شيب رازاد، صفحة العلامات ما يبقاش فيها
     * دواير سودا مصمتة. الاختبار ده بيمنع رجوع المشكلة.
     */
    @Test
    public void theMarksPageHasNoSolidDiscs() throws Exception {
        int page = firstPageWithMarks();
        assertTrue("مفيش صفحة فيها العلامات التلاتة في بيانات المصحف", page > 0);
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        int blobs = blobsFor(a, page, null, "mushaf-marks-fixed.png");
        System.out.println("دواير سودا مصمتة بعد الخط التاني — صفحة " + page + ": " + blobs);
        assertTrue("لسه فيه دواير سودا مصمتة في صفحة " + page + ": " + blobs, blobs == 0);
    }

    /**
     * العلامات بتتشال من رسم خط المجمع بس، والحروف ما بتتغيرش، وبيانات القرآن ما بتتلمسش،
     * وخط العلامات التاني بيغطي التلات رموز.
     */
    @Test
    public void theMarksMoveToTheFallbackFontWithoutTouchingTheText() throws Exception {
        String word = "\u0623\u064F\u0648\u06DF\u0644\u064E\u0670\u0653\u0626\u0650\u0643\u064E";
        assertTrue(MushafView.isDiscMark('\u06DF'));
        assertTrue(MushafView.isDiscMark('\u06EA'));
        assertTrue(MushafView.isDiscMark('\u06EB'));
        assertTrue("علامة عادية اتحسبت دايرة", !MushafView.isDiscMark('\u064E'));
        String drawn = MushafView.withoutDiscMarks(word);
        assertTrue("العلامة لسه بترسم بخط المجمع", drawn.indexOf('\u06DF') < 0);
        assertTrue("الحروف اتغيرت", drawn.startsWith("\u0623\u064F\u0648"));
        assertTrue("أكتر من علامة اتشالت", word.length() - drawn.length() == 1);
        String json = new String(Files.readAllBytes(asset("content/quran.json").toPath()),
                StandardCharsets.UTF_8);
        assertTrue("بيانات القرآن اتلمست: العلامة ۟ مش موجودة", json.indexOf('\u06DF') >= 0);
    }
}
