package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/** Adhkar and Quran screens, built from the verified content package in assets. */
public final class ContentScreens {

    private ContentScreens() {}

    private static View pageHeader(final Activity a, String title) {
        return pageHeader(a, title, null);
    }

    /** Same header, but hands the title view back so a tab can rename the screen. */
    private static View pageHeader(final Activity a, String title, TextView[] titleOut) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 4));

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.text(a, title, 22, Ui.GOLD, Ui.display(a));
        if (titleOut != null && titleOut.length > 0) titleOut[0] = t;
        top.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView chip = Ui.text(a, PrayerScheduler.city(a) + " ▾", 12, Ui.TEXT, Ui.body(a));
        chip.setBackground(Ui.rounded(a, Ui.CARD, 30, Ui.BORDER, 1));
        chip.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
        top.addView(chip);
        box.addView(top);
        return box;
    }

    private static View detailHeader(final Activity a, String title) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));

        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
        back.setOnClickListener(v -> {
            ViewGroup parent = (ViewGroup) box.getParent();
            if (parent != null) parent.setVisibility(View.GONE);
        });
        box.addView(back);

        TextView t = Ui.text(a, title, 19, Ui.TEXT, Ui.display(a));
        t.setPadding(Ui.dp(a, 8), 0, 0, 0);
        box.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return box;
    }

    private static ScrollView scroller(Activity a, View child) {
        ScrollView s = new ScrollView(a);
        s.setFillViewport(true);
        s.addView(child);
        return s;
    }

    // ------------------------------------------------------------------ adhkar

    public static View adhkarPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(pageHeader(a, "الأذكار"));

        final JSONArray sections = ContentUi.array(ContentUi.adhkar(a), "sections");
        ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return sections.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                JSONObject sec = sections.optJSONObject(i);
                String title = sec == null ? "" : sec.optString("title");
                int count = sec == null ? 0 : ContentUi.array(sec, "items").length();

                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, title, 17, Ui.TEXT, Ui.display(a)));
                TextView c = Ui.text(a, count + " ذكر", 12, Ui.GOLD, Ui.body(a));
                c.setPadding(0, Ui.dp(a, 4), 0, 0);
                card.addView(c);
                card.setOnClickListener(v -> openSection(host, i));
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    private static void openSection(FrameLayout host, int index) {
        Activity a = (Activity) host.getContext();
        JSONObject sec = ContentUi.array(ContentUi.adhkar(a), "sections").optJSONObject(index);
        if (sec == null) return;
        JSONArray items = ContentUi.array(sec, "items");

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Ui.BG);
        page.addView(detailHeader(a, sec.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 20));

        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;

            LinearLayout card = Ui.card(a, false);
            TextView text = Ui.text(a, item.optString("text"), 16, Ui.TEXT, Ui.body(a));
            text.setLineSpacing(Ui.dp(a, 5), 1f);
            card.addView(text);

            LinearLayout row = Ui.row(a);
            TextView ref = Ui.text(a, item.optString("reference"), 10, Ui.MUTED, Ui.body(a));
            ref.setMaxLines(3);
            row.addView(ref, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            final int target = Math.max(1, item.optInt("count", 1));
            final TextView counter = Ui.text(a, "0 / " + target, 13, Ui.GOLD, Ui.numbers(a));
            counter.setGravity(Gravity.CENTER);
            counter.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
            counter.setBackground(Ui.rounded(a, Ui.CARD_ALT, 20, Ui.BORDER, 1));
            final int[] taps = {0};
            counter.setOnClickListener(v -> {
                taps[0] = taps[0] >= target ? 0 : taps[0] + 1;
                counter.setText(taps[0] + " / " + target);
            });
            row.addView(counter);
            card.addView(row);

            body.addView(card, Ui.cardLp(a, 8));
        }

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
    }

    // ------------------------------------------------------------------- quran

    public static View quranPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        final TextView[] headerTitle = new TextView[1];
        page.addView(pageHeader(a, "القرآن", headerTitle));

        final LinearLayout content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout tabs = new LinearLayout(a);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 8));

        final TextView tabQuran = chipTab(a, "القرآن", true);
        final TextView tabHadith = chipTab(a, "الأحاديث", false);
        final TextView tabSources = chipTab(a, "المصادر", false);
        tabs.addView(tabQuran);
        tabs.addView(tabHadith);
        tabs.addView(tabSources);
        page.addView(tabs);

        final ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));

        final ScrollView sources = new ScrollView(a);
        sources.addView(sourcesBody(a));
        sources.setVisibility(View.GONE);

        content.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        content.addView(sources, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        page.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        tabQuran.setOnClickListener(v -> {
            if (headerTitle[0] != null) headerTitle[0].setText("القرآن");
            setTab(a, tabQuran, tabHadith, tabSources, 0);
            list.setVisibility(View.VISIBLE);
            sources.setVisibility(View.GONE);
            list.setAdapter(surahAdapter(a, host));
        });
        tabHadith.setOnClickListener(v -> {
            if (headerTitle[0] != null) headerTitle[0].setText("الأحاديث");
            setTab(a, tabQuran, tabHadith, tabSources, 1);
            list.setVisibility(View.VISIBLE);
            sources.setVisibility(View.GONE);
            list.setAdapter(hadithAdapter(a));
        });
        tabSources.setOnClickListener(v -> {
            if (headerTitle[0] != null) headerTitle[0].setText("المصادر");
            setTab(a, tabQuran, tabHadith, tabSources, 2);
            list.setVisibility(View.GONE);
            sources.setVisibility(View.VISIBLE);
        });

        list.setAdapter(surahAdapter(a, host));
        host.addView(page);
        return host;
    }

    /**
     * The sources page: the licence text as it came, laid out as a document.
     * Every line starts on the same right margin. A line that mixes Arabic with a Latin name or
     * a URL is broken into separate lines, one script each, because a mixed line is what makes
     * the spacing between the two scripts look wrong.
     */
    private static View sourcesBody(final Activity a) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 8), Ui.dp(a, 20), Ui.dp(a, 28));

        String raw = ContentUi.read(a, "content/sources-licenses.md");
        for (String line : raw.split("\n")) {
            String t = line.trim();
            if (t.isEmpty()) continue;
            if (t.startsWith("#")) continue;                 // the page header carries the title
            if (t.contains("جاهز للصق")) continue;             // note to the builder, not the reader
            boolean bullet = t.startsWith("- ") || t.startsWith("* ");
            if (bullet) t = t.substring(2).trim();
            t = t.replace("**", "");

            java.util.List<String[]> segs = scriptRuns(t);
            boolean first = true;
            for (String[] seg : segs) {
                boolean arabic = "ar".equals(seg[0]);
                // a comma left hanging at the seam of the two scripts reads as a typo
                String text = seg[1].trim().replaceAll("^[،,؛;]+", "").replaceAll("[،,؛;]+$", "");
                if (text.trim().isEmpty()) continue;
                TextView v = Ui.text(a, (first && bullet ? "• " : "") + text,
                        arabic ? 13.5f : 12.5f,
                        arabic ? Ui.TEXT : Ui.MUTED, Ui.body(a));
                v.setTextDirection(arabic ? View.TEXT_DIRECTION_RTL : View.TEXT_DIRECTION_LTR);
                v.setGravity(Gravity.RIGHT | Gravity.TOP);
                v.setLineSpacing(Ui.dp(a, 5), 1f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.topMargin = Ui.dp(a, first ? 10 : 3);
                box.addView(v, lp);
                first = false;
            }
        }
        return box;
    }

    /**
     * Splits a line into runs of Arabic words and runs of Latin words. Digits and punctuation
     * stay with the run they sit in, so only a real change of script starts a new line.
     */
    private static java.util.List<String[]> scriptRuns(String s) {
        java.util.List<String[]> out = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        String mode = null;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            String m;
            if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) m = "la";
            else if ((c >= 0x0620 && c <= 0x064A) || (c >= 0x066E && c <= 0x06D3)
                    || (c >= 0xFB50 && c <= 0xFDFF) || (c >= 0xFE70 && c <= 0xFEFF)) m = "ar";
            else m = null;                                   // digits, spaces and punctuation
            if (m == null) {
                cur.append(c);
                continue;
            }
            if (mode != null && !mode.equals(m)) {
                out.add(new String[]{mode, cur.toString()});
                cur = new StringBuilder();
            }
            mode = m;
            cur.append(c);
        }
        if (cur.length() > 0) out.add(new String[]{mode == null ? "ar" : mode, cur.toString()});
        return out;
    }

    private static TextView chipTab(final Activity a, String label, boolean active) {
        TextView t = Ui.text(a, label, 13, active ? Ui.BG : Ui.TEXT, Ui.body(a));
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 8));
        t.setBackground(active
                ? Ui.rounded(a, Ui.GOLD, 20)
                : Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(a, 8));
        t.setLayoutParams(lp);
        return t;
    }

    private static void setTab(Activity a, TextView q, TextView h, TextView s, int active) {
        TextView[] all = {q, h, s};
        for (int i = 0; i < all.length; i++) {
            boolean on = i == active;
            all[i].setTextColor(on ? Ui.BG : Ui.TEXT);
            all[i].setBackground(on
                    ? Ui.rounded(a, Ui.GOLD, 20)
                    : Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        }
    }

    private static BaseAdapter surahAdapter(final Activity a, final FrameLayout host) {
        final JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");
        return new BaseAdapter() {
            @Override public int getCount() { return surahs.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                JSONObject s = surahs.optJSONObject(i);
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(Ui.rounded(a, Ui.CARD, 14, Ui.BORDER, 1));
                row.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12));

                TextView n = Ui.text(a, String.valueOf(s == null ? 0 : s.optInt("number")),
                        13, Ui.GOLD, Ui.numbers(a));
                n.setGravity(Gravity.CENTER);
                n.setBackground(Ui.rounded(a, Ui.CARD_ALT, 20, Ui.BORDER, 1));
                n.setWidth(Ui.dp(a, 34));
                row.addView(n);

                TextView name = Ui.text(a, s == null ? "" : s.optString("name"), 17, Ui.TEXT, Ui.display(a));
                name.setPadding(Ui.dp(a, 12), 0, 0, 0);
                row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                row.addView(Ui.text(a, (s == null ? "" : s.optString("ayah_count")) + " آية",
                        11, Ui.MUTED, Ui.body(a)));

                row.setOnClickListener(v -> openSurah(host, i));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = Ui.dp(a, 6);
                row.setLayoutParams(lp);
                return row;
            }
        };
    }

    private static BaseAdapter hadithAdapter(final Activity a) {
        final JSONArray hadiths = ContentUi.array(ContentUi.hadiths(a), "hadiths");
        return new BaseAdapter() {
            @Override public int getCount() { return hadiths.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                JSONObject h = hadiths.optJSONObject(i);
                LinearLayout card = Ui.card(a, false);

                String head = h == null ? "" : h.optString("collection") + " • " + h.optString("number");
                card.addView(Ui.text(a, head, 12, Ui.GOLD, Ui.body(a)));

                TextView text = Ui.text(a, h == null ? "" : h.optString("text"), 14, Ui.TEXT, Ui.body(a));
                text.setLineSpacing(Ui.dp(a, 4), 1f);
                text.setPadding(0, Ui.dp(a, 6), 0, 0);
                card.addView(text);

                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        };
    }

    private static void openSurah(FrameLayout host, int index) {
        final Activity a = (Activity) host.getContext();
        JSONObject surah = ContentUi.array(ContentUi.quran(a), "surahs").optJSONObject(index);
        if (surah == null) return;
        final String name = surah.optString("name");
        JSONArray ayahs = ContentUi.array(surah, "ayahs");

        PrayerScheduler.prefs(a).edit().putInt("quran_last_surah", index).apply();

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Ui.BG);
        page.addView(detailHeader(a, name + " — " + ayahs.length() + " آية"));

        Typeface quranFont;
        try {
            quranFont = Typeface.createFromAsset(a.getAssets(), "fonts/AmiriQuran.ttf");
        } catch (Exception e) {
            quranFont = Ui.body(a);
        }

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 18), 0, Ui.dp(a, 18), Ui.dp(a, 24));

        for (int i = 0; i < ayahs.length(); i++) {
            JSONObject ayah = ayahs.optJSONObject(i);
            if (ayah == null) continue;
            final String text = ayah.optString("text");
            final int ayahNumber = ayah.optInt("number");

            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 8));

            TextView t = Ui.text(a, text, 22, Ui.TEXT, quranFont);
            t.setLineSpacing(Ui.dp(a, 12), 1f);
            row.addView(t);

            TextView marker = Ui.text(a, "﴿" + ayahNumber + "﴾", 12, Ui.GOLD, Ui.numbers(a));
            marker.setGravity(Gravity.CENTER);
            marker.setPadding(0, Ui.dp(a, 4), 0, 0);
            row.addView(marker);

            row.setOnLongClickListener(v -> {
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("text/plain");
                share.putExtra(Intent.EXTRA_TEXT, text + "\n\nسورة " + name + " — الآية " + ayahNumber);
                a.startActivity(Intent.createChooser(share, "مشاركة الآية"));
                return true;
            });
            body.addView(row);
        }

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
    }
}
