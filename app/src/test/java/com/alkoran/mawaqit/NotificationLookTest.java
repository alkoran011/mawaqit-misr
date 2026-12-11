package com.alkoran.mawaqit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Chronometer;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * صور للمراجعة العينية: شكل إشعار الصلاة القادمة والويدجت بعد ما بقى فيهم Chronometer.
 * الاختبار بيفشل لو أي سطر اتقطع (السطر مرسوم أطول من ارتفاع الـTextView).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class NotificationLookTest {

    /** عرض محتوى الإشعار على شاشة ١٠٨٠ زي ما النظام بيرسمه. */
    private static final int NOTIF_W = 984;
    /** مقاس ويدجت ٤×٢ على شاشة xxhdpi (الخلية ~٧٤dp). */
    private static final int WIDGET_W = 840;
    private static final int WIDGET_H = 396;

    @Test
    public void theNextPrayerNotificationIsNotClipped() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View v = a.getLayoutInflater().inflate(R.layout.notif_next, null);

        ((TextView) v.findViewById(R.id.notif_title)).setText(
                Ui.arabicDigits("الصلاة القادمة: المغرب ٤:٥٤ م"));
        ((TextView) v.findViewById(R.id.notif_city)).setText(Ui.arabicDigits("ميت غمر"));

        Chronometer ch = v.findViewById(R.id.notif_chrono);
        assertNotNull("العدّاد مش موجود في الإشعار", ch);
        ch.setCountDown(true);
        ch.setBase(android.os.SystemClock.elapsedRealtime() + 4440000L);
        ch.start();
        // للصورة بس: قيمة ثابتة بدل ما العدّاد يعدّ في اللحظة
        ch.setText(Ui.arabicDigits("1:14:00"));

        shot(v, NOTIF_W, 0, "notif-next.png");
        assertNothingClipped(v);
    }

    @Test
    public void theWidgetShowsALiveChronometer() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View v = a.getLayoutInflater().inflate(R.layout.widget, null);

        ((TextView) v.findViewById(R.id.widget_next)).setText(
                Ui.arabicDigits("الصلاة القادمة: المغرب"));
        ((TextView) v.findViewById(R.id.widget_time)).setText(Ui.arabicDigits("٤:٥٤ م"));
        ((TextView) v.findViewById(R.id.widget_city)).setText(Ui.arabicDigits("ميت غمر"));

        Chronometer left = v.findViewById(R.id.widget_left);
        assertNotNull("الويدجت لسه بيستخدم نص ثابت بدل عدّاد", left);
        left.setCountDown(true);
        left.setBase(android.os.SystemClock.elapsedRealtime() + 4440000L);
        left.start();
        left.setText(Ui.arabicDigits("باقي 1:14:00"));

        shot(v, WIDGET_W, WIDGET_H, "widget-next-countdown.png");
        assertNothingClipped(v);
    }

    /** كل سطر لازم يكون ارتفاع الـTextView بياخد آخر سطر كامل. */
    private void assertNothingClipped(View v) {
        if (v instanceof TextView && !(v instanceof Chronometer)) {
            TextView t = (TextView) v;
            if (t.getLayout() != null && t.getText().length() > 0) {
                int last = t.getLayout().getLineBottom(t.getLayout().getLineCount() - 1);
                assertTrue("سطر مقطوع: " + t.getText() + " (محتاج " + last
                                + "px والارتفاع " + t.getHeight() + "px)",
                        t.getHeight() >= last);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) assertNothingClipped(g.getChildAt(i));
        }
    }

    private Bitmap shot(View v, int w, int h, String name) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                h > 0 ? View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)
                        : View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int height = h > 0 ? h : v.getMeasuredHeight();
        v.layout(0, 0, w, height);
        Bitmap bmp = Bitmap.createBitmap(w, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        canvas.drawColor(0xFFFFFFFF);
        v.draw(canvas);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        return bmp;
    }
}
