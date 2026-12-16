package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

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
import java.util.ArrayList;
import java.util.List;

/**
 * أذكار النوم: العنصرين المعتمدين (سورة الكافرون، وصيغة الذكر عند الفراش) لازم يكونوا
 * موجودين مرة واحدة بالظبط، وبنصّهم الحرفي، ويظهروا في الشاشة فعلًا.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AdhkarSleepTest {

    private static final int W = 1080;
    /** نص سورة الكافرون من أصل نص المصحف جوه التطبيق (مش مكتوب هنا). */
    private String kafirun() throws Exception {
        JSONObject quran = new JSONObject(ContentUi.read(
                ApplicationProvider.getApplicationContext(), "content/quran.json"));
        JSONArray surahs = quran.getJSONArray("surahs");
        JSONObject kafirun = surahs.getJSONObject(108);
        JSONArray ayahs = kafirun.getJSONArray("ayahs");
        StringBuilder sb = new StringBuilder(ayahs.getJSONObject(0).getString("text"));
        for (int i = 1; i < 6; i++) sb.append(" * ").append(ayahs.getJSONObject(i).getString("text"));
        return sb.toString();
    }

    private JSONObject sleepSection() throws Exception {
        JSONObject all = new JSONObject(ContentUi.read(
                ApplicationProvider.getApplicationContext(), "content/adhkar.json"));
        JSONArray sections = all.getJSONArray("sections");
        for (int i = 0; i < sections.length(); i++) {
            JSONObject s = sections.getJSONObject(i);
            if ("sleep".equals(s.optString("id"))) return s;
        }
        return null;
    }

    private static void collect(View v, List<String> out) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.length() > 0) out.add(t.toString());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test
    public void kafirunIsInSleepExactlyOnceWithTheMushafText() throws Exception {
        JSONObject sec = sleepSection();
        assertNotNull("مفيش قسم أذكار النوم", sec);
        JSONArray items = sec.getJSONArray("items");
        assertEquals("عدد عناصر أذكار النوم اتغير", 24, items.length());
        int hits = 0;
        for (int i = 0; i < items.length(); i++) {
            if (kafirun().equals(items.getJSONObject(i).optString("text"))) hits++;
        }
        assertEquals("سورة الكافرون لازم تظهر مرة واحدة بس", 1, hits);
    }

    @Test
    public void sleepSectionRendersBothNewItems() throws Exception {
        JSONObject sec = sleepSection();
        JSONArray items = sec.getJSONArray("items");
        // النصوص بتتاخد من البيانات نفسها — مفيش نص مكتوب بالإيد في الاختبار
        String kafirunText = kafirun();
        String wordingText = items.getJSONObject(items.length() - 1).optString("text");
        // المصدر بيتقرا من نفس عنصر البيانات، وبنفس تحويل الأرقام اللي التطبيق بيعمله في Ui.text
        String kafirunRef = null;
        for (int i = 0; i < items.length(); i++) {
            if (kafirunText.equals(items.getJSONObject(i).optString("text"))) {
                kafirunRef = Ui.arabicDigits(items.getJSONObject(i).optString("reference"));
            }
        }
        assertNotNull("مفيش مصدر لعنصر سورة الكافرون في البيانات", kafirunRef);

        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View page = ContentScreens.sectionView(a, sec);
        page.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(page.getMeasuredHeight(), 4000);
        page.layout(0, 0, W, h);

        List<String> texts = new ArrayList<>();
        collect(page, texts);
        boolean kafirun = false, wording = false, source = false;
        for (String t : texts) {
            if (t.equals(kafirunText)) kafirun = true;
            if (t.equals(wordingText)) wording = true;
            if (t.equals(kafirunRef)) source = true;
        }
        assertTrue("نص سورة الكافرون مش ظاهر زي ما هو في الشاشة", kafirun);
        assertTrue("نص الذكر عند الفراش مش ظاهر زي ما هو في الشاشة", wording);
        assertTrue("مصدر سورة الكافرون مش ظاهر زي ما هو في البيانات", source);

        Bitmap bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        page.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        File out = new File(dir, "adhkar-sleep.png");
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        assertTrue("الصورة فاضية", out.length() > 5000);
    }
}
