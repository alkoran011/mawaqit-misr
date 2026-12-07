package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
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
