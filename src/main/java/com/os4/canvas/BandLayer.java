package com.os4.canvas;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ComposeShader;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.Shader;
import android.widget.FrameLayout;

/**
 * The video's layer. Over HMC-E's full screen cover the video sits in the cover's band on a blur of
 * its own first frame (the cover's picture behind it was another picture). The band's edges are
 * that blur drawn back over the video, fading: no offscreen buffer for every video frame.
 */
final class BandLayer extends FrameLayout {
    private final Paint top = new Paint(Paint.FILTER_BITMAP_FLAG), bottom = new Paint(Paint.FILTER_BITMAP_FLAG),
            stretch = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect rect = new Rect();
    private int[] band;
    private boolean tall;
    private int feather;
    private Bitmap frame;

    BandLayer(Context context) {
        super(context);
    }

    /**
     * band: left, top, side, feather in screen pixels; null is the whole screen. A tall video
     * (a Canvas) has picture to spare, so it reaches half a feather higher and a feather lower;
     * higher than that it stood behind the clock.
     */
    void place(int[] next, boolean tallVideo) {
        if (tallVideo == tall && java.util.Arrays.equals(next, band)) return;
        band = next;
        tall = tallVideo;
        feather = next == null ? 0 : next[3];
        if (next != null) {
            int extra = tallVideo ? feather : 0;
            rect.set(next[0], next[1] - extra / 2, next[0] + next[2], next[1] + next[2] + extra);
        }
        shade();
        requestLayout();
        invalidate();
    }

    /** A small frame of the video; blurred and dimmed here, it is stretched behind the band. */
    void behind(Bitmap small) {
        int w = small.getWidth(), h = small.getHeight();
        int[] pixels = new int[w * h], pass = new int[w * h];
        small.getPixels(pixels, 0, w, 0, 0, w, h);
        for (int i = 0; i < 3; i++) {
            box(pixels, pass, w, h, 1, w);
            box(pass, pixels, h, w, w, 1);
        }
        for (int i = 0; i < pixels.length; i++) {
            int c = pixels[i];
            pixels[i] = 0xFF000000 | (((c >> 16 & 255) * 235 >> 8) << 16) | (((c >> 8 & 255) * 235 >> 8) << 8)
                    | ((c & 255) * 235 >> 8);
        }
        small.setPixels(pixels, 0, w, 0, 0, w, h);
        // Enlarged smoothly here: the edge shaders sample it unfiltered, in blocks.
        frame = Bitmap.createScaledBitmap(small, w * 5, h * 5, true);
        shade();
        invalidate();
    }

    /** One box blur of radius 4 along lines of [length] pixels [step] apart. */
    private static void box(int[] from, int[] to, int length, int lines, int step, int next) {
        final int r = 4;
        for (int line = 0; line < lines; line++) {
            for (int i = 0; i < length; i++) {
                int red = 0, green = 0, blue = 0;
                for (int k = -r; k <= r; k++) {
                    int c = from[line * next + Math.max(0, Math.min(length - 1, i + k)) * step];
                    red += c >> 16 & 255; green += c >> 8 & 255; blue += c & 255;
                }
                int n = 2 * r + 1;
                to[line * next + i * step] = 0xFF000000 | red / n << 16 | green / n << 8 | blue / n;
            }
        }
    }

    private void shade() {
        int w = getWidth(), h = getHeight();
        if (band == null || frame == null || w <= 0 || h <= 0) return;
        BitmapShader picture = new BitmapShader(frame, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix fill = new Matrix();
        fill.setScale(w / (float) frame.getWidth(), h / (float) frame.getHeight());
        picture.setLocalMatrix(fill);
        top.setShader(new ComposeShader(picture, new LinearGradient(0, rect.top, 0, rect.top + feather,
                0xFF000000, 0x00000000, Shader.TileMode.CLAMP), PorterDuff.Mode.DST_IN));
        bottom.setShader(new ComposeShader(picture, new LinearGradient(0, rect.bottom - feather, 0, rect.bottom,
                0x00000000, 0xFF000000, Shader.TileMode.CLAMP), PorterDuff.Mode.DST_IN));
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        shade();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec, heightSpec);
        if (band == null) return;
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(rect.width(), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(rect.height(), MeasureSpec.EXACTLY));
        }
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        if (band == null) { super.onLayout(changed, l, t, r, b); return; }
        for (int i = 0; i < getChildCount(); i++) getChildAt(i).layout(rect.left, rect.top, rect.right, rect.bottom);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        if (band == null || frame == null) { super.dispatchDraw(canvas); return; }
        canvas.drawBitmap(frame, null, new Rect(0, 0, getWidth(), getHeight()), stretch);
        super.dispatchDraw(canvas);
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + feather, top);
        canvas.drawRect(rect.left, rect.bottom - feather, rect.right, rect.bottom, bottom);
    }
}
