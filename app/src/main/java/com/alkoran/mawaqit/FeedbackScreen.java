package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * «اقترح / رأيك»: المستخدم يكتب اقتراح أو مشكلة، والنص بيتنسخ له، وبعدين بيفتح
 * فورم جوجل في المتصفح. لو النت واقف الزرار بيقول «محتاج نت» ومش بيعلّق.
 */
public final class FeedbackScreen {

    /** مكان واحد للينك: لما يوصل اللينك النهائي بيتحط هنا وبس. */
    public static final String FEEDBACK_FORM_URL =
            "https://docs.google.com/forms/d/e/1FAIpQLSdlX2OozzO9hsa8aUtgfXYSqzyyYy_jwmoFgvDqX6hwIyK91w/viewform";

    private FeedbackScreen() {}

    static boolean online(Context c) {
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkInfo info = cm.getActiveNetworkInfo();
        return info != null && info.isConnected();
    }

    public static View create(final Activity a) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 16), Ui.dp(a, 4));
        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
        back.setOnClickListener(v -> {
            if (a instanceof MainActivity) ((MainActivity) a).showHome();
        });
        head.addView(back);
        TextView title = Ui.text(a, "اقترح / رأيك", 22, Ui.GOLD, Ui.display(a));
        title.setPadding(Ui.dp(a, 8), 0, 0, 0);
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 24));

        TextView intro = Ui.text(a, "اكتب اقتراحك أو المشكلة وهتوصلنا على طول", 12, Ui.MUTED, Ui.body(a));
        intro.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 12));
        body.addView(intro);

        body.addView(Ui.text(a, "نوع الرسالة", 12, Ui.MUTED, Ui.body(a)));

        final String[] kind = {"اقتراح"};
        final TextView suggest = chip(a, "اقتراح", true);
        final TextView problem = chip(a, "مشكلة", false);
        LinearLayout kinds = new LinearLayout(a);
        kinds.setOrientation(LinearLayout.HORIZONTAL);
        kinds.setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 10));
        kinds.addView(suggest, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gap.setMarginStart(Ui.dp(a, 8));
        kinds.addView(problem, gap);
        body.addView(kinds);

        suggest.setOnClickListener(v -> {
            kind[0] = "اقتراح";
            paintChoice(a, suggest, problem);
        });
        problem.setOnClickListener(v -> {
            kind[0] = "مشكلة";
            paintChoice(a, problem, suggest);
        });

        body.addView(Ui.text(a, "اكتب رسالتك", 12, Ui.MUTED, Ui.body(a)));
        final EditText text = new EditText(a);
        text.setHint("اكتب هنا…");
        text.setTextSize(16);
        text.setTextColor(Ui.TEXT);
        text.setHintTextColor(Ui.MUTED);
        text.setBackground(Ui.rounded(a, Ui.CARD, 14, Ui.BORDER, 1));
        text.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        text.setMinLines(5);
        text.setGravity(Gravity.TOP | Gravity.RIGHT);
        text.setTextDirection(View.TEXT_DIRECTION_RTL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(a, 6);
        body.addView(text, tlp);

        final TextView status = Ui.text(a, "", 12, Ui.MUTED, Ui.body(a));
        status.setPadding(0, Ui.dp(a, 8), 0, 0);
        body.addView(status);

        final TextView open = chip(a, "افتح الفورم وابعت", true);
        open.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        olp.topMargin = Ui.dp(a, 12);
        body.addView(open, olp);

        final TextView copy = chip(a, "انسخ النص بس", false);
        copy.setPadding(Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(a, 8);
        body.addView(copy, clp);

        body.addView(Ui.text(a,
                "الفورم بيحتاج نت. النص بيتنسخ لوحده قبل ما الفورم يفتح، فالصقه في خانة الرسالة.",
                11, Ui.MUTED, Ui.body(a)));

        open.setOnClickListener(v -> {
            String message = text.getText().toString().trim();
            if (message.isEmpty()) {
                status.setText("اكتب رسالتك الأول");
                return;
            }
            if (FEEDBACK_FORM_URL.isEmpty()) {
                copyToClipboard(a, kind[0], message);
                status.setText("الفورم لسه مش متاح — النص اتنسخ، هتلاقيه في الحافظة");
                return;
            }
            if (!online(a)) {
                copyToClipboard(a, kind[0], message);
                status.setText("محتاج نت — النص اتنسخ ويفضل معاك");
                return;
            }
            copyToClipboard(a, kind[0], message);
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(FEEDBACK_FORM_URL));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                status.setText("النص اتنسخ — الصقه في الفورم");
            } catch (Exception e) {
                status.setText("مفيش متصفح على الجهاز — النص اتنسخ");
            }
        });

        copy.setOnClickListener(v -> {
            String message = text.getText().toString().trim();
            if (message.isEmpty()) {
                status.setText("اكتب رسالتك الأول");
                return;
            }
            copyToClipboard(a, kind[0], message);
            status.setText("النص اتنسخ");
            Toast.makeText(a, "النص اتنسخ", Toast.LENGTH_SHORT).show();
        });

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private static void copyToClipboard(Activity a, String kind, String message) {
        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) return;
        cm.setPrimaryClip(ClipData.newPlainText("رأي",
                "النوع: " + kind + "\n" + message));
    }

    private static void paintChoice(Activity a, TextView on, TextView off) {
        on.setTextColor(Ui.BG);
        on.setBackground(Ui.rounded(a, Ui.GOLD, 20));
        off.setTextColor(Ui.TEXT);
        off.setBackground(Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
    }

    private static TextView chip(Activity a, String label, boolean active) {
        TextView t = Ui.text(a, label, 14, active ? Ui.BG : Ui.TEXT, Ui.body(a));
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(a, 16), Ui.dp(a, 9), Ui.dp(a, 16), Ui.dp(a, 9));
        t.setBackground(active
                ? Ui.rounded(a, Ui.GOLD, 20)
                : Ui.rounded(a, Ui.CARD, 20, Ui.BORDER, 1));
        return t;
    }
}
