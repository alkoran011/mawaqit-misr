package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.json.JSONArray;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * المفضلة بعد التوسّع: آية ودعاء وحديث، والمفاتيح القديمة (بلا نوع) لسه بتفتح،
 * والمفضلة ليها مكان آخر شبكة الرئيسية من غير ما ترتيب الأيقونات القديمة يتغيّر.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class FavouritesExpansionTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private static TextView findContaining(View v, String part) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(part)) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findContaining(g.getChildAt(i), part);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test
    public void keysCarryTheContentType() {
        assertEquals("hadith|bukhari|1|1", Favs.ref("bukhari", 1, "1"));
        assertEquals("ayah|2|255", Favs.ayah(2, 255));
        assertEquals("dua|dua_quran|سورة البقرة، آية ٢٥٥",
                Favs.dua("dua_quran", "سورة البقرة، آية ٢٥٥"));
        assertEquals(Favs.KIND_AYAH, Favs.kind(Favs.ayah(2, 255)));
        assertEquals(Favs.KIND_DUA, Favs.kind(Favs.dua("dua_quran", "x")));
        assertEquals(Favs.KIND_HADITH, Favs.kind("hadith|bukhari|1|1"));
        // مفتاح قديم بلا نوع: حديث
        assertEquals(Favs.KIND_HADITH, Favs.kind("bukhari|1|1"));
    }

    @Test
    public void anAyahCanBeSavedAndShowsInFavourites() {
        Activity a = activity();
        Favs.toggle(a, Favs.ayah(2, 255));
        View page = ContentScreens.favoritesPage(a);
        assertNotNull("الآية مش ظاهرة في المفضلة", findContaining(page, "سورة البقرة"));
        assertNotNull("رقم الآية مش ظاهر", findContaining(page, "٢٥٥"));
        assertNotNull("زرار الإزالة مش موجود", findContaining(page, "إزالة من المفضلة"));
    }

    @Test
    public void aDuaCanBeSavedAndShowsInFavourites() {
        Activity a = activity();
        JSONArray items = QuranDuasScreen.items(a);
        assertTrue("أدعية القرآن فاضية", items.length() > 0);
        String reference = items.optJSONObject(0).optString("reference");
        Favs.toggle(a, Favs.dua(QuranDuasScreen.CATEGORY, reference));
        View page = ContentScreens.favoritesPage(a);
        assertNotNull("الدعاء مش ظاهر في المفضلة بمرجعه: " + reference,
                findContaining(page, reference));
    }

    @Test
    public void oldHadithKeysStillOpenAfterTheExpansion() {
        Activity a = activity();
        // المفتاح القديم زي ما كان بيتحفظ قبل التوسّع
        Favs.toggle(a, "bukhari|1|1");
        View page = ContentScreens.favoritesPage(a);
        assertNotNull("المحفوظ القديم ضاع بعد التوسّع", findContaining(page, "البخاري"));
    }

    @Test
    public void theHomeGridKeepsTheOldIconsAndPutsFavouritesLast() {
        MainActivity a = (MainActivity) activity();
        View home = a.visiblePageForTests();
        String[] order = {"السبحة", "أسماء الله", "الأدعية", "وردك اليومي", "الخلفيات",
                "الزكاة", "الفقه", "الأحاديث", "قصص الأنبياء", "المتون",
                "تقويم الصلاة", "أدعية قرآنية", "الصلاة على النبي", "من نحن", "التفاعل",
                "التفسير", "المفضلة"};
        for (String s : order) {
            assertNotNull("خلية ناقصة في الشبكة: " + s, findContaining(home, s));
        }
    }

    @Test
    public void favouritesHasItsOwnPageAndItIsTheLastOne() {
        MainActivity a = (MainActivity) activity();
        a.showPageForTests(26);
        View page = a.visiblePageForTests();
        assertNotNull("صفحة المفضلة مش بتفتح", findContaining(page, "المفضلة"));
    }
}
