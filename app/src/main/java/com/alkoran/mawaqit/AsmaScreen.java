package com.alkoran.mawaqit;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * أسماء الله الحسنى: الأسماء العربية بنصها وتشكيلها وترقيمها زي ما جت من المصدر،
 * من غير ترجمة ولا معنى مكتوب بالإيد. المصدر مكتوب تحت الشاشة.
 */
public final class AsmaScreen {

    public static final String ASSET = "content/asma.json";

    private AsmaScreen() {}

    public static JSONObject root(Activity a) {
        try {
            return new JSONObject(ContentUi.read(a, ASSET));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public static JSONArray names(Activity a) {
        JSONArray list = root(a).optJSONArray("names");
        return list == null ? new JSONArray() : list;
    }

    public static View create(final Activity a) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 6));
        TextView title = Ui.text(a, "أسماء الله الحسنى", 22, Ui.GOLD, Ui.display(a));
        head.addView(title);
        TextView sub = Ui.text(a, "تسعة وتسعون اسمًا، بالنص والترتيب من المصدر", 11, Ui.MUTED, Ui.body(a));
        sub.setPadding(0, Ui.dp(a, 4), 0, 0);
        head.addView(sub);
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 20));

        JSONArray list = names(a);
        for (int i = 0; i < list.length(); i++) {
            JSONObject n = list.optJSONObject(i);
            if (n == null) continue;
            LinearLayout row = new LinearLayout(a);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.rounded(a, Ui.CARD, 16, Ui.BORDER, 1));
            row.setPadding(Ui.dp(a, 14), Ui.dp(a, 10), Ui.dp(a, 14), Ui.dp(a, 10));
            Ui.rtl(row);

            TextView num = Ui.text(a, Mushaf.arabic(n.optInt("number")), 12, Ui.GOLD_DEEP, Ui.numbers(a));
            num.setGravity(Gravity.CENTER);
            num.setBackground(Ui.rounded(a, Ui.CARD_ALT, 20, Ui.GOLD_DEEP, 1));
            num.setPadding(Ui.dp(a, 8), Ui.dp(a, 2), Ui.dp(a, 8), Ui.dp(a, 2));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.setMarginEnd(Ui.dp(a, 12));
            row.addView(num, nlp);

            TextView name = Ui.text(a, n.optString("name"), 24, Ui.TEXT, Ui.display(a));
            name.setGravity(Gravity.END);
            row.addView(name, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(a, 6);
            body.addView(row, rlp);
        }

        JSONObject src = root(a).optJSONObject("source");
        if (src != null) {
            TextView note = Ui.text(a, "المصدر: " + src.optString("name") + "\n" + src.optString("url"),
                    10, Ui.MUTED, Ui.body(a));
            note.setPadding(0, Ui.dp(a, 14), 0, 0);
            note.setTextIsSelectable(true);
            body.addView(note);
        }

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }
}
