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
import android.widget.ScrollView;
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

    /** أول كلام الطبري في آية الكرسي، منقول من نص المصدر نفسه (quran.com tafsir 15). */
    private static final String TABARI_2_255 =
            "القول في تأويل قوله تعالى : اللَّهُ لا إِلَهَ إِلا هُوَ الْحَيُّ الْقَيُّومُ\n\nقال أبو جعفر: قد دللنا فيما مضى على تأويل قوله: \" الله \" (17) .\n\n* * *\n\nوأما تأويل قوله: \" لا إله إلا هو \" فإن معناه: النهي عن أن يعبد شيء غير الله الحي القيوم الذي صفته ما وصف به نفسه تعالى ذكره في هذه الآية. يقول: \" الله \" الذي له عبادة الخلق=\" الحي القيوم \"، لا إله سواه، لا معبود سواه، يعني: ولا تعبدوا شيئا سوى الحي القيوم الذي لا يأخذه سِنة ولا نوم، (18) والذي صفته ما وصف في هذه الآية.\n\n* * *\n\nوهذه الآية إبانة من الله تعالى ذكره للمؤمنين به وبرسوله عما جاءت به أقوال المختلفين في البينات= (19) من بعد الرسل الذين أخبرنا تعالى ذكره أنه فضل بعضهم على بعض= واختلفوا فيه، فاقتتلوا فيه كفرا به من بعض، وإيمانا به من بعض. فالحمد لله الذي هدانا للتصديق به، ووفقنا للإقرار.\n\n* * *\n\nوأما قوله: \" الحي\" فإنه يعني: الذي له الحياة الدائمة، والبقاء الذي لا أول له بحد، ولا آخر له بأمد، (20) إذ كان كل ما سواه فإنه وإن كان حيا فلحياته أول محدود، وآخر ممدود، ينقطع بانقطاع أمدها، (21) وينقضي بانقضاء غايتها.\n\n* * *\n\nوبما قلنا في ذلك قال جماعة من أهل التأويل.\n\n* ذكر من قال ذلك:\n\n5763 - حدثت عن عمار بن الحسن، قال: حدثنا ابن أبي ج";

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @After
    public void resetLoader() {
        TafsirText.clearLoaderForTests();
        TafsirCard.setDefaultSourceForTests(null);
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
    public void theAyahSheetShowsTheWholeTafsirWithTheSiteTheTextCameFrom() throws Exception {
        Context c = ctx();
        TafsirText.save(c, TafsirSources.TABARI, 2, 255, TABARI_2_255);
        TafsirCard.setDefaultSourceForTests(TafsirSources.TABARI);

        MainActivity a = activity();
        MushafScreen.openAyahForTests(a, "2:255", 42, () -> { });
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("شيت الآية مش ظاهر", dialog);
        View sheet = dialog.getWindow().getDecorView();

        TextView body = (TextView) findByDescription(sheet, "نص التفسير");
        assertNotNull("كارت التفسير مش موجود", body);
        String shown = body.getText().toString();
        assertTrue("النص مقطوع: " + shown.length() + " حرف من " + TABARI_2_255.length(),
                shown.length() >= TABARI_2_255.length());
        assertFalse("فيه علامة قطع في النص", shown.contains("باقي التفسير"));

        assertNotNull("اسم المفسّر مش مكتوب", findText(sheet, "تفسير الطبري"));
        assertNotNull("اسم الموقع اللي النص جاي منه مش مكتوب", findText(sheet, "المصدر: Quran.com"));
        assertNotNull("لينك المصدر الحقيقي مش مكتوب",
                findText(sheet, "quran.com/2/255/tafsirs/ar-tafsir-al-tabari"));
        assertNotNull("زرار المصدر مش موجود", findByDescription(sheet, "اقرأ في المصدر — Quran.com"));
        assertNotNull("زرار نسخة جامعة الملك سعود مش موجود",
                findByDescription(sheet, "نسخة جامعة الملك سعود"));
        assertNotNull("زرار الاستماع مش موجود", findText(sheet, "تشغيل"));

        layoutAt(sheet, H);
        View svView = findByDescription(sheet, "شيت الآية المتحرك");
        assertNotNull("الشيت مش جواه سكرول", svView);
        ScrollView sv = (ScrollView) svView;
        assertTrue("الشيت مش بيتحرك والكلام بيتقطع: ارتفاع المحتوى "
                        + sv.getChildAt(0).getHeight() + " والظاهر " + sv.getHeight(),
                sv.canScrollVertically(1));
        shot(sheet, "quran-ayah-tafsir.png");

        sv.fullScroll(View.FOCUS_DOWN);
        layoutAt(sheet, H);
        shot(sheet, "quran-ayah-tafsir-end.png");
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



    private static void layoutAt(View v, int height) {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, height);
    }

    private static ScrollView findScrollView(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView found = findScrollView(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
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
