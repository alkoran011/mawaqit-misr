package com.alkoran.mawaqit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** فلتر الكلمات قبل النشر: بيمنع السباب واللينكات وأرقام الموبايل والتكرار. */
public class WordFilterTest {

    @Test
    public void normalWordsPass() {
        assertTrue(WordFilter.allowed("جزاك الله خيرا على التطبيق"));
        assertTrue(WordFilter.allowed("بارك الله فيكم، أذكار الصباح شغالة أوفلاين"));
    }

    @Test
    public void linksAndPhonesAreRejected() {
        assertFalse(WordFilter.allowed("شوف الرابط ده https://example.com"));
        assertFalse(WordFilter.allowed("كلمني على 01012345678"));
        assertFalse(WordFilter.allowed("رقمي ٠١٠١٢٣٤٥٦٧٨"));
        assertFalse(WordFilter.allowed("www.example.com"));
    }

    @Test
    public void abuseIsRejected() {
        assertFalse(WordFilter.allowed("انت كلب"));
        assertFalse(WordFilter.allowed("كلام غبي خالص"));
        assertFalse(WordFilter.allowed("this is shit"));
    }

    @Test
    public void emptyLongAndShoutingAreRejected() {
        assertFalse(WordFilter.allowed(""));
        assertFalse(WordFilter.allowed("ا"));
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < WordFilter.MAX_LENGTH + 1; i++) longText.append('ب');
        assertFalse(WordFilter.allowed(longText.toString()));
        assertFalse(WordFilter.allowed("هههههههههههههههه"));
    }

    @Test
    public void theReasonIsInArabic() {
        String reason = WordFilter.reasonToReject("شوف https://example.com");
        assertFalse(reason.isEmpty());
        assertTrue("السبب مش بالعربي: " + reason, reason.matches(".*[\\u0600-\\u06FF].*"));
    }
}
