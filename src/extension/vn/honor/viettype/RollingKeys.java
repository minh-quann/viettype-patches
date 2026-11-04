package vn.honor.viettype;

import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import java.lang.ref.WeakReference;

/** Convert overlapping QWERTY taps into complete native tap streams in press order. */
public final class RollingKeys {
    private static final String QWERTY =
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.S3EnglishQwertyKeyboard";
    private static WeakReference<View> keyboard = new WeakReference<>(null);
    private static int pointer = -1;
    private static long downTime;
    private static float startX, startY;
    private static boolean rolling, moved;

    private RollingKeys() {}

    public static boolean touch(View view, View touched, MotionEvent event) {
        return isQwerty(view) && handle(view, touched, event);
    }

    static boolean isQwerty(View view) {
        if (view == null) return false;
        String name = view.getClass().getName();
        return name.equals(QWERTY) || name.endsWith(".S2ChineseQwertyKeyboard");
    }

    static boolean handle(View view, View touched, MotionEvent event) {
        if (event == null || KeyGestures.forwarding) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            reset();
            if (Vietnamese.active()) {
                keyboard = new WeakReference<>(view);
                begin(event, 0, event.getDownTime());
            }
            return false;
        }
        if (keyboard.get() != view) return false;
        if (action == MotionEvent.ACTION_CANCEL) {
            boolean handled = rolling;
            if (handled && pointer >= 0) {
                int index = event.findPointerIndex(pointer);
                if (index >= 0) forward(view, touched, event, index, MotionEvent.ACTION_CANCEL, downTime);
            }
            reset();
            return handled;
        }
        if (action == MotionEvent.ACTION_POINTER_DOWN) {
            if (!rolling && (moved || (KeyGestures.owned && KeyGestures.kind != 3))) {
                reset();
                return false;
            }
            int next = event.getActionIndex();
            boolean firstWasEmoji = !rolling && KeyGestures.owned && KeyGestures.kind == 3;
            KeyGestures.cancel();
            if (firstWasEmoji) pointer = -1;
            rolling = true;
            if (emojiAt(view, event, next)) return true;

            int previous = event.findPointerIndex(pointer);
            if (previous >= 0) forward(view, touched, event, previous, MotionEvent.ACTION_UP, downTime);
            begin(event, next, event.getEventTime());
            KeyGestures.lastTypingTouch = SystemClock.uptimeMillis();
            forward(view, touched, event, next, MotionEvent.ACTION_DOWN, downTime);
            if (letterAt(view, event, next)) {
                forward(view, touched, event, next, MotionEvent.ACTION_UP, downTime);
                pointer = -1;
            }
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            int index = event.findPointerIndex(pointer);
            if (index >= 0 && rolling) forward(view, touched, event, index, action, downTime);
            if (index >= 0 && !rolling && !moved) {
                int slop = ViewConfiguration.get(view.getContext()).getScaledTouchSlop();
                moved = Math.abs(event.getX(index) - startX) > slop
                    || Math.abs(event.getY(index) - startY) > slop;
            }
            return rolling;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP) {
            boolean handled = rolling;
            int index = event.getActionIndex();
            if (handled && event.getPointerId(index) == pointer) {
                forward(view, touched, event, index, MotionEvent.ACTION_UP, downTime);
                pointer = -1;
            }
            if (action == MotionEvent.ACTION_UP) reset();
            return handled;
        }
        return rolling;
    }

    private static void begin(MotionEvent event, int index, long time) {
        pointer = event.getPointerId(index);
        downTime = time;
        startX = event.getX(index);
        startY = event.getY(index);
    }

    private static boolean emojiAt(View view, MotionEvent event, int index) {
        try {
            return KeyGestures.contains(KeyGestures.key(view, "buwin_emoji"),
                event.getX(index), event.getY(index));
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean letterAt(View view, MotionEvent event, int index) {
        try {
            String[] ids = (String[]) ClipboardExtras.call(view, "getKeyIdsForLayoutInfo");
            if (ids == null) return false;
            for (String id : ids) {
                Object key = KeyGestures.key(view, id);
                if (key == null) continue;
                boolean hit = false;
                try {
                    hit = (Boolean) ClipboardExtras.call(key, "o0",
                        new Class<?>[]{int.class, int.class}, (int) event.getX(index), (int) event.getY(index));
                } catch (Exception e) {
                    hit = KeyGestures.contains(key, event.getX(index), event.getY(index));
                }
                if (!hit) continue;
                String label = (String) ClipboardExtras.call(key, "R");
                return label.length() == 1 && Character.isLetter(label.charAt(0));
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static void forward(View view, View touched, MotionEvent source, int index, int action, long time) {
        MotionEvent.PointerProperties properties = new MotionEvent.PointerProperties();
        MotionEvent.PointerCoords coords = new MotionEvent.PointerCoords();
        source.getPointerProperties(index, properties);
        source.getPointerCoords(index, coords);
        MotionEvent event = MotionEvent.obtain(time, source.getEventTime(), action, 1,
            new MotionEvent.PointerProperties[]{properties}, new MotionEvent.PointerCoords[]{coords},
            source.getMetaState(), source.getButtonState(), source.getXPrecision(), source.getYPrecision(),
            source.getDeviceId(), source.getEdgeFlags(), source.getSource(), source.getFlags());
        try {
            KeyGestures.forwarding = true;
            ClipboardExtras.call(view, "onTouch", new Class<?>[]{View.class, MotionEvent.class}, touched, event);
        } catch (Exception error) {
            Log.e("VietType", "Cannot forward overlapping QWERTY tap", error);
        } finally {
            KeyGestures.forwarding = false;
            event.recycle();
        }
    }

    static void reset() {
        keyboard.clear();
        pointer = -1;
        rolling = moved = false;
    }
}
