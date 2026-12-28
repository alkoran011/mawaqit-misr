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
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_LOCATION = 7;
    /** شريط «فيه نسخة أحدث»: رفيع، فوق الشريط السفلي، ومابيغطيش أي حاجة. */
    private View updateBar;
    /** تحذير «الأذان مش مضمون في وقته» في الرئيسية لما إذن الدقة ناقص. */
    private View alarmWarning;
    public static final int REQ_NOTIFICATIONS = 8;
    private static final int REQ_SOUND_FILE = 9;
    private static final int REQ_RINGTONE = 10;
    private static final String PREFS = "mawaqit";
    private static final String[] PRAYERS = {"الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء"};
    private static final int[] PRAYER_INDEXES = {0, 1, 2, 3, 4, 5};
    /** التنبيه قبل الصلاة: الشروق مش صلاة، فمالوش «قبل الصلاة». */
    private static final int[] PRE_INDEXES = {0, 2, 3, 4, 5};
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
    private final View[] pages = new View[27];
    private int currentPage = 0;

    private final java.util.List<TextView> chips = new java.util.ArrayList<>();
    private final java.util.List<TextView> dates = new java.util.ArrayList<>();
    private final java.util.List<TextView> hijris = new java.util.ArrayList<>();
    private CountdownRing ring;
    private final LinearLayout[] rows = new LinearLayout[6];
    private final TextView[] timeViews = new TextView[6];
    private final ImageView[] bells = new ImageView[6];

    // الرئيسية الجديدة: كارت الصلاة، الخمس صلوات في سطر، التاريخ، شريط الأقسام، آية اليوم
    private CountdownRing homeRing;
    private TextView homeNextName, homeNextTime, homeDate, homeAyah, homeAyahSource;
    private final ImageView[] navIcons = new ImageView[5];
    private final TextView[] navLabels = new TextView[5];
    /** تحت الاختبار مفيش أنيميشن: الصور بتتصوّر قبل ما الحركة تخلص فبتطلع فاضية. */
    static final boolean TESTING = "robolectric".equals(android.os.Build.FINGERPRINT);

    private static final int[] NAV_TARGETS = {0, 2, 3, 4, 6};
    private final TextView[] homePrayerNames = new TextView[5];
    private final TextView[] homePrayerTimes = new TextView[5];
    private android.graphics.Typeface quranTf;
    /** الصلوات الخمس في سطر الرئيسية (الشروق مش صلاة). */
    private static final int[] HOME_PRAYERS = {0, 2, 3, 4, 5};

    private TextView soundLabel, methodButton;
    private final Button[] preButtons = new Button[6];
    private final TextView[] offsetViews = new TextView[6];
    private final Button[] soundButtons = new Button[6];
    private Toggle masterSwitch;
    private LinearLayout adhanCheckBox;
    private Button reciterButton;
    private boolean pendingEnable = false;
    /** نوع تنبيه الأذكار اللي مستني إذن الإشعارات. */
    private String pendingAdhkar = null;
    private OnBackInvokedCallback backCallback;
    private boolean backCallbackInstalled = false;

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
        UsagePing.onOpen(this);
        Ui.applySaved(this);
        setTheme(Ui.dark ? R.style.AppTheme : R.style.AppTheme_Light);
        applySystemBars();
        applyEdgeToEdge();
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        lat = Double.longBitsToDouble(prefs.getLong("lat", Double.doubleToLongBits(30.0444)));
        lon = Double.longBitsToDouble(prefs.getLong("lon", Double.doubleToLongBits(31.2357)));
        cityName = prefs.getString("city", "القاهرة");

        setContentView(buildUi());
        installBackCallback();
        PrayerScheduler.initChannels(this);
        if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
        refreshTimes();
        MawaqitWidget.refreshAll(this);
        ensureLocation();
        AdhkarReminders.schedule(this);
        handleIntent(getIntent());
        FirstRun.showSoundChoiceIfFirstRun(this);
        FirstRun.askNotificationsIfFirstRun(this);
        FirstRun.askExactAlarmIfFirstRun(this);
        UpdateCheck.refresh(this, updateBar);
    }

    // ------------------------------------------------------------------ shell

    private View buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        Ui.paintBackground(root);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        pages[0] = buildHomePage();
        pages[1] = buildTimesPage();
        pages[2] = buildQiblaPage();
        pages[3] = buildAdhkarPage();
        pages[4] = buildQuranPage();
        pages[5] = TasbihScreen.create(this);
        pages[6] = buildSettingsPage();
        pages[7] = ZakatScreen.create(this);
        pages[8] = AboutScreen.create(this);
        pages[9] = DuaScreen.create(this);
        pages[10] = FeedbackScreen.create(this);
        pages[11] = ContentScreens.mutoonPage(this);
        pages[12] = ContentScreens.fiqhPage(this);
        pages[13] = ContentScreens.hadithsPage(this);
        pages[14] = SalawatScreen.create(this);
        pages[15] = PostsScreen.create(this);
        pages[16] = ContentScreens.searchPage(this);
        pages[17] = ContentScreens.storiesSectionsPage(this);
        pages[18] = MosquesScreen.create(this);
        pages[19] = buildSectionsPage();
        pages[20] = AsmaScreen.create(this);
        pages[21] = QuranDuasScreen.create(this);
        pages[22] = PrayerCalendarScreen.create(this);
        pages[23] = WirdScreen.create(this);
        pages[24] = WallpapersScreen.create(this);
        pages[25] = TafsirScreen.create(this);
        pages[26] = ContentScreens.favoritesPage(this);
        for (View p : pages) content.addView(p);

        updateBar = UpdateCheck.bar(this);
        root.addView(updateBar);

        final View nav = buildBottomNav();
        root.addView(nav);
        // كل شاشة قابلة للسكرول بتاخد مساحة تحتها بقدر الشريط السفلي + ٢٤،
        // عشان آخر عنصر يبان كامل وميتقطعش ورا الشريط.
        nav.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int extra = nav.getHeight() + Ui.dp(this, 24);
            if (extra > Ui.dp(this, 24)) Ui.padScrollables(content, extra);
        });
        Ui.tintInteractive(root);
        showPage(0);
        return root;
    }

    public void showHome() {
        showPage(0);
    }

    /**
     * زرار الرجوع: يشيل شاشة واحدة متفرعة من القسم المفتوح، وبعدها يرجع للرئيسية،
     * وبعدها يقفل التطبيق. مفيش قفزة من جوه قسم على الرئيسية على طول.
     */
    public void goBack() {
        if (popNested()) return;
        if (currentPage != 0) {
            showPage(0);
            return;
        }
        finish();
    }

    /** يشيل آخر شاشة متفرعة من القسم اللي فاتح دلوقتي. بيرجع true لو شال حاجة. */
    boolean popNested() {
        if (currentPage < 0 || currentPage >= pages.length) return false;
        FrameLayout host = navHost(pages[currentPage]);
        if (host == null) return false;
        host.removeViewAt(host.getChildCount() - 1);
        return true;
    }

    /** أعمق حاوية بتستقبل شاشات متفرعة، سواء فيها شاشة واحدة أو أكتر. */
    private static FrameLayout taggedHost(View v) {
        if (v == null || v.getVisibility() != View.VISIBLE) return null;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                FrameLayout f = taggedHost(g.getChildAt(i));
                if (f != null) return f;
            }
        }
        if (v instanceof FrameLayout && ContentScreens.NAV_TAG.equals(v.getTag())) {
            return (FrameLayout) v;
        }
        return null;
    }

    /** أعمق حاوية بتستقبل شاشات متفرعة وجواها أكتر من شاشة. */
    private static FrameLayout navHost(View v) {
        if (v == null || v.getVisibility() != View.VISIBLE) return null;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                FrameLayout f = navHost(g.getChildAt(i));
                if (f != null) return f;
            }
        }
        if (v instanceof FrameLayout && ContentScreens.NAV_TAG.equals(v.getTag())
                && ((FrameLayout) v).getChildCount() > 1) return (FrameLayout) v;
        return null;
    }

    /** للاختبارات: عدد الشاشات المتفرعة فوق القسم المفتوح. */
    int nestedDepthForTests() {
        FrameLayout host = navHost(pages[currentPage]);
        return host == null ? 0 : host.getChildCount() - 1;
    }

    /** للاختبارات: القسم المفتوح دلوقتي. */
    View visiblePageForTests() {
        return pages[currentPage];
    }

    /** للاختبارات: يحط شاشة متفرعة فوق القسم المفتوح بنفس طريقة الشاشات. */
    boolean pushForTests(View screen) {
        FrameLayout host = taggedHost(pages[currentPage]);
        if (host == null) return false;
        host.addView(screen);
        return true;
    }

    /** للاختبارات: يفتح قسم زي ما الخلية بتعمل. */
    void showPageForTests(int which) {
        showPage(which);
    }

    /** للاختبارات: يفتح المصحف على صفحة من جوه تاب القرآن (الفهرس أول شاشة). */
    void openMushafForTests(int page) {
        showPage(4);
        if (pages[4] instanceof FrameLayout) {
            QuranHub.openMushaf(this, (FrameLayout) pages[4], page);
        }
    }

    public void showSettings() {
        showPage(6);
    }

    public void showAbout() {
        showPage(8);
    }

    @Override public void onBackPressed() {
        handleBackPressed();
    }

    /**
     * المسار الوحيد للرجوع: زرار الرجوع القديم والرجوع التنبؤي بيروحوا هنا.
     *
     * من أندرويد ١٥ (targetSdk 35 وفوق) الرجوع التنبؤي بقى مفعّل افتراضيًا، والنظام
     * بيسيب onBackPressed خالص وبيستدعي OnBackInvokedCallback. التطبيق كان معتمد على
     * onBackPressed بس، فزرار الرجوع ما كانش بيعمل حاجة (أو بيقفل التطبيق من أي شاشة).
     */
    void handleBackPressed() {
        goBack();
    }

    private void installBackCallback() {
        if (Build.VERSION.SDK_INT < 33) return;
        try {
            backCallback = this::handleBackPressed;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback);
            backCallbackInstalled = true;
        } catch (Throwable t) {
            backCallbackInstalled = false;
        }
    }

    /** للاختبارات: هل النظام فعلاً عليه callback للرجوع؟ */
    boolean backCallbackInstalledForTests() {
        return backCallbackInstalled;
    }

    /** الآية اللي عليها العلامة، ولو مفيش علامة أول آية في المصحف. */
    int[] ayahForTafsirSources() {
        String mark = QuranReader.mark(this);
        if (mark != null && mark.contains(":")) {
            String[] p = mark.split(":");
            try {
                int s = Integer.parseInt(p[0].trim());
                int a = Integer.parseInt(p[1].trim());
                if (s >= 1 && a >= 1) return new int[]{s, a};
            } catch (NumberFormatException ignored) {
                // علامة قديمة بايظة: بنرجع لأول المصحف
            }
        }
        return new int[]{1, 1};
    }

    /** الشريط السفلي: خمس شاشات دايماً في المتناول، والحالية بلون الدهب. */
    private View buildBottomNav() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackground(Ui.rounded(this, Ui.CARD, 0));
        bar.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
        Ui.rtl(bar);
        for (int i = 0; i < NAV_LABELS.length; i++) {
            final int target = NAV_TARGETS[i];
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            ImageView icon = new ImageView(this);
            icon.setImageResource(NAV_ICONS[i]);
            cell.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
            TextView label = Ui.text(this, NAV_LABELS[i], 10, Ui.MUTED, Ui.body(this));
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Ui.dp(this, 3), 0, 0);
            cell.addView(label);
            cell.setOnClickListener(v -> showPage(target));
            navIcons[i] = icon;
            navLabels[i] = label;
            bar.addView(cell, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        paintNav();
        return bar;
    }

    private void paintNav() {
        for (int i = 0; i < NAV_TARGETS.length; i++) {
            if (navIcons[i] == null) continue;
            boolean on = currentPage == NAV_TARGETS[i];
            navIcons[i].setColorFilter(on ? Ui.GOLD : Ui.MUTED);
            navLabels[i].setTextColor(on ? Ui.GOLD : Ui.MUTED);
        }
    }

    /**
     * الرئيسية: كارت الصلاة بالدايرة، الخمس صلوات في سطر، التاريخ، شريط الأقسام، آية اليوم.
     * المحتوى بيتوزّع على طول الشاشة: الفراغ كله بيروح لكارت الآية اللي في الآخر.
     */
    private View buildHomePage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 2));
        Ui.rtl(top);

        TextView title = Ui.text(this, getString(R.string.app_name), 24, Ui.GOLD, Ui.display(this));
        top.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        ImageView search = new ImageView(this);
        search.setImageResource(R.drawable.ic_tab_search);
        search.setColorFilter(Ui.GOLD);
        search.setContentDescription("بحث");
        search.setOnClickListener(v -> showPage(16));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22));
        slp.setMarginEnd(Ui.dp(this, 10));
        top.addView(search, slp);

        TextView chip = Ui.text(this, cityName + " ▾", 12, Ui.TEXT, Ui.body(this));
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(Ui.rounded(this, Ui.CARD, 30, Ui.BORDER, 1));
        chip.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        chip.setOnClickListener(v -> showCityPicker());
        top.addView(chip);
        chips.add(chip);
        page.addView(top);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 6), Ui.dp(this, 16), Ui.dp(this, 72));

        // تحذير إذن الدقة: في الرئيسية نفسها، مش مدفون في الإعدادات
        alarmWarning = alarmWarningCard();
        body.addView(alarmWarning, Ui.cardLp(this, 8));

        // ١) كارت الصلاة الجاية: الاسم والوقت بره، والدايرة فيها العد التنازلي بس
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(Ui.rounded(this, Ui.CARD, 24, Ui.GOLD_DEEP, 1));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        Ui.rtl(card);

        homeRing = new CountdownRing(this);
        homeRing.setCompact(true);
        card.addView(homeRing, new LinearLayout.LayoutParams(Ui.dp(this, 108), Ui.dp(this, 108)));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ilp.setMarginStart(Ui.dp(this, 14));
        card.addView(info, ilp);

        TextView cap = Ui.text(this, "الصلاة الجاية", 12, Ui.MUTED, Ui.body(this));
        cap.setGravity(Gravity.END);
        info.addView(cap);
        homeNextName = Ui.text(this, "—", 34, Ui.GOLD, Ui.display(this));
        homeNextName.setGravity(Gravity.END);
        info.addView(homeNextName);
        homeNextTime = Ui.text(this, "--:--", 20, Ui.TEXT, Ui.numbers(this));
        homeNextTime.setGravity(Gravity.END);
        info.addView(homeNextTime);

        body.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ٢) الخمس صلوات في سطر واحد، الجاية بلون الدهب
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Ui.rtl(row);
        for (int k = 0; k < HOME_PRAYERS.length; k++) {
            final int idx = HOME_PRAYERS[k];
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setBackground(Ui.rounded(this, Ui.CARD, 16, Ui.BORDER, 1));
            cell.setPadding(Ui.dp(this, 4), Ui.dp(this, 9), Ui.dp(this, 4), Ui.dp(this, 9));

            TextView nm = Ui.text(this, PRAYERS[idx], 12, Ui.MUTED, Ui.body(this));
            nm.setGravity(Gravity.CENTER);
            cell.addView(nm);
            TextView tv = Ui.text(this, "--:--", 11, Ui.TEXT, Ui.numbers(this));
            tv.setGravity(Gravity.CENTER);
            // «١١:٤٨ ص» أطول من «٩:٤٨ ص» فكان بيلف سطرين ويطوّل خليته لوحده.
            // سطر واحد وحجم أصغر شوية عشان يفضل جوه الخلية.
            tv.setMaxLines(1);
            tv.setSingleLine(true);
            cell.addView(tv);

            homePrayerNames[k] = nm;
            homePrayerTimes[k] = tv;
            cell.setOnClickListener(v -> showPage(1));

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            clp.setMarginStart(k == 0 ? 0 : Ui.dp(this, 6));
            row.addView(cell, clp);
        }
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 10);
        body.addView(row, rlp);

        // ٣) سطر التاريخ (هجري محسوب + ميلادي)
        homeDate = Ui.text(this, "", 12, Ui.MUTED, Ui.body(this));
        homeDate.setGravity(Gravity.CENTER);
        homeDate.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 12));
        body.addView(homeDate);

        // ٤) شبكة الأقسام: ٣ صفوف × ٥، أيقونة صغيرة وسطر اسم واحد، من غير إطارات
        String[] gridNames = {"السبحة", "أسماء الله", "الأدعية", "وردك اليومي", "الخلفيات",
                "الزكاة", "الفقه", "الأحاديث", "قصص الأنبياء", "المتون",
                "تقويم الصلاة", "أدعية قرآنية", "الصلاة على النبي", "من نحن", "التفاعل",
                "التفسير", "المفضلة"};
        int[] gridIcons = {MiniIcon.BEADS, MiniIcon.STAR, MiniIcon.HEART, MiniIcon.CHECK,
                MiniIcon.IMAGE, MiniIcon.COIN, MiniIcon.BOOK, MiniIcon.HADITH, MiniIcon.STORIES,
                MiniIcon.MUTTON, MiniIcon.CALENDAR, MiniIcon.QURANDUA, MiniIcon.SALAWAT,
                MiniIcon.INFO, MiniIcon.CHAT, MiniIcon.TAFSIR, MiniIcon.BOOKMARK};
        int[] gridTargets = {5, 20, 9, 23, 24, 7, 12, 13, 17, 11, 22, 21, 14, 8, 15, 25, 26};

        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int r = 0; r * 5 < gridNames.length; r++) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            Ui.rtl(line);
            for (int c = 0; c < 5; c++) {
                int i = r * 5 + c;
                if (i >= gridNames.length) {
                    line.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
                    continue;
                }
                final int target = gridTargets[i];
                LinearLayout cell = new LinearLayout(this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER);
                cell.setPadding(Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2), Ui.dp(this, 8));
                cell.addView(new MiniIcon(this, gridIcons[i]),
                        new LinearLayout.LayoutParams(Ui.dp(this, 26), Ui.dp(this, 26)));
                TextView label = Ui.text(this, gridNames[i], 9, Ui.MUTED, Ui.body(this));
                label.setGravity(Gravity.CENTER);
                label.setMaxLines(1);
                label.setPadding(0, Ui.dp(this, 5), 0, 0);
                cell.addView(label);
                cell.setOnClickListener(v -> showPage(target));
                line.addView(cell, new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            }
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (r > 0) llp.topMargin = Ui.dp(this, 8);
            grid.addView(line, llp);
        }
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(this, 6);
        body.addView(grid, glp);

        // ٤ب) مفيش أيقونات مصادر زيادة: محمد طلب أيقونة تفسير واحدة بس مع الأيقونات الموجودة
        // ٥) آية اليوم: بتاخد الفراغ الباقي كله، والنص بيتقرأ من الحزمة بكود
        LinearLayout ayahCard = new LinearLayout(this);
        ayahCard.setOrientation(LinearLayout.VERTICAL);
        ayahCard.setGravity(Gravity.CENTER);
        ayahCard.setBackground(Ui.rounded(this, Ui.CARD, 20, Ui.BORDER, 1));
        ayahCard.setPadding(Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20));

        homeAyah = Ui.text(this, "", 21, Ui.TEXT, quranTypeface());
        homeAyah.setGravity(Gravity.CENTER);
        homeAyah.setLineSpacing(Ui.dp(this, 9), 1f);
        ayahCard.addView(homeAyah);

        homeAyahSource = Ui.text(this, "", 11, Ui.GOLD_DEEP, Ui.body(this));
        homeAyahSource.setGravity(Gravity.CENTER);
        homeAyahSource.setPadding(0, Ui.dp(this, 12), 0, 0);
        ayahCard.addView(homeAyahSource);

        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = Ui.dp(this, 14);
        body.addView(ayahCard, alp);
        View filler = new View(this);
        body.addView(filler, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        scroll.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** للاختبارات: نص سطر التاريخ اللي على الرئيسية. */
    String homeDateTextForTests() {
        return homeDate == null ? "" : homeDate.getText().toString();
    }

    private android.graphics.Typeface quranTypeface() {
        if (quranTf == null) {
            try {
                quranTf = android.graphics.Typeface.createFromAsset(getAssets(), "fonts/AmiriQuran.ttf");
            } catch (Throwable t) {
                quranTf = Ui.display(this);
            }
        }
        return quranTf;
    }

    /** آية اليوم: النص من quran.json بكود (مش من ملف صفحات المصحف اللي بيرسم المصحف). */
    private void setAyahOfDay() {
        if (homeAyah == null) return;
        String raw = QuranReader.ayahOfTheDay(this);
        if (raw == null || raw.isEmpty()) {
            homeAyah.setText("");
            homeAyahSource.setText("");
            return;
        }
        String[] parts = raw.split("\\|", 3);
        if (parts.length < 3) return;
        homeAyah.setText("\uFD3F" + parts[2] + "\uFD3E");
        String[] key = parts[0].split(":");
        String ayahNo = key.length == 2 ? Mushaf.arabic(Integer.parseInt(key[1])) : "";
        homeAyahSource.setText("سورة " + parts[1] + " — الآية " + ayahNo);
    }

    /** التاريخ الهجري محسوب بتقويم أم القرى (java.time.HijrahDate)، مش نص ثابت. */
    private String hijriToday() {
        java.time.chrono.HijrahDate h = java.time.chrono.HijrahDate.now();
        int day = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH);
        int month = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR);
        int year = h.get(java.time.temporal.ChronoField.YEAR);
        return Ui.arabicDigits(day + " " + HIJRI_MONTHS[Math.max(0, Math.min(11, month - 1))] + " " + year + " هـ");
    }

    /** الجاية بلون الدهب في سطر الصلوات. */
    private void highlightHome(int index) {
        for (int k = 0; k < HOME_PRAYERS.length; k++) {
            if (homePrayerNames[k] == null) continue;
            boolean on = HOME_PRAYERS[k] == index;
            homePrayerNames[k].setTextColor(on ? Ui.GOLD : Ui.MUTED);
            homePrayerTimes[k].setTextColor(on ? Ui.GOLD : Ui.TEXT);
        }
    }

    /**
     * شاشة الأقسام: اللي بيتفتح من «المزيد». الأساسي كروت كبيرة،
     * والجانبي (من نحن / التفاعل) شريط صغير بسطر واحد فوق.
     */
    private View buildSectionsPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(header("الأقسام"));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 24));

        // شريط صغير فوق: من نحن والتفاعل
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER);
        strip.setBackground(Ui.rounded(this, Ui.CARD_ALT, Ui.R_SHEET, Ui.BORDER, 1));
        strip.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
        Ui.rtl(strip);

        String[] stripNames = {"من نحن", "التفاعل", "رأيك"};
        int[] stripIcons = {MiniIcon.STAR, MiniIcon.HEART, MiniIcon.CHECK};
        int[] stripTargets = {8, 15, 10};
        for (int k = 0; k < stripNames.length; k++) {
            if (k > 0) {
                View sep = new View(this);
                sep.setBackgroundColor(Ui.BORDER);
                strip.addView(sep, new LinearLayout.LayoutParams(
                        Math.max(1, Ui.dp(this, 0.5f)), Ui.dp(this, 20)));
            }
            final int target = stripTargets[k];
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
            cell.addView(new MiniIcon(this, stripIcons[k]),
                    new LinearLayout.LayoutParams(Ui.dp(this, 17), Ui.dp(this, 17)));
            TextView label = Ui.text(this, stripNames[k], 10, Ui.MUTED, Ui.body(this));
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(1);
            label.setPadding(0, Ui.dp(this, 4), 0, 0);
            cell.addView(label);
            cell.setOnClickListener(v -> showPage(target));
            strip.addView(cell, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.gravity = Gravity.CENTER_HORIZONTAL;
        slp.bottomMargin = Ui.dp(this, 14);
        body.addView(strip, slp);

        // كروت كبيرة للأقسام الأساسية
        String[] names = {"الزكاة", "الفقه", "الأحاديث", "قصص الأنبياء", "المتون"};
        String[] subs = {"حاسبة الزكاة بنصاب محسوب", "كتب الفقه بمصادرها",
                "أحاديث بدرجتها ومصدرها", "قصص الأنبياء من المصادر", "المتون بنسخها المعتمدة"};
        int[] icons = {R.drawable.ic_tab_zakat, R.drawable.ic_tab_fiqh, R.drawable.ic_tab_hadith,
                R.drawable.ic_tab_stories, R.drawable.ic_tab_mutoon};
        int[] targets = {7, 12, 13, 17, 11};
        for (int i = 0; i < names.length; i++) {
            final int target = targets[i];
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(Ui.rounded(this, Ui.CARD, 20, Ui.BORDER, 1));
            card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
            Ui.rtl(card);

            ImageView icon = new ImageView(this);
            icon.setImageResource(icons[i]);
            icon.setColorFilter(Ui.GOLD);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
            ilp.setMarginEnd(Ui.dp(this, 14));
            card.addView(icon, ilp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView t = Ui.text(this, names[i], 17, Ui.TEXT, Ui.display(this));
            col.addView(t);
            TextView sub = Ui.text(this, subs[i], 11, Ui.MUTED, Ui.body(this));
            sub.setPadding(0, Ui.dp(this, 3), 0, 0);
            col.addView(sub);
            card.addView(col, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            card.setOnClickListener(v -> showPage(target));

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.bottomMargin = Ui.dp(this, 10);
            body.addView(card, clp);
        }

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return page;
    }

    /** Tasbih counter: the count and the target stay after the app is closed. */
    private View buildTasbihPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(header("المسبحة"));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(Ui.dp(this, 20), Ui.dp(this, 10), Ui.dp(this, 20), Ui.dp(this, 20));

        final TextView count = Ui.text(this, "", 64, Ui.GOLD, Ui.numbers(this));
        count.setGravity(Gravity.CENTER);
        body.addView(count);

        final TextView target = Ui.text(this, "", 13, Ui.MUTED, Ui.body(this));
        target.setGravity(Gravity.CENTER);
        target.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 18));
        body.addView(target);

        final int[] targets = {33, 99, 100};
        final String[] names = {"٣٣", "٩٩", "١٠٠"};
        final int[] chosen = {prefs.getInt("tasbih_target", 33)};
        final int[] value = {prefs.getInt("tasbih_count", 0)};

        final Runnable paint = () -> {
            count.setText(Mushaf.arabic(value[0]));
            target.setText("الهدف " + Mushaf.arabic(chosen[0]) + " — اضغط الرقم للتسبيح، اضغط مطولاً للتصفير");
        };

        LinearLayout pick = new LinearLayout(this);
        pick.setOrientation(LinearLayout.HORIZONTAL);
        pick.setGravity(Gravity.CENTER);
        for (int i = 0; i < targets.length; i++) {
            final int t = targets[i];
            TextView b = Ui.text(this, names[i], 14, Ui.TEXT, Ui.numbers(this));
            b.setGravity(Gravity.CENTER);
            b.setBackground(Ui.rounded(this, Ui.CARD, 30, Ui.BORDER, 1));
            b.setPadding(Ui.dp(this, 20), Ui.dp(this, 9), Ui.dp(this, 20), Ui.dp(this, 9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(Ui.dp(this, 5), 0, Ui.dp(this, 5), 0);
            b.setOnClickListener(v -> {
                chosen[0] = t;
                prefs.edit().putInt("tasbih_target", t).apply();
                paint.run();
            });
            pick.addView(b, lp);
        }
        body.addView(pick);

        TextView button = Ui.text(this, "سبّح", 20, Ui.BG, Ui.display(this));
        button.setGravity(Gravity.CENTER);
        button.setBackground(Ui.rounded(this, Ui.GOLD, 26));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 62));
        blp.topMargin = Ui.dp(this, 22);
        button.setOnClickListener(v -> {
            value[0]++;
            prefs.edit().putInt("tasbih_count", value[0]).apply();
            paint.run();
        });
        button.setOnLongClickListener(v -> {
            value[0] = 0;
            prefs.edit().putInt("tasbih_count", 0).apply();
            paint.run();
            return true;
        });
        body.addView(button, blp);

        paint.run();
        page.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll(page);
    }

    /** بترجّع رقم الشاشة المفتوحة دلوقتي — الاختبارات بتتأكد بيها إن كل خلية بتفتح قسمها. */
    int currentPageForTests() {
        return currentPage;
    }

    void showPage(int which) {
        if (!TESTING && which != currentPage && which >= 0 && which < pages.length && pages[which] != null) {
            // انتقال ناعم: الصفحة بتظهر بتلاشي بسيط مع حركة ٨dp، من غير وميض
            View next = pages[which];
            next.setAlpha(0f);
            next.setTranslationY(Ui.dp(this, 8));
            next.animate().alpha(1f).translationY(0f).setDuration(180).start();
        }
        currentPage = which;
        for (int i = 0; i < pages.length; i++) {
            if (pages[i] == null) continue;
            pages[i].setVisibility(i == which ? View.VISIBLE : View.GONE);
        }
        if (which == 2) updateQibla();
        if (which == 1) updateCountdown();
        paintNav();
    }

    private View header(String title) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 2));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(top);

        TextView t = Ui.text(this, title, 22, Ui.GOLD, Ui.display(this));
        top.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (currentPage != 0) {
            TextView back = Ui.text(this, "رجوع", 13, Ui.GOLD, Ui.body(this));
            back.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
            back.setOnClickListener(v -> goBack());
            top.addView(back, 0);
        }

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

            bell.setOnClickListener(v -> togglePrayer(index));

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

        TextView dedication = Ui.text(this, "صدقة جارية على روح فقيدتي 🤍", 14, Ui.GOLD, Ui.display(this));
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
            if (bells[i] == null) continue;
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
        return ContentScreens.adhkarPage(this);
    }

    // ------------------------------------------------------------- quran page

    private View buildQuranPage() {
        return ContentScreens.quranPage(this);
    }

    // ---------------------------------------------------------- settings page

    private View buildSettingsPage() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(header("الإعدادات"));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), Ui.dp(this, 20));

        // الشكل: الاتجاه والوضع
        body.addView(Ui.section(this, "الشكل"));

        final int[] themeIds = {Ui.THEME_A, Ui.THEME_B, Ui.THEME_C, Ui.THEME_CURRENT};
        final String[] themeNames = {"A (الافتراضي)", "B أخضر", "C ورقي", "الخلفية القديمة"};
        LinearLayout themesRow = new LinearLayout(this);
        themesRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < themeIds.length; i++) {
            final int id = themeIds[i];
            Button b = smallButton(themeNames[i]);
            markChoice(b, Ui.savedTheme(this) == id);
            b.setOnClickListener(v -> {
                Ui.setTheme(this, id);
                rebuild();
            });
            themesRow.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        body.addView(themesRow);

        final int[] modeIds = {Ui.MODE_AUTO, Ui.MODE_LIGHT, Ui.MODE_DARK};
        final String[] modeNames = {"حسب الموبايل", "لايت", "دارك"};
        LinearLayout modesRow = new LinearLayout(this);
        modesRow.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < modeIds.length; i++) {
            final int id = modeIds[i];
            Button b = smallButton(modeNames[i]);
            markChoice(b, Ui.savedMode(this) == id);
            b.setOnClickListener(v -> {
                Ui.setMode(this, id);
                rebuild();
            });
            modesRow.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        body.addView(modesRow);

        // النصوص: حجم الخط ووضع القراءة
        body.addView(Ui.section(this, "حجم النص ووضع القراءة"));
        body.addView(TextSize.chips(this, this::rebuild));

        // القارئ
        body.addView(Ui.section(this, "القارئ (الصوت)"));
        reciterButton = smallButton("القارئ: " + Reciters.name(this) + "  ▾");
        reciterButton.setOnClickListener(v -> showReciterPicker());
        body.addView(reciterButton, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // notifications
        body.addView(Ui.section(this, "التنبيهات"));

        LinearLayout masterRow = toggleRow("تنبيه عند وقت كل صلاة",
                PrayerScheduler.masterOn(this), (t, checked) -> onMasterChanged(checked));
        masterSwitch = (Toggle) masterRow.getTag();
        body.addView(masterRow);

        for (final int index : PRAYER_INDEXES) {
            LinearLayout row = toggleRow(index == PrayerCalc.SUNRISE
                    ? "الشروق (تنبيه بطلوع الشمس، من غير أذان)"
                    : PRAYERS[index], PrayerScheduler.prayerOn(this, index), (t, checked) -> {
                PrayerScheduler.setPrayerOn(this, index, checked);
                if (PrayerScheduler.masterOn(this)) PrayerScheduler.schedule(this);
                MawaqitWidget.refreshAll(this);
                refreshBells();
            });
            if (index != PrayerCalc.SUNRISE) {
                // صوت/صامت لكل صلاة لوحدها (الشروق مش صلاة فمالهاش أذان)
                boolean silent = PrayerScheduler.prayerSilent(this, index);
                Button snd = smallButton(silent ? "صامت" : "صوت");
                snd.setTextSize(12);
                snd.setTextColor(silent ? Ui.MUTED : Ui.GOLD);
                snd.setOnClickListener(v -> togglePrayerSound(index));
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                slp.setMarginStart(Ui.dp(this, 8));
                row.addView(snd, slp);
                soundButtons[index] = snd;
            }
            body.addView(row);
        }

        body.addView(toggleRow("إشعار ثابت بالصلاة القادمة",
                PrayerScheduler.nextNotificationOn(this), (t, checked) -> {
                    PrayerScheduler.setNextNotificationOn(this, checked);
                    Toast.makeText(this, checked ? "الإشعار الثابت اتفعّل" : "الإشعار الثابت اتقفل",
                            Toast.LENGTH_SHORT).show();
                }));

        // تنبيهات الأذكار: صباح ومساء ونوم، كل واحد بمفتاح ووقت
        body.addView(Ui.section(this, "تنبيهات الأذكار"));
        for (final String kind : AdhkarReminders.KINDS) {
            final int ki = AdhkarReminders.index(kind);
            LinearLayout row = toggleRow(AdhkarReminders.TITLES[ki],
                    AdhkarReminders.on(this, kind), (t, checked) -> {
                        if (checked && Build.VERSION.SDK_INT >= 33
                                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                                != PackageManager.PERMISSION_GRANTED) {
                            t.setChecked(false);
                            pendingAdhkar = kind;
                            requestPermissions(
                                    new String[]{"android.permission.POST_NOTIFICATIONS"},
                                    REQ_NOTIFICATIONS);
                            return;
                        }
                        AdhkarReminders.setOn(this, kind, checked);
                        AdhkarReminders.schedule(this);
                        Toast.makeText(this, checked
                                        ? AdhkarReminders.TITLES[ki] + " هيفضل ينبهك "
                                          + AdhkarReminders.timeText(this, kind)
                                        : "تنبيه " + AdhkarReminders.TITLES[ki] + " اتقفل",
                                Toast.LENGTH_SHORT).show();
                    });
            Button when = smallButton(AdhkarReminders.timeText(this, kind));
            when.setOnClickListener(v -> pickAdhkarTime(kind, when));
            LinearLayout.LayoutParams whenLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            whenLp.setMarginStart(Ui.dp(this, 8));
            row.addView(when, whenLp);
            body.addView(row);
        }

        body.addView(Ui.section(this, "تنبيه قبل الصلاة"));
        for (final int index : PRE_INDEXES) {
            LinearLayout row = Ui.row(this);
            TextView name = Ui.text(this, PRAYERS[index], 15, Ui.TEXT, Ui.body(this));
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button b = new Button(this);
            b.setText(preLabel(PrayerScheduler.preMinutes(this, index)));
            b.setTextSize(12);
            b.setAllCaps(false);
            b.setTextColor(Ui.GOLD);
            b.setBackground(Ui.rounded(this, Ui.CARD, 12, Ui.BORDER, 1));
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

        Button muezzins = smallButton("المؤذن: " + Muezzins.name(this) + "  ▾");
        muezzins.setOnClickListener(v -> showMuezzins());
        body.addView(muezzins, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button bundled = smallButton("أذان التطبيق (شغال أوفلاين)");
        bundled.setOnClickListener(v -> {
            PrayerScheduler.setSound(this, PrayerScheduler.bundledSound(this),
                    PrayerScheduler.BUNDLED_SOUND_NAME);
            soundLabel.setText("الصوت الحالي: " + PrayerScheduler.soundName(this));
            Toast.makeText(this, "بقى أذان التطبيق — شغال من غير نت", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams bundledLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bundledLp.topMargin = Ui.dp(this, 4);
        body.addView(bundled, bundledLp);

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

        // فحص الأذان: حالة النظام الحقيقية، وكل سطر ناقص جنبه إصلاحه
        body.addView(Ui.section(this, "فحص الأذان"));
        adhanCheckBox = new LinearLayout(this);
        adhanCheckBox.setOrientation(LinearLayout.VERTICAL);
        body.addView(adhanCheckBox);

        Button listenNow = smallButton("اسمع الأذان دلوقتي");
        listenNow.setOnClickListener(v -> playAdhanNow());
        LinearLayout.LayoutParams listenLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        listenLp.topMargin = Ui.dp(this, 6);
        body.addView(listenNow, listenLp);
        fillAdhanCheck();

        // الأذان بيطلع على مسار المنبه (USAGE_ALARM)، فمش محتاجين إذن الوضع الصامت
        // اللي Play بتعتبره إذن مقيّد: الصوت بيمشي على مسار المنبه مش على الإشعارات.

        // calculation
        body.addView(Ui.section(this, "طريقة الحساب"));
        methodButton = new Button(this);
        methodButton.setText(PrayerScheduler.methodName(this) + "  ▾");
        methodButton.setAllCaps(false);
        methodButton.setTextSize(13);
        methodButton.setTextColor(Ui.GOLD);
        methodButton.setBackground(Ui.rounded(this, Ui.CARD, 12, Ui.BORDER, 1));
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
            minus.setTextColor(Ui.GOLD);
            minus.setBackground(Ui.rounded(this, Ui.CARD, 12, Ui.BORDER, 1));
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
            plus.setTextColor(Ui.GOLD);
            plus.setBackground(Ui.rounded(this, Ui.CARD, 12, Ui.BORDER, 1));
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

        // التوقيت: المستخدم بيشوف المنطقة الزمنية اللي التطبيق ماشي عليها، ويقدر يصلّحها
        body.addView(Ui.section(this, "التوقيت"));
        TextView tzLine = Ui.text(this, DeviceTime.zoneLine(this), 14, Ui.TEXT, Ui.body(this));
        tzLine.setTextDirection(View.TEXT_DIRECTION_LTR);
        tzLine.setGravity(Gravity.END);
        tzLine.setContentDescription("المنطقة الزمنية");
        body.addView(tzLine);
        TextView tzNote = Ui.text(this,
                "المواقيت بتتحسب بساعة الموبايل ومنطقته الزمنية، وبتتغيّر لوحدها مع التوقيت الصيفي. "
                        + "لو الوقت مش مطابق، صلّح التاريخ والوقت في الموبايل من الزرار ده.",
                11, Ui.MUTED, Ui.body(this));
        tzNote.setLineSpacing(Ui.dp(this, 3), 1f);
        tzNote.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        body.addView(tzNote);
        Button tzBtn = smallButton("إعدادات التاريخ والوقت");
        tzBtn.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_DATE_SETTINGS));
            } catch (Exception e) {
                openSystem(Settings.ACTION_SETTINGS);
            }
        });
        body.addView(tzBtn);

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
                "مواقيتي — كل المحتوى جوه التطبيق وبيشتغل من غير إنترنت، والحسابات كلها على الجهاز. "
                        + "الإنترنت بيُستخدم في حاجتين بس: تنزيل صوت التلاوة، وقسم التفاعل. "
                        + "مفيش إعلانات ولا تتبع ولا حساب.",
                12, Ui.MUTED, Ui.body(this));
        about.setLineSpacing(Ui.dp(this, 3), 1f);
        body.addView(about);

        Button aboutBtn = smallButton("من نحن");
        aboutBtn.setOnClickListener(v -> showAbout());
        LinearLayout.LayoutParams aboutLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aboutLp.topMargin = Ui.dp(this, 10);
        body.addView(aboutBtn, aboutLp);

        page.addView(body);
        return scroll(page);
    }

    /** اختيار المؤذن: قايمة أصوات حرة، وكل صوت بيتسمّع قبل ما يختاره. */
    private void showMuezzins() {
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(MuezzinScreen.build(this));
        final android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setTitle("اختار المؤذن")
                .setView(scroll)
                .setNegativeButton("تم", null)
                .create();
        dialog.setOnDismissListener(d -> MuezzinScreen.stop());
        dialog.show();
    }

    /** اختيار القارئ: بيتحفظ ويفضل بعد ما التطبيق يتقفل. */
    private void showReciterPicker() {
        final String[] names = new String[Reciters.LIST.length];
        int checked = 0;
        for (int i = 0; i < Reciters.LIST.length; i++) {
            names[i] = Reciters.LIST[i][1];
            if (Reciters.LIST[i][0].equals(Reciters.id(this))) checked = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("اختار القارئ")
                .setSingleChoiceItems(names, checked, (dialog, which) -> {
                    Reciters.setId(this, Reciters.LIST[which][0]);
                    if (reciterButton != null) {
                        reciterButton.setText("القارئ: " + Reciters.name(this) + "  ▾");
                    }
                    Toast.makeText(this, "القارئ: " + Reciters.name(this), Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    /** بيميّز الاختيار المحدد في صف الأزرار. */
    private void markChoice(Button b, boolean on) {
        b.setTextColor(on ? Ui.BG : Ui.GOLD);
        b.setBackground(Ui.rounded(this, on ? Ui.GOLD : Ui.CARD, 12, on ? Ui.GOLD : Ui.BORDER, 1));
    }

    /** شريط الحالة وشريط التنقل بلون الخلفية، وأيقوناتهم تبان على فاتح أو غامق. */
    /**
     * من أندرويد 15 (والتطبيقات اللي بتستهدف API 35+) النظام بيمدّد الشاشة تحت أشرطة
     * الحالة والتنقل، فبنحط مساحة الأشرطة حشوة للجذر عشان مفيش عنوان يتغطى.
     */
    private void applyEdgeToEdge() {
        if (Build.VERSION.SDK_INT < 30) return;
        View content = findViewById(android.R.id.content);
        if (content == null) return;
        getWindow().setDecorFitsSystemWindows(false);
        content.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(
                    android.view.WindowInsets.Type.systemBars()
                            | android.view.WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
    }

    private void applySystemBars() {
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().setNavigationBarColor(Ui.BG);
        View decor = getWindow().getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (Ui.dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        decor.setSystemUiVisibility(flags);
    }

    /** يعيد بناء الشاشات بعد تغيير الشكل، ويفضل واقف في الإعدادات. */
    private void rebuild() {
        Ui.applySaved(this);
        setTheme(Ui.dark ? R.style.AppTheme : R.style.AppTheme_Light);
        applySystemBars();
        setContentView(buildUi());
        refreshTimes();
        showPage(6);
    }

    /**
     * صف تنبيه واحد: النص يمين، المفتاح شمال، هامش ١٦ من الناحيتين، وارتفاع ٥٦.
     * المفتاح نفسه هو Toggle بتاعنا (مسار ٥٢×٣٢ ودايرة ٢٤ جوّاه).
     */
    private LinearLayout toggleRow(String label, boolean checked, Toggle.OnChange change) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(row);
        row.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        row.setMinimumHeight(Ui.dp(this, 56));

        TextView t = Ui.text(this, label, 15, Ui.TEXT, Ui.body(this));
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Toggle toggle = new Toggle(this);
        toggle.setChecked(checked);
        toggle.setOnChange(change);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                Ui.dp(this, 52), Ui.dp(this, 32));
        lp.setMarginStart(Ui.dp(this, 16));
        row.addView(toggle, lp);
        row.setTag(toggle);
        return row;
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

    /** صوت/صامت لكل صلاة لوحدها. */
    private void togglePrayerSound(int index) {
        boolean silent = !PrayerScheduler.prayerSilent(this, index);
        PrayerScheduler.setPrayerSilent(this, index, silent);
        Button b = soundButtons[index];
        if (b != null) {
            b.setText(silent ? "صامت" : "صوت");
            b.setTextColor(silent ? Ui.MUTED : Ui.GOLD);
        }
        Toast.makeText(this, silent
                ? "صلاة " + PRAYERS[index] + " بقت صامتة — إشعار من غير صوت"
                : "صلاة " + PRAYERS[index] + " بقت بصوت", Toast.LENGTH_SHORT).show();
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

    /** اختيار وقت تنبيه أذكار معيّن، والزرار بيعرض الوقت الجديد في نفس اللحظة. */
    private void pickAdhkarTime(final String kind, final Button label) {
        new android.app.TimePickerDialog(this, (view, hour, minute) -> {
            AdhkarReminders.setTime(this, kind, hour, minute);
            if (AdhkarReminders.on(this, kind)) AdhkarReminders.schedule(this);
            label.setText(AdhkarReminders.timeText(this, kind));
            Toast.makeText(this, AdhkarReminders.TITLES[AdhkarReminders.index(kind)]
                    + " بقى " + AdhkarReminders.timeText(this, kind), Toast.LENGTH_SHORT).show();
        }, AdhkarReminders.hour(this, kind), AdhkarReminders.minute(this, kind), false).show();
    }

    /**
     * فتح قسم أذكار معيّن (من إشعار التنبيه): بيوقف على قسم الأذكار، وبيفتح القسم
     * نفسه فوقه، بنفس المسار اللي المستخدم بيمشي عليه بإيده.
     */
    void openAdhkarSection(String kind) {
        showPage(3);
        JSONArray sections = ContentUi.visibleSections(ContentUi.adhkar(this));
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            if (sec == null || !kind.equals(sec.optString("id"))) continue;
            View host = pages[3];
            if (host instanceof FrameLayout) {
                ((FrameLayout) host).addView(ContentScreens.sectionView(this, sec));
            }
            return;
        }
    }

    /** الإشعار جاي ومعاه نوع الذكر: نفتح قسمه على طول. */
    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String kind = intent.getStringExtra(AdhkarReminders.EXTRA_KIND);
        if (kind == null || kind.length() == 0) return;
        intent.removeExtra(AdhkarReminders.EXTRA_KIND);
        openAdhkarSection(kind);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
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
        // التنبيه اتفعّل: لو إذن الدقة ناقص بنسأله دلوقتي، لأن ده اللي بيخلي الأذان يتأخر
        if (PrayerScheduler.needsExact(this)) {
            new AlertDialog.Builder(this)
                    .setTitle("خطوة أخيرة: الأذان في وقته")
                    .setMessage("التنبيه اتفعّل. بس أندرويد لسه ممكن يأخره لأنه مش مسموح له "
                            + "يضبط منبه في الدقيقة بالظبط.\n\n"
                            + "من شاشة «المنبهات والتذكيرات» فعّل الإذن لمواقيتي.")
                    .setPositiveButton("اسمح", (d, w) -> PrayerScheduler.askExact(this))
                    .setNegativeButton("بعدين", null)
                    .show();
        }
        refreshAlarmWarning();
    }

    /** كارت التحذير: بيظهر بس لما التنبيه مفعّل وإذن الدقة ناقص. */
    private View alarmWarningCard() {
        LinearLayout card = Ui.card(this, false);
        card.setContentDescription("تحذير التنبيه في وقته");
        card.addView(Ui.text(this, "الأذان مش مضمون في وقته", 15, Ui.GOLD, Ui.display(this)));
        TextView detail = Ui.text(this,
                "أندرويد مش مسموح له يضبط منبه في الدقيقة بالظبط، فممكن يأخر التنبيه دقايق. "
                        + "دوس «اسمح» وفعّل «المنبهات والتذكيرات» لمواقيتي.",
                12, Ui.MUTED, Ui.body(this));
        detail.setLineSpacing(Ui.dp(this, 3), 1f);
        detail.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        card.addView(detail);
        Button allow = smallButton("اسمح بالتنبيه في وقته");
        allow.setOnClickListener(v -> PrayerScheduler.askExact(this));
        card.addView(allow);
        card.setVisibility(View.GONE);
        return card;
    }

    /** بيحدّث التحذير من حالة النظام الحقيقية (بعد ما المستخدم يرجع من شاشة السماح). */
    private void refreshAlarmWarning() {
        if (alarmWarning == null) return;
        boolean show = PrayerScheduler.masterOn(this) && PrayerScheduler.needsExact(this);
        alarmWarning.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    // -------------------------------------------------------------- فحص الأذان

    /** بيرسم حالة الأذان من النظام نفسه (مش من إعدادات التطبيق). */
    private void fillAdhanCheck() {
        if (adhanCheckBox == null) return;
        adhanCheckBox.removeAllViews();
        java.util.List<AdhanCheck.Item> items = AdhanCheck.items(this);
        int bad = 0;
        for (AdhanCheck.Item it : items) if (!it.ok) bad++;

        TextView summary = Ui.text(this, bad == 0
                        ? "كل حاجة تمام — الأذان هيسمع في وقته ✓"
                        : "ناقص " + Ui.arabicDigits(String.valueOf(bad)) + " حاجة عشان تسمع الأذان",
                13, bad == 0 ? Ui.GREEN : Ui.GOLD, Ui.body(this));
        summary.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 6));
        adhanCheckBox.addView(summary);

        for (AdhanCheck.Item it : items) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.rounded(this, Ui.CARD, 14, Ui.BORDER, 1));
            card.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));

            LinearLayout top = Ui.row(this);
            TextView mark = Ui.text(this, it.ok ? "✓" : "✗", 14,
                    it.ok ? Ui.GREEN : Ui.GOLD, Ui.display(this));
            mark.setPadding(0, 0, Ui.dp(this, 6), 0);
            top.addView(mark);
            TextView label = Ui.text(this, it.label, 14, Ui.TEXT, Ui.body(this));
            top.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (it.fix != AdhanCheck.FIX_NONE) {
                Button fix = smallButton(it.fixLabel);
                fix.setTextSize(11);
                fix.setOnClickListener(v -> fixAdhan(it.fix));
                top.addView(fix);
            }
            card.addView(top);

            TextView detail = Ui.text(this, it.detail, 11, Ui.MUTED, Ui.body(this));
            detail.setGravity(Gravity.RIGHT);
            detail.setPadding(0, Ui.dp(this, 2), 0, 0);
            card.addView(detail);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 4);
            adhanCheckBox.addView(card, lp);
        }

        if (AdhanCheck.needsAutostartHint(this)) {
            LinearLayout hint = new LinearLayout(this);
            hint.setOrientation(LinearLayout.VERTICAL);
            hint.setBackground(Ui.rounded(this, Ui.CARD, 14, Ui.BORDER, 1));
            hint.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));

            LinearLayout top = Ui.row(this);
            TextView mark = Ui.text(this, "!", 14, Ui.GOLD, Ui.display(this));
            mark.setPadding(0, 0, Ui.dp(this, 6), 0);
            top.addView(mark);
            TextView label = Ui.text(this, "بدء تلقائي (شاومي/ريد مي)", 14, Ui.TEXT, Ui.body(this));
            top.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            Button fix = smallButton("اسمح");
            fix.setTextSize(11);
            fix.setOnClickListener(v -> openMiuiAutostart());
            top.addView(fix);
            hint.addView(top);

            TextView detail = Ui.text(this,
                    "شاومي بتقفل تنبيهات التطبيق لو البدء التلقائي مقفول — اسمح مرة واحدة من الشاشة اللي هتفتح",
                    11, Ui.MUTED, Ui.body(this));
            detail.setGravity(Gravity.RIGHT);
            detail.setPadding(0, Ui.dp(this, 2), 0, 0);
            hint.addView(detail);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = Ui.dp(this, 4);
            adhanCheckBox.addView(hint, lp);
        }
    }

    /** شاشة البدء التلقائي في MIUI؛ لو مش موجودة بنفتح بيانات التطبيق. */
    private void openMiuiAutostart() {
        try {
            Intent i = new Intent();
            i.setComponent(new android.content.ComponentName("com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"));
            startActivity(i);
        } catch (Exception e) {
            openSystem(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        }
    }

    private void fixAdhan(int fix) {
        switch (fix) {
            case AdhanCheck.FIX_NOTIFICATIONS:
                if (Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},
                            REQ_NOTIFICATIONS);
                } else {
                    openSystem(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                }
                break;
            case AdhanCheck.FIX_CHANNEL:
                PrayerScheduler.recreateChannels(this);
                Toast.makeText(this, "القناة اتبنت من جديد بصوت " + PrayerScheduler.soundName(this),
                        Toast.LENGTH_LONG).show();
                fillAdhanCheck();
                break;
            case AdhanCheck.FIX_EXACT:
                try {
                    Intent i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Exception e) {
                    openSystem(Settings.ACTION_SETTINGS);
                }
                break;
            case AdhanCheck.FIX_DND:
                try {
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
                    Toast.makeText(this, "اسمح لتطبيق مواقيتي يشتغل والموبايل صامت",
                            Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    openSystem(Settings.ACTION_SETTINGS);
                }
                break;
            case AdhanCheck.FIX_BATTERY:
                // طلب مباشر بدل لستة الإعدادات المدفونة: شاشة النظام بتسأل «تسمح؟» على طول
                try {
                    Intent direct = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    direct.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(direct);
                } catch (Exception e) {
                    try {
                        startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                    } catch (Exception e2) {
                        openSystem(Settings.ACTION_SETTINGS);
                    }
                }
                break;
            case AdhanCheck.FIX_FULLSCREEN:
                try {
                    Intent fs = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
                    fs.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(fs);
                } catch (Exception e) {
                    openSystem(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                }
                break;
            case AdhanCheck.FIX_OEM:
                AdhanCheck.openAutostart(this);
                Toast.makeText(this, "فعّل التشغيل التلقائي والبطارية لمواقيتي زي ما مكتوب فوق",
                        Toast.LENGTH_LONG).show();
                break;
            case AdhanCheck.FIX_VOLUME:
                try {
                    startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS));
                } catch (Exception e) {
                    openSystem(Settings.ACTION_SETTINGS);
                }
                Toast.makeText(this, "على الأغلب زوّد «صوت المنبه» أو «الوسائط» مش المكالمات",
                        Toast.LENGTH_LONG).show();
                break;
            case AdhanCheck.FIX_CHOOSE:
                PrayerScheduler.setSound(this, PrayerScheduler.bundledSound(this),
                        PrayerScheduler.BUNDLED_SOUND_NAME);
                if (soundLabel != null) {
                    soundLabel.setText("الصوت الحالي: " + PrayerScheduler.soundName(this));
                }
                Toast.makeText(this, "بقى أذان التطبيق — شغال من غير نت", Toast.LENGTH_LONG).show();
                fillAdhanCheck();
                break;
            case AdhanCheck.FIX_MASTER:
                prefs.edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
                PrayerScheduler.initChannels(this);
                PrayerScheduler.schedule(this);
                if (masterSwitch != null) masterSwitch.setChecked(true);
                fillAdhanCheck();
                break;
            default:
                break;
        }
    }

    private void openSystem(String action) {
        try {
            Intent i = new Intent(action);
            i.setData(Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) { }
        }
    }

    /** بيشغّل الأذان المختار على طول، عشان يتأكد بصوته مش بالكلام. */
    private void playAdhanNow() {
        if (PrayerScheduler.soundUriFor(this) == null) {
            Toast.makeText(this, "الصوت الحالي «بدون صوت» — اختار أذان من تحت الأول",
                    Toast.LENGTH_LONG).show();
            return;
        }
        boolean started = AdhanService.start(this, PrayerCalc.MAGHRIB, false, 0, true);
        if (!started) {
            PrayerScheduler.showTest(this);
            Toast.makeText(this, "شغّلت التنبيه بدل الصوت — لو لسه مش سامع، بص على «صوت المنبه» فوق",
                    Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "الأذان شغّال — زرار الإيقاف في شريط الإشعارات",
                    Toast.LENGTH_LONG).show();
        }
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
        String dateText = Ui.arabicDigits(f.format(new Date()));

        IslamicCalendar ic = new IslamicCalendar();
        ic.setTimeInMillis(System.currentTimeMillis());
        String hijriText = Ui.arabicDigits(String.format(Locale.US, "%d %s %d هـ",
                ic.get(IslamicCalendar.DAY_OF_MONTH),
                HIJRI_MONTHS[Math.max(0, Math.min(11, ic.get(IslamicCalendar.MONTH)))],
                ic.get(IslamicCalendar.YEAR)));

        for (TextView c : chips) c.setText(cityName + " ▾");
        for (TextView d : dates) d.setText(dateText);
        for (TextView h : hijris) h.setText(hijriText);
        if (homeDate != null) homeDate.setText(hijriToday() + " — " + dateText);

        double[] t = timesForToday();
        for (int i = 0; i < 6; i++) {
            if (timeViews[i] != null) timeViews[i].setText(Ui.arabicDigits(PrayerCalc.hhmm(t[i])));
        }
        for (int k = 0; k < HOME_PRAYERS.length; k++) {
            if (homePrayerTimes[k] != null) {
                homePrayerTimes[k].setText(Ui.arabicDigits(PrayerCalc.hhmm(t[HOME_PRAYERS[k]])));
            }
        }
        setAyahOfDay();
        if (timesNote != null) {
            timesNote.setText("الحساب: " + PrayerScheduler.methodName(this) + " — بيتم على الجهاز");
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
            if (homeRing != null) {
                homeNextName.setText("الفجر");
                homeNextTime.setText(Ui.arabicDigits(
                        PrayerCalc.hhmm(tm[PrayerCalc.FAJR] + off[PrayerCalc.FAJR])));
                homeRing.setData("", "", countdownShort(nextAt - now), fraction(prevAt, nextAt, now));
                highlightHome(-1);
            }
            highlight(-1);
            return;
        }

        ring.setData(PRAYERS[next], PrayerCalc.hhmm(t[next]), countdown(nextAt - now),
                fraction(prevAt, nextAt, now));
        if (homeRing != null) {
            homeNextName.setText(PRAYERS[next]);
            homeNextTime.setText(Ui.arabicDigits(PrayerCalc.hhmm(t[next])));
            homeRing.setData("", "", countdownShort(nextAt - now), fraction(prevAt, nextAt, now));
            highlightHome(next);
        }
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

    /** العد التنازلي في الدايرة الصغيرة: فوق الساعة «٧ س ٥ د»، وتحتها د:ث. */
    private String countdownShort(long millis) {
        long s = Math.max(0, millis / 1000);
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return Ui.arabicDigits(h + " س " + m + " د");
        if (m > 0) return Ui.arabicDigits(m + " د " + sec + " ث");
        return Ui.arabicDigits(sec + " ث");
    }

    /** العدّاد الكبير: مدة بالعربي، مش ساعة — عشان ما يتلخبطش مع صيغة ١٢ ساعة. */
    private String countdown(long millis) {
        long s = Math.max(0, millis / 1000);
        long h = s / 3600, m = (s % 3600) / 60, sec = s % 60;
        if (h > 0) return Ui.arabicDigits(h + " س " + m + " د " + sec + " ث");
        if (m > 0) return Ui.arabicDigits(m + " د " + sec + " ث");
        return Ui.arabicDigits(sec + " ث");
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
        String info = Ui.arabicDigits(String.format(Locale.US, "اتجاه القبلة: %.0f°  •  المسافة إلى مكة: %.0f كم",
                bearing, dist));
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
            if (granted && pendingAdhkar != null) {
                AdhkarReminders.setOn(this, pendingAdhkar, true);
                AdhkarReminders.schedule(this);
                Toast.makeText(this, AdhkarReminders.TITLES[AdhkarReminders.index(pendingAdhkar)]
                        + " هيفضل ينبهك " + AdhkarReminders.timeText(this, pendingAdhkar),
                        Toast.LENGTH_SHORT).show();
                pendingAdhkar = null;
                rebuild();
                return;
            }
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
        fillAdhanCheck();
        refreshAlarmWarning();
        refreshTimes();
    }

    @Override
    protected void onDestroy() {
        if (Build.VERSION.SDK_INT >= 33 && backCallback != null) {
            try {
                getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
            } catch (Throwable ignored) {
            }
            backCallback = null;
        }
        super.onDestroy();
        handler.removeCallbacks(ticker);
    }
}
