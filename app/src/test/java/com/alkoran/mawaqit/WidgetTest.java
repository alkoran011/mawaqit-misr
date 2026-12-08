package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.RemoteViews;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;
import java.util.List;

/**
 * ويدجت الشاشة الرئيسية: الصلاة القادمة والوقت المتبقي، وويدجت الساعة الصغير.
 * الاختبار بيبني نفس RemoteViews اللي بيتبعت للشاشة ويتأكد من نصها ومن شكلها.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetTest {

    private static final int W = 1080;
    private static final int H = 1400;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    private static boolean hasLatinDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }

    @Test
    public void theRemainingTimeIsWrittenInArabic() {
        assertEquals("باقي ٢ س ١٥ د", MawaqitWidget.left((2 * 60 + 15) * 60000L));
        assertEquals("باقي ٤٥ د", MawaqitWidget.left(45 * 60000L));
        assertEquals("باقي ٠ د", MawaqitWidget.left(-60000L));
    }

    @Test
    public void theWidgetShowsTheNextPrayerWithArabicNumbers() {
        Activity a = activity();
        Calendar at = Calendar.getInstance();
        at.set(Calendar.HOUR_OF_DAY, 10);
        at.set(Calendar.MINUTE, 0);
        at.set(Calendar.SECOND, 0);
        at.set(Calendar.MILLISECOND, 0);
        String[] texts = MawaqitWidget.textsFor(a, at.getTimeInMillis());
        assertEquals("نص الويدجت ناقص", 3, texts.length);
        assertNotNull("اسم الصلاة مش ظاهر", texts[0]);
        assertFalse("اسم الصلاة فاضي", texts[0].trim().isEmpty());
        assertFalse("الوقت مش بأرقام عربية: " + texts[1], hasLatinDigits(texts[1]));
        assertTrue("الوقت مش بصيغة ساعة:دقيقة: " + texts[1], texts[1].contains(":"));
        assertTrue("مفيش وقت متبقي: " + texts[2], texts[2].startsWith("باقي"));
        assertFalse("الوقت المتبقي مش بأرقام عربية: " + texts[2], hasLatinDigits(texts[2]));
        // الصلاة القادمة بعد العاشرة صباحًا لازم تكون واحدة من مواقيت النهار
        boolean known = false;
        for (String p : PrayerScheduler.PRAYERS) {
            if (p.contentEquals(texts[0])) known = true;
        }
        assertTrue("اسم صلاة غير معروف: " + texts[0], known || "الفجر غداً".contentEquals(texts[0]));
    }

    @Test
    public void bothWidgetsAreRegistered() {
        Activity a = activity();
        assertTrue("ويدجت الصلاة مش مسجّل في المانيفست", registered(a, MawaqitWidget.class));
        assertTrue("ويدجت الساعة مش مسجّل في المانيفست", registered(a, MawaqitClockWidget.class));
    }

    private static boolean registered(Activity a, Class<?> cls) {
        try {
            a.getPackageManager().getReceiverInfo(new ComponentName(a, cls), 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Test
    public void theTwoWidgetsRenderOnScreen() throws Exception {
        Activity a = activity();
        Calendar at = Calendar.getInstance();
        at.set(Calendar.HOUR_OF_DAY, 10);
        at.set(Calendar.MINUTE, 0);
        at.set(Calendar.SECOND, 0);
        at.set(Calendar.MILLISECOND, 0);
        String[] texts = MawaqitWidget.textsFor(a, at.getTimeInMillis());

        FrameLayout big = new FrameLayout(a);
        RemoteViews views = new RemoteViews(a.getPackageName(), R.layout.widget);
        views.setTextViewText(R.id.widget_next, "الصلاة القادمة: " + texts[0]);
        views.setTextViewText(R.id.widget_time, texts[1]);
        views.setTextViewText(R.id.widget_left, texts[2]);
        views.setTextViewText(R.id.widget_city, Ui.arabicDigits(PrayerScheduler.city(a)));
        View bigView = views.apply(a, big);
        big.addView(bigView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        big.measure(View.MeasureSpec.makeMeasureSpec(760, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY));
        big.layout(0, 0, 760, 400);
        assertTrue("الويدجت مفيهوش الوقت المتبقي", found(big, texts[2]));
        shot(big, "widget-next-prayer.png");

        FrameLayout small = new FrameLayout(a);
        RemoteViews clock = new RemoteViews(a.getPackageName(), R.layout.widget_clock);
        Calendar clockAt = Calendar.getInstance();
        clockAt.setTimeInMillis(at.getTimeInMillis());
        String clockText = Ui.arabicNumber(PrayerCalc.hhmm(
                clockAt.get(Calendar.HOUR_OF_DAY) * 60 + clockAt.get(Calendar.MINUTE)));
        clock.setTextViewText(R.id.widget_clock_next, texts[0] + " " + texts[1]);
        clock.setTextViewText(R.id.widget_clock_city, Ui.arabicDigits(PrayerScheduler.city(a)));
        clock.setTextViewText(R.id.widget_clock_time, clockText);
        View clockView = clock.apply(a, small);
        small.addView(clockView, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        small.measure(View.MeasureSpec.makeMeasureSpec(380, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(380, View.MeasureSpec.EXACTLY));
        small.layout(0, 0, 380, 380);
        assertTrue("ويدجت الساعة مفيهوش الصلاة القادمة", found(small, texts[0] + " " + texts[1]));
        assertTrue("ويدجت الساعة مفيهوش الوقت", found(small, clockText));
        // نفس النص في TextView عادي بنفس المقاس: لو ده طلع صح والمربعات راحت، المشكلة في RemoteViews
        FrameLayout plain = new FrameLayout(a);
        plain.setBackgroundResource(R.drawable.widget_bg);
        android.widget.TextView tv = new android.widget.TextView(a);
        tv.setText(clockText);
        tv.setTextSize(28);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(0xFFE8C46A);
        tv.setGravity(android.view.Gravity.CENTER);
        plain.addView(tv, new FrameLayout.LayoutParams(380, 380));
        plain.measure(View.MeasureSpec.makeMeasureSpec(380, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(380, View.MeasureSpec.EXACTLY));
        plain.layout(0, 0, 380, 380);
        shot(plain, "widget-clock-plain.png");

        assertFalse("وقت ويدجت الساعة مش بأرقام عربية: " + clockText, hasLatinDigits(clockText));
        shot(small, "widget-clock.png");
    }

    private static boolean found(View v, String part) {
        if (v instanceof android.widget.TextView) {
            return ((android.widget.TextView) v).getText().toString().contains(part);
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (found(g.getChildAt(i), part)) return true;
            }
        }
        return false;
    }
}
