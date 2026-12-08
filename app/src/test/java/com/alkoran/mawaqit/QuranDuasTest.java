package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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

/** أدعية من القرآن: العدد من الملف، وكل دعاء له نص ومرجع، والنص زي ما هو في الملف. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class QuranDuasTest {

    private MainActivity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void everyDuaHasItsTextAndReferenceFromTheFile() {
        MainActivity a = activity();
        JSONArray list = QuranDuasScreen.items(a);
        assertEquals("عدد أدعية القرآن", 14, list.length());
        for (int i = 0; i < list.length(); i++) {
            JSONObject d = list.optJSONObject(i);
            assertFalse("دعاء فاضي رقم " + (i + 1), d.optString("text").trim().isEmpty());
            assertFalse("دعاء من غير مرجع رقم " + (i + 1), d.optString("reference").trim().isEmpty());
        }
    }

    @Test
    public void theScreenShowsTheFirstDuaExactly() {
        MainActivity a = activity();
        a.showPageForTests(21);
        View page = a.visiblePageForTests();
        String first = QuranDuasScreen.items(a).optJSONObject(0).optString("text");
        assertTrue("نص أول دعاء مش ظاهر", hasText(page, first));
        assertTrue("المرجع مش ظاهر", hasText(page, "البقرة"));
    }

    private static boolean hasText(View v, String needle) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(needle)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasText(g.getChildAt(i), needle)) return true;
            }
        }
        return false;
    }
}
