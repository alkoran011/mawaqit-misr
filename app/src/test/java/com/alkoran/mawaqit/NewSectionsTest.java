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

/** الورد والخلفيات وتقويم الصلاة وفهرس القرآن: سلوك حقيقي على الكود نفسه. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class NewSectionsTest {

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void theWirdKeepsTodayAndCountsTheStreak() {
        MainActivity a = activity();
        WirdScreen.setGoal(a, 2);
        WirdScreen.setPagesToday(a, 0);
        WirdScreen.setAdhkar(a, true, false);
        WirdScreen.setAdhkar(a, false, false);
        assertFalse("اليوم اتحسب بدري", WirdScreen.todayComplete(a));

        WirdScreen.setPagesToday(a, 2);
        WirdScreen.setAdhkar(a, true, true);
        assertFalse("اليوم اتحسب قبل أذكار المساء", WirdScreen.todayComplete(a));

        WirdScreen.setAdhkar(a, false, true);
        assertTrue("اليوم ما اتحسبش بعد الهدف والأذكار", WirdScreen.todayComplete(a));
        assertEquals("عدّاد الأيام المتتابعة", 1, WirdScreen.streak(a));

        // إعادة التشغيل ما بتضيّعش حاجة
        MainActivity b = activity();
        assertEquals("الصفحات ضاعت بعد إعادة التشغيل", 2, WirdScreen.pagesToday(b));
        assertTrue("الأذكار ضاعت بعد إعادة التشغيل", WirdScreen.morningDone(b));
    }

    @Test
    public void theWallpaperIsSavedAndApplied() {
        MainActivity a = activity();
        Ui.applyWallpaper(a, 3);
        assertEquals(3, Ui.wallpaper);
        MainActivity b = activity();
        assertEquals("الخلفية ما اتحفظتش", 3, Ui.wallpaper);
    }

    @Test
    public void theCalendarShowsTheSameTimesAsTheTimesPage() {
        MainActivity a = activity();
        a.showPageForTests(22);
        View page = a.visiblePageForTests();
        java.util.Calendar c = java.util.Calendar.getInstance();
        double[] t = PrayerCalc.times(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1,
                c.get(java.util.Calendar.DAY_OF_MONTH),
                Double.longBitsToDouble(PrayerScheduler.prefs(a).getLong("lat",
                        Double.doubleToLongBits(30.0444))),
                Double.longBitsToDouble(PrayerScheduler.prefs(a).getLong("lon",
                        Double.doubleToLongBits(31.2357))),
                c.getTimeZone().getOffset(c.getTimeInMillis()) / 3600000.0,
                PrayerScheduler.method(a));
        int[] off = PrayerScheduler.offsets(a);
        String fajr = Ui.arabicDigits(PrayerCalc.hhmm(t[0] + off[0]));
        assertTrue("ميقات الفجر مش في التقويم: " + fajr, hasText(page, fajr));
        assertTrue("اسم الشهر مش ظاهر", hasText(page, "٢٠٢٦") || hasText(page, "٢٠٢٧"));
    }

    @Test
    public void theQuranTabOpensOnTheIndexWithAResumeCardOnlyWhenSaved() {
        MainActivity a = activity();
        QuranReader.clearMark(a);
        a.showPageForTests(4);
        View page = a.visiblePageForTests();
        assertTrue("عرض السورة مش موجود", hasText(page, "عرض السورة"));
        assertTrue("عرض الجزء مش موجود", hasText(page, "عرض الجزء"));
        assertTrue("أدعية من القرآن مش موجودة", hasText(page, "أدعية من القرآن"));
        assertTrue("آية من القرآن مش موجودة", hasText(page, "آية من القرآن"));
        assertTrue("التسبيح مش موجود", hasText(page, "التسبيح"));
        assertTrue("العلامات مش موجودة", hasText(page, "العلامات"));

        QuranReader.setLastPage(a, 42);
        MainActivity b = activity();
        b.showPageForTests(4);
        assertTrue("زرار التكملة مش ظاهر بعد ما اتحفظت صفحة",
                hasText(b.visiblePageForTests(), "تكمل من صفحة ٤٢"));
    }

    private static boolean hasText(View v, String needle) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(needle)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasText(g.getChildAt(i), needle)) return true;
            }
        }
        return false;
    }
}
