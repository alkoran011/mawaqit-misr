package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * اسم التطبيق الظاهر «مواقيتي» في كل مكان، ومفيش أي أثر للأسماء اللي اتجربت قبله،
 * وكارت معنى الاسم والآية اتشال من «عن التطبيق» بقرار صاحب التطبيق.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RenameTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private static void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test
    public void theVisibleNameIsMawaqityEverywhere() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals("اسم اللابل تحت الأيقونة", "مواقيتي", a.getString(R.string.app_name));
        assertTrue("جملة «عن التطبيق» مش بالاسم", AboutScreen.T_FREE.startsWith("مواقيتي"));

        View about = AboutScreen.create(a);
        about.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        about.layout(0, 0, W, H);
        List<TextView> views = new ArrayList<>();
        collect(about, views);
        StringBuilder all = new StringBuilder();
        for (TextView t : views) all.append(String.valueOf(t.getText())).append('\n');
        String text = all.toString();

        assertFalse("لسه فيه اسم قديم", text.contains("مصابيحي") || text.contains("مصابيح»"));
        assertFalse("كارت معنى الاسم والآية لسه في الشاشة", text.contains("سورة فصلت"));
        assertTrue("جملة المجانية مش ظاهرة", text.contains(AboutScreen.T_FREE));
    }
}
