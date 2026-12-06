package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One place for the app's colours, fonts and card shapes. */
public final class Ui {

    public static final int BG = Color.parseColor("#0A0F1C");
    public static final int BG2 = Color.parseColor("#0E1524");
    public static final int CARD = Color.parseColor("#131C2E");
    public static final int CARD_ALT = Color.parseColor("#1A2740");
    public static final int BORDER = Color.parseColor("#22304A");
    public static final int TEXT = Color.parseColor("#F5F7FB");
    public static final int MUTED = Color.parseColor("#93A2BA");
    public static final int GOLD = Color.parseColor("#E8C46A");
    public static final int GOLD_DEEP = Color.parseColor("#C9A24A");
    public static final int GREEN = Color.parseColor("#4ADE80");

    private static Typeface display, body, numbers;

    private Ui() {}

    public static Typeface display(Context c) {
        if (display == null) {
            try {
                display = Typeface.createFromAsset(c.getAssets(), "fonts/amiri_bold.ttf");
            } catch (Exception e) {
                display = Typeface.DEFAULT_BOLD;
            }
        }
        return display;
    }

    public static Typeface body(Context c) {
        if (body == null) {
            try {
                body = Typeface.createFromAsset(c.getAssets(), "fonts/naskh.ttf");
            } catch (Exception e) {
                body = Typeface.DEFAULT;
            }
        }
        return body;
    }

    public static Typeface numbers(Context c) {
        if (numbers == null) {
            try {
                numbers = Typeface.createFromAsset(c.getAssets(), "fonts/amiri.ttf");
            } catch (Exception e) {
                numbers = Typeface.DEFAULT;
            }
        }
        return numbers;
    }

    /** الواجهة عربية دايمًا: الاتجاه من غير ما نستنى الوراثة من الأب. */
    public static void rtl(android.view.View v) {
        v.setLayoutDirection(android.view.View.LAYOUT_DIRECTION_RTL);
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static GradientDrawable rounded(Context c, int color, float radiusDp) {
        return rounded(c, color, radiusDp, 0, 0);
    }

    public static GradientDrawable rounded(Context c, int color, float radiusDp, int strokeColor, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        if (strokeDp > 0) g.setStroke(dp(c, strokeDp), strokeColor);
        return g;
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (tf != null) t.setTypeface(tf);
        return t;
    }

    /** Section heading: small muted text above a group of rows. */
    public static TextView section(Context c, String s) {
        TextView t = text(c, s, 12, MUTED, body(c));
        t.setPadding(dp(c, 4), dp(c, 16), dp(c, 4), dp(c, 6));
        return t;
    }

    public static LinearLayout card(Context c, boolean accent) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(accent
                ? rounded(c, CARD_ALT, 20, GOLD_DEEP, 1)
                : rounded(c, CARD, 18, BORDER, 1));
        card.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        return card;
    }

    public static LinearLayout.LayoutParams cardLp(Context c, float bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, bottomDp);
        return lp;
    }

    public static LinearLayout row(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
        return row;
    }
}
