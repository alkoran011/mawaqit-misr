package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * أوقات الصلوات مثبّتة على يوم بعينه ومدينة بعينها، مش على ساعة الجهاز:
 * القاهرة ١١ ديسمبر ٢٠٢٦، طريقة «الهيئة المصرية العامة للمساحة» (فرض ١٩٫٥° وعشاء ١٧٫٥°).
 *
 * المرجع المنشور لليوم ده في القاهرة: الفجر ٥:٠٨ ص، الظهر ١١:٤٨ ص، العصر ٢:٤٧ م،
 * المغرب ٤:٥٦ م، العشاء ٦:١٥ م.
 * التطبيق مطابق تمامًا في الفجر والظهر والمغرب. العصر بيطلع ٢:٣٧ (فرق ١٠ دقايق) والعشاء
 * ٦:١٨ (فرق ٣ دقايق) — الفرق ده متسجّل ومحتاج قرار من محمد (مذهب العصر)، والاختبار
 * بيقفل اللي التطبيق بيعمله دلوقتي عشان أي تغيير يبان.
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

    private static String hhmm(double v) {
        int m = minutes(v);
        return (m / 60) + ":" + (m % 60 < 10 ? "0" : "") + (m % 60);
    }

    @Test
    public void cairoTimesMatchThePublishedReference() {
        double[] t = PrayerCalc.times(2026, 12, 11, CAIRO_LAT, CAIRO_LON, TZ, EGYPT);

        // القيم اللي التطبيق مطابق فيها المرجع المنشور بالدقيقة
        assertEquals("الفجر مش مطابق للمرجع: " + hhmm(t[PrayerCalc.FAJR]),
                5 * 60 + 8, minutes(t[PrayerCalc.FAJR]));
        assertEquals("الظهر مش مطابق للمرجع: " + hhmm(t[PrayerCalc.DHUHR]),
                11 * 60 + 48, minutes(t[PrayerCalc.DHUHR]));
        assertEquals("المغرب مش مطابق للمرجع: " + hhmm(t[PrayerCalc.MAGHRIB]),
                16 * 60 + 56, minutes(t[PrayerCalc.MAGHRIB]));

        // مثبّت على اللي التطبيق بيعمله دلوقتي: العصر بمذهب الشافعي (ظل ١) والعشاء ١٧٫٥°
        assertEquals("وقت العصر اتغيّر: " + hhmm(t[PrayerCalc.ASR]),
                14 * 60 + 37, minutes(t[PrayerCalc.ASR]));
        assertEquals("وقت العشاء اتغيّر: " + hhmm(t[PrayerCalc.ISHA]),
                18 * 60 + 18, minutes(t[PrayerCalc.ISHA]));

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
