package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * «من نحن»: لينك تحميل التطبيق مكتوب على الشاشة، وزرار المشاركة بيبعته في نص المشاركة.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class AppShareTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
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

    private boolean hasTextContaining(View v, String part) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && t.toString().contains(part)) return true;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                if (hasTextContaining(g.getChildAt(i), part)) return true;
            }
        }
        return false;
    }

    @Test
    public void downloadLinkIsVisibleInsideTheApp() {
        Activity a = activity();
        View about = AboutScreen.create(a);
        assertTrue("لينك التحميل مش ظاهر في «من نحن»",
                hasTextContaining(about, AboutScreen.DOWNLOAD_URL));
        assertTrue("لينك التحميل لازم يكون ملف APK",
                AboutScreen.DOWNLOAD_URL.endsWith(".apk"));
    }

    @Test
    public void privacyPageIsLinkedFromAboutAndOpensThePublishedPage() {
        Activity a = activity();
        View about = AboutScreen.create(a);

        TextView privacy = findText(about, "سياسة الخصوصية");
        assertNotNull("لينك صفحة الخصوصية مش موجود جوه التطبيق", privacy);
        assertTrue("لينك الخصوصية لازم يكون صفحة https منشورة",
                AboutScreen.PRIVACY_URL.startsWith("https://")
                        && AboutScreen.PRIVACY_URL.endsWith("/privacy.html"));

        privacy.performClick();
        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("دوسة لينك الخصوصية مافتحتش حاجة", started);
        assertEquals(Intent.ACTION_VIEW, started.getAction());
        assertNotNull(started.getData());
        assertEquals("اللينك المفتوح مش صفحة الخصوصية",
                AboutScreen.PRIVACY_URL, started.getData().toString());
    }

    @Test
    public void shareButtonSendsTheDownloadLink() {
        Activity a = activity();
        View about = AboutScreen.create(a);

        TextView share = findText(about, "مشاركة لينك التحميل");
        assertNotNull("زرار المشاركة مش موجود", share);
        share.performClick();

        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("مفيش مشاركة اتفتحت", started);
        Intent send = started;
        if (Intent.ACTION_CHOOSER.equals(started.getAction())) {
            send = started.getParcelableExtra(Intent.EXTRA_INTENT);
        }
        assertNotNull("مفيش نص بيتبعت", send);
        assertTrue("النوع مش نص", send.getType() != null && send.getType().startsWith("text/"));
        String body = send.getStringExtra(Intent.EXTRA_TEXT);
        assertNotNull(body);
        assertTrue("لينك التحميل مش في المشاركة: " + body, body.contains(AboutScreen.DOWNLOAD_URL));
        assertTrue("اسم التطبيق مش في المشاركة", body.contains("مواقيتي"));
    }
}
