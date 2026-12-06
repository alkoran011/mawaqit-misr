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
        float radius = Math.min(w, h) / 2f - 12f;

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

        // Kaaba needle
        canvas.save();
        canvas.rotate((float) (qibla - azimuth), cx, cy);
        float tip = radius - 30f;
        canvas.drawCircle(cx, cy - tip, 16f, needlePaint);
        needlePaint.setStrokeWidth(8f);
        needlePaint.setStyle(Paint.Style.STROKE);
        canvas.drawLine(cx, cy, cx, cy - tip, needlePaint);
        needlePaint.setStyle(Paint.Style.FILL);
        canvas.restore();

        textPaint.setTextSize(30f);
        canvas.drawText(aligned ? "أنت في اتجاه القبلة" : "حرّك الهاتف حتى تصطف السهم",
                cx, cy + radius / 2.2f, textPaint);
        textPaint.setTextSize(34f);
    }
}
