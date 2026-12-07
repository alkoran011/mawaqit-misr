package com.alkoran.mawaqit;

import android.app.Activity;
import android.media.MediaPlayer;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * شاشة المؤذنين: كل صوت أذان جنبه «استمع» و«اختيار»، وواحد بس بيشتغل في نفس الوقت،
 * والمصدر والترخيص مكتوبين تحت كل صوت.
 */
public final class MuezzinScreen {

    private static MediaPlayer player;
    private static int playing = -2;

    private MuezzinScreen() {}

    public static void stop() {
        try {
            if (player != null) {
                player.stop();
                player.release();
            }
        } catch (Exception ignored) {
        }
        player = null;
        playing = -2;
    }

    /** بيشغّل صوت واحد ويسكت اللي قبله. بيرجع true لو الصوت اشتغل. */
    public static boolean play(Activity a, int rawId, int tag) {
        stop();
        try {
            player = MediaPlayer.create(a, rawId);
            if (player == null) return false;
            player.setOnCompletionListener(m -> stop());
            player.start();
            playing = tag;
            return true;
        } catch (Exception e) {
            stop();
            return false;
        }
    }

    public static int playingForTests() {
        return playing;
    }

    public static View build(final Activity a) {
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 16));
        Ui.rtl(body);

        body.addView(row(a, Muezzins.APP_ADHAN, R.raw.adhan, "أذان التطبيق",
                "مضمّن في التطبيق — شغال من غير نت", "", "تسجيل داخلي"));

        for (int i = 0; i < Muezzins.LIST.length; i++) {
            Muezzins.M m = Muezzins.LIST[i];
            String author = m.author == null ? "" : m.author.trim();
            boolean named = author.length() > 0 && !"0".equals(author);
            // اسم الملف والترخيص في سطر لوحدهم: لو اتخلطوا بالنص العربي بيتقلب ترتيبهم
            // وبيتحوّل الرقم اللاتيني في الترخيص لرقم عربي في الآخر
            body.addView(row(a, i, m.raw, m.name,
                    m.title + " — " + m.licence, named ? author : "", m.source));
        }
        return body;
    }

    private static View row(final Activity a, final int index, final int raw,
                            String name, String details, String author, String source) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.rounded(a, Ui.CARD, 16, Ui.BORDER, 1));
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = Ui.text(a, name, 15, Ui.TEXT, Ui.display(a));
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final boolean[] chosen = {Muezzins.index(a) == index};
        final TextView pick = Ui.text(a, chosen[0] ? "مختار ✓" : "اختيار", 12,
                chosen[0] ? Ui.BG : Ui.GOLD, Ui.body(a));
        pick.setPadding(Ui.dp(a, 10), Ui.dp(a, 6), Ui.dp(a, 10), Ui.dp(a, 6));
        pick.setBackground(Ui.rounded(a, chosen[0] ? Ui.GOLD : Ui.CARD_ALT, 30,
                chosen[0] ? Ui.GOLD_DEEP : Ui.BORDER, 1));
        top.addView(pick);
        card.addView(top);

        TextView sub = Ui.text(a, details, 11, Ui.MUTED, Ui.body(a));
        sub.setGravity(Gravity.RIGHT);   // كل سطور الكارت على نفس الحافة اليمين زي باقي الشاشة
        sub.setPadding(0, Ui.dp(a, 4), 0, author.isEmpty() ? Ui.dp(a, 8) : Ui.dp(a, 2));
        card.addView(sub);
        if (!author.isEmpty()) {
            TextView who = Ui.text(a, author, 11, Ui.MUTED, Ui.body(a));
            who.setGravity(Gravity.RIGHT);
            who.setPadding(0, 0, 0, Ui.dp(a, 8));
            card.addView(who);
        }

        LinearLayout buttons = new LinearLayout(a);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        final TextView listen = Ui.text(a, "استمع", 12, Ui.GOLD, Ui.body(a));
        listen.setGravity(Gravity.CENTER);
        listen.setPadding(Ui.dp(a, 10), Ui.dp(a, 7), Ui.dp(a, 10), Ui.dp(a, 7));
        listen.setBackground(Ui.rounded(a, Ui.CARD_ALT, 30, Ui.BORDER, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(0, 0, Ui.dp(a, 6), 0);
        buttons.addView(listen, lp);

        final TextView stopBtn = Ui.text(a, "إيقاف", 12, Ui.MUTED, Ui.body(a));
        stopBtn.setGravity(Gravity.CENTER);
        stopBtn.setPadding(Ui.dp(a, 10), Ui.dp(a, 7), Ui.dp(a, 10), Ui.dp(a, 7));
        stopBtn.setBackground(Ui.rounded(a, Ui.CARD_ALT, 30, Ui.BORDER, 1));
        buttons.addView(stopBtn, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(buttons);

        listen.setOnClickListener(v -> {
            if (play(a, raw, index)) {
                listen.setText("شغال…");
            } else {
                listen.setText("الصوت مش متاح");
            }
        });
        stopBtn.setOnClickListener(v -> {
            stop();
            listen.setText("استمع");
        });
        pick.setOnClickListener(v -> {
            Muezzins.setIndex(a, index);
            pick.setText("مختار ✓");
            pick.setTextColor(Ui.BG);
            pick.setBackground(Ui.rounded(a, Ui.GOLD, 30, Ui.GOLD_DEEP, 1));
        });
        return card;
    }
}
