package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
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

/**
 * عدّاد الأذكار: العدد اللي المستخدم وصله لازم يفضل لما يقفل القسم ويرجع يفتحه،
 * ولازم يتحفظ في نفس المفتاح اللي الشاشة بتقرا منه.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class AdhkarCounterTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private JSONObject section(Activity a, int[] out) {
        JSONArray sections = ContentUi.visibleSections(ContentUi.adhkar(a));
        for (int s = 0; s < sections.length(); s++) {
            JSONObject sec = sections.optJSONObject(s);
            if (sec == null) continue;
            JSONArray items = ContentUi.array(sec, "items");
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                // الهدف لازم يكون أكبر من واحد: العدّاد بيتصفّر لما يوصل الهدف
                if (it != null && it.has("count") && it.optInt("count", 0) >= 2) {
                    out[0] = i;
                    return sec;
                }
            }
        }
        return null;
    }

    private TextView findText(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && text.contentEquals(t)) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView hit = findText(g.getChildAt(i), text);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private int countText(View v, String text) {
        int n = 0;
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && text.contentEquals(t)) n++;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) n += countText(g.getChildAt(i), text);
        }
        return n;
    }

    @Test
    public void counterSurvivesClosingTheSection() {
        Activity a = activity();
        PrayerScheduler.prefs(a).edit().clear().commit();

        int[] idx = {-1};
        JSONObject sec = section(a, idx);
        assertNotNull("مفيش قسم فيه ذكر بعدد", sec);
        int target = ContentUi.array(sec, "items").optJSONObject(idx[0]).optInt("count");
        String key = ContentScreens.adhkarCounterKey(sec, idx[0]);
        assertEquals("العداد بدأ مش صفر", 0, PrayerScheduler.prefs(a).getInt(key, 0));

        String zero = DuaScreen.arabic(0) + " / " + DuaScreen.arabic(target);
        View first = ContentScreens.sectionView(a, sec);
        TextView counter = findText(first, zero);
        assertNotNull("عدّاد الذكر مش ظاهر", counter);
        counter.performClick();
        counter.performClick();

        assertEquals("العدد مااتحفظش", 2, PrayerScheduler.prefs(a).getInt(key, 0));

        // المستخدم قفل القسم وفتحه تاني
        View again = ContentScreens.sectionView(a, sec);
        String two = DuaScreen.arabic(2) + " / " + DuaScreen.arabic(target);
        assertEquals("العدد مش ظاهر بعد الرجوع للقسم", 1, countText(again, two));
    }

    @Test
    public void reachingTheTargetShowsCompleteThenResetsOnNextTap() {
        Activity a = activity();
        PrayerScheduler.prefs(a).edit().clear().commit();

        int[] idx = {-1};
        JSONObject sec = section(a, idx);
        assertNotNull(sec);
        int target = ContentUi.array(sec, "items").optJSONObject(idx[0]).optInt("count");
        String key = ContentScreens.adhkarCounterKey(sec, idx[0]);
        String zero = DuaScreen.arabic(0) + " / " + DuaScreen.arabic(target);

        View v = ContentScreens.sectionView(a, sec);
        TextView counter = findText(v, zero);
        assertNotNull(counter);
        // العدّاد بيقف عند الهدف ويبان «مكمّل»، وبعد كده الضغطة اللي بعدها بتصفّره
        for (int k = 0; k < target; k++) counter.performClick();
        assertEquals("العدّاد ماوصلش الهدف", target, PrayerScheduler.prefs(a).getInt(key, 0));

        View done = ContentScreens.sectionView(a, sec);
        String full = DuaScreen.arabic(target) + " / " + DuaScreen.arabic(target);
        assertEquals("حالة الاكتمال مش ظاهرة", 1, countText(done, full));

        counter.performClick();
        assertEquals("العدّاد مااتصفّرش بعد الهدف", 0, PrayerScheduler.prefs(a).getInt(key, 0));
        assertTrue("المفتاح متغيّرش", key.startsWith("adhkar_count_"));
    }
}
