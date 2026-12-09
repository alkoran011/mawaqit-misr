package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlarmManager;
import org.robolectric.shadows.ShadowNotificationManager;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Calendar;

/**
 * تنبيهات الأذكار: المفتاح بيظبّط منبه حقيقي على الوقت المختار، والمنبه بيطلع إشعار
 * باسم القسم، والضغط على الإشعار بيفتح القسم نفسه، والقفل بيمسح المنبه.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AdhkarRemindersTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @After
    public void turnEverythingOff() {
        Activity a = activity();
        for (String kind : AdhkarReminders.KINDS) AdhkarReminders.setOn(a, kind, false);
        AdhkarReminders.schedule(a);
    }

    @Test
    public void theChosenTimeIsTheNextOccurrenceOfThatTime() {
        Activity a = activity();
        AdhkarReminders.setTime(a, "morning", 7, 15);

        Calendar at = Calendar.getInstance();
        at.setTimeInMillis(AdhkarReminders.nextAt(a, AdhkarReminders.index("morning")));
        assertEquals("الساعة غلط", 7, at.get(Calendar.HOUR_OF_DAY));
        assertEquals("الدقيقة غلط", 15, at.get(Calendar.MINUTE));
        assertTrue("الميعاد اللي جاي فات", at.getTimeInMillis() > System.currentTimeMillis());
        assertTrue("الميعاد أبعد من يوم",
                at.getTimeInMillis() - System.currentTimeMillis() <= 24 * 60 * 60 * 1000L);

        // وقت فات النهاردة: لازم يتحوّل لبكرة
        Calendar now = Calendar.getInstance();
        AdhkarReminders.setTime(a, "sleep", (now.get(Calendar.HOUR_OF_DAY) + 23) % 24, 0);
        long next = AdhkarReminders.nextAt(a, AdhkarReminders.index("sleep"));
        assertTrue("الوقت اللي فات ما اتحوّلش لبكرة", next > System.currentTimeMillis());
    }

    @Test
    public void theSwitchArmsOneAlarmAndTurningItOffTakesItAway() {
        Activity a = activity();
        ShadowAlarmManager alarms = Shadows.shadowOf(
                (AlarmManager) a.getSystemService(Context.ALARM_SERVICE));

        AdhkarReminders.setOn(a, "morning", true);
        AdhkarReminders.schedule(a);
        assertEquals("لازم منبه واحد للتنبيه المفتوح", 1, alarms.getScheduledAlarms().size());

        AdhkarReminders.setOn(a, "morning", false);
        AdhkarReminders.schedule(a);
        assertEquals("المنبه فضل بعد ما قفلنا التنبيه", 0, alarms.getScheduledAlarms().size());
    }

    @Test
    public void theNotificationIsNamedAfterTheSectionAndOpensIt() throws Exception {
        Activity a = activity();
        AdhkarReminders.setOn(a, "morning", true);
        AdhkarReminders.show(a, "morning");

        NotificationManager nm = (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager shadow = Shadows.shadowOf(nm);
        assertEquals("مفيش إشعار واحد", 1, shadow.size());
        Notification n = shadow.getAllNotifications().get(0);
        String title = n.extras.getCharSequence(Notification.EXTRA_TITLE).toString();
        assertEquals("عنوان الإشعار مش اسم القسم", "أذكار الصباح", title);
        assertNotNull("الإشعار مالوش إجراء عند الضغط", n.contentIntent);

        // الضغط على الإشعار بيفتح التطبيق على قسم أذكار الصباح نفسه
        Intent tap = Shadows.shadowOf(n.contentIntent).getSavedIntent();
        assertEquals("الإشعار مش فاتح التطبيق", MainActivity.class.getName(),
                tap.getComponent().getClassName());
        assertEquals("النوع اللي في الإشعار غلط", "morning",
                tap.getStringExtra(AdhkarReminders.EXTRA_KIND));

        MainActivity opened = Robolectric.buildActivity(MainActivity.class, tap).setup().get();
        View root = opened.findViewById(android.R.id.content);
        JSONObject morning = null;
        for (int i = 0; i < ContentUi.visibleSections(ContentUi.adhkar(opened)).length(); i++) {
            JSONObject s = ContentUi.visibleSections(ContentUi.adhkar(opened)).optJSONObject(i);
            if (s != null && "morning".equals(s.optString("id"))) morning = s;
        }
        assertNotNull(morning);
        String firstDhikr = ContentUi.array(morning, "items").optJSONObject(0).optString("text");
        String head = firstDhikr.substring(0, Math.min(30, firstDhikr.length()));
        assertTrue("القسم ما اتفتحش بعد الضغط على الإشعار",
                hasText(root, head) || hasText(root, Ui.arabicDigits(head)));
        shot(root, "adhkar-reminder-opened.png");
    }

    @Test
    public void theReceiverPostsTheNotificationAndRearmsTomorrow() {
        Activity a = activity();
        AdhkarReminders.setOn(a, "sleep", true);
        AdhkarReminderReceiver receiver = new AdhkarReminderReceiver();
        receiver.onReceive(a, new Intent(a, AdhkarReminderReceiver.class)
                .putExtra(AdhkarReminders.EXTRA_KIND, "sleep"));

        ShadowNotificationManager shadow = Shadows.shadowOf(
                (NotificationManager) a.getSystemService(Context.NOTIFICATION_SERVICE));
        assertEquals("الإشعار ما اتعرضش", 1, shadow.size());
        assertEquals("أذكار النوم",
                shadow.getAllNotifications().get(0).extras.getCharSequence(Notification.EXTRA_TITLE)
                        .toString());
        ShadowAlarmManager alarms = Shadows.shadowOf(
                (AlarmManager) a.getSystemService(Context.ALARM_SERVICE));
        assertEquals("التنبيه ما اتعادش جدولته لبكرة", 1, alarms.getScheduledAlarms().size());
    }

    @Test
    public void theSettingsScreenHasTheThreeReminders() throws Exception {
        Activity a = activity();
        ((MainActivity) a).showSettings();
        View root = a.findViewById(android.R.id.content);
        for (String title : AdhkarReminders.TITLES) {
            assertNotNull("تنبيه «" + title + "» مش في الإعدادات", findText(root, title));
        }
        assertNotNull("عنوان قسم تنبيهات الأذكار مش موجود",
                findText(root, "تنبيهات الأذكار"));
        shot(root, "settings-adhkar-reminders.png");
    }

    /** آخر عنصر في الإعدادات لازم يبان كامل فوق الشريط السفلي، وصورة للقسم الجديد. */
    @Test
    public void theLastRowIsNotHiddenBehindTheBottomBar() throws Exception {
        Activity a = activity();
        ((MainActivity) a).showSettings();
        View root = a.findViewById(android.R.id.content);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);

        android.widget.ScrollView scroll = findScroll(root);
        assertNotNull("شاشة الإعدادات مش قابلة للسكرول", scroll);
        android.widget.LinearLayout appRoot =
                (android.widget.LinearLayout) ((ViewGroup) root).getChildAt(0);
        View nav = appRoot.getChildAt(appRoot.getChildCount() - 1);
        assertTrue("الشريط السفلي مقاسه صفر", nav.getHeight() > 0);

        assertTrue("مفيش هامش سفلي بقدر الشريط: " + scroll.getPaddingBottom()
                        + " والشريط " + nav.getHeight(),
                scroll.getPaddingBottom() >= nav.getHeight() + Ui.dp(a, 24) - 1);

        scroll.scrollTo(0, 100000);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        View content = scroll.getChildAt(0);
        assertNotNull(content);
        int lastBottom = content.getBottom();
        if (content instanceof ViewGroup && ((ViewGroup) content).getChildCount() > 0) {
            lastBottom = ((ViewGroup) content).getChildAt(
                    ((ViewGroup) content).getChildCount() - 1).getBottom();
        }
        int visibleBottom = scroll.getScrollY() + scroll.getHeight();
        assertTrue("آخر عنصر لسه تحت حدود الشاشة: " + lastBottom + " > " + visibleBottom,
                lastBottom <= visibleBottom);

        // وصورة للقسم الجديد بعد التمرير لآخر الشاشة
        View section = findText(root, "تنبيهات الأذكار");
        assertNotNull(section);
        int[] at = new int[2];
        section.getLocationInWindow(at);
        assertTrue("قسم تنبيهات الأذكار مش ظاهر بعد التمرير: y=" + at[1],
                at[1] >= 0 && at[1] < scroll.getHeight());
        shot(root, "settings-adhkar-reminders.png");
    }

    @Test
    public void theTimesAreShownInTwelveHourArabicDigits() {
        Activity a = activity();
        AdhkarReminders.setTime(a, "morning", 7, 5);
        String morning = AdhkarReminders.timeText(a, "morning");
        assertTrue("الوقت مش ١٢ ساعة: " + morning, morning.contains("ص"));
        assertFalse("الوقت فيه أرقام لاتينية: " + morning, hasLatinDigits(morning));
        AdhkarReminders.setTime(a, "evening", 18, 0);
        assertTrue("وقت المساء مش بالعربي: " + AdhkarReminders.timeText(a, "evening"),
                AdhkarReminders.timeText(a, "evening").contains("م"));
    }

    // ------------------------------------------------------------------ helpers

    private static boolean hasLatinDigits(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') return true;
        }
        return false;
    }

    private static boolean hasText(View v, String want) {
        return findText(v, want) != null;
    }

    private static android.widget.ScrollView findScroll(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView hit = findScroll(g.getChildAt(i));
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
        assertTrue(new File(dir, name).length() > 5000);
    }
}
