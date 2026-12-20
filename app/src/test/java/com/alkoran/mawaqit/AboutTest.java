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
 * «من نحن» و«أدعية للمتوفى»: الكلام اللي ظاهر على الشاشة، والباب اللي بيوصله.
 * الصور دي مرسومة من الواجهة الحقيقية بكود التطبيق، مش من جهاز.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AboutTest {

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

    /** صورة طويلة: بتصوّر شاشة «من نحن» كلها لحد آخرها، مش أول شاشة بس. */
    private void shotTall(View v, String name, int h) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, h);
        Bitmap bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private List<TextView> allTextViews(View v) {
        List<TextView> views = new ArrayList<>();
        collect(v, views);
        return views;
    }

    private List<String> texts(View v) {
        List<TextView> views = new ArrayList<>();
        collect(v, views);
        List<String> s = new ArrayList<>();
        for (TextView t : views) s.add(String.valueOf(t.getText()));
        return s;
    }

    @Test
    public void aboutScreenShowsHisWordsAndNothingElse() throws Exception {
        Activity a = activity();
        View about = layout(AboutScreen.create(a));
        List<String> all = texts(about);

        assertTrue("عنوان الشاشة مش موجود", all.contains("من نحن"));
        assertTrue("جملة المجانية مش موجودة", all.contains(AboutScreen.T_FREE));
        assertTrue("جملة الصدقة الجارية مش موجودة", all.contains(AboutScreen.T_SADAQAH));
        assertTrue("جملة المصادر مش موجودة", all.contains(AboutScreen.T_SOURCES));

        String joined = String.join(" ", all);
        for (String banned : new String[]{"ذكاء اصطناعي", "الذكاء الاصطناعي", "AI", "هيئة إفتاء", "فريق علماء"}) {
            assertFalse("الشاشة فيها كلام ممنوع: " + banned, joined.contains(banned));
        }
        // اللينك موجود: زرار واضح بيفتح المتصفح بره التطبيق
        assertFalse(AboutScreen.PAGE_URL.isEmpty());
        assertTrue("الاسم الكامل مش في السطر", joined.contains("حسناء عزت سعد عبدالعزيز عوض"));
        assertTrue("زرار الصفحة مش ظاهر", joined.contains("زيارة صفحتها"));
        TextView open = null;
        for (TextView t : allTextViews(about)) {
            if ("زيارة صفحتها".contentEquals(t.getText())) open = t;
        }
        assertNotNull("مفيش زرار للصفحة", open);
        open.performClick();
        android.content.Intent sent = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("الزرار مفتحش حاجة", sent);
        assertEquals(android.content.Intent.ACTION_VIEW, sent.getAction());
        assertEquals("https://www.facebook.com/share/1F1VZhpEzM/",
                String.valueOf(sent.getData()));

        // الاتجاه: «رجوع» على اليمين والعنوان على شماله
        TextView back = null, title = null;
        for (TextView t : allTextViews(about)) {
            if ("رجوع".contentEquals(t.getText())) back = t;
            if ("من نحن".contentEquals(t.getText())) title = t;
        }
        assertNotNull(back);
        assertNotNull(title);
        int[] backPos = new int[2], titlePos = new int[2];
        back.getLocationInWindow(backPos);
        title.getLocationInWindow(titlePos);
        if (backPos[0] == 0 && titlePos[0] == 0) {
            // نفس الصف: نقارن الإحداثيات داخل الأب
            backPos[0] = back.getLeft();
            titlePos[0] = title.getLeft();
        }
        assertTrue("زر الرجوع لازم يبقى على اليمين في واجهة عربية",
                backPos[0] > titlePos[0]);

        shot(about, "about-screen.png");

        // بلوك المشاركة تحت الطية: صورة طويلة تشمل اللينك والزرار، واختبار إنهم موجودين
        shotTall(about, "about-share.png", 3200);
        List<TextView> shareTexts = new ArrayList<>();
        collect(about, shareTexts);
        boolean hasLink = false, hasShare = false;
        for (TextView t : shareTexts) {
            String txt = t.getText() == null ? "" : t.getText().toString();
            if (txt.contains(AboutScreen.DOWNLOAD_URL)) hasLink = true;
            if ("مشاركة لينك التحميل".contentEquals(txt)) hasShare = true;
        }
        assertTrue("لينك التحميل مش في شاشة «من نحن»", hasLink);
        assertTrue("زرار المشاركة مش في شاشة «من نحن»", hasShare);
    }

    @Test
    public void theDeceasedDuasHaveSourcesAndNoSectionIsEmpty() throws Exception {
        Activity a = activity();

        // قسم أدعية للمتوفى بقى في ملف الأدعية، وكل دعوة فيها بإسناد فيه رقم
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        JSONObject deceased = null;
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            if (c != null && "dua_deceased".equals(c.optString("id"))) deceased = c;
        }
        assertNotNull("مفيش قسم أدعية للمتوفى", deceased);
        JSONArray items = ContentUi.array(deceased, "items");
        assertTrue("القسم أقل من أربع أدعية", items.length() >= 4);
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            assertTrue("دعاء بلا إسناد رقمي: " + it.optString("text"),
                    it.optString("source").matches(".*[0-9\u0660-\u0669].*"));
        }

        // ومفيش قسم أذكار ظاهر فاضي بعد التدقيق
        JSONArray sections = ContentUi.array(ContentUi.adhkar(a), "sections");
        JSONObject deceasedAdhkar = null;
        for (int i = 0; i < sections.length(); i++) {
            JSONObject s = sections.optJSONObject(i);
            if (s != null && "dua_deceased".equals(s.optString("id"))) deceasedAdhkar = s;
            if (s == null || s.optBoolean("hidden", false)) continue;
            assertTrue("قسم فاضي: " + s.optString("title"),
                    ContentUi.array(s, "items").length() > 0);
        }

        // قسم أدعية المتوفى في الأذكار لسه في الملف، مخفي، وفاضي (طلب محمد)
        assertNotNull("قسم أدعية المتوفى في الأذكار اتشال من الملف", deceasedAdhkar);
        assertTrue("قسم أدعية المتوفى مش مخفي", deceasedAdhkar.optBoolean("hidden", false));
        assertEquals("قسم أدعية المتوفى المخفي فيه نصوص",
                0, ContentUi.array(deceasedAdhkar, "items").length());
        JSONArray visible = ContentUi.visibleSections(ContentUi.adhkar(a));
        for (int i = 0; i < visible.length(); i++) {
            assertTrue("القسم المخفي ظاهر في الشاشة",
                    !"dua_deceased".equals(visible.optJSONObject(i).optString("id")));
        }
    }

    private static boolean latinDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }

    /** رقم النسخة والبناء لازم يبانوا في «من نحن» عشان أي حد يعرف اللي متركب عنده. */
    @Test
    public void theAboutScreenShowsWhichBuildIsInstalled() {
        Activity a = activity();
        View v = AboutScreen.create(a);
        String found = null;
        for (TextView t : allTextViews(v)) {
            String s = t.getText() == null ? "" : t.getText().toString();
            if (s.contains("الإصدار") && s.contains("(")) found = s;
        }
        assertNotNull("رقم النسخة والبناء مش ظاهرين في «من نحن»", found);
        assertTrue("رقم البناء لازم يكون بأرقام عربية: " + found, !latinDigits(found));
    }
}
