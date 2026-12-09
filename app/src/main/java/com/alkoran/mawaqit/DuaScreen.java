package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;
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


/**
 * الأدعية: أقسام، وبحث، ومشاركة. كل دعاء بمصدره، والنص كما هو من المصدر.
 * مفيش عدّاد هنا: الدعاء مش حاجة بتتعدّ.
 */
public final class DuaScreen {

    private DuaScreen() {}

    public static View create(final Activity a) {
        final FrameLayout host = new FrameLayout(a);
        Ui.rtl(host);
        final JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");

        final LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        page.addView(header(a, "الأدعية"));

        EditText search = new EditText(a);
        search.setHint("ابحث في الأدعية");
        search.setTextSize(15);
        search.setTextColor(Ui.TEXT);
        search.setHintTextColor(Ui.MUTED);
        search.setBackground(Ui.rounded(a, Ui.CARD, 14, Ui.BORDER, 1));
        search.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 8));
        page.addView(search, slp);

        final ListView list = new ListView(a);
        list.setDivider(null);
        list.addHeaderView(dailyCard(a), null, false);
        list.setPadding(Ui.dp(a, 12), 0, Ui.dp(a, 12), Ui.dp(a, 12));
        page.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a1, int b, int c) { }
            @Override public void afterTextChanged(Editable e) {
                String q = bare(e.toString().trim());
                if (q.length() == 0) {
                    list.setAdapter(categoryAdapter(a, cats, host));
                } else {
                    list.setAdapter(resultsAdapter(a, searchResults(cats, q), host));
                }
            }
        });
        list.setAdapter(categoryAdapter(a, cats, host));

        host.addView(page);
        return host;
    }

    // ---------------------------------------------------------------- helpers

    /** كارت «دعاء اليوم» فوق الأقسام: نص من نفس الملف، بيتغيّر كل يوم. */
    static View dailyCard(final Activity a) {
        final DuaShare.Pick pick = DuaShare.ofDay(a);
        LinearLayout card = Ui.card(a, false);
        card.setBackground(Ui.rounded(a, Ui.CARD_ALT, 16, Ui.GOLD, 1));

        LinearLayout top = Ui.row(a);
        TextView label = Ui.text(a, "دعاء اليوم", 12, Ui.GOLD, Ui.body(a));
        top.addView(label, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView num = Ui.text(a, arabic(pick.index + 1) + " من " + arabic(pick.total),
                11, Ui.MUTED, Ui.body(a));
        top.addView(num);
        card.addView(top);

        if (pick.title != null && pick.title.length() > 0) {
            TextView c = Ui.text(a, pick.title, 11, Ui.MUTED, Ui.body(a));
            c.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 2));
            card.addView(c);
        }
        TextView t = Ui.text(a, pick.text, TextSize.sp(a, 17), Ui.TEXT, Ui.body(a));
        t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 7)), 1f);
        card.addView(t);

        LinearLayout row = Ui.row(a);
        TextView ref = Ui.text(a, Ui.arabicDigits(pick.reference == null ? "" : pick.reference),
                11, Ui.MUTED, Ui.body(a));
        ref.setMaxLines(3);
        row.addView(ref, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView share = Ui.text(a, "مشاركة كصورة", 12, Ui.GOLD, Ui.body(a));
        share.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
        share.setBackground(Ui.rounded(a, Ui.CARD, 18, Ui.BORDER, 1));
        share.setOnClickListener(v -> DuaShare.share(a, pick.title, pick.text, pick.reference));
        row.addView(share);
        card.addView(row);

        card.setLayoutParams(Ui.cardLp(a, 10));
        return card;
    }

    private static BaseAdapter categoryAdapter(final Activity a, final JSONArray cats,
                                               final FrameLayout host) {
        return new BaseAdapter() {
            @Override public int getCount() { return cats.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                JSONObject c = cats.optJSONObject(i);
                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, c == null ? "" : c.optString("title"), 17, Ui.TEXT, Ui.display(a)));
                TextView n = Ui.text(a, arabic(ContentUi.array(c, "items").length()) + " أدعية",
                        12, Ui.GOLD, Ui.body(a));
                n.setPadding(0, Ui.dp(a, 4), 0, 0);
                card.addView(n);
                card.setOnClickListener(v -> openCategory(host, c));
                card.setLayoutParams(Ui.cardLp(a, 8));
                return card;
            }
        };
    }

    /** نتيجة بحث: [{category, text, reference}] */
    private static JSONArray searchResults(JSONArray cats, String q) {
        JSONArray out = new JSONArray();
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            if (c == null) continue;
            JSONArray items = ContentUi.array(c, "items");
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                if (it == null) continue;
                String text = it.optString("text");
                if (bare(text).contains(q) || bare(it.optString("reference")).contains(q)) {
                    JSONObject row = new JSONObject();
                    try {
                        row.put("text", text);
                        row.put("reference", it.optString("reference"));
                        row.put("category", c.optString("title"));
                    } catch (Exception ignored) { }
                    out.put(row);
                }
            }
        }
        return out;
    }

    private static BaseAdapter resultsAdapter(final Activity a, final JSONArray rows,
                                              final FrameLayout host) {
        return new BaseAdapter() {
            @Override public int getCount() { return rows.length(); }
            @Override public Object getItem(int i) { return i; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View convert, ViewGroup parent) {
                JSONObject r = rows.optJSONObject(i);
                return duaCard(a, r.optString("text"), r.optString("reference"),
                        r.optString("notes"), r.optString("category"), host);
            }
        };
    }

    static View duaCard(final Activity a, String rawText, String rawReference,
                                String category, final FrameLayout host) {
        return duaCard(a, rawText, rawReference, "", category, host);
    }

    /** كارت دعاء: النص، وتحته الإسناد (كتاب + رقم)، وتحته الشرح لو موجود. */
    static View duaCard(final Activity a, String rawText, String rawReference, String rawNotes,
                                String category, final FrameLayout host) {
        final String text = rawText == null ? "" : rawText;
        final String reference = Ui.arabicDigits(rawReference == null ? "" : rawReference);
        LinearLayout card = Ui.card(a, false);
        if (category != null && category.length() > 0) {
            TextView c = Ui.text(a, category, 11, Ui.MUTED, Ui.body(a));
            c.setPadding(0, 0, 0, Ui.dp(a, 4));
            card.addView(c);
        }
        TextView t = Ui.text(a, text, TextSize.sp(a, 17), Ui.TEXT, Ui.body(a));
        t.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 7)), 1f);
        card.addView(t);

        String notes = rawNotes == null ? "" : rawNotes.trim();
        if (notes.length() > 0) {
            TextView n = Ui.text(a, notes, 11, Ui.MUTED, Ui.body(a));
            n.setLineSpacing(Ui.dp(a, 4), 1f);
            n.setPadding(0, Ui.dp(a, 6), 0, 0);
            card.addView(n);
        }

        LinearLayout row = Ui.row(a);
        TextView ref = Ui.text(a, reference, 11, Ui.MUTED, Ui.body(a));
        ref.setMaxLines(3);
        row.addView(ref, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView share = Ui.text(a, "مشاركة", 12, Ui.GOLD, Ui.body(a));
        share.setPadding(Ui.dp(a, 12), Ui.dp(a, 6), Ui.dp(a, 12), Ui.dp(a, 6));
        share.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        share.setOnClickListener(v -> DuaShare.share(a, category, text, reference));
        row.addView(share);
        card.addView(row);
        card.setLayoutParams(Ui.cardLp(a, 8));
        return card;
    }

    private static void openCategory(final FrameLayout host, final JSONObject c) {
        host.addView(categoryPage((Activity) host.getContext(), c, host));
    }

    /** شاشة قسم أدعية لوحده. */
    static View categoryPage(final Activity a, final JSONObject c, final FrameLayout host) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);
        page.addView(detailHeader(a, c.optString("title"), host));

        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 20));

        String note = c.optString("note");
        if (note.length() > 0) {
            TextView n = Ui.text(a, note, 12, Ui.MUTED, Ui.body(a));
            n.setLineSpacing(Ui.dp(a, 4), 1f);
            n.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 8));
            body.addView(n);
        }
        final JSONArray items = ContentUi.array(c, "items");
        final Runnable[] fill = new Runnable[1];
        fill[0] = () -> {
            body.removeAllViews();
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                body.addView(duaCard(a, it.optString("text"), it.optString("source"),
                        it.optString("notes"), "", host));
            }
        };
        page.addView(TextSize.chips(a, () -> fill[0].run()));
        fill[0].run();

        ScrollView s = new ScrollView(a);
        s.setFillViewport(true);
        s.addView(body);
        page.addView(s, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private static View header(final Activity a, String title) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(box);
        box.setPadding(Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 4));

        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
        back.setOnClickListener(v -> {
            if (a instanceof MainActivity) ((MainActivity) a).goBack();
        });
        box.addView(back);

        TextView t = Ui.text(a, title, 22, Ui.GOLD, Ui.display(a));
        t.setPadding(Ui.dp(a, 8), 0, 0, 0);
        box.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return box;
    }

    private static View detailHeader(final Activity a, String title, final FrameLayout host) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(box);
        box.setPadding(Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 6));

        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
        back.setOnClickListener(v -> {
            ViewGroup parent = (ViewGroup) box.getParent();
            if (parent != null) host.removeView(parent);
        });
        box.addView(back);

        TextView t = Ui.text(a, title, 19, Ui.TEXT, Ui.display(a));
        t.setPadding(Ui.dp(a, 8), 0, 0, 0);
        box.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return box;
    }

    /** الأرقام العربية للعرض. */
    static String arabic(int n) {
        String s = String.valueOf(n);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            b.append(c >= '0' && c <= '9' ? (char) ('٠' + (c - '0')) : c);
        }
        return b.toString();
    }

    /** نص البحث بدون تشكيل، عشان البحث يلاقي الكلمة مشكّلة أو لا. */
    static String bare(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean mark = (c >= 0x0610 && c <= 0x061A) || (c >= 0x064B && c <= 0x0655)
                    || c == 0x0670 || c == 0x0640;
            if (!mark) b.append(c);
        }
        return b.toString();
    }
}
