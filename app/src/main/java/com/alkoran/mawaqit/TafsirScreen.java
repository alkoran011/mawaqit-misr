package com.alkoran.mawaqit;

import android.app.Activity;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * التفسير: فهرس السور، وبعدها السورة بآياتها، وبعدها الآية بتفسيرها.
 * نص التفسير بيتجيب من موقع المصدر نفسه وقت الطلب (TafsirText)، والتطبيق مش بيكتب نص ديني.
 * البحث بيشتغل من نص القرآن المخزّن على الجهاز: رقم السورة، أو «٢:٢٥٥»، أو كلمات من الآية.
 */
public final class TafsirScreen {

    private TafsirScreen() {}

    /** الشاشة اللي بتفتح من أيقونة «التفسير»: فهرس السور + البحث. */
    public static View create(Activity a) {
        FrameLayout host = new FrameLayout(a);
        host.setTag(ContentScreens.NAV_TAG);
        Ui.rtl(host);
        host.addView(indexView(a, host));
        return host;
    }

    /** للاختبارات وللقطات: بيفتح آية معيّنة على طول، من غير دوس. */
    public static void showAyahForTests(Activity a, int surah, int ayah) {
        FrameLayout host = hostOf(a);
        if (host == null) return;
        popToBase(host);
        host.addView(ayahView(a, host, surah, ayah));
    }

    /** للاختبارات وللقطات: بيفتح سورة معيّنة على طول. */
    public static void showSurahForTests(Activity a, int surah) {
        FrameLayout host = hostOf(a);
        if (host == null) return;
        popToBase(host);
        host.addView(surahView(a, host, surah));
    }

    /** للاختبارات: بيرجّع الشاشة الأساسية (فهرس السور). */
    public static void showIndexForTests(Activity a) {
        FrameLayout host = hostOf(a);
        if (host != null) popToBase(host);
    }

    private static FrameLayout hostOf(Activity a) {
        if (!(a instanceof MainActivity)) return null;
        View page = ((MainActivity) a).visiblePageForTests();
        return page instanceof FrameLayout ? (FrameLayout) page : null;
    }

    private static void popToBase(FrameLayout host) {
        while (host.getChildCount() > 1) host.removeViewAt(host.getChildCount() - 1);
    }

    // ------------------------------------------------------------- فهرس السور

    static View indexView(final Activity a, final FrameLayout host) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(header(a, "التفسير"));

        // خانة البحث: الخلفية على الحاوية، والـEditText شفاف، والنص الإرشادي TextView حقيقي
        // عشان يبان في كل الحالات، وبيختفي أول ما المستخدم يكتب حرف.
        final FrameLayout field = new FrameLayout(a);
        field.setBackground(Ui.rounded(a, Ui.CARD, 14, Ui.BORDER, 1));

        final EditText search = new EditText(a);
        search.setTextSize(14);
        search.setTextColor(Ui.TEXT);
        search.setBackground(null);
        search.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        search.setSingleLine(true);
        search.setContentDescription("بحث التفسير");
        field.addView(search, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView placeholder = Ui.text(a, "اسم سورة أو ٢:٢٥٥", 14, Ui.MUTED, Ui.body(a));
        placeholder.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        placeholder.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        placeholder.setClickable(false);
        placeholder.setFocusable(false);
        placeholder.setContentDescription("نص إرشادي للبحث");
        field.addView(placeholder, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView searchLabel = Ui.text(a,
                "ابحث باسم السورة أو رقمها، أو برقم الآية زي ٢:٢٥٥، أو بكلمات من الآية",
                11, Ui.MUTED, Ui.body(a));
        searchLabel.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.setMargins(Ui.dp(a, 16), Ui.dp(a, 2), Ui.dp(a, 16), Ui.dp(a, 4));
        page.addView(searchLabel, llp);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(Ui.dp(a, 14), Ui.dp(a, 2), Ui.dp(a, 14), Ui.dp(a, 8));
        page.addView(field, slp);

        final JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");

        final ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.setVerticalScrollBarEnabled(false);
        list.setContentDescription("فهرس السور");
        final View lastPlace = lastPlaceCard(a, host);
        if (lastPlace != null) list.addHeaderView(lastPlace, null, false);
        list.setAdapter(indexAdapter(a, host, surahs));
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(android.text.Editable e) {
                String raw = e.toString().trim();
                placeholder.setVisibility(raw.isEmpty() ? View.VISIBLE : View.GONE);
                if (raw.isEmpty()) {
                    list.setAdapter(indexAdapter(a, host, surahs));
                    return;
                }
                list.setAdapter(resultsAdapter(a, host, search(a, raw)));
            }
        });

        return page;
    }

    /** «آخر موضع»: الآية اللي عليها العلامة في المصحف، لو موجودة. */
    private static View lastPlaceCard(final Activity a, final FrameLayout host) {
        final String mark = QuranReader.mark(a);
        if (mark == null || !mark.contains(":")) return null;
        String[] parts = mark.split(":");
        int surah, ayah;
        try {
            surah = Integer.parseInt(parts[0].trim());
            ayah = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if (surah < 1 || surah > 114 || ayah < 1) return null;

        LinearLayout card = Ui.card(a, true);
        card.addView(Ui.text(a, "آخر موضع", 12, Ui.GOLD, Ui.body(a)));
        TextView t = Ui.text(a, "سورة " + QuranReader.surahName(a, surah) + " — الآية "
                + Mushaf.arabic(ayah), 16, Ui.TEXT, Ui.display(a));
        t.setPadding(0, Ui.dp(a, 4), 0, 0);
        card.addView(t);
        final int s = surah, y = ayah;
        card.setOnClickListener(v -> openAyah(host, a, s, y));
        card.setLayoutParams(Ui.cardLp(a, 8));
        card.setContentDescription("آخر موضع");
        return card;
    }

    private static BaseAdapter indexAdapter(final Activity a, final FrameLayout host,
                                            final JSONArray surahs) {
        return new BaseAdapter() {
            @Override public int getCount() { return surahs.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                JSONObject s = surahs.optJSONObject(i);
                int number = s == null ? i + 1 : s.optInt("number", i + 1);
                String name = s == null ? "" : s.optString("name");
                int count = s == null ? 0 : s.optInt("ayah_count", 0);
                String where = s == null ? "" : s.optString("revelation");

                LinearLayout card = Ui.card(a, false);
                LinearLayout top = Ui.row(a);
                top.setGravity(Gravity.CENTER_VERTICAL);

                // رقم السورة شارة صغيرة في أول السطر (يمين) جنب الاسم، مش رقم سايب في الطرف
                TextView n = Ui.text(a, Mushaf.arabic(number), 14, Ui.GOLD, Ui.numbers(a));
                n.setGravity(Gravity.CENTER);
                n.setBackground(Ui.rounded(a, Ui.CARD_ALT, 12, Ui.BORDER, 1));
                n.setPadding(Ui.dp(a, 9), Ui.dp(a, 3), Ui.dp(a, 9), Ui.dp(a, 3));
                top.addView(n);

                TextView t = Ui.text(a, "سورة " + name, 17, Ui.TEXT, Ui.display(a));
                t.setPadding(Ui.dp(a, 10), 0, 0, 0);
                top.addView(t, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(top);

                String sub = Mushaf.arabic(count) + " آية";
                if (where != null && where.length() > 0) sub = sub + " · " + revelation(where);
                TextView c = Ui.text(a, sub, 12, Ui.MUTED, Ui.body(a));
                c.setPadding(0, Ui.dp(a, 4), 0, 0);
                card.addView(c);

                final int picked = number;
                card.setOnClickListener(v -> openSurah(host, a, picked));
                card.setLayoutParams(Ui.cardLp(a, 6));
                card.setContentDescription("سورة " + name);
                return card;
            }
        };
    }

    private static String revelation(String raw) {
        if ("Meccan".equalsIgnoreCase(raw)) return "مكية";
        if ("Medinan".equalsIgnoreCase(raw)) return "مدنية";
        return raw;
    }

    // ------------------------------------------------------------- السورة

    private static void openSurah(FrameLayout host, Activity a, int surah) {
        host.addView(surahView(a, host, surah));
    }

    private static void openAyah(FrameLayout host, Activity a, int surah, int ayah) {
        host.addView(ayahView(a, host, surah, ayah));
    }

    /** شاشة السورة: كل آية في سطر برقمها وأول كلماتها، والدوس عليها بيفتح تفسيرها. */
    static View surahView(final Activity a, final FrameLayout host, final int surah) {
        final JSONArray ayahs = ContentUi.array(
                ContentUi.array(ContentUi.quran(a), "surahs").optJSONObject(surah - 1), "ayahs");

        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, "سورة " + QuranReader.surahName(a, surah)
                + " — " + Mushaf.arabic(ayahs.length()) + " آية"));

        // البسملة في سطر لوحدها فوق الآيات، مش جوه الآية ١ (وفي التوبة مفيش بسملة)
        String basmala = basmalaLine(a, surah);
        if (!basmala.isEmpty()) page.addView(basmalaView(a, basmala));

        ListView list = new ListView(a);
        list.setDivider(null);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        list.setVerticalScrollBarEnabled(false);
        list.setContentDescription("آيات السورة");
        list.setAdapter(new BaseAdapter() {
            @Override public int getCount() { return ayahs.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                JSONObject ay = ayahs.optJSONObject(i);
                int number = ay == null ? i + 1 : ay.optInt("number", i + 1);
                String text = ay == null ? "" : ay.optString("text");

                LinearLayout card = Ui.card(a, false);
                TextView head = Ui.text(a, "الآية " + Mushaf.arabic(number), 13, Ui.GOLD, Ui.body(a));
                card.addView(head);
                TextView t = Ui.text(a, withoutBasmala(text, surah, number), 16, Ui.TEXT, Ui.body(a));
                t.setTextDirection(View.TEXT_DIRECTION_RTL);
                t.setGravity(Gravity.RIGHT);
                t.setMaxLines(1);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                t.setPadding(0, Ui.dp(a, 4), 0, 0);
                card.addView(t);

                final int picked = number;
                card.setOnClickListener(v -> openAyah(host, a, surah, picked));
                card.setLayoutParams(Ui.cardLp(a, 4));
                card.setContentDescription("آية " + Mushaf.arabic(number));
                return card;
            }
        });
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    // ------------------------------------------------------------- الآية

    /** شاشة الآية: نصها كامل، وتحته كارت التفسير من مصدره، وتنقّل للآية اللي قبلها واللي بعدها. */
    static View ayahView(final Activity a, final FrameLayout host, final int surah, final int ayah) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(detailHeader(a, "سورة " + QuranReader.surahName(a, surah)
                + " — الآية " + Mushaf.arabic(ayah)));

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 16), Ui.dp(a, 24));

        // البسملة بتظهر في سطر لوحدها فوق الآية ١، ومش بتدخل في نص الآية
        String basmala = ayah == 1 ? basmalaLine(a, surah) : "";
        if (!basmala.isEmpty()) box.addView(basmalaView(a, basmala));

        TextView text = Ui.text(a, QuranReader.ayahTextForDisplay(a, surah + ":" + ayah),
                19, Ui.TEXT, Ui.body(a));
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        text.setGravity(Gravity.RIGHT);
        text.setLineSpacing(Ui.dp(a, 8), 1f);
        text.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 12));
        text.setContentDescription("نص الآية");
        box.addView(text);

        final String ayahFav = Favs.ayah(surah, ayah);
        LinearLayout ayahActions = Ui.row(a);
        final TextView saveAyah = Ui.text(a, Favs.has(a, ayahFav) ? "الآية محفوظة ✓" : "حفظ الآية",
                11, Favs.has(a, ayahFav) ? Ui.MUTED : Ui.GOLD_DEEP, Ui.body(a));
        saveAyah.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
        saveAyah.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        saveAyah.setContentDescription("حفظ الآية");
        saveAyah.setOnClickListener(v -> {
            boolean now = Favs.toggle(a, ayahFav);
            saveAyah.setText(now ? "الآية محفوظة ✓" : "حفظ الآية");
            saveAyah.setTextColor(now ? Ui.MUTED : Ui.GOLD_DEEP);
        });
        ayahActions.addView(saveAyah);
        box.addView(ayahActions);

        box.addView(TafsirCard.build(a, surah, ayah, TafsirCard.defaultSource(), false),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout nav = Ui.row(a);
        // اتجاه الصف LTR مقصود: «قبلها» على اليمين و«بعدها» على الشمال، زي حركة القراءة العربية
        nav.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        nav.setPadding(0, Ui.dp(a, 12), 0, 0);
        int[] before = step(a, surah, ayah, -1);
        int[] after = step(a, surah, ayah, 1);
        if (after != null) {
            TextView next = navChip(a, "الآية اللي بعدها");
            next.setOnClickListener(v -> replaceTop(host, ayahView(a, host, after[0], after[1])));
            next.setContentDescription("الآية اللي بعدها");
            nav.addView(next);
        }
        if (before != null) {
            TextView prev = navChip(a, "الآية اللي قبلها");
            prev.setOnClickListener(v -> replaceTop(host, ayahView(a, host, before[0], before[1])));
            prev.setContentDescription("الآية اللي قبلها");
            nav.addView(prev);
        }
        box.addView(nav);

        TextView note = Ui.text(a,
                "النص بيتجيب من موقع المصدر نفسه وقت الطلب، وبينحفظ على جهازك أول مرة، "
                        + "فبعد كده بيفتح من غير نت. لو النت قطع قبل ما يتحمّل، بتظهر رسالة واضحة.",
                10, Ui.MUTED, Ui.body(a));
        note.setGravity(Gravity.RIGHT);
        note.setPadding(0, Ui.dp(a, 12), 0, 0);
        box.addView(note);

        TextView outside = Ui.text(a, TafsirSources.OUTSIDE_ONLY, 10, Ui.MUTED, Ui.body(a));
        outside.setGravity(Gravity.RIGHT);
        outside.setPadding(0, Ui.dp(a, 6), 0, 0);
        box.addView(outside);

        scroll.addView(box);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private static TextView navChip(Activity a, String label) {
        TextView t = Ui.text(a, label, 13, Ui.GOLD, Ui.body(a));
        t.setPadding(Ui.dp(a, 14), Ui.dp(a, 9), Ui.dp(a, 14), Ui.dp(a, 9));
        t.setBackground(Ui.rounded(a, Ui.CARD, 18, Ui.BORDER, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(a, 4), 0, Ui.dp(a, 4), 0);
        t.setLayoutParams(lp);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    /** الآية اللي قبل أو بعد، وبتلف على السور: آخر آية في سورة ← أول آية في اللي بعدها. */
    static int[] step(Activity a, int surah, int ayah, int dir) {
        if (dir < 0) {
            if (ayah > 1) return new int[]{surah, ayah - 1};
            if (surah > 1) return new int[]{surah - 1, QuranReader.ayahCount(a, surah - 1)};
            return null;
        }
        if (ayah < QuranReader.ayahCount(a, surah)) return new int[]{surah, ayah + 1};
        if (surah < 114) return new int[]{surah + 1, 1};
        return null;
    }

    /** بيدبدل آخر شاشة متفرعة بواحدة جديدة: التنقّل بين الآيات مش بيكدّس شاشات. */
    private static void replaceTop(FrameLayout host, View next) {
        int n = host.getChildCount();
        if (n > 0) host.removeViewAt(n - 1);
        host.addView(next);
    }

    // ------------------------------------------------------------- البحث

    /** نتيجة بحث واحدة: آية برقمها وأول كلماتها. */
    static final class Hit {
        final int surah;
        final int ayah;
        final String snippet;

        Hit(int surah, int ayah, String snippet) {
            this.surah = surah;
            this.ayah = ayah;
            this.snippet = snippet;
        }
    }

    /**
     * بيفهم اللي المستخدم كتبه: «٢:٢٥٥» أو «البقرة ٢٥٥» أو اسم سورة أو رقمها،
     * وبعدها بيدوّر بكلمات الآية في نص القرآن المخزّن. بيرجع آية واحدة على الأقل لو الرقم مفهوم.
     */
    static List<Hit> search(Activity a, String raw) {
        List<Hit> out = new ArrayList<>();
        int[] ref = parseRef(a, raw);
        if (ref != null) {
            if (ref[1] > 0) {
                out.add(new Hit(ref[0], ref[1], QuranReader.ayahTextForDisplay(a,
                        ref[0] + ":" + ref[1])));
            } else {
                // رقم سورة لوحده: أول آية فيها، والسورة نفسها بتفتح من الفهرس
                out.add(new Hit(ref[0], 1, QuranReader.ayahTextForDisplay(a, ref[0] + ":1")));
            }
        }
        String q = UnifiedSearch.norm(raw);
        if (q.length() >= 2) {
            for (Hit h : findAyahs(a, q, 100)) {
                boolean dup = false;
                for (Hit seen : out) {
                    if (seen.surah == h.surah && seen.ayah == h.ayah) { dup = true; break; }
                }
                if (!dup) out.add(h);
                if (out.size() >= 100) break;
            }
        }
        return out;
    }

    /** بحث نصي في آيات المصحف كله، بالنص المخزّن جوه التطبيق. q لازم يكون مطبّع. */
    static List<Hit> findAyahs(Activity a, String q, int limit) {
        List<Hit> out = new ArrayList<>();
        String[] texts = Index.texts(a);
        for (int i = 0; i < texts.length && out.size() < limit; i++) {
            if (!texts[i].contains(q)) continue;
            out.add(new Hit(Index.surah[i], Index.ayah[i], Index.raw[i]));
        }
        return out;
    }

    /**
     * فهرس مطبّع لكل آيات المصحف، بيتبني مرة واحدة في الذاكرة عشان البحث يبقى سريع
     * مع كل حرف بيكتبه المستخدم.
     */
    static final class Index {
        static String[] raw;
        static String[] texts;
        static int[] surah;
        static int[] ayah;

        static synchronized void build(Activity a) {
            if (texts != null) return;
            JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");
            int total = 0;
            for (int i = 0; i < surahs.length(); i++) {
                total += ContentUi.array(surahs.optJSONObject(i), "ayahs").length();
            }
            String[] r = new String[total];
            String[] t = new String[total];
            int[] s = new int[total];
            int[] n = new int[total];
            int k = 0;
            for (int i = 0; i < surahs.length(); i++) {
                JSONObject su = surahs.optJSONObject(i);
                JSONArray ayahs = ContentUi.array(su, "ayahs");
                for (int j = 0; j < ayahs.length(); j++) {
                    JSONObject ay = ayahs.optJSONObject(j);
                    r[k] = ay == null ? "" : withoutBasmala(ay.optString("text"),
                            su == null ? i + 1 : su.optInt("number", i + 1), j + 1);
                    t[k] = UnifiedSearch.norm(r[k]);
                    s[k] = su == null ? i + 1 : su.optInt("number", i + 1);
                    n[k] = ay == null ? j + 1 : ay.optInt("number", j + 1);
                    k++;
                }
            }
            raw = r;
            texts = t;
            surah = s;
            ayah = n;
        }

        static String[] texts(Activity a) {
            build(a);
            return texts;
        }
    }

    /** أرقام عربية → لاتينية، عشان «٢:٢٥٥» تتفهم زي «2:255». */
    static String latinDigits(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '٠' && ch <= '٩') ch = (char) ('0' + (ch - '٠'));
            else if (ch >= '۰' && ch <= '۹') ch = (char) ('0' + (ch - '۰'));
            b.append(ch);
        }
        return b.toString();
    }

    private static final Pattern NUM_REF =
            Pattern.compile("^\\s*(\\d{1,3})\\s*[:\\-,\\u060C\\s]\\s*(\\d{1,3})\\s*$");
    private static final Pattern NAME_REF =
            Pattern.compile("^\\s*(.+?)\\s*[:\\-,\\u060C\\s]\\s*(\\d{1,3})\\s*$");

    /**
     * بيرجع {سورة, آية} لو الكلام مفهوم كرقم، و{سورة, 0} لو رقم سورة لوحده، وnull لو ده بحث بكلمات.
     */
    static int[] parseRef(Activity a, String raw) {
        String s = latinDigits(raw == null ? "" : raw.trim());
        if (s.isEmpty()) return null;

        Matcher m = NUM_REF.matcher(s);
        if (m.matches()) {
            int surah = Integer.parseInt(m.group(1));
            int ayah = Integer.parseInt(m.group(2));
            if (surah >= 1 && surah <= 114 && ayah >= 1
                    && ayah <= QuranReader.ayahCount(a, surah)) {
                return new int[]{surah, ayah};
            }
            return null;
        }

        m = NAME_REF.matcher(s);
        if (m.matches()) {
            int surah = surahByName(a, m.group(1));
            int ayah = Integer.parseInt(m.group(2));
            if (surah > 0 && ayah >= 1 && ayah <= QuranReader.ayahCount(a, surah)) {
                return new int[]{surah, ayah};
            }
            return null;
        }

        if (s.matches("\\d{1,3}")) {
            int n = Integer.parseInt(s);
            if (n >= 1 && n <= 114) return new int[]{n, 0};
            return null;
        }

        int byName = surahByName(a, s);
        if (byName > 0) return new int[]{byName, 0};
        return null;
    }

    /** اسم السورة زي ما المستخدم بيكتبه: «البقرة»، «بقرة»، «سورة البقرة». */
    static int surahByName(Activity a, String raw) {
        String q = UnifiedSearch.norm(raw);
        q = q.replaceFirst("^سوره\\s+", "").replaceFirst("^سورة\\s+", "");
        if (q.isEmpty()) return 0;
        JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");
        for (int i = 0; i < surahs.length(); i++) {
            JSONObject s = surahs.optJSONObject(i);
            if (s == null) continue;
            String name = UnifiedSearch.norm(s.optString("name"));
            if (name.equals(q) || name.replaceFirst("^ال", "").equals(q)
                    || name.replaceFirst("^ال", "").equals(q.replaceFirst("^ال", ""))) {
                return s.optInt("number", i + 1);
            }
        }
        return 0;
    }

    private static BaseAdapter resultsAdapter(final Activity a, final FrameLayout host,
                                              final List<Hit> hits) {
        return new BaseAdapter() {
            @Override public int getCount() { return hits.isEmpty() ? 1 : hits.size(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                if (hits.isEmpty()) {
                    LinearLayout card = Ui.card(a, false);
                    card.addView(Ui.text(a, "مفيش نتيجة", 16, Ui.TEXT, Ui.display(a)));
                    TextView sub = Ui.text(a,
                            "جرّب رقم سورة، أو «٢:٢٥٥»، أو كلمات من الآية.", 12, Ui.MUTED,
                            Ui.body(a));
                    sub.setPadding(0, Ui.dp(a, 6), 0, 0);
                    card.addView(sub);
                    card.setLayoutParams(Ui.cardLp(a, 6));
                    return card;
                }
                final Hit h = hits.get(i);
                LinearLayout card = Ui.card(a, false);
                TextView head = Ui.text(a, "سورة " + QuranReader.surahName(a, h.surah)
                        + " — الآية " + Mushaf.arabic(h.ayah), 14, Ui.GOLD, Ui.display(a));
                card.addView(head);
                TextView t = Ui.text(a, h.snippet, 15, Ui.TEXT, Ui.body(a));
                t.setMaxLines(2);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                t.setPadding(0, Ui.dp(a, 4), 0, 0);
                card.addView(t);
                card.setOnClickListener(v -> openAyah(host, a, h.surah, h.ayah));
                card.setLayoutParams(Ui.cardLp(a, 4));
                card.setContentDescription("نتيجة " + h.surah + ":" + h.ayah);
                return card;
            }
        };
    }

    // ------------------------------------------------------------- البسملة

    /**
     * نص الآية للعرض: البسملة في أول السورة مش جزء من الآية ١ (غير الفاتحة)،
     * وفي التوبة مفيش بسملة أصلًا. البسملة بتتعرض في سطر لوحدها، ومش بتتحسب
     * جوه نص الآية في البحث ولا في النسخ.
     */
    static String withoutBasmala(String text, int surah, int ayah) {
        if (ayah != 1 || surah == 1 || surah == 9 || text == null) return text == null ? "" : text;
        String b = "بِسْمِ";
        if (!text.startsWith(b)) return text;
        int cut = text.indexOf(' ');
        if (cut < 0) return text;
        // البسملة أربع كلمات: بسم الله الرحمن الرحيم
        String[] parts = text.split(" ");
        if (parts.length < 5) return text;
        StringBuilder rest = new StringBuilder();
        for (int i = 4; i < parts.length; i++) {
            if (rest.length() > 0) rest.append(' ');
            rest.append(parts[i]);
        }
        return rest.toString().trim();
    }

    /** نص البسملة لو السورة ليها بسملة مستقلة (مش الفاتحة ومش التوبة). */
    static String basmalaLine(Activity a, int surah) {
        if (surah == 1 || surah == 9) return "";
        String first = QuranReader.ayahText(a, surah + ":1");
        String[] parts = first.split(" ");
        if (parts.length < 5 || !first.startsWith("بِسْمِ")) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            if (b.length() > 0) b.append(' ');
            b.append(parts[i]);
        }
        return b.toString();
    }

    private static TextView basmalaView(Activity a, String basmala) {
        TextView t = Ui.text(a, basmala, 18, Ui.GOLD, Ui.body(a));
        t.setTextDirection(View.TEXT_DIRECTION_RTL);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 10));
        t.setContentDescription("البسملة");
        return t;
    }

    // ------------------------------------------------------------- الهيدر

    private static View header(final Activity a, String title) {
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
        top.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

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
        t.setContentDescription("عنوان الشاشة");
        box.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return box;
    }
}
