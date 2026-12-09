package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * الأرقام: كل نص عربي بيتكتب بأرقام عربية، مفيش رقم إنجليزي جوه نص عربي في أي شاشة.
 * والأحاديث: كل حديث بكتابه ورقمه ودرجته.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ArabicTextTest {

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
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static boolean hasArabic(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0600 && c <= 0x06FF) return true;
        }
        return false;
    }

    private static boolean hasLatinDigit(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }

    private void check(String screen, View root) {
        List<TextView> all = new ArrayList<>();
        collect(root, all);
        StringBuilder bad = new StringBuilder();
        for (TextView t : all) {
            String s = t.getText() == null ? "" : t.getText().toString();
            if (s.isEmpty() || !hasArabic(s)) continue;
            if (hasLatinDigit(s)) bad.append("\n[").append(screen).append("] ").append(s);
        }
        if (bad.length() > 0) {
            System.out.println("LATIN DIGITS:" + bad);
            assertTrue("أرقام إنجليزية في نص عربي:" + bad, false);
        }
    }

    @Test
    public void noLatinDigitsInArabicText() {
        Activity a = activity();
        check("الرئيسية", layout(a.findViewById(android.R.id.content)));

        ((MainActivity) a).showSettings();
        check("الإعدادات", layout(a.findViewById(android.R.id.content)));

        check("الأذكار", layout(ContentScreens.adhkarPage(a)));
        JSONArray sections = ContentUi.array(ContentUi.adhkar(a), "sections");
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            if (sec == null || sec.optBoolean("hidden", false)) continue;
            check("قسم " + sec.optString("id"), layout(ContentScreens.sectionView(a, sec)));
        }

        check("الأدعية", layout(DuaScreen.create(a)));
        check("عن التطبيق", layout(AboutScreen.create(a)));
        check("الزكاة", layout(ZakatScreen.create(a)));
    }

    @Test
    public void hadithsAreSevenCollectionsWithNamedBooks() throws Exception {
        Activity a = activity();
        JSONArray cols = ContentUi.array(ContentUi.hadiths(a), "collections");
        assertEquals("عدد الأصول", 7, cols.length());
        int total = 0, books = 0;
        for (int i = 0; i < cols.length(); i++) {
            JSONObject c = cols.optJSONObject(i);
            assertTrue(c != null);
            assertTrue("أصل من غير اسم", c.optString("name").trim().length() > 0);
            JSONArray bs = ContentUi.array(c, "books");
            assertTrue("كتب " + c.optString("id"), bs.length() > 30);
            books += bs.length();
            for (int k = 0; k < bs.length(); k++) {
                JSONObject b = bs.optJSONObject(k);
                assertTrue("باب من غير اسم في " + c.optString("id"),
                        b.optString("name").trim().length() > 0);
                assertTrue("باب من غير أحاديث", b.optInt("count", 0) > 0);
                total += b.optInt("count", 0);
            }
        }
        assertTrue("إجمالي الأحاديث " + total, total >= 30000);
        assertTrue("إجمالي الكتب " + books, books >= 380);
    }
}
