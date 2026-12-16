package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * فحص مطابقة كامل للمصحف، مبرمج مش بالعين: كل سورة (١–١١٤) وكل جزء (١–٣٠)،
 * الكلمات اللي التطبيق بيرسمها في النطاق (بنفس دالة القص ReaderClip) بتتقارن
 * بالتسلسل المرجعي كلمة بكلمة، ومعاها البسملة وأرقام الصفحات.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ReaderFullAuditTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private static int[] parse(String ayah) {
        String[] p = ayah.split(":");
        return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])};
    }

    /** كل كلمات الصفحة اللي بتترسم في النطاق، بالترتيب. */
    private static List<String> drawn(Mushaf.Page page, ReaderClip clip) {
        List<String> out = new ArrayList<>();
        for (Mushaf.Line ln : page.lines) {
            for (Mushaf.Word w : clip.keptWords(ln)) out.add(w.text);
        }
        return out;
    }

    /** المرجع: كل كلمات الصفحة اللي آياتها جوه النطاق، بالترتيب، من نفس بيانات المصحف. */
    private static List<String> reference(Mushaf.Page page, ReaderClip clip) {
        List<String> out = new ArrayList<>();
        for (Mushaf.Line ln : page.lines) {
            for (Mushaf.Word w : ln.words) {
                if (clip.inScope(w.ayah)) out.add(w.text);
            }
        }
        return out;
    }

    private static int firstDiff(List<String> a, List<String> b) {
        int n = Math.min(a.size(), b.size());
        for (int i = 0; i < n; i++) {
            if (!a.get(i).equals(b.get(i))) return i;
        }
        return a.size() == b.size() ? -1 : n;
    }

    private static String describe(int i, List<String> a, List<String> b) {
        String x = i < a.size() ? a.get(i) : "∅";
        String y = i < b.size() ? b.get(i) : "∅";
        return "موضع " + i + ": مرسوم «" + x + "» / مرجع «" + y + "»"
                + " (مرسوم " + a.size() + " كلمة، مرجع " + b.size() + ")";
    }

    /** ١) كل سورة: المرسوم = المرجع، صفر فرق. */
    @Test
    public void everySurahDrawsExactlyItsOwnWords() {
        int passed = 0;
        List<String> problems = new ArrayList<>();
        for (int s = 1; s <= 114; s++) {
            int count = Mushaf.ayahCount(ctx(), s);
            int first = Mushaf.pageOfSurah(ctx(), s);
            int last = s < 114 ? Math.max(first, Mushaf.pageOfSurah(ctx(), s + 1) - 1) : Mushaf.PAGES;
            ReaderClip clip = ReaderClip.of(s, 1, s, count);
            List<String> a = new ArrayList<>(), b = new ArrayList<>();
            for (int p = first; p <= last; p++) {
                a.addAll(drawn(Mushaf.page(ctx(), p), clip));
                b.addAll(reference(Mushaf.page(ctx(), p), clip));
            }
            int diff = firstDiff(a, b);
            if (diff < 0) {
                passed++;
            } else {
                problems.add("سورة " + s + " — " + describe(diff, a, b));
            }
        }
        System.out.println("AUDIT سور عدّت: " + passed + "/114، فروق: " + problems.size());
        assertTrue("فروق في السور:\n" + String.join("\n", problems), problems.isEmpty());
    }

    /** ٢) كل جزء: المرسوم = المرجع، صفر فرق (والجزء بيعدي سور). */
    @Test
    public void everyJuzDrawsExactlyItsOwnWords() {
        int passed = 0;
        List<String> problems = new ArrayList<>();
        for (int j = 1; j <= 30; j++) {
            int[] start = Mushaf.juzStart(ctx(), j);
            int[] end = Mushaf.juzEnd(ctx(), j);
            assertNotNull("الجزء " + j + " ملوش حدود", start);
            assertNotNull("الجزء " + j + " ملوش نهاية", end);
            int first = Mushaf.pageOfAyah(ctx(), start[0], start[1]);
            int last = Mushaf.pageOfAyah(ctx(), end[0], end[1]);
            assertTrue("الجزء " + j + " صفحة بداية مش معروفة", first > 0);
            assertTrue("الجزء " + j + " صفحة نهاية مش معروفة", last >= first);
            ReaderClip clip = ReaderClip.of(start[0], start[1], end[0], end[1]);
            List<String> a = new ArrayList<>(), b = new ArrayList<>();
            for (int p = first; p <= last; p++) {
                a.addAll(drawn(Mushaf.page(ctx(), p), clip));
                b.addAll(reference(Mushaf.page(ctx(), p), clip));
            }
            int diff = firstDiff(a, b);
            if (diff < 0) {
                passed++;
            } else {
                problems.add("جزء " + j + " — " + describe(diff, a, b));
            }
        }
        System.out.println("AUDIT أجزاء عدّت: " + passed + "/30، فروق: " + problems.size());
        assertTrue("فروق في الأجزاء:\n" + String.join("\n", problems), problems.isEmpty());
    }

    /** ٣) البسملة: مرة واحدة في أول السورة، ولا حاجة في التوبة، ومش في نص السورة. */
    @Test
    public void bismillahAppearsOnceAtTheStartOfEachSurah() {
        List<String> problems = new ArrayList<>();
        int passed = 0;
        for (int s = 1; s <= 114; s++) {
            int count = Mushaf.ayahCount(ctx(), s);
            int first = Mushaf.pageOfSurah(ctx(), s);
            int last = s < 114 ? Math.max(first, Mushaf.pageOfSurah(ctx(), s + 1) - 1) : Mushaf.PAGES;
            ReaderClip clip = ReaderClip.of(s, 1, s, count);
            int kept = 0, stray = 0;
            for (int p = first; p <= last; p++) {
                Mushaf.Page page = Mushaf.page(ctx(), p);
                for (int i = 0; i < page.lines.size(); i++) {
                    Mushaf.Line ln = page.lines.get(i);
                    if (ln.bismillah == null) continue;
                    boolean show = clip.keepHead() && clip.headHasContent(page, i);
                    if (!show) continue;
                    if (p == first) kept++;
                    else stray++;
                }
            }
            // سورة الفاتحة: البسملة جزء من نص الآية الأولى في البيانات، والتوبة مالهاش بسملة
            int want = (s == 1 || s == 9) ? 0 : 1;
            if (kept == want && stray == 0) {
                passed++;
            } else {
                problems.add("سورة " + s + ": بسملة ظاهرة " + kept + " (المتوقع " + want
                        + ")، وفي نص السورة " + stray);
            }
        }
        System.out.println("AUDIT بسملة عدّت: " + passed + "/114، مشاكل: " + problems.size());
        assertTrue("مشاكل البسملة:\n" + String.join("\n", problems), problems.isEmpty());
    }

    /** ٤) أرقام الصفحات: ١..٦٠٤ بالترتيب، مفيش تكرار ولا تخطي. */
    @Test
    public void pageNumbersAreSequentialAndComplete() {
        for (int n = 1; n <= Mushaf.PAGES; n++) {
            assertEquals("رقم الصفحة مش مطابق", n, Mushaf.page(ctx(), n).number);
        }
        assertEquals("عدد صفحات المصحف", 604, Mushaf.PAGES);
    }

    /** ٥) نص المصحف اللي بيرسمه التطبيق مقابل quran.json (تقرير، مش تصليح). */
    @Test
    public void mushafWordsMatchTheQuranFile() throws Exception {
        JSONArray surahs = new JSONObject(ContentUi.read(ctx(), "content/quran.json"))
                .getJSONArray("surahs");
        int matched = 0, different = 0;
        List<String> first = new ArrayList<>();
        for (int s = 1; s <= 114; s++) {
            JSONArray ayahs = surahs.getJSONObject(s - 1).getJSONArray("ayahs");
            List<String> ref = new ArrayList<>();
            for (int a = 0; a < ayahs.length(); a++) {
                for (String w : ayahs.getJSONObject(a).getString("text").trim().split("\\s+")) {
                    if (!w.isEmpty()) ref.add(w);
                }
            }
            int firstPage = Mushaf.pageOfSurah(ctx(), s);
            int lastPage = s < 114
                    ? Math.max(firstPage, Mushaf.pageOfSurah(ctx(), s + 1) - 1) : Mushaf.PAGES;
            ReaderClip clip = ReaderClip.of(s, 1, s, Mushaf.ayahCount(ctx(), s));
            List<String> drawn = new ArrayList<>();
            for (int p = firstPage; p <= lastPage; p++) drawn.addAll(drawn(Mushaf.page(ctx(), p), clip));
            int diff = firstDiff(drawn, ref);
            if (diff < 0) {
                matched++;
            } else {
                different++;
                if (first.size() < 15) first.add("سورة " + s + " — " + describe(diff, drawn, ref));
            }
        }
        System.out.println("AUDIT نص المصحف مقابل quran.json: مطابق " + matched
                + "/114، مختلف " + different);
        for (String f : first) System.out.println("AUDIT-DIFF " + f);
    }
}
