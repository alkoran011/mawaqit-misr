package com.alkoran.mawaqit;

import android.app.Activity;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * الصلاة على النبي: عدّاد مستقل محفوظ، وصيغ الصلاة على النبي بنصوصها ومراجعها،
 * وفضل الصلاة على النبي، كلها من البابين المخصصين في «حصن المسلم» المضمّن.
 * مفيش أي نص مكتوب من عندنا.
 */
public final class SalawatScreen {

    private static final String KEY_COUNT = "salawat_count";
    private static final String KEY_TARGET = "salawat_target";

    private SalawatScreen() {}

    /** صيغ الصلاة على النبي من المصدر المضمّن. */
    static List<JSONObject> items(Activity a) {
        return sectionItems(a, "dhikr");
    }

    /** فضل الصلاة على النبي من نفس المصدر. */
    static List<JSONObject> virtues(Activity a) {
        return sectionItems(a, "فضل");
    }

    private static List<JSONObject> sectionItems(Activity a, String kind) {
        List<JSONObject> out = new ArrayList<>();
        JSONArray sections = ContentUi.array(ContentUi.salawat(a), "sections");
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            if (sec == null || !kind.equals(sec.optString("kind"))) continue;
            JSONArray list = ContentUi.array(sec, "items");
            for (int k = 0; k < list.length(); k++) {
                JSONObject it = list.optJSONObject(k);
                if (it != null && it.optString("text").trim().length() > 0) out.add(it);
            }
        }
        return out;
    }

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
        head.addView(Ui.text(a, "الصلاة على النبي", 20, Ui.GOLD, Ui.display(a)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(head);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 6), Ui.dp(a, 16), Ui.dp(a, 24));

        final TextView count = Ui.text(a, "", 64, Ui.GOLD, Ui.numbers(a));
        count.setGravity(Gravity.CENTER);
        body.addView(count);

        final TextView targetLine = Ui.text(a, "", 12, Ui.MUTED, Ui.body(a));
        targetLine.setGravity(Gravity.CENTER);
        targetLine.setPadding(0, Ui.dp(a, 2), 0, Ui.dp(a, 14));
        body.addView(targetLine);

        final Runnable paint = () -> {
            count.setText(Mushaf.arabic(PrayerScheduler.prefs(a).getInt(KEY_COUNT, 0)));
            targetLine.setText("الهدف " + Mushaf.arabic(PrayerScheduler.prefs(a).getInt(KEY_TARGET, 100))
                    + " — اضغط الرقم للصلاة على النبي، واضغط مطولاً للتصفير");
        };

        TextView button = Ui.text(a, "صلِّ على النبي", 19, Ui.BG, Ui.display(a));
        button.setGravity(Gravity.CENTER);
        button.setBackground(Ui.rounded(a, Ui.GOLD, 26));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 60));
        blp.bottomMargin = Ui.dp(a, 16);
        button.setOnClickListener(v -> {
            int value = PrayerScheduler.prefs(a).getInt(KEY_COUNT, 0) + 1;
            PrayerScheduler.prefs(a).edit().putInt(KEY_COUNT, value).apply();
            buzz(a);
            paint.run();
        });
        button.setOnLongClickListener(v -> {
            PrayerScheduler.prefs(a).edit().putInt(KEY_COUNT, 0).apply();
            paint.run();
            return true;
        });
        body.addView(button, blp);

        List<JSONObject> items = items(a);
        if (items.isEmpty()) {
            body.addView(Ui.emptyState(a, "مفيش أذكار متاحة", null), Ui.cardLp(a, 8));
        }
        for (JSONObject it : items) {
            body.addView(card(a, it));
        }

        List<JSONObject> virtues = virtues(a);
        if (!virtues.isEmpty()) {
            body.addView(header(a, "فضل الصلاة على النبي"), spaced(a, 18));
            for (JSONObject it : virtues) {
                body.addView(card(a, it));
            }
        }

        paint.run();
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** كارت الذكر: النص فوق، وتحته مرجعه من الكتاب. */
    private static View card(Activity a, JSONObject it) {
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.rounded(a, Ui.CARD, 16, Ui.BORDER, 1));
        card.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
        TextView text = Ui.text(a, it.optString("text"), 15, Ui.TEXT, Ui.body(a));
        text.setLineSpacing(Ui.dp(a, 5), 1f);
        card.addView(text);
        TextView ref = Ui.text(a, "حصن المسلم — " + it.optString("reference"), 10, Ui.MUTED, Ui.body(a));
        ref.setPadding(0, Ui.dp(a, 6), 0, 0);
        card.addView(ref);
        return card;
    }

    private static View header(Activity a, String title) {
        TextView t = Ui.text(a, title, 15, Ui.GOLD, Ui.display(a));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private static LinearLayout.LayoutParams spaced(Activity a, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(a, topDp);
        lp.bottomMargin = Ui.dp(a, 8);
        return lp;
    }

    /** اهتزاز خفيف مع كل صلاة، وبيسكت لو الجهاز مش بيدعم الاهتزاز. */
    private static void buzz(Activity a) {
        try {
            Vibrator v = (Vibrator) a.getSystemService(Activity.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(18);
            }
        } catch (Exception ignored) {
        }
    }
}
