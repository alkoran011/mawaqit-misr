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

/** قسم التفاعل: كتابة منشور، فلتر بيمنع، إبلاغ، وحالة «محتاج إعداد Firebase». */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PostsTest {

    private static final int W = 1080, H = 2160;

    private Activity activity() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        PrayerScheduler.prefs(a).edit().putString("posts_json", "[]").apply();
        return a;
    }

    @Test
    public void theScreenSaysTheBackendIsNotReadyYet() {
        Activity a = activity();
        View page = PostsScreen.create(a);
        assertNotNull("تحذير إعداد Firebase مش موجود",
                findContaining(page, "محتاج إعداد Firebase"));
        assertNotNull("خانة الكتابة مش موجودة", find(page, EditText.class));
        assertNotNull("زرار النشر مش موجود", findText(page, "انشر"));
        assertFalse("القسم بيدّعي إن النشر شغال", PostsRepo.configured());
    }

    @Test
    public void theFilterStopsBadTextAndSavesGoodText() throws Exception {
        Activity a = activity();
        View page = PostsScreen.create(a);
        EditText input = find(page, EditText.class);
        TextView send = findText(page, "انشر");
        assertNotNull(input);
        assertNotNull(send);

        input.setText("كلمني على 01012345678");
        send.performClick();
        assertEquals("النص الممنوع اتحفظ", 0, PostsRepo.all(a).size());
        assertNotNull("سبب الرفض مش ظاهر", findContaining(page, "أرقام الموبايل"));

        input.setText("جزاك الله خيرا، التطبيق شغال أوفلاين");
        send.performClick();
        assertEquals("المنشور ما اتحفظش", 1, PostsRepo.all(a).size());

        TextView report = findText(page, "إبلاغ");
        assertNotNull("زرار الإبلاغ مش موجود", report);
        report.performClick();
        assertTrue("الإبلاغ ما اتسجلش", PostsRepo.all(a).get(0).reported);

        shot(page, "posts.png");
    }

    @Test
    public void theHomeScreenHasTheCell() {
        MainActivity a = (MainActivity) activity();
        a.showPageForTests(15);
        assertEquals(15, a.currentPageForTests());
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
