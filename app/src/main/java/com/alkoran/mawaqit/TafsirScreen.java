package com.alkoran.mawaqit;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * شاشة التفسير: بتفتح من أيقونة «التفسير» في الشاشة الرئيسية، وبتعرض تفسير الآية
 * اللي عليها العلامة من مصدر معتمد، مع اسم المفسّر ورابط المصدر.
 */
public final class TafsirScreen {

    private TafsirScreen() {}

    public static View create(Context c) {
        ScrollView scroll = new ScrollView(c);
        scroll.setFillViewport(true);

        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(c, 18), Ui.dp(c, 18), Ui.dp(c, 18), Ui.dp(c, 24));

        TextView title = Ui.text(c, "التفسير", 20, Ui.GOLD, Ui.display(c));
        title.setGravity(Gravity.RIGHT);
        box.addView(title);

        String mark = QuranReader.mark(c);
        int surah = 1, ayah = 1;
        if (mark != null && mark.contains(":")) {
            String[] p = mark.split(":");
            try {
                int s = Integer.parseInt(p[0].trim());
                int a2 = Integer.parseInt(p[1].trim());
                if (s >= 1 && a2 >= 1) { surah = s; ayah = a2; }
            } catch (NumberFormatException ignored) {
                // علامة قديمة بايظة: بنرجع لأول المصحف
            }
        }

        TextView where = Ui.text(c,
                "الآية اللي عليها العلامة: " + QuranReader.surahName(c, surah)
                        + " — الآية " + Mushaf.arabic(ayah),
                12, Ui.MUTED, Ui.body(c));
        where.setGravity(Gravity.RIGHT);
        where.setContentDescription("الآية المختارة");
        where.setPadding(0, Ui.dp(c, 6), 0, Ui.dp(c, 10));
        box.addView(where);

        TextView text = Ui.text(c, QuranReader.ayahTextForDisplay(c, surah + ":" + ayah),
                19, Ui.TEXT, Ui.body(c));
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        text.setGravity(Gravity.RIGHT);
        text.setLineSpacing(Ui.dp(c, 8), 1f);
        text.setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 12));
        box.addView(text);

        LinearLayout card = TafsirCard.build((android.app.Activity) c, surah, ayah,
                TafsirCard.defaultSource());
        box.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView note = Ui.text(c,
                "النص بيتجيب من موقع المصدر نفسه وقت الطلب، وبينحفظ على جهازك أول مرة، "
                        + "فبعد كده بيفتح من غير نت. لو النت قطع قبل ما يتحمّل، بتظهر رسالة واضحة.",
                10, Ui.MUTED, Ui.body(c));
        note.setGravity(Gravity.RIGHT);
        note.setPadding(0, Ui.dp(c, 12), 0, 0);
        box.addView(note);

        TextView outside = Ui.text(c, TafsirSources.OUTSIDE_ONLY, 10, Ui.MUTED, Ui.body(c));
        outside.setGravity(Gravity.RIGHT);
        outside.setPadding(0, Ui.dp(c, 6), 0, 0);
        box.addView(outside);

        scroll.addView(box);
        return scroll;
    }
}
