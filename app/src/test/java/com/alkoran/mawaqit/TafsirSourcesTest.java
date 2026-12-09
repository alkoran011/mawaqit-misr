package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * مصادر التفسير: قسم جديد على الشاشة الرئيسية بأيقونة لكل مصدر، والضغط بيفتح الآية نفسها
 * بره التطبيق، والتفسير بيظهر مع الآية جوه القرآن على طول من غير ما تدوس زرار.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TafsirSourcesTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @org.junit.After
    public void clearTheMark() {
        QuranReader.clearMark(activity());
    }

    private View layout(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        return v;
    }

    /** كل لينك https، وفيه خانة للسورة وخانة للآية، والموقع من المواقع اللي اتأكدنا منها. */
    @Test
    public void everySourceIsHttpsAndPointsAtTheAyahItself() {
        Set<String> ids = new HashSet<>();
        Set<String> hosts = new HashSet<>();
        hosts.add("tafsir.app");
        hosts.add("quran.com");
        assertTrue("عدد المصادر قليل: " + TafsirSources.ALL.length, TafsirSources.ALL.length >= 8);
        for (TafsirSources.Source s : TafsirSources.ALL) {
            assertTrue("معرّف مكرر: " + s.id, ids.add(s.id));
            assertTrue("لينك مش https: " + s.url, s.url.startsWith("https://"));
            assertTrue("اللينك مش للآية نفسها: " + s.url, s.url.contains("%1$d") && s.url.contains("%2$d"));
            assertFalse("اسم فاضي", s.label.trim().isEmpty());
            assertFalse("اسم المصدر فاضي", s.name.trim().isEmpty());
            String host = s.url.replace("https://", "").split("/")[0];
            assertTrue("موقع مش متحقق منه: " + host, hosts.contains(host));
            String at = s.forAyah(2, 255);
            assertTrue("اللينك مفيهوش السورة: " + at, at.contains("/2/") || at.contains("quran.com/2/"));
            assertTrue("اللينك مفيهوش رقم الآية: " + at, at.contains("255"));
        }
    }

    /** القسم ظاهر على الشاشة الرئيسية، وأيقونة لكل مصدر، والضغط بيفتح الآية اللي عليها العلامة. */
    @Test
    public void theHomeScreenShowsAnIconPerSourceAndOpensTheMarkedAyah() throws Exception {
        Activity a = activity();
        QuranReader.setMark(a, "2:255", 42);
        View root = a.findViewById(android.R.id.content);
        layout(root);

        assertNotNull("عنوان قسم المصادر مش موجود", findText(root, "مصادر التفسير"));
        List<View> tiles = new ArrayList<>();
        collectByDescription(root, "مصدر التفسير: ", tiles);
        assertEquals("عدد أيقونات المصادر", TafsirSources.ALL.length, tiles.size());

        // ننزل لحد القسم عشان يبان في الصورة
        ScrollView sv = findScroll(root);
        assertNotNull(sv);
        int y = 0;
        View node = findText(root, "مصادر التفسير");
        while (node != null && node != sv) {
            y += node.getTop();
            node = (View) node.getParent();
        }
        sv.scrollTo(0, Math.max(0, y - 120));
        layout(root);
        shot(root, "home-tafsir-sources.png");

        tiles.get(0).performClick();
        Intent sent = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("الأيقونة مفتحتش أي حاجة", sent);
        assertEquals("مش فتح في المتصفح", Intent.ACTION_VIEW, sent.getAction());
        assertEquals("لينك المصدر غلط", TafsirSources.ALL[0].forAyah(2, 255),
                String.valueOf(sent.getData()));
    }

    /** شيت الآية بيوري التفسير على طول مع الاستماع، والمصدر مكتوب تحته. */
    @Test
    public void theAyahSheetShowsTheTafsirNextToTheListeningButtons() throws Exception {
        Activity a = activity();
        String tafsir = Tafsir.muyassar(a, "1:1");
        assertFalse("التفسير الميسر مش مقروء", tafsir.trim().isEmpty());

        MushafScreen.openAyahForTests(a, "1:1", 1, () -> { });
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("شيت الآية مش ظاهر", dialog);
        View sheet = dialog.getWindow().getDecorView();

        String head = tafsir.substring(0, Math.min(25, tafsir.length()));
        assertNotNull("التفسير مش ظاهر مع الآية", findText(sheet, head));
        assertNotNull("اسم المصدر مش مكتوب", findText(sheet, "مجمع الملك فهد"));
        assertNotNull("زرار الاستماع مش موجود", findText(sheet, "تشغيل"));

        sheet.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        sheet.layout(0, 0, W, sheet.getMeasuredHeight());
        shot(sheet, "quran-ayah-tafsir.png");
    }

    // ------------------------------------------------------------------ helpers

    private static void collectByDescription(View v, String prefix, List<View> out) {
        CharSequence d = v.getContentDescription();
        if (d != null && d.toString().startsWith(prefix)) out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectByDescription(g.getChildAt(i), prefix, out);
        }
    }

    private static ScrollView findScroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView hit = findScroll(g.getChildAt(i));
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static TextView findText(View v, String want) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(want)) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView hit = findText(g.getChildAt(i), want);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private void shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, Math.max(1, v.getHeight()), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }
}
