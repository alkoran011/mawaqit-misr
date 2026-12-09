package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** دعاء اليوم وكارت المشاركة: النص من الملف زي ما هو، والكارت صورة بتتشارك. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DuaShareTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    @Test
    public void theDailyDuaIsStableForADayAndMovesTheNextDay() {
        Activity a = activity();
        List<DuaShare.Pick> all = DuaShare.cycle(a);
        assertTrue("الأدعية اتقرأت", all.size() > 300);

        long day = 20_000L;
        DuaShare.Pick first = DuaShare.ofDay(a, day);
        DuaShare.Pick again = DuaShare.ofDay(a, day);
        DuaShare.Pick tomorrow = DuaShare.ofDay(a, day + 1);

        assertEquals("نفس اليوم لازم نفس الدعاء", first.text, again.text);
        assertFalse("بكرة لازم دعاء تاني", first.text.equals(tomorrow.text));
        assertEquals("كل يوم خطوة واحدة", (first.index + 1) % all.size(), tomorrow.index);
        assertEquals(all.size(), first.total);
    }

    @Test
    public void theDuaIsShownExactlyAsItIsInTheFile() throws Exception {
        Activity a = activity();
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        int inFile = 0;
        for (int i = 0; i < cats.length(); i++) {
            inFile += ContentUi.array(cats.optJSONObject(i), "items").length();
        }
        List<DuaShare.Pick> all = DuaShare.all(a);
        assertEquals("الأبواب فيها كل الأدعية", inFile, DuaShare.all(a).size());
        java.util.Set<String> unique = new java.util.HashSet<>();
        for (DuaShare.Pick p : DuaShare.all(a)) unique.add(p.text);
        assertEquals("دورة دعاء اليوم لازم تكون نص واحد لكل دعاء",
                unique.size(), DuaShare.cycle(a).size());
        assertTrue("في نصوص مكررة لازم تتشال من الدورة", unique.size() < inFile);

        // الشاشة بتعرض النص زي ما هو بالحرف: مفيش قص ولا زيادة ولا تشكيل بيتغيّر
        for (int i = 0; i < all.size(); i++) {
            DuaShare.Pick p = all.get(i);
            assertFalse("نص فاضي", p.text.trim().isEmpty());
            assertFalse("مرجع فاضي: " + p.title, p.reference.trim().isEmpty());
            TextView shown = cardText(a, p);
            // الكلام بالحرف من الملف؛ الحاجة الوحيدة اللي بتتغيّر هي شكل الأرقام (١٩٠ بدل 190)
            assertEquals("النص اتغيّر وقت العرض (دعاء " + (i + 1) + ")",
                    Ui.arabicDigits(p.text), String.valueOf(shown.getText()));
        }
    }

    /** نص الدعاء جوه كارت الأدعية زي ما الشاشة بترسمه. */
    private TextView cardText(Activity a, DuaShare.Pick p) {
        android.widget.FrameLayout host = new android.widget.FrameLayout(a);
        View card = DuaScreen.duaCard(a, p.text, p.reference, p.title, host);
        List<TextView> all = new ArrayList<>();
        collect(card, all);
        TextView best = null;
        for (TextView t : all) {
            String s = String.valueOf(t.getText());
            if (p.text.contentEquals(s)) return t;
            if (best == null && s.length() > 20) best = t;
        }
        assertNotNull("مفيش نص في الكارت", best);
        return best;
    }

    @Test
    public void theCardIsDrawnWithTheDuaOnIt() throws Exception {
        Activity a = activity();
        DuaShare.Pick p = DuaShare.ofDay(a, 20_000L);
        Bitmap bmp = DuaShare.card(a, p.title, p.text, p.reference);
        assertEquals(DuaShare.CARD_W, bmp.getWidth());
        assertTrue("الكارت قصير قوي: " + bmp.getHeight(), bmp.getHeight() >= DuaShare.MIN_H);

        // الخلفية كريمية والكلام مكتوب بجوه الإطار
        assertEquals("خلفية الكارت", DuaShare.bgColor(), bmp.getPixel(10, 10));
        int ink = 0;
        for (int y = 300; y < bmp.getHeight() - 260; y += 3) {
            for (int x = 120; x < DuaShare.CARD_W - 120; x += 3) {
                if (Color.luminance(bmp.getPixel(x, y)) < 0.35f) ink++;
            }
        }
        assertTrue("مفيش نص مرسوم في الكارت: " + ink, ink > 400);

        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "dua-card.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, "dua-card.png").length() > 5000);
    }

    @Test
    public void theCardGrowsWithTheLongestDuaAndNothingIsCut() throws Exception {
        Activity a = activity();
        List<DuaShare.Pick> all = DuaShare.cycle(a);
        DuaShare.Pick shortest = all.get(0), longest = all.get(0);
        for (DuaShare.Pick p : all) {
            if (p.text.length() < shortest.text.length()) shortest = p;
            if (p.text.length() > longest.text.length()) longest = p;
        }
        Bitmap small = DuaShare.card(a, shortest.title, shortest.text, shortest.reference);
        Bitmap big = DuaShare.card(a, longest.title, longest.text, longest.reference);
        assertTrue("الكارت مش بيطول مع الدعاء الطويل", big.getHeight() > small.getHeight());
        assertEquals("ارتفاع الكارت مش محسوب من النص", DuaShare.heightFor(a, longest.text),
                big.getHeight());

        // آخر سطر من الدعاء لازم يكون فوق سطر المرجع، مش مدفون تحته
        int lastInk = 0;
        for (int y = big.getHeight() - 260; y > 300; y--) {
            boolean row = false;
            for (int x = 120; x < DuaShare.CARD_W - 120; x += 2) {
                if (android.graphics.Color.luminance(big.getPixel(x, y)) < 0.45f) { row = true; break; }
            }
            if (row) { lastInk = y; break; }
        }
        assertTrue("مفيش نص في الكارت الطويل", lastInk > 0);
        assertTrue("نص الكارت الطويل لازم يخلص قبل سطر المرجع: " + lastInk,
                lastInk < big.getHeight() - 260);

        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, "dua-card-long.png"));
        big.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        System.out.println("CARD LONG: " + big.getWidth() + "x" + big.getHeight()
                + " text " + longest.text.length());
    }

    @Test
    public void sharingPutsARealImageUriOnTheIntent() throws Exception {
        Activity a = activity();
        DuaShare.Pick p = DuaShare.ofDay(a, 20_000L);
        DuaShare.share(a, p.title, p.text, p.reference);

        ShadowActivity shadow = Shadows.shadowOf(a);
        Intent chooser = shadow.getNextStartedActivity();
        assertNotNull("مفيش مشاركة اتفتحت", chooser);
        Intent send = chooser.getParcelableExtra(Intent.EXTRA_INTENT);
        assertNotNull(send);
        assertEquals("image/png", send.getType());
        Uri uri = send.getParcelableExtra(Intent.EXTRA_STREAM);
        assertNotNull("مفيش صورة على الـintent", uri);
        assertEquals("content", uri.getScheme());

        // والصورة اللي الرابط بيشاور عليها بتتقرا فعلاً وبتبدأ بعلامة PNG
        InputStream in = a.getContentResolver().openInputStream(uri);
        assertNotNull("الرابط مش بيتقرا", in);
        byte[] head = new byte[8];
        assertEquals(8, in.read(head));
        in.close();
        assertEquals((byte) 0x89, head[0]);
        assertEquals('P', head[1]);
        assertEquals('N', head[2]);
        assertEquals('G', head[3]);
    }

    @Test
    public void theDailyCardIsOnTopOfTheDuaScreen() throws Exception {
        Activity a = activity();
        View screen = DuaScreen.create(a);
        screen.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(2160, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, 1080, 2160);

        List<String> labels = new ArrayList<>();
        List<TextView> all = new ArrayList<>();
        collect(screen, all);
        for (TextView t : all) labels.add(String.valueOf(t.getText()));
        assertTrue("كارت دعاء اليوم مش ظاهر", labels.contains("دعاء اليوم"));

        DuaShare.Pick p = DuaShare.ofDay(a);
        boolean found = false;
        for (TextView t : all) if (p.text.contentEquals(t.getText())) found = true;
        assertTrue("نص دعاء اليوم مش معروض", found);
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
