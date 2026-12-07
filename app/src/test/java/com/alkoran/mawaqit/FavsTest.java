package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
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
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/** المفضلة: حفظ حديث من الكارت، وظهوره في صفحة المفضلة، وإزالته. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FavsTest {

    private static final int W = 1080, H = 2160;

    private Activity activity() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        PrayerScheduler.prefs(a).edit().putString("favs", "").apply();
        return a;
    }

    @Test
    public void savingAHadithShowsItInTheFavoritesPage() throws Exception {
        Activity a = activity();
        JSONObject doc = ContentUi.hadiths(a);
        JSONObject col = ContentUi.array(doc, "collections").optJSONObject(0);
        JSONObject book = ContentUi.array(col, "books").optJSONObject(0);
        View page = ContentScreens.hadithBookPage(a, col, book);
        ListView list = find(page, ListView.class);
        HeaderViewListAdapter header = (HeaderViewListAdapter) list.getAdapter();
        BaseAdapter adapter = (BaseAdapter) header.getWrappedAdapter();
        View card = adapter.getView(0, null, list);

        TextView save = findText(card, "حفظ");
        assertNotNull("زرار الحفظ مش موجود", save);
        save.performClick();
        assertEquals("الحديث ما اتحفظش", 1, Favs.all(a).size());
        assertEquals("علامة الحفظ ما اتغيرتش", "محفوظ ✓", save.getText().toString());

        View favs = ContentScreens.favoritesPage(a);
        List<HadithRepo.Item> items = HadithRepo.ofBook(a, col.optString("id"), book.optInt("n"));
        String first = items.get(0).text;
        assertNotNull("الحديث المحفوظ مش ظاهر في صفحة المفضلة",
                findContaining(favs, first.substring(0, Math.min(25, first.length()))));

        shot(favs, "favorites.png");

        TextView remove = findText(favs, "إزالة من المفضلة");
        assertNotNull("زرار الإزالة مش موجود", remove);
        remove.performClick();
        assertTrue("الإزالة ما نفعش", Favs.all(a).isEmpty());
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

    private static TextView findContaining(View v, String part) {
        if (v instanceof TextView && ((TextView) v).getText().toString().contains(part)) {
            return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findContaining(g.getChildAt(i), part);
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
