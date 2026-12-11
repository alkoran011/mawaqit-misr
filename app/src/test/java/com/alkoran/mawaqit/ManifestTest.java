package com.alkoran.mawaqit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * أذونات التطبيق: الإنترنت لازم يكون موجود (صوت التلاوة وقسم التفاعل)، ومفيش أي إذن
 * إعلانات أو تتبع، وكل إذن تاني ليه سبب ظاهر للمستخدم.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class ManifestTest {

    private Set<String> permissions(Activity a) throws Exception {
        PackageInfo info = a.getPackageManager()
                .getPackageInfo(a.getPackageName(), PackageManager.GET_PERMISSIONS);
        Set<String> set = new HashSet<>();
        if (info.requestedPermissions != null) set.addAll(Arrays.asList(info.requestedPermissions));
        return set;
    }

    @Test
    public void internetIsDeclaredSoRecitationAudioAndPostsCanWork() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Set<String> perms = permissions(a);
        assertTrue("إذن الإنترنت ناقص: صوت التلاوة وقسم التفاعل مش هيشتغلوا", 
                perms.contains("android.permission.INTERNET"));
        assertTrue("حالة الشبكة ناقصة", perms.contains("android.permission.ACCESS_NETWORK_STATE"));
    }

    @Test
    public void noAdsAndNoTrackingPermissions() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Set<String> perms = permissions(a);
        assertFalse("إذن معرّف الإعلانات موجود", perms.contains("com.google.android.gms.permission.AD_ID"));
        assertFalse("إذن حساب", perms.contains("android.permission.GET_ACCOUNTS"));
        for (String p : perms) {
            assertFalse("إذن تتبع: " + p, p.contains("AD_ID") || p.contains("ANALYTICS")
                    || p.contains("com.google.android.gms.permission"));
        }
    }

    @Test
    public void everyDeclaredPermissionHasAReason() throws Exception {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        Set<String> perms = permissions(a);
        String[] allowed = {
                "android.permission.INTERNET",
                "android.permission.ACCESS_NETWORK_STATE",
                "android.permission.VIBRATE",
                "android.permission.ACCESS_COARSE_LOCATION",
                "android.permission.ACCESS_FINE_LOCATION",
                "android.permission.POST_NOTIFICATIONS",
                "android.permission.SCHEDULE_EXACT_ALARM",
                "android.permission.USE_FULL_SCREEN_INTENT",
                "android.permission.ACCESS_NOTIFICATION_POLICY",
                "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
                "android.permission.RECEIVE_BOOT_COMPLETED",
                "android.permission.WAKE_LOCK",
                "android.permission.FOREGROUND_SERVICE",
                "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK"};
        for (String p : perms) {
            assertTrue("إذن مش معروف سبب وجوده: " + p, Arrays.asList(allowed).contains(p));
        }
        // إذن الوضع الصامت رجع بقرار محمد: الإشعار هو المسار الاحتياطي لو خدمة الأذان
        // اترفضت، ومن غير الإذن ده الاحتياطي بيتكتم في الوضع الصامت. لازم يتسجّل إقرار
        // «Notification policy access» في Play Console قبل النشر.
        assertTrue("إذن خرق الصامت ناقص فالتنبيه بيتكتم في الصامت",
                perms.contains("android.permission.ACCESS_NOTIFICATION_POLICY"));
        assertTrue("إذن استثناء البطارية ناقص فالزرار مش هيطلب مباشر",
                perms.contains("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS"));
        assertNotNull(perms);
    }
}
