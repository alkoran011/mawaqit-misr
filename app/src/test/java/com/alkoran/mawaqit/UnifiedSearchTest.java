package com.alkoran.mawaqit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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

/** البحث الموحّد: نتيجة من كل قسم، بمصدرها، والشاشة بتعرضها. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class UnifiedSearchTest {

    private static final int W = 1080, H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void searchReturnsHitsFromEverySectionWithSources() {
        Activity a = activity();
        List<UnifiedSearch.Hit> hits = UnifiedSearch.search(a, "الله", 5);
        List<String> kinds = new ArrayList<>();
        for (UnifiedSearch.Hit h : hits) {
            assertFalse("نتيجة من غير نص", h.text.trim().isEmpty());
            assertFalse("نتيجة من غير مصدر", h.source.trim().isEmpty());
            if ("آية".equals(h.kind) || "حديث".equals(h.kind)) {
                assertFalse("عنوان بأرقام لاتينية", h.title.matches(".*[0-9].*"));
            }
            if (!kinds.contains(h.kind)) kinds.add(h.kind);
        }
        for (String want : new String[]{"آية", "حديث", "فقه", "دعاء"}) {
            assertTrue("مفيش نتايج في قسم " + want, kinds.contains(want));
        }
    }

    @Test
    public void searchScreenShowsResultsAndTheEmptyMessage() throws Exception {
        Activity a = activity();
        View page = ContentScreens.searchPage(a);
        EditText box = find(page, EditText.class);
        assertNotNull("مربع البحث مش موجود", box);
        box.setText("الله");
        TextView go = findText(page, "ابحث");
        assertNotNull("زرار البحث مش موجود", go);
        go.performClick();
        for (String kind : new String[]{"آية", "حديث", "فقه", "دعاء"}) {
            assertNotNull("قسم " + kind + " مش ظاهر في الشاشة", findText(page, kind));
        }
        assertNotNull("زرار مشاركة مش موجود", findText(page, "مشاركة"));
        assertNotNull("زرار فتح الباب مش موجود", findText(page, "افتح الباب"));
        Bitmap bmp = shot(page, "unified-search.png");
        assertTrue("نص مربع البحث مش باين على الشاشة",
                darkPixels(bmp, page, box) > 20);

        // مقارنة: مربع بحث الأدعية اللي شغال في التطبيق من زمان، بنفس الاختبار
        View duas = DuaScreen.create(a);
        EditText dbox = find(duas, EditText.class);
        assertNotNull("مربع بحث الأدعية مش موجود", dbox);
        dbox.setText("الله");
        shot(duas, "dua-search.png");

        box.setText("زززززز");
        go.performClick();
        assertNotNull("رسالة مفيش نتايج مش ظاهرة", findContaining(page, "مفيش نتايج"));
    }

    @Test
    public void theSearchIconInTheTopBarOpensTheSearchPage() {
        MainActivity a = (MainActivity) activity();
        View decor = a.getWindow().getDecorView();
        View icon = findByDescription(decor, "بحث");
        assertNotNull("أيقونة البحث مش موجودة في الشريط العلوي", icon);
        View target = clickableAncestor(icon);
        assertNotNull("أيقونة البحث مش بتتضغط", target);
        target.performClick();
        TextView title = findText(decor, "بحث في كل الأقسام");
        assertNotNull("صفحة البحث مش موجودة", title);
        assertTrue("صفحة البحث مش ظاهرة بعد الضغط", title.isShown());
    }

    private static View findByDescription(View v, String desc) {
        if (desc.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) return v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View found = findByDescription(g.getChildAt(i), desc);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static View clickableAncestor(View v) {
        View cur = v;
        while (cur != null) {
            if (cur.isClickable() && cur.hasOnClickListeners()) return cur;
            cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
        }
        return null;
    }

    /** عدد البكسلات الغامقة جوه مربع معيّن، عشان نتأكد إن النص فعلاً مرسوم مش بس موجود في الكود. */
    private static int darkPixels(Bitmap bmp, View root, View target) {
        int x = 0, y = 0;
        View cur = target;
        while (cur != null && cur != root) {
            x += cur.getLeft();
            y += cur.getTop();
            android.view.ViewParent par = cur.getParent();
            cur = par instanceof View ? (View) par : null;
        }
        int x0 = Math.max(0, x), y0 = Math.max(0, y);
        int x1 = Math.min(bmp.getWidth(), x + target.getWidth());
        int y1 = Math.min(bmp.getHeight(), y + target.getHeight());
        int count = 0;
        for (int yy = y0; yy < y1; yy++) {
            for (int xx = x0; xx < x1; xx++) {
                int px = bmp.getPixel(xx, yy);
                int r = (px >> 16) & 0xff, g = (px >> 8) & 0xff, b = px & 0xff;
                if (r + g + b < 3 * 150) count++;
            }
        }
        return count;
    }

    private Bitmap shot(View v, String name) throws Exception {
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
        return bmp;
    }

    private static TextView findText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findText(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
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
}
