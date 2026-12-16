package com.alkoran.mawaqit;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * فهرس القرآن: أول شاشة في تاب القرآن. عرض السورة، عرض الجزء، أدعية من القرآن،
 * آية من القرآن، التسبيح، وزرار «تكمل من صفحة كذا» لو فيه صفحة محفوظة.
 */
public final class QuranHub {

    private QuranHub() {}

    public static View create(final Activity a, final FrameLayout host) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 6));
        head.addView(Ui.text(a, "القرآن", 22, Ui.GOLD, Ui.display(a)));
        TextView sub = Ui.text(a, "المصحف كامل، وبتفتح من حيث ما وقفت", 11, Ui.MUTED, Ui.body(a));
        sub.setPadding(0, Ui.dp(a, 4), 0, 0);
        head.addView(sub);
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 16), Ui.dp(a, 72));

        // تكمل من صفحة …
        if (QuranReader.hasSaved(a)) {
            final int saved = QuranReader.lastPage(a);
            LinearLayout resume = Ui.card(a, true);
            resume.setOrientation(LinearLayout.HORIZONTAL);
            resume.setGravity(Gravity.CENTER_VERTICAL);
            Ui.rtl(resume);
            TextView t = Ui.text(a, "تكمل من صفحة " + Mushaf.arabic(saved), 16, Ui.GOLD, Ui.display(a));
            resume.addView(t, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView go = Ui.text(a, "افتح", 12, Ui.TEXT, Ui.body(a));
            go.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
            go.setBackground(Ui.rounded(a, Ui.CARD_ALT, 20, Ui.GOLD_DEEP, 1));
            resume.addView(go);
            resume.setOnClickListener(v -> openMushaf(a, host, saved));
            body.addView(resume, Ui.cardLp(a, 12));
        }

        // عرض السورة
        body.addView(bigCard(a, "عرض السورة", "١١٤ سورة بالترتيب والمصاحف", MiniIcon.BOOK,
                v -> hostPush(a, host, surahList(a, host))), Ui.cardLp(a, 10));

        // عرض الجزء
        body.addView(bigCard(a, "عرض الجزء", "٣٠ جزءًا، كل جزء يفتح على أول صفحة فيه", MiniIcon.MUTTON,
                v -> hostPush(a, host, juzList(a, host))), Ui.cardLp(a, 10));

        // أدعية من القرآن
        body.addView(bigCard(a, "أدعية من القرآن",
                Mushaf.arabic(QuranDuasScreen.items(a).length()) + " دعاءً بنصه ومرجعه",
                MiniIcon.QURANDUA,
                v -> {
                    if (a instanceof MainActivity) ((MainActivity) a).showPage(21);
                }), Ui.cardLp(a, 10));

        // آية من القرآن
        body.addView(bigCard(a, "آية من القرآن", "آية عشوائية بنصها ومرجعها", MiniIcon.STAR,
                v -> hostPush(a, host, randomAyah(a, host))), Ui.cardLp(a, 10));

        // العلامات
        body.addView(bigCard(a, "العلامات", "الآيات اللي علّمتها في المصحف", MiniIcon.CHECK,
                v -> hostPush(a, host, marksPage(a, host))), Ui.cardLp(a, 10));

        // التسبيح
        body.addView(bigCard(a, "التسبيح", "نفس السبحة اللي على الرئيسية", MiniIcon.BEADS,
                v -> {
                    if (a instanceof MainActivity) ((MainActivity) a).showPage(5);
                }), Ui.cardLp(a, 10));

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private static View bigCard(Activity a, String title, String sub, int icon, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        card.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 14));
        Ui.rtl(card);

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(Ui.text(a, title, 17, Ui.TEXT, Ui.display(a)));
        TextView s = Ui.text(a, sub, 11, Ui.MUTED, Ui.body(a));
        s.setPadding(0, Ui.dp(a, 3), 0, 0);
        col.addView(s);
        card.addView(col, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        MiniIcon ic = new MiniIcon(a, icon);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(a, 26), Ui.dp(a, 26));
        ilp.setMarginStart(Ui.dp(a, 12));
        card.addView(ic, ilp);
        card.setOnClickListener(click);
        return card;
    }

    private static void hostPush(final Activity a, final FrameLayout host, View child) {
        host.removeAllViews();
        host.addView(child);
    }

    static void openMushaf(final Activity a, final FrameLayout host, int page) {
        // لو فيه حدود مختارة قبل كده، بنفضل جواها لحد ما المستخدم يختار غيرها من الفهرس
        int p = page;
        if (QuranReader.hasScope(a)) {
            p = Math.max(QuranReader.scopeFirst(a), Math.min(QuranReader.scopeLast(a), page));
        }
        QuranReader.setLastPage(a, p);
        host.removeAllViews();
        host.addView(MushafScreen.create(a, () -> hostPush(a, host, create(a, host))));
    }

    /** فتح المصحف على صفحة جوه حدود مختارة (جزء أو سورة). */
    static void openMushaf(final Activity a, final FrameLayout host, int page,
                           int first, int last, String label) {
        QuranReader.setScope(a, first, last, label);
        QuranReader.setLastPage(a, Math.max(first, Math.min(last, page)));
        host.removeAllViews();
        host.addView(MushafScreen.create(a, () -> hostPush(a, host, create(a, host))));
    }

    /** نفس الفتح، ومعاه حدود الآيات: "s:110" سورة، "j:8" جزء. */
    static void openMushaf(final Activity a, final FrameLayout host, int page,
                           int first, int last, String label, String key) {
        QuranReader.setScope(a, first, last, label);
        setAyahScope(a, key);
        QuranReader.setLastPage(a, Math.max(first, Math.min(last, page)));
        host.removeAllViews();
        host.addView(MushafScreen.create(a, () -> hostPush(a, host, create(a, host))));
    }

    /** حدود الآيات بتتحدد من البيانات: السورة من عدد آياتها، والجزء من بدايات الأحزاب. */
    private static void setAyahScope(Activity a, String key) {
        if (key == null || key.length() < 3) return;
        try {
            if (key.startsWith("s:")) {
                int surah = Integer.parseInt(key.substring(2));
                int n = Mushaf.ayahCount(a, surah);
                if (n > 0) QuranReader.setAyahScope(a, surah, 1, surah, n);
            } else if (key.startsWith("j:")) {
                int juz = Integer.parseInt(key.substring(2));
                int[] start = Mushaf.juzStart(a, juz);
                int[] end = Mushaf.juzEnd(a, juz);
                if (start != null && end != null) {
                    QuranReader.setAyahScope(a, start[0], start[1], end[0], end[1]);
                }
            }
        } catch (NumberFormatException e) {
            // مفتاح مش مفهوم: بنسيب الحدود على مستوى الصفحات زي ما كانت
        }
    }

    private static View listPage(final Activity a, final FrameLayout host, String title,
                                 List<String> labels, final List<Integer> pages,
                                 final List<Integer> lasts, final List<String> scopes,
                                 final List<String> keys) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        Ui.rtl(head);
        TextView back = Ui.text(a, "رجوع", 12, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
        back.setBackground(Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        back.setOnClickListener(v -> hostPush(a, host, create(a, host)));
        head.addView(back);
        TextView t = Ui.text(a, title, 18, Ui.GOLD, Ui.display(a));
        t.setGravity(Gravity.END);
        head.addView(t, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 72));

        for (int i = 0; i < labels.size(); i++) {
            final int pageNo = pages.get(i);
            final int idx = i;
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.rounded(a, Ui.CARD, 14, Ui.BORDER, 1));
            row.setPadding(Ui.dp(a, 14), Ui.dp(a, 11), Ui.dp(a, 14), Ui.dp(a, 11));
            Ui.rtl(row);
            TextView label = Ui.text(a, labels.get(i), 15, Ui.TEXT, Ui.body(a));
            row.addView(label, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView pg = Ui.text(a, "صفحة " + Mushaf.arabic(pageNo), 11, Ui.MUTED, Ui.body(a));
            row.addView(pg);
            row.setOnClickListener(v -> openMushaf(a, host, pageNo,
                    pageNo, lasts.get(idx), scopes.get(idx), keys.get(idx)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(a, 6);
            body.addView(row, lp);
        }

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    static View surahList(Activity a, FrameLayout host) {
        List<String> labels = new ArrayList<>();
        List<Integer> pages = new ArrayList<>();
        JSONArray list = ContentUi.array(ContentUi.quran(a), "surahs");
        List<Integer> lasts = new ArrayList<>();
        List<String> scopes = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject s = list.optJSONObject(i);
            int ayahs = ContentUi.array(s, "ayahs").length();
            labels.add(Mushaf.arabic(i + 1) + ". " + s.optString("name")
                    + " — " + Mushaf.arabic(ayahs) + " آية");
            int first = Mushaf.pageOfSurah(a, i + 1);
            // آخر صفحة = صفحة آخر آية في السورة. لو حسبناها كـ«الصفحة اللي قبل بداية
            // السورة اللي بعدها»، بنقطّع آخر آية لما السورة اللي بعدها تبدأ في نفس الصفحة.
            int lastPage = Mushaf.pageOfAyah(a, i + 1, Math.max(1, ayahs));
            int last = lastPage > 0 ? Math.max(first, lastPage) : Mushaf.PAGES;
            pages.add(first);
            lasts.add(last);
            scopes.add("سورة " + s.optString("name"));
            keys.add("s:" + (i + 1));
        }
        return listPage(a, host, "عرض السورة", labels, pages, lasts, scopes, keys);
    }

    static View juzList(Activity a, FrameLayout host) {
        List<String> labels = new ArrayList<>();
        List<Integer> pages = new ArrayList<>();
        int seen = 0;
        List<Integer> firsts = new ArrayList<>();
        for (int p = 1; p <= Mushaf.PAGES; p++) {
            Mushaf.Page pg = Mushaf.page(a, p);
            if (pg.juz > seen) {
                seen = pg.juz;
                labels.add("الجزء " + Mushaf.arabic(seen));
                pages.add(p);
                firsts.add(p);
            }
            if (seen >= 30) break;
        }
        // آخر صفحة في الجزء = اللي قبل أول صفحة في الجزء اللي بعده
        List<Integer> lasts = new ArrayList<>();
        List<String> scopes = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        for (int i = 0; i < firsts.size(); i++) {
            int last = (i + 1 < firsts.size())
                    ? Math.max(firsts.get(i), firsts.get(i + 1) - 1)
                    : Mushaf.PAGES;
            lasts.add(last);
            scopes.add(labels.get(i));
            keys.add("j:" + (i + 1));
        }
        return listPage(a, host, "عرض الجزء", labels, pages, lasts, scopes, keys);
    }

    /** العلامات: الآية اللي علّمها المستخدم من جوه المصحف. */
    static View marksPage(final Activity a, final FrameLayout host) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        Ui.rtl(head);
        TextView back = Ui.text(a, "رجوع", 12, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
        back.setBackground(Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        back.setOnClickListener(v -> hostPush(a, host, create(a, host)));
        head.addView(back);
        TextView t = Ui.text(a, "العلامات", 18, Ui.GOLD, Ui.display(a));
        t.setGravity(Gravity.END);
        head.addView(t, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(head);

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 20));

        String mark = QuranReader.mark(a);
        if (mark == null) {
            body.addView(Ui.emptyState(a, "مفيش علامات لسه",
                    "علّم آية من جوه المصحف وهتلاقيها هنا"), Ui.cardLp(a, 10));
        } else {
            final int pageNo = QuranReader.markPage(a);
            LinearLayout card = Ui.card(a, true);
            TextView label = Ui.text(a, QuranReader.markLabel(a), 18, Ui.GOLD, Ui.display(a));
            card.addView(label);
            String text = QuranReader.ayahTextForDisplay(a, mark);
            if (text != null && !text.isEmpty()) {
                android.graphics.Typeface quran;
                try {
                    quran = android.graphics.Typeface.createFromAsset(a.getAssets(), "fonts/AmiriQuran.ttf");
                } catch (Throwable e) {
                    quran = Ui.display(a);
                }
                TextView ay = Ui.text(a, text, 18, Ui.TEXT, quran);
                ay.setPadding(0, Ui.dp(a, 10), 0, 0);
                ay.setLineSpacing(Ui.dp(a, 7), 1f);
                card.addView(ay);
            }
            TextView open = Ui.text(a, "افتح صفحة " + Mushaf.arabic(pageNo), 12, Ui.TEXT, Ui.body(a));
            open.setGravity(Gravity.CENTER);
            open.setPadding(0, Ui.dp(a, 12), 0, 0);
            card.addView(open);
            // العلامة مقصد صريح: بنشيل حدود الجزء/السورة عشان تفتح صفحتها هي
            card.setOnClickListener(v -> {
                QuranReader.clearScope(a);
                openMushaf(a, host, pageNo);
            });
            body.addView(card, Ui.cardLp(a, 10));
        }

        page.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    static View randomAyah(Activity a, FrameLayout host) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));
        Ui.rtl(head);
        TextView back = Ui.text(a, "رجوع", 12, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
        back.setBackground(Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        back.setOnClickListener(v -> hostPush(a, host, create(a, host)));
        head.addView(back);
        TextView t = Ui.text(a, "آية من القرآن", 18, Ui.GOLD, Ui.display(a));
        t.setGravity(Gravity.END);
        head.addView(t, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(head);

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 20));

        JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");
        Random rnd = new Random();
        int si = rnd.nextInt(surahs.length());
        JSONObject s = surahs.optJSONObject(si);
        JSONArray ayahs = ContentUi.array(s, "ayahs");
        int ai = rnd.nextInt(Math.max(1, ayahs.length()));
        JSONObject ay = ayahs.optJSONObject(ai);

        LinearLayout card = Ui.card(a, true);
        android.graphics.Typeface quran;
        try {
            quran = android.graphics.Typeface.createFromAsset(a.getAssets(), "fonts/AmiriQuran.ttf");
        } catch (Throwable e) {
            quran = Ui.display(a);
        }
        TextView text = Ui.text(a, ay == null ? "" : ay.optString("text"), 21, Ui.TEXT, quran);
        text.setGravity(Gravity.START);
        text.setLineSpacing(Ui.dp(a, 9), 1f);
        card.addView(text);
        TextView ref = Ui.text(a, "سورة " + s.optString("name") + " — الآية "
                + Mushaf.arabic(ai + 1), 12, Ui.GOLD_DEEP, Ui.body(a));
        ref.setPadding(0, Ui.dp(a, 12), 0, 0);
        card.addView(ref);
        body.addView(card, Ui.cardLp(a, 12));

        TextView again = Ui.text(a, "آية تانية", 13, Ui.GOLD, Ui.body(a));
        again.setGravity(Gravity.CENTER);
        again.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 12));
        again.setBackground(Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        again.setOnClickListener(v -> hostPush(a, host, randomAyah(a, host)));
        body.addView(again);

        page.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }
}
