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

    /** لون الخلفية الفعلي ورا النص: من أقرب أب له خلفية معروفة. صفر = مش معروف. */
    private static int bgOf(View v) {
        View cur = v;
        while (cur != null) {
            android.graphics.drawable.Drawable d = cur.getBackground();
            if (d instanceof android.graphics.drawable.GradientDrawable) {
                android.graphics.drawable.GradientDrawable g =
                        (android.graphics.drawable.GradientDrawable) d;
                int[] cs = g.getColors();
                if (cs != null && cs.length > 1) return 0;
                return g.getColor() != null ? g.getColor().getDefaultColor() : 0;
            }
            if (d instanceof android.graphics.drawable.ColorDrawable) {
                return ((android.graphics.drawable.ColorDrawable) d).getColor();
            }
            if (d != null) return 0;
            android.view.ViewParent p = cur.getParent();
            cur = p instanceof View ? (View) p : null;
        }
        return Ui.BG;
    }

    /**
     * وقت مكتوب بصيغة ٢٤ ساعة: ساعة أكبر من ١٢ أو «٠٠» أو صفر بادئ، ومن غير «ص»/«م» بعده.
     * المدد (زي العد التنازلي) مش وقت، فمش بتتحسب هنا.
     */
    static boolean isTwentyFourHour(String text) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(^|[^٠-٩])([٠-٩]{1,2}):([٠-٥][٠-٩])(?!\\s*[صم])")
                .matcher(text);
        while (m.find()) {
            String hh = m.group(2);
            int h = 0;
            for (int i = 0; i < hh.length(); i++) h = h * 10 + (hh.charAt(i) - '٠');
            if (h > 12 || h == 0 || (hh.length() == 2 && hh.charAt(0) == '٠')) return true;
        }
        return false;
    }

    private static void collect(View v, java.util.List<View> out) {
        out.add(v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test
    public void sectionsInLightAndDark() throws Exception {
        int[][] pages = {{0, 0}, {1, 0}, {12, 0}, {7, 0}, {20, 0}, {3, 0}, {4, 0}, {5, 0}, {6, 0},
                {9, 0}, {13, 0}, {14, 0}, {17, 0}, {18, 0}, {23, 0}};
        String[] names = {"home", "mawaqit", "fiqh", "zakat", "asma", "adhkar", "quran", "tasbih",
                "settings", "dua", "hadiths", "salawat", "stories", "mosques", "wird"};
        for (boolean dark : new boolean[]{false, true}) {
            Ui.setMode(RuntimeEnvironment.getApplication(),
                    dark ? Ui.MODE_DARK : Ui.MODE_LIGHT);
            MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
            for (int i = 0; i < pages.length; i++) {
                a.showPageForTests(pages[i][0]);
                // نص لونه زي لون الخلفية = نص مش باين؛ البناء بيفشل بدل ما الصورة تعدي
                java.util.List<View> all = new java.util.ArrayList<>();
                // الصفحة المعروضة بس: الصفحات التانية لسه موجودة في الشجرة ومداري عليها
                collect(a.visiblePageForTests(), all);
                assertTrue("الحارس ما لقاش عناصر في " + names[i], all.size() > 5);
                for (View v : all) {
                    if (!(v instanceof android.widget.TextView)) continue;
                    android.widget.TextView t = (android.widget.TextView) v;
                    if (t.getText() == null || t.getText().length() == 0) continue;
                    if (t.getVisibility() != View.VISIBLE || t.getAlpha() < 0.1f) continue;
                    assertTrue("وقت بصيغة ٢٤ ساعة في " + names[i] + ": " + t.getText(),
                            !isTwentyFourHour(t.getText().toString()));
                    int col = t.getCurrentTextColor();
                    int bg = bgOf(t);
                    if (bg == 0) continue; // خلفية متدرّجة أو مش معروفة: الحارس ما يحكمش
                    assertTrue("نص بلون خلفيته في " + names[i] + ": " + t.getText(),
                            col != bg);
                }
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
        // الصور لازم تختلف فعلًا، وإلا يبقى الثيم ما اتغيّرش والصور بتكدب
        File dir = new File("build/screenshots");
        for (String n : names) {
            byte[] l = java.nio.file.Files.readAllBytes(new File(dir, n + "-light.png").toPath());
            byte[] d = java.nio.file.Files.readAllBytes(new File(dir, n + "-dark.png").toPath());
            assertTrue("صور " + n + " الفاتح والغامق متطابقة — الثيم ما اتطبّقش",
                    !java.util.Arrays.equals(l, d));
        }
        Ui.setMode(RuntimeEnvironment.getApplication(), Ui.MODE_DARK);
    }
}
