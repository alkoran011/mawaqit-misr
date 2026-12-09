package com.alkoran.mawaqit;

public final class PrayerCalc {
    public static final int FAJR = 0, SUNRISE = 1, DHUHR = 2, ASR = 3, MAGHRIB = 4, ISHA = 5;

    /** Calculation methods offered in the app. Index 0 is the default (Egypt). */
    public static final String[] METHOD_NAMES = {
        "الهيئة المصرية العامة للمساحة",
        "رابطة العالم الإسلامي",
        "أم القرى (مكة المكرمة)",
        "جامعة العلوم الإسلامية بكراتشي",
        "أمريكا الشمالية (ISNA)"
    };
    private static final double[] FAJR_ANGLE = {19.5, 18.0, 18.5, 18.0, 15.0};
    private static final double[] ISHA_ANGLE = {17.5, 17.0, 0.0, 18.0, 15.0};
    /** Isha as minutes after maghrib; used when the method has no isha angle. */
    private static final int[] ISHA_INTERVAL = {0, 0, 90, 0, 0};

    private static double rad(double d) { return Math.toRadians(d); }
    private static double deg(double r) { return Math.toDegrees(r); }
    private static double mod(double a, double b) { return a - b * Math.floor(a / b); }

    private static double julianDay(int y, int m, int d) {
        if (m <= 2) { y -= 1; m += 12; }
        double A = Math.floor(y / 100.0);
        double B = 2 - A + Math.floor(A / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + B - 1524.5;
    }

    public static double[] times(int year, int month, int day, double lat, double lon, double tzHours) {
        return times(year, month, day, lat, lon, tzHours, 0);
    }

    /** Local times in minutes after midnight, index by FAJR..ISHA. */
    public static double[] times(int year, int month, int day, double lat, double lon,
                                 double tzHours, int method) {
        int m = Math.max(0, Math.min(METHOD_NAMES.length - 1, method));
        double fajrAngle = FAJR_ANGLE[m];
        double ishaAngle = ISHA_ANGLE[m];
        int ishaGap = ISHA_INTERVAL[m];

        double jd = julianDay(year, month, day) - lon / 360.0;
        double t = (jd - 2451545.0) / 36525.0;

        double L0 = mod(280.46646 + t * (36000.76983 + t * 0.0003032), 360.0);
        double M = 357.52911 + t * (35999.05029 - 0.0001537 * t);
        double e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t);
        double C = Math.sin(rad(M)) * (1.914602 - t * (0.004817 + 0.000014 * t))
                 + Math.sin(rad(2 * M)) * (0.019993 - t * 0.000101)
                 + Math.sin(rad(3 * M)) * 0.000289;
        double trueLong = L0 + C;
        double omega = 125.04 - 1934.136 * t;
        double lambda = trueLong - 0.00569 - 0.00478 * Math.sin(rad(omega));
        double eps0 = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0;
        double eps = eps0 + 0.00256 * Math.cos(rad(omega));
        double decl = deg(Math.asin(Math.sin(rad(eps)) * Math.sin(rad(lambda))));

        double y = Math.tan(rad(eps / 2.0));
        y = y * y;
        double eqTime = 4.0 * deg(y * Math.sin(2 * rad(L0))
                - 2 * e * Math.sin(rad(M))
                + 4 * e * y * Math.sin(rad(M)) * Math.cos(2 * rad(L0))
                - 0.5 * y * y * Math.sin(4 * rad(L0))
                - 1.25 * e * e * Math.sin(2 * rad(M)));

        double noonUT = 720.0 - 4.0 * lon - eqTime;          // minutes UT
        double noonLocal = noonUT + tzHours * 60.0;          // minutes local

        double hAsr = deg(Math.atan(1.0 / (1.0 + Math.tan(rad(Math.abs(lat - decl))))));

        double[] out = new double[6];
        out[FAJR]    = noonLocal - 4.0 * hourAngle(-fajrAngle, lat, decl);
        out[SUNRISE] = noonLocal - 4.0 * hourAngle(-0.833, lat, decl);
        out[DHUHR]   = noonLocal;
        out[ASR]     = noonLocal + 4.0 * hourAngle(hAsr, lat, decl);
        out[MAGHRIB] = noonLocal + 4.0 * hourAngle(-0.833, lat, decl);
        out[ISHA]    = ishaAngle > 0.0
                ? noonLocal + 4.0 * hourAngle(-ishaAngle, lat, decl)
                : out[MAGHRIB] + ishaGap;
        return out;
    }

    private static double hourAngle(double altitude, double lat, double decl) {
        double c = (Math.sin(rad(altitude)) - Math.sin(rad(lat)) * Math.sin(rad(decl)))
                 / (Math.cos(rad(lat)) * Math.cos(rad(decl)));
        c = Math.max(-1.0, Math.min(1.0, c));
        return deg(Math.acos(c));
    }

    /** وقت بالساعة ١٢ ساعة مع «ص»/«م» بأرقام عربية: «٥:١٢ ص». */
    public static String hhmm(double minutes) {
        int total = (int) Math.round(mod(minutes, 1440.0));
        if (total >= 1440) total -= 1440;
        int h24 = total / 60;
        int m = total % 60;
        int h12 = h24 % 12;
        if (h12 == 0) h12 = 12;
        return arabic(h12 + ":" + (m < 10 ? "0" + m : String.valueOf(m)))
                + (h24 < 12 ? " ص" : " م");
    }

    /** نفس الصيغة لوقت جاهز بالمللي ثانية، بتوقيت الجهاز. */
    public static String clockOf(long epochMillis) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(epochMillis);
        return clockOf(c);
    }

    /** نفس الصيغة لوقت جاهز في تقويم معيّن (بتوقيته هو). */
    public static String clockOf(java.util.Calendar c) {
        return hhmm(c.get(java.util.Calendar.HOUR_OF_DAY) * 60
                + c.get(java.util.Calendar.MINUTE));
    }

    /** مدة بالساعات والدقايق بالكلام العربي — مش بصيغة ساعة، عشان ما تتلخبطش مع الوقت. */
    public static String duration(double minutes) {
        int total = Math.max(0, (int) Math.round(minutes));
        if (total < 1) return "أقل من دقيقة";
        int h = total / 60;
        int m = total % 60;
        if (h == 0) return unit(m, "دقيقة", "دقيقتين", "دقائق", "دقيقة");
        if (m == 0) return unit(h, "ساعة", "ساعتين", "ساعات", "ساعة");
        return unit(h, "ساعة", "ساعتين", "ساعات", "ساعة") + " و"
                + unit(m, "دقيقة", "دقيقتين", "دقائق", "دقيقة");
    }

    private static String unit(int n, String one, String two, String few, String many) {
        if (n == 1) return one;
        if (n == 2) return two;
        if (n >= 3 && n <= 10) return arabic(String.valueOf(n)) + " " + few;
        return arabic(String.valueOf(n)) + " " + many;
    }

    /** أرقام عربية-هندية. */
    static String arabic(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            b.append(ch >= '0' && ch <= '9' ? (char) ('\u0660' + (ch - '0')) : ch);
        }
        return b.toString();
    }
}
