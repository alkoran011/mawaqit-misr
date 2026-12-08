package com.alkoran.mawaqit;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.HeaderViewListAdapter;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONObject;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/** مشاركة الحديث كنص: بتفتح مشاركة فيها نص الحديث واسم الكتاب ورقمه. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
public class ShareTest {

    @Test
    public void sharingAHadithSendsItsTextWithItsBook() {
        MainActivity a = (MainActivity) Robolectric.buildActivity(MainActivity.class).setup().get();

        JSONObject doc = ContentUi.hadiths(a);
        JSONObject col = ContentUi.array(doc, "collections").optJSONObject(0);
        JSONObject book = ContentUi.array(col, "books").optJSONObject(0);
        assertNotNull(col);
        assertNotNull(book);

        View page = ContentScreens.hadithBookPage(a, col, book);
        ListView list = find(page, ListView.class);
        assertNotNull(list);
        HeaderViewListAdapter header = (HeaderViewListAdapter) list.getAdapter();
        BaseAdapter adapter = (BaseAdapter) header.getWrappedAdapter();
        View card = adapter.getView(0, null, list);

        TextView share = findText(card, "مشاركة");
        assertNotNull("زرار المشاركة مش موجود في كارت الحديث", share);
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
        assertTrue("نص الحديث مش في المشاركة", body.length() > 40);
        assertTrue("اسم الكتاب مش في المشاركة: " + body, body.contains(col.optString("name")));
        assertTrue("اسم التطبيق مش في المشاركة", body.contains("مواقيتي"));
    }

    private static TextView findText(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findText(g.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static <T extends View> T find(View v, Class<T> type) {
        if (type.isInstance(v)) return type.cast(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                T found = find(g.getChildAt(i), type);
                if (found != null) return found;
            }
        }
        return null;
    }
}
