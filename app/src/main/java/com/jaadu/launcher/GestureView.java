package com.jaadu.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import java.util.ArrayList;
import java.util.List;

/** Poori screen jahan nishani banti hai. */
final class GestureView extends View {
    interface Listener {
        void onShape(List<float[]> pts);
    }

    private final List<float[]> pts = new ArrayList<>();
    private final Path path = new Path();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final float slop;
    private Listener listener;
    private Runnable longPress;
    private boolean cancelled;

    GestureView(Context c) {
        super(c);
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        float d = c.getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(6 * d);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setColor(Color.rgb(143, 211, 255));
        paint.setShadowLayer(12 * d, 0, 0, Color.rgb(74, 184, 255));
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    void setListener(Listener l) {
        listener = l;
    }

    void setLongPress(Runnable r) {
        longPress = r;
    }

    private final Runnable fireLong = () -> {
        cancelled = true;
        clear();
        if (longPress != null) longPress.run();
    };

    private void clear() {
        pts.clear();
        path.reset();
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                clear();
                cancelled = false;
                pts.add(new float[]{x, y});
                path.moveTo(x, y);
                if (longPress != null) handler.postDelayed(fireLong, 700);
                break;
            case MotionEvent.ACTION_MOVE:
                if (cancelled || pts.isEmpty()) break;
                float[] first = pts.get(0);
                if (Math.hypot(x - first[0], y - first[1]) > slop) handler.removeCallbacks(fireLong);
                pts.add(new float[]{x, y});
                path.lineTo(x, y);
                invalidate();
                break;
            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(fireLong);
                if (!cancelled && Shapes.length(pts) > slop * 6 && listener != null) {
                    listener.onShape(new ArrayList<>(pts));
                }
                clear();
                break;
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(fireLong);
                clear();
                break;
        }
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawPath(path, paint);
    }
}
