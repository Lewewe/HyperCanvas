package com.os4.canvas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/** The video's layer: the whole screen, or the square band of HMC-E's full screen cover. */
final class BandLayer extends FrameLayout {
    private final Paint top = new Paint(), bottom = new Paint();
    private int feather;

    BandLayer(Context context) {
        super(context);
        top.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        bottom.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
    }

    /**
     * band: left, top, side, feather in screen pixels; null is the whole screen.
     * A tall video (a Canvas) is not the cover's picture: over the still's own feathered edges the
     * two showed double. It reaches a feather further each way, hides the still whole and fades
     * into the blur beyond. A square video is the cover's picture, and stays on it.
     */
    void place(int[] band, boolean tall) {
        ViewGroup.LayoutParams params = getLayoutParams();
        if (params == null) return;
        int side = band == null ? ViewGroup.LayoutParams.MATCH_PARENT : band[2];
        int fade = band == null ? 0 : band[3];
        int extra = tall ? fade : 0;
        int height = band == null ? side : side + 2 * extra;
        float x = band == null ? 0f : band[0], y = band == null ? 0f : band[1] - extra;
        if (params.width == side && params.height == height && fade == feather && getTranslationX() == x && getTranslationY() == y) return;
        params.width = side;
        params.height = height;
        setLayoutParams(params);
        setTranslationX(x);
        setTranslationY(y);
        feather = fade;
        shade(side, height);
        invalidate();
    }

    private void shade(int w, int h) {
        if (feather <= 0 || h <= 0) return;
        top.setShader(new LinearGradient(0, 0, 0, feather, 0x00000000, 0xFF000000, Shader.TileMode.CLAMP));
        bottom.setShader(new LinearGradient(0, h - feather, 0, h, 0xFF000000, 0x00000000, Shader.TileMode.CLAMP));
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        shade(w, h);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        if (feather <= 0) { super.dispatchDraw(canvas); return; }
        int w = getWidth(), h = getHeight();
        int save = canvas.saveLayer(0, 0, w, h, null);
        super.dispatchDraw(canvas);
        canvas.drawRect(0, 0, w, feather, top);
        canvas.drawRect(0, h - feather, w, h, bottom);
        canvas.restoreToCount(save);
    }
}
