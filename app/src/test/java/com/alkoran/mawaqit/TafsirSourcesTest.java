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
            "التفسير",
            // مكان المفضلة اتضاف آخر الشبكة بقرار محمد: الـ١٥ القديمة ترتيبها مايتغيّرش
            "المفضلة"};

    /** أول كلام ابن كثير في آية الكرسي، منقول من نص المصدر نفسه (quran.com tafsir 14) زي ما التطبيق بيجيبه. */
    private static final String IBN_KATHIR_2_255 =
            "هذه آية الكرسي ولها شأن عظيم قد صح الحديث عن رسول الله صلى الله عليه وسلم "
                    + "بأنها أفضل آية في كتاب الله . قال الإمام أحمد : حدثنا عبد الرزاق حدثنا سفيان "
                    + "عن سعيد الجريري عن أبي السليل عن عبد الله بن رباح ، عن أبي هو ابن كعب "
                    + "أن النبي صلى الله عليه وسلم سأله :";

    /** أول كلام الطبري في آية الكرسي، منقول من نص المصدر نفسه (quran.com tafsir 15). */
    private static final String TABARI_2_255 =
            "القول في تأويل قوله تعالى : اللَّهُ لا إِلَهَ إِلا هُوَ الْحَيُّ الْقَيُّومُ\n\nقال أبو جعفر: قد دللنا فيما مضى على تأويل قوله: \" الله \" (17) .\n\n* * *\n\nوأما تأويل قوله: \" لا إله إلا هو \" فإن معناه: النهي عن أن يعبد شيء غير الله الحي القيوم الذي صفته ما وصف به نفسه تعالى ذكره في هذه الآية. يقول: \" الله \" الذي له عبادة الخلق=\" الحي القيوم \"، لا إله سواه، لا معبود سواه، يعني: ولا تعبدوا شيئا سوى الحي القيوم الذي لا يأخذه سِنة ولا نوم، (18) والذي صفته ما وصف في هذه الآية.\n\n* * *\n\nوهذه الآية إبانة من الله تعالى ذكره للمؤمنين به وبرسوله عما جاءت به أقوال المختلفين في البينات= (19) من بعد الرسل الذين أخبرنا تعالى ذكره أنه فضل بعضهم على بعض= واختلفوا فيه، فاقتتلوا فيه كفرا به من بعض، وإيمانا به من بعض. فالحمد لله الذي هدانا للتصديق به، ووفقنا للإقرار.\n\n* * *\n\nوأما قوله: \" الحي\" فإنه يعني: الذي له الحياة الدائمة، والبقاء الذي لا أول له بحد، ولا آخر له بأمد، (20) إذ كان كل ما سواه فإنه وإن كان حيا فلحياته أول محدود، وآخر ممدود، ينقطع بانقطاع أمدها، (21) وينقضي بانقضاء غايتها.\n\n* * *\n\nوبما قلنا في ذلك قال جماعة من أهل التأويل.\n\n* ذكر من قال ذلك:\n\n5763 - حدثت عن عمار بن الحسن، قال: حدثنا ابن أبي جعفر، عن أبيه، عن الربيع قوله: \" الحي\" حي لا يموت.";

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
        assertEquals("عدد الأيقونات المرسومة مش ١٧ (١٥ + التفسير + المفضلة)", 17,
                countMiniIcons(home));
        assertNull("فيه قسم مصادر زيادة في الرئيسية", findText(home, "مصادر التفسير"));
        assertNull("فيه مصدر تاني اتحط جانب الأيقونات", findText(home, "تفسير الطبري"));

        shot(a.getWindow().getDecorView(), "home-tafsir-icon.png");
        tall(home, "home-grid-full.png");
    }

    @Test
    public void theTafsirIconOpensTheSurahIndexWithSearch() throws Exception {
        MainActivity a = activity();
        View home = a.visiblePageForTests();
        View label = findText(home, "التفسير");
        assertNotNull("أيقونة التفسير مش موجودة", label);
        View cell = (View) label.getParent();
        cell.performClick();

        View page = a.visiblePageForTests();
        assertNotNull("خانة البحث مش موجودة", findByDescription(page, "بحث التفسير"));
        View index = findByDescription(page, "فهرس السور");
        assertNotNull("فهرس السور مش موجود", index);

        android.widget.ListView list = (android.widget.ListView) index;
        assertEquals("عدد السور في الفهرس", 114, list.getAdapter().getCount());
        assertEquals("السورة الأولى مش الفاتحة", "سورة الفاتحة",
                list.getAdapter().getView(0, null, list).getContentDescription());
        View baqara = list.getAdapter().getView(1, null, list);
        assertEquals("السورة التانية مش البقرة", "سورة البقرة", baqara.getContentDescription());
        assertNotNull("عدد آيات السورة مش مكتوب", findText(baqara, "٢٨٦ آية"));
        assertNotNull("السورة مكية/مدنية مش مكتوبة", findText(baqara, "مدنية"));

        shot(page, "tafsir-index.png");
    }

    @Test
    public void aSurahOpensAsItsOwnViewWithItsAyahs() throws Exception {
        MainActivity a = activity();
        a.showPageForTests(25);
        TafsirScreen.showSurahForTests(a, 2);

        View page = a.visiblePageForTests();
        assertNotNull("عنوان السورة مش مكتوب", findText(page, "سورة البقرة"));
        View ayahs = findByDescription(page, "آيات السورة");
        assertNotNull("قائمة الآيات مش موجودة", ayahs);
        android.widget.ListView list = (android.widget.ListView) ayahs;
        assertEquals("عدد آيات البقرة", 286, list.getAdapter().getCount());
        assertEquals("ترقيم الآيات غلط", "آية ٢٥٥",
                list.getAdapter().getView(254, null, list).getContentDescription());

        shot(page, "tafsir-surah.png");
    }

    @Test
    public void theAyahScreenShowsTheWholeTafsirWithItsRealSource() throws Exception {
        Context c = ctx();
        TafsirText.save(c, TafsirSources.IBN_KATHIR, 2, 255, IBN_KATHIR_2_255);
        TafsirCard.setDefaultSourceForTests(TafsirSources.IBN_KATHIR);

        MainActivity a = activity();
        a.showPageForTests(25);
        TafsirScreen.showAyahForTests(a, 2, 255);
        View page = a.visiblePageForTests();

        assertNotNull("عنوان الآية مش مكتوب", findText(page, "سورة البقرة — الآية ٢٥٥"));
        assertNotNull("نص الآية مش موجود", findByDescription(page, "نص الآية"));

        TextView body = (TextView) findByDescription(page, "نص التفسير");
        assertNotNull("كارت التفسير مش موجود", body);
        String shown = body.getText().toString();
        String tail = IBN_KATHIR_2_255.substring(IBN_KATHIR_2_255.length() - 40).trim();
        assertTrue("النص مقطوع: " + shown.length() + " من " + IBN_KATHIR_2_255.length(),
                shown.length() >= IBN_KATHIR_2_255.length());
        assertTrue("آخر النص مش ظاهر", shown.trim().endsWith(tail));
        assertNotNull("اسم المفسّر مش مكتوب", findText(page, "تفسير ابن كثير"));
        assertNotNull("اسم الموقع مش مكتوب", findText(page, "المصدر: Quran.com"));
        assertNotNull("لينك المصدر مش مكتوب",
                findText(page, "quran.com/2/255/tafsirs/ar-tafsir-ibn-kathir"));
        assertNotNull("زرار المصدر مش موجود", findByDescription(page, "اقرأ في المصدر — Quran.com"));
        assertNotNull("زرار الآية اللي قبلها مش موجود", findByDescription(page, "الآية اللي قبلها"));
        assertNotNull("زرار الآية اللي بعدها مش موجود", findByDescription(page, "الآية اللي بعدها"));

        // صورة للعرض: آية قصيرة بتفسير كامل ينتهي بجملة تامة، مش عيّنة مقطوعة
        TafsirText.save(c, TafsirSources.IBN_KATHIR, 101, 1,
                "مكية\n\nالقارعة من أسماء القيامة كالحاقة والطامة والصاخة والغاشية وغير ذلك.");
        TafsirScreen.showAyahForTests(a, 101, 1);
        tall(a.visiblePageForTests(), "tafsir-ayah.png");
    }

    @Test
    public void theSearchUnderstandsANumberASurahNameAndWords() {
        MainActivity a = activity();

        assertEquals("٢:٢٥٥ مش مفهومة", 2, TafsirScreen.parseRef(a, "٢:٢٥٥")[0]);
        assertEquals("٢:٢٥٥ — الآية", 255, TafsirScreen.parseRef(a, "٢:٢٥٥")[1]);
        assertEquals("2:255 مش مفهومة", 255, TafsirScreen.parseRef(a, "2:255")[1]);
        assertEquals("«البقرة ٢٥٥» مش مفهومة", 2, TafsirScreen.parseRef(a, "البقرة ٢٥٥")[0]);
        assertEquals("«البقرة ٢٥٥» — الآية", 255, TafsirScreen.parseRef(a, "البقرة ٢٥٥")[1]);
        assertEquals("رقم السورة لوحده", 0, TafsirScreen.parseRef(a, "٢")[1]);
        assertEquals("اسم السورة لوحده", 36, TafsirScreen.parseRef(a, "يس")[0]);
        assertEquals("«سورة الكهف»", 18, TafsirScreen.parseRef(a, "سورة الكهف")[0]);
        assertNull("آية مش موجودة المفروض تترفض", TafsirScreen.parseRef(a, "2:999"));
        assertNull("كلام عادي مش رقم", TafsirScreen.parseRef(a, "الرحمن الرحيم"));
    }

    @Test
    public void theSearchFindsAnAyahByItsWordsAndByItsNumber() {
        MainActivity a = activity();

        java.util.List<TafsirScreen.Hit> byWords =
                TafsirScreen.search(a, "الرحمن الرحيم");
        assertTrue("البحث بكلمات الآية مش لاقي حاجة", byWords.size() > 0);
        boolean first = byWords.get(0).surah == 1 && byWords.get(0).ayah == 1;
        boolean third = false;
        for (TafsirScreen.Hit h : byWords) {
            if (h.surah == 1 && h.ayah == 3) third = true;
        }
        assertTrue("الفاتحة ١ أو ٣ مش في النتايج", first || third);

        java.util.List<TafsirScreen.Hit> byNumber = TafsirScreen.search(a, "٢:٢٥٥");
        assertTrue("البحث بالرقم مش راجع نتيجة", byNumber.size() > 0);
        assertEquals("البحث بالرقم مش بيروح للآية نفسها", 2, byNumber.get(0).surah);
        assertEquals("البحث بالرقم مش بيروح للآية نفسها", 255, byNumber.get(0).ayah);

        assertTrue("فهرس البحث مش مبني على المصحف كله", TafsirScreen.Index.texts(a).length > 6000);
    }

    @Test
    public void theBasmalaIsNotPartOfTheFirstAyahAndTawbaHasNone() {
        MainActivity a = activity();

        // ملف التنزيل نفسه بيحط البسملة جوه نص أول آية في كل السور ما عدا الفاتحة والتوبة
        assertTrue("نص 2:1 في الملف مش فيه بسملة",
                QuranReader.ayahText(a, "2:1").startsWith("بِسْمِ"));
        assertFalse("التوبة فيها بسملة في الملف؟",
                QuranReader.ayahText(a, "9:1").contains("بِسْمِ"));

        // العرض بيشيلها من الآية ١ ويسيبها في الفاتحة
        assertEquals("البسملة لسه جوه 2:1", "الٓمٓ",
                TafsirScreen.withoutBasmala(QuranReader.ayahText(a, "2:1"), 2, 1));
        assertEquals("الفاتحة ١ اتغيرت", QuranReader.ayahText(a, "1:1"),
                TafsirScreen.withoutBasmala(QuranReader.ayahText(a, "1:1"), 1, 1));
        assertEquals("التوبة ١ اتغيرت", QuranReader.ayahText(a, "9:1"),
                TafsirScreen.withoutBasmala(QuranReader.ayahText(a, "9:1"), 9, 1));
        assertEquals("آية ٣٠ في النمل فيها بسملة حقيقية اتشالت",
                QuranReader.ayahText(a, "27:30"),
                TafsirScreen.withoutBasmala(QuranReader.ayahText(a, "27:30"), 27, 30));

        // سطر البسملة المستقل: الفاتحة مالهاش سطر زيادة (بسملتها هي الآية ١)، والتوبة مالهاش أصلًا
        assertTrue("الفاتحة أخدت سطر بسملة زيادة", TafsirScreen.basmalaLine(a, 1).isEmpty());
        assertTrue("التوبة أخدت بسملة", TafsirScreen.basmalaLine(a, 9).isEmpty());
        assertFalse("البقرة مفيهاش بسملة", TafsirScreen.basmalaLine(a, 2).isEmpty());
    }

    @Test
    public void theSurahViewShowsTheBasmalaOnItsOwnLine() throws Exception {
        MainActivity a = activity();
        a.showPageForTests(25);
        TafsirScreen.showSurahForTests(a, 2);
        View page = a.visiblePageForTests();

        assertNotNull("سطر البسملة مش موجود", findByDescription(page, "البسملة"));
        android.widget.ListView list =
                (android.widget.ListView) findByDescription(page, "آيات السورة");
        View first = list.getAdapter().getView(0, null, list);
        assertNotNull("الآية ١ مش موجودة", findText(first, "الٓمٓ"));
        assertNull("سطر الآية ١ فيه بسملة", findText(first, "بِسْمِ"));

        shot(page, "tafsir-surah-basmala.png");
    }

    @Test
    public void movingBetweenAyahsCrossesSurahBoundaries() {
        MainActivity a = activity();

        assertNull("مفيش آية قبل أول المصحف", TafsirScreen.step(a, 1, 1, -1));
        int[] before = TafsirScreen.step(a, 2, 1, -1);
        assertEquals("اللي قبل البقرة ١ مش الفاتحة ٧", 1, before[0]);
        assertEquals("اللي قبل البقرة ١ مش الفاتحة ٧", 7, before[1]);

        int[] after = TafsirScreen.step(a, 1, 7, 1);
        assertEquals("اللي بعد الفاتحة ٧ مش البقرة ١", 2, after[0]);
        assertEquals("اللي بعد الفاتحة ٧ مش البقرة ١", 1, after[1]);

        assertNull("مفيش آية بعد آخر المصحف", TafsirScreen.step(a, 114, 6, 1));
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

        // النص بيوصل لآخره: آخر حروف الظاهرة هي آخر حروف النص، ومفيش أي علامة قطع
        String tail = TABARI_2_255.substring(TABARI_2_255.length() - 40).trim();
        assertTrue("آخر النص مش ظاهر كامل", shown.trim().endsWith(tail));
        assertFalse("النص فيه علامة قطع", shown.contains("…"));

        // صورة بكامل طول الشيت: من الآية لحد آخر سطر في التفسير وسطر المصدر والأزرار
        tall(sheet, "quran-ayah-tafsir.png");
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
