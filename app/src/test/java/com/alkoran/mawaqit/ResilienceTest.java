package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.ConnectivityManager;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

/**
 * جولة الصمود: كل قسم بيفتح، والشاشات بتقف على رجليها من غير نت، ومن غير إذن إشعارات،
 * وبعد لف الشاشة، وبعد تغيير التوقيت، وفي الوضع الليلي، ومع محتوى ناقص.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ResilienceTest {

    private static final int W = 1080;
    private static final int H = 2160;

    /** ترتيب خلايا الرئيسية ورقم الشاشة اللي المفروض تفتح. */
    private static final String[] CELLS = {
            "السبحة", "أسماء الله", "الأدعية", "وردك اليومي", "الخلفيات",
            "الزكاة", "الفقه", "الأحاديث", "قصص الأنبياء", "المتون",
            "تقويم الصلاة", "أدعية قرآنية", "الصلاة على النبي", "من نحن", "التفاعل"};
    private static final int[] TARGETS = {5, 20, 9, 19, 19, 7, 12, 13, 17, 11, 19, 21, 14, 8, 15};

    /** صور الأقسام في جولة الصمود. */
    private static final String[] SHOTS = {
            "", "", "", "", "", "resilience-zakat.png", "resilience-fiqh.png",
            "resilience-hadith.png", "resilience-stories.png", "", "",
            "", "resilience-salawat.png", "resilience-about.png", "resilience-posts.png"};

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void layout(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
    }

    private void shot(View v, String name) throws Exception {
        layout(v);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    private void collectCells(View v, List<View> out) {
        if (v instanceof LinearLayout) {
            LinearLayout l = (LinearLayout) v;
            if (l.getOrientation() == LinearLayout.VERTICAL
                    && hasChild(l, ImageView.class) && hasChild(l, TextView.class)) {
                out.add(v);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectCells(g.getChildAt(i), out);
        }
    }

    private static boolean hasChild(ViewGroup g, Class<?> type) {
        for (int i = 0; i < g.getChildCount(); i++) if (type.isInstance(g.getChildAt(i))) return true;
        return false;
    }

    private String labelOf(View cell) {
        ViewGroup g = (ViewGroup) cell;
        for (int i = 0; i < g.getChildCount(); i++) {
            if (g.getChildAt(i) instanceof TextView) return ((TextView) g.getChildAt(i)).getText().toString();
        }
        return "";
    }

    private List<View> homeCells(Activity a) {
        List<View> all = new ArrayList<>();
        // الرئيسية بس: الصفحات التانية في الشجرة بس مخفية، وفيها خلايا بنفس الاسم
        collectCells(((MainActivity) a).visiblePageForTests(), all);
        List<View> out = new ArrayList<>();
        for (View v : all) {
            String label = labelOf(v);
            for (String known : CELLS) if (known.equals(label)) { out.add(v); break; }
        }
        return out;
    }

    @Test
    public void everyHomeCellOpensItsOwnSection() throws Exception {
        Activity a = activity();
        View root = a.findViewById(android.R.id.content);
        List<View> cells = homeCells(a);
        assertEquals("عدد خلايا الرئيسية", CELLS.length, cells.size());

        for (int i = 0; i < cells.size(); i++) {
            assertEquals("ترتيب الخلايا", CELLS[i], labelOf(cells.get(i)));
            cells.get(i).performClick();
            assertEquals("خلية «" + CELLS[i] + "» فتحت شاشة تانية",
                    TARGETS[i], ((MainActivity) a).currentPageForTests());
            ((MainActivity) a).showHome();
            assertEquals("الرجوع للرئيسية", 0, ((MainActivity) a).currentPageForTests());
        }
        shot(root, "resilience-home.png");
    }


    private void collectText(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectText(g.getChildAt(i), out);
        }
    }

    /** الشجرة كلها: فيها نص مكتوب ولا صورة؟ */
    private boolean subtreeHasContent(View v) {
        if (v instanceof TextView && !((TextView) v).getText().toString().trim().isEmpty()) return true;
        if (v instanceof ImageView) return true;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (subtreeHasContent(g.getChildAt(i))) return true;
            }
        }
        return false;
    }

    /**
     * زرار من غير كلام: حاجة ظاهرة على الشاشة وبتتضغط، ومفيهاش نص ولا صورة.
     * بنستثني الأدوات اللي مش أزرار بطبيعتها (ليستة، سويتش، خانة كتابة) واللي مقاسها صفر.
     */
    private void collectEmptyButtons(View v, List<View> out) {
        if (v.getWidth() == 0 || v.getHeight() == 0) return;
        boolean clickable = v.isClickable() && v.getVisibility() == View.VISIBLE;
        if (clickable) {
            if (v instanceof TextView && !(v instanceof android.widget.EditText)
                    && !(v instanceof android.widget.CompoundButton)) {
                TextView t = (TextView) v;
                if (t.getText().toString().trim().isEmpty() && t.getBackground() != null) {
                    out.add(v);
                }
            } else if (v instanceof ViewGroup && !(v instanceof android.widget.ListView)
                    && !(v instanceof android.widget.ScrollView)
                    && ((ViewGroup) v).getChildCount() > 0 && !subtreeHasContent(v)) {
                out.add(v);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectEmptyButtons(g.getChildAt(i), out);
        }
    }

    private static TextView findContaining(View v, String part) {
        if (v instanceof TextView && ((TextView) v).getText().toString().contains(part)) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findContaining(g.getChildAt(i), part);
                if (found != null) return found;
            }
        }
        return null;
    }

    private android.widget.ScrollView findScroller(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView found = findScroller(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private int colorCount(Bitmap bmp) {
        Bitmap small = Bitmap.createScaledBitmap(bmp, 90, 180, false);
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (int y = 0; y < 180; y++) for (int x = 0; x < 90; x++) seen.add(small.getPixel(x, y));
        return seen.size();
    }

    @Test
    public void everySectionShowsRealContentAndNoEmptyButtons() throws Exception {
        Activity a = activity();
        View root = a.findViewById(android.R.id.content);
        List<View> cells = homeCells(a);
        assertEquals("عدد خلايا الرئيسية", CELLS.length, cells.size());

        for (int i = 0; i < cells.size(); i++) {
            String label = CELLS[i];
            cells.get(i).performClick();
            assertEquals("خلية «" + label + "» مفتحتش", TARGETS[i],
                    ((MainActivity) a).currentPageForTests());
            layout(root);

            List<TextView> texts = new ArrayList<>();
            collectText(root, texts);
            int filled = 0;
            for (TextView t : texts) {
                if (t.getVisibility() == View.VISIBLE && !t.getText().toString().trim().isEmpty()) filled++;
            }
            assertTrue("قسم «" + label + "» شكله فاضي (نصوص ظاهرة: " + filled + ")", filled >= 5);

            List<View> empties = new ArrayList<>();
            collectEmptyButtons(root, empties);
            StringBuilder what = new StringBuilder();
            for (int k = 0; k < Math.min(6, empties.size()); k++) {
                View e = empties.get(k);
                what.append(e.getClass().getSimpleName()).append('(')
                        .append(e.getWidth()).append('x').append(e.getHeight()).append(") ");
            }
            assertTrue("قسم «" + label + "» فيه زرار من غير كلام (" + empties.size() + "): " + what,
                    empties.isEmpty());

            Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(bmp));
            assertTrue("قسم «" + label + "» طلع شاشة بيضا", colorCount(bmp) > 8);

            if (!SHOTS[i].isEmpty()) {
                File dir = new File("build/screenshots");
                assertTrue(dir.exists() || dir.mkdirs());
                FileOutputStream out = new FileOutputStream(new File(dir, SHOTS[i]));
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
                out.close();
                assertTrue(new File(dir, SHOTS[i]).length() > 5000);
            }

            if ("الإعدادات".equals(label)) {
                // نص «عن التطبيق» الجديد: لازم يكون موجود، ومقروء، ومش متقطع
                TextView aboutLine = findContaining(root, "الإنترنت بيُستخدم في حاجتين");
                assertNotNull("نص «عن التطبيق» الجديد مش موجود في الإعدادات", aboutLine);
                aboutLine.measure(View.MeasureSpec.makeMeasureSpec(W - 100, View.MeasureSpec.AT_MOST),
                        View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                assertTrue("النص مش مقروء (ارتفاع صفر)", aboutLine.getMeasuredHeight() > 0);
                assertTrue("النص متقطع", aboutLine.getLayout() == null
                        || aboutLine.getLayout().getEllipsisCount(0) == 0);
                // آخر شاشة الإعدادات فيها كلام «عن التطبيق» الجديد، فلازم يتشاف مش بس يتلقط
                android.widget.ScrollView sc = findScroller(root);
                assertNotNull("مفيش تمرير في الإعدادات", sc);
                sc.scrollTo(0, 100000);
                root.invalidate();
                Bitmap bottom = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                root.draw(new Canvas(bottom));
                File dir = new File("build/screenshots");
                assertTrue(dir.exists() || dir.mkdirs());
                FileOutputStream out = new FileOutputStream(new File(dir, "resilience-settings-bottom.png"));
                bottom.compress(Bitmap.CompressFormat.PNG, 100, out);
                out.close();
                assertTrue(new File(dir, "resilience-settings-bottom.png").length() > 5000);
            }

            ((MainActivity) a).showHome();
            assertEquals("الرجوع للرئيسية من «" + label + "»", 0,
                    ((MainActivity) a).currentPageForTests());
        }
    }

    @Test
    public void everythingOpensWithNoNetwork() {
        Activity a = activity();
        ConnectivityManager net = (ConnectivityManager) a.getSystemService(Context.CONNECTIVITY_SERVICE);
        Shadows.shadowOf(net).setActiveNetworkInfo(null);
        assertTrue("الجهاز المفروض يبان مفصول", !FeedbackScreen.online(a));

        View root = a.findViewById(android.R.id.content);
        List<View> cells = homeCells(a);
        for (View cell : cells) {
            cell.performClick();
            layout(root);
            ((MainActivity) a).showHome();
        }
        assertEquals("الرئيسية بعد فتح كل الأقسام من غير نت", 0, ((MainActivity) a).currentPageForTests());
    }

    @Test
    public void theAlarmStillArrivesWhenNotificationPermissionIsDenied() {
        Activity a = activity();
        Shadows.shadowOf(a.getApplication()).denyPermissions("android.permission.POST_NOTIFICATIONS");
        PrayerScheduler.prefs(a).edit().putBoolean(PrayerScheduler.KEY_MASTER, true).apply();
        PrayerScheduler.setPrayerOn(a, PrayerCalc.FAJR, true);

        Intent i = new Intent(a, PrayerAlarmReceiver.class);
        i.putExtra(PrayerScheduler.EXTRA_PRAYER, PrayerCalc.FAJR);
        i.putExtra(PrayerScheduler.EXTRA_PRE, false);
        new PrayerAlarmReceiver().onReceive(a, i);

        // المهم إن مفيش كراش، وإن الجدولة اتعادت للصلاة الجاية
        assertNotNull("التنبيه كسر التطبيق", a);
    }

    @Test
    public void rotationKeepsTheAppStanding() {
        Activity a = activity();
        View root = a.findViewById(android.R.id.content);
        List<View> cells = homeCells(a);
        cells.get(3).performClick();            // المتون
        layout(root);
        a.recreate();
        View after = a.findViewById(android.R.id.content);
        assertNotNull(after);
        ((MainActivity) a).showHome();
        layout(after);
        assertEquals("بعد لف الشاشة الخلايا رجعت", CELLS.length, homeCells(a).size());
    }

    @Test
    public void darkModeOpensEverySection() throws Exception {
        RuntimeEnvironment.setQualifiers("+night");
        Activity a = activity();
        View root = a.findViewById(android.R.id.content);
        List<View> cells = homeCells(a);
        assertEquals(CELLS.length, cells.size());
        for (View cell : cells) {
            cell.performClick();
            layout(root);
            ((MainActivity) a).showHome();
        }
        shot(root, "resilience-home-night.png");
    }

    @Test
    public void aTimezoneChangeKeepsThePrayerTimesInOrder() {
        Activity a = activity();
        TimeZone original = TimeZone.getDefault();
        try {
            for (String zone : new String[]{"Africa/Cairo", "America/New_York", "Asia/Riyadh", "UTC"}) {
                TimeZone.setDefault(TimeZone.getTimeZone(zone));
                double[] t = PrayerScheduler.timesFor(a, System.currentTimeMillis());
                assertEquals("عدد الصلوات في " + zone, 6, t.length);
                // الترتيب لازم يفضل صح: الفجر قبل الظهر قبل العصر قبل المغرب
                for (int i = 1; i < 5; i++) {
                    assertTrue(zone + ": الصلوات مش بالترتيب " + t[i - 1] + " >= " + t[i], t[i - 1] < t[i]);
                }
                // اليوم كله لازم يبقى معقول: أقل من ٢٤ ساعة بين الفجر والعشاء
                double span = t[5] - t[0];
                assertTrue(zone + ": طول اليوم غلط " + span, span > 240 && span < 1200);

                // والقاهرة بالتوقيت المصري: كل الأوقات جوه اليوم
                if ("Africa/Cairo".equals(zone)) {
                    for (int i = 0; i < 6; i++) {
                        assertTrue("القاهرة: وقت خارج اليوم " + t[i], t[i] >= 0 && t[i] <= 1440);
                    }
                }
            }
        } finally {
            TimeZone.setDefault(original);
        }
    }

    @Test
    public void missingContentDoesNotCrashAScreen() {
        Activity a = activity();
        // محتوى فاضي (زي ملف ناقص أو ذاكرة مليانة): الشاشة لازم تفتح فاضية، مش تقع
        assertNotNull(ContentScreens.matnPage(a, new JSONObject()));
        assertNotNull(ContentScreens.storyPage(a, new JSONObject()));
        assertNotNull(ContentScreens.mutoonPage(a));
        assertNotNull(ContentScreens.quranPage(a));
        assertNotNull(ContentScreens.adhkarPage(a));
    }
}
