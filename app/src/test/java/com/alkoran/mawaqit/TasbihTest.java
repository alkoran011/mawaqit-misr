package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/** المسبحة: ستة أنواع، كل نوع نصه ومرجعه من المصدر، وكل نوع عدّاده لوحده. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TasbihTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void shot(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    @Test
    public void sixKindsEachWithItsOwnTextAndReference() {
        Activity a = activity();
        List<TasbihScreen.Kind> kinds = TasbihScreen.kinds(a);
        assertEquals("عدد الأنواع", 6, kinds.size());
        for (TasbihScreen.Kind k : kinds) {
            assertTrue("نص فاضي: " + k.label, k.text.trim().length() > 5);
            assertTrue("مرجع فاضي: " + k.label, k.reference.trim().length() > 5);
        }
    }

    @Test
    public void everyKindKeepsItsOwnCount() throws Exception {
        Activity a = activity();
        for (String id : new String[]{"tasbih", "hamd", "takbir", "tahlil", "istighfar", "salah"}) {
            PrayerScheduler.prefs(a).edit().putInt("tasbih_count_" + id, 0).apply();
        }
        View page = TasbihScreen.create(a);
        TextView sabbeh = findButton(page, "سبّح");
        assertTrue("زرار التسبيح مش موجود", sabbeh != null);
        sabbeh.performClick();
        sabbeh.performClick();
        sabbeh.performClick();
        assertEquals(3, PrayerScheduler.prefs(a).getInt("tasbih_count_tasbih", 0));
        assertEquals("النوع التاني مايتأثرش", 0,
                PrayerScheduler.prefs(a).getInt("tasbih_count_hamd", 0));
        shot(page, "tasbih.png");
    }

    @Test
    public void switchingKindShowsItsOwnCountAndTheTargetAndVibrationAreSaved() throws Exception {
        Activity a = activity();
        for (String id : new String[]{"tasbih", "hamd", "takbir", "tahlil", "istighfar", "salah"}) {
            PrayerScheduler.prefs(a).edit().putInt("tasbih_count_" + id, 0).apply();
        }
        PrayerScheduler.prefs(a).edit().putInt("tasbih_count_salah", 7)
                .putInt("tasbih_target", 33).putBoolean("tasbih_vibrate", true).apply();
        View page = TasbihScreen.create(a);

        TextView salahChip = findButton(page, "صلاة على النبي");
        assertNotNull("نوع الصلاة على النبي مش موجود", salahChip);
        salahChip.performClick();
        assertNotNull("عدّاد النوع اللي اخترناه مش ظاهر", findButton(page, "٧"));
        assertEquals("النوع المختار مااتحفظش", "salah",
                PrayerScheduler.prefs(a).getString("tasbih_kind", ""));

        TextView t99 = findButton(page, "٩٩");
        assertNotNull("هدف ٩٩ مش موجود", t99);
        t99.performClick();
        assertEquals("الهدف مااتحفظش", 99, PrayerScheduler.prefs(a).getInt("tasbih_target", 0));
        assertEquals("علامة الهدف المختار", "on", t99.getTag());
        assertEquals("علامة هدف تاني", "off", findButton(page, "٣٣").getTag());

        TextView sabbeh = findButton(page, "سبّح");
        assertNotNull("زرار التسبيح مش موجود", sabbeh);
        sabbeh.performLongClick();
        assertEquals("التصفير مااشتغلش", 0,
                PrayerScheduler.prefs(a).getInt("tasbih_count_salah", 0));

        android.widget.Switch vib = find(page, android.widget.Switch.class);
        assertNotNull("مفتاح الاهتزاز مش موجود", vib);
        assertTrue("الاهتزاز المفروض مفتوح", vib.isChecked());
        vib.setChecked(false);
        assertFalse("الاهتزاز مااتقفلش",
                PrayerScheduler.prefs(a).getBoolean("tasbih_vibrate", true));

        List<TextView> all = new ArrayList<>();
        collect(page, all);
        for (TextView t : all) {
            String text = t.getText() == null ? "" : t.getText().toString();
            assertFalse("أرقام إنجليزية في نص عربي: " + text, hasLatinDigit(text));
        }
        shot(page, "tasbih-types.png");
    }

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static boolean hasLatinDigit(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }

    private static <T extends View> T find(View v, Class<T> type) {
        if (type.isInstance(v)) return type.cast(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                T found = find(g.getChildAt(i), type);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findButton(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findButton(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
