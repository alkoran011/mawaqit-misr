package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * موثوقية الأذان: إذن التنبيه الدقيق، إذن الشاشة الكاملة، إرشاد شركات الموبايل،
 * وسطر التوقيت، وحساب فجر بكرة عبر التوقيت الصيفي.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class AlarmReliabilityTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    // ---------------------------------------------------------- التوقيت وسطر المنطقة الزمنية

    @Test
    public void theTimeZoneLineShowsTheZoneAndTheOffsetTheAppReallyUses() {
        TimeZone cairo = TimeZone.getTimeZone("Africa/Cairo");
        // ١٥ يوليو: التوقيت الصيفي في مصر (GMT+3)
        Calendar summer = Calendar.getInstance(cairo);
        summer.set(2026, Calendar.JULY, 15, 12, 0, 0);
        summer.set(Calendar.MILLISECOND, 0);
        assertEquals("Africa/Cairo · GMT+3:00",
                DeviceTime.zoneLine(cairo, summer.getTimeInMillis()));

        // ١٥ يناير: التوقيت الشتوي (GMT+2)
        Calendar winter = Calendar.getInstance(cairo);
        winter.set(2026, Calendar.JANUARY, 15, 12, 0, 0);
        winter.set(Calendar.MILLISECOND, 0);
        assertEquals("Africa/Cairo · GMT+2:00",
                DeviceTime.zoneLine(cairo, winter.getTimeInMillis()));
    }

    @Test
    public void tomorrowIsTheNextCalendarDayEvenWhenTheDayIsNotTwentyFourHours() {
        TimeZone cairo = TimeZone.getTimeZone("Africa/Cairo");
        // بنلف على أيام السنة كلها: في كل يوم «بكرة» لازم يبقى التاريخ اللي بعده والساعة صفر
        Calendar from = Calendar.getInstance(cairo);
        from.set(2026, Calendar.JANUARY, 1, 13, 30, 0);
        for (int i = 0; i < 365; i++) {
            long next = DeviceTime.startOfNextDay(from);
            Calendar got = Calendar.getInstance(cairo);
            got.setTimeInMillis(next);
            Calendar want = (Calendar) from.clone();
            want.add(Calendar.DAY_OF_MONTH, 1);
            assertEquals("تاريخ بكرة غلط عند " + from.getTime(),
                    want.get(Calendar.DAY_OF_MONTH), got.get(Calendar.DAY_OF_MONTH));
            // في يوم بداية التوقيت الصيفي منتصف الليل مش موجود (٢٣:٥٩ ← ٠١:٠٠)،
            // فالمسموح إن أول لحظة في اليوم تبقى ٠٠:٠٠ أو ٠١:٠٠، والمهم التاريخ نفسه
            assertTrue("أول لحظة في اليوم غلط: " + got.get(Calendar.HOUR_OF_DAY),
                    got.get(Calendar.HOUR_OF_DAY) <= 1);
            assertEquals(0, got.get(Calendar.MINUTE));
            from.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    @Test
    public void prayerTimesKeepTheirWallClockOnTheDaylightSavingChangeDay() {
        TimeZone cairo = TimeZone.getTimeZone("Africa/Cairo");
        // آخر جمعة في أبريل: اليوم اللي الساعة بتنط فيه من ٢٣:٥٩ لـ٠١:٠٠
        Calendar day = Calendar.getInstance(cairo);
        day.set(2026, Calendar.APRIL, 24, 12, 0, 0);
        long ms = PrayerScheduler.at(day, 4 * 60 + 12);   // ٤:١٢ صباحًا
        Calendar got = Calendar.getInstance(cairo);
        got.setTimeInMillis(ms);
        assertEquals("الساعة اتزحزحت مع التوقيت الصيفي",
                4, got.get(Calendar.HOUR_OF_DAY));
        assertEquals(12, got.get(Calendar.MINUTE));
    }

    // ---------------------------------------------------------- إذن التنبيه الدقيق

    @Test
    public void exactAlarmStateIsReadFromTheSystemNotFromOurOwnPrefs() {
        Context c = ctx();
        // على أندرويد ١٢+ الحالة بتيجي من النظام، والاتنين لازم يبقوا متعاكسين دايمًا
        assertEquals(PrayerScheduler.needsExact(c), !PrayerScheduler.exactAllowed(c));
        if (Build.VERSION.SDK_INT < 31) {
            assertTrue("قبل أندرويد ١٢ مفيش إذن دقة", PrayerScheduler.exactAllowed(c));
            assertFalse(PrayerScheduler.needsExact(c));
        }
    }

    @Test
    public void theHomeScreenHasTheExactAlarmWarningCard() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View warning = byDescription(a.getWindow().getDecorView(), "تحذير التنبيه في وقته");
        assertNotNull("مفيش كارت تحذير في الرئيسية لما إذن الدقة ناقص", warning);
        // الكارت مخفي لما التنبيه نفسه مقفول (الافتراضي)
        assertEquals(View.GONE, warning.getVisibility());
    }

    // ---------------------------------------------------------- فحص الأذان

    @Test
    public void theCheckListHasTheFullScreenIntentRowOnAndroid14() {
        List<AdhanCheck.Item> items = AdhanCheck.items(ctx());
        AdhanCheck.Item full = null;
        for (AdhanCheck.Item it : items) {
            if (it.label.contains("شاشة الأذان فوق القفل")) full = it;
        }
        assertNotNull("مفيش سطر إذن الشاشة الكاملة في فحص الأذان", full);
        assertTrue("السطر لازم يودي على شاشة السماح", full.ok || full.fix == AdhanCheck.FIX_FULLSCREEN);
    }

    @Test
    public void everyKnownPhoneMakerHasItsOwnBackgroundSteps() {
        String[] makers = {"شاومي", "أوبو", "فيفو", "هواوي", "سامسونج", "ون بلس"};
        for (String m : makers) {
            String steps = AdhanCheck.steps(m);
            assertTrue("مفيش خطوات لـ" + m, steps != null && steps.length() > 30);
            assertTrue("الخطوات مش بتقول إعدادات: " + m, steps.contains("الإعدادات"));
        }
        assertEquals("ماركة مش معروفة لازم ترجع فاضي", "", AdhanCheck.steps("ماركة مش موجودة"));
    }

    // ------------------------------------------------------------------ helpers

    private static View byDescription(View v, String desc) {
        if (desc.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) {
            return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View hit = byDescription(g.getChildAt(i), desc);
                if (hit != null) return hit;
            }
        }
        return null;
    }
}
