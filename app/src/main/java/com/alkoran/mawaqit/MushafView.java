package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws one mushaf page on a fixed line grid: fifteen lines, justified to the page width,
 * ayah markers in place, and never a line that runs under the frame.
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

    private Mushaf.Page page;
    private String bookmark;
    private String playing;
    private Listener listener;

    private static final int WORD = 0, TITLE = 1, BISMILLAH = 2;

    private static final class Placed {
        String text;
        String ayah;
        int kind;
        float x, baseline, width, lineTop, lineBottom;
    }

    private final List<Placed> placed = new ArrayList<>();
    private final RectF box = new RectF();
    private float padH, headerH, lineH, textSize, titleSize, bismSize, bottomPad;
    private int laidW = -1, laidH = -1;
    private float downX, downY;
    private float dragY;
    private boolean dragging;
    private float zoom = 1f, panX = 0f, panY = 0f;
    private final Paint paper = new Paint();
    private int pageColor = Color.WHITE, inkColor = Color.BLACK;
    private boolean night;

    /** لون الورقة والحبر: ورقة بيضا نهارًا، وورقة غامقة وحبر فاتح ليلًا. */
    private void applyColors() {
        int mode = getContext().getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        night = mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        pageColor = night ? Color.parseColor("#0F1620") : Color.parseColor("#FFFFFF");
        inkColor = night ? Color.parseColor("#EEF1F6") : Color.parseColor("#14181F");
        paper.setColor(pageColor);
        setBackgroundColor(pageColor);
    }
    private ScaleGestureDetector scaleDetector;

    public MushafView(Context c) {
        super(c);
        applyColors();
        if (quranFont == null) {
            try {
                quranFont = Typeface.createFromAsset(c.getAssets(), "fonts/AmiriQuran.ttf");
            } catch (Exception e) {
                quranFont = Ui.body(c);
            }
            try {
                titleFont = Typeface.createFromAsset(c.getAssets(), "fonts/amiri_bold.ttf");
            } catch (Exception e) {
                titleFont = Ui.display(c);
            }
        }
        scaleDetector = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                setZoom(zoom * d.getScaleFactor());
                return true;
            }
        });
        border.setStyle(Paint.Style.STROKE);
        border.setColor(0x33E8C46A);
        border.setStrokeWidth(Ui.dp(c, 1));
        mark.setColor(Ui.GOLD);
    }

    public void setListener(Listener l) { this.listener = l; }

    /** 1 = the whole page, more = a closer look at the same page. */
    public void setZoom(float z) {
        float next = Math.max(1f, Math.min(3f, z));
        if (Math.abs(next - zoom) < 0.01f) return;
        zoom = next;
        if (zoom == 1f) { panX = 0; panY = 0; }
        clampPan();
        invalidate();
    }

    public float zoom() { return zoom; }

    public void setPage(Mushaf.Page p) {
        this.page = p;
        // الحجم مش بيتغير بين الصفحتين، فـ onSizeChanged مش هيتنادى تاني، والتخطيط لازم يتعمل هنا
        layoutPage(getWidth(), getHeight());
        requestLayout();
        invalidate();
    }

    /** إزاحة السحب الحالية (للاختبارات: لازم ترجع صفر بعد ما الإصبع يتشال). */
    float dragOffsetForTests() {
        return dragY;
    }

    /** آخر خط سفلي في الصفحة المعروضة (للاختبارات: بيقيس إن الصفحة مالية الشاشة). */
    float bottomOfLastLineForTests() {
        float m = 0f;
        for (Placed p : placed) m = Math.max(m, p.lineBottom);
        return m;
    }

    /** رقم الصفحة المعروضة دلوقتي (للاختبارات ولشريط الحالة). */
    public int pageNumber() {
        return page == null ? 0 : page.number;
    }

    /** الآية اللي بتتقرا دلوقتي، أو null لما الصوت يقف. */
    public void setPlaying(String ayah) {
        this.playing = ayah;
        invalidate();
    }

    /**
     * لو الصفحة مكبّرة، بيزحزحها عشان الآية اللي بتتقرا تبان في وسط الشاشة.
     * على الحجم العادي الصفحة كلها ظاهرة، فمفيش زحزحة.
     */
    public void focusAyah(String key) {
        if (zoom <= 1.01f) return;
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
        // بنوسّط الآية أفقيًا كمان، عشان على التكبير تبان كاملة مش مقصوصة
        panY = getHeight() / 2f - ((top + bottom) / 2f) * zoom;
        panX = getWidth() / 2f - ((left + right) / 2f) * zoom;
        clampPan();
        invalidate();
    }

    /** إزاحة الصفحة المكبّرة (للاختبارات). */
    float panYForTests() {
        return panY;
    }

    float panXForTests() {
        return panX;
    }

    public String playing() {
        return playing;
    }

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

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        layoutPage(w, h);
    }

    private float textWidth(String s) {
        return ink.measureText(s);
    }

    private void layoutPage(int viewW, int viewH) {
        placed.clear();
        if (page == null || viewW <= 0 || viewH <= 0) return;
        int w = Math.round(viewW);
        int h = Math.round(viewH);
        padH = Ui.dp(getContext(), 15);
        headerH = Ui.dp(getContext(), 26);
        bottomPad = Ui.dp(getContext(), 6);

        int lines = Math.max(1, page.lines.size());
        float grid = Math.max(15, lines);
        float area = h - headerH - bottomPad;
        // A page that carries fewer lines (a surah ending) still fills the page: the lines spread
        // over the same 15-line grid area instead of sitting at the top.
        lineH = area / lines;
        if (lines >= grid) lineH = area / grid;

        float avail = w - 2 * padH;

        // Largest size at which the widest line fits the width and the tallest glyphs fit the line.
        // A line that still runs past the left margin is a cut line, so there is no floor here:
        // the size keeps shrinking until every line of the page sits inside the frame.
        textSize = lineH * 0.76f;
        float smallest = Math.max(6f, Ui.dp(getContext(), 4));
        while (true) {
            ink.setTextSize(textSize);
            ink.setTypeface(quranFont);
            Paint.FontMetrics fm = ink.getFontMetrics();
            boolean fits = (fm.descent - fm.ascent) <= lineH * 0.88f;
            if (fits) {
                float gapNeeded = textSize * 0.20f;
                for (Mushaf.Line line : page.lines) {
                    if (line.words.isEmpty()) continue;
                    float sum = 0;
                    for (Mushaf.Word word : line.words) sum += textWidth(word.text);
                    // a little slack: Arabic marks sit outside the advance width, and a word
                    // must never poke past the page margin
                    if (sum + gapNeeded * (line.words.size() - 1) > avail - textSize * 0.2f) { fits = false; break; }
                }
            }
            if (fits || textSize <= smallest) break;
            textSize -= 1f;
        }
        ink.setTextSize(textSize);
        ink.setTypeface(quranFont);
        ink.setColor(inkColor);
        ink.setTextAlign(Paint.Align.LEFT);

        titleSize = Math.min(lineH * 0.40f, textSize * 0.95f);
        bismSize = Math.min(lineH * 0.44f, textSize * 0.95f);

        Paint.FontMetrics fm = ink.getFontMetrics();
        float inkHeight = fm.descent - fm.ascent;
        float baseOffset = (lineH - inkHeight) / 2f - fm.ascent;
        float minGap = textSize * 0.20f;

        for (int i = 0; i < page.lines.size(); i++) {
            Mushaf.Line line = page.lines.get(i);
            float top = headerH + i * lineH;
            float baseline = top + baseOffset;

            if (line.title != null || line.bismillah != null) {
                boolean isTitle = line.title != null;
                Placed p = new Placed();
                p.kind = isTitle ? TITLE : BISMILLAH;
                p.text = isTitle ? line.title : line.bismillah;
                ink.setTextSize(isTitle ? titleSize : bismSize);
                ink.setTypeface(isTitle ? titleFont : quranFont);
                p.width = ink.measureText(p.text);
                if (p.width > avail) {                       // never let the heading run past the frame
                    float shrink = avail / p.width;
                    float size = (isTitle ? titleSize : bismSize) * shrink;
                    ink.setTextSize(size);
                    p.width = ink.measureText(p.text);
                }
                p.x = w / 2f - p.width / 2f;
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
            for (Mushaf.Word word : line.words) sum += textWidth(word.text);
            // السطر بيتشد لآخر الهامش الشمال زي صفحة المصحف المطبوعة: الآيات متصلة في نفس
            // السطر ومفيش فراغ في آخره. السطر القصير جدًا (كلمتين أو تلاتة) مايتشدّش
            // لمسافة كبيرة، بيفضل على مسافته الطبيعية.
            float gap = n > 1 ? (avail - sum) / (n - 1) : 0;
            if (n < 4 || gap < minGap || gap > textSize * 1.5f) gap = minGap;

            float x = w - padH;
            for (Mushaf.Word word : line.words) {
                Placed p = new Placed();
                p.kind = WORD;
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
        laidW = Math.round(viewW);
        laidH = Math.round(viewH);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (page == null) return;
        int w = getWidth();
        int h = getHeight();
        // لو المقاس الحقيقي اتغير بعد آخر تخطيط، الصفحة بتتخطّط تاني قبل الرسم
        if (w != laidW || h != laidH) {
            layoutPage(getWidth(), getHeight());
            w = getWidth();
            h = getHeight();
        }
        canvas.save();
        canvas.translate(0, dragY);
        canvas.translate(panX, panY);
        canvas.scale(zoom, zoom);
        applyColors();
        canvas.drawRect(0, 0, w, h, paper);

        box.set(padH * 0.5f, headerH * 0.45f, w - padH * 0.5f, h - bottomPad * 0.5f);
        float radius = Ui.dp(getContext(), 10);
        canvas.drawRoundRect(box, radius, radius, border);

        gold.setTypeface(Ui.body(getContext()));
        gold.setTextSize(Ui.dp(getContext(), 11));
        gold.setTextAlign(Paint.Align.RIGHT);
        gold.setColor(Ui.GOLD_DEEP);
        canvas.drawText("الجزء " + Mushaf.arabic(page.juz), w - padH * 1.6f,
                headerH - Ui.dp(getContext(), 8), gold);
        gold.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(Mushaf.arabic(page.number), padH * 1.6f,
                headerH - Ui.dp(getContext(), 8), gold);
        if (page.surahNames.length() > 0) {
            gold.setTextAlign(Paint.Align.CENTER);
            gold.setColor(Ui.GOLD);
            gold.setTextSize(Ui.dp(getContext(), 12));
            canvas.drawText(page.surahNames, w / 2f, headerH - Ui.dp(getContext(), 8), gold);
        }

        drawPlaying(canvas);
        if (bookmark != null) drawMark(canvas, w);

        ink.setTextAlign(Paint.Align.LEFT);
        for (Placed p : placed) {
            if (p.kind == TITLE) {
                ink.setTypeface(titleFont);
                ink.setTextSize(titleSize);
                ink.setColor(Ui.GOLD);
                canvas.drawText(p.text, p.x, p.baseline, ink);
                ink.setTypeface(quranFont);
                ink.setTextSize(textSize);
            } else if (p.kind == BISMILLAH) {
                ink.setTextSize(bismSize);
                ink.setColor(Ui.GOLD_DEEP);
                canvas.drawText(p.text, p.x, p.baseline, ink);
                ink.setTextSize(textSize);
            } else {
                ink.setColor(inkColor);
                canvas.drawText(p.text, p.x, p.baseline, ink);
            }
        }
        canvas.restore();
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
        int line = 0;
        float left = 0, right = 0, top = 0, bottom = 0;
        boolean open = false;
        for (int i = 0; i <= placed.size(); i++) {
            Placed p = i < placed.size() ? placed.get(i) : null;
            boolean marked = p != null && p.kind == WORD && key.equals(p.ayah);
            if (marked) {
                int pLine = Math.round(p.lineTop);
                if (!open || pLine != line) {
                    if (open) out.add(new float[]{left, top, right, bottom});
                    line = pLine;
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
        float barTop = top + lineH * 0.20f;
        float barBottom = bottom - lineH * 0.20f;
        // the bar always sits in the right margin, so every marked line reads the same
        float barX = w - padH * 0.45f - barW;
        canvas.drawRoundRect(barX, barTop, barX + barW, barBottom, barW / 2f, barW / 2f, mark);

        Paint hair = new Paint(Paint.ANTI_ALIAS_FLAG);
        hair.setColor(0x99E8C46A);
        hair.setStrokeWidth(Ui.dp(getContext(), 1.2f));
        float y = bottom - Ui.dp(getContext(), 2);
        canvas.drawLine(left - Ui.dp(getContext(), 2), y, right + Ui.dp(getContext(), 2), y, hair);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getPointerCount() > 1 || scaleDetector.isInProgress()) {
            scaleDetector.onTouchEvent(e);
            return true;
        }
        if (zoom > 1f) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getX();
                    downY = e.getY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    panX += e.getX() - downX;
                    panY += e.getY() - downY;
                    downX = e.getX();
                    downY = e.getY();
                    clampPan();
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    return true;
                default:
                    return super.onTouchEvent(e);
            }
        }
        float slop = Ui.dp(getContext(), 24);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                dragY = 0f;
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                float mdy = e.getY() - downY;
                float mdx = e.getX() - downX;
                if (!dragging && Math.abs(mdy) > slop && Math.abs(mdy) > Math.abs(mdx)) {
                    dragging = true;
                }
                if (dragging) {
                    // الصفحة بتمشي مع الإصبع، ومقاومة خفيفة في الطرفين عشان تبقى ناعمة
                    dragY = mdy * 0.9f;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                if (dragging) {
                    dragging = false;
                    boolean next = dy < 0;   // سحب لفوق = الصفحة اللي بعدها
                    if (Math.abs(dy) > Ui.dp(getContext(), 40) && listener != null) {
                        listener.onSwipe(next);
                    }
                    settleDrag();
                    return true;
                }
                if (Math.abs(dx) > Ui.dp(getContext(), 44) && Math.abs(dx) > Math.abs(dy)) {
                    if (listener != null) listener.onSwipe(dx > 0);
                    settleDrag();
                    return true;
                }
                if (Math.abs(dx) < Ui.dp(getContext(), 44) && Math.abs(dy) < Ui.dp(getContext(), 44)) {
                    Placed hit = hitTest(e.getX(), e.getY());
                    if (hit != null && listener != null) listener.onAyah(hit.ayah);
                }
                settleDrag();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    /** الصفحة بترجع لمكانها بهدوء بعد ما الإصبع يتشال (خطوات قليلة، من غير أي تعليق). */
    private void settleDrag() {
        if (dragY == 0f) {
            invalidate();
            return;
        }
        final int[] steps = {8};
        post(new Runnable() {
            @Override public void run() {
                dragY *= 0.55f;
                steps[0]--;
                if (steps[0] <= 0 || Math.abs(dragY) < 1f) {
                    dragY = 0f;
                } else {
                    postOnAnimation(this);
                }
                invalidate();
            }
        });
    }

    private void clampPan() {
        float w = getWidth(), h = getHeight();
        float minX = w - w * zoom;
        float minY = h - h * zoom;
        panX = Math.max(minX, Math.min(0, panX));
        panY = Math.max(minY, Math.min(0, panY));
    }

    private Placed hitTest(float x, float y) {
        x = (x - panX) / zoom;
        y = (y - panY) / zoom;
        Placed best = null;
        float bestDist = Float.MAX_VALUE;
        for (Placed p : placed) {
            if (p.kind != WORD || p.ayah == null) continue;
            if (y >= p.lineTop && y <= p.lineBottom && x >= p.x - Ui.dp(getContext(), 3)
                    && x <= p.x + p.width + Ui.dp(getContext(), 3)) {
                float d = Math.abs(x - (p.x + p.width / 2f));
                if (d < bestDist) { bestDist = d; best = p; }
            }
        }
        return best;
    }
}
