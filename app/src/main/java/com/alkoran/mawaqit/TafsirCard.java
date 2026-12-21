package com.alkoran.mawaqit;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * كارت التفسير اللي بيظهر مع الآية جوه القرآن.
 *
 * النص من المصدر نفسه وقت الطلب، بيتحفظ على الجهاز، وبيتعرض مع اسم المفسّر ورابط
 * المصدر. لو النت قطع بيظهر آخر نص محفوظ، ولو مفيش محفوظ بتظهر رسالة واضحة.
 */
final class TafsirCard {

    private static TafsirSources.Source defaultSource = TafsirSources.IBN_KATHIR;

    private TafsirCard() {}

    /** المفسّر الافتراضي في الكارت (ابن كثير)، وبيتغير في الاختبارات بس. */
    static TafsirSources.Source defaultSource() {
        return defaultSource;
    }

    static void setDefaultSourceForTests(TafsirSources.Source s) {
        defaultSource = s == null ? TafsirSources.IBN_KATHIR : s;
    }

    static LinearLayout build(final Activity a, final int surah, final int ayah,
                              final TafsirSources.Source initial) {
        return build(a, surah, ayah, initial, true);
    }

    /**
     * bounded = true: نص التفسير بيتحرك جوه الكارت في ارتفاع محدد، عشان الكارت
     * ما ياخدش الشاشة كلها والأزرار تفضل ظاهرة تحته (شيت الآية في المصحف).
     * bounded = false: النص بيمتد على طوله والصفحة كلها هي اللي بتتحرك.
     */
    static LinearLayout build(final Activity a, final int surah, final int ayah,
                              final TafsirSources.Source initial, final boolean bounded) {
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

        if (bounded) {
            // أقصى ارتفاع لنص التفسير: ٤٢٪ من الشاشة، والباقي للآية وللأزرار
            final int cap = Math.max(Ui.dp(a, 140),
                    (int) (a.getResources().getDisplayMetrics().heightPixels * 0.42f));
            ScrollView scroller = new ScrollView(a) {
                @Override
                protected void onMeasure(int widthSpec, int heightSpec) {
                    super.onMeasure(widthSpec,
                            View.MeasureSpec.makeMeasureSpec(cap, View.MeasureSpec.AT_MOST));
                }
            };
            scroller.setFillViewport(false);
            scroller.setVerticalScrollBarEnabled(true);
            scroller.setContentDescription("نص التفسير المتحرك");
            scroller.addView(body, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            card.addView(scroller, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            card.addView(body);
        }

        final TextView src = Ui.text(a, "", 10, Ui.MUTED, Ui.body(a));
        src.setGravity(Gravity.RIGHT);
        src.setPadding(0, Ui.dp(a, 8), 0, 0);
        src.setContentDescription("مصدر التفسير");
        card.addView(src);

        // اللينك لوحده في سطر منفصل بحروف لاتينية بس، عشان أرقامه تفضل زي ما هي للنسخ
        final TextView srcUrl = Ui.text(a, "", 10, Ui.MUTED, Ui.body(a));
        srcUrl.setGravity(Gravity.RIGHT);
        srcUrl.setPadding(0, Ui.dp(a, 2), 0, 0);
        srcUrl.setContentDescription("لينك المصدر");
        card.addView(srcUrl);

        // الأزرار تحت بعض بعرض الكارت، بنفس ستايل أزرار شيت الآية اللي بتظهر صح
        final LinearLayout open = chip(a, "اقرأ في المصدر — " + initial.textSource, true);
        LinearLayout.LayoutParams oLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        oLp.topMargin = Ui.dp(a, 10);
        card.addView(open, oLp);

        LinearLayout other = chip(a, "غيّر المفسّر", false);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.topMargin = Ui.dp(a, 8);
        card.addView(other, rLp);

        LinearLayout ksu = chip(a, "نسخة جامعة الملك سعود", false);
        LinearLayout.LayoutParams kLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        kLp.topMargin = Ui.dp(a, 8);
        card.addView(ksu, kLp);

        LinearLayout outside = chip(a, "الميسر على الموقع", false);
        LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        uLp.topMargin = Ui.dp(a, 8);
        card.addView(outside, uLp);

        final TextView openLabel = (TextView) open.getChildAt(0);
        final TafsirSources.Source[] current = {initial};
        final Runnable[] load = new Runnable[1];

        load[0] = () -> {
            final TafsirSources.Source s = current[0];
            openLabel.setText("اقرأ في المصدر — " + s.textSource);
            title.setText("تفسير الآية — " + s.name);
            src.setText("المصدر: " + s.textSource + " — " + s.name + "، " + s.author);
            srcUrl.setText("رابط التحقق: "
                    + s.textSourceUrl(surah, ayah).replaceFirst("^https?://", ""));
            final String have = TafsirText.cached(a, s, surah, ayah);
            if (!have.isEmpty()) {
                body.setText(Ui.arabicDigits(have));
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
                        body.setText(Ui.arabicDigits(got));
                    } else {
                        body.setText("مفيش نت ومفيش تفسير محفوظ للآية دي على جهازك."
                                + "\nالتفسير بيتحمّل أول مرة من موقع المصدر وبيتحفظ بعد كده."
                                + "\nجرّب تاني لما النت يرجع، أو اضغط «اقرأ في المصدر».");
                    }
                });
            }).start();
        };

        open.setOnClickListener(v -> TafsirSources.openUrl(a,
                current[0].textSourceUrl(surah, ayah)));
        ksu.setOnClickListener(v -> TafsirSources.openUrl(a,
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

    private static LinearLayout chip(Activity a, String label, boolean primary) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(Ui.rounded(a, primary ? Ui.CARD_ALT : Ui.CARD, 30,
                primary ? Ui.GOLD_DEEP : Ui.BORDER, 1));
        box.setContentDescription(label);
        TextView t = Ui.text(a, label, 12, primary ? Ui.GOLD : Ui.TEXT, Ui.body(a));
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        return box;
    }
}
