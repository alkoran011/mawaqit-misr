package com.alkoran.mawaqit;

/** Egyptian cities with coordinates. Everything is computed on the device; no network. */
public final class Cities {

    public static final String[] NAMES = {
        "القاهرة", "الجيزة", "الإسكندرية", "المنصورة", "طنطا", "الزقازيق", "بنها", "شبين الكوم",
        "دمنهور", "كفر الشيخ", "دمياط", "بورسعيد", "الإسماعيلية", "السويس", "الفيوم", "بني سويف",
        "المنيا", "أسيوط", "سوهاج", "قنا", "الأقصر", "أسوان", "الغردقة", "شرم الشيخ",
        "مرسى مطروح", "العريش", "الخارجة", "ميت غمر"
    };

    public static final double[][] COORDS = {
        {30.0444, 31.2357}, {30.0131, 31.2089}, {31.2001, 29.9187}, {31.0409, 31.3785},
        {30.7865, 31.0004}, {30.5877, 31.5020}, {30.4667, 31.1833}, {30.5503, 31.0099},
        {31.0341, 30.4682}, {31.1107, 30.9388}, {31.4165, 31.8133}, {31.2653, 32.3019},
        {30.5965, 32.2715}, {29.9668, 32.5498}, {29.3084, 30.8428}, {29.0661, 31.0994},
        {28.1099, 30.7503}, {27.1809, 31.1837}, {26.5569, 31.6948}, {26.1551, 32.7160},
        {25.6872, 32.6396}, {24.0889, 32.8998}, {27.2579, 33.8116}, {27.9158, 34.3300},
        {31.3543, 27.2373}, {31.1316, 33.7984}, {25.4514, 30.5464}, {30.7167, 31.2500}
    };

    /** Closest known city to a coordinate, by plain squared distance (good enough for a label). */
    public static int nearest(double lat, double lon) {
        int best = 0;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < COORDS.length; i++) {
            double dLat = COORDS[i][0] - lat;
            double dLon = (COORDS[i][1] - lon) * Math.cos(Math.toRadians(lat));
            double d = dLat * dLat + dLon * dLon;
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }

    private Cities() {}
}
