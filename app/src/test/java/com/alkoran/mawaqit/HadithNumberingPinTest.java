package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.BufferedReader;

/**
 * تثبيت ترقيم الأحاديث: مفتاح المفضلة هو «المجموعة|الكتاب|الرقم»، فلو الملف اترقّم من جديد
 * المحفوظات هتضيع في صمت. الاختبار ده بيفشل لو الترقيم اتغيّر، وبيفشل لو الحديث اللي ورا
 * مفتاح محفوظ بقى حديث تاني.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class HadithNumberingPinTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    @Test
    public void everyBookIsNumberedFromOneWithoutGaps() throws Exception {
        for (String collection : HadithRepo.ALL) {
            BufferedReader r = HadithRepo.open(ctx(), collection);
            assertNotNull("ملف الأحاديث مش موجود: " + collection, r);
            String line;
            int book = -1;
            double last = -1;
            while ((line = r.readLine()) != null) {
                int a = line.indexOf('\t');
                int b = line.indexOf('\t', a + 1);
                if (a < 0 || b < 0) continue;
                int thisBook = Integer.parseInt(line.substring(0, a));
                String number = line.substring(a + 1, b);
                // الترقيم فيه أرقام كسرية زي 402.2 (أحاديث مكررة بصيغة فرعية)
                double n;
                try {
                    n = Double.parseDouble(number);
                } catch (NumberFormatException e) {
                    throw new AssertionError(collection + " كتاب " + thisBook
                            + ": رقم حديث مش رقم: " + number);
                }
                if (thisBook != book) {
                    book = thisBook;
                    last = -1;
                }
                assertTrue(collection + " كتاب " + book + ": الترقيم مش متزايد عند الحديث " + number,
                        n > last);
                last = n;
            }
            r.close();
        }
    }

    @Test
    public void aSavedFavouriteStillPointsAtTheSameHadith() {
        Context c = ctx();
        // المفتاح اللي بيتحفظ في المفضلة بقى فيه نوع المحتوى من الأول
        assertEquals("hadith|bukhari|1|1", Favs.ref("bukhari", 1, "1"));
        // والمفتاح القديم بلا نوع لسه بيتقري كحديث
        assertEquals(Favs.KIND_HADITH, Favs.kind("bukhari|1|1"));

        HadithRepo.Item item = HadithRepo.byNumber(c, "bukhari", 1, "1");
        assertNotNull("المفتاح المحفوظ بقى مش لاقي حديثه", item);
        String bare = HadithRepo.bare(item.text);
        assertTrue("الحديث اللي ورا المفتاح اتغيّر: " + bare.substring(0, Math.min(80, bare.length())),
                bare.contains(HadithRepo.bare("إنما الأعمال بالنيات")));
    }

    @Test
    public void searchFindsTheWordWithAndWithoutTheArticle() {
        Context c = ctx();
        // «صلاة» لازم تلاقي «الصلاة»، والعكس، من غير ما الكلمة تتحوّر
        boolean plain = false;
        for (UnifiedSearch.Hit h : UnifiedSearch.search(c, "صلاة", 5)) {
            if (HadithRepo.bare(h.text).contains("صلاه")) plain = true;
        }
        assertTrue("البحث عن «صلاة» مالقاش نتايج", plain);

        boolean withArticle = false;
        for (UnifiedSearch.Hit h : UnifiedSearch.search(c, "الصلاة", 5)) {
            if (HadithRepo.bare(h.text).contains("صلاه")) withArticle = true;
        }
        assertTrue("البحث عن «الصلاة» مالقاش نتايج فيها «صلاة»", withArticle);
    }

    @Test
    public void theArticleIsNotStrippedFromAllahOrAlladhi() {
        assertEquals("الله", UnifiedSearch.variants("الله")[0]);
        assertEquals("الذي", UnifiedSearch.variants("الذي")[0]);
        // الباقي حرفين، فمفيش صورة تانية بـ«ال» مشالة
        assertEquals(2, UnifiedSearch.variants("الله").length);
        assertEquals("الالله", UnifiedSearch.variants("الله")[1]);
        // «الصلاة» باقيها ٤ حروف: بتتشال
        assertEquals("صلاة", UnifiedSearch.variants("الصلاة")[1]);
        // «صلاة» مش بادئة بـ«ال»: بتتضاف
        assertEquals("الصلاة", UnifiedSearch.variants("صلاة")[1]);
    }
}
