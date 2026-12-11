package com.alkoran.mawaqit;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * أدعية من القرآن: النص من duas.json (قسم dua_quran) زي ما هو، وكل دعاء معاه مرجعه.
 * مفيش نص مكتوب هنا، والشاشة بتقرأ من الملف المتحقق بس.
 */
public final class QuranDuasScreen {

    public static final String CATEGORY = "dua_quran";

    private QuranDuasScreen() {}

    public static JSONObject category(Activity a) {
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            if (c != null && CATEGORY.equals(c.optString("id"))) return c;
        }
        return new JSONObject();
    }

    public static JSONArray items(Activity a) {
        return ContentUi.array(category(a), "items");
    }

    public static View create(final Activity a) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 6));
        head.addView(Ui.text(a, "أدعية من القرآن", 22, Ui.GOLD, Ui.display(a)));
        TextView sub = Ui.text(a, "كل دعاء بنصه ومرجعه من المصحف", 11, Ui.MUTED, Ui.body(a));
        sub.setPadding(0, Ui.dp(a, 4), 0, 0);
        head.addView(sub);
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 72));

        Typeface quran = null;
        try {
            quran = Typeface.createFromAsset(a.getAssets(), "fonts/AmiriQuran.ttf");
        } catch (Throwable ignored) {
            quran = Ui.display(a);
        }

        JSONArray list = items(a);
        for (int i = 0; i < list.length(); i++) {
            JSONObject d = list.optJSONObject(i);
            if (d == null) continue;
            LinearLayout card = new LinearLayout(a);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.rounded(a, Ui.CARD, 18, Ui.BORDER, 1));
            card.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 14));

            TextView text = Ui.text(a, d.optString("text"), 19, Ui.TEXT, quran);
            text.setGravity(Gravity.START);
            text.setLineSpacing(Ui.dp(a, 8), 1f);
            card.addView(text);

            TextView ref = Ui.text(a, d.optString("reference"), 11, Ui.GOLD_DEEP, Ui.body(a));
            ref.setPadding(0, Ui.dp(a, 10), 0, 0);
            card.addView(ref);

            final String favRef = Favs.dua(CATEGORY, d.optString("reference"));
            LinearLayout actions = Ui.row(a);
            final TextView save = Ui.text(a, Favs.has(a, favRef) ? "محفوظ ✓" : "حفظ", 11,
                    Favs.has(a, favRef) ? Ui.MUTED : Ui.GOLD_DEEP, Ui.body(a));
            save.setPadding(Ui.dp(a, 12), Ui.dp(a, 5), Ui.dp(a, 12), Ui.dp(a, 5));
            save.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
            save.setContentDescription("حفظ الدعاء");
            save.setOnClickListener(v -> {
                boolean now = Favs.toggle(a, favRef);
                save.setText(now ? "محفوظ ✓" : "حفظ");
                save.setTextColor(now ? Ui.MUTED : Ui.GOLD_DEEP);
            });
            actions.addView(save);
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.topMargin = Ui.dp(a, 8);
            card.addView(actions, alp);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Ui.dp(a, 10);
            body.addView(card, lp);
        }

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }
}
