package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;

/**
 * وردك اليومي: هدف صفحات بيتحدده المستخدم، تيك لأذكار الصباح والمساء،
 * والعدّاد بيمشي يوم بيوم على الجهاز. مفيش أي محتوى ديني هنا — ده تتبّع بس.
 */
public final class WirdScreen {

    private static final String GOAL = "wird_goal";
    private static final String PAGES = "wird_pages_";
    private static final String DONE = "wird_done_";
    private static final String STREAK_DAYS = "wird_days";

    private WirdScreen() {}

    private static SharedPreferences p(Activity a) {
        return PrayerScheduler.prefs(a);
    }

    public static int goal(Activity a) {
        int g = p(a).getInt(GOAL, 1);
        return g < 1 ? 1 : Math.min(20, g);
    }

    static void setGoal(Activity a, int g) {
        p(a).edit().putInt(GOAL, Math.max(1, Math.min(20, g))).apply();
    }

    public static int pagesToday(Activity a) {
        return p(a).getInt(PAGES + LocalDate.now(), 0);
    }

    static void setPagesToday(Activity a, int n) {
        p(a).edit().putInt(PAGES + LocalDate.now(), Math.max(0, n)).apply();
    }

    public static boolean morningDone(Activity a) {
        return p(a).getBoolean(DONE + LocalDate.now() + "_m", false);
    }

    public static boolean eveningDone(Activity a) {
        return p(a).getBoolean(DONE + LocalDate.now() + "_e", false);
    }

    static void setAdhkar(Activity a, boolean morning, boolean on) {
        p(a).edit().putBoolean(DONE + LocalDate.now() + (morning ? "_m" : "_e"), on).apply();
    }

    /** اليوم خلص لما الصفحات توصل الهدف والأذكار الاتنين متعلمة. */
    public static boolean todayComplete(Activity a) {
        return pagesToday(a) >= goal(a) && morningDone(a) && eveningDone(a);
    }

    /** عدد الأيام المتتابعة اللي خلصت، وآخرها النهاردة أو إمبارح. */
    public static int streak(Activity a) {
        int n = 0;
        LocalDate d = LocalDate.now();
        if (!completeOn(a, d)) d = d.minusDays(1);
        while (completeOn(a, d)) {
            n++;
            d = d.minusDays(1);
        }
        return n;
    }

    private static boolean completeOn(Activity a, LocalDate d) {
        return p(a).getInt(PAGES + d, 0) >= goal(a)
                && p(a).getBoolean(DONE + d + "_m", false)
                && p(a).getBoolean(DONE + d + "_e", false);
    }

    public static View create(final Activity a) {
        final LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 6));
        head.addView(Ui.text(a, "وردك اليومي", 22, Ui.GOLD, Ui.display(a)));
        TextView sub = Ui.text(a, "هدفك من القرآن وأذكارك، ويتحفظ يوم بيوم", 11, Ui.MUTED, Ui.body(a));
        sub.setPadding(0, Ui.dp(a, 4), 0, 0);
        head.addView(sub);
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        final LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 16), Ui.dp(a, 72));
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        paint(a, body);
        return page;
    }

    private static void paint(final Activity a, final LinearLayout body) {
        body.removeAllViews();

        // الهدف
        LinearLayout goalCard = Ui.card(a, false);
        LinearLayout goalRow = new LinearLayout(a);
        goalRow.setOrientation(LinearLayout.HORIZONTAL);
        goalRow.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(goalRow);
        TextView goalText = Ui.text(a, "هدفك: " + Mushaf.arabic(goal(a)) + " صفحة في اليوم",
                14, Ui.TEXT, Ui.body(a));
        goalRow.addView(goalText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView minus = Ui.text(a, "−", 20, Ui.GOLD, Ui.body(a));
        minus.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), 0);
        minus.setOnClickListener(v -> {
            setGoal(a, goal(a) - 1);
            paint(a, body);
        });
        TextView plus = Ui.text(a, "+", 20, Ui.GOLD, Ui.body(a));
        plus.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), 0);
        plus.setOnClickListener(v -> {
            setGoal(a, goal(a) + 1);
            paint(a, body);
        });
        goalRow.addView(minus);
        goalRow.addView(plus);
        goalCard.addView(goalRow);
        body.addView(goalCard, Ui.cardLp(a, 10));

        // التقدم
        LinearLayout progCard = Ui.card(a, false);
        TextView prog = Ui.text(a, "قرأت النهاردة " + Mushaf.arabic(pagesToday(a))
                + " من " + Mushaf.arabic(goal(a)) + " صفحة", 14, Ui.TEXT, Ui.body(a));
        progCard.addView(prog);
        TextView addPage = Ui.text(a, "+ صفحة", 13, Ui.GOLD, Ui.body(a));
        addPage.setGravity(Gravity.CENTER);
        addPage.setPadding(0, Ui.dp(a, 10), 0, 0);
        addPage.setOnClickListener(v -> {
            setPagesToday(a, pagesToday(a) + 1);
            paint(a, body);
        });
        progCard.addView(addPage);
        body.addView(progCard, Ui.cardLp(a, 10));

        // الأذكار
        body.addView(tickRow(a, body, "أذكار الصباح", morningDone(a), true));
        body.addView(tickRow(a, body, "أذكار المساء", eveningDone(a), false));

        // الحالة
        LinearLayout stateCard = Ui.card(a, todayComplete(a));
        TextView state = Ui.text(a, todayComplete(a)
                ? "خلصت وردك النهاردة 🤍"
                : "لسه ما خلصتهاش النهاردة", 14, todayComplete(a) ? Ui.GOLD : Ui.TEXT, Ui.display(a));
        stateCard.addView(state);
        TextView streakLine = Ui.text(a, "أيام متتابعة: " + Mushaf.arabic(streak(a)), 12, Ui.MUTED, Ui.body(a));
        streakLine.setPadding(0, Ui.dp(a, 6), 0, 0);
        stateCard.addView(streakLine);
        TextView hint = Ui.text(a, "اليوم بيتحسب لما تكمل صفحاتك وأذكار الصباح والمساء", 10, Ui.MUTED, Ui.body(a));
        hint.setPadding(0, Ui.dp(a, 8), 0, 0);
        stateCard.addView(hint);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(a, 4);
        body.addView(stateCard, slp);
    }

    private static View tickRow(final Activity a, final LinearLayout body, String label,
                                boolean on, final boolean morning) {
        LinearLayout row = Ui.card(a, false);
        LinearLayout line = new LinearLayout(a);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(line);
        TextView t = Ui.text(a, label, 14, Ui.TEXT, Ui.body(a));
        line.addView(t, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tick = Ui.text(a, on ? "✓" : "○", 16, on ? Ui.GREEN : Ui.MUTED, Ui.body(a));
        line.addView(tick);
        row.addView(line);
        row.setOnClickListener(v -> {
            setAdhkar(a, morning, !(morning ? morningDone(a) : eveningDone(a)));
            paint(a, body);
        });
        LinearLayout.LayoutParams lp = Ui.cardLp(a, 8);
        row.setLayoutParams(lp);
        return row;
    }
}
