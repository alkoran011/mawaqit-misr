package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * خط المصحف لازم يغطي كل رمز في نص الصفحات. أي رمز ناقص بيطلع من خط تاني (fallback)
 * وبيبان غلط على الشاشة، فالتست بيفشل قبل ما الصفحة توصل للمستخدم.
 */
public class MushafFontTest {

    private static File asset(String path) {
        File f = new File("src/main/assets/" + path);
        if (f.exists()) return f;
        return new File("app/src/main/assets/" + path);
    }

    private static int u16(byte[] b, int i) {
        return ((b[i] & 0xFF) << 8) | (b[i + 1] & 0xFF);
    }

    private static long u32(byte[] b, int i) {
        return ((long) (b[i] & 0xFF) << 24) | ((b[i + 1] & 0xFF) << 16)
                | ((b[i + 2] & 0xFF) << 8) | (b[i + 3] & 0xFF);
    }

    /** كل الرموز اللي في الخط: بندوّر على جدول cmap ونقراه (فورمات ٤ و١٢). */
    private static Set<Integer> fontChars(File ttf) throws Exception {
        byte[] b = Files.readAllBytes(ttf.toPath());
        int tables = u16(b, 4);
        int cmap = -1;
        for (int i = 0; i < tables; i++) {
            int rec = 12 + i * 16;
            String tag = new String(b, rec, 4, StandardCharsets.US_ASCII);
            if ("cmap".equals(tag)) cmap = (int) u32(b, rec + 8);
        }
        assertTrue("الخط مفيهوش جدول cmap: " + ttf, cmap > 0);
        Set<Integer> out = new LinkedHashSet<>();
        int subs = u16(b, cmap + 2);
        for (int i = 0; i < subs; i++) {
            int rec = cmap + 4 + i * 8;
            int sub = cmap + (int) u32(b, rec + 4);
            int format = u16(b, sub);
            if (format == 4) {
                int segX2 = u16(b, sub + 6);
                int segs = segX2 / 2;
                int endOff = sub + 14;
                int startOff = endOff + segX2 + 2;
                for (int s = 0; s < segs; s++) {
                    int end = u16(b, endOff + s * 2);
                    int start = u16(b, startOff + s * 2);
                    if (start > end) continue;
                    for (int c = start; c <= end && c <= 0xFFFF; c++) out.add(c);
                }
            } else if (format == 12) {
                long groups = u32(b, sub + 12);
                int off = sub + 16;
                for (int g = 0; g < groups; g++) {
                    long start = u32(b, off + g * 12);
                    long end = u32(b, off + g * 12 + 4);
                    for (long c = start; c <= end && c <= 0x10FFFF; c++) out.add((int) c);
                }
            }
        }
        return out;
    }

    /** الرموز اللي نص المصحف محتاجها فعلًا (كل صفحة، وكل سطر). */
    private static Set<Integer> textChars(File pages) throws Exception {
        // نفس تحويل الرسم اللي MushafView بيعمله (آ = ألف + مدة) قبل قياس التغطية
        String all = MushafView.fitForFont(
                new String(Files.readAllBytes(pages.toPath()), StandardCharsets.UTF_8));
        Set<Integer> out = new TreeSet<>();
        for (int i = 0; i < all.length(); ) {
            int cp = all.codePointAt(i);
            i += Character.charCount(cp);
            if (cp <= 0x20) continue;                      // فواصل الأسطر والأعمدة
            if (cp < 0x80) continue;                       // رؤوس الملف (#mushaf, #pages)
            out.add(cp);
        }
        return out;
    }

    @Test
    public void theMushafFontCoversEveryCharacterInTheText() throws Exception {
        File font = asset("fonts/UthmanicHafs3.ttf");
        File pages = asset("content/quran-pages.txt");
        assertTrue("ملف الخط مش موجود: " + font.getAbsolutePath(), font.exists());
        assertTrue("ملف الصفحات مش موجود: " + pages.getAbsolutePath(), pages.exists());

        Set<Integer> inFont = fontChars(font);
        Set<Integer> inText = textChars(pages);

        List<String> missing = new ArrayList<>();
        for (int cp : inText) {
            if (!inFont.contains(cp)) missing.add(String.format("U+%04X", cp));
        }
        System.out.println("رموز النص: " + inText.size() + "، رموز الخط: " + inFont.size()
                + "، ناقص: " + missing.size() + (missing.isEmpty() ? "" : " " + missing));
        assertEquals("رموز في نص المصحف مش موجودة في خط الصفحة: " + missing,
                0, missing.size());
    }

    @Test
    public void theReaderUsesTheFontThatCoversTheText() throws Exception {
        String src = new String(Files.readAllBytes(
                new File("src/main/java/com/alkoran/mawaqit/MushafView.java").exists()
                        ? new File("src/main/java/com/alkoran/mawaqit/MushafView.java").toPath()
                        : new File("app/src/main/java/com/alkoran/mawaqit/MushafView.java").toPath()),
                StandardCharsets.UTF_8);
        assertTrue("خط الصفحة لازم يبقى خط المجمع KFGQPC إصدار 3.0",
                src.contains("fonts/UthmanicHafs3.ttf"));
    }

    /**
     * خط المجمع بيرسم ۟ ۪ ۫ دايرة سودا، فبنرسمهم بخط شيب رازاد (OFL). الاختبار ده
     * بيتأكد إن الخط التاني موجود ومعه ترخيصه وإنه فيه التلات رموز. وملف المجمع نفسه
     * ما بيتعدلش (الترخيص بيمنع التعديل).
     */
    @Test
    public void theFallbackFontDrawsTheThreeMarksTheComplexDrawsWrong() throws Exception {
        File f = asset("fonts/ScheherazadeNew-Regular.ttf");
        assertTrue("خط العلامات التاني مش موجود", f.exists());
        Set<Integer> chars = fontChars(f);
        for (int cp : new int[]{0x06DF, 0x06EA, 0x06EB}) {
            assertTrue(String.format("الخط التاني مش فيه U+%04X", cp), chars.contains(cp));
        }
        File lic = asset("fonts/LICENSE-ScheherazadeNew.txt");
        String t = new String(Files.readAllBytes(lic.toPath()), StandardCharsets.UTF_8);
        assertTrue("ترخيص OFL مش موجود", t.contains("SIL Open Font License"));
    }
}
