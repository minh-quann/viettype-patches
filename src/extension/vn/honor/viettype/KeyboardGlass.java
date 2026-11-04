package vn.honor.viettype;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Looper;
import android.view.View;
import android.widget.PopupWindow;
import app.buwin.glass.KyantLensShaders;
import app.buwin.glass.LiquidGlass;
import java.lang.ref.WeakReference;

/** Swap the backdrop on the existing host view without changing its parent or insets. */
public final class KeyboardGlass {
    private static WeakReference<Surface> docked = new WeakReference<>(null);
    private static WeakReference<Surface> floating = new WeakReference<>(null);

    private static final class Surface extends Drawable
        implements View.OnAttachStateChangeListener, View.OnLayoutChangeListener {
        final View content;
        final LiquidGlass lens;
        Drawable original;
        private RuntimeShader lensShader;
        private RuntimeShader dispersedLens;

        Surface(View content, LiquidGlass lens) {
            this.content = content;
            this.lens = lens;
            lens.setBackdropAnchor(content);
        }

        void updateRenderEffect() {
            if (Build.VERSION.SDK_INT < 33) return;
            if (Looper.myLooper() != Looper.getMainLooper()) {
                content.post(this::updateRenderEffect);
                return;
            }
            try {
                Context context = content.getContext();
                if (!LiquidGlass.refractionEnabled(context)) {
                    content.setRenderEffect(null);
                    return;
                }

                int w = content.getWidth();
                int h = content.getHeight();
                if (w <= 0 || h <= 0) return;

                SharedPreferences prefs = LiquidGlass.preferences(context);
                int heightDp = prefs.getInt("HEIGHT", 16);
                int amountDp = prefs.getInt("AMOUNT", 22);
                int dispersionPct = prefs.getInt("DISPERSION", 12);

                float density = context.getResources().getDisplayMetrics().density;
                float height = heightDp * density;
                float amount = amountDp * density;
                float dispersion = dispersionPct / 100f;

                if (height <= 0 || amount <= 0) {
                    content.setRenderEffect(null);
                    return;
                }

                SharedPreferences wetype = context.getSharedPreferences("wetype_settings", Context.MODE_MULTI_PROCESS);
                int cornerDp = prefs.getInt("CORNER", wetype.getInt("corner_radius", 26));
                float corner = Math.max(0f, Math.min(cornerDp * density, Math.min(w, h) / 2f));

                RuntimeShader shader;
                if (dispersion > 0) {
                    if (dispersedLens == null) {
                        dispersedLens = new RuntimeShader(KyantLensShaders.DISPERSION);
                    }
                    shader = dispersedLens;
                    shader.setFloatUniform("chromaticAberration", dispersion);
                } else {
                    if (lensShader == null) {
                        lensShader = new RuntimeShader(KyantLensShaders.LENS);
                    }
                    shader = lensShader;
                }

                shader.setFloatUniform("size", (float) w, (float) h);
                shader.setFloatUniform("offset", 0f, 0f);
                shader.setFloatUniform("cornerRadii", corner, corner, corner, corner);
                shader.setFloatUniform("refractionHeight", height);
                shader.setFloatUniform("refractionAmount", -amount);
                shader.setFloatUniform("depthEffect", 0f);

                RenderEffect effect = RenderEffect.createRuntimeShaderEffect(shader, "content");
                content.setRenderEffect(effect);
            } catch (Throwable t) {
                android.util.Log.e("KeyboardGlass", "Cannot update render effect", t);
            }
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
            if (width > 0 && height > 0) {
                updateRenderEffect();
            }
        }

        @Override public void draw(Canvas canvas) { lens.draw(canvas); }
        @Override public void setAlpha(int alpha) {}
        @Override public void setColorFilter(ColorFilter filter) {}
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public void onViewAttachedToWindow(View view) { updateRenderEffect(); }
        @Override public void onViewDetachedFromWindow(View view) { frame(null, 0, 0, 0, 0); }

        @Override
        public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                   int oldLeft, int oldTop, int oldRight, int oldBottom) {
            int w = right - left;
            int h = bottom - top;
            int oldW = oldRight - oldLeft;
            int oldH = oldBottom - oldTop;
            if (w > 0 && h > 0 && (w != oldW || h != oldH)) {
                updateRenderEffect();
            }
        }
    }

    static View wrap(View content) {
        bind(content, false);
        return content;
    }

    public static void wrapFloating(PopupWindow popup) {
        if (popup != null) bind(popup.getContentView(), true);
    }

    private static void bind(View content, boolean popup) {
        if (Build.VERSION.SDK_INT < 33 || content == null) return;
        Surface previous = (popup ? floating : docked).get();
        if (previous != null) {
            if (previous.content == content) {
                previous.updateRenderEffect();
                return;
            }
            previous.content.removeOnAttachStateChangeListener(previous);
            previous.content.removeOnLayoutChangeListener(previous);
            previous.frame(null, 0, 0, 0, 0);
            if (Build.VERSION.SDK_INT >= 33) {
                previous.content.setRenderEffect(null);
            }
        }
        LiquidGlass lens = new LiquidGlass(content.getContext());
        if (!lens.available()) return;
        Surface surface = new Surface(content, lens);
        content.addOnAttachStateChangeListener(surface);
        content.addOnLayoutChangeListener(surface);
        if (popup) floating = new WeakReference<>(surface);
        else docked = new WeakReference<>(surface);
        surface.updateRenderEffect();
    }

    public static void refresh() {
        Surface primary = docked.get(), secondary = floating.get();
        if (primary != null) {
            primary.refreshAppearance();
            primary.updateRenderEffect();
        }
        if (secondary != null) {
            secondary.refreshAppearance();
            secondary.updateRenderEffect();
        }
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
