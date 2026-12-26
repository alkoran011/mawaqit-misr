package com.alkoran.mawaqit;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * شريط «فيه نسخة أحدث»: بيعرّف اللي نزّل التطبيق من بره جوجل بلاي إن فيه تحديث.
 *
 * الملف اللي بيتقرا ستاتيك على الموقع وفيه رقم نسخة واحد بس
 * ({"versionCode":1516}) — مفيش أي بيانات عن الجهاز في الطلب، ومفيش كوكيز.
 * القراءة مرة واحدة كل ٢٤ ساعة بالكتير، والنتيجة بتتخزن على الجهاز؛ ولو مفيش نت
 * الشريط بيسكت خالص من غير أي رسالة خطأ. الشريط رفيع وبياخد مساحته لوحده فوق
 * الشريط السفلي، فمابيغطيش أي حاجة، وبيتقفل وخلاص لنفس النسخة.
 */
public final class UpdateCheck {

    /** ملف ستاتيك فيه رقم النسخة بس. */
    public static final String VERSION_URL =
            "https://github.com/alkoran011/mawaqit-misr/releases/latest/download/version.json";

    private static final String PREFS = "mawaqit";
    private static final String K_CHECKED_AT = "update.checked_at";
    private static final String K_LATEST = "update.latest";
    private static final String K_DISMISSED = "update.dismissed";
    private static final long DAY_MS = 24L * 60 * 60 * 1000;

    /** بترجع رقم آخر نسخة منشورة، أو ٠ لو مفيش. */
    interface Loader {
        int latestVersionCode() throws Exception;
    }

    private static Loader testLoader;
    private static int testInstalled;

    private UpdateCheck() {}

    static void setLoaderForTests(Loader l) {
        testLoader = l;
    }

    static void setInstalledForTests(int code) {
        testInstalled = code;
    }

    static void clearForTests() {
        testLoader = null;
        testInstalled = 0;
    }

    /** الشريط جاهز ومخفي؛ بيتحط في التخطيط فوق الشريط السفلي. */
    static View bar(final Activity a) {
        final LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        Ui.rtl(bar);
        bar.setBackgroundColor(Ui.CARD_ALT);
        bar.setPadding(Ui.dp(a, 14), Ui.dp(a, 6), Ui.dp(a, 14), Ui.dp(a, 6));
        bar.setVisibility(View.GONE);
        bar.setContentDescription("شريط التحديث");

        TextView label = Ui.text(a, "فيه نسخة أحدث من التطبيق", 12, Ui.TEXT, Ui.body(a));
        bar.addView(label, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView open = Ui.text(a, "تحديث", 12, Ui.GOLD, Ui.body(a));
        open.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
        open.setContentDescription("تحديث");
        open.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(AboutScreen.DOWNLOAD_URL));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                a.startActivity(i);
            } catch (Exception e) {
                android.widget.Toast.makeText(a, "مش قادر أفتح المتصفح من هنا",
                        android.widget.Toast.LENGTH_LONG).show();
            }
        });
        bar.addView(open);

        TextView close = Ui.text(a, "✕", 14, Ui.MUTED, Ui.body(a));
        close.setPadding(Ui.dp(a, 12), Ui.dp(a, 2), Ui.dp(a, 12), Ui.dp(a, 2));
        close.setContentDescription("إغلاق شريط التحديث");
        close.setOnClickListener(v -> {
            SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            p.edit().putInt(K_DISMISSED, p.getInt(K_LATEST, 0)).apply();
            bar.setVisibility(View.GONE);
        });
        bar.addView(close);
        return bar;
    }

    /**
     * بيعرض الشريط لو فيه نسخة أحدث معروفة، وبيقرا الملف لو عدّى ٢٤ ساعة على آخر مرة.
     * كله صامت: أي خطأ أو انقطاع نت = مفيش شريط ومفيش رسالة.
     */
    static void refresh(final Activity a, final View bar) {
        if (a == null || bar == null) return;
        final SharedPreferences p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        final int installed = installedVersion(a);
        if (installed <= 0) return;

        show(a, p, bar, installed, p.getInt(K_LATEST, 0));

        long now = System.currentTimeMillis();
        if (now - p.getLong(K_CHECKED_AT, 0) < DAY_MS) return;
        if (testLoader == null && isTest()) return;   // اختبارات: مفيش طلبات شبكة حقيقية
        // بنسجّل المحاولة قبل الشبكة: مرة واحدة كل ٢٤ ساعة بالكتير، حتى لو النت كان واقف
        p.edit().putLong(K_CHECKED_AT, now).apply();

        Thread t = new Thread(() -> {
            int latest = 0;
            try {
                latest = testLoader != null ? testLoader.latestVersionCode() : fetchLatest();
            } catch (Exception ignored) {
                // مفيش نت أو الخدمة وقعت: نسكت خالص
            }
            if (latest <= 0) return;
            final int found = latest;
            p.edit().putInt(K_LATEST, found).apply();
            a.runOnUiThread(() -> show(a, p, bar, installed, found));
        });
        t.setDaemon(true);
        t.start();
    }

    private static void show(Activity a, SharedPreferences p, View bar, int installed, int latest) {
        boolean needed = latest > installed && latest != p.getInt(K_DISMISSED, 0);
        bar.setVisibility(needed ? View.VISIBLE : View.GONE);
    }

    private static boolean isTest() {
        return "robolectric".equals(android.os.Build.FINGERPRINT);
    }

    static int installedVersion(Context c) {
        if (testInstalled > 0) return testInstalled;
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /** طلب GET لملف ستاتيك، من غير أي بيانات عن الجهاز. */
    private static int fetchLatest() throws Exception {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(VERSION_URL).openConnection();
            conn.setConnectTimeout(4000);
            conn.setReadTimeout(4000);
            conn.setInstanceFollowRedirects(true);
            InputStream in = conn.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new JSONObject(new String(out.toByteArray(), "UTF-8"))
                    .optInt("versionCode", 0);
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
