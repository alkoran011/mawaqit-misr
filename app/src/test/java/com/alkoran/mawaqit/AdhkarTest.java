package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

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

/**
 * الأذكار: كل قسم بعدده، وكل ذكر بنصه ومرجعه منقولين من حصن المسلم،
 * وصورة الشاشة اللي المستخدم بيشوفها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AdhkarTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private View layout(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        return v;
    }

    private void shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    @Test
    public void everyDhikrHasItsTextAndSource() {
        Activity a = activity();
        JSONArray sections = ContentUi.array(ContentUi.adhkar(a), "sections");
        assertTrue("عدد الأقسام " + sections.length(), sections.length() >= 25);

        int total = 0;
        java.util.Set<String> ids = new java.util.HashSet<>();
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            assertTrue(sec != null);
            String id = sec.optString("id");
            assertTrue("قسم من غير معرّف", id.length() > 0);
            assertTrue("معرّف مكرر " + id, ids.add(id));
            assertTrue("قسم من غير عنوان", sec.optString("title").length() > 0);

            // الأقسام المستخفية (أدعية للمتوفى) بتفضل في الملف فاضية لحد ما دفعتُها تخلص
            if (sec.optBoolean("hidden", false)) {
                assertEquals(id + " مخفي وفيه نصوص", 0, ContentUi.array(sec, "items").length());
                continue;
            }

            JSONArray items = ContentUi.array(sec, "items");
            assertTrue(id + " فاضي", items.length() > 0);
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                assertTrue(it != null);
                assertTrue(id + " ذكر من غير نص", it.optString("text").trim().length() > 0);
                // مفيش ذكر من غير مرجع مكتوب: النص كله منقول من المصدر
                assertTrue(id + " ذكر من غير مرجع", it.optString("reference").trim().length() > 0);
                // العدد لازم يكون موجود؛ أدعية المتوفى هي الوحيدة اللي بتتقرا مرة واحدة من غير عدد
                if (it.has("count")) {
                    assertTrue(id + " عدد غلط", it.optInt("count", 0) >= 1);
                } else {
                    assertTrue(id + " ذكر من غير عدد", "dua_deceased".equals(id));
                }
                total++;
            }
        }
        assertTrue("إجمالي الأذكار " + total, total >= 250);
    }

    @Test
    public void adhkarPagesRender() throws Exception {
        Activity a = activity();
        shot(layout(ContentScreens.adhkarPage(a)), "adhkar-categories.png");

        JSONArray sections = ContentUi.array(ContentUi.adhkar(a), "sections");
        JSONObject salah = null;
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            if (sec != null && "salah".equals(sec.optString("id"))) salah = sec;
        }
        assertTrue("قسم أذكار الصلاة مش موجود", salah != null);
        assertEquals("أذكار الصلاة", salah.optString("title"));
        shot(layout(ContentScreens.sectionView(a, salah)), "adhkar-salah.png");
    }
}
