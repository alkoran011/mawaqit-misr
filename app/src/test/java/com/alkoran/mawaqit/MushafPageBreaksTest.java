package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * حدود السطور في الصفحات اللي كانت غلط. كل كلمة لازم تبقى في السطر اللي هي فيه
 * في مصحف المدينة: الصفحات ٢٧ و١٧٧ و٤٤٣ كلمة واحدة كانت في السطر اللي قبله،
 * وصفحتين كان فيهم البسملة مكتوبة مرتين.
 */
public class MushafPageBreaksTest {

    /** نفس الحرف من غير تشكيل، عشان المقارنة متقعش على حركة. */
    private static String bare(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x064B && c <= 0x0652) continue;
            if (c == 0x0670 || c == 0x0640) continue;
            sb.append(c);
        }
        return sb.toString();
    }

    private static List<String> lines() throws Exception {
        File f = new File("src/main/assets/content/quran-pages.txt");
        if (!f.exists()) f = new File("app/src/main/assets/content/quran-pages.txt");
        assertTrue("ملف الصفحات مش موجود: " + f.getAbsolutePath(), f.exists());
        return Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
    }

    /** كلمات سطر معيّن من صفحة معيّنة. */
    private static List<String> wordsOf(List<String> lines, String page, String lineNo) {
        for (String raw : lines) {
            String[] f = raw.split("\t");
            if (f.length < 4) continue;
            if (!page.equals(f[0]) || !lineNo.equals(f[1])) continue;
            List<String> out = new ArrayList<>();
            for (String w : f[3].split("\u0001")) out.add(w.split("\u0002")[0]);
            return out;
        }
        return new ArrayList<>();
    }

    private static List<String> wordLinesOf(List<String> lines, String page) {
        List<String> out = new ArrayList<>();
        for (String raw : lines) {
            String[] f = raw.split("\t");
            if (f.length < 4) continue;
            if (page.equals(f[0]) && "W".equals(f[2])) out.add(raw);
        }
        return out;
    }

    @Test
    public void theWordThatWasOnTheWrongLineIsBack() throws Exception {
        List<String> lines = lines();
        assertEquals("بعد", bare(wordsOf(lines, "27", "15").get(0)));
        assertEquals("وهم", bare(wordsOf(lines, "177", "12").get(0)));
        assertEquals("وصدق", bare(wordsOf(lines, "443", "13").get(0)));
    }

    @Test
    public void noPagePrintsTheBasmalaTwice() throws Exception {
        List<String> lines = lines();
        for (String page : new String[]{"597", "598"}) {
            List<String> w = wordLinesOf(lines, page);
            assertFalse("صفحة " + page + " لسه بتبدأ بالبسملة جوه سطر الآيات",
                    w.get(0).contains("بِسْمِ") || w.get(0).contains("بِّسْمِ"));
        }
        assertEquals("والتين", bare(wordsOf(lines, "597", "3").get(0)).replace("ٱ","ا"));
        assertEquals("انا", bare(wordsOf(lines, "598", "3").get(0)).replace("إ","ا").replace("آ","ا"));
    }

    /** مفيش سطر فاضي في أي صفحة، وكل صفحة فيها سطور آيات. */
    @Test
    public void noPageHasAnEmptyLine() throws Exception {
        List<String> lines = lines();
        for (int page = 1; page <= Mushaf.PAGES; page++) {
            List<String> w = wordLinesOf(lines, String.valueOf(page));
            assertTrue("صفحة " + page + " مفيهاش سطور آيات", w.size() >= 5);
            for (String raw : w) {
                String payload = raw.split("\t")[3];
                assertTrue("سطر فاضي في صفحة " + page, !payload.trim().isEmpty());
            }
        }
    }
}
