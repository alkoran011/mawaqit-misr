package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * أقرب المساجد من بيانات OpenStreetMap (ODbL) + مساجد المستخدم بإقامتها، محفوظة على الجهاز.
 * مفيش أي نداء شبكة: البيانات جوّه التطبيق.
 */
public final class MosquesScreen {

    static final double NEAR_KM = 5.0;
    static final int LIMIT = 20;
    private static final String KEY_USER = "user_mosques";
    private static JSONArray cache;

    private MosquesScreen() {}

    /** بيانات OSM لمصر: [{n, la, lo}]. */
    static JSONArray osm(Activity a) {
        if (cache == null) {
            try {
                cache = new JSONArray(ContentUi.read(a, "content/mosques-eg.json"));
            } catch (Exception e) {
                cache = new JSONArray();
            }
        }
        return cache;
    }

    static double km(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double s = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.min(1.0, Math.sqrt(s)));
    }

    /** أقرب المساجد بالمسافة، وبس اللي جوّه {@link #NEAR_KM} كيلومتر. */
    static List<JSONObject> nearest(JSONArray all, double lat, double lon) {
        List<JSONObject> out = new ArrayList<>();
        if (all == null) return out;
        for (int i = 0; i < all.length(); i++) {
            JSONObject m = all.optJSONObject(i);
            if (m == null) continue;
            double d = km(lat, lon, m.optDouble("la"), m.optDouble("lo"));
            if (d > NEAR_KM) continue;
            try {
                m.put("_km", d);
            } catch (Exception ignored) {
            }
            out.add(m);
        }
        Collections.sort(out, new Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject a, JSONObject b) {
                return Double.compare(a.optDouble("_km"), b.optDouble("_km"));
            }
        });
        return out.size() > LIMIT ? new ArrayList<>(out.subList(0, LIMIT)) : out;
    }

    static String nameOf(JSONObject m) {
        String n = m.optString("n").trim();
        return n.isEmpty() ? "مسجد" : n;
    }

    static SharedPreferences prefs(Activity a) {
        return a.getSharedPreferences(PrayerScheduler.PREFS, Activity.MODE_PRIVATE);
    }

    static JSONArray userMosques(Activity a) {
        try {
            return new JSONArray(prefs(a).getString(KEY_USER, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    static void saveUser(Activity a, JSONArray list) {
        prefs(a).edit().putString(KEY_USER, list.toString()).apply();
    }

    static String distanceText(double km) {
        if (km < 1.0) return Ui.arabicNumber(String.valueOf(Math.round(km * 1000))) + " م";
        return Ui.arabicNumber(String.format(java.util.Locale.US, "%.1f", km)) + " كم";
    }

    public static View create(final Activity a) {
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(page);
        Ui.rtl(page);

        LinearLayout top = new LinearLayout(a);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 16), Ui.dp(a, 6));
        TextView back = Ui.text(a, "رجوع", 13, Ui.GOLD, Ui.body(a));
        back.setPadding(Ui.dp(a, 8), Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 6));
        back.setOnClickListener(v -> {
            if (a instanceof MainActivity) ((MainActivity) a).goBack();
        });
        top.addView(back);
        TextView title = Ui.text(a, "المساجد", 21, Ui.GOLD, Ui.display(a));
        title.setPadding(Ui.dp(a, 8), 0, 0, 0);
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(top);

        ScrollView scroll = new ScrollView(a);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 14), Ui.dp(a, 24));
        fill(a, body);
        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** يعيد بناء محتوى الشاشة بعد أي تعديل من المستخدم. */
    static void fill(final Activity a, final LinearLayout body) {
        body.removeAllViews();

        double lat = PrayerScheduler.lat(a);
        double lon = PrayerScheduler.lon(a);
        JSONArray mine = userMosques(a);

        if (mine.length() > 0) {
            body.addView(Ui.text(a, "مساجدي", 15, Ui.GOLD, Ui.display(a)));
            for (int i = 0; i < mine.length(); i++) {
                final int at = i;
                final JSONObject m = mine.optJSONObject(i);
                if (m == null) continue;
                LinearLayout card = Ui.card(a, false);
                card.addView(Ui.text(a, nameOf(m), 16, Ui.TEXT, Ui.display(a)));
                String iq = iqamaLine(m);
                if (!iq.isEmpty()) {
                    TextView t = Ui.text(a, iq, 12, Ui.MUTED, Ui.body(a));
                    t.setPadding(0, Ui.dp(a, 4), 0, 0);
                    card.addView(t);
                }
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, Ui.dp(a, 8), 0, 0);
                TextView edit = Ui.text(a, "تعديل الإقامة", 12, Ui.GOLD, Ui.body(a));
                edit.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
                edit.setOnClickListener(v -> askMosque(a, body, at));
                LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                editLp.setMarginEnd(Ui.dp(a, 18));
                row.addView(edit, editLp);
                TextView del = Ui.text(a, "مسح", 12, Ui.MUTED, Ui.body(a));
                del.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 4));
                del.setOnClickListener(v -> {
                    JSONArray list = userMosques(a);
                    JSONArray out = new JSONArray();
                    for (int k = 0; k < list.length(); k++) {
                        if (k != at) out.put(list.optJSONObject(k));
                    }
                    saveUser(a, out);
                    fill(a, body);
                });
                row.addView(del);
                card.addView(row);
                body.addView(card, Ui.cardLp(a, 8));
            }
        }

        TextView add = Ui.text(a, "أضف مسجدك وإقامته", 14, Ui.GOLD, Ui.body(a));
        add.setGravity(Gravity.CENTER);
        add.setPadding(0, Ui.dp(a, 14), 0, Ui.dp(a, 14));
        add.setBackground(Ui.rounded(a, Ui.CARD, 16, Ui.BORDER, 1));
        add.setOnClickListener(v -> askMosque(a, body, -1));
        body.addView(add, Ui.cardLp(a, 10));

        body.addView(Ui.text(a, "أقرب المساجد (بيانات OpenStreetMap)", 15, Ui.GOLD, Ui.display(a)));
        List<JSONObject> near = nearest(osm(a), lat, lon);
        if (near.isEmpty()) {
            LinearLayout card = Ui.card(a, false);
            TextView empty = Ui.text(a,
                    "مفيش مساجد مسجّلة قريب منك في بيانات OpenStreetMap — تقدر تضيف مسجدك",
                    13, Ui.TEXT, Ui.body(a));
            empty.setLineSpacing(Ui.dp(a, 5), 1f);
            card.addView(empty);
            body.addView(card, Ui.cardLp(a, 8));
        } else {
            for (JSONObject m : near) {
                LinearLayout card = Ui.card(a, false);
                LinearLayout row = new LinearLayout(a);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                TextView name = Ui.text(a, nameOf(m), 15, Ui.TEXT, Ui.body(a));
                row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView dist = Ui.text(a, distanceText(m.optDouble("_km")), 12, Ui.MUTED, Ui.body(a));
                row.addView(dist);
                card.addView(row);
                body.addView(card, Ui.cardLp(a, 6));
            }
        }

        TextView credit = Ui.text(a,
                "بيانات المساجد من OpenStreetMap ومساهميها، تحت ترخيص ODbL. مفيش أي نداء شبكة — البيانات محفوظة جوّه التطبيق.",
                11, Ui.MUTED, Ui.body(a));
        credit.setLineSpacing(Ui.dp(a, 4), 1f);
        credit.setPadding(0, Ui.dp(a, 14), 0, 0);
        body.addView(credit);
    }

    static String iqamaLine(JSONObject m) {
        String[] names = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
        String[] keys = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < keys.length; i++) {
            String v = m.optString(keys[i]).trim();
            if (v.isEmpty()) continue;
            if (b.length() > 0) b.append(" · ");
            b.append(names[i]).append(" ").append(Ui.arabicNumber(v));
        }
        return b.length() == 0 ? "" : "الإقامة: " + b;
    }

    /** نافذة إضافة مسجد جديد (at = -1) أو تعديل إقامة مسجد المستخدم. */
    static void askMosque(final Activity a, final LinearLayout body, final int at) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(a, 18), Ui.dp(a, 8), Ui.dp(a, 18), Ui.dp(a, 8));
        Ui.rtl(box);

        JSONObject existing = at >= 0 ? userMosques(a).optJSONObject(at) : null;
        final EditText name = field(a, box, "اسم المسجد", existing == null ? "" : existing.optString("n"));
        final EditText[] iq = new EditText[5];
        String[] labels = {"إقامة الفجر", "إقامة الظهر", "إقامة العصر", "إقامة المغرب", "إقامة العشاء"};
        String[] keys = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
        for (int i = 0; i < 5; i++) {
            iq[i] = field(a, box, labels[i] + " (مثال ٤:٣٠)", existing == null ? "" : existing.optString(keys[i]));
        }
        TextView hint = Ui.text(a, "المسجد بيتسجّل على موقعك الحالي، والإقامة بتتحفظ على جهازك بس.",
                11, Ui.MUTED, Ui.body(a));
        hint.setPadding(0, Ui.dp(a, 6), 0, 0);
        box.addView(hint);

        new android.app.AlertDialog.Builder(a)
                .setTitle(at >= 0 ? "تعديل الإقامة" : "أضف مسجدك")
                .setView(box)
                .setPositiveButton("حفظ", (d, w) -> {
                    JSONArray list = userMosques(a);
                    JSONObject m;
                    try {
                        m = at >= 0 && list.optJSONObject(at) != null
                                ? list.optJSONObject(at) : new JSONObject();
                        if (at < 0) {
                            m.put("la", PrayerScheduler.lat(a));
                            m.put("lo", PrayerScheduler.lon(a));
                        }
                        m.put("n", name.getText().toString().trim());
                        for (int i = 0; i < 5; i++) {
                            m.put(keys[i], iq[i].getText().toString().trim());
                        }
                        if (at < 0) list.put(m);
                    } catch (Exception e) {
                        return;
                    }
                    saveUser(a, list);
                    fill(a, body);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static EditText field(Activity a, LinearLayout box, String label, String value) {
        TextView l = Ui.text(a, label, 12, Ui.MUTED, Ui.body(a));
        l.setPadding(0, Ui.dp(a, 8), 0, Ui.dp(a, 3));
        box.addView(l);
        EditText e = new EditText(a);
        e.setText(value);
        e.setTextSize(15);
        e.setSingleLine(true);
        e.setGravity(Gravity.RIGHT);
        e.setTextDirection(View.TEXT_DIRECTION_RTL);
        box.addView(e);
        return e;
    }
}
