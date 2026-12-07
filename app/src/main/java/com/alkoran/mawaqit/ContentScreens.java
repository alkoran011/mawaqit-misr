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
        Ui.rtl(box);
        box.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 4));

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6));
        back.setOnClickListener(v -> {
            if (a instanceof MainActivity) ((MainActivity) a).showHome();
        });
        top.addView(back);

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
        Ui.rtl(box);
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
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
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
                TextView c = Ui.text(a, DuaScreen.arabic(count) + " ذكر", 12, Ui.GOLD, Ui.body(a));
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
        host.addView(sectionView(a, sec));
    }

    /** One adhkar section, as a page of its own: the tests render it without a finger. */
    static View sectionView(Activity a, JSONObject sec) {
        JSONArray items = ContentUi.array(sec, "items");

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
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

            // الأدعية مش حاجة بتتعدّ: العدّاد يظهر للذكر اللي ليه عدد بس
            if (!item.has("count")) { body.addView(card, Ui.cardLp(a, 8)); continue; }
            final int target = Math.max(1, item.optInt("count", 1));
            final TextView counter = Ui.text(a, DuaScreen.arabic(0) + " / " + DuaScreen.arabic(target),
                    13, Ui.GOLD, Ui.numbers(a));
            counter.setGravity(Gravity.CENTER);
            counter.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
            counter.setBackground(Ui.rounded(a, Ui.CARD_ALT, 20, Ui.BORDER, 1));
            final int[] taps = {0};
            counter.setOnClickListener(v -> {
                taps[0] = taps[0] >= target ? 0 : taps[0] + 1;
                counter.setText(DuaScreen.arabic(taps[0]) + " / " + DuaScreen.arabic(target));
            });
            row.addView(counter);
            card.addView(row);

            body.addView(card, Ui.cardLp(a, 8));
        }

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    // ------------------------------------------------------------------- quran

    public static View quranPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        final TextView[] headerTitle = new TextView[1];
        page.addView(pageHeader(a, "القرآن", headerTitle));

        final LinearLayout content = new LinearLayout(a);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout tabs = new LinearLayout(a);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 8));

        final TextView tabQuran = chipTab(a, "المصحف", true);
        final TextView tabHadith = chipTab(a, "الأحاديث", false);
        final TextView tabStories = chipTab(a, "القصص", false);
        final TextView tabSources = chipTab(a, "المصادر", false);
        // قسم القرآن قرآن بس: المصحف والمصادر. الأحاديث والقصص بقت أقسام مستقلة
        // في الشاشة الرئيسية، فمش بتتكرر هنا.
        tabs.addView(tabQuran);
        tabs.addView(tabSources);
        // التابات بتتزحلق أفقيًا لو الشاشة ضيقة، عشان مفيش تاب يتقطع
        android.widget.HorizontalScrollView tabScroll = new android.widget.HorizontalScrollView(a);
        tabScroll.setHorizontalScrollBarEnabled(false);
        tabScroll.addView(tabs);
        page.addView(tabScroll);

        final FrameLayout mushaf = new FrameLayout(a);
        mushaf.addView(MushafScreen.create(a, () -> {
            if (a instanceof MainActivity) ((MainActivity) a).showHome();
        }));

        final ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));

        final ScrollView sources = new ScrollView(a);
        sources.addView(sourcesBody(a));
        sources.setVisibility(View.GONE);

        content.addView(mushaf, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        content.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        content.addView(sources, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        page.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        tabQuran.setOnClickListener(v -> {
            if (headerTitle[0] != null) headerTitle[0].setText("القرآن");
            setTab(a, 0, tabQuran, tabHadith, tabStories, tabSources);
            mushaf.setVisibility(View.VISIBLE);
            list.setVisibility(View.GONE);
            sources.setVisibility(View.GONE);
        });
        tabHadith.setOnClickListener(v -> host.addView(hadithsPage(a)));
        tabStories.setOnClickListener(v -> {
            if (headerTitle[0] != null) headerTitle[0].setText("قصص القرآن");
            setTab(a, 2, tabQuran, tabHadith, tabStories, tabSources);
            mushaf.setVisibility(View.GONE);
            list.setVisibility(View.VISIBLE);
            sources.setVisibility(View.GONE);
            list.setAdapter(storiesAdapter(a, host));
        });
        tabSources.setOnClickListener(v -> {
            if (headerTitle[0] != null) headerTitle[0].setText("المصادر");
            setTab(a, 3, tabQuran, tabHadith, tabStories, tabSources);
            mushaf.setVisibility(View.GONE);
            list.setVisibility(View.GONE);
            sources.setVisibility(View.VISIBLE);
        });

        list.setVisibility(View.GONE);
        host.addView(page);
        return host;
    }

    /**
     * The sources page: the licence text as it came, laid out as a document. Each bullet stays one
     * whole sentence on the right margin; Latin names and links inside it are wrapped in Unicode
     * bidi isolates (LRI ... PDI) so the direction does not leak and the spacing stays clean.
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

            // no bullet glyph: a neutral character at the start of an RTL line is what makes the
            // text engine move it to the wrong end. The spacing separates the lines.
            TextView v = Ui.text(a, isolateLatin(t), 13.5f, Ui.TEXT, Ui.body(a));
            v.setTextDirection(View.TEXT_DIRECTION_RTL);
            v.setGravity(Gravity.RIGHT | Gravity.TOP);
            v.setLineSpacing(Ui.dp(a, 6), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(a, 12);
            box.addView(v, lp);
        }
        return box;
    }

    private static boolean isArabicLetter(char c) {
        return (c >= 0x0620 && c <= 0x064A) || (c >= 0x066E && c <= 0x06D3)
                || (c >= 0xFB50 && c <= 0xFDFF) || (c >= 0xFE70 && c <= 0xFEFF);
    }

    /**
     * Wraps every stretch of Latin text in LRI (U+2066) and PDI (U+2069). A link or a book name
     * then sits inside an Arabic sentence without dragging the surrounding words around, and the
     * sentence itself stays one sentence.
     */
    private static String isolateLatin(String s) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            int j = i;
            boolean latin = false;
            while (j < s.length()) {
                char c = s.charAt(j);
                if (isArabicLetter(c)) break;
                if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) latin = true;
                j++;
            }
            String run = s.substring(i, j);
            if (!latin) {
                out.append(run);
            } else {
                // Spaces and any comma at the seam stay outside the isolate: inside it they
                // would be pushed to the far end of the Latin name and read as a typo.
                int b = 0, e = run.length();
                while (b < e && (Character.isWhitespace(run.charAt(b))
                        || "\u060c,\u061b;:\u061f!.".indexOf(run.charAt(b)) >= 0)) b++;
                while (e > b && (Character.isWhitespace(run.charAt(e - 1))
                        || "\u060c,\u061b;:\u061f!.".indexOf(run.charAt(e - 1)) >= 0)) e--;
                out.append(run, 0, b).append('\u2066').append(run, b, e).append('\u2069')
                        .append(run, e, run.length());
            }
            i = j;
            if (i < s.length()) {                       // the Arabic letter that ended the run
                out.append(s.charAt(i));
                i++;
            }
        }
        return out.toString();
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

    private static void setTab(Activity a, int active, TextView... all) {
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

    /** قائمة قصص القرآن: عنوان القصة وعدد آياتها. */
    static BaseAdapter storiesAdapter(final Activity a, final FrameLayout host) {
        final JSONArray stories = ContentUi.array(ContentUi.stories(a), "stories");
        return new BaseAdapter() {
            @Override public int getCount() { return stories.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                final JSONObject st = stories.optJSONObject(i);
                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, st == null ? "" : st.optString("title"), 17, Ui.TEXT, Ui.display(a)));
                JSONArray vs = st == null ? new JSONArray() : ContentUi.array(st, "verses");
                card.addView(Ui.text(a, DuaScreen.arabic(vs.length()) + " آية", 12, Ui.GOLD, Ui.body(a)));
                card.setOnClickListener(v -> {
                    if (st != null) host.addView(storyPage(a, st));
                });
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        };
    }

    /** صفحة القصة: آياتها بنصها ومرجعها، من غير أي كلام مكتوب من عندنا. */
    static View storyPage(final Activity a, final JSONObject story) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, story.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 20));

        JSONArray verses = ContentUi.array(story, "verses");
        for (int i = 0; i < verses.length(); i++) {
            JSONObject v = verses.optJSONObject(i);
            if (v == null) continue;
            LinearLayout card = Ui.card(a, false);
            TextView t = Ui.text(a, v.optString("text"), 17, Ui.TEXT, Ui.body(a));
            t.setLineSpacing(Ui.dp(a, 6), 1f);
            card.addView(t);
            TextView ref = Ui.text(a, v.optString("ref"), 11, Ui.MUTED, Ui.body(a));
            ref.setPadding(0, Ui.dp(a, 6), 0, 0);
            card.addView(ref);
            body.addView(card, Ui.cardLp(a, 8));
        }
        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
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
        Ui.paintBackground(page);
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

    // ------------------------------------------------------------------ mutoon

    /** المتون: قائمة المتون، وكل متن بيتفتح على أبوابه وأبياته. */
    public static View mutoonPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(pageHeader(a, "المتون"));

        ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.setAdapter(mutoonAdapter(a, host));
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        host.addView(page);
        return host;
    }

    static BaseAdapter mutoonAdapter(final Activity a, final FrameLayout host) {
        final JSONArray matns = ContentUi.array(ContentUi.mutoon(a), "matns");
        return new BaseAdapter() {
            @Override public int getCount() { return matns.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                final JSONObject m = matns.optJSONObject(i);
                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, m == null ? "" : m.optString("title"), 17, Ui.TEXT, Ui.display(a)));
                if (m != null) {
                    card.addView(Ui.text(a, m.optString("author") + " • " + m.optString("category"),
                            12, Ui.MUTED, Ui.body(a)));
                    card.addView(Ui.text(a, DuaScreen.arabic(m.optInt("verse_count", 0)) + " بيت",
                            12, Ui.GOLD, Ui.body(a)));
                }
                card.setOnClickListener(v -> {
                    if (m != null) host.addView(matnPage(a, m));
                });
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        };
    }

    /**
     * صفحة المتن: كل باب بعنوانه، وكل بيت في سطرين (الصدر والعجز) مشدودين على كارت،
     * عشان مفيش سطر يتقطع على أي عرض شاشة.
     */
    static View matnPage(final Activity a, final JSONObject matn) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, matn.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 24));

        String meta = matn.optString("author") + " • " + matn.optString("category") + " • "
                + DuaScreen.arabic(matn.optInt("verse_count", 0)) + " بيت";
        body.addView(Ui.text(a, meta, 12, Ui.MUTED, Ui.body(a)));
        String src = matn.optString("source");
        if (!src.isEmpty()) {
            TextView s = Ui.text(a, src, 11, Ui.MUTED, Ui.body(a));
            s.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 6));
            body.addView(s);
        }

        JSONArray sections = ContentUi.array(matn, "sections");
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            if (sec == null) continue;
            String title = sec.optString("title");
            if (!title.isEmpty()) {
                TextView h = Ui.text(a, title, 15, Ui.GOLD, Ui.display(a));
                h.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 6));
                body.addView(h);
            }
            JSONArray verses = ContentUi.array(sec, "verses");
            for (int j = 0; j < verses.length(); j++) {
                JSONObject v = verses.optJSONObject(j);
                if (v == null) continue;
                LinearLayout card = Ui.card(a, false);
                String text = DuaScreen.arabic(v.optInt("n", j + 1)) + ". "
                        + v.optString("sadr") + "\n" + v.optString("ajuz");
                TextView t = Ui.text(a, text, 17, Ui.TEXT, Ui.body(a));
                t.setLineSpacing(Ui.dp(a, 8), 1f);
                t.setTextDirection(View.TEXT_DIRECTION_RTL);
                card.addView(t);
                body.addView(card, Ui.cardLp(a, 6));
            }
        }

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }


    // --------------------------------------------------------------------- fiqh

    /** الفقه: الكتب، وكل كتاب بفهرس أبوابه، وكل باب بمسائله وأقوال الأئمة اللي فيه. */
    public static View fiqhPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(pageHeader(a, "الفقه"));

        ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        final JSONArray books = ContentUi.array(ContentUi.fiqh(a), "books");
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return books.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                final JSONObject b = books.optJSONObject(i);
                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, b == null ? "" : b.optString("title"), 17, Ui.TEXT, Ui.display(a)));
                if (b != null) {
                    card.addView(Ui.text(a, DuaScreen.arabic(b.optInt("chapter_count", 0)) + " باب • "
                            + DuaScreen.arabic(b.optInt("item_count", 0)) + " مسألة", 12, Ui.GOLD, Ui.body(a)));
                }
                card.setOnClickListener(v -> {
                    if (b != null) host.addView(bookPage(a, b));
                });
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        host.addView(page);
        return host;
    }

    /** فهرس أبواب الكتاب: كل باب برقمه وعدد مسائله، والضغط عليه بيفتح نصه. */
    static View bookPage(final Activity a, final JSONObject book) {
        final LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, book.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 20));
        body.addView(Ui.text(a, book.optString("author") + " • " + book.optString("source"),
                11, Ui.MUTED, Ui.body(a)));
        body.addView(Ui.text(a, "فهرس الأبواب — " + DuaScreen.arabic(ContentUi.array(book, "chapters").length()) + " بابًا",
                12, Ui.GOLD, Ui.body(a)));

        JSONArray chapters = ContentUi.array(book, "chapters");
        for (int i = 0; i < chapters.length(); i++) {
            final JSONObject ch = chapters.optJSONObject(i);
            if (ch == null) continue;
            LinearLayout row = Ui.row(a);
            TextView num = Ui.text(a, DuaScreen.arabic(ch.optInt("n", i + 1)), 12, Ui.GOLD, Ui.numbers(a));
            num.setPadding(0, 0, Ui.dp(a, 10), 0);
            row.addView(num);
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.addView(Ui.text(a, ch.optString("title"), 15, Ui.TEXT, Ui.display(a)));
            col.addView(Ui.text(a, DuaScreen.arabic(ContentUi.array(ch, "items").length()) + " مسألة",
                    11, Ui.MUTED, Ui.body(a)));
            row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.setBackground(Ui.rounded(a, Ui.CARD, 14, Ui.BORDER, 1));
            row.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            row.setOnClickListener(v -> {
                ViewGroup host = (ViewGroup) page.getParent();
                if (host != null) host.addView(chapterPage(a, ch));
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(a, 6);
            body.addView(row, lp);
        }

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /**
     * نص الباب: فهرس سريع للمسائل فوق، وبعدين كل مسألة بكارت فيه عنوانها، والأئمة اللي
     * النص ذكرهم فيها (مالك وأبو حنيفة والشافعي وأحمد) زي ما هو، ونصها من المصدر.
     */
    static View chapterPage(final Activity a, final JSONObject chapter) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, chapter.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 16), Ui.dp(a, 24));

        final ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);

        final JSONArray items = ContentUi.array(chapter, "items");
        final java.util.List<View> cards = new java.util.ArrayList<>();

        // فهرس المسائل: ضغطة بتوّدي على المسألة في نفس الصفحة
        if (items.length() > 2) {
            LinearLayout index = new LinearLayout(a);
            index.setOrientation(LinearLayout.HORIZONTAL);
            index.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 10));
            for (int i = 0; i < items.length(); i++) {
                final int at = i;
                TextView chip = Ui.text(a, DuaScreen.arabic(i + 1), 12, Ui.TEXT, Ui.numbers(a));
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
                chip.setBackground(Ui.rounded(a, Ui.CARD, 16, Ui.BORDER, 1));
                chip.setOnClickListener(v -> {
                    if (at < cards.size()) {
                        final View target = cards.get(at);
                        scroll.post(() -> scroll.smoothScrollTo(0, Math.max(0, target.getTop() - Ui.dp(a, 8))));
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMarginEnd(Ui.dp(a, 6));
                index.addView(chip, lp);
            }
            android.widget.HorizontalScrollView strip = new android.widget.HorizontalScrollView(a);
            strip.setHorizontalScrollBarEnabled(false);
            strip.addView(index);
            body.addView(strip);
        }

        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (it == null) continue;
            LinearLayout card = Ui.card(a, false);

            LinearLayout head = Ui.row(a);
            TextView num = Ui.text(a, DuaScreen.arabic(i + 1), 12, Ui.MUTED, Ui.numbers(a));
            num.setPadding(0, 0, Ui.dp(a, 8), 0);
            head.addView(num);
            String title = it.optString("title");
            head.addView(Ui.text(a, title.isEmpty() ? "مسألة" : title, 13, Ui.GOLD, Ui.display(a)),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            card.addView(head);

            TextView t = Ui.text(a, it.optString("text"), 16, Ui.TEXT, Ui.body(a));
            t.setLineSpacing(Ui.dp(a, 7), 1f);
            t.setPadding(0, Ui.dp(a, 6), 0, 0);
            card.addView(t);

            // أقوال الأئمة: اللي النص نفسه ذكرهم، من غير أي إضافة من عندنا
            JSONArray imams = ContentUi.array(it, "imams");
            if (imams.length() > 0) {
                StringBuilder sb = new StringBuilder("النص ذكر: ");
                for (int k = 0; k < imams.length(); k++) {
                    if (k > 0) sb.append(" • ");
                    sb.append(imams.optString(k));
                }
                TextView badge = Ui.text(a, sb.toString(), 11, Ui.GOLD_DEEP, Ui.body(a));
                badge.setPadding(0, Ui.dp(a, 8), 0, 0);
                card.addView(badge);
            }

            cards.add(card);
            body.addView(card, Ui.cardLp(a, 8));
        }

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    // ------------------------------------------------------------------ hadith

    /** أرقام عربية في كل حاجة بتتعرض. */
    static String digits(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            sb.append(c >= '0' && c <= '9' ? (char) ('٠' + (c - '0')) : c);
        }
        return sb.toString();
    }

    static JSONObject hadithCollection(final Activity a, String id) {
        JSONArray cols = ContentUi.array(ContentUi.hadiths(a), "collections");
        for (int i = 0; i < cols.length(); i++) {
            JSONObject c = cols.optJSONObject(i);
            if (c != null && id.equals(c.optString("id"))) return c;
        }
        return null;
    }

    static JSONObject hadithBook(final JSONObject collection, int n) {
        if (collection == null) return null;
        JSONArray books = ContentUi.array(collection, "books");
        for (int i = 0; i < books.length(); i++) {
            JSONObject b = books.optJSONObject(i);
            if (b != null && b.optInt("n") == n) return b;
        }
        return null;
    }

    /** الأحاديث: الأصول السبعة، وكل أصل بكتبه، وكل كتاب بأحاديثه وشرح بابه. */
    public static View hadithsPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(pageHeader(a, "الأحاديث"));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 10));

        TextView searchLabel = Ui.text(a, "ابحث في نص الحديث", 12, Ui.MUTED, Ui.body(a));
        searchLabel.setPadding(0, 0, Ui.dp(a, 2), Ui.dp(a, 6));
        body.addView(searchLabel);

        LinearLayout searchRow = new LinearLayout(a);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);

        final android.widget.EditText box = new android.widget.EditText(a);
        box.setHint("ابحث في نص الحديث");
        box.setTextSize(14);
        box.setSingleLine(true);
        box.setTextColor(Ui.TEXT);
        box.setHintTextColor(Ui.MUTED);
        box.setBackground(Ui.rounded(a, Ui.CARD_ALT, 14, Ui.BORDER, 1));
        box.setPadding(Ui.dp(a, 12), Ui.dp(a, 9), Ui.dp(a, 12), Ui.dp(a, 9));
        box.setMinimumHeight(Ui.dp(a, 44));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        blp.setMarginEnd(Ui.dp(a, 8));
        searchRow.addView(box, blp);

        TextView go = Ui.text(a, "ابحث", 14, Ui.BG, Ui.body(a));
        go.setGravity(Gravity.CENTER);
        go.setBackground(Ui.rounded(a, Ui.GOLD, 14));
        go.setPadding(Ui.dp(a, 18), Ui.dp(a, 12), Ui.dp(a, 18), Ui.dp(a, 12));
        searchRow.addView(go, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(searchRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        go.setOnClickListener(v -> {
            String q = box.getText().toString().trim();
            if (!q.isEmpty()) host.addView(hadithSearchPage(a, q));
        });

        final JSONArray cols = ContentUi.array(ContentUi.hadiths(a), "collections");
        ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(0, Ui.dp(a, 8), 0, 0);
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return cols.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                final JSONObject c = cols.optJSONObject(i);
                LinearLayout card = Ui.card(a, false);
                if (c != null) {
                    card.addView(Ui.text(a, c.optString("name"), 17, Ui.TEXT, Ui.display(a)));
                    card.addView(Ui.text(a, DuaScreen.arabic(ContentUi.array(c, "books").length())
                            + " كتاب • " + DuaScreen.arabic(c.optInt("count", 0)) + " حديث",
                            12, Ui.GOLD, Ui.body(a)));
                    card.setOnClickListener(v -> host.addView(hadithBooksPage(a, c)));
                }
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        });
        body.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        page.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    /** كتب أصل واحد. */
    static View hadithBooksPage(final Activity a, final JSONObject collection) {
        final FrameLayout host = new FrameLayout(a);
        Ui.rtl(host);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, collection.optString("name")));

        final JSONArray books = ContentUi.array(collection, "books");
        ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return books.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                final JSONObject b = books.optJSONObject(i);
                LinearLayout card = Ui.card(a, false);
                if (b != null) {
                    card.addView(Ui.text(a, b.optString("name"), 16, Ui.TEXT, Ui.display(a)));
                    card.addView(Ui.text(a, DuaScreen.arabic(b.optInt("count", 0)) + " حديث",
                            12, Ui.GOLD, Ui.body(a)));
                    card.setOnClickListener(v -> host.addView(hadithBookPage(a, collection, b)));
                }
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    /** أحاديث كتاب واحد، وفوقهم لوحة شرح الباب. */
    static View hadithBookPage(final Activity a, final JSONObject collection, final JSONObject book) {
        final FrameLayout host = new FrameLayout(a);
        Ui.rtl(host);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, book.optString("name")));

        final String colId = collection.optString("id");
        final int n = book.optInt("n");
        final String sharh = HadithRepo.sharh(a, colId, n);
        final String source = HadithRepo.sharhSource(a, colId, n);

        LinearLayout panel = Ui.card(a, true);
        if (sharh.isEmpty()) {
            panel.addView(Ui.text(a, "الشرح غير متاح", 14, Ui.GOLD_DEEP, Ui.display(a)));
            panel.addView(Ui.text(a, "مفيش شرح لهذا الباب في المصدر المتاح", 11, Ui.MUTED, Ui.body(a)));
        } else {
            panel.addView(Ui.text(a, "شرح الباب", 13, Ui.GOLD, Ui.display(a)));
            panel.addView(Ui.text(a, source, 11, Ui.MUTED, Ui.body(a)));
            TextView open = Ui.text(a, "اقرأ الشرح كامل", 13, Ui.GOLD_DEEP, Ui.body(a));
            open.setPadding(0, Ui.dp(a, 8), 0, 0);
            open.setOnClickListener(v -> host.addView(sharhPage(a, book.optString("name"), sharh, source)));
            panel.addView(open);
        }

        final java.util.List<HadithRepo.Item> items = HadithRepo.ofBook(a, colId, n);
        ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.addHeaderView(panel, null, false);
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return items.size(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                HadithRepo.Item it = items.get(i);
                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, "حديث " + digits(it.number), 12, Ui.GOLD, Ui.body(a)));
                TextView t = Ui.text(a, it.text, 16, Ui.TEXT, Ui.body(a));
                t.setLineSpacing(Ui.dp(a, 6), 1f);
                t.setPadding(0, Ui.dp(a, 6), 0, 0);
                card.addView(t);
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    /** نص الشرح كامل، بمصدره. */
    static View sharhPage(final Activity a, String title, String sharh, String source) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, "شرح " + title));
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 24));
        body.addView(Ui.text(a, source, 11, Ui.MUTED, Ui.body(a)));
        for (String para : sharh.split("\n\n")) {
            String p = para.trim();
            if (p.isEmpty()) continue;
            TextView t = Ui.text(a, p, 16, Ui.TEXT, Ui.body(a));
            t.setLineSpacing(Ui.dp(a, 7), 1f);
            body.addView(t, Ui.cardLp(a, 8));
        }
        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** نتيجة البحث في نص الحديث. */
    static View hadithSearchPage(final Activity a, final String query) {
        final FrameLayout host = new FrameLayout(a);
        Ui.rtl(host);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, "نتيجة البحث"));

        final java.util.List<HadithRepo.Item> hits = HadithRepo.search(a, "", query, 200);
        ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return hits.size() + 1; }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                if (i == 0) {
                    LinearLayout head = new LinearLayout(a);
                    head.setOrientation(LinearLayout.VERTICAL);
                    head.setPadding(Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8));
                    head.addView(Ui.text(a, "«" + query + "»", 13, Ui.GOLD, Ui.display(a)));
                    head.addView(Ui.text(a, hits.isEmpty() ? "مفيش نتيجة"
                            : DuaScreen.arabic(hits.size()) + " نتيجة", 12, Ui.MUTED, Ui.body(a)));
                    return head;
                }
                final HadithRepo.Item it = hits.get(i - 1);
                final JSONObject col = hadithCollection(a, it.collection);
                final JSONObject bk = hadithBook(col, it.book);
                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, (col == null ? "" : col.optString("name")) + " — "
                        + (bk == null ? "" : bk.optString("name")), 12, Ui.GOLD, Ui.body(a)));
                TextView t = Ui.text(a, it.text, 15, Ui.TEXT, Ui.body(a));
                t.setLineSpacing(Ui.dp(a, 5), 1f);
                t.setPadding(0, Ui.dp(a, 4), 0, 0);
                card.addView(t);
                card.addView(Ui.text(a, "حديث " + digits(it.number), 11, Ui.MUTED, Ui.body(a)));
                card.setOnClickListener(v -> {
                    if (col != null && bk != null) host.addView(hadithBookPage(a, col, bk));
                });
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

}
