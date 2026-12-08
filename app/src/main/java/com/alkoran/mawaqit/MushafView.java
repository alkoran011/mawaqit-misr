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
    }

    private static Typeface quranFont, titleFont;

    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rosette = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint paper = new Paint();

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

    private final List<Placed> placed = new ArrayList<>();
    private final RectF box = new RectF();
    private float padH, headH, footH, lineH, textSize, titleSize, bismSize;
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
        pageColor = night ? Color.parseColor("#0F1620") : Color.parseColor("#FFFFFF");
        inkColor = night ? Color.parseColor("#EEF1F6") : Color.parseColor("#14181F");
        paper.setColor(pageColor);
        paperBg.setColor(night ? Color.parseColor("#0A0F16") : Color.parseColor("#E9E3D3"));
        setBackgroundColor(pageColor);
    }

    public MushafView(Context c) {
        super(c);
        applyColors();
        if (quranFont == null) {
            try {
                // خط مجمع الملك فهد لعثماني حفص — نفسه المستخدم في المصحف المطبوع
                quranFont = Typeface.createFromAsset(c.getAssets(), "fonts/UthmanicHafs.ttf");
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

    public void setListener(Listener l) { this.listener = l; }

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
    float maxScrollYForTests() { return Math.max(0f, pageH * zoom - getHeight()); }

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
    int lineCountForTests() { return page == null ? 0 : page.lines.size(); }

    /** عرض كل سطر مرسوم بالنسبة لعرض الصفحة المتاح (للاختبارات: لازم يقرب من واحد). */
    float[] lineFillForTests() {
        float[] out = new float[LINES];
        float avail = pageW - 2 * padH;
        for (int i = 0; i < out.length; i++) out[i] = 0f;
        int line = -1;
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        float lastTop = -1;
        int idx = 0;
        for (Placed p : placed) {
            if (p.kind != WORD && p.kind != AYAH_MARK) continue;
            if (Math.abs(p.lineTop - lastTop) > 0.5f) {
                if (lastTop >= 0 && idx < out.length) {
                    out[idx] = (maxX - minX) / avail;
                    idx++;
                }
                lastTop = p.lineTop;
                minX = Float.MAX_VALUE;
                maxX = -Float.MAX_VALUE;
            }
            minX = Math.min(minX, p.x);
            maxX = Math.max(maxX, p.x + p.width);
        }
        if (lastTop >= 0 && idx < out.length) out[idx] = (maxX - minX) / avail;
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
        placed.clear();
        if (page == null || viewW <= 0 || viewH <= 0) return;
        int w = viewW, h = viewH;

        float margin = Ui.dp(getContext(), 8);
        pageW = w - 2 * margin;
        // الورقة بتاخد قد السطور بالظبط (بنسبة المصحف المطبوع كحد أدنى)، والباقي من
        // الشاشة يبقى حوالين الورقة، فمفيش فراغ كبير جوه الصفحة ولا سطور متباعدة
        pageH = Math.min(h - 2 * margin, Math.max(pageW * PAGE_RATIO, h * 0.80f));

        padH = Ui.dp(getContext(), 11);
        headH = Math.max(Ui.dp(getContext(), 20), pageH * 0.042f);
        footH = Math.max(Ui.dp(getContext(), 18), pageH * 0.040f);

        float avail = pageW - 2 * padH;
        float linesArea = pageH - headH - footH;

        // أكبر حجم خط بتطلع بيه أوسع سطر في الصفحة من غير ما يتعدّى الهامش
        textSize = Math.max(Ui.dp(getContext(), 7), avail * 0.055f);
        float minGapFactor = 0.16f;
        while (textSize > Ui.dp(getContext(), 5)) {
            ink.setTextSize(textSize);
            ink.setTypeface(quranFont);
            float widest = 0f;
            for (Mushaf.Line line : page.lines) {
                if (line.words.isEmpty()) continue;
                float sum = 0;
                int n = 0;
                for (Mushaf.Word word : line.words) {
                    sum += textWidth(word.text);
                    n++;
                }
                sum += textSize * minGapFactor * Math.max(0, n - 1);
                widest = Math.max(widest, sum);
            }
            if (widest <= avail) break;
            textSize -= Math.max(0.5f, textSize * 0.02f);
        }
        ink.setTextSize(textSize);
        ink.setTypeface(quranFont);
        ink.setColor(inkColor);
        ink.setTextAlign(Paint.Align.LEFT);

        titleSize = Math.min(textSize * 0.92f, headH * 0.78f);
        bismSize = textSize * 0.92f;

        // السطور متلاصقة زي المطبوع (تباعد ثابت مع حجم الخط)، والمساحة الزايدة تروح
        // هوامش فوق وتحت جوه الورقة، والصفحة اللي فيها سطور أقل بتتفرش على المساحة كلها
        int nLines = Math.max(1, page.lines.size());
        lineH = Math.min(textSize * 1.58f, linesArea / nLines);
        float blockTop = headH + Math.max(0f, (linesArea - lineH * nLines) / 2f);

        Paint.FontMetrics fm = ink.getFontMetrics();
        float inkHeight = fm.descent - fm.ascent;
        float baseOffset = (lineH - inkHeight) / 2f - fm.ascent;
        float minGap = textSize * minGapFactor;

        for (int i = 0; i < page.lines.size(); i++) {
            Mushaf.Line line = page.lines.get(i);
            float top = blockTop + i * lineH;
            float baseline = top + baseOffset;

            if (line.title != null || line.bismillah != null) {
                boolean isTitle = line.title != null;
                Placed p = new Placed();
                p.kind = isTitle ? TITLE : BISMILLAH;
                p.text = isTitle ? line.title : line.bismillah;
                ink.setTextSize(isTitle ? titleSize : bismSize);
                ink.setTypeface(isTitle ? titleFont : quranFont);
                p.width = ink.measureText(p.text);
                if (p.width > avail) {
                    float shrink = avail / p.width;
                    float size = (isTitle ? titleSize : bismSize) * shrink;
                    ink.setTextSize(size);
                    p.width = ink.measureText(p.text);
                }
                p.x = pageW / 2f - p.width / 2f;
                p.baseline = baseline;
                p.lineTop = top;
                p.lineBottom = top + lineH;
                placed.add(p);
                ink.setTextSize(textSize);
                ink.setTypeface(quranFont);
                continue;
            }
            if (line.words.isEmpty()) continue;

            int n = line.words.size();
            float sum = 0;
            for (Mushaf.Word word : line.words) {
                sum += textWidth(word.text);
            }
            // كل سطر ممتد من الهامش لليهامش: المسافة بين الكلمات بتتوزّع على السطر كله
            float gap = n > 1 ? (avail - sum) / (n - 1) : 0f;
            if (gap < minGap) gap = minGap;

            float x = pageW - padH;
            for (Mushaf.Word word : line.words) {
                Placed p = new Placed();
                p.kind = word.end ? AYAH_MARK : WORD;
                p.text = word.text;
                p.ayah = word.ayah;
                p.width = textWidth(word.text);
                p.x = x - p.width;
                p.baseline = baseline;
                p.lineTop = top;
                p.lineBottom = top + lineH;
                placed.add(p);
                x -= p.width + gap;
            }
        }
        laidW = viewW;
        laidH = viewH;
        clampScroll();
        invalidate();
    }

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
        float oy = ch < h ? (h - ch) / 2f : -scrollY;
        canvas.translate(ox, oy + dragY);
        canvas.scale(zoom, zoom);

        // الورقة
        paper.setColor(pageColor);
        canvas.drawRect(0, 0, pageW, pageH, paper);
        box.set(0.5f, 0.5f, pageW - 0.5f, pageH - 0.5f);
        float radius = Ui.dp(getContext(), 3);
        canvas.drawRoundRect(box, radius, radius, border);

        drawBands(canvas);

        drawPlaying(canvas);
        if (bookmark != null) drawMark(canvas, w);

        ink.setTextAlign(Paint.Align.LEFT);
        for (Placed p : placed) {
            if (p.kind == TITLE) {
                ink.setTypeface(titleFont);
                ink.setTextSize(titleSize);
                ink.setColor(Ui.GOLD_DEEP);
                canvas.drawText(p.text, p.x, p.baseline, ink);
                ink.setTypeface(quranFont);
                ink.setTextSize(textSize);
            } else if (p.kind == BISMILLAH) {
                ink.setTextSize(bismSize);
                ink.setColor(Ui.GOLD_DEEP);
                canvas.drawText(p.text, p.x, p.baseline, ink);
                ink.setTextSize(textSize);
            } else if (p.kind == AYAH_MARK) {
                // علامة الآية في خط مجمع الملك فهد مرسومة وردة ورقمها جواها
                ink.setTextSize(textSize);
                ink.setColor(inkColor);
                canvas.drawText(p.text, p.x, p.baseline, ink);
            } else {
                ink.setColor(inkColor);
                canvas.drawText(p.text, p.x, p.baseline, ink);
            }
        }
        canvas.restore();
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

        gold.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("صفحة " + Mushaf.arabic(page.number), padH * 0.7f, headBase, gold);

        if (page.surahNames != null && page.surahNames.length() > 0) {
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

    private boolean canScrollY() { return contentH() > getHeight() + 1f; }

    private boolean canScrollX() { return contentW() > getWidth() + 1f; }

    private void clampScroll() {
        float maxX = Math.max(0f, contentW() - getWidth());
        float maxY = Math.max(0f, contentH() - getHeight());
        scrollX = Math.max(0f, Math.min(maxX, scrollX));
        scrollY = Math.max(0f, Math.min(maxY, scrollY));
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
                        fling.fling(Math.round(scrollX), Math.round(scrollY),
                                -Math.round(vx), -Math.round(vy), 0,
                                Math.round(Math.max(0f, contentW() - getWidth())),
                                0, Math.round(Math.max(0f, contentH() - getHeight())));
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

    @Override public void computeScroll() {
        if (fling != null && fling.computeScrollOffset()) {
            scrollX = fling.getCurrX();
            scrollY = fling.getCurrY();
            clampScroll();
            postInvalidateOnAnimation();
        }
    }

    private Placed hitTest(float x, float y) {
        float cw = contentW(), ch = contentH();
        float ox = cw < getWidth() ? (getWidth() - cw) / 2f : -scrollX;
        float oy = ch < getHeight() ? (getHeight() - ch) / 2f : -scrollY;
        float px = (x - ox) / zoom;
        float py = (y - oy) / zoom;
        Placed best = null;
        float bestDist = Float.MAX_VALUE;
        for (Placed p : placed) {
            if (p.kind != WORD && p.kind != AYAH_MARK) continue;
            if (p.ayah == null) continue;
            if (py >= p.lineTop && py <= p.lineBottom && px >= p.x - Ui.dp(getContext(), 3)
                    && px <= p.x + p.width + Ui.dp(getContext(), 3)) {
                float d = Math.abs(px - (p.x + p.width / 2f));
                if (d < bestDist) { bestDist = d; best = p; }
            }
        }
        return best;
    }
}
