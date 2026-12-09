package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;

import androidx.test.core.app.ApplicationProvider;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * اتجاهات الخلفية: بترسم الشاشة الحقيقية لكل اتجاه في اللايت والدارك،
 * وبتحسب تباين النص على الخلفية وتفشل البناء لو نزل تحت حد AA.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ThemeTest {

    private static final int W = 1080;
    private static final int H = 2160;

    @After
    public void backToTheCurrentLook() {
        Ui.prefs(ApplicationProvider.getApplicationContext()).edit().clear().apply();
        Ui.applyTheme(ApplicationProvider.getApplicationContext(), Ui.THEME_CURRENT, true);
    }

    private View renderHome() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        ViewGroup content = a.findViewById(android.R.id.content);
        View root = content.getChildAt(0);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        return root;
    }

    private View renderDuas() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        View v = DuaScreen.create(a);
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        return v;
    }

    private Bitmap shot(View v) {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        return bmp;
    }

    /** بيحفظ الاختيار في الإعدادات زي المستخدم بالظبط، عشان الشاشة تقراه لوحدها. */
    private void choose(int theme, boolean isDark) {
        Ui.prefs(ApplicationProvider.getApplicationContext()).edit()
                .putInt(Ui.KEY_THEME, theme)
                .putInt(Ui.KEY_MODE, isDark ? Ui.MODE_DARK : Ui.MODE_LIGHT)
                .apply();
    }

    private void pair(int theme, String name, boolean duas) throws Exception {
        choose(theme, false);
        Bitmap light = shot(duas ? renderDuas() : renderHome());
        choose(theme, true);
        Bitmap dark = shot(duas ? renderDuas() : renderHome());
        // الخلفية القديمة مالهاش وضعين (شكل واحد)، فمش بنقارن فيها
        if (theme != Ui.THEME_CURRENT) {
            assertTrue(name + ": الوضعين طلعوا نفس الشكل", differ(light, dark));
        }

        Bitmap both = Bitmap.createBitmap(W * 2 + 24, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(both);
        c.drawColor(0xFF101010);
        c.drawBitmap(light, 0, 0, null);
        c.drawBitmap(dark, W + 24, 0, null);

        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "theme-" + name + ".png"));
        both.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    @Test
    public void directionA_lightAndDark() throws Exception {
        pair(Ui.THEME_A, "A-home", false);
        pair(Ui.THEME_A, "A-duas", true);
    }

    @Test
    public void directionB_lightAndDark() throws Exception {
        pair(Ui.THEME_B, "B-home", false);
        pair(Ui.THEME_B, "B-duas", true);
    }

    @Test
    public void directionC_lightAndDark() throws Exception {
        pair(Ui.THEME_C, "C-home", false);
        pair(Ui.THEME_C, "C-duas", true);
    }

    private static boolean hasChild(ViewGroup g, Class<?> type) {
        for (int i = 0; i < g.getChildCount(); i++) {
            if (type.isInstance(g.getChildAt(i))) return true;
        }
        return false;
    }

    @Test
    public void theHomeGridHasEightCellsInThreeColumns() {
        Ui.applyTheme(ApplicationProvider.getApplicationContext(), Ui.THEME_CURRENT, true);
        View home = renderHome();
        java.util.List<View> cells = new java.util.ArrayList<>();
        collectCells(home, cells);
        assertTrue("خلايا الرئيسية " + cells.size(), cells.size() >= 8);
        int w = cells.get(0).getWidth();
        assertTrue("عرض الخلية صفر", w > 100);
        assertEquals(w, cells.get(1).getWidth(), 2);
        assertEquals(w, cells.get(2).getWidth(), 2);
        assertTrue("الخلية التانية مش جنب الأولى", cells.get(1).getLeft() >= w);
        assertTrue("العرض الكلي أكبر من الشاشة", 3 * w <= W);
    }

    private void collectCells(View v, java.util.List<View> out) {
        if (v instanceof android.widget.LinearLayout) {
            android.widget.LinearLayout l = (android.widget.LinearLayout) v;
            if (l.getOrientation() == android.widget.LinearLayout.VERTICAL
                    && hasChild(l, android.widget.ImageView.class)
                    && hasChild(l, android.widget.TextView.class)) {
                out.add(v);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectCells(g.getChildAt(i), out);
        }
    }

    private View renderSettings() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        a.showSettings();
        ViewGroup content = a.findViewById(android.R.id.content);
        View root = content.getChildAt(0);
        root.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, W, H);
        return root;
    }

    /** بيتأكد إن اللايت والدارك مش نفس الصورة (حصلت قبل كده لما الشاشة قرأت الاختيار المحفوظ). */
    private static boolean differ(Bitmap a, Bitmap b) {
        int different = 0, total = 0;
        for (int y = 0; y < H; y += 17) {
            for (int x = 0; x < W; x += 17) {
                total++;
                if (a.getPixel(x, y) != b.getPixel(x, y)) different++;
            }
        }
        return different * 100 / total >= 10;
    }

    private void save(Bitmap light, Bitmap dark, String name) throws Exception {
        Bitmap both = Bitmap.createBitmap(W * 2 + 24, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(both);
        c.drawColor(0xFF101010);
        c.drawBitmap(light, 0, 0, null);
        c.drawBitmap(dark, W + 24, 0, null);
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "theme-" + name + ".png"));
        both.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
    }

    /** الاختيار الافتراضي A، والوضع ماشي على إعداد الموبايل، واليدوي بيفضل. */
    @Test
    public void defaultIsAAndFollowsThePhone() {
        Context c = ApplicationProvider.getApplicationContext();
        Ui.prefs(c).edit().clear().apply();

        assertEquals("الاتجاه الافتراضي", Ui.THEME_A, Ui.savedTheme(c));
        assertEquals("الوضع الافتراضي تلقائي", Ui.MODE_AUTO, Ui.savedMode(c));

        Configuration cfg = new Configuration(c.getResources().getConfiguration());
        cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_YES;
        Ui.applySaved(c.createConfigurationContext(cfg));
        assertTrue("موبايل دارك لازم يبقى دارك", Ui.dark);
        assertEquals("الافتراضي A", Ui.THEME_A, Ui.theme);

        cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_NO;
        Ui.applySaved(c.createConfigurationContext(cfg));
        assertTrue("موبايل لايت لازم يبقى لايت", !Ui.dark);

        Ui.setMode(c, Ui.MODE_DARK);
        Ui.applySaved(c.createConfigurationContext(cfg));
        assertTrue("الاختيار اليدوي الدارك بيفضل فوق إعداد الموبايل", Ui.dark);

        Ui.setMode(c, Ui.MODE_LIGHT);
        cfg.uiMode = (cfg.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_YES;
        Ui.applySaved(c.createConfigurationContext(cfg));
        assertTrue("الاختيار اليدوي اللايت بيفضل فوق إعداد الموبايل", !Ui.dark);

        Ui.setTheme(c, Ui.THEME_CURRENT);
        assertEquals("الخلفية القديمة تفضل متاحة", Ui.THEME_CURRENT, Ui.savedTheme(c));
        Ui.applySaved(c);
        assertEquals(Ui.THEME_CURRENT, Ui.theme);

        Ui.prefs(c).edit().clear().apply();
        Ui.applySaved(c);
        assertEquals("بعد المسح يرجع لـ A", Ui.THEME_A, Ui.theme);
    }

    /** شاشة الإعدادات بالاتجاه A في الوضعين. */
    @Test
    public void settingsPageWithA() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        Ui.prefs(c).edit().putInt(Ui.KEY_THEME, Ui.THEME_A)
                .putInt(Ui.KEY_MODE, Ui.MODE_LIGHT).apply();
        Bitmap light = shot(renderSettings());
        Ui.prefs(c).edit().putInt(Ui.KEY_MODE, Ui.MODE_DARK).apply();
        Bitmap dark = shot(renderSettings());
        assertTrue("settings: الوضعين طلعوا نفس الشكل", differ(light, dark));
        save(light, dark, "A-settings");
        Ui.prefs(c).edit().clear().apply();
    }

    // ------------------------------------------------- ألوان النظام والتفاعل

    private int accentOf(MainActivity a) {
        android.util.TypedValue tv = new android.util.TypedValue();
        assertTrue("مفيش colorAccent في الثيم", a.getTheme().resolveAttribute(android.R.attr.colorAccent, tv, true));
        return tv.data;
    }

    private void collectSwitchColours(View v, java.util.List<Integer> out) {
        if (v instanceof android.widget.Switch) {
            android.widget.Switch sw = (android.widget.Switch) v;
            if (sw.getThumbTintList() != null) out.add(sw.getThumbTintList().getDefaultColor());
            if (sw.getTrackTintList() != null) out.add(sw.getTrackTintList().getDefaultColor());
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectSwitchColours(g.getChildAt(i), out);
        }
    }

    private MainActivity buildWith(boolean dark) {
        choose(Ui.THEME_A, dark);
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    /** كل عنصر تفاعل بيلوّن بأكسنت A، ومفيش أي لون من ألوان النظام الافتراضية. */
    @Test
    public void interactionColoursAreAllFromA() {
        final int[] forbidden = {0xFF00BFA5, 0xFF009688, 0xFF6200EE, 0xFF3F51B5, 0xFF2196F3,
                0xFF00BCD4, 0xFF03A9F4, 0xFF1DE9B6};
        for (boolean dark : new boolean[]{false, true}) {
            MainActivity a = buildWith(dark);
            String mode = dark ? "دارك" : "لايت";

            assertEquals("أكسنت " + mode, Ui.GOLD, accentOf(a));

            View root = a.findViewById(android.R.id.content);
            java.util.List<Integer> colours = new java.util.ArrayList<>();
            collectSwitchColours(root, colours);
            assertTrue("مفيش سويتشات في الإعدادات", colours.size() >= 2);
            for (int c : colours) {
                assertTrue(mode + ": سويتش بلون بره البالِت " + Integer.toHexString(c),
                        c == Ui.SWITCH_THUMB || c == Ui.SWITCH_TRACK_ON
                                || c == Ui.SWITCH_TRACK_OFF);
                for (int bad : forbidden) {
                    assertTrue(mode + ": رجع لون نظام " + Integer.toHexString(bad), c != bad);
                }
            }
            assertEquals("لون الـripple " + mode, (Ui.GOLD & 0x00FFFFFF) | 0x33000000, Ui.rippleColor());
            // تراك السويتش لازم يبان على الكارت: فرق ٣:١ على الأقل
            assertTrue(mode + ": تراك السويتش المفتوح مش باين على الكارت",
                    contrast(Ui.SWITCH_TRACK_ON, Ui.CARD) >= 3.0);
            assertTrue(mode + ": تراك السويتش المقفول مش باين على الكارت",
                    contrast(Ui.SWITCH_TRACK_OFF, Ui.CARD) >= 3.0);
        }
    }

    /** نسبة التباين بين لونين (WCAG). */
    private static double contrast(int a, int b) {
        double la = lum(a), lb = lum(b);
        double hi = Math.max(la, lb), lo = Math.min(la, lb);
        return (hi + 0.05) / (lo + 0.05);
    }

    private static double lum(int c) {
        double[] ch = new double[3];
        int[] v = {(c >> 16) & 0xFF, (c >> 8) & 0xFF, c & 0xFF};
        for (int i = 0; i < 3; i++) {
            double s = v[i] / 255.0;
            ch[i] = s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * ch[0] + 0.7152 * ch[1] + 0.0722 * ch[2];
    }

    @Test
    public void theCurrentLookStaysAvailable() throws Exception { pair(Ui.THEME_CURRENT, "current-home", false); }

    // ------------------------------------------------------------------ التباين

    private static double channel(double v) {
        v /= 255.0;
        return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    static double luminance(int color) {
        return 0.2126 * channel((color >> 16) & 0xFF)
                + 0.7152 * channel((color >> 8) & 0xFF)
                + 0.0722 * channel(color & 0xFF);
    }

    static double contrast(int a, int b) {
        double la = luminance(a), lb = luminance(b);
        double hi = Math.max(la, lb), lo = Math.min(la, lb);
        return (hi + 0.05) / (lo + 0.05);
    }

    @Test
    public void everyDirectionPassesAA() {
        int[] themes = {Ui.THEME_CURRENT, Ui.THEME_A, Ui.THEME_B, Ui.THEME_C};
        String[] names = {"الحالي", "أ", "ب", "ج"};
        StringBuilder report = new StringBuilder("\nتباين الاتجاهات:\n");
        for (int i = 0; i < themes.length; i++) {
            for (boolean isDark : new boolean[]{false, true}) {
                Ui.applyTheme(ApplicationProvider.getApplicationContext(), themes[i], isDark);
                double body = contrast(Ui.TEXT, Ui.BG);
                double muted = contrast(Ui.MUTED, Ui.BG);
                double gold = contrast(Ui.GOLD, Ui.BG);
                double onCard = contrast(Ui.TEXT, Ui.CARD);
                double mutedCard = contrast(Ui.MUTED, Ui.CARD);
                double goldCard = contrast(Ui.GOLD, Ui.CARD);
                report.append(String.format(
                        "%s %s: نص %.2f | ثانوي %.2f | ذهبي %.2f | على الكارت نص %.2f ثانوي %.2f ذهبي %.2f%n",
                        names[i], isDark ? "دارك" : "لايت", body, muted, gold, onCard, mutedCard, goldCard));
                assertTrue(names[i] + " نص تحت 4.5", body >= 4.5);
                assertTrue(names[i] + " نص ثانوي تحت 4.5", muted >= 4.5);
                // الذهبي بيتكتب بيه نص صغير (صدقة جارية، التاريخ الهجري) فمحتاج 4.5 زي أي نص عادي
                assertTrue(names[i] + " ذهبي تحت 4.5", gold >= 4.5);
                assertTrue(names[i] + " نص على الكارت تحت 4.5", onCard >= 4.5);
                assertTrue(names[i] + " ثانوي على الكارت تحت 4.5", mutedCard >= 4.5);
                assertTrue(names[i] + " ذهبي على الكارت تحت 4.5", goldCard >= 4.5);
            }
        }
        System.out.println(report);
    }
}
