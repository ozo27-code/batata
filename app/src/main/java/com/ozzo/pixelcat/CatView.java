package com.ozzo.pixelcat;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

final class CatView extends View {
    interface Listener {
        void onTap();

        void onDragBy(int dx, int dy);

        void onDragStart();

        void onDrop();

        /** where on her he just touched: -1, 0 or 1 each way, so she can look at it */
        void onLook(int dx, int dy);

        /** a finger landed on her: one decision per touch, not one per move */
        void onTouch(int dx, int dy);
    }

    private final PixelCanvas canvas = new PixelCanvas(CatRenderer.W, CatRenderer.H);
    private final Bitmap bitmap = Bitmap.createBitmap(CatRenderer.W, CatRenderer.H, Bitmap.Config.ARGB_8888);
    private final Paint paint = new Paint();
    private final Rect dst = new Rect();
    private CatSkin skin = CatSkin.get(CatSkin.ORANGE);
    private int state = CatRenderer.SIT, frame = 0, facing = 1, scale = 3;
    private int blink, lookX, lookY, breath;
    private float downX, downY;
    private boolean dragging;
    private Listener listener;

    CatView(Context c) {
        super(c);
        paint.setFilterBitmap(false);
        paint.setAntiAlias(false);
        paint.setDither(false);
    }

    void setListener(Listener l) { listener = l; }

    void setSkin(int id) {
        skin = CatSkin.get(id);
        invalidate();
    }

    void setScale(int s) {
        if (s < 1) s = 1;
        scale = s;
        requestLayout();
        invalidate();
    }

    void setPose(int st, int fr, int face) {
        setPose(st, fr, face, 0, 0, 0, 0);
    }

    void setPose(int st, int fr, int face, int bl, int lx, int ly, int br) {
        state = st;
        frame = fr;
        facing = face;
        blink = bl;
        lookX = lx;
        lookY = ly;
        breath = br;
        invalidate();
    }

    int windowWidth() { return CatRenderer.W * scale; }

    int windowHeight() { return CatRenderer.H * scale; }

    /** which way the touch landed on her, so she can turn and look at the finger */
    private void lookAt(float x, float y) {
        if (listener == null) return;
        int w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
        int dx = x < w / 3f ? -1 : (x > w * 2 / 3f ? 1 : 0);
        int dy = y > h * 0.6f ? 1 : 0;
        listener.onLook(dx, dy);
    }

    /** the same direction, but only the finger landing: one look, one decision */
    private void touchAt(float x, float y) {
        if (listener == null) return;
        int w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
        int dx = x < w / 3f ? -1 : (x > w * 2 / 3f ? 1 : 0);
        int dy = y > h * 0.6f ? 1 : 0;
        listener.onTouch(dx, dy);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(CatRenderer.W * scale, CatRenderer.H * scale);
    }

    @Override
    protected void onDraw(Canvas g) {
        CatRenderer.draw(canvas, state, frame, skin, facing, blink, lookX, lookY, breath);
        bitmap.setPixels(canvas.px, 0, CatRenderer.W, 0, 0, CatRenderer.W, CatRenderer.H);
        dst.set(0, 0, getWidth(), getHeight());
        g.drawBitmap(bitmap, null, dst, paint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getRawX();
                downY = e.getRawY();
                dragging = false;
                lookAt(e.getX(), e.getY());
                touchAt(e.getX(), e.getY());
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                lookAt(e.getX(), e.getY());
                if (Math.abs(dx) > 12 || Math.abs(dy) > 12) {
                    if (!dragging && listener != null) listener.onDragStart();
                    dragging = true;
                    if (listener != null) listener.onDragBy(Math.round(dx), Math.round(dy));
                    downX = e.getRawX();
                    downY = e.getRawY();
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    if (listener != null) listener.onDrop();
                } else if (listener != null) {
                    listener.onTap();
                }
                dragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging && listener != null) listener.onDrop();
                dragging = false;
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }
}
