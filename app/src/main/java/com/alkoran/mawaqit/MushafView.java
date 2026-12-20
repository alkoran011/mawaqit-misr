package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.VelocityTracker;
import android.view.View;
import android.widget.OverScroller;

import java.util.ArrayList;
import java.util.List;

/**
 * صفحة مصحف مطبوعة: ١٥ سطر، كل سطر ممتد من أول الهامش لآخره بمسافات متساوية، علامة الآية
 * وردة فيها رقمها، وترويسة الجزء والسورة فوق وتذييل رقم الصفحة تحت. الصفحة بتتزحزح لفوق
 * وتحت بسلاسة لما تكون أطول من الشاشة، والتكبير بيفتح تفاصيلها.
 */
public class MushafView extends View {

    public interface Listener {
        void onAyah(String ayah);
        void onSwipe(boolean next);
        /** الصفحة اتغيّرت بالسحب المتصل (مش بالزرار) — الشريط العلوي بيتحدّث بيها. */
        default void onPageChanged(int page) {}
        /** موضع القراءة اتغيّر جوه الصفحة — الحزب والربع بيتحدّثوا من أول سطر ظاهر. */
        default void onPosition() {}
    }

    private static Typeface quranFont, titleFont;

    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rosette = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paper = new Paint();
    /** خط تاني للعلامات الثلاث اللي خط المجمع بيرسمها دايرة سودا (۟ ۪ ۫). */
    private static Typeface markFont;
    private final Paint markInk = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Mushaf.Page page;
    private String bookmark;
    private String playing;
    private Listener listener;

    private static final int WORD = 0, TITLE = 1, BISMILLAH = 2, AYAH_MARK = 3;

    /** نسبة صفحة المصحف المطبوعة: الطول للعرض. */
    private static final float PAGE_RATIO = 1.44f;
    private static final int LINES = 15;

    private static final class Placed {
        String text;
        String ayah;
        int kind;
        float x, baseline, width, lineTop, lineBottom;
    }

    /** سطر واحد من الصفحة، مرسوم كوحدة واحدة زي المطبوع. */
    private static final class Row {
        int kind;
        String text = "";
        Mushaf.Line source;
        float right, baseline, natural, scaleX = 1f, lineTop, lineBottom;
        // السطر بيتقسم مقاطع بين أرقام الآيات، والرقم بيتنرسم لوحده أصغر من النص
        final List<String> segments = new ArrayList<>();
        final List<Float> starts = new ArrayList<>();
        final List<Mushaf.Word> markers = new ArrayList<>();
    }

    private List<Placed> placed = new ArrayList<>();
    private List<Row> rows = new ArrayList<>();

    /**
     * صفحة واحدة جوه السكرول المتصل: الحالية، واللي قبلها، واللي بعدها. كل واحدة ليها
     * سطورها وحدود كلماتها وحجم خطها، والفرق بينهم إزاحة بمقدار صفحة واحدة.
     */
    private static final class Sheet {
        Mushaf.Page page;
        List<Row> rows = new ArrayList<>();
        List<Placed> placed = new ArrayList<>();
        /** الآيات اللي اترسمت فعلًا على الصفحة دي بعد القص (للاختبارات وللتأكيد). */
        final List<String> ayahs = new ArrayList<>();
        int offset;                  // -1 اللي فوق، 0 الحالية، +1 اللي تحت
        float textSize, lineH, titleSize, bismSize;
    }

    private final List<Sheet> sheets = new ArrayList<>();
    /** السكرول المتصل شغال دايمًا؛ الاختبارات بتقدر تقفله عشان تقيس صفحة واحدة. */
    private boolean continuous = true;
    /** فاصل السورة (اسم + مكية/مدنية + عدد الآيات). الاختبارات بتقدر تقفله للمقارنة. */
    private boolean surahMeta = true;
    /** ذاكرة صغيرة: اسم السورة ← «مكية · ٧ آية»، عشان ما نقراش الملف مع كل رسمة. */
    private final java.util.Map<String, String> surahMetaCache = new java.util.HashMap<>();
    private final RectF box = new RectF();
    private float padH, headH, footH, lineH, textSize, titleSize, bismSize;
    private Typeface markerFont;
    /** شكل رقم الآية: وردة زي المطبوع (الافتراضي) أو قوسين. */
    private boolean parensMarks;
    private float pageW = 1f, pageH = 1f;
    private int laidW = -1, laidH = -1;

    private float downX, downY, lastX, lastY;
    private float dragY;
    private boolean dragging, scrolling;
    private float zoom = 1f, scrollX = 0f, scrollY = 0f;
    private final Paint paperBg = new Paint();
    private int pageColor = Color.WHITE, inkColor = Color.BLACK;
    private boolean night;
    private OverScroller fling;
    private VelocityTracker velocity;
    private ScaleGestureDetector scaleDetector;

    /** لون الورقة والحبر: ورقة بيضا نهارًا، وورقة غامقة وحبر فاتح ليلًا. */
    private void applyColors() {
        int mode = getContext().getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        night = mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        // ورقة كريمية واحدة زي المطبوع: نفس اللون ورا النص كله، مفيش ورقة جوه ورقة
        pageColor = night ? Color.parseColor("#12180F") : Color.parseColor("#F1E6C9");
        inkColor = night ? Color.parseColor("#EFE6D2") : Color.parseColor("#221C12");
        paper.setColor(pageColor);
        paperBg.setColor(pageColor);
        setBackgroundColor(pageColor);
    }

    public MushafView(Context c) {
        super(c);
        applyColors();
        if (quranFont == null) {
            try {
                // خط المجمع KFGQPC إصدار 3.0 زي ما هو من غير أي تعديل (الترخيص بيمنع التعديل).
                // المشكلة الوحيدة: بيرسم ثلاث علامات (۟ ۪ ۫) دايرة سودا مليانة، فبنرسمهم
                // بخط تاني في drawRun فوق نفس المكان، وباقي السطر بخط المجمع.
                // اختبار MushafKfgqpcTest بيكشف أي دايرة سودا ويفشّل البناء لو رجعت.
                quranFont = Typeface.createFromAsset(c.getAssets(), "fonts/UthmanicHafs3.ttf");
            } catch (Exception e) {
                try {
                    quranFont = Typeface.createFromAsset(c.getAssets(), "fonts/AmiriQuran.ttf");
                } catch (Exception e2) {
                    quranFont = Ui.body(c);
                }
            }
            try {
                titleFont = Typeface.createFromAsset(c.getAssets(), "fonts/amiri_bold.ttf");
            } catch (Exception e) {
                titleFont = Ui.display(c);
            }
            if (markFont == null) {
                try {
                    markFont = Typeface.createFromAsset(c.getAssets(),
                            "fonts/ScheherazadeNew-Regular.ttf");
                } catch (Exception e) {
                    markFont = quranFont;
                }
            }
            markInk.setTypeface(markFont);
            markInk.setTextAlign(Paint.Align.RIGHT);
            markerFont = Ui.body(c);
        }
        fling = new OverScroller(c);
        scaleDetector = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                setZoom(zoom * d.getScaleFactor());
                return true;
            }
        });
        border.setStyle(Paint.Style.STROKE);
        border.setColor(0x66E8C46A);
        border.setStrokeWidth(Ui.dp(c, 1.2f));
        mark.setColor(Ui.GOLD);
    }

    /**
     * تجهيز النص للرسم بخط المجمع: الحرف «آ» (U+0622) مش موجود في خط KFGQPC 3.0،
     * وموجود في المصحف مرة واحدة بس. بنرسمه ألف + مدة فوقها (U+0627 U+0653) وده نفس
     * شكل الحرف في الرسم العثماني. النص في quran.json ما بيتغيرش، ده للرسم بس.
     */
    static String fitForFont(String s) {
        if (s == null || s.indexOf('\u0622') < 0) return s;
        return s.replace("\u0622", "\u0627\u0653");
    }

    /**
     * العلامات اللي خط المجمع بيرسمها دايرة سودا مليانة (نفس دايرة رقم الآية الفاضية):
     * ۟ U+06DF و ۪ U+06EA و ۫ U+06EB. الترخيص بيمنع تعديل ملف الخط، فالحل إن العلامات
     * دي بس تترسم بخط تاني (شيب رازاد) فوق نفس المكان، وباقي السطر بخط المجمع.
     */
    static boolean isDiscMark(char ch) {
        return ch == '\u06DF' || ch == '\u06EA' || ch == '\u06EB';
    }

    /** نفس النص بدون العلامات التلاتة (اللي بتترسم بخط تاني) — الحروف ما بتتغيرش. */
    static String withoutDiscMarks(String s) {
        if (s == null || s.isEmpty()) return s;
        boolean any = false;
        for (int i = 0; i < s.length(); i++) {
            if (isDiscMark(s.charAt(i))) { any = true; break; }
        }
        if (!any) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (!isDiscMark(ch)) sb.append(ch);
        }
        return sb.toString();
    }

    /**
     * يرسم مقطع السطر بخط المجمع، وبعدها العلامات التلاتة بخط شيب رازاد في نفس مكانها
     * بالظبط (العلامة عرضها صفر، فموقعها = عرض اللي قبلها). الـZWJ قبل العلامة عشان
     * المحرك ما يحطش دايرة منقّطة حوالين علامة لوحدها.
     */
    private void drawRun(Canvas canvas, String text, float xRight, float baseline) {
        if (text == null || text.isEmpty()) return;
        canvas.drawText(withoutDiscMarks(text), xRight, baseline, ink);
        boolean hasMark = text.indexOf('\u06DF') >= 0 || text.indexOf('\u06EA') >= 0
                || text.indexOf('\u06EB') >= 0;
        if (!hasMark) return;
        markInk.setTextSize(ink.getTextSize());
        markInk.setColor(ink.getColor());
        StringBuilder prefix = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (!isDiscMark(ch)) { prefix.append(ch); continue; }
            float x = xRight - ink.measureText(prefix.toString());
            canvas.drawText("\u200D" + ch, x, baseline, markInk);
        }
    }

    public void setListener(Listener l) { this.listener = l; }

    /** true = رقم الآية بين قوسين، false = وردة زي المصحف المطبوع. */
    public void setParensMarks(boolean on) {
        parensMarks = on;
        invalidate();
    }

    public boolean parensMarks() { return parensMarks; }

    /** للاختبارات: تجربة خط تاني على نفس الصفحة (مقارنة الدواير السودا)، وnull = خط المجمع. */
    void setTypefaceForTests(Typeface tf) {
        if (tf == null) {
            try {
                quranFont = Typeface.createFromAsset(getContext().getAssets(),
                        "fonts/UthmanicHafs3.ttf");
            } catch (Exception e) {
                quranFont = Ui.body(getContext());
            }
        } else {
            quranFont = tf;
        }
        laidW = -1;
        invalidate();
    }

    /** 1 = الصفحة على قد الشاشة، وأكتر = تقريب على نفس الصفحة. */
    public void setZoom(float z) {
        float next = Math.max(1f, Math.min(3f, z));
        if (Math.abs(next - zoom) < 0.01f) return;
        // بنحافظ على اللي في وسط الشاشة في نفس مكانه بعد التكبير
        float cx = (scrollX + getWidth() / 2f) / zoom;
        float cy = (scrollY + getHeight() / 2f) / zoom;
        boolean wasFitted = zoom <= 1.001f;
        zoom = next;
        if (zoom <= 1.001f || wasFitted) { scrollX = 0; scrollY = 0; }
        else {
            scrollX = cx * zoom - getWidth() / 2f;
            scrollY = cy * zoom - getHeight() / 2f;
        }
        clampScroll();
        invalidate();
    }

    public float zoom() { return zoom; }

    /** حدود القراءة: قبل الأول وبعد الآخر ما بيتجهزوش، فالسحب المتصل بيقف عندهم. */
    private int rangeFirst = 1, rangeLast = Mushaf.PAGES;

    public void setPageRange(int first, int last) {
        rangeFirst = Math.max(1, Math.min(first, Mushaf.PAGES));
        rangeLast = Math.max(rangeFirst, Math.min(last, Mushaf.PAGES));
        layoutPage(getWidth(), getHeight());
        clampScroll();
        invalidate();
    }

    int rangeFirstForTests() { return rangeFirst; }
    int rangeLastForTests() { return rangeLast; }

    /* حدود الآيات: بتتقص منها صفحتي الحدود بس، عشان ما يظهرش على أول صفحة
       أو آخر صفحة آيات من السورة أو الجزء اللي جنب النطاق. */
    private int scopeFromSurah, scopeFromAyah, scopeToSurah, scopeToAyah;

    public void setAyahScope(int fromSurah, int fromAyah, int toSurah, int toAyah) {
        scopeFromSurah = Math.max(0, fromSurah);
        scopeFromAyah = Math.max(0, fromAyah);
        scopeToSurah = Math.max(0, toSurah);
        scopeToAyah = Math.max(0, toAyah);
        if (scopeFromSurah <= 0 || scopeToSurah <= 0) {
            scopeFromSurah = scopeFromAyah = scopeToSurah = scopeToAyah = 0;
        }
        layoutPage(getWidth(), getHeight());
        invalidate();
    }

    boolean hasAyahScope() { return scopeFromSurah > 0 && scopeToSurah > 0; }

    /** الصفحة دي من صفحتي الحدود؟ (الباقي جوه النطاق كامل أصلًا) */
    private boolean clipsPage(int number) {
        return hasAyahScope() && (number == rangeFirst || number == rangeLast);
    }

    /** حدود الآيات الحالية بنفس الدالة اللي الفحص بيستخدمها. */
    ReaderClip clip() {
        return ReaderClip.of(scopeFromSurah, scopeFromAyah, scopeToSurah, scopeToAyah);
    }

    private boolean inScope(String ayah) {
        return clip().inScope(ayah);
    }

    /** الآيات اللي اتبنى لها مكان على الصفحة (كلمات وعلامات آيات) — للاختبارات. */
    List<String> placedAyahsForTests() {
        Sheet s = activeSheet();
        List<String> out = new ArrayList<>();
        if (s == null) return out;
        for (Placed p : s.placed) {
            if (p.ayah != null && !out.contains(p.ayah)) out.add(p.ayah);
        }
        return out;
    }

    /** ارتفاع السطر الحالي (للاختبارات: بنمرّر بمقدار سطر سطر). */
    float lineHForTests() { return lineH; }

    /** الآيات اللي اترسمت على الصفحة الحالية، بالترتيب (للاختبارات). */
    List<String> drawnAyahsForTests() {
        Sheet s = activeSheet();
        return s == null ? new ArrayList<>() : s.ayahs;
    }

    /** تمرير للاختبارات: بنحرّك موضع القراءة جوه الصفحة ونبلّغ المستمع. */
    void scrollToForTests(float y) {
        scrollY = y;
        clampScroll();
        if (listener != null) listener.onPosition();
        invalidate();
    }

    /** أول آية ظاهرة على الشاشة دلوقتي (مش أول آية في الصفحة) — للحزب والربع. */
    public String firstVisibleAyah() {
        if (page == null) return null;
        if (rows == null || rows.isEmpty() || lineH <= 0.5f) return Mushaf.firstAyah(page);
        int idx = (int) Math.floor(Math.max(0f, scrollY) / lineH);
        if (idx < 0) idx = 0;
        if (idx >= rows.size()) idx = rows.size() - 1;
        for (int i = idx; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (r.source == null || r.text == null || r.text.isEmpty()) continue;
            for (Mushaf.Word w : r.source.words) {
                if (w.ayah != null) return w.ayah;
            }
        }
        return Mushaf.firstAyah(page);
    }

    public void setPage(Mushaf.Page p) {
        this.page = p;
        scrollX = 0;
        scrollY = 0;
        if (fling != null) fling.forceFinished(true);
        layoutPage(getWidth(), getHeight());
        requestLayout();
        invalidate();
    }

    /** إزاحة السحب الحالية (للاختبارات: لازم ترجع صفر بعد ما الإصبع يتشال). */
    float dragOffsetForTests() { return dragY; }

    /** آخر خط سفلي في الصفحة المعروضة (للاختبارات). */
    float bottomOfLastLineForTests() {
        float m = 0f;
        for (Placed p : placed) m = Math.max(m, p.lineBottom);
        return m;
    }

    /** أقصى مسافة زحزحة رأسية متاحة (للاختبارات: بتبان إن الصفحة أطول من الشاشة). */
    float maxScrollYForTests() { return maxScrollY(); }

    /** عدد الصفحات المجهزة حاليًا (٣ في السكرول المتصل: اللي قبل، الحالية، اللي بعد). */
    int sheetCountForTests() { return sheets.size(); }

    /** إزاحة أول صفحة تحت الحالية (لازم تبقى صفحة كاملة). */
    float nextSheetTopForTests() {
        Sheet s = sheetWithOffset(1);
        return s == null ? -1f : s.offset * pageH;
    }

    /** نفس مسار السحب بالظبط من غير إيماءات (للاختبارات). */
    void scrollByForTests(float dy) {
        scrollY += dy;
        if (listener != null) listener.onPosition();
        clampScroll();
        advanceIfNeeded();
        invalidate();
    }

    /** للاختبارات: إطفاء بيانات السورة في الفاصل عشان نقارن الصور قبل/بعد. */
    void setSurahMetaForTests(boolean on) {
        surahMeta = on;
        surahMetaCache.clear();
        invalidate();
    }

    void setContinuousForTests(boolean on) {
        continuous = on;
        layoutPage(getWidth(), getHeight());
        scrollY = 0;
        clampScroll();
        invalidate();
    }

    /** مكان الزحزحة الرأسية الحالي (للاختبارات: السحب لازم يغيّره). */
    float scrollYForTests() { return scrollY; }

    float pageHeightForTests() { return pageH; }

    /** أول آية على الصفحة (للاختبارات). */
    String firstAyahForTests() {
        for (Placed p : placed) {
            if ((p.kind == WORD || p.kind == AYAH_MARK) && p.ayah != null) return p.ayah;
        }
        return "";
    }

    /** عدد السطور المرسومة على الصفحة (للاختبارات). */
    int lineCountForTests() {
        List<Float> tops = new ArrayList<>();
        for (Placed p : placed) {
            boolean seen = false;
            for (float t : tops) if (Math.abs(t - p.lineTop) < 0.5f) seen = true;
            if (!seen) tops.add(p.lineTop);
        }
        return tops.size();
    }

    /** عرض كل سطر مرسوم بالنسبة لعرض الصفحة المتاح (للاختبارات: لازم يقرب من واحد). */
    float[] lineFillForTests() {
        float[] out = new float[Math.max(LINES, rows.size())];
        float avail = pageW - 2 * padH;
        for (int i = 0; i < rows.size() && i < out.length; i++) {
            Row row = rows.get(i);
            if (row.kind != WORD) continue;
            boolean lastOfSection = i == rows.size() - 1 || rows.get(i + 1).kind != WORD;
            if (lastOfSection) continue;
            out[i] = avail > 0f ? row.natural * row.scaleX / avail : 0f;
        }
        return out;
    }

    /** رقم الصفحة المعروضة دلوقتي. */
    public int pageNumber() { return page == null ? 0 : page.number; }

    public void setPlaying(String ayah) {
        this.playing = ayah;
        invalidate();
    }

    public String playing() { return playing; }

    /** هل الآية دي معروضة على الصفحة الحالية؟ (للاختبارات) */
    public boolean showsAyah(String key) {
        for (Placed p : placed) {
            if (p.kind == WORD && key.equals(p.ayah)) return true;
        }
        return false;
    }

    public void setBookmark(String ayah) {
        this.bookmark = ayah;
        invalidate();
    }

    /** بيزحزح الصفحة عشان الآية اللي بتتقرا تبان في وسط الشاشة. */
    public void focusAyah(String key) {
        List<float[]> runs = new ArrayList<>();
        collectRuns(key, runs);
        if (runs.isEmpty()) return;
        float top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
        float left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
        for (float[] r : runs) {
            top = Math.min(top, r[1]);
            bottom = Math.max(bottom, r[3]);
            left = Math.min(left, r[0]);
            right = Math.max(right, r[2]);
        }
        scrollY = ((top + bottom) / 2f) * zoom - getHeight() / 2f;
        scrollX = ((left + right) / 2f) * zoom - getWidth() / 2f;
        clampScroll();
        invalidate();
    }

    float panYForTests() { return -scrollY; }

    float panXForTests() { return -scrollX; }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        layoutPage(w, h);
    }

    private float textWidth(String s) { return ink.measureText(s); }

    private float contentW() { return pageW * zoom; }

    private float contentH() { return pageH * zoom; }

    private void layoutPage(int viewW, int viewH) {
        sheets.clear();
        if (page == null || viewW <= 0 || viewH <= 0) return;
        int w = viewW, h = viewH;

        float margin = 0f;
        pageW = w - 2 * margin;
        pageH = h - 2 * margin;
        padH = Ui.dp(getContext(), 10);
        headH = Math.max(Ui.dp(getContext(), 20), pageH * 0.042f);
        footH = Math.max(Ui.dp(getContext(), 18), pageH * 0.040f);
        float avail = pageW - 2 * padH;
        float linesArea = pageH - headH - footH;

        // الصفحة الحالية، ومعاها اللي قبلها واللي بعدها عشان السكرول يعدّي الحدود من غير
        // ما الصفحة تقفز: المستخدم بيسحب فيلاقي الصفحة اللي بعدها بتطلع مكانها.
        if (continuous && page.number > rangeFirst) {
            sheets.add(buildSheet(Mushaf.page(getContext(), page.number - 1), -1,
                    avail, linesArea));
        }
        sheets.add(buildSheet(page, 0, avail, linesArea));
        if (continuous && page.number < rangeLast) {
            sheets.add(buildSheet(Mushaf.page(getContext(), page.number + 1), 1,
                    avail, linesArea));
        }
        if (sheets.isEmpty()) {
            laidW = viewW;
            laidH = viewH;
            return;
        }
        activate(activeSheet());
        laidW = viewW;
        laidH = viewH;
        clampScroll();
        invalidate();
    }

    /** الصفحة اللي في وسط السكرول (اللي رقمها هو رقم الصفحة الحالية). */
    private Sheet activeSheet() {
        for (Sheet s : sheets) if (s.offset == 0) return s;
        return sheets.get(0);
    }

    private Sheet sheetWithOffset(int offset) {
        for (Sheet s : sheets) if (s.offset == offset) return s;
        return null;
    }

    /** بنخلي الحقول تشاور على صفحة معيّنة قبل رسمها أو قياسها. */
    private void activate(Sheet s) {
        if (s == null) return;
        page = s.page;
        rows = s.rows;
        placed = s.placed;
        textSize = s.textSize;
        lineH = s.lineH;
        titleSize = s.titleSize;
        bismSize = s.bismSize;
    }

    /**
     * يبني سطور صفحة واحدة ويظبط حجم خطها ويرصّها. نفس كود الصفحة القديم، بس بيشتغل
     * على الصفحة اللي بتتبعتله عشان نقدر نجهّز أكتر من صفحة في نفس الوقت.
     */
    private Sheet buildSheet(Mushaf.Page pg, int offset, float avail, float linesArea) {
        Sheet s = new Sheet();
        s.page = pg;
        s.offset = offset;

        // تقسيم السطور جاي من بيانات المصحف نفسها (سطر بسطر)، مش من تدفق الكلمات
        // على عرض الشاشة: كل سطر في البيانات = سطر واحد مرسوم كوحدة واحدة.
        // صفحة حدّ: بنشيل منها الآيات اللي برّه النطاق، وبنسيب السطر مكانه بارتفاعه
        // عشان رصّ الصفحة ما يتغيّرش، والسطر الفاضي ما بيترسمش منه حاجة.
        final boolean clip = clipsPage(pg.number);
        final ReaderClip scope = clip();
        final boolean keepHead = clip && scope.keepHead();
        // نصوص الصفحة الأصلية كاملة: حجم الخط بيتحسب منها، عشان النص المقصوص
        // يفضل بنفس حجم المطبوع وما يتكبّرش لما يفضل منه سطرين.
        final List<String> fullTexts = new ArrayList<>();
        if (clip) {
            for (Mushaf.Line ln : pg.lines) {
                if (ln.words == null || ln.words.isEmpty()) continue;
                StringBuilder fb = new StringBuilder();
                for (Mushaf.Word w : ln.words) {
                    if (fb.length() > 0) fb.append(' ');
                    fb.append(fitForFont(w.text));
                }
                fullTexts.add(fb.toString());
            }
        }
        for (Mushaf.Line line : pg.lines) {
            Row row = new Row();
            row.source = line;
            if (line.title != null) {
                row.kind = TITLE;
                if (clip && !keepHead) row.text = "";
            } else if (line.bismillah != null) {
                row.kind = BISMILLAH;
                row.text = (clip && !keepHead) ? "" : fitForFont(line.bismillah);
            } else if (line.words != null && !line.words.isEmpty()) {
                row.kind = WORD;
                StringBuilder sb = new StringBuilder();
                StringBuilder seg = new StringBuilder();
                for (Mushaf.Word word : (clip ? scope.keptWords(line) : line.words)) {
                    if (word.ayah != null && !s.ayahs.contains(word.ayah)) s.ayahs.add(word.ayah);
                    if (sb.length() > 0) sb.append(' ');
                    sb.append(fitForFont(word.text));
                    if (word.end) {
                        row.segments.add(seg.toString());
                        row.markers.add(word);
                        seg.setLength(0);
                    } else {
                        if (seg.length() > 0) seg.append(' ');
                        seg.append(word.text);
                    }
                }
                row.segments.add(seg.toString());
                row.text = sb.toString();
            } else {
                continue;
            }
            s.rows.add(row);
        }
        if (s.rows.isEmpty()) return s;

        final int gridRows = s.rows.size();

        // عنوان سورة أو بسملة ما فضلش تحتها ولا آية جوه النطاق: بنشيله هو كمان،
        // عشان صفحة الحدود ما تعرضش اسم سورة مش داخلة في الاختيار.
        if (clip) {
            for (int i = 0; i < s.rows.size(); i++) {
                Row r = s.rows.get(i);
                if (r.kind != TITLE && r.kind != BISMILLAH) continue;
                int lineIndex = r.source == null ? -1 : pg.lines.indexOf(r.source);
                boolean kept = keepHead && lineIndex >= 0 && scope.headHasContent(pg, lineIndex);
                if (!kept) {
                    r.kind = WORD;
                    r.text = "";
                }
            }
            // الصفوف اللي فضلت فاضية بتتشال خالص، فالآيات بتطلع من فوق بمسافات
            // المصحف الطبيعية، والفراغ بيفضل تحت الصفحة مش بين السطور.
            for (int i = s.rows.size() - 1; i >= 0; i--) {
                Row r = s.rows.get(i);
                if (r.kind == TITLE) continue;   // شريط اسم السورة بيتقصد يبقى فاضي من النص
                if (r.text == null || r.text.isEmpty()) s.rows.remove(i);
            }
            if (s.rows.isEmpty()) return s;
        }

        ink.setTypeface(quranFont);
        // أكبر حجم خط بتدخل بيه أطول سطر في الصفحة جوه الهامش
        float lo = Ui.dp(getContext(), 4);
        float hi = avail * 0.30f;
        float best = lo;
        for (int i = 0; i < 26; i++) {
            float mid = (lo + hi) / 2f;
            ink.setTextSize(mid);
            float widest = 0f;
            if (clip && !fullTexts.isEmpty()) {
                for (String t : fullTexts) widest = Math.max(widest, ink.measureText(t));
            } else {
                for (Row row : s.rows) {
                    if (row.kind == TITLE) continue;
                    widest = Math.max(widest, ink.measureText(row.text));
                }
            }
            if (widest <= avail) {
                best = mid;
                lo = mid;
            } else {
                hi = mid;
            }
        }
        s.textSize = best;

        // ارتفاع السطر من شبكة الصفحة الأصلية (١٥ سطر)، عشان السطر ما يتمطّطش
        // لما يفضل من الصفحة آيات قليلة.
        s.lineH = linesArea / Math.max(1, clip ? gridRows : s.rows.size());
        ink.setTextSize(s.textSize);
        Paint.FontMetrics fm = ink.getFontMetrics();
        float inkHeight = fm.descent - fm.ascent;
        if (inkHeight > s.lineH * 0.94f) {
            s.textSize = s.textSize * (s.lineH * 0.94f) / inkHeight;
        }
        ink.setTextSize(s.textSize);
        fm = ink.getFontMetrics();
        inkHeight = fm.descent - fm.ascent;
        float baseOffset = (s.lineH - inkHeight) / 2f - fm.ascent;
        s.titleSize = Math.min(s.textSize * 0.9f, s.lineH * 0.62f);
        s.bismSize = s.textSize;

        float rightEdge = pageW - padH;
        for (int i = 0; i < s.rows.size(); i++) {
            Row row = s.rows.get(i);
            float top = headH + i * s.lineH;
            row.lineTop = top;
            row.lineBottom = top + s.lineH;
            row.baseline = top + baseOffset;
            row.right = rightEdge;
            if (row.kind == TITLE) {
                // اسم السورة في شريط الترويسة بس؛ هنا فاصل رفيع بيفصل السور
                Placed p = new Placed();
                p.kind = TITLE;
                p.text = "";
                p.x = rightEdge;
                p.width = 0f;
                p.baseline = row.baseline;
                p.lineTop = top;
                p.lineBottom = top + s.lineH;
                s.placed.add(p);
                continue;
            }
            ink.setTextSize(s.textSize);
            row.natural = ink.measureText(row.text);
            boolean lastOfSection = i == s.rows.size() - 1 || s.rows.get(i + 1).kind != WORD;
            // كل سطر ممتد من الهامش لليهامش زي المطبوع، ما عدا آخر سطر في السورة/الصفحة
            if (row.kind == BISMILLAH) {
                // البسملة في نص الصفحة زي المطبوع، وبعرضها الطبيعي
                row.scaleX = row.natural > avail ? avail / row.natural : 1f;
                row.right = pageW / 2f + row.natural * row.scaleX / 2f;
            } else if (lastOfSection) {
                row.scaleX = row.natural > avail ? avail / row.natural : 1f;
            } else {
                row.scaleX = row.natural > 0f ? avail / row.natural : 1f;
            }
            addWordBoxes(row, s.placed, clip);
            if (row.kind == WORD && !row.markers.isEmpty()) {
                StringBuilder before = new StringBuilder();
                for (int sIdx = 0; sIdx < row.segments.size(); sIdx++) {
                    String seg = row.segments.get(sIdx);
                    if (before.length() > 0 && !seg.isEmpty()) before.append(' ');
                    row.starts.add(before.length() == 0 ? 0f : ink.measureText(before.toString()));
                    before.append(seg);
                    if (sIdx < row.markers.size()) {
                        if (before.length() > 0) before.append(' ');
                        before.append(row.markers.get(sIdx).text);
                    }
                }
            }
        }
        return s;
    }

    /** حدود كل كلمة جوه السطر المرسوم (للمس والتمييز)، محسوبة من نص السطر نفسه. */
    private void addWordBoxes(Row row, List<Placed> out, boolean clip) {
        float sx = row.scaleX;
        if (row.source == null || row.source.words == null || row.source.words.isEmpty()) {
            Placed p = new Placed();
            p.kind = row.kind;
            p.text = row.text;
            p.x = row.right - row.natural * sx;
            p.width = row.natural * sx;
            p.baseline = row.baseline;
            p.lineTop = row.lineTop;
            p.lineBottom = row.lineBottom;
            out.add(p);
            return;
        }
        StringBuilder prefix = new StringBuilder();
        for (Mushaf.Word word : row.source.words) {
            // الكلمة اللي اتشالت بالقص ما بيتبناش لها مكان ولا علامة آية،
            // وإلا تفضل نقط التشكيل وعلامات الآيات معلّقة في الفراغ.
            if (clip && !inScope(word.ayah)) continue;
            if (prefix.length() > 0) prefix.append(' ');
            float start = prefix.length() == 0 ? 0f : ink.measureText(prefix.toString());
            prefix.append(word.text);
            float end = ink.measureText(prefix.toString());
            Placed p = new Placed();
            p.kind = word.end ? AYAH_MARK : WORD;
            p.text = word.text;
            p.ayah = word.ayah;
            p.x = row.right - end * sx;
            p.width = (end - start) * sx;
            p.baseline = row.baseline;
            p.lineTop = row.lineTop;
            p.lineBottom = row.lineBottom;
            out.add(p);
        }
    }

    /** نصوص السطور المرسومة على الصفحة بالترتيب (للاختبارات: لازم تطابق بيانات المصحف). */
    String[] rowTextsForTests() {
        String[] out = new String[rows.size()];
        for (int i = 0; i < rows.size(); i++) out[i] = rows.get(i).text;
        return out;
    }

    /** أعلى بلوك النص (للاختبارات: لازم يبدأ تحت الترويسة على طول). */
    float blockTopForTests() {
        float m = Float.MAX_VALUE;
        for (Placed p : placed) m = Math.min(m, p.lineTop);
        return m == Float.MAX_VALUE ? 0f : m;
    }

    /** ارتفاع بلوك النص بالنسبة لارتفاع الصفحة (للاختبارات: لازم ≥ ٠٫٧٥). */
    float blockShareForTests() {
        float top = Float.MAX_VALUE, bottom = 0f;
        for (Placed p : placed) {
            top = Math.min(top, p.lineTop);
            bottom = Math.max(bottom, p.lineBottom);
        }
        if (top == Float.MAX_VALUE) return 0f;
        return (bottom - top) / pageH;
    }

    float headHeightForTests() { return headH; }

    float footHeightForTests() { return footH; }

    @Override protected void onDraw(Canvas canvas) {
        if (page == null) return;
        int w = getWidth();
        int h = getHeight();
        if (w != laidW || h != laidH) {
            layoutPage(w, h);
            w = getWidth();
            h = getHeight();
        }
        applyColors();
        canvas.drawColor(pageColor);

        canvas.save();
        float cw = contentW(), ch = contentH();
        float ox = cw < w ? (w - cw) / 2f : -scrollX;
        float oy = (!continuous && ch < h) ? (h - ch) / 2f : -scrollY;
        canvas.translate(ox, oy + dragY);
        canvas.scale(zoom, zoom);

        // كل صفحة في السكرول بتترسم في مكانها: الحالية عند الصفر، واللي بعدها تحتها
        // بصفحة كاملة، واللي قبلها فوقها بصفحة كاملة
        for (Sheet sheet : sheets) {
            activate(sheet);
            canvas.save();
            canvas.translate(0, sheet.offset * pageH);
            drawSheet(canvas, w);
            canvas.restore();
        }
        activate(activeSheet());

        canvas.restore();
    }


    /** صفحة واحدة: الورقة، الترويسة، أرقام الآيات، والسطور. */
    private void drawSheet(Canvas canvas, int w) {
        // الورقة: مساحة واحدة متصلة، من غير إطار ولا كارت
        paper.setColor(pageColor);
        canvas.drawRect(0, 0, pageW, pageH, paper);

        drawBands(canvas);

        drawPlaying(canvas);
        if (bookmark != null) drawMark(canvas, w);

        // وردة الآية: خط أميري قرآن بيرسم الرقم لوحده من غير وردة، فالوردة بنرسمها
        // بإيدينا على ارتفاع السطر، والرقم جواها أصغر من وزن النص
        // رقم الآية: وردة مزخرفة زي المطبوع، أو قوسين لو المستخدم اختار كده
        if (parensMarks) {
            for (Placed p : placed) {
                if (p.kind != AYAH_MARK) continue;
                String num = digitsOf(p.text);
                if (num.isEmpty()) continue;
                ink.setTextAlign(Paint.Align.CENTER);
                ink.setTypeface(markerFont);
                ink.setTextSize(Math.min(textSize * 0.82f, lineH * 0.60f));
                ink.setColor(inkColor);
                Paint.FontMetrics nf = ink.getFontMetrics();
                float cx = p.x + p.width / 2f;
                float cy = (p.lineTop + p.lineBottom) / 2f;
                canvas.drawText("(" + num + ")", cx, cy - (nf.ascent + nf.descent) / 2f, ink);
            }
        } else {
            drawRosettes(canvas);
        }
        ink.setTextAlign(Paint.Align.RIGHT);
        ink.setTextSize(textSize);
        ink.setTypeface(quranFont);

        // كل سطر بيتنرسم مرة واحدة كوحدة واحدة: الكلمات متشابكة لو اترسمت كلمة كلمة
        ink.setTextAlign(Paint.Align.RIGHT);
        for (Row row : rows) {
            if (row.kind == TITLE) {
                drawSurahTitle(canvas, row);
                continue;
            }
            ink.setTypeface(quranFont);
            ink.setTextSize(textSize);
            ink.setColor(row.kind == BISMILLAH ? Ui.GOLD_DEEP : inkColor);
            if (row.kind == WORD && !row.markers.isEmpty()) {
                // كل مقطع بين رقمين بيتنرسم لوحده، والرقم بيتنرسم في الوردة
                for (int sIdx = 0; sIdx < row.segments.size(); sIdx++) {
                    String seg = row.segments.get(sIdx);
                    if (seg.isEmpty()) continue;
                    float xRight = row.right - row.starts.get(sIdx);   // الإحداثي قبل التمدد، والكانفس بيتمدده
                    canvas.save();
                    canvas.scale(row.scaleX, 1f, row.right, row.baseline);
                    drawRun(canvas, seg, xRight, row.baseline);
                    canvas.restore();
                }
                continue;
            }
            canvas.save();
            canvas.scale(row.scaleX, 1f, row.right, row.baseline);
            drawRun(canvas, row.text, row.right, row.baseline);
            canvas.restore();
        }
        ink.setTextAlign(Paint.Align.LEFT);
    }

    /** ترويسة الجزء والسورة فوق، وتذييل رقم الصفحة تحت، زي صفحة المصحف المطبوعة. */
    private void drawBands(Canvas canvas) {
        float lineW = Ui.dp(getContext(), 1);
        gold.setStyle(Paint.Style.STROKE);
        gold.setStrokeWidth(lineW);
        gold.setColor(0x99E8C46A);

        // خطين رفيعين تحت الترويسة وفوق التذييل
        canvas.drawLine(padH * 0.6f, headH, pageW - padH * 0.6f, headH, gold);
        canvas.drawLine(padH * 0.6f, pageH - footH, pageW - padH * 0.6f, pageH - footH, gold);

        gold.setStyle(Paint.Style.FILL);
        gold.setTypeface(Ui.body(getContext()));
        gold.setTextAlign(Paint.Align.RIGHT);
        gold.setColor(Ui.GOLD_DEEP);
        gold.setTextSize(Math.max(Ui.dp(getContext(), 9), headH * 0.42f));
        float headBase = headH * 0.70f;
        canvas.drawText("الجزء " + Mushaf.arabic(page.juz), pageW - padH * 0.7f, headBase, gold);


        // اسم السورة مش بيتكتب في الترويسة لو الصفحة فيها فاصل سورة، عشان مايبقاش مكرر
        if (page.surahNames != null && page.surahNames.length() > 0 && !hasSurahStart(page)) {
            gold.setTextAlign(Paint.Align.CENTER);
            gold.setColor(Ui.GOLD);
            gold.setTextSize(Math.max(Ui.dp(getContext(), 9), headH * 0.44f));
            canvas.drawText(page.surahNames, pageW / 2f, headBase, gold);
        }

        // تذييل: رقم الصفحة في شريط زخرفي
        float footBase = pageH - footH * 0.30f;
        float midY = pageH - footH * 0.55f;
        gold.setColor(Ui.GOLD_DEEP);
        gold.setTextSize(Math.max(Ui.dp(getContext(), 9), footH * 0.46f));
        gold.setTextAlign(Paint.Align.CENTER);
        String label = "الصفحة " + Mushaf.arabic(page.number);
        canvas.drawText(label, pageW / 2f, footBase, gold);
        float textHalf = gold.measureText(label) / 2f + Ui.dp(getContext(), 8);
        gold.setColor(0x99E8C46A);
        gold.setStrokeWidth(Ui.dp(getContext(), 1));
        canvas.drawLine(padH * 0.6f, midY, pageW / 2f - textHalf, midY, gold);
        canvas.drawLine(pageW / 2f + textHalf, midY, pageW - padH * 0.6f, midY, gold);
    }

    /**
     * وردة رقم الآية زي المصحف المطبوع: دايرة ذهبية بحجم السطر، والرقم في نصها
     * بالظبط (المحاذاة الرأسية محسوبة على خط الأساس مش على الصندوق).
     */
    private void drawRosettes(Canvas canvas) {
        float dp = getResources().getDisplayMetrics().density;
        for (Placed p : placed) {
            if (p.kind != AYAH_MARK) continue;
            String num = digitsOf(p.text);
            if (num.isEmpty()) continue;
            float r = Math.min(p.width * 0.62f, Math.min(textSize * 0.42f, lineH * 0.34f));
            float cx = p.x + p.width / 2f;
            float cy = (p.lineTop + p.lineBottom) / 2f;
            rosette.setStyle(Paint.Style.FILL);
            rosette.setColor(night ? 0x33E8C46A : 0x1FE8C46A);
            canvas.drawCircle(cx, cy, r, rosette);
            rosette.setStyle(Paint.Style.STROKE);
            rosette.setStrokeWidth(Math.max(1f, 0.9f * dp));
            rosette.setColor(night ? 0xCCE8C46A : 0x99C9A24A);
            canvas.drawCircle(cx, cy, r, rosette);
            rosette.setStrokeWidth(Math.max(0.8f, 0.5f * dp));
            rosette.setColor(night ? 0x88E8C46A : 0x66B8952F);
            canvas.drawCircle(cx, cy, r * 0.78f, rosette);

            ink.setTextAlign(Paint.Align.CENTER);
            ink.setTypeface(markerFont);
            ink.setTextSize(r * (num.length() > 2 ? 1.02f : 1.18f));
            ink.setColor(inkColor);
            Paint.FontMetrics fm = ink.getFontMetrics();
            // نص الرقم في وسط الدايرة: منتصف الارتفاع المرئي للحروف
            float baseline = cy - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(num, cx, baseline, ink);
        }
    }

    /** علامة الآية: وردة مزخرفة وفيها رقمها بالعربي. */
    private void drawAyahMark(Canvas canvas, Placed p) {
        float r = p.width * 0.5f;
        float cx = p.x + r;
        float cy = (p.lineTop + p.lineBottom) / 2f - r * 0.10f;

        Path star = new Path();
        int petals = 8;
        for (int i = 0; i < petals * 2; i++) {
            double a = Math.PI * i / petals - Math.PI / 2;
            float rr = (i % 2 == 0) ? r : r * 0.70f;
            float x = cx + (float) (Math.cos(a) * rr);
            float y = cy + (float) (Math.sin(a) * rr);
            if (i == 0) star.moveTo(x, y);
            else star.lineTo(x, y);
        }
        star.close();
        rosette.setStyle(Paint.Style.FILL);
        rosette.setColor(night ? 0x33E8C46A : 0x22E8C46A);
        canvas.drawPath(star, rosette);
        rosette.setStyle(Paint.Style.STROKE);
        rosette.setStrokeWidth(Math.max(1f, r * 0.10f));
        rosette.setColor(Ui.GOLD_DEEP);
        canvas.drawPath(star, rosette);
        rosette.setStyle(Paint.Style.STROKE);
        rosette.setStrokeWidth(Math.max(0.8f, r * 0.05f));
        rosette.setColor(night ? 0x99E8C46A : 0x88B8952F);
        canvas.drawCircle(cx, cy, r * 0.56f, rosette);

        String number = digitsOf(p.text);
        if (number.length() > 0) {
            Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
            num.setTypeface(Ui.body(getContext()));
            num.setTextAlign(Paint.Align.CENTER);
            num.setColor(night ? 0xF3E6C4 : 0x6B4E12);
            num.setTextSize(r * (number.length() > 2 ? 0.78f : 0.95f));
            Paint.FontMetrics fm = num.getFontMetrics();
            canvas.drawText(number, cx, cy - (fm.ascent + fm.descent) / 2f, num);
        }
    }

    /** أرقام علامة الآية من النص، بأرقام عربية. */
    private static String digitsOf(String raw) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '٠' && c <= '٩') sb.append(c);
            else if (c >= '0' && c <= '9') sb.append((char) ('٠' + (c - '0')));
        }
        return sb.toString();
    }

    /**
     * فاصل السورة: اسم السورة جوه إطار مزخرف بخطين، زي المصحف المطبوع، قبل البسملة.
     * لو الصفحة مالهاش اسم (سطر فاصل قديم) بيرجع للخط الرفيع.
     */
    private void drawSurahTitle(Canvas canvas, Row row) {
        String name = row.source == null || row.source.title == null ? "" : row.source.title.trim();
        if (name.isEmpty()) {
            drawSurahRule(canvas, row);
            return;
        }
        if (!name.startsWith("سورة")) name = "سورة " + name;
        // المطبوع بيكتب مع اسم السورة: مكية ولا مدنية، وعدد آياتها
        String meta = surahMeta(row.source == null ? "" : row.source.title.trim());
        String label = meta.isEmpty() ? name : name + " · " + meta;

        float cy = (row.lineTop + row.lineBottom) / 2f;
        Typeface tf = titleFont != null ? titleFont : quranFont;
        ink.setTypeface(tf);
        // حجم الاسم قريب من حجم نص الآيات، والإطار بياخد السطر كله تقريبًا
        float rowH = row.lineBottom - row.lineTop;
        float size = Math.max(Ui.dp(getContext(), 9), Math.min(textSize, rowH * 0.80f));
        ink.setTextSize(size);
        float tw = ink.measureText(label);
        float maxW = pageW - 2 * padH - Ui.dp(getContext(), 30);
        if (tw > maxW && tw > 0f) {
            size = size * maxW / tw;
            ink.setTextSize(size);
            tw = ink.measureText(label);
        }

        // الفاصل بياخد عرض عمود الآيات كله، والاسم متوسّط جواه
        float h = Math.min(rowH, size * 1.95f);
        float left = padH;
        float right = pageW - padH;
        float radius = h / 2f;

        // الإطار الخارجي والتاني جواه
        gold.setStyle(Paint.Style.STROKE);
        gold.setStrokeWidth(Ui.dp(getContext(), 1.1f));
        gold.setColor(0xCCE8C46A);
        box.set(left, cy - h / 2f, right, cy + h / 2f);
        canvas.drawRoundRect(box, radius, radius, gold);
        float inset = Ui.dp(getContext(), 2.6f);
        gold.setStrokeWidth(Ui.dp(getContext(), 0.6f));
        gold.setColor(0x88E8C46A);
        box.set(left + inset, cy - h / 2f + inset, right - inset, cy + h / 2f - inset);
        canvas.drawRoundRect(box, radius - inset, radius - inset, gold);

        // معين صغير جوه الفاصل على جنب الاسم، زي زخرفة المصحف
        gold.setStyle(Paint.Style.FILL);
        gold.setColor(0xAAE8C46A);
        float r = Ui.dp(getContext(), 2.6f);
        float sideGap = Math.max(Ui.dp(getContext(), 12), (right - left) / 2f - tw / 2f - Ui.dp(getContext(), 10));
        for (float x : new float[]{pageW / 2f - tw / 2f - sideGap, pageW / 2f + tw / 2f + sideGap}) {
            if (x - r < left + Ui.dp(getContext(), 6) || x + r > right - Ui.dp(getContext(), 6)) continue;
            Path d = new Path();
            d.moveTo(x, cy - r);
            d.lineTo(x + r, cy);
            d.lineTo(x, cy + r);
            d.lineTo(x - r, cy);
            d.close();
            canvas.drawPath(d, gold);
        }

        // الاسم في نص الفاصل
        ink.setColor(0xFFB8892B);
        ink.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(label, pageW / 2f, cy - (ink.descent() + ink.ascent()) / 2f, ink);
        ink.setTextAlign(Paint.Align.RIGHT);
        ink.setTypeface(quranFont);
        ink.setTextSize(textSize);
    }

    /**
     * «مكية · ٧ آية» لاسم سورة: من quran.json نفسه (نفس بيانات شاشة الفهرس)،
     * مش نص مكتوب في الكود. لو الاسم مش معروف بترجع فاضي، والفاصل بيفضل زي ما هو.
     */
    private String surahMeta(String title) {
        if (!surahMeta || title == null || title.isEmpty()) return "";
        if (surahMetaCache.containsKey(title)) return surahMetaCache.get(title);
        String out = "";
        Context c = getContext();
        if (c instanceof android.app.Activity) {
            android.app.Activity a = (android.app.Activity) c;
            int n = TafsirScreen.surahByName(a, title);
            org.json.JSONArray surahs = ContentUi.array(ContentUi.quran(a), "surahs");
            for (int i = 0; n > 0 && i < surahs.length(); i++) {
                org.json.JSONObject s = surahs.optJSONObject(i);
                if (s == null || s.optInt("number", -1) != n) continue;
                String where = s.optString("revelation");
                String rev = "Meccan".equalsIgnoreCase(where) ? "مكية"
                        : "Medinan".equalsIgnoreCase(where) ? "مدنية" : where;
                int count = s.optInt("ayah_count", 0);
                if (rev != null && rev.length() > 0 && count > 0) {
                    out = rev + " · " + Mushaf.arabic(count) + " آية";
                }
                break;
            }
        }
        surahMetaCache.put(title, out);
        return out;
    }

    /** للاختبارات: نص بيانات السورة اللي بيتكتب في الفاصل. */
    String surahMetaForTests(String title) { return surahMeta(title); }

    /** للاختبارات: موضع أول فاصل سورة في الصفحة الحالية (من أعلى الصفحة). */
    float surahTitleYForTests() {
        for (Row r : rows) {
            if (r.kind == TITLE) return (r.lineTop + r.lineBottom) / 2f;
        }
        return -1f;
    }

    /** هل الصفحة دي فيها بداية سورة (فاصل اسم السورة)؟ */
    private static boolean hasSurahStart(Mushaf.Page page) {
        if (page == null) return false;
        for (Mushaf.Line line : page.lines) {
            if (line.title != null && !line.title.isEmpty()) return true;
        }
        return false;
    }

    /** فاصل السورة: خط ذهبي رفيع بمعين في النص، من غير أي كتابة فوق الآيات. */
    private void drawSurahRule(Canvas canvas, Row row) {
        float y = (row.lineTop + row.lineBottom) / 2f;
        float inset = Ui.dp(getContext(), 14);
        gold.setStyle(Paint.Style.STROKE);
        gold.setStrokeWidth(Ui.dp(getContext(), 1f));
        gold.setColor(0x99E8C46A);
        canvas.drawLine(padH, y, pageW / 2f - inset, y, gold);
        canvas.drawLine(pageW / 2f + inset, y, pageW - padH, y, gold);
        float r = Ui.dp(getContext(), 3.5f);
        Path diamond = new Path();
        diamond.moveTo(pageW / 2f, y - r);
        diamond.lineTo(pageW / 2f + r, y);
        diamond.lineTo(pageW / 2f, y + r);
        diamond.lineTo(pageW / 2f - r, y);
        diamond.close();
        gold.setStyle(Paint.Style.FILL);
        canvas.drawPath(diamond, gold);
    }

    /** A quiet margin bar plus a hairline under the marked ayah, the way a printed page marks it. */
    private void drawMark(Canvas canvas, int w) {
        List<float[]> runs = new ArrayList<>();
        collectRuns(bookmark, runs);
        for (float[] r : runs) markRun(canvas, w, r[0], r[1], r[2], r[3]);
    }

    /** الآية اللي بتتقرا: شريط ذهبي شفاف ورا كلماتها، بيتحرك مع الصوت. */
    private void drawPlaying(Canvas canvas) {
        if (playing == null) return;
        List<float[]> runs = new ArrayList<>();
        collectRuns(playing, runs);
        Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
        band.setColor(0x33E8C46A);
        float padY = Ui.dp(getContext(), 2);
        float padX = Ui.dp(getContext(), 5);
        for (float[] r : runs) {
            canvas.drawRoundRect(r[0] - padX, r[1] + padY, r[2] + padX, r[3] - padY,
                    padY, padY, band);
        }
    }

    /** حدود الآية على السطور: كل سطر ليها فيه مقطع (يسار، فوق، يمين، تحت). */
    private void collectRuns(String key, List<float[]> out) {
        if (key == null) return;
        float line = 0;
        float left = 0, right = 0, top = 0, bottom = 0;
        boolean open = false;
        for (int i = 0; i <= placed.size(); i++) {
            Placed p = i < placed.size() ? placed.get(i) : null;
            boolean marked = p != null && (p.kind == WORD || p.kind == AYAH_MARK)
                    && key.equals(p.ayah);
            if (marked) {
                if (!open || Math.abs(p.lineTop - line) > 0.5f) {
                    if (open) out.add(new float[]{left, top, right, bottom});
                    line = p.lineTop;
                    left = p.x;
                    right = p.x + p.width;
                    top = p.lineTop;
                    bottom = p.lineBottom;
                    open = true;
                } else {
                    left = Math.min(left, p.x);
                    right = Math.max(right, p.x + p.width);
                }
            } else if (open) {
                out.add(new float[]{left, top, right, bottom});
                open = false;
            }
        }
        if (open) out.add(new float[]{left, top, right, bottom});
    }

    private void markRun(Canvas canvas, int w, float left, float top, float right, float bottom) {
        float barW = Ui.dp(getContext(), 3);
        float barTop = top + lineH * 0.18f;
        float barBottom = bottom - lineH * 0.18f;
        float barX = pageW - padH * 0.28f - barW;
        canvas.drawRoundRect(barX, barTop, barX + barW, barBottom, barW / 2f, barW / 2f, mark);

        Paint hair = new Paint(Paint.ANTI_ALIAS_FLAG);
        hair.setColor(0x99E8C46A);
        hair.setStrokeWidth(Ui.dp(getContext(), 1.2f));
        float y = bottom - Ui.dp(getContext(), 2);
        canvas.drawLine(left - Ui.dp(getContext(), 2), y, right + Ui.dp(getContext(), 2), y, hair);
    }

    /** أقل زحزحة: الصفحة اللي قبلها لو موجودة، بتتحسب بالسالب. */
    private float minScrollY() {
        if (!continuous) return 0f;
        return sheetWithOffset(-1) != null ? -pageH * zoom : 0f;
    }

    /** أكبر زحزحة: آخر الصفحة اللي بعدها لو موجودة. */
    private float maxScrollY() {
        float pagePx = pageH * zoom;
        float bottom = pagePx;
        if (continuous && sheetWithOffset(1) != null) bottom += pagePx;
        return Math.max(minScrollY(), bottom - getHeight());
    }

    private boolean canScrollY() { return maxScrollY() > 0.001f || minScrollY() < -0.001f; }

    private boolean canScrollX() { return contentW() > getWidth() + 1f; }

    private void clampScroll() {
        float maxX = Math.max(0f, contentW() - getWidth());
        scrollX = Math.max(0f, Math.min(maxX, scrollX));
        scrollY = Math.max(minScrollY(), Math.min(maxScrollY(), scrollY));
    }

    /**
     * لو السحب عدّى حد الصفحة، بنقدّم الصفحة ونكمّل من نفس المكان بالظبط، فالانتقال
     * بين الصفحتين بيبان كأنه ورقة واحدة متصلة مش قفزة.
     */
    private boolean advanceIfNeeded() {
        if (!continuous) return false;
        float pagePx = pageH * zoom;
        if (pagePx <= 1f) return false;
        if (scrollY >= pagePx - 0.5f && page.number < rangeLast && sheetWithOffset(1) != null) {
            showPageAt(page.number + 1, scrollY - pagePx);
            return true;
        }
        if (scrollY <= -pagePx + 0.5f && page.number > rangeFirst && sheetWithOffset(-1) != null) {
            showPageAt(page.number - 1, scrollY + pagePx);
            return true;
        }
        return false;
    }

    private void showPageAt(int number, float keep) {
        int t = Math.max(rangeFirst, Math.min(rangeLast, number));
        page = Mushaf.page(getContext(), t);
        layoutPage(getWidth(), getHeight());
        scrollY = keep;
        clampScroll();
        if (listener != null) listener.onPageChanged(t);
        if (listener != null) listener.onPosition();
        invalidate();
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getPointerCount() > 1 || scaleDetector.isInProgress()) {
            if (fling != null) fling.forceFinished(true);
            scaleDetector.onTouchEvent(e);
            return true;
        }
        if (velocity == null) velocity = VelocityTracker.obtain();
        velocity.addMovement(e);

        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = e.getX();
                downY = lastY = e.getY();
                dragY = 0f;
                dragging = false;
                scrolling = false;
                if (fling != null) fling.forceFinished(true);
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getX() - lastX;
                float dy = e.getY() - lastY;
                lastX = e.getX();
                lastY = e.getY();
                if (canScrollY() || canScrollX()) {
                    if (Math.abs(dy) > 2 || Math.abs(dx) > 2) scrolling = true;
                    if (canScrollY()) scrollY -= dy;
                    if (canScrollX()) scrollX -= dx;
                    clampScroll();
                    advanceIfNeeded();
                    invalidate();
                } else {
                    float mdy = e.getY() - downY;
                    float mdx = e.getX() - downX;
                    if (!dragging && Math.abs(mdy) > Ui.dp(getContext(), 18)
                            && Math.abs(mdy) > Math.abs(mdx)) {
                        dragging = true;
                    }
                    if (dragging) {
                        dragY = mdy * 0.85f;
                        invalidate();
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL: {
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                if (scrolling) {
                    scrolling = false;
                    velocity.computeCurrentVelocity(1000);
                    float vy = velocity.getYVelocity();
                    float vx = velocity.getXVelocity();
                    if (fling != null) {
                        flingVX = -vx;
                        flingVY = -vy;
                        startFling();
                        postInvalidateOnAnimation();
                    }
                    if (velocity != null) { velocity.recycle(); velocity = null; }
                    settleDrag();
                    return true;
                }
                if (dragging) {
                    dragging = false;
                    if (Math.abs(dy) > Ui.dp(getContext(), 40) && listener != null) {
                        listener.onSwipe(dy < 0);
                    }
                    settleDrag();
                    return true;
                }
                if (Math.abs(dx) > Ui.dp(getContext(), 40) && Math.abs(dx) > Math.abs(dy)) {
                    if (listener != null) listener.onSwipe(dx > 0);
                    settleDrag();
                    return true;
                }
                if (Math.abs(dx) < Ui.dp(getContext(), 30) && Math.abs(dy) < Ui.dp(getContext(), 30)) {
                    Placed hit = hitTest(e.getX(), e.getY());
                    if (hit != null && hit.ayah != null && listener != null) listener.onAyah(hit.ayah);
                }
                settleDrag();
                return true;
            }
            default:
                return super.onTouchEvent(e);
        }
    }

    /** الصفحة بترجع لمكانها بهدوء بعد ما الإصبع يتشال. */
    private void settleDrag() {
        if (dragY == 0f) {
            invalidate();
            return;
        }
        post(new Runnable() {
            @Override public void run() {
                dragY *= 0.55f;
                if (Math.abs(dragY) < 1f) dragY = 0f;
                else postOnAnimation(this);
                invalidate();
            }
        });
    }

    private float flingVX, flingVY;

    private void startFling() {
        fling.fling(Math.round(scrollX), Math.round(scrollY),
                Math.round(flingVX), Math.round(flingVY), 0,
                Math.round(Math.max(0f, contentW() - getWidth())),
                Math.round(minScrollY()), Math.round(maxScrollY()));
    }

    @Override public void computeScroll() {
        if (fling != null && fling.computeScrollOffset()) {
            scrollX = fling.getCurrX();
            scrollY = fling.getCurrY();
        if (listener != null) listener.onPosition();
            clampScroll();
            if (advanceIfNeeded() && (Math.abs(flingVX) > 200f || Math.abs(flingVY) > 200f)) {
                // بنكمّل بنفس سرعة السحب من مكان الصفحة الجديدة
                fling.forceFinished(true);
                startFling();
            }
            postInvalidateOnAnimation();
        }
    }

    private Placed hitTest(float x, float y) {
        float cw = contentW(), ch = contentH();
        float ox = cw < getWidth() ? (getWidth() - cw) / 2f : -scrollX;
        float oy = (!continuous && ch < getHeight()) ? (getHeight() - ch) / 2f : -scrollY;
        float px = (x - ox) / zoom;
        float py = (y - oy) / zoom;
        Placed best = null;
        float bestDist = Float.MAX_VALUE;
        for (Sheet s : sheets) {
            float shift = s.offset * pageH;
            for (Placed p : s.placed) {
                if (p.kind != WORD && p.kind != AYAH_MARK) continue;
                if (p.ayah == null) continue;
                float ly = py - shift;
                if (ly >= p.lineTop && ly <= p.lineBottom && px >= p.x - Ui.dp(getContext(), 3)
                        && px <= p.x + p.width + Ui.dp(getContext(), 3)) {
                    float d = Math.abs(px - (p.x + p.width / 2f));
                    if (d < bestDist) { bestDist = d; best = p; }
                }
            }
        }
        return best;
    }
}
