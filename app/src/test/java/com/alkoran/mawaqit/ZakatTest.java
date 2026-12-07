package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The zakat arithmetic, and the screen that shows it, driven the way a finger drives it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ZakatTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    @Test
    public void goldValueUsesTheKarat() {
        assertEquals(131250.0, Zakat.goldValue(50, 21, 3000), 0.01);
        assertEquals(150000.0, Zakat.goldValue(50, 24, 3000), 0.01);
        assertEquals(112500.0, Zakat.goldValue(50, 18, 3000), 0.01);
        assertEquals(0.0, Zakat.goldValue(0, 21, 3000), 0.01);
    }

    @Test
    public void workedExampleMatchesThePaper() {
        // نقد 100,000 + ذهب 50 جم عيار 21 بسعر 3,000 + أسهم 20,000 + بضاعة 10,000 + مستحقات 5,000
        double gold = Zakat.goldValue(50, 21, 3000);                 // 131,250
        double total = Zakat.total(100000, gold, 0, 20000, 10000, 5000);   // 266,250
        assertEquals(266250.0, total, 0.01);

        double nisabSilver = Zakat.nisab(false, 3000, 35);           // 595 × 35 = 20,825
        assertEquals(20825.0, nisabSilver, 0.01);
        assertTrue(Zakat.reachedNisab(total, nisabSilver));
        assertEquals(6656.25, Zakat.due(total, nisabSilver, true), 0.01);

        double nisabGold = Zakat.nisab(true, 3000, 35);              // 85 × 3,000 = 255,000
        assertEquals(255000.0, nisabGold, 0.01);
        assertEquals(6656.25, Zakat.due(total, nisabGold, true), 0.01);
    }

    @Test
    public void nothingIsDueBelowTheNisabOrBeforeTheYear() {
        assertEquals(0.0, Zakat.due(10000, 20825, true), 0.01);
        assertEquals(0.0, Zakat.due(266250, 20825, false), 0.01);
        assertEquals(0.0, Zakat.due(266250, 0, true), 0.01);
        assertEquals(250.0, Zakat.due(10000, 5000, true), 0.01);
    }

    @Test
    public void theScreenComputesAndKeepsTheResult() throws Exception {
        Context c = ctx();
        SharedPreferences prefs = PrayerScheduler.prefs(c);
        prefs.edit()
                .putString("zk_cash", "100000")
                .putString("zk_gold_g", "50")
                .putString("zk_silver_g", "0")
                .putString("zk_stocks", "20000")
                .putString("zk_goods", "10000")
                .putString("zk_recv", "5000")
                .putString("zk_price_gold", "3000")
                .putString("zk_price_silver", "35")
                .putInt("zk_karat", 21)
                .putBoolean("zk_nisab_gold", false)
                .putBoolean("zk_hawl", true)
                .remove("zk_last_due")
                .apply();

        Activity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        View screen = ZakatScreen.create(activity);
        screen.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, W, H);

        TextView calc = find(screen, "احسب");
        assertNotNull("زر الحساب مش موجود", calc);
        calc.performClick();

        TextView title = find(screen, Ui.arabicDigits("الزكاة المستحقة: 6,656.25"));
        assertNotNull("النتيجة غلط أو مش ظاهرة", title);

        assertEquals("6,656.25", prefs.getString("zk_last_due", ""));
        assertEquals("266,250", prefs.getString("zk_last_total", ""));

        // bring the result card into view before the picture, the way a reader would scroll
        android.widget.ScrollView sv = findScroll(screen);
        assertNotNull("مفيش تمرير في الشاشة", sv);
        sv.scrollTo(0, 100000);
        screen.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, W, H);

        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        screen.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "zakat-result.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, "zakat-result.png").length() > 5000);
    }

    private android.widget.ScrollView findScroll(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView found = findScroll(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private TextView find(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(text)) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = find(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
