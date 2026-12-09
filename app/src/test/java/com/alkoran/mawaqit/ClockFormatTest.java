package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * كل ساعة في التطبيق ١٢ ساعة مع «ص»/«م» بأرقام عربية.
 * الاختبار بيلف على الـ١٤٤٠ دقيقة كلها، فأي وقت بصيغة ٢٤ ساعة بيفشّل البناء.
 */
public class ClockFormatTest {

    private static final Pattern TWELVE = Pattern.compile("^([٠-٩]{1,2}):([٠-٥][٠-٩]) (ص|م)$");

    private static int ar(String s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) n = n * 10 + (s.charAt(i) - '٠');
        return n;
    }

    @Test
    public void everyMinuteOfTheDayIsATwelveHourClock() {
        for (int m = 0; m < 1440; m++) {
            String s = PrayerCalc.hhmm(m);
            Matcher mt = TWELVE.matcher(s);
            assertTrue("مش ١٢ ساعة مع ص/م: " + s, mt.matches());
            int h = ar(mt.group(1));
            int min = ar(mt.group(2));
            assertTrue("الساعة بره ١..١٢: " + s, h >= 1 && h <= 12);
            assertTrue("الدقايق غلط: " + s, min >= 0 && min <= 59);
            assertEquals("ص/م غلط في " + s, m < 720 ? "ص" : "م", mt.group(3));
            int back = (h % 12 + (m < 720 ? 0 : 12)) * 60 + min;
            assertEquals("الوقت اتحوّل غلط: " + s, m, back);
        }
    }

    @Test
    public void knownTimesReadAsExpected() {
        assertEquals("٥:١٢ ص", PrayerCalc.hhmm(5 * 60 + 12));
        assertEquals("١٢:٠٠ م", PrayerCalc.hhmm(12 * 60));
        assertEquals("١٢:٠٥ ص", PrayerCalc.hhmm(5));
        assertEquals("١:٣٠ م", PrayerCalc.hhmm(13 * 60 + 30));
        assertEquals("٦:٤٧ م", PrayerCalc.hhmm(18 * 60 + 47));
        assertEquals("١١:٥٩ م", PrayerCalc.hhmm(23 * 60 + 59));
    }

    @Test
    public void remainingTimeIsADurationNotAClock() {
        assertEquals("٤٥ دقيقة", PrayerCalc.duration(45));
        assertEquals("ساعة و٢٠ دقيقة", PrayerCalc.duration(80));
        assertEquals("ساعتين", PrayerCalc.duration(120));
        assertEquals("٣ ساعات", PrayerCalc.duration(180));
        assertEquals("دقيقتين", PrayerCalc.duration(2));
        assertTrue("المدة طلعت بشكل ساعة: " + PrayerCalc.duration(80),
                !PrayerCalc.duration(80).contains(":"));
    }
}
