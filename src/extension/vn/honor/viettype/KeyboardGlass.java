package vn.honor.viettype;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.PopupWindow;
import app.buwin.glass.LiquidGlass;
import java.lang.ref.WeakReference;

/** Swap the backdrop on the existing host view without changing its parent or insets. */
public final class KeyboardGlass {
    private static WeakReference<Surface> docked = new WeakReference<>(null);
    private static WeakReference<Surface> floating = new WeakReference<>(null);

    private static final class Surface extends Drawable implements View.OnAttachStateChangeListener {
        final View content;
        final LiquidGlass lens;
        Drawable original;

        Surface(View content, LiquidGlass lens) {
            this.content = content;
            this.lens = lens;
            lens.setBackdropAnchor(content);
        }

        void frame(Bitmap image, int width, int height, int displayWidth, int displayHeight) {
            lens.backdrop(image, width, height, displayWidth, displayHeight, false);
            if (image != null) {
                if (content.getBackground() != this) {
                    refreshAppearance();
                    original = content.getBackground();
                    background(this);
                }
                invalidateSelf();
            } else {
                if (content.getBackground() == this) background(original);
                original = null;
            }
        }

        private void background(Drawable background) {
            int left = content.getPaddingLeft(), top = content.getPaddingTop();
            int right = content.getPaddingRight(), bottom = content.getPaddingBottom();
            content.setBackground(background);
            content.setPadding(left, top, right, bottom);
        }

        void refreshAppearance() {
            android.content.SharedPreferences appearance = content.getContext().getSharedPreferences(
                "wetype_settings", android.content.Context.MODE_MULTI_PROCESS);
            lens.setAppearance(appearance.getInt("corner_radius", 28), appearance.getInt("blur_radius", 60));
            invalidateSelf();
        }

        @Override protected void onBoundsChange(Rect bounds) {
            int width = bounds.width(), height = bounds.height();
            lens.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            lens.layout(0, 0, width, height);
        }

        @Override public void draw(Canvas canvas) { lens.draw(canvas); }
        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public void onViewAttachedToWindow(View view) {}
        @Override public void onViewDetachedFromWindow(View view) { frame(null, 0, 0, 0, 0); }
    }

    static View wrap(View content) {
        bind(content, false);
        return content;
    }

    public static void wrapFloating(PopupWindow popup) {
        bind(popup.getContentView(), true);
    }

    private static void bind(View content, boolean popup) {
        if (android.os.Build.VERSION.SDK_INT < 34 || content == null) return;
        Surface previous = (popup ? floating : docked).get();
        if (previous != null) {
            if (previous.content == content) return;
            previous.content.removeOnAttachStateChangeListener(previous);
            previous.frame(null, 0, 0, 0, 0);
        }
        LiquidGlass lens = new LiquidGlass(content.getContext());
        if (!lens.available()) return;
        Surface surface = new Surface(content, lens);
        content.addOnAttachStateChangeListener(surface);
        if (popup) floating = new WeakReference<>(surface);
        else docked = new WeakReference<>(surface);
    }

    public static void refresh() {
        Surface primary = docked.get(), secondary = floating.get();
        if (primary != null) primary.refreshAppearance();
        if (secondary != null) secondary.refreshAppearance();
    }

    private static boolean visible(Surface surface) {
        return surface != null && surface.content.isAttachedToWindow() && surface.content.isShown();
    }

    static boolean wantsFrames() {
        return visible(floating.get()) || visible(docked.get());
    }

    static void frame(Bitmap image, int width, int height, int displayWidth, int displayHeight) {
        Surface primary = docked.get(), secondary = floating.get();
        boolean popup = visible(secondary);
        if (primary != null) primary.frame(!popup && visible(primary) ? image : null,
            width, height, displayWidth, displayHeight);
        if (secondary != null) secondary.frame(popup ? image : null,
            width, height, displayWidth, displayHeight);
    }

    public static void clear() {
        frame(null, 0, 0, 0, 0);
    }
}
