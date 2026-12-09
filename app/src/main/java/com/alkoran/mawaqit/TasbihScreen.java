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
import java.util.regex.Pattern;

/**
 * المسبحة: أنواع ذكر يختار منها المستخدم، وكل نوع نصه ومرجعه من «حصن المسلم» المضمّن
 * في التطبيق، وعدّاده محفوظ لوحده. مفيش أي نص ذكر مكتوب من عندنا.
 */
public final class TasbihScreen {

    /** نوع ذكر: الاسم، نص الذكر من المصدر، ومرجعه. */
    static final class Kind {
        final String id;
        final String label;
        final String text;
        final String reference;

        Kind(String id, String label, String text, String reference) {
            this.id = id;
            this.label = label;
            this.text = text;
            this.reference = reference;
        }
    }

    private static final String[][] SPEC = {
            {"tasbih", "تسبيح", "سبحان الله"},
            {"hamd", "تحميد", "الحمد لله"},
            {"takbir", "تكبير", "الله اكبر"},
            {"tahlil", "تهليل", "لا اله الا الله"},
            {"istighfar", "استغفار", "استغفر الله"},
            {"salah", "صلاة على النبي", "اللهم صل وسلم على نبينا محمد"},
    };

    private TasbihScreen() {}

    private static String bare(String s) {
        String t = s == null ? "" : s;
        t = Pattern.compile("[\\u064B-\\u0652\\u0670\\u0640]").matcher(t).replaceAll("");
        t = t.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
                .replace('ى', 'ي').replace('ة', 'ه');
        return t.trim().replaceAll("\\s+", " ");
    }

    /** الأنواع الستة بنصوصها من أذكار «حصن المسلم» المضمّنة. */
    static List<Kind> kinds(Activity a) {
        List<Kind> out = new ArrayList<>();
        List<JSONObject> items = new ArrayList<>();
        JSONArray sections = ContentUi.array(ContentUi.adhkar(a), "sections");
        for (int i = 0; i < sections.length(); i++) {
            JSONArray list = ContentUi.array(sections.optJSONObject(i), "items");
            for (int k = 0; k < list.length(); k++) {
                JSONObject it = list.optJSONObject(k);
                if (it != null) items.add(it);
            }
        }
        for (String[] spec : SPEC) {
            String want = bare(spec[2]);
            JSONObject best = null;
            for (JSONObject it : items) {
                String text = it.optString("text");
                if (!bare(text).startsWith(want)) continue;
                if (best == null || text.length() < best.optString("text").length()) best = it;
            }
            if (best == null) continue;
            out.add(new Kind(spec[0], spec[1], best.optString("text"),
                    best.optString("reference")));
        }
        return out;
    }

    public static View create(final Activity a) {
        final List<Kind> kinds = kinds(a);
        final LinearLayout page = new LinearLayout(a);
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
        head.addView(Ui.text(a, "المسبحة", 22, Ui.GOLD, Ui.display(a)),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(head);

        final LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(Ui.dp(a, 16), Ui.dp(a, 4), Ui.dp(a, 16), Ui.dp(a, 24));

        if (kinds.isEmpty()) {
            body.addView(Ui.emptyState(a, "مفيش أذكار متاحة", null), Ui.cardLp(a, 8));
            page.addView(body, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            return page;
        }

        final int[] current = {Math.max(0, indexOf(kinds, PrayerScheduler.prefs(a)
                .getString("tasbih_kind", kinds.get(0).id)))};
        final int[] target = {PrayerScheduler.prefs(a).getInt("tasbih_target", 33)};
        final int[] targets = {33, 99, 100};
        final List<TextView> targetChips = new ArrayList<>();

        final TextView label = Ui.text(a, "", 13, Ui.GOLD, Ui.display(a));
        label.setGravity(Gravity.CENTER);
        body.addView(label);

        android.graphics.Typeface quranFont;
        try {
            quranFont = android.graphics.Typeface.createFromAsset(a.getAssets(), "fonts/AmiriQuran.ttf");
        } catch (Exception e) {
            quranFont = Ui.body(a);
        }
        final TextView text = Ui.text(a, "", 18, Ui.TEXT, quranFont);
        text.setGravity(Gravity.CENTER);
        text.setLineSpacing(Ui.dp(a, 8), 1f);
        text.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 6));
        body.addView(text);

        final TextView reference = Ui.text(a, "", 11, Ui.MUTED, Ui.body(a));
        reference.setGravity(Gravity.CENTER);
        reference.setPadding(0, 0, 0, Ui.dp(a, 12));
        body.addView(reference);

        final TextView count = Ui.text(a, "", 64, Ui.GOLD, Ui.numbers(a));
        count.setGravity(Gravity.CENTER);
        final TextView ofTarget = Ui.text(a, "", 15, Ui.MUTED, Ui.body(a));
        ofTarget.setGravity(Gravity.CENTER);
        ofTarget.setPadding(Ui.dp(a, 8), Ui.dp(a, 22), 0, 0);
        LinearLayout countRow = new LinearLayout(a);
        countRow.setOrientation(LinearLayout.HORIZONTAL);
        countRow.setGravity(Gravity.CENTER);
        countRow.addView(count);
        countRow.addView(ofTarget);
        body.addView(countRow);

        final TextView targetLine = Ui.text(a, "", 13, Ui.MUTED, Ui.body(a));
        targetLine.setGravity(Gravity.CENTER);
        targetLine.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 14));
        body.addView(targetLine);

        final Runnable paint = () -> {
            Kind k = kinds.get(current[0]);
            label.setText(k.label);
            text.setText(k.text);
            String ref = k.reference == null ? "" : k.reference.trim();
            if (ref.length() > 120) ref = ref.substring(0, 120) + "…";
            reference.setText("حصن المسلم — " + Ui.arabicDigits(ref));
            int value = PrayerScheduler.prefs(a).getInt("tasbih_count_" + k.id, 0);
            count.setText(Mushaf.arabic(value));
            ofTarget.setText("من " + Mushaf.arabic(target[0]));
            targetLine.setText("اضغط الرقم للتسبيح، واضغط مطولاً للتصفير");
            for (int i = 0; i < targetChips.size(); i++) {
                styleTarget(targetChips.get(i), targets[i] == target[0]);
            }
        };

        // اختيار النوع: صفوف من تلاتة، كل الأنواع بتبان من غير قص ولا سحب
        final List<TextView> chips = new ArrayList<>();
        LinearLayout rows = new LinearLayout(a);
        rows.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int i = 0; i < kinds.size(); i++) {
            final int at = i;
            if (i % 3 == 0) {
                row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER);
                if (i > 0) row.setPadding(0, Ui.dp(a, 6), 0, 0);
                rows.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            TextView chip = Ui.text(a, kinds.get(i).label, 12, Ui.TEXT, Ui.body(a));
            chip.setGravity(Gravity.CENTER);
            chip.setMaxLines(2);
            chip.setPadding(Ui.dp(a, 4), Ui.dp(a, 8), Ui.dp(a, 4), Ui.dp(a, 8));
            chip.setOnClickListener(v -> {
                current[0] = at;
                PrayerScheduler.prefs(a).edit()
                        .putString("tasbih_kind", kinds.get(at).id).apply();
                for (int j = 0; j < chips.size(); j++) styleChip(chips.get(j), j == at);
                paint.run();
            });
            chips.add(chip);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
            row.addView(chip, lp);
        }
        if (row != null && kinds.size() % 3 != 0) {
            for (int k = kinds.size() % 3; k < 3; k++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
                lp.setMargins(Ui.dp(a, 3), 0, Ui.dp(a, 3), 0);
                row.addView(new View(a), lp);
            }
        }
        body.addView(rows);
        for (int j = 0; j < chips.size(); j++) styleChip(chips.get(j), j == current[0]);

        // الهدف
        LinearLayout pick = new LinearLayout(a);
        pick.setOrientation(LinearLayout.HORIZONTAL);
        pick.setGravity(Gravity.CENTER);
        pick.setPadding(0, Ui.dp(a, 12), 0, 0);
        for (int t : targets) {
            TextView b = Ui.text(a, Mushaf.arabic(t), 14, Ui.TEXT, Ui.numbers(a));
            b.setGravity(Gravity.CENTER);
            b.setBackground(Ui.rounded(a, Ui.CARD, 30, Ui.BORDER, 1));
            b.setPadding(Ui.dp(a, 18), Ui.dp(a, 8), Ui.dp(a, 18), Ui.dp(a, 8));
            b.setOnClickListener(v -> {
                target[0] = t;
                PrayerScheduler.prefs(a).edit().putInt("tasbih_target", t).apply();
                paint.run();
            });
            targetChips.add(b);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(Ui.dp(a, 5), 0, Ui.dp(a, 5), 0);
            pick.addView(b, lp);
        }
        body.addView(pick);

        // اهتزاز مع كل تسبيحة: مفتوح افتراضيًا وبيتقفل لو مش عاجبه
        LinearLayout vibRow = new LinearLayout(a);
        vibRow.setOrientation(LinearLayout.HORIZONTAL);
        vibRow.setGravity(Gravity.CENTER_VERTICAL);
        vibRow.setPadding(0, Ui.dp(a, 10), 0, 0);
        TextView vibLabel = Ui.text(a, "اهتزاز مع كل تسبيحة", 12, Ui.MUTED, Ui.body(a));
        vibRow.addView(vibLabel, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final android.widget.Switch vib = new android.widget.Switch(a);
        vib.setChecked(PrayerScheduler.prefs(a).getBoolean("tasbih_vibrate", true));
        vib.setOnCheckedChangeListener((b, checked) -> PrayerScheduler.prefs(a)
                .edit().putBoolean("tasbih_vibrate", checked).apply());
        vibRow.addView(vib);
        body.addView(vibRow);

        TextView button = Ui.text(a, "سبّح", 20, Ui.BG, Ui.display(a));
        button.setGravity(Gravity.CENTER);
        button.setBackground(Ui.rounded(a, Ui.GOLD, 26));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 62));
        blp.topMargin = Ui.dp(a, 20);
        button.setOnClickListener(v -> {
            Kind k = kinds.get(current[0]);
            int value = PrayerScheduler.prefs(a).getInt("tasbih_count_" + k.id, 0) + 1;
            PrayerScheduler.prefs(a).edit().putInt("tasbih_count_" + k.id, value).apply();
            buzz(a);
            paint.run();
        });
        button.setOnLongClickListener(v -> {
            Kind k = kinds.get(current[0]);
            PrayerScheduler.prefs(a).edit().putInt("tasbih_count_" + k.id, 0).apply();
            paint.run();
            return true;
        });
        body.addView(button, blp);

        paint.run();
        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    private static void styleTarget(TextView chip, boolean on) {
        chip.setTextColor(on ? Ui.BG : Ui.TEXT);
        chip.setBackground(Ui.rounded(chip.getContext(), on ? Ui.GOLD : Ui.CARD, 30,
                on ? Ui.GOLD_DEEP : Ui.BORDER, 1));
        chip.setTag(on ? "on" : "off");
    }

    private static void styleChip(TextView chip, boolean on) {
        chip.setTextColor(on ? Ui.BG : Ui.TEXT);
        chip.setBackground(Ui.rounded(chip.getContext(), on ? Ui.GOLD : Ui.CARD, 30,
                on ? Ui.GOLD_DEEP : Ui.BORDER, 1));
    }

    private static int indexOf(List<Kind> kinds, String id) {
        for (int i = 0; i < kinds.size(); i++) if (kinds.get(i).id.equals(id)) return i;
        return 0;
    }

    /** اهتزاز خفيف مع كل تسبيحة، وبيسكت لو الجهاز مش بيدعم الاهتزاز. */
    private static void buzz(Activity a) {
        if (!PrayerScheduler.prefs(a).getBoolean("tasbih_vibrate", true)) return;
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
