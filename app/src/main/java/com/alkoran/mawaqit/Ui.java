package com.alkoran.mawaqit;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Switch;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One place for the app's colours, fonts and card shapes. */
public final class Ui {

    // الألوان دي بتتغيّر مع الاتجاه (Theme). الافتراضي هو الخلفية الحالية نفسها.
    public static int BG = Color.parseColor("#0A0F1C");
    public static int BG2 = Color.parseColor("#0E1524");
    public static int CARD = Color.parseColor("#131C2E");
    public static int CARD_ALT = Color.parseColor("#1A2740");
    public static int BORDER = Color.parseColor("#22304A");
    public static int TEXT = Color.parseColor("#F5F7FB");
    public static int MUTED = Color.parseColor("#93A2BA");
    public static int GOLD = Color.parseColor("#E8C46A");
    public static int GOLD_DEEP = Color.parseColor("#C9A24A");
    // زوج ألوان السويتش (استثناء موثّق من قاعدة الأكسنت): التراك لازم يبان على الكارت
    // بفرق ٣:١ على الأقل في الوضعين، عشان المستخدم يفرّق مفتوح من مقفول من غير ما يقرا.
    public static int SWITCH_THUMB = Color.parseColor("#E8C46A");
    public static int SWITCH_TRACK_ON = Color.parseColor("#8A6E2E");
    public static int SWITCH_TRACK_OFF = Color.parseColor("#7A7364");
    public static int GREEN = Color.parseColor("#4ADE80");

    // ---------------------------------------------------------------- مقياس واحد للخطوط
    // كل الشاشات بتاخد أحجامها من السلّم ده، فمفيش حجم شاذ في شاشة لوحدها.
    public static final float[] TEXT_SCALE = {9f, 11f, 12f, 13f, 15f, 17f, 20f, 21f, 24f};

    /** يقرّب أي حجم لأقرب درجة في السلّم. الأحجام الخاصة (عدّاد التسبيح، آية المصحف) بتفضل زي ما هي. */
    public static float snapText(float size) {
        if (size < 8f || size > 26f) return size;
        float best = TEXT_SCALE[0];
        for (float v : TEXT_SCALE) if (Math.abs(size - v) < Math.abs(size - best)) best = v;
        return best;
    }

    // ---------------------------------------------------------------- شبكة المسافات والأقطار
    public static final int R_CHIP = 12, R_CARD = 16, R_SHEET = 20, R_BIG = 24, R_PILL = 30;

    /** أقطار الزوايا كلها من خمس درجات. */
    public static float snapRadius(float r) {
        if (r <= 0f) return 0f;
        if (r <= 13f) return R_CHIP;
        if (r <= 17f) return R_CARD;
        if (r <= 21f) return R_SHEET;
        if (r <= 26f) return R_BIG;
        return R_PILL;
    }

    /** مسافة على شبكة ٤: sp(c, 3) = ١٢dp. */
    public static int sp(Context c, int units) {
        return dp(c, units * 4);
    }

    // ---------------------------------------------------------------- الاتجاهات
    public static final int THEME_CURRENT = 0;   // الكحلي الحالي
    public static final int THEME_A = 1;         // كحلي أدفأ + نقش هندسي خفيف
    public static final int THEME_B = 2;         // تدرّج أخضر مزرق (لون المسجد وقت المغرب)
    public static final int THEME_C = 3;         // ورقي كريمي في اللايت، كحلي ناعم في الدارك

    public static int theme = THEME_CURRENT;
    public static boolean dark = true;
    public static float patternAlpha = 0f;
    public static int patternColor = 0;

    // الاختيار المحفوظ: الاتجاه الافتراضي A، والوضع تلقائي على حسب الموبايل.
    public static final String KEY_THEME = "ui_theme";
    public static final String KEY_MODE = "ui_mode";
    public static final int MODE_AUTO = 0;
    public static final int MODE_LIGHT = 1;
    public static final int MODE_DARK = 2;

    public static SharedPreferences prefs(Context c) {
        return PrayerScheduler.prefs(c);
    }

    public static int savedTheme(Context c) {
        int t = prefs(c).getInt(KEY_THEME, THEME_A);
        return (t >= THEME_CURRENT && t <= THEME_C) ? t : THEME_A;
    }

    public static int savedMode(Context c) {
        int m = prefs(c).getInt(KEY_MODE, MODE_AUTO);
        return (m >= MODE_AUTO && m <= MODE_DARK) ? m : MODE_AUTO;
    }

    public static boolean systemIsDark(Context c) {
        return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    /** بيقرا الاختيار المحفوظ ويطبّقه. لازم يتنادى قبل بناء أي شاشة. */
    public static void applySaved(Context c) {
        wallpaper = clampWallpaper(prefs(c).getInt("ui_wallpaper", -1));
        int mode = savedMode(c);
        boolean isDark = mode == MODE_LIGHT ? false : mode == MODE_DARK || systemIsDark(c);
        applyTheme(c, savedTheme(c), isDark);
    }

    public static void setTheme(Context c, int which) {
        prefs(c).edit().putInt(KEY_THEME, which).apply();
        applySaved(c);
    }

    public static void setMode(Context c, int mode) {
        prefs(c).edit().putInt(KEY_MODE, mode).apply();
        applySaved(c);
    }

    public static void applyTheme(Context c, int which, boolean isDark) {
        theme = which;
        dark = isDark;
        patternAlpha = 0f;
        patternColor = 0;
        if (which == THEME_A) {
            if (isDark) {
                set("#10131F", "#171B2B", "#1A1F31", "#232942", "#2E3550", "#F7F5F0", "#A3A8BC", "#E4C078");
                patternColor = 0xE4C078; patternAlpha = 0.05f;
            } else {
                set("#F7F4EC", "#EFEADF", "#FFFFFF", "#F3EEE3", "#E0D8C7", "#1B1A17", "#5F5A50", "#906824");
                patternColor = 0x8A6A2F; patternAlpha = 0.07f;
            }
        } else if (which == THEME_B) {
            if (isDark) {
                set("#0B2426", "#123A38", "#12312F", "#17403C", "#1F4F49", "#F2F7F4", "#9CB7AE", "#E6C27A");
            } else {
                set("#DCEBE3", "#CBE0D6", "#FFFFFF", "#EDF6F1", "#A3C2B3", "#10231D", "#476159", "#836220");
            }
        } else if (which == THEME_C) {
            if (isDark) {
                set("#14161C", "#1A1D25", "#1D212A", "#262B36", "#333A47", "#F4F1EA", "#A2A6B0", "#D9B978");
                patternColor = 0xD9B978; patternAlpha = 0.03f;
            } else {
                set("#FBF7EE", "#F3EDE0", "#FFFFFF", "#F6F0E4", "#E3D9C6", "#221E18", "#6B6355", "#8E6A28");
                patternColor = 0x7A5E2A; patternAlpha = 0.05f;
            }
        } else {
            set("#0A0F1C", "#0E1524", "#131C2E", "#1A2740", "#22304A", "#F5F7FB", "#93A2BA", "#E8C46A");
        }
        GOLD_DEEP = GOLD;
        SWITCH_THUMB = GOLD;
        if (isDark) {
            SWITCH_TRACK_ON = 0xFF8A6E2E;
            SWITCH_TRACK_OFF = 0xFF7A7364;
        } else {
            SWITCH_TRACK_ON = 0xFFA87F2A;
            SWITCH_TRACK_OFF = 0xFF9A8F78;
        }
        GREEN = isDark ? Color.parseColor("#4ADE80") : Color.parseColor("#1F7A45");
    }

    private static void set(String bg, String bg2, String card, String cardAlt, String border,
                            String text, String muted, String gold) {
        BG = Color.parseColor(bg);
        BG2 = Color.parseColor(bg2);
        CARD = Color.parseColor(card);
        CARD_ALT = Color.parseColor(cardAlt);
        BORDER = Color.parseColor(border);
        TEXT = Color.parseColor(text);
        MUTED = Color.parseColor(muted);
        GOLD = Color.parseColor(gold);
    }

    /** لون الـripple: الذهبي بشفافية، نفس اللون اللي في styles.xml. */
    public static int rippleColor() {
        return (GOLD & 0x00FFFFFF) | 0x33000000;
    }

    /** غلاف الـripple على أي خلفية، عشان الضغط يبان بلون الأكسنت مش لون النظام. */
    public static Drawable ripple(Drawable content) {
        return new RippleDrawable(ColorStateList.valueOf(rippleColor()), content, null);
    }

    /**
     * أي عنصر تفاعل جوه التطبيق بياخد أكسنت الاتجاه: السويتشات، الـcheckbox والراديو،
     * شريط التقدم، وحقل الكتابة. بيتنادى على الشجرة كلها بعد بناء الشاشة.
     */
    public static void tintInteractive(View root) {
        if (root == null) return;
        if (root instanceof Switch) {
            Switch sw = (Switch) root;
            // المقبض ذهبي في الحالتين، والفرق بين مفتوح ومقفول بيبان من التراك.
            // التراك بيتحط كلون صريح مش tint: تراك النظام شفاف ٣٠٪، فأي لون عليه
            // بيتلاشى في الغامق ومش بيوصل لفرق ٣:١ عن الكارت.
            sw.setThumbTintList(ColorStateList.valueOf(SWITCH_THUMB));
            sw.setTrackTintList(null);
            android.graphics.drawable.StateListDrawable track =
                    new android.graphics.drawable.StateListDrawable();
            track.addState(new int[]{android.R.attr.state_checked},
                    rounded(root.getContext(), SWITCH_TRACK_ON, R_PILL));
            track.addState(new int[]{},
                    rounded(root.getContext(), SWITCH_TRACK_OFF, R_PILL));
            sw.setTrackDrawable(track);
        } else if (root instanceof CompoundButton) {
            ((CompoundButton) root).setButtonTintList(ColorStateList.valueOf(GOLD));
        }
        if (root instanceof SeekBar) {
            SeekBar sb = (SeekBar) root;
            sb.setProgressTintList(ColorStateList.valueOf(GOLD));
            sb.setThumbTintList(ColorStateList.valueOf(GOLD));
        } else if (root instanceof ProgressBar) {
            ((ProgressBar) root).setProgressTintList(ColorStateList.valueOf(GOLD));
        }
        if (root instanceof EditText) {
            // الحقل ليه خلفيته الخاصة، فبنلوّن التحديد بس ومش بنلمس الخلفية
            EditText e = (EditText) root;
            e.setHighlightColor((GOLD & 0x00FFFFFF) | 0x66000000);
        }
        if (root instanceof TextView) {
            TextView tv = (TextView) root;
            CharSequence cur = tv.getText();
            if (cur != null) {
                String fixed = arabicDigits(cur.toString());
                if (!fixed.contentEquals(cur)) tv.setText(fixed);
            }
        }
        if (root instanceof Button) {
            Drawable bg = root.getBackground();
            if (bg != null && !(bg instanceof RippleDrawable)) root.setBackground(ripple(bg));
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) tintInteractive(g.getChildAt(i));
        }
    }

    /** خلفية الشاشة: لون أو تدرّج، وفوقه النقش لو الاتجاه فيه نقش. */
    /** خلفيات التطبيق: ألوان وتدرجات من هوية التطبيق بس، من غير أي صور. */
    public static final int[][] WALLPAPERS = {
            {0xFF08101F, 0xFF0E2233},
            {0xFF08101F, 0xFF0E2A2E},
            {0xFF0B0F14, 0xFF1A1420},
            {0xFF0A0F1C, 0xFF332718},
            {0xFF101418, 0xFF1B2430},
            {0xFF0C1018, 0xFF2A1620},
    };
    /** نفس الستة بس من عيلة الكريمي والذهبي، للوضع الفاتح — عشان النص يفضل مقروء. */
    public static final int[][] WALLPAPERS_LIGHT = {
            {0xFFFFFDF7, 0xFFCFDDEE},
            {0xFFFFFDF7, 0xFFCFE4D6},
            {0xFFFFFDF7, 0xFFE3D3EA},
            {0xFFFFFDF7, 0xFFE9CC92},
            {0xFFFDFCF8, 0xFFD8DEE7},
            {0xFFFFFDF7, 0xFFF3D2DB},
    };
    public static final String[] WALLPAPER_NAMES = {
            "أزرق", "أخضر", "بنفسجي", "ذهبي", "رمادي", "وردي"
    };
    /** -1 يعني خلفية الاتجاه نفسها (بدون خلفية مختارة). */
    public static int wallpaper = -1;

    public static int clampWallpaper(int index) {
        return Math.max(-1, Math.min(WALLPAPERS.length - 1, index));
    }

    /** هل خلفية الاتجاه الحالية فاتحة؟ بنقيسها من لون الخلفية نفسه مش من إعداد الوضع. */
    public static boolean lightBackground() {
        double l = (0.2126 * Color.red(BG) + 0.7152 * Color.green(BG) + 0.0722 * Color.blue(BG)) / 255.0;
        return l > 0.5;
    }

    /** الزوج اللي بيتطبّق فعلًا: نسخة غامقة على اتجاه غامق، ونسخة فاتحة على اتجاه فاتح. */
    public static int[] wallpaperPair(int index) {
        if (index < 0 || index >= WALLPAPERS.length) return new int[]{BG, BG2};
        return (lightBackground() ? WALLPAPERS_LIGHT : WALLPAPERS)[index];
    }

    public static void applyWallpaper(android.content.Context c, int index) {
        wallpaper = clampWallpaper(index);
        prefs(c).edit().putInt("ui_wallpaper", wallpaper).apply();
    }

    public static void paintBackground(View v) {
        // وضع القراءة: ورقة سادة، من غير نقش ولا تدرّج ولا خلفية
        if (TextSize.reading(v.getContext())) {
            v.setBackground(new ThemeBg(BG, BG2, false, 0, 0f,
                    v.getResources().getDisplayMetrics().density * 96f));
            return;
        }
        if (wallpaper >= 0 && wallpaper < WALLPAPERS.length) {
            int[] pair = wallpaperPair(wallpaper);
            v.setBackground(new ThemeBg(pair[0], pair[1], true, patternColor, patternAlpha,
                    v.getResources().getDisplayMetrics().density * 96f));
            return;
        }
        boolean gradient = theme == THEME_B;
        v.setBackground(new ThemeBg(BG, BG2, gradient, patternColor, patternAlpha, v.getResources()
                .getDisplayMetrics().density * 96f));
    }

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
        g.setCornerRadius(dp(c, snapRadius(radiusDp)));
        if (strokeDp > 0) g.setStroke(dp(c, strokeDp), strokeColor);
        return g;
    }

    private static final char[] AR_DIGITS = {'٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'};

    /** تحويل الأرقام لعربية مهما كان النص — للأرقام اللي لوحدها زي الوقت. */
    public static String arabicNumber(String s) {
        if (s == null || s.isEmpty()) return s;
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            b.append(ch >= '0' && ch <= '9' ? AR_DIGITS[ch - '0'] : ch);
        }
        return b.toString();
    }

    /** النص العربي بيتكتب بأرقام عربية: أي رقم إنجليزي جوه نص فيه حروف عربية بيتحوّل. */
    public static String arabicDigits(String s) {
        if (s == null || s.isEmpty()) return s;
        boolean arabic = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= 0x0600 && ch <= 0x06FF) { arabic = true; break; }
        }
        if (!arabic) return s;
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            b.append(ch >= '0' && ch <= '9' ? AR_DIGITS[ch - '0'] : ch);
        }
        return b.toString();
    }

    public static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
        TextView t = new TextView(c);
        t.setText(arabicDigits(s == null ? null : s.toString()));
        t.setTextSize(snapText(sp));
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
                ? rounded(c, CARD_ALT, R_CARD, GOLD_DEEP, 1)
                : rounded(c, CARD, R_CARD, BORDER, 1));
        card.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        return card;
    }

    /** حالة فاضي واحدة على مستوى التطبيق: عنوان + سطر توضيحي، بدل شاشة بيضا. */
    public static LinearLayout emptyState(Context c, String title, String sub) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(android.view.Gravity.CENTER);
        box.setPadding(dp(c, 20), dp(c, 28), dp(c, 20), dp(c, 28));
        box.setBackground(rounded(c, CARD, R_CARD, BORDER, 1));
        box.setLayoutParams(new LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView t = text(c, title, 17, TEXT, display(c));
        t.setGravity(android.view.Gravity.CENTER);
        box.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s2 = text(c, sub, 12, MUTED, body(c));
            s2.setGravity(android.view.Gravity.CENTER);
            s2.setPadding(0, dp(c, 6), 0, 0);
            box.addView(s2);
        }
        return box;
    }

    /** نفس شكل الحالة الموحّد، ومعاه مؤشر تحميل دوّار: لأول مرة بيتنزّل فيها الصوت. */
    public static LinearLayout loadingState(Context c, String title, String sub) {
        LinearLayout box = emptyState(c, title, sub);
        android.widget.ProgressBar pb = new android.widget.ProgressBar(c);
        pb.setIndeterminate(true);
        pb.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(GOLD));
        int sz = dp(c, 26);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.bottomMargin = dp(c, 10);
        box.addView(pb, 0, lp);
        return box;
    }

    public static LinearLayout.LayoutParams cardLp(Context c, float bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, bottomDp);
        return lp;
    }

    /** يوسّع الهامش السفلي لكل قائمة قابلة للسكرول، عشان آخر عنصر مايتغطّاش بالشريط السفلي. */
    public static void padScrollables(View root, int extra) {
        if (root instanceof android.widget.ScrollView || root instanceof android.widget.ListView
                || root instanceof android.widget.HorizontalScrollView) {
            root.setPadding(root.getPaddingLeft(), root.getPaddingTop(), root.getPaddingRight(),
                    Math.max(root.getPaddingBottom(), extra));
        }
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) padScrollables(g.getChildAt(i), extra);
        }
    }

    public static LinearLayout row(Context c) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(c, 4), dp(c, 8), dp(c, 4), dp(c, 8));
        return row;
    }
}
