package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * الرجوع لازم يمشي شاشة بشاشة: من جوه قسم يرجع للقسم، وبعد كده للرئيسية،
 * ومفيش قسم بيقفل التطبيق ولا بيرجع للرئيسية على طول.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class BackStackTest {

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void backFromAHadithCollectionReturnsToTheCollections() {
        MainActivity a = activity();
        a.showPageForTests(13);
        assertEquals(0, a.nestedDepthForTests());
        org.json.JSONObject collection = ContentUi.array(ContentUi.hadiths(a), "collections")
                .optJSONObject(0);
        assertTrue("مفيش مجموعة أحاديث", collection != null);
        assertTrue("الشاشة المتفرعة مااتفتحتش",
                a.pushForTests(ContentScreens.hadithBooksPage(a, collection)));
        assertEquals(1, a.nestedDepthForTests());

        a.onBackPressed();
        assertEquals("الرجوع ما قفلش الشاشة المتفرعة", 0, a.nestedDepthForTests());
        assertEquals("الرجوع طلع من القسم بدل ما يقف جواه", 13, a.currentPageForTests());

        a.onBackPressed();
        assertEquals(0, a.currentPageForTests());
    }

    @Test
    public void backFromAFiqhBookReturnsToTheBooksThenToTheSection() {
        MainActivity a = activity();
        a.showPageForTests(12);
        org.json.JSONObject book = ContentUi.array(ContentUi.fiqh(a), "books").optJSONObject(0);
        assertTrue("مفيش كتاب فقه", book != null);
        assertTrue("شاشة الكتاب مااتفتحتش", a.pushForTests(ContentScreens.bookPage(a, book)));
        assertEquals(1, a.nestedDepthForTests());
        a.onBackPressed();
        assertEquals(0, a.nestedDepthForTests());
        assertEquals(12, a.currentPageForTests());
    }

    @Test
    public void theQuranSectionIsTheMushafOnly() {
        MainActivity a = activity();
        a.openMushafForTests(1);
        View page = a.visiblePageForTests();
        assertFalse("قسم القرآن لسه فيه تاب أحاديث", hasText(page, "الأحاديث"));
        assertFalse("قسم القرآن لسه فيه تاب قصص", hasText(page, "القصص"));
        assertFalse("قسم القرآن لسه فيه تاب مصادر", hasText(page, "المصادر"));
        assertTrue("المصحف مش ظاهر", hasText(page, "المصحف") || hasText(page, "الجزء"));
        // والقسم مفتوح مش بيقفل التطبيق لما ترجع
        a.onBackPressed();
        assertEquals(0, a.currentPageForTests());
    }

    private static boolean hasText(View v, String text) {
        if (v instanceof TextView && v.isShown()) {
            String t = String.valueOf(((TextView) v).getText());
            if (t.contains(text)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasText(g.getChildAt(i), text)) return true;
            }
        }
        return false;
    }

    /** بيدوس أول حاجة قابلة للدوس جوه القسم، ومش بيدوس «رجوع». */
    private static boolean clickFirst(View v) {
        if (!v.isShown()) return false;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (clickFirst(g.getChildAt(i))) return true;
            }
        }
        if (v.isClickable()) {
            if (v instanceof TextView && String.valueOf(((TextView) v).getText()).contains("رجوع")) {
                return false;
            }
            return v.performClick();
        }
        return false;
    }
}
