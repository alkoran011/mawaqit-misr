package com.alkoran.mawaqit;

/** Zakat arithmetic, kept away from the screen so it can be tested on its own. */
public final class Zakat {

    public static final double RATE = 0.025;      // 2.5%
    public static final double NISAB_GOLD_G = 85.0;
    public static final double NISAB_SILVER_G = 595.0;

    private Zakat() {}

    /** Value of gold held, from its karat and the price of one gram of 24k gold. */
    public static double goldValue(double grams, int karat, double price24) {
        if (grams <= 0 || price24 <= 0) return 0;
        double purity = Math.max(0, Math.min(24, karat)) / 24.0;
        return grams * purity * price24;
    }

    public static double silverValue(double grams, double pricePerGram) {
        if (grams <= 0 || pricePerGram <= 0) return 0;
        return grams * pricePerGram;
    }

    public static double total(double cash, double goldValue, double silverValue,
                               double stocks, double goods, double receivables) {
        double t = cash + goldValue + silverValue + stocks + goods + receivables;
        return t < 0 ? 0 : t;
    }

    /** The nisab in money, using the metal the user picked. */
    public static double nisab(boolean byGold, double goldGramPrice24, double silverGramPrice) {
        return byGold ? NISAB_GOLD_G * goldGramPrice24 : NISAB_SILVER_G * silverGramPrice;
    }

    /** 2.5% once the total has reached the nisab and a lunar year has passed over it. */
    public static double due(double total, double nisab, boolean hawlPassed) {
        if (nisab <= 0) return 0;
        if (total < nisab) return 0;
        if (!hawlPassed) return 0;
        return total * RATE;
    }

    public static boolean reachedNisab(double total, double nisab) {
        return nisab > 0 && total >= nisab;
    }
}
