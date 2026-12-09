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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** دعاء اليوم وكارت المشاركة: النص من الملف زي ما هو، والكارت بيلم نفسه جوه الإطار. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DuaShareTest {

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private void save(Bitmap bmp, String name) throws Exception {
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    /** أقل عدد بكسلات غامقة في عمود معيّن. */
    private int inkInColumn(Bitmap b, int x) {
        int n = 0;
        for (int y = 0; y < b.getHeight(); y += 2) {
            if (Color.luminance(b.getPixel(x, y)) < 0.55f) n++;
        }
        return n;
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
        List<DuaShare.Pick> all = DuaShare.cycle(a);
        assertEquals("الأبواب فيها كل الأدعية", inFile, DuaShare.all(a).size());

        Set<String> unique = new HashSet<>();
        for (DuaShare.Pick p : DuaShare.all(a)) unique.add(p.text);
        assertEquals("دورة دعاء اليوم لازم تكون نص واحد لكل دعاء",
                unique.size(), all.size());
        assertTrue("في نصوص مكررة لازم تتشال من الدورة", unique.size() < inFile);

        // الشاشة بتعرض النص بالحرف؛ الحاجة الوحيدة اللي بتتغيّر شكل الأرقام
        for (int i = 0; i < all.size(); i++) {
            DuaShare.Pick p = all.get(i);
            assertFalse("نص فاضي", p.text.trim().isEmpty());
            assertFalse("مرجع فاضي: " + p.title, p.reference.trim().isEmpty());
            TextView shown = cardText(a, p);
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
            if (Ui.arabicDigits(p.text).contentEquals(s)) return t;
            if (best == null && s.length() > 20) best = t;
        }
        assertNotNull("مفيش نص في الكارت", best);
        return best;
    }

    @Test
    public void theLongestReferenceIsWrappedInsideTheFrame() throws Exception {
        Activity a = activity();
        DuaShare.Pick longestRef = DuaShare.cycle(a).get(0);
        for (DuaShare.Pick p : DuaShare.cycle(a)) {
            if (p.reference.length() > longestRef.reference.length()) longestRef = p;
        }
        Bitmap bmp = DuaShare.card(a, longestRef.title, longestRef.text, longestRef.reference);
        assertTrue("المرجع أطول من إنه يبان في سطر واحد", longestRef.reference.length() > 60);

        // مفيش حرف بيطلع بره الإطار: الـ٣٠ بكسل اللي على كل جنب لازم يكونوا فاضيين
        int left = 0, right = 0;
        for (int x = 0; x < 30; x++) left = Math.max(left, inkInColumn(bmp, x));
        for (int x = bmp.getWidth() - 30; x < bmp.getWidth(); x++) {
            right = Math.max(right, inkInColumn(bmp, x));
        }
        assertEquals("فيه نص خارج الإطار من الشمال", 0, left);
        assertEquals("فيه نص خارج الإطار من اليمين", 0, right);
        save(bmp, "dua-card-long-reference.png");
    }

    @Test
    public void theCardGrowsWithTheTextAndStaysUnderTheCap() throws Exception {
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
        assertTrue("أطول دعاء عدّى الحد: " + big.getHeight(), big.getHeight() <= DuaShare.MAX_H);
        assertEquals("أطول دعاء لازم يبقى كارت واحد", 1,
                DuaShare.cards(a, longest.title, longest.text, longest.reference).size());
        save(big, "dua-card-long.png");
    }

    @Test
    public void aTextLongerThanTheCapIsSplitIntoTwoCards() {
        Activity a = activity();
        // أطول دعاء في الملف مكرر ٦ مرات: أطول من أي دعاء حقيقي بكتير
        DuaShare.Pick p = DuaShare.cycle(a).get(0);
        for (DuaShare.Pick q : DuaShare.cycle(a)) {
            if (q.text.length() > p.text.length()) p = q;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) sb.append(p.text).append(' ');
        String huge = sb.toString();
        assertTrue("النص التجريبي لازم يعدّي الحد",
                DuaShare.heightFor(a, huge, p.reference, 28) > DuaShare.MAX_H);

        List<Bitmap> cards = DuaShare.cards(a, p.title, huge, p.reference);
        assertTrue("النص الطويل لازم يتقسم على كذا كارت: " + cards.size(), cards.size() >= 2);
        for (Bitmap b : cards) {
            assertTrue("كارت عدّى الحد بعد التقسيم: " + b.getHeight(), b.getHeight() <= DuaShare.MAX_H);
        }
        // النص الطويل نفسه بيصغّر الخط الأول قبل ما يتقسم
        assertTrue("تصغير الخط لازم يقلّل الطول", DuaShare.heightFor(a, huge, p.reference, 52)
                > DuaShare.heightFor(a, huge, p.reference, 28));
    }

    @Test
    public void theQuranPassageIsFiledUnderQuranWithItsHadithEvidence() {
        Activity a = activity();
        JSONArray cats = ContentUi.array(ContentUi.duas(a), "categories");
        JSONObject found = null;
        String category = null;
        for (int i = 0; i < cats.length(); i++) {
            JSONObject c = cats.optJSONObject(i);
            JSONArray items = ContentUi.array(c, "items");
            for (int j = 0; j < items.length(); j++) {
                JSONObject it = items.optJSONObject(j);
                if (DuaScreen.bare(it.optString("text"))
                        .contains(DuaScreen.bare("خَلْقِ السَّمَاوَاتِ"))) {
                    found = it;
                    category = c.optString("title");
                }
            }
        }
        assertNotNull("آية آل عمران مش موجودة", found);
        assertEquals("آية قرآن لازم تبقى في باب القرآن", "أدعية من القرآن", category);
        assertTrue("دليل الحديث لازم يفضل في المرجع",
                found.optString("reference").contains("البخاري"));
        assertFalse("نص الآية مينفعش يبقى فيه سطر مرجع جواه",
                found.optString("text").contains("سورة آل عمران"));
    }

    @Test
    public void noTextMixesFeminineAndMasculineAddress() throws Exception {
        Activity a = activity();
        // نفس الغلطة ممكن تكون في الأدعية أو في الأذكار، فبنتأكد من الملفين
        for (String file : new String[]{"content/duas.json", "content/adhkar.json"}) {
            JSONObject root = new JSONObject(ContentUi.read(a, file));
            List<String> bad = new ArrayList<>();
            scan(root, bad);
            assertTrue("ضمير مؤنث ومذكر في نفس النص في " + file + ": " + bad, bad.isEmpty());
        }
    }

    private void scan(Object node, List<String> bad) {
        if (node instanceof JSONObject) {
            JSONObject o = (JSONObject) node;
            for (java.util.Iterator<String> it = o.keys(); it.hasNext(); ) {
                scan(o.opt(it.next()), bad);
            }
        } else if (node instanceof JSONArray) {
            JSONArray arr = (JSONArray) node;
            for (int i = 0; i < arr.length(); i++) scan(arr.opt(i), bad);
        } else if (node instanceof String) {
            String s = (String) node;
            if (s.contains("قبرها") && (s.contains("تجعله") || s.contains("قبره"))) {
                bad.add(s.substring(0, Math.min(60, s.length())));
            }
        }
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
        String counter = Ui.arabicDigits((p.index + 1) + " من " + p.total);
        for (TextView t : all) {
            if (Ui.arabicDigits(p.text).contentEquals(t.getText())) found = true;
        }
        assertTrue("نص دعاء اليوم مش معروض", found);
        assertTrue("عداد دعاء اليوم مش ظاهر: " + counter, labels.contains(counter));
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
