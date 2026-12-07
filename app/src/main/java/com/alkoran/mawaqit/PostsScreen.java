package com.alkoran.mawaqit;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.List;

/**
 * قسم التفاعل: كتابة منشور، قراءة المنشورات، إبلاغ، وحذف منشورك.
 *
 * النشر بين الناس محتاج إعداد Firebase (Firestore) وموافقة صاحب الحساب، فالشاشة
 * بتقول ده بوضوح في أولها، والمنشورات دلوقتي بتتحفظ على الجهاز نفسه. مفيش زرار
 * بيقول إنه بينشر لحد وهو مش بينشر.
 */
public final class PostsScreen {

    private PostsScreen() {}

    public static View create(final Activity a) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(a, 16), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 4));
        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6));
        back.setOnClickListener(v -> {
            if (a instanceof MainActivity) ((MainActivity) a).goBack();
        });
        head.addView(back);
        head.addView(Ui.text(a, "التفاعل", 20, Ui.GOLD, Ui.display(a)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 24));

        if (!PostsRepo.configured()) {
            LinearLayout banner = new LinearLayout(a);
            banner.setOrientation(LinearLayout.VERTICAL);
            banner.setBackground(Ui.rounded(a, Ui.CARD_ALT, 14, Ui.GOLD_DEEP, 1));
            banner.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
            banner.addView(Ui.text(a, "النشر بين الناس لسه محتاج إعداد Firebase", 13, Ui.GOLD_DEEP, Ui.display(a)));
            TextView note = Ui.text(a,
                    "اللي بتكتبه دلوقتي بيتحفظ على جهازك بس، ومحدش بيشوفه. أول ما إعداد Firebase يخلص، نفس الشاشة هتنشر للكل.",
                    11, Ui.MUTED, Ui.body(a));
            note.setLineSpacing(Ui.dp(a, 4), 1f);
            note.setPadding(0, Ui.dp(a, 4), 0, 0);
            banner.addView(note);
            body.addView(banner, spaced(a, 8));
        }

        // ---- كتابة منشور
        LinearLayout compose = new LinearLayout(a);
        compose.setOrientation(LinearLayout.VERTICAL);
        compose.setBackground(Ui.rounded(a, Ui.CARD, 16, Ui.BORDER, 1));
        compose.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));

        final EditText input = new EditText(a);
        input.setHint("اكتب منشورك…");
        input.setTextSize(14);
        input.setTextColor(Ui.TEXT);
        input.setHintTextColor(Ui.MUTED);
        input.setBackground(null);
        input.setMinLines(2);
        input.setGravity(Gravity.RIGHT | Gravity.TOP);
        compose.addView(input, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView error = Ui.text(a, "", 11, Ui.GOLD_DEEP, Ui.body(a));
        error.setPadding(0, Ui.dp(a, 4), 0, 0);
        compose.addView(error);

        final LinearLayout posts = new LinearLayout(a);
        posts.setOrientation(LinearLayout.VERTICAL);

        TextView send = Ui.text(a, "انشر", 15, Ui.BG, Ui.display(a));
        send.setGravity(Gravity.CENTER);
        send.setBackground(Ui.rounded(a, Ui.GOLD, 22));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 46));
        slp.topMargin = Ui.dp(a, 6);
        send.setOnClickListener(v -> {
            String text = input.getText().toString();
            String why = WordFilter.reasonToReject(text);
            if (!why.isEmpty()) {
                error.setText(why);
                return;
            }
            error.setText("");
            if (PostsRepo.add(a, text, System.currentTimeMillis())) {
                input.setText("");
                fill(a, posts);
            } else {
                error.setText("النص اترفض من الفلتر");
            }
        });
        compose.addView(send, slp);
        body.addView(compose, spaced(a, 8));

        body.addView(sectionLabel(a, "المنشورات"));
        body.addView(posts);
        fill(a, posts);

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** يعيد رسم قايمة المنشورات من المخزّن. */
    static void fill(Activity a, LinearLayout posts) {
        posts.removeAllViews();
        List<PostsRepo.Post> list = PostsRepo.all(a);
        if (list.isEmpty()) {
            TextView empty = Ui.text(a, "مفيش منشورات لسه — أول منشور يبقى بتاعك.", 13, Ui.MUTED, Ui.body(a));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 10));
            posts.addView(empty);
            return;
        }
        for (PostsRepo.Post p : list) {
            posts.addView(card(a, p, posts));
        }
    }

    private static View card(final Activity a, final PostsRepo.Post p, final LinearLayout posts) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.rounded(a, Ui.CARD, 16, Ui.BORDER, 1));
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));

        TextView text = Ui.text(a, p.text, TextSize.sp(a, 14), Ui.TEXT, Ui.body(a));
        text.setLineSpacing(Ui.dp(a, 4), 1f);
        card.addView(text);

        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(a, 8), 0, 0);

        TextView report = Ui.text(a, p.reported ? "تم الإبلاغ ✓" : "إبلاغ", 11,
                p.reported ? Ui.MUTED : Ui.GOLD_DEEP, Ui.body(a));
        report.setPadding(Ui.dp(a, 10), Ui.dp(a, 5), Ui.dp(a, 10), Ui.dp(a, 5));
        report.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        if (!p.reported) {
            report.setOnClickListener(v -> {
                PostsRepo.report(a, p.id);
                fill(a, posts);
            });
        }
        row.addView(report);

        TextView del = Ui.text(a, "حذف", 11, Ui.MUTED, Ui.body(a));
        del.setPadding(Ui.dp(a, 10), Ui.dp(a, 5), Ui.dp(a, 10), Ui.dp(a, 5));
        del.setBackground(Ui.rounded(a, Ui.CARD_ALT, 18, Ui.BORDER, 1));
        del.setOnClickListener(v -> {
            PostsRepo.remove(a, p.id);
            fill(a, posts);
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.rightMargin = Ui.dp(a, 6);
        row.addView(del, dlp);

        card.addView(row);
        return card;
    }

    private static View sectionLabel(Activity a, String s) {
        TextView t = Ui.text(a, s, 13, Ui.GOLD, Ui.display(a));
        t.setPadding(Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 4));
        return t;
    }

    private static LinearLayout.LayoutParams spaced(Activity a, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(a, topDp);
        return lp;
    }
}
