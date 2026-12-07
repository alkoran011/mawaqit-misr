package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * خلفية الشاشة: لون أو تدرّج، ونقش هندسي إسلامي خفيف جدًا فوقه لو الاتجاه فيه نقش.
 * النقش شفافيته منخفضة قصدًا عشان ما يزحمش القراءة.
 */
public final class ThemeBg extends Drawable {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path star = new Path();
    private final int top, bottom;
    private final int patternColor;
    private final float patternAlpha;
    private final boolean gradient;
    private final float tile;

    public ThemeBg(int top, int bottom, boolean gradient, int patternColor, float patternAlpha, float tile) {
        this.top = top;
        this.bottom = bottom;
        this.gradient = gradient;
        this.patternColor = patternColor;
        this.patternAlpha = patternAlpha;
        this.tile = tile;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(1.2f);
    }

    @Override
    public void draw(Canvas canvas) {
        int w = getBounds().width();
        int h = getBounds().height();
        if (gradient) {
            fill.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
        } else {
            fill.setShader(null);
            fill.setColor(top);
        }
        canvas.drawRect(0, 0, w, h, fill);
        fill.setShader(null);

        if (patternAlpha <= 0f) return;
        line.setColor(patternColor);
        line.setAlpha(Math.round(255 * patternAlpha));
        // نجمة ثمانية مفرغة، مكررة على شبكة، من غير أي صور
        float r = tile * 0.34f;
        for (float cy = tile * 0.5f; cy < h + tile; cy += tile) {
            for (float cx = tile * 0.5f; cx < w + tile; cx += tile) {
                star.reset();
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    float x = cx + (float) (Math.cos(a) * r);
                    float y = cy + (float) (Math.sin(a) * r);
                    if (i == 0) star.moveTo(x, y);
                    else star.lineTo(x, y);
                }
                star.close();
                canvas.drawPath(star, line);
            }
        }
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter cf) { }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
