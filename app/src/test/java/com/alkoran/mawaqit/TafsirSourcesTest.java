package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * مصادر التفسير: كل مصدر بلينك تحقق، أيقونة واحدة بس في الرئيسية، والتفسير بيظهر
 * مع الآية جوه القرآن باسم مفسّره ومصدره.
 *
 * النص في الاختبارات جاي من بديل محلي مش من الشبكة، عشان الاختبار ما يعتمدش على النت؛
 * لكن العرض والترتيب والصور بتترسم بفيوهات التطبيق نفسها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TafsirSourcesTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private static final String[] GRID = {"السبحة", "أسماء الله", "الأدعية", "وردك اليومي",
            "الخلفيات", "الزكاة", "الفقه", "الأحاديث", "قصص الأنبياء", "المتون",
            "تقويم الصلاة", "أدعية قرآنية", "الصلاة على النبي", "من نحن", "التفاعل",
            "التفسير"};

    /** أول كلام ابن كثير في آية الكرسي، منقول من نص المصدر نفسه (quran.com tafsir 14) زي ما التطبيق بيجيبه. */
    private static final String IBN_KATHIR_2_255 =
            "هذه آية الكرسي ولها شأن عظيم قد صح الحديث عن رسول الله صلى الله عليه وسلم "
                    + "بأنها أفضل آية في كتاب الله . قال الإمام أحمد : حدثنا عبد الرزاق حدثنا سفيان "
                    + "عن سعيد الجريري عن أبي السليل عن عبد الله بن رباح ، عن أبي هو ابن كعب "
                    + "أن النبي صلى الله عليه وسلم سأله :";

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @After
    public void resetLoader() {
        TafsirText.clearLoaderForTests();
    }

    // ------------------------------------------------------------ المصادر

    @Test
    public void everySourceHasItsOwnVerifiedLinkAndItsOwnTextEndpoint() {
        assertEquals("عدد المصادر اتغير", 5, TafsirSources.ALL.length);
        List<String> seen = new ArrayList<>();
        for (TafsirSources.Source s : TafsirSources.ALL) {
            assertTrue("لينك المصدر مش https: " + s.site, s.site.startsWith("https://"));
            assertEquals("رابط جامعة الملك سعود مش بالنمط الثابت: " + s.key,
                    "https://quran.ksu.edu.sa/tafseer/" + s.ksu + "/sura2-aya255.html",
                    s.ksuUrl(2, 255));
            assertTrue("نقطة النص مش https: " + s.key, s.apiUrl(2, 255).startsWith("https://"));
            assertFalse("مصدر مكرر: " + s.key, seen.contains(s.apiUrl(2, 255)));
            seen.add(s.apiUrl(2, 255));
        }

        // الميسر والسعدي والوسيط عليهم حقوق ناشر: مش من ضمن النصوص اللي جوه التطبيق
        for (TafsirSources.Source s : TafsirSources.ALL) {
            assertFalse("مصدر محمي اتحط كنص: " + s.name, s.name.contains("الميسر"));
            assertFalse("مصدر محمي اتحط كنص: " + s.name, s.name.contains("السعدي"));
            assertFalse("مصدر محمي اتحط كنص: " + s.name, s.name.contains("الوسيط"));
        }
        assertTrue("لينك الميسر لازم يفتح بره التطبيق",
                TafsirSources.muyassarUrl(2, 255).startsWith("https://tafsir.app/muyassar/"));
    }

    // ------------------------------------------------------------ الرئيسية

    @Test
    public void theHomeGridKeepsTheFifteenOldIconsAndAddsOneTafsirIcon() throws Exception {
        MainActivity a = activity();
        View home = a.visiblePageForTests();

        assertEquals("ترتيب أو عدد أيقونات الرئيسية اتغير", String.join("|", GRID),
                String.join("|", gridLabels(home)));
        assertEquals("عدد الأيقونات المرسومة مش ١٦", 16, countMiniIcons(home));
        assertNull("فيه قسم مصادر زيادة في الرئيسية", findText(home, "مصادر التفسير"));
        assertNull("فيه مصدر تاني اتحط جانب الأيقونات", findText(home, "تفسير الطبري"));

        shot(a.getWindow().getDecorView(), "home-tafsir-icon.png");
        tall(home, "home-grid-full.png");
    }

    @Test
    public void theTafsirIconOpensTheTafsirScreen() {
        MainActivity a = activity();
        View home = a.visiblePageForTests();
        View label = findText(home, "التفسير");
        assertNotNull("أيقونة التفسير مش موجودة", label);
        View cell = (View) label.getParent();
        cell.performClick();

        View page = a.visiblePageForTests();
        assertNotNull("شاشة التفسير مش ظاهرة", findText(page, "تفسير الآية — تفسير ابن كثير"));
        assertNotNull("الآية المختارة مش مكتوبة", findText(page, "الآية اللي عليها العلامة"));
        assertNotNull("زرار المصدر مش موجود", findText(page, "اقرأ في المصدر"));
    }

    // ------------------------------------------------------------ التفسير جوه القرآن

    @Test
    public void theAyahSheetShowsTheTafsirWithItsInterpreterAndSource() throws Exception {
        Context c = ctx();
        TafsirText.save(c, TafsirSources.IBN_KATHIR, 2, 255, IBN_KATHIR_2_255);

        MainActivity a = activity();
        MushafScreen.openAyahForTests(a, "2:255", 42, () -> { });
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("شيت الآية مش ظاهر", dialog);
        View sheet = dialog.getWindow().getDecorView();

        assertNotNull("نص التفسير مش ظاهر مع الآية", findText(sheet, "هذه آية الكرسي"));
        assertNotNull("اسم المفسّر مش مكتوب",
                findText(sheet, "المصدر: الحافظ ابن كثير"));
        assertNotNull("رابط المصدر مش مكتوب", findText(sheet, "tafsir.app"));
        assertNotNull("زرار الاستماع مش موجود", findText(sheet, "تشغيل"));

        // الترتيب مهم: الأول نرسم ونقيس، وبعدين نتأكد إن نص الزرار طالع فعلًا مش متقصّص
        tall(sheet, "quran-ayah-tafsir.png");

        View openChip = findByDescription(sheet, "اقرأ في المصدر");
        assertNotNull("زرار المصدر مش موجود", openChip);
        TextView chipLabel = (TextView) findText(openChip, "اقرأ في المصدر");
        assertNotNull("نص زرار المصدر فاضي", chipLabel);
        assertTrue("زرار المصدر متقصّص ومش باين فيه نص: " + chipLabel.getHeight() + "px",
                chipLabel.getHeight() >= Ui.dp(ctx(), 14));
    }

    @Test
    public void withNoNetworkAndNoCacheTheCardSaysSoInsteadOfInventingText() throws Exception {
        Context c = ctx();
        TafsirText.cacheFile(c, TafsirSources.IBN_KATHIR, 3, 7).delete();
        TafsirText.setLoaderForTests((s, surah, ayah) -> {
            throw new java.io.IOException("no network");
        });

        MainActivity a = activity();
        MushafScreen.openAyahForTests(a, "3:7", 50, () -> { });
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(dialog);
        View sheet = dialog.getWindow().getDecorView();

        assertNotNull("مفيش سطر تحميل", findText(sheet, "بيتحمّل التفسير"));
        for (int i = 0; i < 60 && findText(sheet, "مفيش نت") == null; i++) {
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            try {
                Thread.sleep(50);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
        assertNotNull("رسالة قطع النت مش ظاهرة", findText(sheet, "مفيش نت"));
    }

    // ------------------------------------------------------------ النص والحفظ

    @Test
    public void theFetchedTextIsCleanedAndKeptOnTheDeviceForOfflineUse() throws Exception {
        Context c = ctx();
        TafsirText.setLoaderForTests((s, surah, ayah) ->
                "<p>قوله تعالى: <span class=\"blue\">الله لا إله إلا هو</span></p>"
                        + "<p>الحي القيوم &amp; لا تأخذه سنة</p>");

        String text = TafsirText.load(c, TafsirSources.TABARI, 2, 200);
        assertTrue("النص مش موجود", text.contains("الله لا إله إلا هو"));
        assertFalse("وسوم HTML فضلت في النص", text.contains("<"));
        assertTrue("الفقرة اتلخبطت", text.contains("\n"));
        assertTrue("الكيان HTML ما اتحلّش", text.contains("&"));

        // بعد الحفظ، القراءة بتحصل من الجهاز من غير شبكة خالص
        TafsirText.setLoaderForTests((s, surah, ayah) -> {
            throw new java.io.IOException("no network");
        });
        assertEquals("النص المحفوظ ما اتقرأش", text, TafsirText.load(c, TafsirSources.TABARI, 2, 200));
    }

    // ------------------------------------------------------------------ helpers

    private static List<String> gridLabels(View v) {
        List<TextView> all = new ArrayList<>();
        collect(v, all);
        List<String> out = new ArrayList<>();
        for (TextView t : all) {
            String s = t.getText() == null ? "" : t.getText().toString();
            for (String g : GRID) {
                if (s.equals(g)) {
                    out.add(s);
                    break;
                }
            }
        }
        return out;
    }

    private static int countMiniIcons(View v) {
        int n = 0;
        if (v instanceof MiniIcon) n++;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += countMiniIcons(g.getChildAt(i));
        }
        return n;
    }

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }


    private static View findByDescription(View v, String description) {
        if (description.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findByDescription(g.getChildAt(i), description);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static View findText(View v, String needle) {
        List<TextView> all = new ArrayList<>();
        collect(v, all);
        for (TextView t : all) {
            CharSequence cs = t.getText();
            if (cs != null && cs.toString().contains(needle)) return t;
        }
        return null;
    }


    /** صورة بكامل طول المحتوى، عشان الأيقونات اللي تحت الشاشة تبان برضه. */
    private void tall(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(v.getMeasuredHeight(), H);
        v.layout(0, 0, W, h);
        Bitmap bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888);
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

    private void shot(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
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
