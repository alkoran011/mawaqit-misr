package com.alkoran.mawaqit;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * كارت التفسير اللي بيظهر مع الآية جوه القرآن.
 *
 * النص من المصدر نفسه وقت الطلب، بيتحفظ على الجهاز، وبيتعرض مع اسم المفسّر ورابط
 * المصدر. لو النت قطع بيظهر آخر نص محفوظ، ولو مفيش محفوظ بتظهر رسالة واضحة.
 */
final class TafsirCard {

    private static final int SHOWN_CHARS = 5000;

    private TafsirCard() {}

    static LinearLayout build(final Activity a, final int surah, final int ayah,
                              final TafsirSources.Source initial) {
        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.rounded(a, Ui.CARD_ALT, 14, Ui.BORDER, 1));
        card.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        card.setContentDescription("كارت التفسير");

        final TextView title = Ui.text(a, "", 12, Ui.GOLD, Ui.display(a));
        title.setGravity(Gravity.RIGHT);
        title.setContentDescription("عنوان التفسير");
        card.addView(title);

        final TextView body = Ui.text(a, "", 14, Ui.TEXT, Ui.body(a));
        body.setTextDirection(View.TEXT_DIRECTION_RTL);
        body.setGravity(Gravity.RIGHT);
        body.setLineSpacing(Ui.dp(a, TextSize.lineExtra(a, 4f)), 1f);
        body.setPadding(0, Ui.dp(a, 6), 0, 0);
        body.setContentDescription("نص التفسير");
        card.addView(body);

        final TextView src = Ui.text(a, "", 10, Ui.MUTED, Ui.body(a));
        src.setGravity(Gravity.RIGHT);
        src.setPadding(0, Ui.dp(a, 8), 0, 0);
        src.setContentDescription("مصدر التفسير");
        card.addView(src);

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Ui.rtl(row);
        TextView open = chip(a, "اقرأ في المصدر", true);
        TextView other = chip(a, "غيّر المفسّر", false);
        TextView outside = chip(a, "الميسر على الموقع", false);
        LinearLayout.LayoutParams w = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        w.topMargin = Ui.dp(a, 10);
        row.addView(open, w);
        LinearLayout.LayoutParams w2 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        w2.topMargin = Ui.dp(a, 10);
        w2.setMarginStart(Ui.dp(a, 6));
        row.addView(other, w2);
        LinearLayout.LayoutParams w3 = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        w3.topMargin = Ui.dp(a, 10);
        w3.setMarginStart(Ui.dp(a, 6));
        row.addView(outside, w3);
        card.addView(row);

        final TafsirSources.Source[] current = {initial};
        final Runnable[] load = new Runnable[1];

        load[0] = () -> {
            final TafsirSources.Source s = current[0];
            title.setText("تفسير الآية — " + s.name);
            src.setText("المصدر: " + s.author + " — " + s.site);
            final String have = TafsirText.cached(a, s, surah, ayah);
            if (!have.isEmpty()) {
                body.setText(Ui.arabicDigits(shorten(have)));
                return;
            }
            body.setText("بيتحمّل التفسير من المصدر…");
            final TafsirSources.Source asked = s;
            new Thread(() -> {
                String text = null;
                try {
                    text = TafsirText.load(a.getApplicationContext(), asked, surah, ayah);
                } catch (Exception ignored) {
                    // الشبكة قطعت أو المصدر رفض: بنقول للمستخدم بصراحة
                }
                final String got = text;
                a.runOnUiThread(() -> {
                    if (current[0] != asked) return;
                    if (got != null && !got.trim().isEmpty()) {
                        body.setText(Ui.arabicDigits(shorten(got)));
                    } else {
                        body.setText("مفيش نت ومفيش تفسير محفوظ للآية دي على جهازك."
                                + "\nالتفسير بيتحمّل أول مرة من موقع المصدر وبيتحفظ بعد كده."
                                + "\nجرّب تاني لما النت يرجع، أو اضغط «اقرأ في المصدر».");
                    }
                });
            }).start();
        };

        open.setOnClickListener(v -> TafsirSources.openUrl(a,
                current[0].ksuUrl(surah, ayah)));
        outside.setOnClickListener(v -> TafsirSources.openUrl(a,
                TafsirSources.muyassarUrl(surah, ayah)));
        other.setOnClickListener(v -> {
            String[] labels = new String[TafsirSources.ALL.length];
            for (int i = 0; i < labels.length; i++) {
                labels[i] = TafsirSources.ALL[i].name + " — " + TafsirSources.ALL[i].author;
            }
            new AlertDialog.Builder(a)
                    .setTitle("اختار المفسّر")
                    .setItems(labels, (d, which) -> {
                        current[0] = TafsirSources.ALL[which];
                        load[0].run();
                    })
                    .setNegativeButton("إغلاق", null)
                    .show();
        });

        load[0].run();
        return card;
    }

    private static String shorten(String text) {
        if (text.length() <= SHOWN_CHARS) return text;
        return text.substring(0, SHOWN_CHARS).trim()
                + "\n\n… باقي التفسير على موقع المصدر.";
    }

    private static TextView chip(Activity a, String label, boolean primary) {
        TextView t = Ui.text(a, label, 11, primary ? Ui.BG : Ui.GOLD,
                primary ? Typeface.DEFAULT_BOLD : Ui.body(a));
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setBackground(Ui.rounded(a, primary ? Ui.GOLD : Ui.CARD, Ui.R_CHIP,
                primary ? Ui.GOLD : Ui.BORDER, 1));
        t.setPadding(Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10));
        return t;
    }
}
