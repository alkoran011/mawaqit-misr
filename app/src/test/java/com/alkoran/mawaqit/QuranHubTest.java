package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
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
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * فهرس القرآن: أول شاشة في تاب القرآن، أقسامه، أدعية القرآن بمراجعها،
 * وزرار «تكمل من صفحة …» اللي بيفضل محفوظ بعد قفل التطبيق.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class QuranHubTest {

    private static final int W = 1080, H = 1920;

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private static List<TextView> texts(View v) {
        List<TextView> out = new ArrayList<>();
        collect(v, out);
        return out;
    }

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static boolean has(View v, String needle) {
        for (TextView t : texts(v)) {
            CharSequence cs = t.getText();
            if (cs != null && cs.toString().contains(needle)) return true;
        }
        return false;
    }

    @Test
    public void theHubIsTheFirstScreenOfTheQuranTabAndCarriesItsSections() {
        MainActivity a = activity();
        a.showPageForTests(4);
        View hub = a.visiblePageForTests();

        assertTrue("عنوان القرآن مش موجود", has(hub, "القرآن"));
        assertTrue("عرض السورة مش موجود", has(hub, "عرض السورة"));
        assertTrue("عرض الجزء مش موجود", has(hub, "عرض الجزء"));
        assertTrue("أدعية من القرآن مش موجودة", has(hub, "أدعية من القرآن"));
        assertTrue("آية من القرآن مش موجودة", has(hub, "آية من القرآن"));
        assertTrue("التسبيح مش موجود", has(hub, "التسبيح"));

        // العدد المكتوب على الكارت لازم يطابق اللي في الملف فعلًا
        int real = QuranDuasScreen.items(a).length();
        assertTrue("عدد الأدعية على الكارت مش مطابق للملف (" + real + ")",
                has(hub, Mushaf.arabic(real) + " دعاءً"));

        // مفيش صفحة محفوظة في الأول: مفيش زرار «تكمل من صفحة»
        assertNull("زرار التكملة ظهر من غير صفحة محفوظة", find(hub, "تكمل من صفحة"));
    }

    @Test
    public void everyQuranDuaShowsItsSurahAndAyah() {
        MainActivity a = activity();
        JSONArray list = QuranDuasScreen.items(a);
        assertTrue("قسم أدعية القرآن فاضي", list.length() > 0);
        for (int i = 0; i < list.length(); i++) {
            JSONObject d = list.optJSONObject(i);
            assertNotNull(d);
            String text = d.optString("text", "");
            String ref = d.optString("reference", "");
            assertTrue("دعاء رقم " + (i + 1) + " نصه فاضي", text.trim().length() > 20);
            assertTrue("دعاء رقم " + (i + 1) + " مرجعه مش فيه سورة: " + ref,
                    ref.contains("سورة"));
            // المراجع بعضها بأرقام عربية وبعضها لاتينية (زي «سورة آل عمران، 190 – 200»)،
            // والعرض بيحوّلها عربي؛ المهم إن فيه رقم آية بأي شكل. (?s) عشان المرجع فيه سطر تخريج
            // في سطر جديد، و«.» مش بيغطي السطر الجديد من غيرها.
            boolean hasNumber = ref.matches("(?s).*[٠-٩0-9].*");
            assertTrue("دعاء رقم " + (i + 1) + " مرجعه مش فيه رقم آية: " + ref, hasNumber);
        }
    }

    @Test
    public void theResumeButtonOpensTheSavedPageAndSurvivesAClosedApp() throws Exception {
        Context c = ctx();
        QuranReader.setLastPage(c, 42);

        MainActivity a = activity();
        a.showPageForTests(4);
        View hub = a.visiblePageForTests();
        TextView resume = find(hub, "تكمل من صفحة");
        assertNotNull("زرار التكملة مش موجود مع إن فيه صفحة محفوظة", resume);
        assertTrue("الصفحة مش مكتوبة بالعربي: " + resume.getText(),
                resume.getText().toString().contains("٤٢"));

        // الدوس على الكارت بيفتح المصحف على نفس الصفحة
        View card = (View) resume.getParent();
        card.performClick();
        assertEquals("المصحف مفتحش على الصفحة المحفوظة", 42, QuranReader.lastPage(c));

        // «قفل التطبيق»: أكتيفيتي جديد بيقرأ من التخزين، مش من الذاكرة
        MainActivity fresh = activity();
        fresh.showPageForTests(4);
        TextView again = find(fresh.visiblePageForTests(), "تكمل من صفحة");
        assertNotNull("الصفحة المحفوظة ضاعت بعد إعادة الفتح", again);
        assertTrue("الصفحة المحفوظة اتغيرت: " + again.getText(),
                again.getText().toString().contains("٤٢"));
    }

    @Test
    public void hubScreenshots() throws Exception {
        Context c = ctx();
        QuranReader.setLastPage(c, 42);
        MainActivity a = activity();
        a.showPageForTests(4);
        tall(a.visiblePageForTests(), "quran-hub-full.png");
        shot(a, "quran-hub-with-resume.png");
    }

    private static TextView find(View v, String needle) {
        for (TextView t : texts(v)) {
            CharSequence cs = t.getText();
            if (cs != null && cs.toString().contains(needle)) return t;
        }
        return null;
    }

    /** صورة بكامل طول المحتوى، عشان كل الأقسام تبان مش نصفها. */
    private void tall(View v, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(v.getMeasuredHeight(), H);
        v.layout(0, 0, W, h);
        Bitmap bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        v.draw(canvas);
        write(bmp, name);
    }

    private void shot(MainActivity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, W, H);
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(Ui.BG);
        decor.draw(canvas);
        write(bmp, name);
    }

    private void write(Bitmap bmp, String name) throws Exception {
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue("الصورة فاضية: " + name, new File(dir, name).length() > 5000);
    }
}
