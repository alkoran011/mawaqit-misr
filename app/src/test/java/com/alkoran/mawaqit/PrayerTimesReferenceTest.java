package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * أوقات الصلوات مثبّتة على يوم بعينه ومدينة بعينها، مش على ساعة الجهاز:
 * القاهرة ١١ ديسمبر ٢٠٢٦، طريقة «الهيئة المصرية العامة للمساحة» (فرض ١٩٫٥° وعشاء ١٧٫٥°،
 * مذهب الشافعي: معامل ظل العصر ١).
 *
 * المرجعين المنشورين اللي اتقارن بيهم التطبيق:
 * ١) Aladhan (طريقة Egyptian General Authority of Survey، STANDARD):
 *    الفجر ٠٥:٠٨، الشروق ٠٦:٤١، الظهر ١١:٤٨، العصر ١٤:٣٧، المغرب ١٦:٥٦، العشاء ١٨:١٩
 *    https://api.aladhan.com/v1/timings/11-12-2026?latitude=30.0444&longitude=31.2357&method=5
 * ٢) IslamicFinder (نفس الطريقة، Shafi):
 *    الفجر ٠٥:٠٨، الشروق ٠٦:٣٩، الظهر ١١:٤٩، العصر ١٤:٣٧، المغرب ١٦:٥٧، العشاء ١٨:١٨
 *    https://www.islamicfinder.org/world/egypt/360630/cairo/
 *
 * التطبيق مطابق للمصدرين بفرق دقيقة واحدة كأقصى حد في كل صلاة، وده فرق تقريب في تنفيذ
 * كل مصدر مش فرق حساب. مفيش دقايق احتياط مضافة في أي من المصدرين.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class PrayerTimesReferenceTest {

    private static final double CAIRO_LAT = 30.0444;
    private static final double CAIRO_LON = 31.2357;
    private static final double MIT_GHAMR_LAT = 30.7206;
    private static final double MIT_GHAMR_LON = 31.2597;
    /** القاهرة في ديسمبر = ت ع م +٢ (مفيش توقيت صيفي). */
    private static final double TZ = 2.0;
    private static final int EGYPT = 0;

    private static int minutes(double v) {
        return (int) Math.round(v);
    }

    /** فرق دقيقة واحدة مسموح: المصدرين نفسهم بيفرقوا دقيقة عن بعض. */
    private static void assertNear(String label, int expected, double actual) {
        assertEquals(label + " مش مطابق للمرجع المنشور: " + hhmm(actual),
                expected, minutes(actual), 1);
    }

    private static String hhmm(double v) {
        int m = minutes(v);
        return (m / 60) + ":" + (m % 60 < 10 ? "0" : "") + (m % 60);
    }

    @Test
    public void cairoTimesMatchThePublishedReference() {
        double[] t = PrayerCalc.times(2026, 12, 11, CAIRO_LAT, CAIRO_LON, TZ, EGYPT);

        // القيم المنشورة في المصدرين، بسماحية دقيقة واحدة للتقريب
        assertNear("الفجر", 5 * 60 + 8, t[PrayerCalc.FAJR]);
        assertNear("الشروق", 6 * 60 + 41, t[PrayerCalc.SUNRISE]);
        assertNear("الظهر", 11 * 60 + 48, t[PrayerCalc.DHUHR]);
        assertNear("العصر", 14 * 60 + 37, t[PrayerCalc.ASR]);
        assertNear("المغرب", 16 * 60 + 56, t[PrayerCalc.MAGHRIB]);
        assertNear("العشاء", 18 * 60 + 18, t[PrayerCalc.ISHA]);

        // الترتيب لازم يفضل صح
        for (int i = 1; i < 6; i++) {
            assertEquals("ترتيب الصلوات مقلوب عند " + i,
                    true, t[i] > t[i - 1]);
        }
    }

    @Test
    public void mitGhamrMaghribIsTheSameMinuteMohamedHeard() {
        // الإشعار اللي محمد بعته كان «المغرب ٤:٥٤ م» في ميت غمر
        double[] t = PrayerCalc.times(2026, 12, 11, MIT_GHAMR_LAT, MIT_GHAMR_LON, TZ, EGYPT);
        assertEquals("مغرب ميت غمر مش زي اللي في الإشعار: " + hhmm(t[PrayerCalc.MAGHRIB]),
                16 * 60 + 54, minutes(t[PrayerCalc.MAGHRIB]));
    }

    @Test
    public void theTimezoneIsWhatMovesTheClockNotTheMath() {
        // نفس اليوم ونفس المدينة بتوقيت UTC: كل الأوقات بتقدّم ساعتين بالظبط.
        // ده اللي كان بيحصل في لقطات البناء قبل تثبيت التوقيت.
        double[] cairo = PrayerCalc.times(2026, 12, 11, CAIRO_LAT, CAIRO_LON, TZ, EGYPT);
        double[] utc = PrayerCalc.times(2026, 12, 11, CAIRO_LAT, CAIRO_LON, 0.0, EGYPT);
        for (int i = 0; i < 6; i++) {
            assertEquals("فرق التوقيت مش ساعتين عند " + i, 120, minutes(cairo[i] - utc[i]));
        }
    }
}
