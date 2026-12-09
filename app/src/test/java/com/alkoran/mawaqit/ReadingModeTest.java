package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * وضع القراءة: بيوسّع تباعد السطور فعلًا، وبيحوّل الشاشة لورقة سادة من غير نقش
 * ولا تدرّج، وبيتحفظ، ومتاح من الإعدادات ومن شاشات النصوص.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReadingModeTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @After
    public void resetMode() {
        // الاختبارات التانية بتشتغل على نفس الحالة الساكنة
        Activity a = activity();
        TextSize.setReading(a, false);
        TextSize.set(a, 1f);
        Ui.applyTheme(a, Ui.THEME_CURRENT, true);
        Ui.applyWallpaper(a, -1);
    }

    @Test
    public void theDuaTextGetsWiderLineSpacing() {
        Activity a = activity();
        TextSize.set(a, 1f);
        TextSize.setReading(a, false);
        String text = longDua();

        int[] off = measure(DuaScreen.duaCard(a, text, "صحيح مسلم ٤/٢٠٨٨", "", new FrameLayout(a)), 900);

        TextSize.setReading(a, true);
        int[] on = measure(DuaScreen.duaCard(a, text, "صحيح مسلم ٤/٢٠٨٨", "", new FrameLayout(a)), 900);

        assertTrue("النص ما اتقسمش لسطور، الاختبار مش بيقيس حاجة", off[0] >= 3);
        assertEquals("عدد السطور اتغير، يبقى المقارنة مش عادلة", off[0], on[0]);
        assertTrue("تباعد السطور ما اتوسعش في وضع القراءة: " + off[1] + " ← " + on[1],
                on[1] > off[1] + 10);
    }

    @Test
    public void readingModeTurnsThePageIntoPlainPaper() throws Exception {
        Activity a = activity();
        Ui.applyWallpaper(a, -1);
        Ui.applyTheme(a, Ui.THEME_B, true);   // خلفية بتتدرّج من فوق لتحت

        TextSize.setReading(a, false);
        Bitmap busy = render(page(a), 1080, 1920);
        int top = busy.getPixel(3, 3);
        int bottom = busy.getPixel(3, busy.getHeight() - 3);
        assertNotEquals("خلفية الشاشة العادية لازم تتدرّج", top, bottom);

        TextSize.setReading(a, true);
        Bitmap flat = render(page(a), 1080, 1920);
        assertEquals("وضع القراءة لازم يخلي الخلفية سادة من فوق", Ui.BG, flat.getPixel(3, 3));
        assertEquals("وضع القراءة لازم يخلي الخلفية سادة من تحت",
                Ui.BG, flat.getPixel(3, flat.getHeight() - 3));
        save(flat, "reading-mode-on.png");
        save(busy, "reading-mode-off.png");
    }

    /** الثيم الفاتح (الافتراضي): صورة قبل وبعد، وفرق تباعد السطور بالبكسل مطبوع في اللوج. */
    @Test
    public void theLightThemeShowsTheDifferenceByEye() throws Exception {
        Activity a = activity();
        Ui.setMode(a, Ui.MODE_LIGHT);
        Ui.applyWallpaper(a, -1);
        TextSize.set(a, 1f);

        TextSize.setReading(a, false);
        int[] off = measure(DuaScreen.duaCard(a, longDua(), "صحيح مسلم ٤/٢٠٨٨", "",
                new FrameLayout(a)), 900);
        save(render(page(a), 1080, 1920), "reading-light-off.png");

        TextSize.setReading(a, true);
        int[] on = measure(DuaScreen.duaCard(a, longDua(), "صحيح مسلم ٤/٢٠٨٨", "",
                new FrameLayout(a)), 900);
        save(render(page(a), 1080, 1920), "reading-light-on.png");

        int gaps = Math.max(1, off[0] - 1);
        float perGap = (on[1] - off[1]) / (float) gaps;
        System.out.println("READING_SPACING lines=" + off[0] + " heightOff=" + off[1]
                + " heightOn=" + on[1] + " deltaPerGapPx=" + perGap);
        assertTrue("عدد السطور اتغير", off[0] == on[0]);
        assertTrue("الفرق في الثيم الفاتح لازم يبان: " + perGap + "px لكل سطر", perGap >= 10f);
    }

    @Test
    public void theReadingChipFlipsItSavesItAndTellsTheScreen() {
        Activity a = activity();
        TextSize.setReading(a, false);
        final boolean[] told = {false};
        View row = TextSize.chips(a, () -> told[0] = true);
        TextView chip = findText(row, "وضع القراءة");
        assertNotNull("زرار «وضع القراءة» مش موجود", chip);

        chip.performClick();
        assertTrue("وضع القراءة ما اتفتحش", TextSize.reading(a));
        assertTrue("الشاشة ما اتبلّغتش بالتغيير", told[0]);

        chip.performClick();
        assertFalse("وضع القراءة ما اتقفلش", TextSize.reading(a));
    }

    @Test
    public void theSettingIsInTheSettingsScreen() {
        Activity a = activity();
        ((MainActivity) a).showSettings();
        View root = a.findViewById(android.R.id.content);
        assertNotNull("شريط حجم النص ووضع القراءة مش في الإعدادات",
                findText(root, "وضع القراءة"));
        assertNotNull("أزرار حجم الخط مش في الإعدادات", findText(root, "حجم الخط"));
    }

    // ------------------------------------------------------------------ helpers

    private static String longDua() {
        return "اللهم اجعل قبره روضة من رياض الجنة ولا تجعله حفرة من حفر النار، "
                + "وارزقه من النعيم ما لا عين رأت ولا أذن سمعت، واغفر له وارحمه وعافه واعف عنه.";
    }

    /** صفحة أذكار فيها نصوص طويلة، عشان نقيس الخلفية والنص. */
    private static View page(Activity a) {
        JSONObject doc = ContentUi.adhkar(a);
        JSONObject sec = null;
        for (int i = 0; i < ContentUi.visibleSections(doc).length(); i++) {
            JSONObject s = ContentUi.visibleSections(doc).optJSONObject(i);
            if (s != null && "morning".equals(s.optString("id"))) sec = s;
        }
        if (sec == null) sec = ContentUi.visibleSections(doc).optJSONObject(0);
        assertNotNull(sec);
        return ContentScreens.sectionView(a, sec);
    }

    /** أطول نص في الكارت: عدد سطوره وطوله بالبكسل بعد قياس حقيقي. */
    private static int[] measure(View card, int width) {
        TextView longest = longestText(card);
        assertNotNull("مفيش نص في الكارت", longest);
        card.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        card.layout(0, 0, card.getMeasuredWidth(), card.getMeasuredHeight());
        assertTrue("النص ما اتقاسش", longest.getWidth() > 0);
        return new int[]{longest.getLineCount(), longest.getHeight()};
    }

    private static void save(Bitmap bmp, String name) throws Exception {
        java.io.File dir = new java.io.File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        java.io.FileOutputStream out = new java.io.FileOutputStream(new java.io.File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new java.io.File(dir, name).length() > 5000);
    }

    private static Bitmap render(View page, int w, int h) {
        page.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        page.draw(c);
        return bmp;
    }

    private static TextView longestText(View v) {
        final TextView[] best = {null};
        walk(v, view -> {
            if (!(view instanceof TextView)) return;
            TextView t = (TextView) view;
            if (t.getText() == null) return;
            if (best[0] == null || t.getText().length() > best[0].getText().length()) best[0] = t;
        });
        return best[0];
    }

    private static TextView findText(View v, String want) {
        final TextView[] found = {null};
        walk(v, view -> {
            if (found[0] != null || !(view instanceof TextView)) return;
            TextView t = (TextView) view;
            if (t.getText() != null && t.getText().toString().contains(want)) found[0] = t;
        });
        return found[0];
    }

    private interface Visit { void on(View v); }

    private static void walk(View v, Visit visit) {
        visit.on(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), visit);
        }
    }
}
