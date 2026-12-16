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
            int lastPage = Mushaf.pageOfAyah(ctx(), s, Math.max(1, count));
            int last = lastPage > 0 ? Math.max(first, lastPage) : Mushaf.PAGES;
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
            int lastPage = Mushaf.pageOfAyah(ctx(), s, Math.max(1, count));
            int last = lastPage > 0 ? Math.max(first, lastPage) : Mushaf.PAGES;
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

    /** أعداد الآيات: quran.json وعدده المعلن وآخر رقم في المصحف المطبوع — كلها متطابقة. */
    @Test
    public void ayahCountsAgreeAcrossSources() throws Exception {
        JSONArray surahs = new JSONObject(ContentUi.read(ctx(), "content/quran.json"))
                .getJSONArray("surahs");
        int[] layoutMax = new int[115];
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            for (Mushaf.Line ln : Mushaf.page(ctx(), p).lines) {
                for (Mushaf.Word w : ln.words) {
                    if (w.ayah == null) continue;
                    int[] k = parse(w.ayah);
                    if (k[0] >= 1 && k[0] <= 114) layoutMax[k[0]] = Math.max(layoutMax[k[0]], k[1]);
                }
            }
        }
        int ok = 0;
        List<String> problems = new ArrayList<>();
        for (int s = 1; s <= 114; s++) {
            JSONArray ayahs = surahs.getJSONObject(s - 1).getJSONArray("ayahs");
            int count = ayahs.length();
            int declared = surahs.getJSONObject(s - 1).optInt("ayah_count", -1);
            int lastNumber = ayahs.getJSONObject(count - 1).getInt("number");
            boolean good = count == declared && count == layoutMax[s] && lastNumber == count;
            if (good) {
                ok++;
            } else {
                problems.add("سورة " + s + ": عدد " + count + " / معلن " + declared
                        + " / آخر رقم في المصحف " + layoutMax[s] + " / آخر رقم في الملف " + lastNumber);
            }
        }
        System.out.println("AUDIT أعداد الآيات: " + ok + "/114");
        assertTrue("اختلاف أعداد الآيات:\n" + String.join("\n", problems), problems.isEmpty());
    }

    /* ---------- مقارنة النص نفسه: حروف بس، من غير علامات وقف ولا أرقام آيات ---------- */

    /** الحروف فقط: من غير تشكيل ولا علامات وقف ولا تطويل. */
    private static String letters(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x064B && c <= 0x065F) continue;   // تشكيل
            if (c == 0x0670 || (c >= 0x0653 && c <= 0x0655)) continue;
            if (c >= 0x06D6 && c <= 0x06ED) continue;   // علامات صغيرة ووقف
            if (c == 0x0640 || c == 0x06E1) continue;   // تطويل وعلامة صغيرة
            if (c == 0x0671 || c == 0x0623 || c == 0x0625 || c == 0x0622) {
                sb.append('ا');                          // كل صور الألف = ألف
                continue;
            }
            sb.append(c);
        }
        return sb.toString().trim();
    }

    /** كلمات الآيات من quran.json في نطاق، بحروف بس (البسملة في أول السورة بتتشال). */
    private static List<String> quranWords(JSONArray surahs, int fromSurah, int fromAyah,
                                           int toSurah, int toAyah) throws Exception {
        List<String> out = new ArrayList<>();
        for (int s = fromSurah; s <= toSurah; s++) {
            JSONArray ayahs = surahs.getJSONObject(s - 1).getJSONArray("ayahs");
            int a0 = s == fromSurah ? fromAyah : 1;
            int a1 = s == toSurah ? toAyah : ayahs.length();
            for (int a = a0; a <= a1; a++) {
                List<String> tokens = new ArrayList<>();
                for (String w : ayahs.getJSONObject(a - 1).getString("text").split("\\s+")) {
                    String l = letters(w);
                    if (!l.isEmpty()) tokens.add(l);
                }
                // quran.json بيحط البسملة جوه أول آية من السورة (ما عدا الفاتحة والتوبة)،
                // وبنشيلها بمقارنة الحروف عشان صور الألف والتشكيل تختلف بين المصدرين
                if (a == 1 && s != 1 && s != 9 && tokens.size() >= 4
                        && "بسم".equals(tokens.get(0)) && "الله".equals(tokens.get(1))
                        && "الرحمن".equals(tokens.get(2)) && "الرحيم".equals(tokens.get(3))) {
                    tokens = new ArrayList<>(tokens.subList(4, tokens.size()));
                }
                out.addAll(tokens);
            }
        }
        return out;
    }

    /** الكلمات المرسومة بحروف بس: من غير أرقام الآيات (اللي بتترسم في الوردة). */
    private static List<String> drawnLetters(Mushaf.Page page, ReaderClip clip) {
        List<String> out = new ArrayList<>();
        for (Mushaf.Line ln : page.lines) {
            for (Mushaf.Word w : clip.keptWords(ln)) {
                if (w.end) continue;             // رقم الآية مش كلمة قرآن
                String l = letters(w.text);
                if (!l.isEmpty()) out.add(l);
            }
        }
        return out;
    }

    /** النص نفسه: كل سورة، حروف مرسومة = حروف quran.json، صفر فرق. */
    @Test
    public void everySurahTextMatchesTheQuranFile() throws Exception {
        JSONArray surahs = new JSONObject(ContentUi.read(ctx(), "content/quran.json"))
                .getJSONArray("surahs");
        int matched = 0;
        List<String> problems = new ArrayList<>();
        for (int s = 1; s <= 114; s++) {
            int count = Mushaf.ayahCount(ctx(), s);
            int first = Mushaf.pageOfSurah(ctx(), s);
            int lastPage = Mushaf.pageOfAyah(ctx(), s, Math.max(1, count));
            int last = lastPage > 0 ? Math.max(first, lastPage) : Mushaf.PAGES;
            ReaderClip clip = ReaderClip.of(s, 1, s, count);
            List<String> drawn = new ArrayList<>();
            for (int p = first; p <= last; p++) drawn.addAll(drawnLetters(Mushaf.page(ctx(), p), clip));
            List<String> ref = quranWords(surahs, s, 1, s, count);
            int diff = firstDiff(drawn, ref);
            if (diff < 0) {
                matched++;
            } else if (problems.size() < 20) {
                problems.add("سورة " + s + " — " + describe(diff, drawn, ref));
            } else {
                problems.add("سورة " + s);
            }
        }
        System.out.println("AUDIT نص السور مقابل quran.json: مطابق " + matched
                + "/114، فيه فرق " + (114 - matched));
        assertTrue("فروق نصية:\n" + String.join("\n", problems), problems.isEmpty());
    }

    /** النص نفسه: كل جزء (بيعدي سور) حروف مرسومة = حروف quran.json. */
    @Test
    public void everyJuzTextMatchesTheQuranFile() throws Exception {
        JSONArray surahs = new JSONObject(ContentUi.read(ctx(), "content/quran.json"))
                .getJSONArray("surahs");
        int matched = 0;
        List<String> problems = new ArrayList<>();
        for (int j = 1; j <= 30; j++) {
            int[] start = Mushaf.juzStart(ctx(), j);
            int[] end = Mushaf.juzEnd(ctx(), j);
            int first = Mushaf.pageOfAyah(ctx(), start[0], start[1]);
            int last = Mushaf.pageOfAyah(ctx(), end[0], end[1]);
            ReaderClip clip = ReaderClip.of(start[0], start[1], end[0], end[1]);
            List<String> drawn = new ArrayList<>();
            for (int p = first; p <= last; p++) drawn.addAll(drawnLetters(Mushaf.page(ctx(), p), clip));
            List<String> ref = quranWords(surahs, start[0], start[1], end[0], end[1]);
            int diff = firstDiff(drawn, ref);
            if (diff < 0) {
                matched++;
            } else if (problems.size() < 20) {
                problems.add("جزء " + j + " — " + describe(diff, drawn, ref));
            } else {
                problems.add("جزء " + j);
            }
        }
        System.out.println("AUDIT نص الأجزاء مقابل quran.json: مطابق " + matched
                + "/30، فيه فرق " + (30 - matched));
        assertTrue("فروق نصية في الأجزاء:\n" + String.join("\n", problems), problems.isEmpty());
    }
}
