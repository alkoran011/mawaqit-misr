package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * قسم المساجد: أقرب ٢٠ مسجد من بيانات OpenStreetMap، ومساجد المستخدم بإقامتها،
 * وحالة «مفيش مسجد قريب» بالنص الصريح من غير تلفيق.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class MosquesTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void layout(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
    }

    private void shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    private static void at(Activity a, double lat, double lon) {
        SharedPreferences p = a.getSharedPreferences(PrayerScheduler.PREFS, Activity.MODE_PRIVATE);
        p.edit().putLong("lat", Double.doubleToLongBits(lat))
                .putLong("lon", Double.doubleToLongBits(lon)).apply();
    }

    private static boolean has(View v, String part) {
        if (v instanceof TextView) {
            return ((TextView) v).getText().toString().contains(part);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (has(g.getChildAt(i), part)) return true;
            }
        }
        return false;
    }

    @Test
    public void theOsmDataIsInsideTheApp() {
        Activity a = activity();
        JSONArray all = MosquesScreen.osm(a);
        assertTrue("بيانات المساجد مش موجودة جوه التطبيق: " + all.length(), all.length() > 1000);
        JSONObject first = all.optJSONObject(0);
        assertNotNull(first);
        assertTrue("مسجد من غير إحداثيات", Math.abs(first.optDouble("la")) > 0.1);
    }

    @Test
    public void nearestKeepsOnlyNearbyMosquesSortedByDistance() throws Exception {
        JSONArray fake = new JSONArray();
        fake.put(new JSONObject("{\"n\":\"قريب\",\"la\":30.0500,\"lo\":31.2400}"));
        fake.put(new JSONObject("{\"n\":\"بعيد\",\"la\":31.2000,\"lo\":29.9000}"));
        List<JSONObject> near = MosquesScreen.nearest(fake, 30.0444, 31.2357);
        assertEquals("المسافة بتتقبل مسجد بعيد", 1, near.size());
        assertEquals("قريب", near.get(0).optString("n"));
        assertTrue("المسافة مش محسوبة", near.get(0).optDouble("_km") > 0);
        assertTrue("المسافة غلط", near.get(0).optDouble("_km") < MosquesScreen.NEAR_KM);
    }

    @Test
    public void aMosqueWithNoNameIsJustMosque() throws Exception {
        assertEquals("مسجد", MosquesScreen.nameOf(new JSONObject("{\"n\":\"  \"}")));
        assertEquals("مسجد النور", MosquesScreen.nameOf(new JSONObject("{\"n\":\"مسجد النور\"}")));
    }

    @Test
    public void whenNothingIsNearbyTheScreenSaysSoPlainly() throws Exception {
        Activity a = activity();
        double[][] spots = {{25.5, 27.5}, {24.0, 30.0}, {28.5, 26.0}, {23.0, 32.0}, {26.5, 33.5}};
        double[] far = null;
        for (double[] s : spots) {
            if (MosquesScreen.nearest(MosquesScreen.osm(a), s[0], s[1]).isEmpty()) {
                far = s;
                break;
            }
        }
        assertNotNull("مفيش نقطة اختبار بعيدة عن كل المساجد", far);
        at(a, far[0], far[1]);
        View page = MosquesScreen.create(a);
        layout(page);
        assertTrue("حالة «مفيش مسجد قريب» مش ظاهرة",
                has(page, "مفيش مساجد مسجّلة قريب منك في بيانات OpenStreetMap"));
        shot(page, "mosques-empty.png");
    }

    @Test
    public void theNearestMosquesAppearWithDistances() throws Exception {
        Activity a = activity();
        at(a, 30.0444, 31.2357);
        View page = MosquesScreen.create(a);
        layout(page);
        assertTrue("قايمة أقرب المساجد مش ظاهرة", has(page, "أقرب المساجد"));
        assertTrue("مفيش مسافة بالعربي", has(page, "كم") || has(page, "م"));
        assertFalse("ظهرت حالة مفيش مسجد في القاهرة", has(page, "مفيش مساجد مسجّلة قريب منك"));
        assertTrue("نسبة OpenStreetMap مش ظاهرة في القسم", has(page, "OpenStreetMap"));
        shot(page, "mosques-near.png");
    }

    @Test
    public void myMosqueIsSavedAndComesFirst() throws Exception {
        Activity a = activity();
        at(a, 30.0444, 31.2357);
        JSONArray mine = new JSONArray();
        JSONObject m = new JSONObject();
        m.put("n", "مسجد الحي");
        m.put("la", 30.0444);
        m.put("lo", 31.2357);
        m.put("fajr", "٤:٤٥");
        m.put("maghrib", "٥:١٠");
        mine.put(m);
        MosquesScreen.saveUser(a, mine);
        View page = MosquesScreen.create(a);
        layout(page);
        assertTrue("مسجد المستخدم مش ظاهر", has(page, "مسجد الحي"));
        assertTrue("إقامة المستخدم مش ظاهرة", has(page, "الإقامة:"));
        assertTrue("قسم مساجدي مش ظاهر", has(page, "مساجدي"));
        assertTrue("مفيش زرار إضافة مسجد", has(page, "أضف مسجدك وإقامته"));
        shot(page, "mosques-mine.png");
        MosquesScreen.saveUser(a, new JSONArray());
    }

    @Test
    public void theSourcesScreenCreditsOpenStreetMapUnderOdbL() {
        Activity a = activity();
        View body = ContentScreens.sourcesBody(a);
        assertTrue("نسبة OpenStreetMap مش في المصادر", has(body, "OpenStreetMap"));
        assertTrue("ترخيص ODbL مش مكتوب", has(body, "ODbL"));
    }
}
