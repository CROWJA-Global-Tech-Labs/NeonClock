package com.crowja.neonclock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * Vaporwave-style perspective grid drawn behind the clock.
 * Horizontal lines compress toward a horizon; vertical lines fan out from the vanishing point.
 * A radial fade is applied via a soft mask so the grid melts into the dark background.
 */
public class NeonGridView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int primaryColor = 0xFFFF00E5;
    private int secondaryColor = 0xFF00E5FF;

    public NeonGridView(Context c) { super(c); init(); }
    public NeonGridView(Context c, AttributeSet a) { super(c, a); init(); }
    public NeonGridView(Context c, AttributeSet a, int d) { super(c, a, d); init(); }

    private void init() {
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2f);
        fadePaint.setStyle(Paint.Style.FILL);
    }

    public void setNeonColors(int primary, int secondary) {
        this.primaryColor = primary;
        this.secondaryColor = secondary;
        rebuildShader();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildShader();
    }

    private void rebuildShader() {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        // radial: fully opaque black at edges, transparent in the middle band
        // we paint grid first, then this overlay fades the edges
        fadePaint.setShader(new RadialGradient(
                w / 2f, h * 0.65f,
                Math.max(w, h) * 0.55f,
                new int[]{ Color.TRANSPARENT, 0x66000000, 0xFF000000 },
                new float[]{ 0f, 0.6f, 1f },
                Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;

        // perspective horizon line
        float horizonY = h * 0.45f;
        float vanishX = w / 2f;

        // horizontal lines below horizon (closer = lower & wider spaced)
        linePaint.setColor((primaryColor & 0x00FFFFFF) | 0x55000000);
        int hLines = 14;
        for (int i = 1; i <= hLines; i++) {
            float t = (float) i / hLines;
            // exponential to mimic perspective
            float y = horizonY + (h - horizonY) * (float) Math.pow(t, 1.6);
            canvas.drawLine(0, y, w, y, linePaint);
        }

        // vertical lines fanning out from vanishing point
        linePaint.setColor((secondaryColor & 0x00FFFFFF) | 0x55000000);
        int vLines = 16;
        for (int i = -vLines; i <= vLines; i++) {
            float xBottom = vanishX + (i * (w / (float) vLines));
            canvas.drawLine(vanishX, horizonY, xBottom, h, linePaint);
        }

        // edge fade overlay
        canvas.drawRect(0, 0, w, h, fadePaint);
    }
}
