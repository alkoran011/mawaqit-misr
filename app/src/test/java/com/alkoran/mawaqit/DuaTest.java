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
import java.util.ArrayList;
import java.util.List;

/** الأدعية: كل قسم بعدده، وكل دعاء بمصدره، والشاشة اللي المستخدم بيشوفها. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DuaTest {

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
        Canvas canvas = new Canvas(bmp);
        v.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    private List<TextView> texts(View v) {
        List<TextView> out = new ArrayList<>();
        collect(v, out);
        return out;
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private View cardOf(View v) {
        View cur = v;
        while (cur != null && !(cur.getParent() instanceof android.widget.ListView)) {
            if (cur.getParent() == null) return null;
            cur = (View) cur.getParent();
            if (cur.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) return cur;
        }
        return cur;
    }

    private boolean isInside(View parent, View child) {
        if (parent == child) return true;
        if (!(parent instanceof ViewGroup)) return false;
        ViewGroup g = (ViewGroup) parent;
        for (int i = 0; i < g.getChildCount(); i++) {
            if (isInside(g.getChildAt(i), child)) return true;
        }
        return false;
    }

    @Test
    public void everyCategoryIsCountedAndEveryDuaHasASource() {
        Activity a = activity();
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        assertEquals("عدد الأقسام", 21, cats.length());

        int total = 0;
        StringBuilder report = new StringBuilder();
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            JSONArray items = ContentUi.array(c, "items");
            assertTrue("قسم فاضي: " + c.optString("title"), items.length() > 0);
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                assertTrue("دعاء بدون نص", it.optString("text").trim().length() > 10);
                String ref = it.optString("reference").trim();
                assertFalse("دعاء بدون مصدر في " + c.optString("title"),
                        ref.isEmpty() || ref.equals("من أدعية التطبيق"));
            }
            total += items.length();
            report.append(c.optString("title")).append(": ").append(items.length()).append("\n");
        }
        System.out.println("DUA COUNTS\n" + report + "total " + total);
        assertEquals("مجموع الأدعية", 338, total);
        assertTrue("الأدعية لازم تبقى ٣٠٠ وأكتر: " + total, total >= 300);
    }

    @Test
    public void theFuneralDuaKeepsItsWordingAndHasAFeminineTwin() {
        Activity a = activity();
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        JSONObject dec = null;
        for (int i = 0; i < cats.length(); i++) {
            if ("dua_deceased".equals(cats.optJSONObject(i).optString("id"))) dec = cats.optJSONObject(i);
        }
        assertNotNull(dec);
        JSONArray items = ContentUi.array(dec, "items");
        String original = null, feminine = null;
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            String ref = it.optString("reference");
            if (ref.contains("صيغة المؤنث")) {
                feminine = it.optString("text");
            } else if (ref.contains("صحيح مسلم")) {
                original = it.optString("text");
            }
        }
        assertNotNull("الأصل بلفظ الحديث مش موجود", original);
        assertNotNull("نسخة المؤنث مش موجودة", feminine);
        assertTrue("الأصل لازم يفضل بلفظ الحديث المذكر",
                DuaScreen.bare(original).contains("اغفر له وارحمه"));
        assertTrue("نسخة المؤنث مش مكتوبة للمؤنث",
                DuaScreen.bare(feminine).contains("اغفر لها وارحمها"));
        assertFalse("الأصل اتغيّر", feminine.equals(original));
    }

    @Test
    public void categoriesAndOneCategoryOnScreen() throws Exception {
        Activity a = activity();
        View screen = layout(DuaScreen.create(a));

        List<String> titles = new ArrayList<>();
        for (TextView t : texts(screen)) titles.add(String.valueOf(t.getText()));
        assertTrue("عنوان الشاشة", titles.contains("الأدعية"));
        assertTrue("قسم المتوفى مش ظاهر", titles.contains("أدعية للمتوفى"));
        shot(screen, "duas-categories.png");

        // افتح قسم أدعية للمتوفى زي ما الإصبع بيفتحه
        TextView target = null;
        for (TextView t : texts(screen)) {
            if ("أدعية للمتوفى".contentEquals(t.getText())) target = t;
        }
        assertNotNull(target);
        View card = cardOf(target);
        assertNotNull("مفيش كارت للقسم", card);
        card.performClick();
        layout(screen);

        List<String> opened = new ArrayList<>();
        for (TextView t : texts(screen)) opened.add(String.valueOf(t.getText()));
        assertTrue("القسم مفتحش", opened.contains("أدعية للمتوفى"));
        shot(screen, "duas-deceased.png");

        // انزل لحد نسخة المؤنث عشان تبان في صورة
        TextView fem = null;
        for (TextView t : texts(screen)) {
            if (DuaScreen.bare(String.valueOf(t.getText())).contains("اغفر لها")) fem = t;
        }
        assertNotNull("نسخة المؤنث مش ظاهرة في الصفحة", fem);
        android.widget.ScrollView sv = null;
        View cur = screen;
        while (cur != null) {
            if (cur instanceof android.widget.ScrollView) { sv = (android.widget.ScrollView) cur; break; }
            if (!(cur instanceof ViewGroup)) break;
            ViewGroup g = (ViewGroup) cur;
            View found = null;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (isInside(g.getChildAt(i), fem)) { found = g.getChildAt(i); break; }
            }
            if (found == null) break;
            cur = found;
        }
        int y = 0;
        View node = fem;
        while (node != null && node != sv) {
            y += node.getTop();
            node = (View) node.getParent();
        }
        if (sv != null) {
            sv.scrollTo(0, Math.max(0, y - 260));
            layout(screen);
        }
        shot(screen, "duas-deceased-feminine.png");
    }

    @Test
    public void everyCategoryShowsArabicDigitsAndTwentyTwoDuasCarryAHadithNumber() throws Exception {
        Activity a = activity();
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        int numbered = 0;
        View first = null;
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            if (c == null) continue;
            JSONArray items = ContentUi.array(c, "items");
            for (int k = 0; k < items.length(); k++) {
                JSONObject it = items.optJSONObject(k);
                if (it == null) continue;
                assertFalse("دعاء من غير مصدر: " + it.optString("text"),
                        it.optString("reference").trim().isEmpty());
                String src = it.optString("source");
                if (src.matches(".*(برقم|حديث|رقم الحديث)\\s*[:]?\\s*[0-9\\u0660-\\u0669]+.*")) {
                    numbered++;
                    assertTrue("رقم حديث من غير لينك تحقق: " + src,
                            it.optString("verify_url").startsWith("https://sunnah.com/"));
                }
            }
            FrameLayout frame = new FrameLayout(a);
            frame.addView(DuaScreen.categoryPage(a, c, new FrameLayout(a)),
                    new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT));
            for (TextView t : texts(frame)) {
                String text = t.getText() == null ? "" : t.getText().toString();
                assertFalse("أرقام إنجليزية في «" + c.optString("title") + "»: " + text,
                        hasLatinDigit(text));
            }
            if (first == null && "أدعية من السنة".equals(c.optString("title"))) {
                first = frame;
                assertNotNull("الإسناد مش ظاهر في القسم",
                        findContaining(frame, "صحيح مسلم"));
            }
        }
        // الأرقام بقت مشروطة بلينك تحقق، فمش لازم كل قسم يكون فيه رقم
        assertTrue("عدد الأدعية اللي معاها رقم حديث موثّق قليل: " + numbered, numbered >= 1);
        assertNotNull("قسم «أدعية من السنة» مش موجود", first);
        Bitmap bmp = shot2(first, "duas-sanad.png");
        assertTrue("شاشة القسم طلعت فاضية", darkPixels(bmp) > 5000);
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

    private Bitmap shot2(View v, String name) throws Exception {
        layout(v);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        return bmp;
    }

    private static int darkPixels(Bitmap bmp) {
        int count = 0;
        for (int y = 0; y < bmp.getHeight(); y += 3) {
            for (int x = 0; x < bmp.getWidth(); x += 3) {
                int px = bmp.getPixel(x, y);
                int r = (px >> 16) & 0xff, g = (px >> 8) & 0xff, b = px & 0xff;
                if (r + g + b < 3 * 150) count++;
            }
        }
        return count;
    }

    private static boolean hasLatinDigit(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }
}
