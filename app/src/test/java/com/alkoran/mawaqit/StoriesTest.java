package com.alkoran.mawaqit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * قصص القرآن: آيات المصحف نفسها مجموعة بترتيب القصة، كل آية بنصها ومرجعها،
 * من غير أي سرد مكتوب من عندنا.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class StoriesTest {

    private static final int W = 1080;
    private static final int H = 2160;

    private Activity activity() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private View layout(View v) {
        v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, W, H);
        return v;
    }

    private void shot(View v, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bmp));
        File dir = new File("build/screenshots");
        assertTrue(dir.exists() || dir.mkdirs());
        FileOutputStream out = new FileOutputStream(new File(dir, name));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        out.close();
        assertTrue(new File(dir, name).length() > 5000);
    }

    private void collect(View v, List<TextView> out) {
        if (v instanceof TextView) out.add((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    @Test
    public void everyStoryIsBuiltFromQuranVersesOnly() {
        Activity a = activity();
        JSONArray stories = ContentUi.array(ContentUi.stories(a), "stories");
        assertTrue("عدد القصص " + stories.length(), stories.length() >= 20);

        Set<String> ids = new HashSet<>();
        int verses = 0;
        for (int i = 0; i < stories.length(); i++) {
            JSONObject st = stories.optJSONObject(i);
            assertNotNull(st);
            assertTrue("قصة من غير معرّف", ids.add(st.optString("id")));
            assertTrue("قصة من غير عنوان", st.optString("title").length() > 0);

            JSONArray vs = ContentUi.array(st, "verses");
            assertTrue(st.optString("id") + " من غير آيات", vs.length() > 0);
            for (int j = 0; j < vs.length(); j++) {
                JSONObject v = vs.optJSONObject(j);
                assertNotNull(v);
                assertTrue("آية من غير نص", v.optString("text").trim().length() > 0);
                assertTrue("آية من غير رقم سورة", v.optInt("surah", 0) >= 1 && v.optInt("surah", 0) <= 114);
                assertTrue("آية من غير رقم", v.optInt("ayah", 0) >= 1);
                String ref = v.optString("ref");
                assertTrue("مرجع غلط: " + ref, ref.startsWith("سورة ") && ref.contains("الآية"));
                // الأرقام في المرجع عربية
                for (int k = 0; k < ref.length(); k++) {
                    assertTrue("رقم إنجليزي في مرجع الآية: " + ref, !(ref.charAt(k) >= '0' && ref.charAt(k) <= '9'));
                }
                verses++;
            }
        }
        assertTrue("إجمالي الآيات " + verses, verses >= 350);
    }

    @Test
    public void storiesListAndOneStoryRender() throws Exception {
        Activity a = activity();
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setBackgroundColor(Ui.BG);
        list.setPadding(Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12), Ui.dp(a, 12));
        android.widget.BaseAdapter adapter = ContentScreens.storiesAdapter(a, new android.widget.FrameLayout(a));
        for (int i = 0; i < 5; i++) list.addView(adapter.getView(i, null, null));
        shot(layout(list), "stories-list.png");

        JSONArray stories = ContentUi.array(ContentUi.stories(a), "stories");
        JSONObject kahf = null;
        for (int i = 0; i < stories.length(); i++) {
            JSONObject st = stories.optJSONObject(i);
            if (st != null && "kahf".equals(st.optString("id"))) kahf = st;
        }
        assertNotNull("قصة أصحاب الكهف مش موجودة", kahf);
        View page = layout(ContentScreens.storyPage(a, kahf));
        List<TextView> texts = new ArrayList<>();
        collect(page, texts);
        boolean found = false;
        for (TextView t : texts) if ("أصحاب الكهف".contentEquals(t.getText())) found = true;
        assertTrue("عنوان القصة مش ظاهر", found);
        shot(page, "story-kahf.png");
    }

    @Test
    public void storiesAreSixSectionsAndEveryTextStoryHasItsSource() throws Exception {
        Activity a = activity();
        JSONArray sections = ContentUi.array(ContentUi.storiesSections(a), "sections");
        assertEquals("عدد أقسام القصص", 6, sections.length());
        int textStories = 0;
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            JSONArray list = ContentUi.array(sec, "stories");
            assertTrue("قسم فاضي: " + sec.optString("title"), list.length() > 0);
            for (int k = 0; k < list.length(); k++) {
                JSONObject st = list.optJSONObject(k);
                if (st.optBoolean("quran")) continue;
                textStories++;
                assertTrue("نص قصير: " + st.optString("title"), st.optString("text").length() > 300);
                assertTrue("مصدر ناقص: " + st.optString("title"), st.optString("source").length() > 5);
                assertTrue("رابط المصدر ناقص",
                        st.optString("source_url").startsWith("https://ar.wikisource.org/wiki/"));
                assertTrue("ترخيص ناقص", st.optString("licence").length() > 10);
            }
        }
        assertTrue("قصص نصية قليلة: " + textStories, textStories >= 6);

        View page = ContentScreens.storiesSectionsPage(a);
        FrameLayout frame = new FrameLayout(a);
        frame.addView(page, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(frame);
        for (String title : new String[]{"الأنبياء", "السيرة", "الصحابة", "التابعين",
                "أحداث إسلامية", "قصص قصيرة للأطفال"}) {
            assertNotNull("قسم مش ظاهر: " + title, findTextIn(frame, title));
        }
        shot(frame, "stories-sections.png");

        JSONObject seerah = sections.optJSONObject(1);
        JSONObject story = ContentUi.array(seerah, "stories").optJSONObject(0);
        View sp = ContentScreens.storyTextPage(a, story);
        FrameLayout sf = new FrameLayout(a);
        sf.addView(sp, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(sf);
        assertNotNull("سطر المصدر مش ظاهر", findContaining(sf, "المصدر: البداية والنهاية"));
        assertNotNull("رابط المصدر مش ظاهر", findContaining(sf, "ar.wikisource.org"));
        assertNotNull("نص القصة مش ظاهر", findContaining(sf, "أبرهة"));
        shot(sf, "story-top.png");
        ScrollView sc = findScroller(sf);
        assertNotNull("مفيش تمرير في صفحة القصة", sc);
        sc.scrollTo(0, 100000);
        sf.invalidate();
        shot(sf, "story-source.png");
    }

    /** السيرة: ١٢ بابًا بنصها من «زاد المعاد»، كل باب بمصدره وترخيصه. */
    @Test
    public void seerahHasTwelveChaptersFromZadAlMaad() throws Exception {
        Activity a = activity();
        JSONArray sections = ContentUi.array(ContentUi.storiesSections(a), "sections");
        JSONObject seerah = null;
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            if ("seerah".contentEquals(sec.optString("id"))) seerah = sec;
        }
        assertNotNull("قسم السيرة مش موجود", seerah);
        JSONArray list = ContentUi.array(seerah, "stories");
        assertTrue("أبواب السيرة قليلة: " + list.length(), list.length() >= 12);
        JSONObject azwaj = null;
        for (int i = 0; i < list.length(); i++) {
            JSONObject st = list.optJSONObject(i);
            assertTrue("باب من غير نص: " + st.optString("title"), st.optString("text").length() > 300);
            assertTrue("باب من غير مصدر: " + st.optString("title"), st.optString("source").length() > 5);
            assertTrue("باب من غير ترخيص: " + st.optString("title"), st.optString("licence").length() > 10);
            assertTrue("باب من غير رقم عربي: " + st.optString("title"), !st.optString("title").matches(".*[0-9].*"));
            if ("azwaj".contentEquals(st.optString("id"))) azwaj = st;
        }
        assertNotNull("باب أمهات المؤمنين مش موجود", azwaj);

        View secPage = ContentScreens.storySectionPage(a, seerah);
        FrameLayout frame = new FrameLayout(a);
        frame.addView(secPage, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(frame);
        assertNotNull("باب النسب مش ظاهر في القايمة", findContaining(frame, "نسب النبي"));
        shot(frame, "seerah-section.png");

        View sp = ContentScreens.storyTextPage(a, azwaj);
        FrameLayout sf = new FrameLayout(a);
        sf.addView(sp, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(sf);
        assertNotNull("عنوان الباب مش ظاهر", findContaining(sf, "أمهات المؤمنين"));
        assertNotNull("نص الباب مش ظاهر", findContaining(sf, "خديجة"));
        ScrollView sc = findScroller(sf);
        assertNotNull("مفيش تمرير في صفحة الباب", sc);
        sc.scrollTo(0, 100000);
        sf.invalidate();
        assertNotNull("مصدر زاد المعاد مش ظاهر", findContaining(sf, "زاد المعاد"));
        shot(sf, "seerah-azwaj-source.png");
    }

    /** الصحابة والتابعين: تراجم بنصها من «سير أعلام النبلاء»، كل واحدة بمصدرها وترخيصها. */
    @Test
    public void sahabaAndTabiinHaveTheirBiographiesWithSources() throws Exception {
        Activity a = activity();
        JSONArray sections = ContentUi.array(ContentUi.storiesSections(a), "sections");
        int sahaba = -1, tabiin = -1;
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            String id = sec.optString("id");
            if ("sahaba".contentEquals(id)) sahaba = ContentUi.array(sec, "stories").length();
            if ("tabiin".contentEquals(id)) tabiin = ContentUi.array(sec, "stories").length();
            if (!"sahaba".contentEquals(id) && !"tabiin".contentEquals(id)) continue;
            JSONArray list = ContentUi.array(sec, "stories");
            for (int k = 0; k < list.length(); k++) {
                JSONObject st = list.optJSONObject(k);
                assertTrue("ترجمة من غير نص: " + st.optString("title"), st.optString("text").length() > 300);
                assertTrue("ترجمة من غير مصدر: " + st.optString("title"), st.optString("source").contains("سير أعلام النبلاء"));
                assertTrue("رابط ناقص: " + st.optString("title"),
                        st.optString("source_url").startsWith("https://ar.wikisource.org/wiki/"));
                assertTrue("ترخيص ناقص: " + st.optString("title"), st.optString("licence").length() > 10);
            }
        }
        assertTrue("الصحابة قليلين: " + sahaba, sahaba >= 13);
        assertTrue("التابعين قليلين: " + tabiin, tabiin >= 7);
        JSONObject first = ContentUi.array(sections.optJSONObject(2), "stories").optJSONObject(1);
        View sp = ContentScreens.storyTextPage(a, first);
        FrameLayout sf = new FrameLayout(a);
        sf.addView(sp, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(sf);
        assertNotNull("نص الترجمة مش ظاهر", findContaining(sf, "سلمان"));
        shot(sf, "sahaba-salman.png");
    }

    /** الأحداث: بدر وأُحُد والخندق والحديبية بنصها من «البداية والنهاية». */
    @Test
    public void eventsHaveTheirBattlesWithSources() throws Exception {
        Activity a = activity();
        JSONArray sections = ContentUi.array(ContentUi.storiesSections(a), "sections");
        JSONObject events = null;
        for (int i = 0; i < sections.length(); i++) {
            JSONObject sec = sections.optJSONObject(i);
            if ("events".contentEquals(sec.optString("id"))) events = sec;
        }
        assertNotNull("قسم الأحداث مش موجود", events);
        JSONArray list = ContentUi.array(events, "stories");
        assertTrue("الأحداث قليلة: " + list.length(), list.length() >= 6);
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject st = list.optJSONObject(i);
            ids.add(st.optString("id"));
            assertTrue("حدث من غير نص: " + st.optString("title"), st.optString("text").length() > 1000);
            assertTrue("حدث من غير مصدر: " + st.optString("title"), st.optString("source").contains("البداية والنهاية"));
        }
        for (String id : new String[]{"badr", "uhud", "khandaq", "hudaybiya", "fath", "wafat"}) {
            assertTrue("حدث ناقص: " + id, ids.contains(id));
        }
        View sp = ContentScreens.storyTextPage(a, list.optJSONObject(list.length() - 1));
        FrameLayout sf = new FrameLayout(a);
        sf.addView(sp, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(sf);
        assertNotNull("مصدر البداية والنهاية مش ظاهر", findContaining(sf, "البداية والنهاية"));
        shot(sf, "event-hudaybiya.png");
    }

    @Test
    public void kidsSectionHasTenQuranStories() throws Exception {
        Activity a = activity();
        JSONArray sections = ContentUi.array(ContentUi.storiesSections(a), "sections");
        JSONObject kids = null;
        for (int i = 0; i < sections.length(); i++) {
            if ("kids".contentEquals(sections.optJSONObject(i).optString("id"))) {
                kids = sections.optJSONObject(i);
            }
        }
        assertNotNull("قسم الأطفال مش موجود", kids);
        JSONArray list = ContentUi.array(kids, "stories");
        assertTrue("قصص الأطفال قليلة: " + list.length(), list.length() >= 10);
        JSONArray full = ContentUi.array(ContentUi.stories(a), "stories");
        for (int i = 0; i < list.length(); i++) {
            JSONObject st = list.optJSONObject(i);
            JSONObject src = null;
            for (int j = 0; j < full.length(); j++) {
                if (st.optString("id").contentEquals(full.optJSONObject(j).optString("id"))) {
                    src = full.optJSONObject(j);
                }
            }
            assertNotNull("قصة أطفال من غير نص: " + st.optString("title"), src);
            JSONArray vs = ContentUi.array(src, "verses");
            assertTrue("قصة أطفال من غير آيات: " + st.optString("title"), vs.length() > 0);
            for (int k = 0; k < vs.length(); k++) {
                JSONObject v = vs.optJSONObject(k);
                assertTrue("آية من غير نص: " + st.optString("title"), v.optString("text").length() > 10);
                assertTrue("آية من غير مرجع: " + st.optString("title"), v.optString("ref").contains("الآية"));
            }
        }
        View page = ContentScreens.storySectionPage(a, kids);
        FrameLayout frame = new FrameLayout(a);
        frame.addView(page, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(frame);
        assertNotNull("عنوان قسم الأطفال مش ظاهر", findContaining(frame, "سليمان"));
        shot(frame, "kids-section.png");
        JSONObject naml = null;
        for (int j = 0; j < full.length(); j++) {
            if ("naml".contentEquals(full.optJSONObject(j).optString("id"))) naml = full.optJSONObject(j);
        }
        assertNotNull("قصة النملة مش موجودة", naml);
        View sp = ContentScreens.storyPage(a, naml);
        FrameLayout sf = new FrameLayout(a);
        sf.addView(sp, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        layout(sf);
        assertNotNull("مرجع آية النمل مش ظاهر", findContaining(sf, "سورة النمل"));
        shot(sf, "kids-naml.png");
    }

    private static ScrollView findScroller(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView found = findScroller(g.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findTextIn(View v, String text) {
        if (v instanceof TextView && text.contentEquals(((TextView) v).getText())) return (TextView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView found = findTextIn(g.getChildAt(i), text);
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
}
