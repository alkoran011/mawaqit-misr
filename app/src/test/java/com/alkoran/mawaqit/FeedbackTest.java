package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/** «رأيك»: النوع والنص والزر، وبيشتغل من غير نت من غير ما يعلّق. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FeedbackTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private TextView find(View v, String text) {
        List<TextView> all = new ArrayList<>();
        collect(v, all);
        for (TextView t : all) if (t.getText() != null && t.getText().toString().equals(text)) return t;
        return null;
    }

    @Test
    public void theFeedbackScreenWorksWithNoNetwork() {
        Activity a = activity();
        // من غير نت: الجهاز مفصول
        ConnectivityManager net = (ConnectivityManager) a.getSystemService(Context.CONNECTIVITY_SERVICE);
        Shadows.shadowOf(net).setActiveNetworkInfo(null);
        View page = FeedbackScreen.create(a);

        assertNotNull("نوع الرسالة: اقتراح", find(page, "اقتراح"));
        assertNotNull("نوع الرسالة: مشكلة", find(page, "مشكلة"));
        assertNotNull("زر الفورم", find(page, "افتح الفورم وابعت"));
        assertNotNull("زر النسخ", find(page, "انسخ النص بس"));

        EditText text = null;
        List<TextView> all = new ArrayList<>();
        collect(page, all);
        for (TextView t : all) if (t instanceof EditText) text = (EditText) t;
        assertNotNull("خانة الرسالة مش موجودة", text);
        text.setText("اقتراح: ياريت وقت الصلاة يبان في شاشة القفل");

        TextView open = find(page, "افتح الفورم وابعت");
        assertNotNull(open);
        open.performClick();

        boolean said = false;
        List<TextView> after = new ArrayList<>();
        collect(page, after);
        for (TextView t : after) {
            String s = t.getText() == null ? "" : t.getText().toString();
            if (s.contains("محتاج نت") || s.contains("الفورم لسه مش متاح")) said = true;
        }
        assertTrue("الزرار ما قالش إنه محتاج نت", said);

        ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
        assertNotNull(cm);
        assertNotNull("النص ما اتنسخش", cm.getPrimaryClip());
        assertTrue(cm.getPrimaryClip().getItemAt(0).getText().toString().contains("اقتراح"));
    }

    @Test
    public void theFeedbackCellIsOnTheHomeGrid() {
        Activity a = activity();
        View root = a.findViewById(android.R.id.content);
        assertNotNull("خلية «رأيك» مش على الرئيسية", find(root, "رأيك"));
        assertTrue("لينك الفورم مش متظبط",
                FeedbackScreen.FEEDBACK_FORM_URL.startsWith("https://docs.google.com/forms/"));
        assertTrue("لينك الفورم مش لينك عرض",
                FeedbackScreen.FEEDBACK_FORM_URL.endsWith("/viewform"));
        assertNotNull("السطر اللي بيشرح الفورم مش موجود",
                find(root, "اكتب اقتراحك أو المشكلة وهتوصلنا على طول"));
    }

    @Test
    public void withNetworkTheFormOpensInTheExternalBrowser() {
        Activity a = activity();
        View page = FeedbackScreen.create(a);

        EditText text = null;
        List<TextView> all = new ArrayList<>();
        collect(page, all);
        for (TextView t : all) if (t instanceof EditText) text = (EditText) t;
        assertNotNull("خانة الرسالة مش موجودة", text);
        text.setText("اقتراح: ياريت خط المصحف يبقى أكبر شوية");

        TextView open = find(page, "افتح الفورم وابعت");
        assertNotNull(open);
        open.performClick();

        Intent started = Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("الفورم ما اتفتحش", started);
        assertEquals("الفورم لازم يتفتح في المتصفح بره التطبيق", Intent.ACTION_VIEW, started.getAction());
        assertNotNull(started.getData());
        assertEquals("اللينك اللي اتفتح مش هو لينك الفورم",
                FeedbackScreen.FEEDBACK_FORM_URL, started.getData().toString());
    }

}
