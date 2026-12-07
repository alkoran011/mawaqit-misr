package com.alkoran.mawaqit;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.View;

/** Compass that turns with the phone and points at the Kaaba. */
public class QiblaView extends View implements SensorEventListener {

    private final SensorManager sensorManager;
    private final Sensor rotationSensor;
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint northPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final Paint kaabaFront = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint kaabaSide = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint kaabaTop = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint kaabaGold = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint kaabaShadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Path face = new android.graphics.Path();
    private boolean night = false;

    private float azimuth = 0f;
    private boolean hasSensor = true;
    private double qibla = 136.0;
    private boolean aligned = false;

    public QiblaView(Context context) {
        super(context);
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        rotationSensor = sensorManager == null ? null : sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        hasSensor = rotationSensor != null;

        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(4f);
        ringPaint.setColor(Color.parseColor("#2A3A55"));

        tickPaint.setStrokeWidth(3f);
        tickPaint.setColor(Color.parseColor("#3E5578"));

        needlePaint.setStyle(Paint.Style.FILL);
        needlePaint.setColor(Color.parseColor("#E8C46A"));

        northPaint.setStyle(Paint.Style.FILL);
        northPaint.setColor(Color.parseColor("#4ADE80"));

        kaabaFront.setStyle(Paint.Style.FILL);
        kaabaFront.setColor(Color.parseColor("#15161A"));
        kaabaSide.setStyle(Paint.Style.FILL);
        kaabaSide.setColor(Color.parseColor("#0A0B0E"));
        kaabaTop.setStyle(Paint.Style.FILL);
        kaabaTop.setColor(Color.parseColor("#22242A"));
        kaabaGold.setStyle(Paint.Style.FILL);
        kaabaGold.setColor(Color.parseColor("#E8C46A"));
        kaabaShadow.setStyle(Paint.Style.FILL);
        kaabaShadow.setColor(Color.parseColor("#66000000"));

        textPaint.setColor(Color.parseColor("#8FA0B8"));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(34f);
    }

    public void setQibla(double degrees) {
        qibla = degrees;
        invalidate();
    }

    public boolean hasSensor() { return hasSensor; }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        int mode = getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        night = mode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        if (rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float[] r = new float[9];
        SensorManager.getRotationMatrixFromVector(r, event.values);
        float[] o = new float[3];
        SensorManager.getOrientation(r, o);
        float deg = (float) Math.toDegrees(o[0]);
        if (deg < 0) deg += 360f;
        // light smoothing so the needle does not jitter
        azimuth = azimuth + 0.18f * shortestDelta(deg, azimuth);
        if (azimuth < 0) azimuth += 360f;
        if (azimuth >= 360f) azimuth -= 360f;
        aligned = Math.abs(shortestDelta((float) qibla, azimuth)) < 4f;
        invalidate();
    }

    private static float shortestDelta(float to, float from) {
        float d = (to - from) % 360f;
        if (d > 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return d;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        float radius = Math.min(w, h) / 2f - 118f;

        canvas.drawCircle(cx, cy, radius, ringPaint);

        for (int deg = 0; deg < 360; deg += 15) {
            float len = (deg % 90 == 0) ? 22f : 12f;
            double a = Math.toRadians(deg - azimuth);
            float x1 = (float) (cx + Math.sin(a) * radius);
            float y1 = (float) (cy - Math.cos(a) * radius);
            float x2 = (float) (cx + Math.sin(a) * (radius - len));
            float y2 = (float) (cy - Math.cos(a) * (radius - len));
            canvas.drawLine(x1, y1, x2, y2, tickPaint);
        }

        // cardinal letters, rotated with the phone
        String[] cardinals = {"شمال", "شرق", "جنوب", "غرب"};
        textPaint.setTextSize(24f);
        for (int i = 0; i < 4; i++) {
            double a = Math.toRadians(i * 90 - azimuth);
            float x = (float) (cx + Math.sin(a) * (radius - 52f));
            float y = (float) (cy - Math.cos(a) * (radius - 52f)) + 12f;
            canvas.drawText(cardinals[i], x, y, i == 0 ? northPaint : textPaint);
        }

        // سهم رفيع من المركز لحد ناحية القبلة، وفي آخره مجسم الكعبة
        double qa = Math.toRadians(qibla - azimuth);
        float reach = radius + 2f;
        float kx = (float) (cx + Math.sin(qa) * reach);
        float ky = (float) (cy - Math.cos(qa) * reach);
        // الكعبة بره الدايرة على نفس الاتجاه، والسهم جوه هو اللي بيشاور عليها
        float cube = Math.min(w, h) * 0.042f;
        float out = radius + cube * 1.45f;
        float kx2 = (float) (cx + Math.sin(qa) * out);
        float ky2 = (float) (cy - Math.cos(qa) * out);

        needlePaint.setStrokeWidth(6f);
        needlePaint.setStyle(Paint.Style.STROKE);
        needlePaint.setColor(aligned ? Color.parseColor("#4ADE80") : Color.parseColor("#E8C46A"));
        canvas.drawLine(cx, cy, kx, ky, needlePaint);
        needlePaint.setStyle(Paint.Style.FILL);
        needlePaint.setColor(Color.parseColor("#E8C46A"));

        drawKaaba(canvas, kx2, ky2, cube);

        textPaint.setTextSize(28f);
        canvas.drawText(aligned ? "أنت في اتجاه القبلة" : "حرّك الهاتف حتى تصطف السهم",
                cx, cy + radius * 0.74f, textPaint);
        textPaint.setTextSize(34f);
    }

    /**
     * مجسم الكعبة: مكعب بحزام ذهبي وباب، مرسوم بالـCanvas نفسه (مفيش صور ولا OpenGL
     * ولا أي ملف من بره). بيتحرك مع البوصلة، وثابت في مكانه لو الحساس مش متاح.
     */
    private void drawKaaba(Canvas canvas, float x, float y, float s) {
        float h = s * 1.18f;
        float d = s * 0.42f;
        float dy = d * 0.62f;

        kaabaShadow.setColor(night ? Color.parseColor("#55000000") : Color.parseColor("#33000000"));
        oval.set(x - s * 1.25f, y - s * 0.16f, x + s * 1.5f, y + s * 0.30f);
        canvas.drawOval(oval, kaabaShadow);

        face.reset();
        face.moveTo(x + s, y - h);
        face.lineTo(x + s + d, y - h - dy);
        face.lineTo(x + s + d, y - dy);
        face.lineTo(x + s, y);
        face.close();
        canvas.drawPath(face, kaabaSide);

        kaabaFront.setColor(night ? Color.parseColor("#14151A") : Color.parseColor("#1B1D22"));
        face.reset();
        face.addRect(x - s, y - h, x + s, y, android.graphics.Path.Direction.CW);
        canvas.drawPath(face, kaabaFront);

        face.reset();
        face.moveTo(x - s, y - h);
        face.lineTo(x - s + d, y - h - dy);
        face.lineTo(x + s + d, y - h - dy);
        face.lineTo(x + s, y - h);
        face.close();
        canvas.drawPath(face, kaabaTop);

        float bandTop = y - h + h * 0.26f;
        float bandH = Math.max(2f, h * 0.11f);
        face.reset();
        face.addRect(x - s, bandTop, x + s, bandTop + bandH, android.graphics.Path.Direction.CW);
        canvas.drawPath(face, kaabaGold);
        face.reset();
        face.moveTo(x + s, bandTop);
        face.lineTo(x + s + d, bandTop - dy);
        face.lineTo(x + s + d, bandTop - dy + bandH);
        face.lineTo(x + s, bandTop + bandH);
        face.close();
        canvas.drawPath(face, kaabaGold);

        float doorW = s * 0.40f;
        float doorH = h * 0.52f;
        float doorX = x + s - doorW - s * 0.16f;
        float doorY = y - h + h * 0.48f;
        face.reset();
        face.addRect(doorX, doorY, doorX + doorW, doorY + doorH, android.graphics.Path.Direction.CW);
        canvas.drawPath(face, kaabaGold);

        float stoneY = y - h + h * 0.36f;
        face.reset();
        face.addRect(x - s, stoneY, x - s + s * 0.30f, stoneY + Math.max(2f, h * 0.05f),
                android.graphics.Path.Direction.CW);
        canvas.drawPath(face, kaabaTop);
    }

}
