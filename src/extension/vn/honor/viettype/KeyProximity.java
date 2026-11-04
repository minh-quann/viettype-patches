package vn.honor.viettype;

import android.graphics.PointF;
import android.graphics.Rect;
import android.util.Log;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/** Fill narrow gaps between QWERTY keys before the native touch handler sees the tap. */
final class KeyProximity {
    private static final SparseArray<PointF> offsets = new SparseArray<>();
    private static WeakReference<View> owner = new WeakReference<>(null);
    private static boolean forwarding;
    private static Field keys;
    private static Method visible, hitRect, drawnRect;

    static boolean dispatch(View view, View touched, MotionEvent source) {
        if (forwarding || !RollingKeys.isQwerty(view)) return false;
        int action = source.getActionMasked();
        int index = source.getActionIndex();
        int id = source.getPointerId(index);
        if (action == MotionEvent.ACTION_DOWN) {
            offsets.clear();
            owner = new WeakReference<>(view);
        }
        if (owner.get() != view) return false;

        MotionEvent corrected = null;
        try {
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                PointF offset = nearestOffset(view, source.getX(index), source.getY(index));
                if (offset != null) offsets.put(id, offset);
            }
            if (offsets.size() != 0) corrected = correctedEvent(source);
            if (corrected == null) return false;

            // The re-entered handler runs the same long-press and overlapping-tap logic.
            forwarding = true;
            ClipboardExtras.call(view, "onTouch", new Class<?>[]{View.class, MotionEvent.class},
                touched, corrected);
            return true;
        } catch (Exception error) {
            Log.w("VietType", "Cannot adjust QWERTY touch", error);
            return corrected != null;
        } finally {
            forwarding = false;
            if (corrected != null) corrected.recycle();
            if (action == MotionEvent.ACTION_POINTER_UP) offsets.remove(id);
            if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) offsets.clear();
        }
    }

    private static PointF nearestOffset(View view, float x, float y) throws Exception {
        if (x < 0 || y < 0 || x >= view.getWidth() || y >= view.getHeight()) return null;
        if (keys == null) {
            Class<?> keyboard = Class.forName("com.tencent.wetype.plugin.hld.keyboard.selfdraw.n");
            Class<?> key = Class.forName("com.tencent.wetype.plugin.hld.keyboard.selfdraw.j");
            visible = key.getMethod("q0");
            hitRect = key.getMethod("F");
            drawnRect = key.getMethod("t");
            Field field = keyboard.getDeclaredField("O");
            field.setAccessible(true);
            keys = field;
        }
        Map<?, ?> layout = (Map<?, ?>) keys.get(view);
        Object emoji = layout.get("buwin_emoji");
        if (emoji != null && ((Rect) drawnRect.invoke(emoji)).contains((int) x, (int) y)) return null;

        float density = view.getResources().getDisplayMetrics().density;
        float radius = 12 * density;
        float bestEdge = radius * radius;
        float bestCenter = Float.POSITIVE_INFINITY;
        Rect best = null;
        Rect rect = new Rect();
        for (Object key : layout.values()) {
            if (!(Boolean) visible.invoke(key)) continue;
            rect.set((Rect) hitRect.invoke(key));
            if (rect.isEmpty()) continue;
            // The native hit box can span the entire gutter. The inner rectangle
            // is the region where a regular down/up reliably commits the key.
            rect.intersect((Rect) drawnRect.invoke(key));
            if (x >= rect.left && x < rect.right && y >= rect.top && y < rect.bottom) return null;

            float dx = Math.max(0, Math.max(rect.left - x, x - rect.right));
            float dy = Math.max(0, Math.max(rect.top - y, y - rect.bottom));
            float edge = dx * dx + dy * dy;
            if (edge > bestEdge) continue;
            float cx = x - rect.exactCenterX(), cy = y - rect.exactCenterY();
            float center = cx * cx + cy * cy;
            if (edge == bestEdge && center >= bestCenter) continue;
            if (best == null) best = new Rect();
            best.set(rect);
            bestEdge = edge;
            bestCenter = center;
        }
        if (best == null) return null;
        // Land slightly inside the hit rectangle to absorb small movement before release.
        float insetX = Math.min(2 * density, (best.width() - 1) / 2f);
        float insetY = Math.min(2 * density, (best.height() - 1) / 2f);
        float targetX = Math.max(best.left + insetX, Math.min(x, best.right - 1 - insetX));
        float targetY = Math.max(best.top + insetY, Math.min(y, best.bottom - 1 - insetY));
        return new PointF(targetX - x, targetY - y);
    }

    private static MotionEvent correctedEvent(MotionEvent source) {
        int count = source.getPointerCount();
        if (count == 1) {
            PointF offset = offsets.get(source.getPointerId(0));
            if (offset == null) return null;
            MotionEvent event = MotionEvent.obtain(source);
            event.offsetLocation(offset.x, offset.y);
            return event;
        }
        MotionEvent.PointerProperties[] properties = new MotionEvent.PointerProperties[count];
        MotionEvent.PointerCoords[] coords = new MotionEvent.PointerCoords[count];
        for (int i = 0; i < count; i++) {
            properties[i] = new MotionEvent.PointerProperties();
            coords[i] = new MotionEvent.PointerCoords();
            source.getPointerProperties(i, properties[i]);
            source.getPointerCoords(i, coords[i]);
            PointF offset = offsets.get(properties[i].id);
            if (offset != null) {
                coords[i].x += offset.x;
                coords[i].y += offset.y;
            }
        }
        return MotionEvent.obtain(source.getDownTime(), source.getEventTime(), source.getAction(),
            count, properties, coords, source.getMetaState(), source.getButtonState(),
            source.getXPrecision(), source.getYPrecision(), source.getDeviceId(),
            source.getEdgeFlags(), source.getSource(), source.getFlags());
    }
}
