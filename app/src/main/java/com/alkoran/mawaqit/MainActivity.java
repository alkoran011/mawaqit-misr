package com.alkoran.mawaqit;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.icu.util.IslamicCalendar;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_LOCATION = 7;
    private static final int REQ_NOTIFICATIONS = 8;
    private static final int REQ_SOUND_FILE = 9;
    private static final int REQ_RINGTONE = 10;
    private static final String PREFS = "mawaqit";
    private static final String[] PRAYERS = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final int[] PRAYER_INDEXES = {0, 2, 3, 4, 5};
    private static final String[] HIJRI_MONTHS = {
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };

    private static final int BG = Color.parseColor("#0B1220");
    private static final int CARD = Color.parseColor("#16233A");
    private static final int CARD_NEXT = Color.parseColor("#1B3A2C");
    private static final int TEXT = Color.parseColor("#F2F5FA");
    private static final int MUTED = Color.parseColor("#8FA0B8");
    private static final int GOLD = Color.parseColor("#E8C46A");
    private static final int GREEN = Color.parseColor("#4ADE80");

    private double lat = 30.0444;
    private double lon = 31.2357;
    private String cityName = "القاهرة";

    private SharedPreferences prefs;
    private TextView cityView, dateView, hijriView;
    private TextView nextName, nextTime, nextCountdown, nextLabel;
    private final LinearLayout[] rows = new LinearLayout[6];
    private final TextView[] timeViews = new TextView[6];
    private final ImageView[] bells = new ImageView[6];
    private View timesPage, qiblaPage, adhkarPage, notifPage;
    private TextView tabTimes, tabQibla, tabAdhkar, tabNotif;
    private Switch masterSwitch;
    private boolean pendingEnable = false;
    private QiblaView qiblaView;
    private TextView qiblaInfo;

    private TextView timesNote, soundLabel, methodButton;
    private final Button[] preButtons = new Button[6];
    private final TextView[] offsetViews = new TextView[6];

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            updateCountdown();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(30.0444)));
        lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(31.2357)));
        cityName = prefs.getString("city", "القاهرة");

        setContentView(buildUi());
        PrayerScheduler.initChannels(this);
        if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
        refreshTimes();
        MawaqitWidget.refreshAll(this);
        ensureLocation();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor, int strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) g.setStroke(dp(strokeDp), strokeColor);
        return g;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(20), dp(16), dp(8));

        TextView title = label("مواقيت الصلاة", 26, GOLD, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        cityView = label("", 16, TEXT, false);
        cityView.setGravity(Gravity.CENTER);
        cityView.setOnClickListener(v -> showCityPicker());
        root.addView(cityView);

        dateView = label("", 13, MUTED, false);
        dateView.setGravity(Gravity.CENTER);
        root.addView(dateView);

        hijriView = label("", 13, MUTED, false);
        hijriView.setGravity(Gravity.CENTER);
        hijriView.setPadding(0, 0, 0, dp(8));
        root.addView(hijriView);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(0, dp(6), 0, dp(10));
        tabTimes = makeTab("المواقيت", tabs);
        tabQibla = makeTab("القبلة", tabs);
        tabAdhkar = makeTab("الأذكار", tabs);
        tabNotif = makeTab("التنبيهات", tabs);
        root.addView(tabs);

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        timesPage = buildTimesPage();
        qiblaPage = buildQiblaPage();
        adhkarPage = buildAdhkarPage();
        notifPage = buildNotificationsPage();
        content.addView(timesPage);
        content.addView(qiblaPage);
        content.addView(adhkarPage);
        content.addView(notifPage);

        tabTimes.setOnClickListener(v -> showPage(0));
        tabQibla.setOnClickListener(v -> showPage(1));
        tabAdhkar.setOnClickListener(v -> showPage(2));
        tabNotif.setOnClickListener(v -> showPage(3));
        showPage(0);

        return root;
    }

    private TextView makeTab(String text, LinearLayout parent) {
        TextView t = label(text, 16, MUTED, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(10), 0, dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        parent.addView(t, lp);
        return t;
    }

    private void showPage(int which) {
        timesPage.setVisibility(which == 0 ? View.VISIBLE : View.GONE);
        qiblaPage.setVisibility(which == 1 ? View.VISIBLE : View.GONE);
        adhkarPage.setVisibility(which == 2 ? View.VISIBLE : View.GONE);
        notifPage.setVisibility(which == 3 ? View.VISIBLE : View.GONE);
        tabTimes.setTextColor(which == 0 ? GOLD : MUTED);
        tabQibla.setTextColor(which == 1 ? GOLD : MUTED);
        tabAdhkar.setTextColor(which == 2 ? GOLD : MUTED);
        tabNotif.setTextColor(which == 3 ? GOLD : MUTED);
        if (which == 1) updateQibla();
    }

    // ---------------------------------------------------------------- times page

    private View buildTimesPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(CARD_NEXT, 20, GOLD, 1));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

        nextLabel = label("الصلاة القادمة", 13, MUTED, false);
        nextLabel.setGravity(Gravity.CENTER);
        card.addView(nextLabel);

        nextName = label("", 24, TEXT, true);
        nextName.setGravity(Gravity.CENTER);
        nextName.setPadding(0, dp(6), 0, 0);
        card.addView(nextName);

        nextTime = label("", 38, GOLD, true);
        nextTime.setGravity(Gravity.CENTER);
        nextTime.setTypeface(Typeface.MONOSPACE);
        card.addView(nextTime);

        nextCountdown = label("", 19, GREEN, false);
        nextCountdown.setGravity(Gravity.CENTER);
        nextCountdown.setTypeface(Typeface.MONOSPACE);
        nextCountdown.setPadding(0, dp(4), 0, 0);
        card.addView(nextCountdown);

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(14);
        page.addView(card, cardLp);

        for (int i = 0; i < 6; i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(rounded(CARD, 14, 0, 0));
            row.setPadding(dp(16), dp(12), dp(16), dp(12));

            TextView name = label(PRAYERS[i], 18, TEXT, false);
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            ImageView bell = new ImageView(this);
            LinearLayout.LayoutParams bellLp = new LinearLayout.LayoutParams(dp(26), dp(26));
            bellLp.setMarginEnd(dp(12));
            bell.setImageResource(R.drawable.ic_bell_on);
            bell.setColorFilter(GOLD);
            bell.setPadding(dp(2), dp(2), dp(2), dp(2));
            row.addView(bell, bellLp);

            TextView time = label("--:--", 20, TEXT, false);
            time.setTypeface(Typeface.MONOSPACE);
            row.addView(time);

            if (i == PrayerCalc.SUNRISE) {
                bell.setVisibility(View.INVISIBLE);
            } else {
                bell.setOnClickListener(v -> togglePrayer(index));
            }

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = dp(8);
            page.addView(row, rowLp);

            rows[i] = row;
            timeViews[i] = time;
            bells[i] = bell;
        }

        timesNote = label("", 12, MUTED, false);
        timesNote.setGravity(Gravity.CENTER);
        timesNote.setPadding(0, dp(8), 0, dp(8));
        page.addView(timesNote);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        return scroll;
    }

    private void togglePrayer(int index) {
        boolean on = !PrayerScheduler.prayerOn(this, index);
        PrayerScheduler.setPrayerOn(this, index, on);
        if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
        MawaqitWidget.refreshAll(this);
        refreshBells();
        Toast.makeText(this, on
                ? "تنبيه " + PRAYERS[index] + " اتفتح"
                : "تنبيه " + PRAYERS[index] + " اتقفل", Toast.LENGTH_SHORT).show();
    }

    private void refreshBells() {
        for (int i = 0; i < 6; i++) {
            if (bells[i] == null || i == PrayerCalc.SUNRISE) continue;
            boolean on = PrayerScheduler.prayerOn(this, i);
            bells[i].setImageResource(on ? R.drawable.ic_bell_on : R.drawable.ic_bell_off);
            bells[i].setColorFilter(on ? GOLD : MUTED);
        }
    }

    // ---------------------------------------------------------- notifications page

    private View buildNotificationsPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        masterSwitch = new Switch(this);
        masterSwitch.setText("تنبيه عند وقت كل صلاة");
        masterSwitch.setTextColor(TEXT);
        masterSwitch.setTextSize(16);
        masterSwitch.setPadding(0, dp(8), 0, dp(8));
        masterSwitch.setChecked(PrayerScheduler.masterOn(this));
        masterSwitch.setOnCheckedChangeListener((btn, checked) -> onMasterChanged(checked));
        page.addView(masterSwitch);

        page.addView(sectionLabel("الصلاة التي تصلك تنبيهاتها:"));
        for (int i = 0; i < PRAYERS.length; i++) {
            if (i == PrayerCalc.SUNRISE) continue;
            final int index = i;
            Switch s = new Switch(this);
            s.setText(PRAYERS[i]);
            s.setTextColor(TEXT);
            s.setTextSize(16);
            s.setChecked(PrayerScheduler.prayerOn(this, i));
            s.setOnCheckedChangeListener((btn, checked) -> {
                PrayerScheduler.setPrayerOn(this, index, checked);
                if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
                MawaqitWidget.refreshAll(this);
                refreshBells();
            });
            page.addView(s);
        }

        page.addView(sectionLabel("تنبيه قبل الصلاة (اختياري):"));
        for (final int index : PRAYER_INDEXES) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(4), 0, dp(4));

            TextView name = label(PRAYERS[index], 16, TEXT, false);
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button b = new Button(this);
            b.setText(preLabel(PrayerScheduler.preMinutes(this, index)));
            b.setTextSize(13);
            b.setAllCaps(false);
            b.setTextDirection(View.TEXT_DIRECTION_LTR);
            b.setOnClickListener(v -> cyclePre(index));
            row.addView(b);
            preButtons[index] = b;

            page.addView(row);
        }

        page.addView(sectionLabel("صوت التنبيه:"));
        soundLabel = label("الصوت الحالي: " + PrayerScheduler.soundName(this), 14, TEXT, false);
        soundLabel.setPadding(0, dp(2), 0, dp(6));
        page.addView(soundLabel);

        LinearLayout soundRow = new LinearLayout(this);
        soundRow.setOrientation(LinearLayout.HORIZONTAL);
        Button pickTone = smallButton("نغمة من الجهاز");
        pickTone.setOnClickListener(v -> pickRingtone());
        soundRow.addView(pickTone, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button pickFile = smallButton("ملف أذان عندك");
        pickFile.setOnClickListener(v -> pickSoundFile());
        soundRow.addView(pickFile, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button silent = smallButton("بدون صوت");
        silent.setOnClickListener(v -> {
            PrayerScheduler.setSound(this, null, "بدون صوت");
            soundLabel.setText("الصوت الحالي: بدون صوت");
        });
        soundRow.addView(silent, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        page.addView(soundRow);

        Button test = new Button(this);
        test.setText("جرّب التنبيه دلوقتي");
        test.setAllCaps(false);
        test.setTextSize(14);
        test.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIFICATIONS);
                return;
            }
            PrayerScheduler.showTest(this);
            Toast.makeText(this, "لو الإشعارات مسموحة، هتلاقي التنبيه في شريط الإشعارات", Toast.LENGTH_LONG).show();
        });
        LinearLayout.LayoutParams testLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        testLp.topMargin = dp(8);
        page.addView(test, testLp);

        page.addView(sectionLabel("طريقة الحساب:"));
        methodButton = new Button(this);
        methodButton.setText(PrayerScheduler.methodName(this) + "  ▾");
        methodButton.setAllCaps(false);
        methodButton.setTextSize(14);
        methodButton.setOnClickListener(v -> showMethodPicker());
        page.addView(methodButton);

        page.addView(sectionLabel("تعديل الدقايق لكل صلاة:"));
        for (final int index : PRAYER_INDEXES) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(4), 0, dp(4));

            TextView name = label(PRAYERS[index], 16, TEXT, false);
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button minus = new Button(this);
            minus.setText("−");
            minus.setTextSize(16);
            minus.setAllCaps(false);
            minus.setOnClickListener(v -> changeOffset(index, -1));
            LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(dp(52), ViewGroup.LayoutParams.WRAP_CONTENT);
            row.addView(minus, bLp);

            TextView value = label(offsetLabel(PrayerScheduler.offset(this, index)), 16, GOLD, true);
            value.setGravity(Gravity.CENTER);
            value.setTextDirection(View.TEXT_DIRECTION_LTR);
            row.addView(value, new LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));
            offsetViews[index] = value;

            Button plus = new Button(this);
            plus.setText("+");
            plus.setTextSize(16);
            plus.setAllCaps(false);
            plus.setOnClickListener(v -> changeOffset(index, 1));
            row.addView(plus, new LinearLayout.LayoutParams(dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));

            page.addView(row);
        }

        if (Build.VERSION.SDK_INT >= 31) {
            android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                Button allow = new Button(this);
                allow.setText("السماح بالتنبيه في الوقت المضبوط");
                allow.setAllCaps(false);
                allow.setOnClickListener(v -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        i.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Exception ignored) { }
                });
                LinearLayout.LayoutParams allowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                allowLp.topMargin = dp(12);
                page.addView(allow, allowLp);
            }
        }

        TextView note = label("التنبيه بيستخدم الصوت اللي تختاره، بدون أذان مسجل داخل التطبيق. "
                + "كل حاجة بتتحسب على الجهاز وبدون إنترنت.", 12, MUTED, false);
        note.setPadding(0, dp(12), 0, dp(12));
        page.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        return scroll;
    }

    private TextView sectionLabel(String text) {
        TextView t = label(text, 13, MUTED, false);
        t.setPadding(0, dp(14), 0, dp(4));
        return t;
    }

    private Button smallButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setPadding(dp(4), dp(4), dp(4), dp(4));
        return b;
    }

    private String preLabel(int minutes) {
        return minutes == 0 ? "بدون" : minutes + " د";
    }

    private void cyclePre(int index) {
        int current = PrayerScheduler.preMinutes(this, index);
        int pos = 0;
        for (int i = 0; i < PrayerScheduler.PRE_CHOICES.length; i++) {
            if (PrayerScheduler.PRE_CHOICES[i] == current) { pos = i; break; }
        }
        pos = (pos + 1) % PrayerScheduler.PRE_CHOICES.length;
        int next = PrayerScheduler.PRE_CHOICES[pos];
        PrayerScheduler.setPreMinutes(this, index, next);
        if (preButtons[index] != null) preButtons[index].setText(preLabel(next));
        if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
    }

    private String offsetLabel(int minutes) {
        if (minutes == 0) return "0";
        return (minutes > 0 ? "+" : "−") + Math.abs(minutes);
    }

    private void changeOffset(int index, int delta) {
        int value = Math.max(-15, Math.min(15, PrayerScheduler.offset(this, index) + delta));
        PrayerScheduler.setOffset(this, index, value);
        if (offsetViews[index] != null) offsetViews[index].setText(offsetLabel(value));
        if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
        refreshTimes();
    }

    private void showMethodPicker() {
        new AlertDialog.Builder(this)
                .setTitle("طريقة الحساب")
                .setSingleChoiceItems(PrayerCalc.METHOD_NAMES, PrayerScheduler.method(this),
                        (dialog, which) -> {
                            prefs.edit().putInt(PrayerScheduler.KEY_METHOD, which).apply();
                            if (methodButton != null) methodButton.setText(PrayerCalc.METHOD_NAMES[which] + "  ▾");
                            if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
                            refreshTimes();
                            dialog.dismiss();
                        })
                .show();
    }

    private void pickRingtone() {
        Intent intent = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true);
        intent.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false);
        String current = prefs.getString(PrayerScheduler.KEY_SOUND, null);
        if (current != null && !current.isEmpty()) {
            intent.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(current));
        }
        try {
            startActivityForResult(intent, REQ_RINGTONE);
        } catch (Exception e) {
            Toast.makeText(this, "جهازك مش بيدعم اختيار النغمة من هنا", Toast.LENGTH_SHORT).show();
        }
    }

    private void pickSoundFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, REQ_SOUND_FILE);
        } catch (Exception e) {
            Toast.makeText(this, "مفيش تطبيق مدير ملفات على الجهاز", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;

        if (requestCode == REQ_RINGTONE) {
            Uri uri = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            if (uri == null) {
                PrayerScheduler.setSound(this, null, "بدون صوت");
                if (soundLabel != null) soundLabel.setText("الصوت الحالي: بدون صوت");
                return;
            }
            String name = "نغمة من الجهاز";
            try {
                android.media.Ringtone r = RingtoneManager.getRingtone(this, uri);
                if (r != null && r.getTitle(this) != null) name = r.getTitle(this);
            } catch (Exception ignored) { }
            PrayerScheduler.setSound(this, uri, name);
            if (soundLabel != null) soundLabel.setText("الصوت الحالي: " + name);
        } else if (requestCode == REQ_SOUND_FILE) {
            Uri uri = data.getData();
            if (uri == null) return;
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) { }
            String name = fileName(uri);
            PrayerScheduler.setSound(this, uri, name);
            if (soundLabel != null) soundLabel.setText("الصوت الحالي: " + name);
        }
    }

    private String fileName(Uri uri) {
        String name = null;
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) name = c.getString(idx);
            }
        } catch (Exception ignored) { }
        if (name == null) name = "ملف صوت";
        return name;
    }

    private void onMasterChanged(boolean checked) {
        if (!checked) {
            prefs.edit().putBoolean(PrayerScheduler.KEY_MASTER, false).apply();
            PrayerScheduler.cancelAll(this);
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
            pendingEnable = true;
            masterSwitch.setChecked(false);
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIFICATIONS);
            return;
        }
        prefs.edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
        PrayerScheduler.initChannels(this);
        PrayerScheduler.schedule(this);
    }

    // ------------------------------------------------------------------ qibla page

    private LinearLayout buildQiblaPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);

        qiblaView = new QiblaView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(280), dp(280));
        lp.topMargin = dp(16);
        page.addView(qiblaView, lp);

        qiblaInfo = label("", 15, TEXT, false);
        qiblaInfo.setGravity(Gravity.CENTER);
        qiblaInfo.setPadding(0, dp(16), 0, dp(8));
        page.addView(qiblaInfo);

        TextView hint = label("ضع الهاتف أفقياً وأبعد عن المعادن. الاتجاه يُحسب من موقعك إلى الكعبة.", 12, MUTED, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), 0, dp(8), 0);
        page.addView(hint);

        return page;
    }

    private View buildAdhkarPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        final int[] count = {0};
        final TextView counter = label("0", 30, GOLD, false);
        counter.setGravity(Gravity.CENTER);

        Button tap = new Button(this);
        tap.setText("سبّح");
        tap.setAllCaps(false);
        tap.setOnClickListener(v -> {
            count[0]++;
            counter.setText(String.valueOf(count[0]));
        });
        tap.setOnLongClickListener(v -> {
            count[0] = 0;
            counter.setText("0");
            return true;
        });

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(CARD, 14, 0, 0));
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.addView(counter);
        card.addView(tap);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(12);
        page.addView(card, cardLp);

        for (String[] item : Adhkar.CARDS) {
            LinearLayout c = new LinearLayout(this);
            c.setOrientation(LinearLayout.VERTICAL);
            c.setBackground(rounded(CARD, 14, 0, 0));
            c.setPadding(dp(16), dp(12), dp(16), dp(12));

            TextView t = label(item[0], 15, GOLD, true);
            c.addView(t);

            TextView b = label(item[1], 16, TEXT, false);
            b.setPadding(0, dp(6), 0, 0);
            c.addView(b);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(8);
            page.addView(c, lp);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        return scroll;
    }

    // ------------------------------------------------------------------- helpers

    private void showCityPicker() {
        new AlertDialog.Builder(this)
                .setTitle("اختر المدينة")
                .setItems(Cities.NAMES, (dialog, which) -> {
                    lat = Cities.COORDS[which][0];
                    lon = Cities.COORDS[which][1];
                    cityName = Cities.NAMES[which];
                    savePlace();
                    refreshTimes();
                    updateQibla();
                })
                .show();
    }

    private void savePlace() {
        prefs.edit()
                .putLong("lat", Double.doubleToLongBits(lat))
                .putLong("lon", Double.doubleToLongBits(lon))
                .putString("city", cityName)
                .apply();
        if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
        MawaqitWidget.refreshAll(this);
    }

    private double[] timesForToday() {
        return PrayerScheduler.timesFor(this, System.currentTimeMillis());
    }

    private void refreshTimes() {
        cityView.setText(cityName + "  ▾");

        SimpleDateFormat f = new SimpleDateFormat("EEEE d MMMM y", new Locale("ar", "EG"));
        dateView.setText(f.format(new Date()));

        IslamicCalendar ic = new IslamicCalendar();
        ic.setTimeInMillis(System.currentTimeMillis());
        hijriView.setText(String.format(Locale.US, "%d %s %d هـ",
                ic.get(IslamicCalendar.DAY_OF_MONTH),
                HIJRI_MONTHS[Math.max(0, Math.min(11, ic.get(IslamicCalendar.MONTH)))],
                ic.get(IslamicCalendar.YEAR)));

        double[] t = timesForToday();
        for (int i = 0; i < 6; i++) {
            timeViews[i].setText(PrayerCalc.hhmm(t[i]));
        }
        if (timesNote != null) {
            timesNote.setText("الحساب: " + PrayerScheduler.methodName(this) + " — بدون إنترنت");
        }
        refreshBells();
        updateCountdown();
        if (qiblaView != null) updateQibla();
        handler.removeCallbacks(ticker);
        handler.postDelayed(ticker, 1000);
    }

    private long startOfToday() {
        Calendar s = Calendar.getInstance();
        s.set(Calendar.HOUR_OF_DAY, 0);
        s.set(Calendar.MINUTE, 0);
        s.set(Calendar.SECOND, 0);
        s.set(Calendar.MILLISECOND, 0);
        return s.getTimeInMillis();
    }

    private void updateCountdown() {
        double[] t = timesForToday();
        long start = startOfToday();
        long now = System.currentTimeMillis();

        int next = -1;
        long nextAt = 0;
        for (int i = 0; i < 6; i++) {
            if (i == PrayerCalc.SUNRISE) continue;   // sunrise is not a prayer
            long at = start + Math.round(t[i] * 60000.0);
            if (at > now) { next = i; nextAt = at; break; }
        }
        if (next < 0) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_MONTH, 1);
            double tz = c.getTimeZone().getOffset(c.getTimeInMillis()) / 3600000.0;
            double[] tm = PrayerCalc.times(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                    c.get(Calendar.DAY_OF_MONTH), lat, lon, tz, PrayerScheduler.method(this));
            int[] off = PrayerScheduler.offsets(this);
            nextAt = start + 86400000L + Math.round((tm[PrayerCalc.FAJR] + off[PrayerCalc.FAJR]) * 60000.0);
            nextName.setText("الفجر");
            nextLabel.setText("الصلاة القادمة (غداً)");
            nextTime.setText(PrayerCalc.hhmm(tm[PrayerCalc.FAJR] + off[PrayerCalc.FAJR]));
            nextCountdown.setText("متبقي " + countdown(nextAt - now));
            highlight(-1);
            return;
        }
        nextLabel.setText("الصلاة القادمة");
        nextName.setText(PRAYERS[next]);
        nextTime.setText(PrayerCalc.hhmm(t[next]));
        nextCountdown.setText("متبقي " + countdown(nextAt - now));
        highlight(next);
    }

    private void highlight(int index) {
        for (int i = 0; i < 6; i++) {
            boolean on = i == index;
            rows[i].setBackground(rounded(on ? CARD_NEXT : CARD, 14, on ? GOLD : 0, on ? 1 : 0));
            timeViews[i].setTextColor(on ? GREEN : TEXT);
        }
    }

    private String countdown(long millis) {
        long s = Math.max(0, millis / 1000);
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, sec);
    }

    private void updateQibla() {
        double kaabaLat = 21.4225, kaabaLon = 39.8262;
        double phi1 = Math.toRadians(lat), phi2 = Math.toRadians(kaabaLat);
        double dLon = Math.toRadians(kaabaLon - lon);
        double y = Math.sin(dLon) * Math.cos(phi2);
        double x = Math.cos(phi1) * Math.sin(phi2) - Math.sin(phi1) * Math.cos(phi2) * Math.cos(dLon);
        double bearing = (Math.toDegrees(Math.atan2(y, x)) + 360.0) % 360.0;
        if (qiblaView != null) qiblaView.setQibla(bearing);

        double dist = distanceKm(lat, lon, kaabaLat, kaabaLon);
        String info = String.format(Locale.US, "اتجاه القبلة من %s: %.0f°  •  المسافة إلى مكة: %.0f كم",
                cityName, bearing, dist);
        if (qiblaInfo != null) {
            qiblaInfo.setText(info);
            if (qiblaView != null && !qiblaView.hasSensor()) {
                qiblaInfo.append("\nجهازك لا يوفّر مستشعر بوصلة، استخدم الزاوية أعلاه.");
            }
        }
    }

    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private void ensureLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return;
        Location best = null;
        for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (SecurityException ignored) { }
        }
        if (best != null) {
            applyLocation(best);
        } else {
            requestSingleFix(lm);
        }
    }

    private void requestSingleFix(LocationManager lm) {
        LocationListener listener = new LocationListener() {
            @Override public void onLocationChanged(Location location) {
                applyLocation(location);
            }
            @Override public void onStatusChanged(String provider, int status, Bundle extras) { }
            @Override public void onProviderEnabled(String provider) { }
            @Override public void onProviderDisabled(String provider) { }
        };
        try {
            lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, listener, Looper.getMainLooper());
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, listener, Looper.getMainLooper());
            handler.postDelayed(() -> {
                try { lm.removeUpdates(listener); } catch (SecurityException ignored) { }
            }, 20000);
        } catch (SecurityException ignored) { }
    }

    private void applyLocation(Location location) {
        if (location == null) return;
        lat = location.getLatitude();
        lon = location.getLongitude();
        int nearest = Cities.nearest(lat, lon);
        double dLat = Math.abs(Cities.COORDS[nearest][0] - lat);
        double dLon = Math.abs(Cities.COORDS[nearest][1] - lon);
        cityName = (dLat < 0.25 && dLon < 0.25) ? Cities.NAMES[nearest] : "موقعي الحالي";
        savePlace();
        refreshTimes();
        updateQibla();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted && pendingEnable) {
                pendingEnable = false;
                prefs.edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
                PrayerScheduler.initChannels(this);
                PrayerScheduler.schedule(this);
                if (masterSwitch != null) masterSwitch.setChecked(true);
            } else if (!granted) {
                Toast.makeText(this, "بدون إذن الإشعارات لن يصل التنبيه", Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (requestCode == REQ_LOCATION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                ensureLocation();
            } else {
                Toast.makeText(this, "بدون الموقع نستخدم المدينة المختارة", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
        refreshTimes();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(ticker);
    }
}
