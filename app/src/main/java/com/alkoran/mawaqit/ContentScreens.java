package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

/** Adhkar and Quran screens, built from the verified content package in assets. */
public final class ContentScreens {

    /** علامة على الحاوية اللي بتستقبل الشاشات المتفرعة، عشان زرار الرجوع يعرف يرجع شاشة واحدة. */
    public static final String NAV_TAG = "nav-host";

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
            if (a instanceof MainActivity) ((MainActivity) a).goBack();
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
            if (a instanceof MainActivity) ((MainActivity) a).goBack();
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
        host.setTag(NAV_TAG);
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(pageHeader(a, "الأذكار"));

        final JSONArray sections = ContentUi.visibleSections(ContentUi.adhkar(a));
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
                final JSONObject picked = sec;
                card.setOnClickListener(v -> openSection(host, picked));
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    private static void openSection(FrameLayout host, JSONObject sec) {
        Activity a = (Activity) host.getContext();
        if (sec == null) return;
        host.addView(sectionView(a, sec));
    }

    /** مفتاح عدّاد ذكر واحد: القسم + رقم الذكر جوه القسم. */
    static String adhkarCounterKey(JSONObject sec, int index) {
        return "adhkar_count_" + (sec == null ? "?" : sec.optString("id", "?")) + "_" + index;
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

        final Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
        body.removeAllViews();
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item == null) continue;

            LinearLayout card = Ui.card(a, false);
            TextView text = Ui.text(a, item.optString("text"), TextSize.sp(a, 16), Ui.TEXT, Ui.body(a));
            text.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 5)), 1f);
            card.addView(text);

            LinearLayout row = Ui.row(a);
            TextView ref = Ui.text(a, item.optString("reference"), 10, Ui.MUTED, Ui.body(a));
            ref.setMaxLines(3);
            row.addView(ref, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            // الأدعية مش حاجة بتتعدّ: العدّاد يظهر للذكر اللي ليه عدد بس
            if (!item.has("count")) { body.addView(card, Ui.cardLp(a, 8)); continue; }
            final int target = Math.max(1, item.optInt("count", 1));
            // العدّاد بيتحفظ: المستخدم بيقفل التطبيق ويرجع يكمل من نفس العدد.
            final String key = adhkarCounterKey(sec, i);
            final int saved = Math.min(target, PrayerScheduler.prefs(a).getInt(key, 0));
            final TextView counter = Ui.text(a,
                    DuaScreen.arabic(saved) + " / " + DuaScreen.arabic(target),
                    13, Ui.GOLD, Ui.numbers(a));
            counter.setGravity(Gravity.CENTER);
            counter.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
            counter.setBackground(Ui.rounded(a, Ui.CARD_ALT, 20, Ui.BORDER, 1));
            final int[] taps = {saved};
            counter.setOnClickListener(v -> {
                taps[0] = taps[0] >= target ? 0 : taps[0] + 1;
                counter.setText(DuaScreen.arabic(taps[0]) + " / " + DuaScreen.arabic(target));
                PrayerScheduler.prefs(a).edit().putInt(key, taps[0]).apply();
            });
            row.addView(counter);
            card.addView(row);

            body.addView(card, Ui.cardLp(a, 8));
        }
        };
        page.addView(TextSize.chips(a, () -> fill[0].run()));
        fill[0].run();

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    // ------------------------------------------------------------------- quran

    /**
     * قسم القرآن: المصحف بس. الأحاديث والقصص ليهم أقسام مستقلة في الرئيسية،
     * والمصادر بقت جوه «من نحن»، فمفيش تاب بيفتح شاشة تانية من هنا.
     */
    public static View quranPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
        Ui.rtl(host);
        host.addView(QuranHub.create(a, host));
        return host;
    }

    /**
     * The sources page: the licence text as it came, laid out as a document. Each bullet stays one
     * whole sentence on the right margin; Latin names and links inside it are wrapped in Unicode
     * bidi isolates (LRI ... PDI) so the direction does not leak and the spacing stays clean.
     */
    static View sourcesBody(final Activity a) {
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
            v.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 6)), 1f);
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
            t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 6)), 1f);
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
        host.setTag(NAV_TAG);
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

        TextView sharhBtn = Ui.text(a, "شروح المتون", 13, Ui.GOLD, Ui.body(a));
        sharhBtn.setGravity(android.view.Gravity.CENTER);
        sharhBtn.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
        sharhBtn.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        sharhBtn.setOnClickListener(v -> host.addView(sharhBooksPage(a)));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.setMargins(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        page.addView(sharhBtn, btnLp);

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
            if (sec.optJSONObject("sharh") == null) {
                TextView noSharh = Ui.text(a, "الشرح غير متاح لهذا الباب", 11, Ui.MUTED, Ui.body(a));
                noSharh.setPadding(0, Ui.dp(a, 6), 0, 0);
                body.addView(noSharh);
            }
        }

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }


    // ------------------------------------------------------------ شروح المتون

    /** فهرس الشروح التراثية: كل شرح بمؤلفه والمتن اللي بيشرحه ومصدره. */
    public static View sharhBooksPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(pageHeader(a, "شروح المتون"));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 20));

        TextView note = Ui.text(a, "الشرح منقول حرفيًا من ويكي مصدر باسم مؤلفه، واللي مش متاح بيظهر «الشرح غير متاح».",
                12, Ui.MUTED, Ui.body(a));
        note.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 10));
        body.addView(note);

        JSONArray books = ContentUi.array(ContentUi.sharhMatns(a), "books");
        for (int i = 0; i < books.length(); i++) {
            final JSONObject b = books.optJSONObject(i);
            if (b == null) continue;
            LinearLayout card = Ui.card(a, false);
            card.addView(Ui.text(a, b.optString("title"), 17, Ui.TEXT, Ui.display(a)));
            card.addView(Ui.text(a, b.optString("author"), 12, Ui.MUTED, Ui.body(a)));
            card.addView(Ui.text(a, "المتن: " + b.optString("matn"), 12, Ui.MUTED, Ui.body(a)));
            if (!b.optString("matn_note").isEmpty()) {
                TextView mn = Ui.text(a, b.optString("matn_note"), 11, Ui.GOLD_DEEP, Ui.body(a));
                mn.setPadding(0, Ui.dp(a, 4), 0, 0);
                card.addView(mn);
            }
            card.addView(Ui.text(a, DuaScreen.arabic(ContentUi.array(b, "sections").length()) + " باب",
                    12, Ui.GOLD, Ui.body(a)));
            card.setOnClickListener(v -> host.addView(sharhBookPage(a, b)));
            card.setLayoutParams(Ui.cardLp(a, 8));
            body.addView(card);
        }

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    /** أبواب شرح واحد. */
    public static View sharhBookPage(final Activity a, final JSONObject book) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, book.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 20));
        body.addView(Ui.text(a, book.optString("author") + " • المتن: " + book.optString("matn"),
                12, Ui.MUTED, Ui.body(a)));
        TextView src = Ui.text(a, book.optString("source"), 11, Ui.MUTED, Ui.body(a));
        src.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 8));
        body.addView(src);

        JSONArray sections = ContentUi.array(book, "sections");
        for (int i = 0; i < sections.length(); i++) {
            final JSONObject sec = sections.optJSONObject(i);
            if (sec == null) continue;
            LinearLayout card = Ui.card(a, false);
            card.addView(Ui.text(a, sec.optString("title"), 16, Ui.TEXT, Ui.display(a)));
            card.addView(Ui.text(a, DuaScreen.arabic(sec.optInt("verse_count", 0)) + " بيت في الشرح",
                    12, Ui.GOLD, Ui.body(a)));
            card.setOnClickListener(v -> host.addView(sharhSectionPage(a, book, sec)));
            card.setLayoutParams(Ui.cardLp(a, 8));
            body.addView(card);
        }

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    /**
     * باب من الشرح: الأبيات زي ما هي في المصدر، وبينها كلام الشارح، وفي الآخر
     * كارت المصدر والرابط والترخيص.
     */
    public static View sharhSectionPage(final Activity a, final JSONObject book, final JSONObject sec) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, sec.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 20));
        body.addView(Ui.text(a, book.optString("title") + " • " + book.optString("author"),
                12, Ui.MUTED, Ui.body(a)));

        JSONArray blocks = ContentUi.array(sec, "blocks");
        for (int i = 0; i < blocks.length(); i++) {
            JSONObject b = blocks.optJSONObject(i);
            if (b == null) continue;
            JSONArray v = b.optJSONArray("v");
            if (v != null) {
                LinearLayout card = Ui.card(a, true);
                TextView t = Ui.text(a, v.optString(0) + "\n" + v.optString(1), 17, Ui.TEXT, Ui.body(a));
                t.setLineSpacing(Ui.dp(a, 8), 1f);
                t.setTextDirection(View.TEXT_DIRECTION_RTL);
                card.addView(t);
                body.addView(card, Ui.cardLp(a, 4));
            } else {
                String text = b.optString("t");
                if (text.isEmpty()) continue;
                TextView t = Ui.text(a, text, 15, Ui.TEXT, Ui.body(a));
                t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 6)), 1f);
                t.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 6));
                body.addView(t);
            }
        }

        LinearLayout src = Ui.card(a, true);
        src.addView(Ui.text(a, "المصدر: " + book.optString("source"), 12, Ui.GOLD_DEEP, Ui.body(a)));
        TextView url = Ui.text(a, sec.optString("source_url"), 10, Ui.MUTED, Ui.body(a));
        url.setPadding(0, Ui.dp(a, 4), 0, 0);
        src.addView(url);
        TextView lic = Ui.text(a, book.optString("licence"), 10, Ui.MUTED, Ui.body(a));
        lic.setPadding(0, Ui.dp(a, 4), 0, 0);
        src.addView(lic);
        body.addView(src, Ui.cardLp(a, 10));

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    // --------------------------------------------------------------------- fiqh

    /** الفقه: الكتب، وكل كتاب بفهرس أبوابه، وكل باب بمسائله وأقوال الأئمة اللي فيه. */
    public static View fiqhPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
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
            t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 7)), 1f);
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
        host.setTag(NAV_TAG);
        Ui.rtl(host);

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(pageHeader(a, "الأحاديث"));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 10));

        TextView favs = Ui.text(a, "المفضلة — الأحاديث المحفوظة", 12, Ui.GOLD_DEEP, Ui.body(a));
        favs.setGravity(Gravity.CENTER);
        favs.setPadding(Ui.dp(a, 10), Ui.dp(a, 7), Ui.dp(a, 10), Ui.dp(a, 7));
        favs.setBackground(Ui.rounded(a, Ui.CARD, 18, Ui.BORDER, 1));
        favs.setOnClickListener(v -> host.addView(favoritesPage(a)));
        LinearLayout.LayoutParams favlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        favlp.topMargin = Ui.dp(a, 4);
        favlp.bottomMargin = Ui.dp(a, 8);
        body.addView(favs, favlp);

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
        host.setTag(NAV_TAG);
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

    /** الأحاديث المحفوظة في المفضلة، كل واحد بنصه ومرجعه. */
    static View favoritesPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
        Ui.rtl(host);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, "المفضلة"));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 16));

        final JSONObject doc = ContentUi.hadiths(a);
        List<String> refs = Favs.all(a);
        if (refs.isEmpty()) {
            body.addView(Ui.emptyState(a, "مفيش محفوظات لسه",
                    "اضغط «حفظ» على أي آية أو دعاء أو حديث وهتلاقيه هنا."));
        }
        for (String ref : refs) {
            String kind = Favs.kind(ref);
            String[] p = ref.split("\\|");
            if (Favs.KIND_AYAH.equals(kind)) {
                if (p.length < 3) continue;
                int surah, ayah;
                try {
                    surah = Integer.parseInt(p[1]);
                    ayah = Integer.parseInt(p[2]);
                } catch (NumberFormatException e) {
                    continue;
                }
                String head = "سورة " + QuranReader.surahName(a, surah) + "، آية "
                        + Mushaf.arabic(ayah);
                String text = QuranReader.ayahTextForDisplay(a, surah + ":" + ayah);
                if (text == null || text.isEmpty()) continue;
                body.addView(favTextCard(a, head, text, ref, body));
                continue;
            }
            if (Favs.KIND_DUA.equals(kind)) {
                if (p.length < 3) continue;
                String category = p[1];
                String reference = p[2];
                JSONObject dua = duaByReference(a, category, reference);
                if (dua == null) continue;
                // «دعاء» مكتوبة صريحة: مرجع الدعاء شكله زي مرجع الآية، فبدونها الكارت
                // بيتقري كآية محفوظة مش دعاء.
                body.addView(favTextCard(a, "دعاء من القرآن — " + reference,
                        dua.optString("text"), ref, body));
                continue;
            }
            String collection;
            int book;
            String number;
            if (p.length >= 4) {
                collection = p[1];
                number = p[3];
                try {
                    book = Integer.parseInt(p[2]);
                } catch (NumberFormatException e) {
                    continue;
                }
            } else if (p.length >= 3) {
                // مفتاح قديم: المجموعة|الكتاب|الرقم
                collection = p[0];
                number = p[2];
                try {
                    book = Integer.parseInt(p[1]);
                } catch (NumberFormatException e) {
                    continue;
                }
            } else {
                continue;
            }
            HadithRepo.Item it = HadithRepo.byNumber(a, collection, book, number);
            if (it == null) continue;
            body.addView(favCard(a, it, ref, colName(doc, collection), body, host));
        }

        ScrollView s = new ScrollView(a);
        s.setFillViewport(true);
        s.addView(body);
        page.addView(s, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    /** دعاء بالقسم والمرجع من duas.json، أو null لو مش موجود. */
    private static JSONObject duaByReference(Activity a, String category, String reference) {
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        for (int i = 0; i < cats.length(); i++) {
            JSONObject cat = cats.optJSONObject(i);
            if (cat == null || !category.equals(cat.optString("id"))) continue;
            JSONArray items = ContentUi.array(cat, "items");
            for (int j = 0; j < items.length(); j++) {
                JSONObject d = items.optJSONObject(j);
                if (d != null && reference.equals(d.optString("reference"))) return d;
            }
        }
        return null;
    }

    /** كارت محفوظ لآية أو دعاء: العنوان والنص وزراري مشاركة وإزالة. */
    private static View favTextCard(final Activity a, final String head, final String text,
                                    final String ref, final LinearLayout body) {
        LinearLayout card = Ui.card(a, false);
        card.addView(Ui.text(a, head, 12, Ui.GOLD, Ui.body(a)));
        card.addView(Ui.text(a, text, TextSize.sp(a, 16), Ui.TEXT, Ui.body(a)));
        LinearLayout row = Ui.row(a);
        TextView share = Ui.text(a, "مشاركة", 11, Ui.GOLD, Ui.body(a));
        share.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
        share.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        share.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, text + "\n\n— " + head + "\n— من تطبيق مواقيتي");
            a.startActivity(Intent.createChooser(intent, "مشاركة"));
        });
        row.addView(share);
        TextView del = Ui.text(a, "إزالة من المفضلة", 11, Ui.MUTED, Ui.body(a));
        del.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
        del.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        del.setOnClickListener(v -> {
            Favs.remove(a, ref);
            body.removeView(card);
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.leftMargin = Ui.dp(a, 6);
        row.addView(del, dlp);
        card.addView(row);
        card.setLayoutParams(Ui.cardLp(a, 8));
        return card;
    }

    /** اسم مجموعة الحديث من فهرس المحتوى، عشان كل حديث في المفضلة يبان مرجعه. */
    private static String colName(JSONObject doc, String id) {
        JSONArray cols = ContentUi.array(doc, "collections");
        for (int i = 0; i < cols.length(); i++) {
            JSONObject c = cols.optJSONObject(i);
            if (c != null && id.equals(c.optString("id"))) return c.optString("name");
        }
        return "";
    }

    private static View favCard(final Activity a, final HadithRepo.Item it, final String ref,
                                final String colName, final LinearLayout body, final FrameLayout host) {
        LinearLayout card = Ui.card(a, false);
        if (colName.length() > 0) {
            card.addView(Ui.text(a, colName + "، حديث " + digits(it.number), 12, Ui.GOLD, Ui.body(a)));
        }
        card.addView(Ui.text(a, it.text, TextSize.sp(a, 16), Ui.TEXT, Ui.body(a)));
        LinearLayout row = Ui.row(a);
        TextView share = Ui.text(a, "مشاركة", 11, Ui.GOLD, Ui.body(a));
        share.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
        share.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        share.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, it.text + "\n\n— حديث " + digits(it.number)
                    + "\n— من تطبيق مواقيتي");
            a.startActivity(Intent.createChooser(intent, "مشاركة الحديث"));
        });
        row.addView(share);
        TextView del = Ui.text(a, "إزالة من المفضلة", 11, Ui.MUTED, Ui.body(a));
        del.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
        del.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        del.setOnClickListener(v -> {
            Favs.remove(a, ref);
            body.removeView(card);
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.leftMargin = Ui.dp(a, 6);
        row.addView(del, dlp);
        card.addView(row);
        card.setLayoutParams(Ui.cardLp(a, 8));
        return card;
    }

    /** أحاديث كتاب واحد، وفوقهم لوحة شرح الباب. */
    static View hadithBookPage(final Activity a, final JSONObject collection, final JSONObject book) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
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
        BaseAdapter adapter = new BaseAdapter() {
            @Override public int getCount() { return items.size(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                HadithRepo.Item it = items.get(i);
                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, "حديث " + digits(it.number), 12, Ui.GOLD, Ui.body(a)));
                TextView t = Ui.text(a, it.text, TextSize.sp(a, 16), Ui.TEXT, Ui.body(a));
                t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 6)), 1f);
                t.setPadding(0, Ui.dp(a, 6), 0, 0);
                card.addView(t);

                // مشاركة الحديث كنص، وحفظه في المفضلة
                LinearLayout actions = Ui.row(a);
                final String ref = Favs.ref(it.collection, it.book, it.number);
                final TextView save = Ui.text(a, Favs.has(a, ref) ? "محفوظ ✓" : "حفظ", 11,
                        Favs.has(a, ref) ? Ui.MUTED : Ui.GOLD_DEEP, Ui.body(a));
                save.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
                save.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
                save.setOnClickListener(v -> {
                    boolean now = Favs.toggle(a, ref);
                    save.setText(now ? "محفوظ ✓" : "حفظ");
                    save.setTextColor(now ? Ui.MUTED : Ui.GOLD_DEEP);
                });
                LinearLayout.LayoutParams savlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                savlp.leftMargin = Ui.dp(a, 6);
                actions.addView(save, savlp);
                TextView share = Ui.text(a, "مشاركة", 11, Ui.GOLD, Ui.body(a));
                share.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
                share.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
                share.setOnClickListener(v -> {
                    Intent intent = new Intent(Intent.ACTION_SEND);
                    intent.setType("text/plain");
                    intent.putExtra(Intent.EXTRA_TEXT, it.text + "\n\n— "
                            + collection.optString("name") + "، حديث " + digits(it.number)
                            + "\n— من تطبيق مواقيتي");
                    a.startActivity(Intent.createChooser(intent, "مشاركة الحديث"));
                });
                LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                shlp.topMargin = Ui.dp(a, 8);
                actions.addView(share, shlp);
                card.addView(actions);

                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        };
        list.setAdapter(adapter);
        page.addView(TextSize.chips(a, adapter::notifyDataSetChanged));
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
            t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 7)), 1f);
            body.addView(t, Ui.cardLp(a, 8));
        }
        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** نتيجة البحث في نص الحديث. */
    static View hadithSearchPage(final Activity a, final String query) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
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
                t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 5)), 1f);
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


    /** بحث موحّد في كل الأقسام: آية، حديث، فقه، دعاء، متن، قصة — كله أوفلاين. */
    static View searchPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
        Ui.rtl(host);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, "بحث في كل الأقسام"));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 16));

        final EditText box = new EditText(a);
        box.setHint("ابحث هنا");
        box.setTextSize(15);
        box.setTextColor(Ui.TEXT);
        box.setHintTextColor(Ui.MUTED);
        box.setBackground(Ui.rounded(a, Ui.CARD, 14, Ui.BORDER, 1));
        box.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));

        final LinearLayout results = new LinearLayout(a);
        results.setOrientation(LinearLayout.VERTICAL);

        TextView go = Ui.text(a, "ابحث", 14, Ui.BG, Ui.body(a));
        go.setGravity(Gravity.CENTER);
        go.setPadding(Ui.dp(a, 18), Ui.dp(a, 10), Ui.dp(a, 18), Ui.dp(a, 10));
        go.setBackground(Ui.rounded(a, Ui.GOLD, 16, Ui.GOLD, 1));
        go.setOnClickListener(v -> fillSearch(a, results, box.getText().toString(), host));
        box.setOnEditorActionListener((v, actionId, event) -> {
            fillSearch(a, results, box.getText().toString(), host);
            return true;
        });

        LinearLayout row = Ui.row(a);
        row.addView(box, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.leftMargin = Ui.dp(a, 8);
        row.addView(go, glp);
        body.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView hint = Ui.text(a, "اكتب حرفين على الأقل: البحث في الآيات والأحاديث والفقه "
                + "والأدعية والمتون والقصص، من غير نت.", 11, Ui.MUTED, Ui.body(a));
        hint.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 4));
        body.addView(hint);
        body.addView(results);

        ScrollView s = new ScrollView(a);
        s.setFillViewport(true);
        s.addView(body);
        page.addView(s, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    /** بيملا نتايج البحث تحت مربع الكتابة. */
    static void fillSearch(Activity a, LinearLayout results, String query, FrameLayout host) {
        results.removeAllViews();
        String q = query == null ? "" : query.trim();
        if (q.length() < 2) {
            results.addView(Ui.text(a, "اكتب حرفين على الأقل.", 12, Ui.MUTED, Ui.body(a)));
            return;
        }
        java.util.List<UnifiedSearch.Hit> hits = UnifiedSearch.search(a, q, 5);
        if (hits.isEmpty()) {
            results.addView(Ui.emptyState(a, "مفيش نتايج لـ«" + q + "»",
                    "جرّب كلمة أقصر، أو دوّر باسم السورة أو الكتاب."));
            return;
        }
        results.addView(Ui.text(a, "نتايج «" + q + "»: " + digits(String.valueOf(hits.size())),
                12, Ui.MUTED, Ui.body(a)));
        String kind = "";
        for (UnifiedSearch.Hit h : hits) {
            if (!h.kind.equals(kind)) {
                kind = h.kind;
                TextView label = Ui.text(a, kind, 13, Ui.GOLD, Ui.display(a));
                label.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 2));
                results.addView(label);
            }
            results.addView(searchHitCard(a, h, host));
        }
    }

    private static View searchHitCard(final Activity a, final UnifiedSearch.Hit h,
                                      final FrameLayout host) {
        LinearLayout card = Ui.card(a, false);
        card.addView(Ui.text(a, h.title, 12, Ui.GOLD_DEEP, Ui.body(a)));
        String text = h.text;
        if (text.length() > 700) text = text.substring(0, 700) + "…";
        TextView t = Ui.text(a, text, TextSize.sp(a, 15), Ui.TEXT, Ui.body(a));
        t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 5)), 1f);
        t.setPadding(0, Ui.dp(a, 6), 0, 0);
        card.addView(t);
        TextView src = Ui.text(a, "المصدر: " + h.source, 10, Ui.MUTED, Ui.body(a));
        src.setPadding(0, Ui.dp(a, 6), 0, 0);
        card.addView(src);

        LinearLayout row = Ui.row(a);
        TextView share = Ui.text(a, "مشاركة", 11, Ui.GOLD, Ui.body(a));
        share.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
        share.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        share.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, h.text + "\n\n— " + h.title + "\n— المصدر: "
                    + h.source + "\n— من تطبيق مواقيتي");
            a.startActivity(Intent.createChooser(intent, "مشاركة"));
        });
        row.addView(share);

        JSONObject col = findCollection(a, h.collection);
        JSONObject book = col == null ? null : findBook(col, h.book);
        if (book != null) {
            TextView open = Ui.text(a, "افتح الباب", 11, Ui.MUTED, Ui.body(a));
            open.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
            open.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
            open.setOnClickListener(v -> host.addView(hadithBookPage(a, col, book)));
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            olp.leftMargin = Ui.dp(a, 6);
            row.addView(open, olp);
        }
        row.setPadding(0, Ui.dp(a, 8), 0, 0);
        card.addView(row);
        card.setLayoutParams(Ui.cardLp(a, 8));
        return card;
    }

    private static JSONObject findCollection(Activity a, String id) {
        if (id == null || id.isEmpty()) return null;
        JSONArray cols = ContentUi.array(ContentUi.hadiths(a), "collections");
        for (int i = 0; i < cols.length(); i++) {
            JSONObject c = cols.optJSONObject(i);
            if (c != null && id.equals(c.optString("id"))) return c;
        }
        return null;
    }

    private static JSONObject findBook(JSONObject collection, int n) {
        JSONArray books = ContentUi.array(collection, "books");
        for (int i = 0; i < books.length(); i++) {
            JSONObject b = books.optJSONObject(i);
            if (b != null && b.optInt("n") == n) return b;
        }
        return null;
    }

    /** القصص في ٦ أقسام، وكل قسم بعدد قصصه. */
    public static View storiesSectionsPage(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        host.setTag(NAV_TAG);
        Ui.rtl(host);
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, "القصص"));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 20));

        TextView note = Ui.text(a, "كل قصة بنصها من مصدرها: آيات القرآن، ونصوص تراثية مكتوب "
                + "اسمها ومرجعها تحت كل قصة. مفيش سرد مكتوب من عندنا.", 12, Ui.MUTED, Ui.body(a));
        note.setLineSpacing(Ui.dp(a, 4), 1f);
        note.setPadding(0, 0, 0, Ui.dp(a, 10));
        body.addView(note);

        JSONArray sections = ContentUi.array(ContentUi.storiesSections(a), "sections");
        for (int i = 0; i < sections.length(); i++) {
            final JSONObject sec = sections.optJSONObject(i);
            if (sec == null) continue;
            JSONArray list = ContentUi.array(sec, "stories");
            if (list.length() == 0) continue;
            LinearLayout card = Ui.card(a, false);
            card.addView(Ui.text(a, sec.optString("title"), 17, Ui.TEXT, Ui.display(a)));
            card.addView(Ui.text(a, digits(String.valueOf(list.length())) + " قصة",
                    12, Ui.GOLD, Ui.body(a)));
            card.setOnClickListener(v -> host.addView(storySectionPage(a, sec)));
            card.setLayoutParams(Ui.cardLp(a, 8));
            body.addView(card);
        }
        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(page);
        return host;
    }

    /** قصص قسم واحد: كل قصة بعنوانها وأول سطر منها. */
    static View storySectionPage(final Activity a, final JSONObject sec) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, sec.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 20));
        JSONArray list = ContentUi.array(sec, "stories");
        for (int i = 0; i < list.length(); i++) {
            final JSONObject st = list.optJSONObject(i);
            if (st == null) continue;
            LinearLayout card = Ui.card(a, false);
            card.addView(Ui.text(a, st.optString("title"), 16, Ui.TEXT, Ui.display(a)));
            String preview;
            if (st.optBoolean("quran")) {
                preview = "آيات القصة من القرآن بنصها.";
            } else {
                String text = st.optString("text");
                preview = text.length() > 120 ? text.substring(0, 120) + "…" : text;
            }
            TextView pv = Ui.text(a, preview, 12, Ui.MUTED, Ui.body(a));
            pv.setLineSpacing(Ui.dp(a, 3), 1f);
            pv.setPadding(0, Ui.dp(a, 4), 0, 0);
            card.addView(pv);
            card.setOnClickListener(v -> {
                if (st.optBoolean("quran")) {
                    JSONObject full = quranStory(a, st.optString("id"));
                    if (full != null) page.addView(storyPage(a, full));
                } else {
                    page.addView(storyTextPage(a, st));
                }
            });
            card.setLayoutParams(Ui.cardLp(a, 8));
            body.addView(card);
        }
        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** قصة بنصها من مصدر تراثي، وتحتها المصدر والرابط والترخيص. */
    static View storyTextPage(final Activity a, final JSONObject st) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, st.optString("title")));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 20));

        LinearLayout text = Ui.card(a, false);
        for (String para : st.optString("text").split("\n\n")) {
            if (para.trim().isEmpty()) continue;
            TextView t = Ui.text(a, para.trim(), TextSize.sp(a, 16), Ui.TEXT, Ui.body(a));
            t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 7)), 1f);
            t.setPadding(0, 0, 0, Ui.dp(a, 10));
            text.addView(t);
        }
        body.addView(text, Ui.cardLp(a, 8));

        LinearLayout src = Ui.card(a, true);
        src.addView(Ui.text(a, "المصدر: " + st.optString("source"), 12, Ui.GOLD_DEEP, Ui.body(a)));
        TextView url = Ui.text(a, st.optString("source_url"), 10, Ui.MUTED, Ui.body(a));
        url.setPadding(0, Ui.dp(a, 4), 0, 0);
        src.addView(url);
        TextView lic = Ui.text(a, st.optString("licence"), 10, Ui.MUTED, Ui.body(a));
        lic.setPadding(0, Ui.dp(a, 4), 0, 0);
        src.addView(lic);
        TextView share = Ui.text(a, "مشاركة القصة", 12, Ui.GOLD, Ui.body(a));
        share.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
        share.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        share.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.putExtra(Intent.EXTRA_TEXT, st.optString("title") + "\n\n" + st.optString("text")
                    + "\n\n— المصدر: " + st.optString("source") + "\n" + st.optString("source_url")
                    + "\n— من تطبيق مواقيتي");
            a.startActivity(Intent.createChooser(intent, "مشاركة القصة"));
        });
        LinearLayout shareRow = Ui.row(a);
        shareRow.setPadding(0, Ui.dp(a, 8), 0, 0);
        shareRow.addView(share);
        src.addView(shareRow);
        body.addView(src, Ui.cardLp(a, 8));

        page.addView(scroller(a, body), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private static JSONObject quranStory(Activity a, String id) {
        JSONArray list = ContentUi.array(ContentUi.stories(a), "stories");
        for (int i = 0; i < list.length(); i++) {
            JSONObject st = list.optJSONObject(i);
            if (st != null && id.equals(st.optString("id"))) return st;
        }
        return null;
    }
}
