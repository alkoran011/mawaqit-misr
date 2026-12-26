package com.alkoran.mawaqit;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import java.net.HttpURLConnection;
import java.net.URL;

/**
 * عدّادين مجهولين للاستخدام، عشان نعرف التطبيق نفسه بيتثبت ولا لأ:
 * apk_installs = أول تشغيل بعد التثبيت (مرة واحدة لكل جهاز)،
 * apk_opens    = كل فتح للتطبيق.
 *
 * مفيش أي بيانات شخصية: طلب GET فاضي، من غير كوكيز ومن غير أي معرّف للجهاز
 * ولا للمستخدم، ورقم واحد بس بيرجع. الطلب fire-and-forget على ثريد منفصل،
 * ولو النت واقف أو الخدمة وقعت التطبيق بيكمل عادي وما بيستناش حاجة.
 */
public final class UsagePing {

    private static final String BASE = "https://abacus.jasoncameron.dev/hit/mawaqit-misr/";
    private static final String PREFS = "mawaqit";
    private static final String FLAG = "ping.installed";

    private UsagePing() {}

    /** يتنادى مرة واحدة من MainActivity.onCreate. */
    public static void onOpen(Context ctx) {
        if (ctx == null || isTest()) return;
        boolean first;
        try {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            first = !p.getBoolean(FLAG, false);
            if (first) p.edit().putBoolean(FLAG, true).apply();
        } catch (Exception e) {
            return;
        }
        hit("apk_opens");
        if (first) hit("apk_installs");
    }

    private static void hit(String key) {
        Thread t = new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(BASE + key).openConnection();
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("User-Agent", "mawaqit-android");
                conn.getResponseCode();
            } catch (Exception e) {
                // العدّاد ما بيكسرش أي حاجة
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
        t.setDaemon(true);
        t.start();
    }

    /** اختبارات Robolectric ما بتبعتش طلبات شبكة حقيقية. */
    private static boolean isTest() {
        return "robolectric".equals(Build.FINGERPRINT);
    }
}
