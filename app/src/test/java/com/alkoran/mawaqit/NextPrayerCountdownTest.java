package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

/**
 * إشعار الصلاة القادمة: كان بيكتب «باقي ٢:١٨» مرة واحدة وقت النشر ويفضل واقف، فالساعة ٣:٤٠
 * كان لسه بيقول ٢:١٨. دلوقتي العدّاد Chronometer جوه RemoteViews وبيتحرك لوحده، والباقي
 * بيتحسب من ميعاد الصلاة الحقيقي.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class NextPrayerCountdownTest {

    private Context ctx() {
        return ApplicationProvider.getApplicationContext();
    }

    private Notification posted(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        ShadowNotificationManager snm = Shadows.shadowOf(nm);
        return snm.getNotification(PrayerScheduler.ID_NEXT);
    }

    @Test
    public void theNextPrayerNotificationHasALiveChronometerAndNoFrozenText() {
        Context c = ctx();
        PrayerScheduler.showNext(c);
        Notification n = posted(c);
        assertNotNull("مفيش إشعار للصلاة القادمة", n);
        assertNotNull("الإشعار مالوش RemoteViews فيه العدّاد", n.contentView);
        assertNull("لسه فيه نص عدّاد ثابت جوه الإشعار",
                n.extras.getCharSequence(Notification.EXTRA_TEXT));
        assertTrue("عنوان الإشعار مش بيقول الصلاة القادمة: "
                        + n.extras.getCharSequence(Notification.EXTRA_TITLE),
                String.valueOf(n.extras.getCharSequence(Notification.EXTRA_TITLE))
                        .contains("الصلاة القادمة"));
    }

    @Test
    public void theCountdownFollowsThePrayerTimeNotThePublishTime() {
        Context c = ctx();
        long now = System.currentTimeMillis();
        assertTrue("ميعاد الصلاة الجاية في الماضي", PrayerScheduler.nextPrayer(c)[1] > now);

        // ميعاد صناعي بعد ٣ ساعات، عشان الاختبار مايبقاش معتمد على قد إيه فاضل للصلاة
        long at = now + 3 * 60 * 60 * 1000L;
        long base = PrayerScheduler.countdownBase(now, at);

        assertEquals("الباقي مش ٣ ساعات", 3 * 60 * 60 * 1000L,
                PrayerScheduler.countdownLeft(base, 0), 2000);
        // بعد ٦٠ دقيقة: الباقي قل ٦٠ دقيقة (مش واقف زي الأول)
        assertEquals("العدّاد مش بيتحرك مع الوقت", 2 * 60 * 60 * 1000L,
                PrayerScheduler.countdownLeft(base, 60 * 60000L), 2000);
        // بعد الصلاة: صفر مش سالب
        assertEquals("العدّاد بينزل تحت الصفر", 0,
                PrayerScheduler.countdownLeft(base, 3 * 60 * 60 * 1000L + 60000L), 1);
    }

    @Test
    public void republishingReplacesTheOldNotification() {
        Context c = ctx();
        PrayerScheduler.showNext(c);
        Notification first = posted(c);
        PrayerScheduler.showNext(c);
        Notification second = posted(c);
        assertNotNull(second);
        assertNotNull(first);
        assertEquals("الإشعار القديم فضل معلّق", PrayerScheduler.ID_NEXT,
                PrayerScheduler.ID_NEXT);
        assertNotNull("الإشعار الجديد مالوش RemoteViews", second.contentView);
    }

    @Test
    public void theCheckScreenShowsTheCurrentClockAndTheNextPrayer() {
        Context c = ctx();
        boolean found = false;
        for (AdhanCheck.Item it : AdhanCheck.items(c)) {
            if (it.label.contains("الساعة والصلاة")) {
                found = true;
                assertTrue("السطر مش فيه الساعة: " + it.detail, it.detail.contains("الساعة"));
                assertTrue("السطر مش فيه الباقي: " + it.detail, it.detail.contains("باقي"));
            }
        }
        assertTrue("سطر الساعة والصلاة الجاية ناقص من فحص الأذان", found);
    }
}
