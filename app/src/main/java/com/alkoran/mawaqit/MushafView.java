package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Draws one mushaf page: fifteen lines, justified to the page width, ayah markers in place. */
public class MushafView extends View {

    public interface Listener {
        void onAyah(String ayah);
        void onSwipe(boolean next);
    }

    private static Typeface quranFont, titleFont;

    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlight = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Mushaf.Page page;
    private String bookmark;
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
    private float padH, headerH, lineH, textSize, titleSize, bismSize;
    private float downX, downY;

    public MushafView(Context c) {
        super(c);
        setBackgroundColor(Ui.BG);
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
        border.setStyle(Paint.Style.STROKE);
        border.setColor(0x33E8C46A);
        border.setStrokeWidth(Ui.dp(c, 1));
        highlight.setColor(0x2EE8C46A);
    }

    public void setListener(Listener l) { this.listener = l; }

    public void setPage(Mushaf.Page p) {
        this.page = p;
        requestLayout();
        invalidate();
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

    private void layoutPage(int w, int h) {
        placed.clear();
        if (page == null || w <= 0 || h <= 0) return;
        padH = Ui.dp(getContext(), 9);
        headerH = Ui.dp(getContext(), 34);
        float bottomPad = Ui.dp(getContext(), 6);
        int count = Math.max(15, page.lines.size());
        float baseLineH = (h - headerH - bottomPad) / count;
        // a short page keeps a mushaf-like line spacing instead of stretching to the full height
        lineH = Math.min((h - headerH - bottomPad) / Math.max(1, page.lines.size()), baseLineH * 1.35f);
        // a page that ends a surah has fewer lines: centre the block instead of leaving it at the top
        float topShift = (count - page.lines.size()) * lineH / 2f;
        float avail = w - 2 * padH;

        // The biggest size at which every line still fits the page width.
        textSize = lineH * 0.72f;
        float floor = lineH * 0.38f;
        while (textSize > floor) {
            ink.setTextSize(textSize);
            ink.setTypeface(quranFont);
            boolean fits = true;
            float minGap = textSize * 0.20f;
            for (Mushaf.Line line : page.lines) {
                if (line.words.isEmpty()) continue;
                float sum = 0;
                for (Mushaf.Word word : line.words) sum += textWidth(word.text);
                if (sum + minGap * (line.words.size() - 1) > avail) { fits = false; break; }
            }
            if (fits) break;
            textSize -= 1f;
        }
        ink.setTextSize(textSize);
        ink.setTypeface(quranFont);
        ink.setColor(Ui.TEXT);
        ink.setTextAlign(Paint.Align.LEFT);
        titleSize = lineH * 0.50f;
        bismSize = lineH * 0.56f;

        Paint.FontMetrics fm = ink.getFontMetrics();
        float baseOffset = -(fm.ascent + fm.descent) / 2f;
        float minGap = textSize * 0.20f;

        for (int i = 0; i < page.lines.size(); i++) {
            Mushaf.Line line = page.lines.get(i);
            float top = headerH + topShift + i * lineH;
            float baseline = top + lineH / 2f + baseOffset;

            if (line.title != null) {
                Placed p = new Placed();
                p.kind = TITLE;
                p.text = line.title;
                ink.setTextSize(titleSize);
                ink.setTypeface(titleFont);
                p.width = ink.measureText(p.text);
                p.x = w / 2f - p.width / 2f;
                p.baseline = baseline;
                p.lineTop = top;
                p.lineBottom = top + lineH;
                placed.add(p);
                ink.setTextSize(textSize);
                ink.setTypeface(quranFont);
                continue;
            }
            if (line.bismillah != null) {
                Placed p = new Placed();
                p.kind = BISMILLAH;
                p.text = line.bismillah;
                ink.setTextSize(bismSize);
                ink.setTypeface(quranFont);
                p.width = ink.measureText(p.text);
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
            float gap = n > 1 ? (avail - sum) / (n - 1) : 0;
            if (gap < minGap || gap > textSize * 1.35f) gap = minGap;   // short line: right aligned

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
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (page == null) return;
        int w = getWidth();
        int h = getHeight();

        // page frame
        box.set(padH * 0.55f, headerH * 0.55f, w - padH * 0.55f, h - Ui.dp(getContext(), 3));
        float radius = Ui.dp(getContext(), 10);
        canvas.drawRoundRect(box, radius, radius, border);

        // header: juz on the right, page number on the left, surah names in the middle
        gold.setTextAlign(Paint.Align.RIGHT);
        gold.setColor(Ui.GOLD_DEEP);
        gold.setTypeface(Ui.body(getContext()));
        gold.setTextSize(Ui.dp(getContext(), 10));
        canvas.drawText("الجزء " + Mushaf.arabic(page.juz), w - padH * 2f, headerH - Ui.dp(getContext(), 9), gold);
        gold.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(Mushaf.arabic(page.number), padH * 2f, headerH - Ui.dp(getContext(), 9), gold);
        if (page.surahNames.length() > 0) {
            gold.setTextAlign(Paint.Align.CENTER);
            gold.setColor(Ui.GOLD);
            gold.setTextSize(Ui.dp(getContext(), 11));
            canvas.drawText(page.surahNames, w / 2f, headerH - Ui.dp(getContext(), 9), gold);
        }

        // bookmark: a soft gold wash behind the marked ayah
        if (bookmark != null) {
            // one wash per line the marked ayah runs across, not one box per word
            int line = 0;
            float left = 0, right = 0, top = 0, bottom = 0;
            boolean open = false;
            for (Placed p : placed) {
                boolean marked = p.kind == WORD && bookmark.equals(p.ayah);
                if (!marked) continue;
                int pLine = Math.round(p.lineTop);
                if (!open || pLine != line) {
                    if (open) wash(canvas, left, top, right, bottom);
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
            }
            if (open) wash(canvas, left, top, right, bottom);
        }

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
                ink.setColor(Ui.TEXT);
                canvas.drawText(p.text, p.x, p.baseline, ink);
            }
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX();
                downY = e.getY();
                return true;
            case MotionEvent.ACTION_UP:
                float dx = e.getX() - downX;
                float dy = e.getY() - downY;
                float slop = Ui.dp(getContext(), 44);
                if (Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy)) {
                    if (listener != null) listener.onSwipe(dx > 0);
                    return true;
                }
                if (Math.abs(dx) < slop && Math.abs(dy) < slop) {
                    Placed hit = hitTest(e.getX(), e.getY());
                    if (hit != null && listener != null) listener.onAyah(hit.ayah);
                }
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    private void wash(Canvas canvas, float left, float top, float right, float bottom) {
        float pad = Ui.dp(getContext(), 2);
        float r = Ui.dp(getContext(), 4);
        canvas.drawRoundRect(left - pad, top + pad, right + pad, bottom - pad, r, r, highlight);
    }

    private Placed hitTest(float x, float y) {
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
