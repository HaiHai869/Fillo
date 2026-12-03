package com.example.fillo.ui;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;

import androidx.annotation.ColorInt;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.fillo.R;

/**
 * The Fillo "glass": a navy ring with animated waves that rise as the budget fills up.
 */
public class WaveFillView extends View {

    private final Paint glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint frontWave = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint backWave = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final Path wavePath = new Path();

    private float level;          // shown level 0..1
    private float targetPercent;  // real percent (can be > 100)
    private float phase;
    private int frontColor;
    private int backColor;

    private ValueAnimator phaseAnimator;
    private ValueAnimator levelAnimator;
    private ValueAnimator colorAnimator;

    public WaveFillView(Context context) {
        this(context, null);
    }

    public WaveFillView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;

        glassPaint.setColor(ContextCompat.getColor(context, R.color.white));
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(5f * density);
        ringPaint.setColor(ContextCompat.getColor(context, R.color.navy));

        frontColor = ContextCompat.getColor(context, R.color.teal);
        backColor = ContextCompat.getColor(context, R.color.teal_dark);

        textPaint.setColor(ContextCompat.getColor(context, R.color.navy));
        textPaint.setTextAlign(Paint.Align.CENTER);
        Typeface font = isInEditMode() ? Typeface.DEFAULT_BOLD : ResourcesCompat.getFont(context, R.font.fredoka_bold);
        textPaint.setTypeface(font);
    }

    /** @param fraction spent / budget; values above 1 show a full glass. */
    public void setFill(float fraction, boolean animate) {
        targetPercent = Math.max(0f, fraction) * 100f;
        float target = Math.min(1f, Math.max(0f, fraction));
        if (levelAnimator != null) levelAnimator.cancel();
        if (!animate) {
            level = target;
            invalidate();
            return;
        }
        levelAnimator = ValueAnimator.ofFloat(level, target);
        levelAnimator.setDuration(900);
        levelAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
        levelAnimator.addUpdateListener(a -> {
            level = (float) a.getAnimatedValue();
            invalidate();
        });
        levelAnimator.start();
    }

    public void setWaveColors(@ColorInt int front, @ColorInt int back) {
        if (front == frontColor && back == backColor) return;
        if (colorAnimator != null) colorAnimator.cancel();
        final int startFront = frontColor;
        final int startBack = backColor;
        ArgbEvaluator argb = new ArgbEvaluator();
        colorAnimator = ValueAnimator.ofFloat(0f, 1f);
        colorAnimator.setDuration(400);
        colorAnimator.addUpdateListener(a -> {
            float f = a.getAnimatedFraction();
            frontColor = (int) argb.evaluate(f, startFront, front);
            backColor = (int) argb.evaluate(f, startBack, back);
            invalidate();
        });
        colorAnimator.start();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        phaseAnimator = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
        phaseAnimator.setDuration(2600);
        phaseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        phaseAnimator.setInterpolator(new LinearInterpolator());
        phaseAnimator.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
        phaseAnimator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (phaseAnimator != null) phaseAnimator.cancel();
        if (levelAnimator != null) levelAnimator.cancel();
        if (colorAnimator != null) colorAnimator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        int size = Math.min(getMeasuredWidth(), getMeasuredHeight());
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float cx = w / 2f;
        float cy = h / 2f;
        float stroke = ringPaint.getStrokeWidth();
        float r = Math.min(w, h) / 2f - stroke / 2f;
        float inner = r - stroke / 2f;

        canvas.drawCircle(cx, cy, inner, glassPaint);

        clip.reset();
        clip.addCircle(cx, cy, inner, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);

        if (level > 0.001f) {
            float top = cy - inner;
            float waterY = top + 2 * inner * (1f - level);
            // Calm the waves when the glass is nearly empty or full.
            float calm = Math.min(1f, Math.min(level, 1f - level + 0.05f) * 6f);
            float amp = inner * 0.07f * Math.max(0.25f, calm);

            // Light crest on top, darker body underneath – like the Fillo logo.
            frontWave.setColor(frontColor);
            drawWave(canvas, cx - inner, cx + inner, waterY, amp, phase, cy + inner, frontWave);
            backWave.setColor(backColor);
            float bodyY = waterY + Math.min(inner * 0.22f, 2 * inner * level * 0.35f);
            drawWave(canvas, cx - inner, cx + inner, bodyY, amp * 0.85f, -phase + 0.8f, cy + inner, backWave);
        }
        canvas.restore();

        canvas.drawCircle(cx, cy, r, ringPaint);

        // Percentage label
        textPaint.setTextSize(inner * 0.46f);
        String label = Math.round(targetPercent) + "%";
        float textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f;
        canvas.drawText(label, cx, textY, textPaint);
    }

    private void drawWave(Canvas canvas, float left, float right, float baseY, float amp,
                          float shift, float bottom, Paint paint) {
        wavePath.reset();
        float width = right - left;
        wavePath.moveTo(left, bottom + 1);
        for (float x = left; x <= right + 4; x += 4) {
            double angle = (x - left) / width * 2 * Math.PI * 1.15 + shift;
            wavePath.lineTo(x, baseY + (float) Math.sin(angle) * amp);
        }
        wavePath.lineTo(right + 4, bottom + 1);
        wavePath.close();
        canvas.drawPath(wavePath, paint);
    }
}
