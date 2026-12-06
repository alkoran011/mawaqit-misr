package com.alkoran.mawaqit;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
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
    private static final String[] NAV_LABELS = {"المواقيت", "القبلة", "الأذكار", "القرآن", "الإعدادات"};
    private static final int[] NAV_ICONS = {
            R.drawable.ic_tab_times, R.drawable.ic_tab_qibla, R.drawable.ic_tab_adhkar,
            R.drawable.ic_tab_quran, R.drawable.ic_tab_settings
    };
    private static final String[] HIJRI_MONTHS = {
            "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };

    private double lat = 30.0444;
    private double lon = 31.2357;
    private String cityName = "القاهرة";

    private SharedPreferences prefs;
    private final View[] pages = new View[5];
    private final LinearLayout[] navItems = new LinearLayout[5];
    private final ImageView[] navIcons = new ImageView[5];
    private final TextView[] navTexts = new TextView[5];
    private int currentPage = 0;

    private final java.util.List<TextView> chips = new java.util.ArrayList<>();
    private final java.util.List<TextView> dates = new java.util.ArrayList<>();
    private final java.util.List<TextView> hijris = new java.util.ArrayList<>();
    private CountdownRing ring;
    private final LinearLayout[] rows = new LinearLayout[6];
    private final TextView[] timeViews = new TextView[6];
    private final ImageView[] bells = new ImageView[6];

    private TextView soundLabel, methodButton;
    private final Button[] preButtons = new Button[6];
    private final TextView[] offsetViews = new TextView[6];
    private Switch masterSwitch;
    private boolean pendingEnable = false;

    private QiblaView qiblaView;
    private TextView qiblaInfo;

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

    // ------------------------------------------------------------------ shell

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        pages[0] = buildTimesPage();
        pages[1] = buildQiblaPage();
        pages[2] = buildAdhkarPage();
        pages[3] = buildQuranPage();
        pages[4] = buildSettingsPage();
        for (View p : pages) content.addView(p);

        root.addView(buildNavBar());
        showPage(0);
        return root;
    }

    private View buildNavBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackground(Ui.rounded(this, Ui.BG2, 0, Ui.BORDER, 1));
        bar.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6));

        for (int i = 0; i < 5; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);

            ImageView icon = new ImageView(this);
            icon.setImageResource(NAV_ICONS[i]);
            icon.setColorFilter(Ui.MUTED);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
            item.addView(icon, ilp);

            TextView label = Ui.text(this, NAV_LABELS[i], 10, Ui.MUTED, Ui.body(this));
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Ui.dp(this, 3), 0, 0);
            item.addView(label);

            item.setOnClickListener(v -> showPage(index));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            bar.addView(item, lp);

            navItems[i] = item;
            navIcons[i] = icon;
            navTexts[i] = label;
        }
        return bar;
    }

    private void showPage(int which) {
        currentPage = which;
        for (int i = 0; i < 5; i++) {
            pages[i].setVisibility(i == which ? View.VISIBLE : View.GONE);
            navIcons[i].setColorFilter(i == which ? Ui.GOLD : Ui.MUTED);
            navTexts[i].setTextColor(i == which ? Ui.GOLD : Ui.MUTED);
            navTexts[i].setTypeface(i == which ? Ui.display(this) : Ui.body(this));
        }
        if (which == 1) updateQibla();
        if (which == 0) updateCountdown();
    }

    private View header(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 2));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView t = Ui.text(this, title, 22, Ui.GOLD, Ui.display(this));
        top.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chip = Ui.text(this, cityName + " ▾", 12, Ui.TEXT, Ui.body(this));
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(Ui.rounded(this, Ui.CARD, 30, Ui.BORDER, 1));
        chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        chip.setOnClickListener(v -> showCityPicker());
        top.addView(chip);
        chips.add(chip);

        box.addView(top);

        TextView d = Ui.text(this, "", 11, Ui.MUTED, Ui.body(this));
        TextView h = Ui.text(this, "", 11, Ui.MUTED, Ui.body(this));
        box.addView(d);
        box.addView(h);
        dates.add(d);
        hijris.add(h);
        return box;
    }

    private ScrollView scroll(View child) {
        ScrollView s = new ScrollView(this);
        s.setFillViewport(true);
        s.addView(child);
        return s;
    }

    // ------------------------------------------------------------- times page

    private View buildTimesPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(header(getString(R.string.app_name)));

        LinearLayout card = Ui.card(this, true);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14));

        ring = new CountdownRing(this);
        card.addView(ring, new LinearLayout.LayoutParams(Ui.dp(this, 210), Ui.dp(this, 210)));

        TextView note = Ui.text(this, "الصلاة القادمة", 12, Ui.MUTED, Ui.body(this));
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, Ui.dp(this, 6), 0, 0);
        card.addView(note);

        LinearLayout.LayoutParams cardLp = Ui.cardLp(this, 12);
        cardLp.leftMargin = Ui.dp(this, 16);
        cardLp.rightMargin = Ui.dp(this, 16);
        cardLp.topMargin = Ui.dp(this, 10);
        page.addView(card, cardLp);

        for (int i = 0; i < 6; i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(Ui.rounded(this, Ui.CARD, 16, Ui.BORDER, 1));
            row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));

            TextView name = Ui.text(this, PRAYERS[i], 16, Ui.TEXT, Ui.body(this));
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            ImageView bell = new ImageView(this);
            bell.setImageResource(R.drawable.ic_bell_on);
            bell.setColorFilter(Ui.GOLD);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20));
            blp.setMarginEnd(Ui.dp(this, 12));
            row.addView(bell, blp);

            TextView time = Ui.text(this, "--:--", 18, Ui.TEXT, Ui.numbers(this));
            row.addView(time);

            if (i == PrayerCalc.SUNRISE) {
                bell.setVisibility(View.INVISIBLE);
            } else {
                bell.setOnClickListener(v -> togglePrayer(index));
            }

            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.leftMargin = Ui.dp(this, 16);
            rlp.rightMargin = Ui.dp(this, 16);
            rlp.bottomMargin = Ui.dp(this, 6);
            page.addView(row, rlp);

            rows[i] = row;
            timeViews[i] = time;
            bells[i] = bell;
        }

        TextView footer = Ui.text(this, "", 11, Ui.MUTED, Ui.body(this));
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 4));
        page.addView(footer);
        timesNote = footer;

        TextView dedication = Ui.text(this, "صدقة جارية", 11, Ui.GOLD_DEEP, Ui.body(this));
        dedication.setGravity(Gravity.CENTER);
        dedication.setAlpha(0.75f);
        dedication.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 18));
        page.addView(dedication);

        return scroll(page);
    }

    private TextView timesNote;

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
            bells[i].setColorFilter(on ? Ui.GOLD : Ui.MUTED);
        }
    }

    // ------------------------------------------------------------- qibla page

    private View buildQiblaPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.addView(header("القبلة"));

        qiblaView = new QiblaView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 280), Ui.dp(this, 280));
        lp.topMargin = Ui.dp(this, 24);
        page.addView(qiblaView, lp);

        qiblaInfo = Ui.text(this, "", 14, Ui.TEXT, Ui.body(this));
        qiblaInfo.setGravity(Gravity.CENTER);
        qiblaInfo.setPadding(Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 8));
        page.addView(qiblaInfo);

        TextView hint = Ui.text(this,
                "ضع الهاتف أفقياً وأبعد عن المعادن. الاتجاه يُحسب من موقعك إلى الكعبة.",
                12, Ui.MUTED, Ui.body(this));
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(Ui.dp(this, 24), 0, Ui.dp(this, 24), 0);
        page.addView(hint);

        return page;
    }

    // ------------------------------------------------------------ adhkar page

    private View buildAdhkarPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(header("الأذكار"));

        final int[] count = {0};
        LinearLayout card = Ui.card(this, true);
        card.setGravity(Gravity.CENTER_HORIZONTAL);

        final TextView counter = Ui.text(this, "0", 34, Ui.GOLD, Ui.numbers(this));
        counter.setGravity(Gravity.CENTER);
        card.addView(counter);

        Button tap = new Button(this);
        tap.setText("سبّح");
        tap.setAllCaps(false);
        tap.setTextSize(15);
        tap.setOnClickListener(v -> {
            count[0]++;
            counter.setText(String.valueOf(count[0]));
        });
        tap.setOnLongClickListener(v -> {
            count[0] = 0;
            counter.setText("0");
            return true;
        });
        card.addView(tap);

        LinearLayout.LayoutParams cardLp = Ui.cardLp(this, 12);
        cardLp.leftMargin = Ui.dp(this, 16);
        cardLp.rightMargin = Ui.dp(this, 16);
        cardLp.topMargin = Ui.dp(this, 10);
        page.addView(card, cardLp);

        for (String[] item : Adhkar.CARDS) {
            LinearLayout c = Ui.card(this, false);
            TextView h = Ui.text(this, item[0], 15, Ui.GOLD, Ui.display(this));
            c.addView(h);
            TextView b = Ui.text(this, item[1], 15, Ui.TEXT, Ui.body(this));
            b.setPadding(0, Ui.dp(this, 6), 0, 0);
            b.setLineSpacing(Ui.dp(this, 3), 1f);
            c.addView(b);
            LinearLayout.LayoutParams lp = Ui.cardLp(this, 8);
            lp.leftMargin = Ui.dp(this, 16);
            lp.rightMargin = Ui.dp(this, 16);
            page.addView(c, lp);
        }

        TextView more = Ui.text(this,
                "أقسام الأذكار الكاملة هتتضاف مع حزمة المحتوى المتحقق منها.",
                11, Ui.MUTED, Ui.body(this));
        more.setGravity(Gravity.CENTER);
        more.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 16));
        page.addView(more);

        return scroll(page);
    }

    // ------------------------------------------------------------- quran page

    private View buildQuranPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(header("القرآن والحديث"));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);

        LinearLayout card = Ui.card(this, false);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView t1 = Ui.text(this, "فهرس السور", 18, Ui.TEXT, Ui.display(this));
        t1.setGravity(Gravity.CENTER);
        card.addView(t1);
        TextView t2 = Ui.text(this,
                "هيظهر هنا فهرس السور كامل، وبعده صفحة قراءة لكل سورة، أول ما توصل حزمة النص المتحقق منها.",
                13, Ui.MUTED, Ui.body(this));
        t2.setGravity(Gravity.CENTER);
        t2.setPadding(0, Ui.dp(this, 8), 0, 0);
        t2.setLineSpacing(Ui.dp(this, 3), 1f);
        card.addView(t2);

        LinearLayout.LayoutParams lp = Ui.cardLp(this, 10);
        lp.leftMargin = Ui.dp(this, 16);
        lp.rightMargin = Ui.dp(this, 16);
        lp.topMargin = Ui.dp(this, 12);
        body.addView(card, lp);

        LinearLayout card2 = Ui.card(this, false);
        card2.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView h1 = Ui.text(this, "الأحاديث", 18, Ui.TEXT, Ui.display(this));
        h1.setGravity(Gravity.CENTER);
        card2.addView(h1);
        TextView h2 = Ui.text(this,
                "صفحة الأحاديث جاهزة في التصميم، والنص هيتضاف من نفس الحزمة.",
                13, Ui.MUTED, Ui.body(this));
        h2.setGravity(Gravity.CENTER);
        h2.setPadding(0, Ui.dp(this, 8), 0, 0);
        h2.setLineSpacing(Ui.dp(this, 3), 1f);
        card2.addView(h2);

        LinearLayout.LayoutParams lp2 = Ui.cardLp(this, 10);
        lp2.leftMargin = Ui.dp(this, 16);
        lp2.rightMargin = Ui.dp(this, 16);
        body.addView(card2, lp2);

        page.addView(body);
        return scroll(page);
    }

    // ---------------------------------------------------------- settings page

    private View buildSettingsPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(header("الإعدادات"));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 20));

        // notifications
        body.addView(Ui.section(this, "التنبيهات"));

        masterSwitch = new Switch(this);
        masterSwitch.setText("تنبيه عند وقت كل صلاة");
        masterSwitch.setTextColor(Ui.TEXT);
        masterSwitch.setTextSize(15);
        masterSwitch.setChecked(PrayerScheduler.masterOn(this));
        masterSwitch.setOnCheckedChangeListener((btn, checked) -> onMasterChanged(checked));
        body.addView(masterSwitch);

        for (final int index : PRAYER_INDEXES) {
            Switch s = new Switch(this);
            s.setText(PRAYERS[index]);
            s.setTextColor(Ui.TEXT);
            s.setTextSize(15);
            s.setChecked(PrayerScheduler.prayerOn(this, index));
            s.setOnCheckedChangeListener((btn, checked) -> {
                PrayerScheduler.setPrayerOn(this, index, checked);
                if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
                MawaqitWidget.refreshAll(this);
                refreshBells();
            });
            body.addView(s);
        }

        body.addView(Ui.section(this, "تنبيه قبل الصلاة"));
        for (final int index : PRAYER_INDEXES) {
            LinearLayout row = Ui.row(this);
            TextView name = Ui.text(this, PRAYERS[index], 15, Ui.TEXT, Ui.body(this));
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button b = new Button(this);
            b.setText(preLabel(PrayerScheduler.preMinutes(this, index)));
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setTextDirection(View.TEXT_DIRECTION_LTR);
            b.setOnClickListener(v -> cyclePre(index));
            row.addView(b);
            preButtons[index] = b;
            body.addView(row);
        }

        body.addView(Ui.section(this, "صوت التنبيه"));
        soundLabel = Ui.text(this, "الصوت الحالي: " + PrayerScheduler.soundName(this), 13, Ui.TEXT, Ui.body(this));
        soundLabel.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 6));
        body.addView(soundLabel);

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
        body.addView(soundRow);

        Button test = smallButton("جرّب التنبيه دلوقتي");
        test.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIFICATIONS);
                return;
            }
            PrayerScheduler.showTest(this);
            Toast.makeText(this, "لو الإشعارات مسموحة هتلاقي التنبيه في شريط الإشعارات", Toast.LENGTH_LONG).show();
        });
        LinearLayout.LayoutParams testLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        testLp.topMargin = Ui.dp(this, 8);
        body.addView(test, testLp);

        // calculation
        body.addView(Ui.section(this, "طريقة الحساب"));
        methodButton = new Button(this);
        methodButton.setText(PrayerScheduler.methodName(this) + "  ▾");
        methodButton.setAllCaps(false);
        methodButton.setTextSize(13);
        methodButton.setOnClickListener(v -> showMethodPicker());
        body.addView(methodButton);

        body.addView(Ui.section(this, "تعديل الدقايق لكل صلاة"));
        for (final int index : PRAYER_INDEXES) {
            LinearLayout row = Ui.row(this);
            TextView name = Ui.text(this, PRAYERS[index], 15, Ui.TEXT, Ui.body(this));
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button minus = new Button(this);
            minus.setText("−");
            minus.setTextSize(15);
            minus.setAllCaps(false);
            minus.setOnClickListener(v -> changeOffset(index, -1));
            row.addView(minus, new LinearLayout.LayoutParams(Ui.dp(this, 52), ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView value = Ui.text(this, offsetLabel(PrayerScheduler.offset(this, index)), 15, Ui.GOLD, Ui.numbers(this));
            value.setGravity(Gravity.CENTER);
            value.setTextDirection(View.TEXT_DIRECTION_LTR);
            row.addView(value, new LinearLayout.LayoutParams(Ui.dp(this, 44), ViewGroup.LayoutParams.WRAP_CONTENT));
            offsetViews[index] = value;

            Button plus = new Button(this);
            plus.setText("+");
            plus.setTextSize(15);
            plus.setAllCaps(false);
            plus.setOnClickListener(v -> changeOffset(index, 1));
            row.addView(plus, new LinearLayout.LayoutParams(Ui.dp(this, 52), ViewGroup.LayoutParams.WRAP_CONTENT));

            body.addView(row);
        }

        // place
        body.addView(Ui.section(this, "المدينة والموقع"));
        Button city = smallButton("اختر المدينة");
        city.setOnClickListener(v -> showCityPicker());
        body.addView(city);
        Button locate = smallButton("حدّد موقعي دلوقتي");
        locate.setOnClickListener(v -> ensureLocation());
        LinearLayout.LayoutParams locateLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        locateLp.topMargin = Ui.dp(this, 6);
        body.addView(locate, locateLp);

        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                Button allow = smallButton("السماح بالتنبيه في الوقت المضبوط");
                allow.setOnClickListener(v -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        i.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Exception ignored) { }
                });
                LinearLayout.LayoutParams allowLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                allowLp.topMargin = Ui.dp(this, 12);
                body.addView(allow, allowLp);
            }
        }

        body.addView(Ui.section(this, "عن التطبيق"));
        TextView about = Ui.text(this,
                "مواقيت الصلاة — كل الحسابات بتتم على الجهاز، والتطبيق مش بيحتاج إنترنت ولا حساب.",
                12, Ui.MUTED, Ui.body(this));
        about.setLineSpacing(Ui.dp(this, 3), 1f);
        body.addView(about);

        page.addView(body);
        return scroll(page);
    }

    private Button smallButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setTextColor(Ui.GOLD);
        b.setBackground(Ui.rounded(this, Ui.CARD, 12, Ui.BORDER, 1));
        b.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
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

    // -------------------------------------------------------------- sound pick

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

    // ----------------------------------------------------------------- helpers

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
        SimpleDateFormat f = new SimpleDateFormat("EEEE d MMMM y", new Locale("ar", "EG"));
        String dateText = f.format(new Date());

        IslamicCalendar ic = new IslamicCalendar();
        ic.setTimeInMillis(System.currentTimeMillis());
        String hijriText = String.format(Locale.US, "%d %s %d هـ",
                ic.get(IslamicCalendar.DAY_OF_MONTH),
                HIJRI_MONTHS[Math.max(0, Math.min(11, ic.get(IslamicCalendar.MONTH)))],
                ic.get(IslamicCalendar.YEAR));

        for (TextView c : chips) c.setText(cityName + " ▾");
        for (TextView d : dates) d.setText(dateText);
        for (TextView h : hijris) h.setText(hijriText);

        double[] t = timesForToday();
        for (int i = 0; i < 6; i++) {
            if (timeViews[i] != null) timeViews[i].setText(PrayerCalc.hhmm(t[i]));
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
        if (ring == null) return;
        double[] t = timesForToday();
        long start = startOfToday();
        long now = System.currentTimeMillis();

        int next = -1;
        long nextAt = 0;
        int prev = -1;
        long prevAt = 0;
        for (int i = 0; i < 6; i++) {
            if (i == PrayerCalc.SUNRISE) continue;
            long at = start + Math.round(t[i] * 60000.0);
            if (at <= now) { prev = i; prevAt = at; }
            else if (next < 0) { next = i; nextAt = at; }
        }

        if (next < 0) {
            Calendar c = Calendar.getInstance();
            c.add(Calendar.DAY_OF_MONTH, 1);
            double tz = c.getTimeZone().getOffset(c.getTimeInMillis()) / 3600000.0;
            double[] tm = PrayerCalc.times(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                    c.get(Calendar.DAY_OF_MONTH), lat, lon, tz, PrayerScheduler.method(this));
            int[] off = PrayerScheduler.offsets(this);
            nextAt = start + 86400000L + Math.round((tm[PrayerCalc.FAJR] + off[PrayerCalc.FAJR]) * 60000.0);
            ring.setData("الفجر (غداً)", PrayerCalc.hhmm(tm[PrayerCalc.FAJR] + off[PrayerCalc.FAJR]),
                    countdown(nextAt - now), fraction(prevAt, nextAt, now));
            highlight(-1);
            return;
        }

        ring.setData(PRAYERS[next], PrayerCalc.hhmm(t[next]), countdown(nextAt - now),
                fraction(prevAt, nextAt, now));
        highlight(next);
    }

    private float fraction(long from, long to, long now) {
        if (from <= 0 || to <= from) return 0f;
        return (float) ((double) (now - from) / (double) (to - from));
    }

    private void highlight(int index) {
        for (int i = 0; i < 6; i++) {
            boolean on = i == index;
            rows[i].setBackground(on
                    ? Ui.rounded(this, Ui.CARD_ALT, 16, Ui.GOLD_DEEP, 1)
                    : Ui.rounded(this, Ui.CARD, 16, Ui.BORDER, 1));
            timeViews[i].setTextColor(on ? Ui.GOLD : Ui.TEXT);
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
        String info = String.format(Locale.US, "اتجاه القبلة: %.0f°  •  المسافة إلى مكة: %.0f كم",
                bearing, dist);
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
