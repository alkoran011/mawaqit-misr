package com.alkoran.mawaqit;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.icu.util.IslamicCalendar;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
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
    private static final String PREFS = "mawaqit";
    private static final String[] PRAYERS = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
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
    private TextView cityView, dateView, hijriView, nextView;
    private final LinearLayout[] rows = new LinearLayout[6];
    private final TextView[] timeViews = new TextView[6];
    private View timesPage, qiblaPage, adhkarPage, notifPage;
    private TextView tabTimes, tabQibla, tabAdhkar, tabNotif;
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
        PrayerScheduler.initChannel(this);
        if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
        refreshTimes();
        MawaqitWidget.refreshAll(this);
        ensureLocation();
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(16), dp(20), dp(16), dp(8));

        TextView title = new TextView(this);
        title.setText("مواقيت الصلاة");
        title.setTextColor(GOLD);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        cityView = new TextView(this);
        cityView.setTextColor(TEXT);
        cityView.setTextSize(16);
        cityView.setGravity(Gravity.CENTER);
        cityView.setOnClickListener(v -> showCityPicker());
        root.addView(cityView);

        dateView = new TextView(this);
        dateView.setTextColor(MUTED);
        dateView.setTextSize(13);
        dateView.setGravity(Gravity.CENTER);
        root.addView(dateView);

        hijriView = new TextView(this);
        hijriView.setTextColor(MUTED);
        hijriView.setTextSize(13);
        hijriView.setGravity(Gravity.CENTER);
        hijriView.setPadding(0, 0, 0, dp(10));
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

    private TextView makeTab(String label, LinearLayout parent) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(16);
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

        TextView head = new TextView(this);
        head.setText("الصلاة التي تصلك تنبيهاتها:");
        head.setTextColor(MUTED);
        head.setTextSize(13);
        head.setPadding(0, dp(8), 0, dp(4));
        page.addView(head);

        final int[] order = {PrayerCalc.FAJR, PrayerCalc.DHUHR, PrayerCalc.ASR, PrayerCalc.MAGHRIB, PrayerCalc.ISHA};
        for (int i = 0; i < order.length; i++) {
            final int index = order[i];
            Switch s = new Switch(this);
            s.setText(PrayerScheduler.PRAYERS[index]);
            s.setTextColor(TEXT);
            s.setTextSize(16);
            s.setChecked(PrayerScheduler.prayerOn(this, index));
            s.setOnCheckedChangeListener((btn, checked) -> {
                PrayerScheduler.prefs(this).edit().putBoolean("notif_" + index, checked).apply();
                PrayerScheduler.schedule(this);
                MawaqitWidget.refreshAll(this);
            });
            page.addView(s);
        }

        if (Build.VERSION.SDK_INT >= 31) {
            android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                Button allow = new Button(this);
                allow.setText("السماح بالتنبيه في الوقت المضبوط");
                allow.setOnClickListener(v -> {
                    try {
                        Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        i.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    } catch (Exception ignored) { }
                });
                page.addView(allow);
            }
        }

        TextView note = new TextView(this);
        note.setText("التنبيه بصوت هادئ من نغمات الهاتف، بدون أذان مسجل. يعمل بدون إنترنت.");
        note.setTextColor(MUTED);
        note.setTextSize(12);
        note.setPadding(0, dp(12), 0, 0);
        page.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        return scroll;
    }

    private void onMasterChanged(boolean checked) {
        if (!checked) {
            PrayerScheduler.prefs(this).edit().putBoolean(PrayerScheduler.KEY_MASTER, false).apply();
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
        PrayerScheduler.prefs(this).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
        PrayerScheduler.initChannel(this);
        PrayerScheduler.schedule(this);
    }

    private View buildTimesPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        nextView = new TextView(this);
        nextView.setTextColor(GOLD);
        nextView.setTextSize(15);
        nextView.setGravity(Gravity.CENTER);
        nextView.setPadding(0, dp(4), 0, dp(12));
        page.addView(nextView);

        for (int i = 0; i < 6; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBackgroundColor(CARD);
            row.setPadding(dp(16), dp(14), dp(16), dp(14));
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = dp(8);
            page.addView(row, rowLp);

            TextView name = new TextView(this);
            name.setText(PRAYERS[i]);
            name.setTextColor(TEXT);
            name.setTextSize(18);
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView time = new TextView(this);
            time.setText("--:--");
            time.setTextColor(TEXT);
            time.setTextSize(20);
            time.setTypeface(Typeface.MONOSPACE);
            row.addView(time);

            rows[i] = row;
            timeViews[i] = time;
        }

        TextView note = new TextView(this);
        note.setText("الحساب: الهيئة المصرية العامة للمساحة — يعمل بدون إنترنت");
        note.setTextColor(MUTED);
        note.setTextSize(12);
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, dp(8), 0, dp(8));
        page.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(page);
        return scroll;
    }

    private LinearLayout buildQiblaPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_HORIZONTAL);

        qiblaView = new QiblaView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(280), dp(280));
        lp.topMargin = dp(16);
        page.addView(qiblaView, lp);

        qiblaInfo = new TextView(this);
        qiblaInfo.setTextColor(TEXT);
        qiblaInfo.setTextSize(15);
        qiblaInfo.setGravity(Gravity.CENTER);
        qiblaInfo.setPadding(0, dp(16), 0, dp(8));
        page.addView(qiblaInfo);

        TextView hint = new TextView(this);
        hint.setText("ضع الهاتف أفقياً وأبعد عن المعادن. الاتجاه يُحسب من موقعك إلى الكعبة.");
        hint.setTextColor(MUTED);
        hint.setTextSize(12);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), 0, dp(8), 0);
        page.addView(hint);

        return page;
    }

    private View buildAdhkarPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        final int[] count = {0};
        final TextView counter = new TextView(this);
        counter.setTextColor(GOLD);
        counter.setTextSize(30);
        counter.setGravity(Gravity.CENTER);
        counter.setText("0");

        Button tap = new Button(this);
        tap.setText("سبّح");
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
        card.setBackgroundColor(CARD);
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
            c.setBackgroundColor(CARD);
            c.setPadding(dp(16), dp(12), dp(16), dp(12));

            TextView t = new TextView(this);
            t.setText(item[0]);
            t.setTextColor(GOLD);
            t.setTextSize(15);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            c.addView(t);

            TextView b = new TextView(this);
            b.setText(item[1]);
            b.setTextColor(TEXT);
            b.setTextSize(16);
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
        Calendar c = Calendar.getInstance();
        double tz = c.getTimeZone().getOffset(c.getTimeInMillis()) / 3600000.0;
        return PrayerCalc.times(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH), lat, lon, tz);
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
                    c.get(Calendar.DAY_OF_MONTH), lat, lon, tz);
            nextAt = start + 86400000L + Math.round(tm[PrayerCalc.FAJR] * 60000.0);
            nextView.setText("الصلاة القادمة: الفجر (غداً) — " + countdown(nextAt - now));
            highlight(-1);
            return;
        }
        nextView.setText("الصلاة القادمة: " + PRAYERS[next] + " — " + countdown(nextAt - now));
        highlight(next);
    }

    private void highlight(int index) {
        for (int i = 0; i < 6; i++) {
            boolean on = i == index;
            rows[i].setBackgroundColor(on ? CARD_NEXT : CARD);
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
                PrayerScheduler.prefs(this).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
                PrayerScheduler.initChannel(this);
                PrayerScheduler.schedule(this);
                masterSwitch.setChecked(true);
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
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(ticker);
    }
}
