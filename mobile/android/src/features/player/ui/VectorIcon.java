package io.github.zuher5.ytrust;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

final class VectorIcon extends Drawable {
    enum Kind {
        PLAY,
        PAUSE,
        BACK_10,
        FORWARD_10,
        FULLSCREEN,
        FULLSCREEN_EXIT,
        PREVIOUS,
        NEXT,
        BACK,
        MINIMIZE,
        SAVE,
        SAVED,
        SHARE,
        AUDIO,
        CAPTIONS,
        PIP,
        YOUTUBE,
        CHECK,
        CLOSE,
        CHEVRON_RIGHT
    }

    private final Kind kind;
    private final int sizePx;
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int tint;

    VectorIcon(Activity activity, Kind kind, int sizeDp, int tintColor) {
        this.kind = kind;
        this.sizePx = Theme.dp(activity, sizeDp);
        this.tint = tintColor;
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        strokePaint.setColor(tintColor);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(tintColor);
    }

    void setTintColor(int tintColor) {
        if (this.tint != tintColor) {
            this.tint = tintColor;
            strokePaint.setColor(tintColor);
            fillPaint.setColor(tintColor);
            invalidateSelf();
        }
    }

    @Override public int getIntrinsicWidth() { return sizePx; }
    @Override public int getIntrinsicHeight() { return sizePx; }

    @Override public void draw(Canvas canvas) {
        Rect b = getBounds();
        float w = b.width() > 0 ? b.width() : sizePx;
        float h = b.height() > 0 ? b.height() : sizePx;
        float s = Math.min(w, h) / 24f;
        float ox = b.left + (w - 24f * s) * 0.5f;
        float oy = b.top + (h - 24f * s) * 0.5f;
        strokePaint.setStrokeWidth(2.0f * s);

        canvas.save();
        canvas.translate(ox, oy);
        canvas.scale(s, s);

        Path p = new Path();
        switch (kind) {
            case PLAY:
                p.moveTo(7f, 5f);
                p.lineTo(19f, 12f);
                p.lineTo(7f, 19f);
                p.close();
                canvas.drawPath(p, fillPaint);
                break;
            case PAUSE:
                canvas.drawRoundRect(new RectF(6.5f, 5f, 10f, 19f), 1f, 1f, fillPaint);
                canvas.drawRoundRect(new RectF(14f, 5f, 17.5f, 19f), 1f, 1f, fillPaint);
                break;
            case BACK_10:
                p.addArc(new RectF(4.5f, 5f, 19.5f, 20f), -90f, -255f);
                canvas.drawPath(p, strokePaint);
                Path arrL = new Path();
                arrL.moveTo(12f, 2.5f);
                arrL.lineTo(8.5f, 5f);
                arrL.lineTo(12f, 7.5f);
                canvas.drawPath(arrL, strokePaint);
                break;
            case FORWARD_10:
                p.addArc(new RectF(4.5f, 5f, 19.5f, 20f), -90f, 255f);
                canvas.drawPath(p, strokePaint);
                Path arrR = new Path();
                arrR.moveTo(12f, 2.5f);
                arrR.lineTo(15.5f, 5f);
                arrR.lineTo(12f, 7.5f);
                canvas.drawPath(arrR, strokePaint);
                break;
            case FULLSCREEN:
                p.moveTo(4f, 9f); p.lineTo(4f, 4f); p.lineTo(9f, 4f);
                p.moveTo(15f, 4f); p.lineTo(20f, 4f); p.lineTo(20f, 9f);
                p.moveTo(20f, 15f); p.lineTo(20f, 20f); p.lineTo(15f, 20f);
                p.moveTo(9f, 20f); p.lineTo(4f, 20f); p.lineTo(4f, 15f);
                canvas.drawPath(p, strokePaint);
                break;
            case FULLSCREEN_EXIT:
                p.moveTo(9f, 4f); p.lineTo(9f, 9f); p.lineTo(4f, 9f);
                p.moveTo(15f, 4f); p.lineTo(15f, 9f); p.lineTo(20f, 9f);
                p.moveTo(20f, 15f); p.lineTo(15f, 15f); p.lineTo(15f, 20f);
                p.moveTo(4f, 15f); p.lineTo(9f, 15f); p.lineTo(9f, 20f);
                canvas.drawPath(p, strokePaint);
                break;
            case PREVIOUS:
                canvas.drawRoundRect(new RectF(5f, 5f, 7.2f, 19f), 0.8f, 0.8f, fillPaint);
                p.moveTo(18.5f, 5.5f); p.lineTo(9.5f, 12f); p.lineTo(18.5f, 18.5f); p.close();
                canvas.drawPath(p, fillPaint);
                break;
            case NEXT:
                p.moveTo(5.5f, 5.5f); p.lineTo(14.5f, 12f); p.lineTo(5.5f, 18.5f); p.close();
                canvas.drawPath(p, fillPaint);
                canvas.drawRoundRect(new RectF(16.8f, 5f, 19f, 19f), 0.8f, 0.8f, fillPaint);
                break;
            case BACK:
                p.moveTo(15f, 5f); p.lineTo(7f, 12f); p.lineTo(15f, 19f);
                canvas.drawPath(p, strokePaint);
                break;
            case MINIMIZE:
                p.moveTo(6f, 9f); p.lineTo(12f, 15f); p.lineTo(18f, 9f);
                canvas.drawPath(p, strokePaint);
                break;
            case SAVE:
                p.moveTo(6f, 4f); p.lineTo(18f, 4f); p.lineTo(18f, 20f);
                p.lineTo(12f, 15.5f); p.lineTo(6f, 20f); p.close();
                canvas.drawPath(p, strokePaint);
                break;
            case SAVED:
                p.moveTo(6f, 4f); p.lineTo(18f, 4f); p.lineTo(18f, 20f);
                p.lineTo(12f, 15.5f); p.lineTo(6f, 20f); p.close();
                canvas.drawPath(p, fillPaint);
                break;
            case SHARE:
                p.moveTo(4f, 13f); p.lineTo(4f, 20f); p.lineTo(20f, 20f); p.lineTo(20f, 13f);
                p.moveTo(12f, 15f); p.lineTo(12f, 4f);
                p.moveTo(7.5f, 8.5f); p.lineTo(12f, 4f); p.lineTo(16.5f, 8.5f);
                canvas.drawPath(p, strokePaint);
                break;
            case AUDIO:
                p.addArc(new RectF(4f, 5f, 20f, 21f), 180f, 180f);
                canvas.drawPath(p, strokePaint);
                canvas.drawRoundRect(new RectF(4f, 13f, 7.5f, 19.5f), 1.5f, 1.5f, fillPaint);
                canvas.drawRoundRect(new RectF(16.5f, 13f, 20f, 19.5f), 1.5f, 1.5f, fillPaint);
                break;
            case CAPTIONS:
                canvas.drawRoundRect(new RectF(3f, 5f, 21f, 19f), 2.5f, 2.5f, strokePaint);
                p.moveTo(10.5f, 10f); p.lineTo(7.5f, 10f); p.lineTo(7.5f, 14f); p.lineTo(10.5f, 14f);
                p.moveTo(16.5f, 10f); p.lineTo(13.5f, 10f); p.lineTo(13.5f, 14f); p.lineTo(16.5f, 14f);
                canvas.drawPath(p, strokePaint);
                break;
            case PIP:
                canvas.drawRoundRect(new RectF(3f, 5f, 21f, 19f), 2f, 2f, strokePaint);
                canvas.drawRoundRect(new RectF(11.5f, 11f, 19f, 17f), 1.2f, 1.2f, fillPaint);
                break;
            case YOUTUBE:
                canvas.drawRoundRect(new RectF(2.5f, 5.5f, 21.5f, 18.5f), 3.5f, 3.5f, strokePaint);
                p.moveTo(10f, 9f); p.lineTo(15.5f, 12f); p.lineTo(10f, 15f); p.close();
                canvas.drawPath(p, fillPaint);
                break;
            case CHECK:
                p.moveTo(5f, 12.5f); p.lineTo(9.5f, 17f); p.lineTo(19f, 7f);
                canvas.drawPath(p, strokePaint);
                break;
            case CLOSE:
                p.moveTo(6f, 6f); p.lineTo(18f, 18f);
                p.moveTo(18f, 6f); p.lineTo(6f, 18f);
                canvas.drawPath(p, strokePaint);
                break;
            case CHEVRON_RIGHT:
                p.moveTo(9f, 5f); p.lineTo(16f, 12f); p.lineTo(9f, 19f);
                canvas.drawPath(p, strokePaint);
                break;
        }
        canvas.restore();
    }

    @Override public void setAlpha(int alpha) {
        strokePaint.setAlpha(alpha);
        fillPaint.setAlpha(alpha);
    }

    @Override public void setColorFilter(ColorFilter colorFilter) {
        strokePaint.setColorFilter(colorFilter);
        fillPaint.setColorFilter(colorFilter);
    }

    @Override @SuppressWarnings("deprecation")
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
