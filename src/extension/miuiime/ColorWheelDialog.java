package miuiime;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ComposeShader;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.function.Consumer;

/**
 * Visual Circular Color Wheel Picker dialog for keyboard appearance customization.
 */
public final class ColorWheelDialog {

    public static void show(Activity activity, String title, int initialColor, Consumer<Integer> onSelected) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;

        boolean isDark = (activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;

        int dialogBgColor = isDark ? 0xFF202022 : 0xFFFFFFFF;
        int textColor = isDark ? 0xFFEEEEEE : 0xFF1C1C1E;
        int subTextColor = isDark ? 0xFF8E8E93 : 0xFF636366;
        int cardBgColor = isDark ? 0xFF2C2C2E : 0xFFF2F2F7;
        int borderColor = isDark ? 0x33FFFFFF : 0x1F000000;

        float density = activity.getResources().getDisplayMetrics().density;
        int pad16 = (int) (16 * density);
        int pad12 = (int) (12 * density);
        int pad8 = (int) (8 * density);

        // Color states
        final float[] hsv = new float[3];
        Color.colorToHSV(initialColor, hsv);
        final int[] currentAlpha = new int[]{Color.alpha(initialColor)};
        final int[] currentColor = new int[]{initialColor};

        AlertDialog.Builder builder = new AlertDialog.Builder(activity);

        ScrollView scrollView = new ScrollView(activity);
        scrollView.setFillViewport(true);
        scrollView.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad16, pad16, pad16, pad16);
        root.setBackgroundColor(dialogBgColor);
        scrollView.addView(root);

        // Title
        TextView titleView = new TextView(activity);
        titleView.setText(title != null ? title : "Chọn màu");
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(textColor);
        titleView.setGravity(Gravity.CENTER_HORIZONTAL);
        titleView.setPadding(0, 0, 0, pad12);
        root.addView(titleView);

        // Preview & Hex row
        LinearLayout previewCard = new LinearLayout(activity);
        previewCard.setOrientation(LinearLayout.HORIZONTAL);
        previewCard.setGravity(Gravity.CENTER_VERTICAL);
        previewCard.setPadding(pad12, pad8, pad12, pad8);
        GradientDrawable previewCardBg = new GradientDrawable();
        previewCardBg.setColor(cardBgColor);
        previewCardBg.setCornerRadius(14 * density);
        previewCardBg.setStroke(1, borderColor);
        previewCard.setBackground(previewCardBg);

        // Old color circle
        LinearLayout oldContainer = new LinearLayout(activity);
        oldContainer.setOrientation(LinearLayout.VERTICAL);
        oldContainer.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView oldLabel = new TextView(activity);
        oldLabel.setText("Trước");
        oldLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        oldLabel.setTextColor(subTextColor);
        View oldColorView = new View(activity);
        int circleSize = (int) (36 * density);
        LinearLayout.LayoutParams circleParams = new LinearLayout.LayoutParams(circleSize, circleSize);
        oldColorView.setLayoutParams(circleParams);
        GradientDrawable oldDrawable = new GradientDrawable();
        oldDrawable.setShape(GradientDrawable.OVAL);
        oldDrawable.setColor(initialColor);
        oldDrawable.setStroke(1, borderColor);
        oldColorView.setBackground(oldDrawable);
        oldContainer.addView(oldColorView);
        oldContainer.addView(oldLabel);
        previewCard.addView(oldContainer);

        // Arrow
        TextView arrowView = new TextView(activity);
        arrowView.setText("→");
        arrowView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        arrowView.setTextColor(subTextColor);
        arrowView.setPadding(pad12, 0, pad12, 0);
        previewCard.addView(arrowView);

        // New color circle
        LinearLayout newContainer = new LinearLayout(activity);
        newContainer.setOrientation(LinearLayout.VERTICAL);
        newContainer.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView newLabel = new TextView(activity);
        newLabel.setText("Mới");
        newLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        newLabel.setTextColor(subTextColor);
        View newColorView = new View(activity);
        newColorView.setLayoutParams(new LinearLayout.LayoutParams(circleSize, circleSize));
        GradientDrawable newDrawable = new GradientDrawable();
        newDrawable.setShape(GradientDrawable.OVAL);
        newDrawable.setColor(initialColor);
        newDrawable.setStroke(1, borderColor);
        newColorView.setBackground(newDrawable);
        newContainer.addView(newColorView);
        newContainer.addView(newLabel);
        previewCard.addView(newContainer);

        // Hex Code Display
        TextView hexView = new TextView(activity);
        hexView.setText(formatHex(initialColor));
        hexView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        hexView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        hexView.setTextColor(textColor);
        hexView.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hexParams = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        hexView.setLayoutParams(hexParams);
        previewCard.addView(hexView);

        root.addView(previewCard);

        // Spacer
        View spacer1 = new View(activity);
        spacer1.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, pad12));
        root.addView(spacer1);

        // Wheel View
        ColorWheelView wheelView = new ColorWheelView(activity, hsv[0], hsv[1], hsv[2]);
        int wheelDim = (int) (220 * density);
        LinearLayout.LayoutParams wheelParams = new LinearLayout.LayoutParams(wheelDim, wheelDim);
        wheelParams.gravity = Gravity.CENTER_HORIZONTAL;
        wheelView.setLayoutParams(wheelParams);
        root.addView(wheelView);

        // Value / Brightness Slider
        TextView valueLabel = new TextView(activity);
        valueLabel.setText(String.format("Độ sáng: %d%%", Math.round(hsv[2] * 100)));
        valueLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        valueLabel.setTextColor(subTextColor);
        valueLabel.setPadding(0, pad12, 0, 0);
        root.addView(valueLabel);

        SeekBar valueBar = new SeekBar(activity);
        valueBar.setMax(100);
        valueBar.setProgress(Math.round(hsv[2] * 100));
        root.addView(valueBar);

        // Alpha Slider
        TextView alphaLabel = new TextView(activity);
        alphaLabel.setText(String.format("Độ mờ / Alpha: %d%%", Math.round(currentAlpha[0] * 100f / 255f)));
        alphaLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        alphaLabel.setTextColor(subTextColor);
        alphaLabel.setPadding(0, pad8, 0, 0);
        root.addView(alphaLabel);

        SeekBar alphaBar = new SeekBar(activity);
        alphaBar.setMax(255);
        alphaBar.setProgress(currentAlpha[0]);
        root.addView(alphaBar);

        // Callback to refresh UI
        Runnable updateDisplay = () -> {
            int rgb = Color.HSVToColor(hsv);
            currentColor[0] = (currentAlpha[0] << 24) | (rgb & 0x00FFFFFF);
            newDrawable.setColor(currentColor[0]);
            newColorView.invalidate();
            hexView.setText(formatHex(currentColor[0]));
            wheelView.setValue(hsv[2]);
            valueLabel.setText(String.format("Độ sáng: %d%%", Math.round(hsv[2] * 100)));
            alphaLabel.setText(String.format("Độ mờ / Alpha: %d%%", Math.round(currentAlpha[0] * 100f / 255f)));
        };

        wheelView.setOnColorChangeListener((hue, sat) -> {
            hsv[0] = hue;
            hsv[1] = sat;
            updateDisplay.run();
        });

        valueBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    hsv[2] = progress / 100f;
                    updateDisplay.run();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        alphaBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    currentAlpha[0] = progress;
                    updateDisplay.run();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // Quick Presets
        TextView presetLabel = new TextView(activity);
        presetLabel.setText("Màu gợi ý nhanh:");
        presetLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        presetLabel.setTextColor(subTextColor);
        presetLabel.setPadding(0, pad12, 0, pad8);
        root.addView(presetLabel);

        HorizontalScrollView presetScroll = new HorizontalScrollView(activity);
        presetScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout presetRow = new LinearLayout(activity);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        presetScroll.addView(presetRow);

        int[] presets = {
            0xFFFFFFFF, 0xFFF2F2F7, 0xFFB7BCC4, 0xFF8E8E93,
            0xFF414141, 0xFF2C2C2E, 0xFF1C1C1E, 0xFF000000,
            0xFF07C160, 0xFF007AFF, 0xFF5856D6, 0xFFFF2D55, 0xFFFF9500
        };

        int presetDotSize = (int) (30 * density);
        for (int pColor : presets) {
            View dot = new View(activity);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(presetDotSize, presetDotSize);
            p.setMargins(0, 0, (int) (8 * density), 0);
            dot.setLayoutParams(p);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(pColor);
            dotBg.setStroke(1, borderColor);
            dot.setBackground(dotBg);
            dot.setOnClickListener(v -> {
                Color.colorToHSV(pColor, hsv);
                currentAlpha[0] = Color.alpha(pColor);
                wheelView.setColor(hsv[0], hsv[1], hsv[2]);
                valueBar.setProgress(Math.round(hsv[2] * 100));
                alphaBar.setProgress(currentAlpha[0]);
                updateDisplay.run();
            });
            presetRow.addView(dot);
        }
        root.addView(presetScroll);

        // Buttons
        LinearLayout buttonRow = new LinearLayout(activity);
        buttonRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonRow.setGravity(Gravity.END);
        buttonRow.setPadding(0, pad16, 0, 0);

        Button cancelBtn = new Button(activity, null, android.R.attr.borderlessButtonStyle);
        cancelBtn.setText("Hủy");
        cancelBtn.setTextColor(subTextColor);

        Button applyBtn = new Button(activity, null, android.R.attr.borderlessButtonStyle);
        applyBtn.setText("Áp dụng");
        applyBtn.setTextColor(0xFF007AFF);
        applyBtn.setTypeface(Typeface.DEFAULT_BOLD);

        buttonRow.addView(cancelBtn);
        buttonRow.addView(applyBtn);
        root.addView(buttonRow);

        builder.setView(scrollView);
        AlertDialog dialog = builder.create();

        // Clicking old color resets
        oldColorView.setOnClickListener(v -> {
            Color.colorToHSV(initialColor, hsv);
            currentAlpha[0] = Color.alpha(initialColor);
            wheelView.setColor(hsv[0], hsv[1], hsv[2]);
            valueBar.setProgress(Math.round(hsv[2] * 100));
            alphaBar.setProgress(currentAlpha[0]);
            updateDisplay.run();
        });

        cancelBtn.setOnClickListener(v -> dialog.dismiss());
        applyBtn.setOnClickListener(v -> {
            if (onSelected != null) {
                onSelected.accept(currentColor[0]);
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    private static String formatHex(int color) {
        return String.format("#%08X", color);
    }

    /**
     * Circular HSV Color Disc view with interactive thumb.
     */
    public static final class ColorWheelView extends View {
        private final Paint huePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint valueMask = new Paint(Paint.ANTI_ALIAS_FLAG);

        private float hue;
        private float saturation;
        private float value = 1.0f;
        private float radius;
        private float centerX;
        private float centerY;

        private OnColorChangeListener listener;

        public interface OnColorChangeListener {
            void onColorChange(float hue, float sat);
        }

        public ColorWheelView(Context context, float hue, float sat, float val) {
            super(context);
            this.hue = hue;
            this.saturation = Math.max(0f, Math.min(1f, sat));
            this.value = Math.max(0f, Math.min(1f, val));

            thumbBorder.setStyle(Paint.Style.STROKE);
            thumbBorder.setStrokeWidth(context.getResources().getDisplayMetrics().density * 2.5f);
            thumbBorder.setColor(0xFFFFFFFF);

            thumbFill.setStyle(Paint.Style.FILL);
            valueMask.setStyle(Paint.Style.FILL);
        }

        public void setOnColorChangeListener(OnColorChangeListener l) {
            this.listener = l;
        }

        public void setColor(float h, float s, float v) {
            this.hue = h;
            this.saturation = Math.max(0f, Math.min(1f, s));
            this.value = Math.max(0f, Math.min(1f, v));
            invalidate();
        }

        public void setValue(float v) {
            this.value = Math.max(0f, Math.min(1f, v));
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            float pad = 16 * getResources().getDisplayMetrics().density;
            centerX = w / 2f;
            centerY = h / 2f;
            radius = Math.min(centerX, centerY) - pad;

            if (radius > 0) {
                SweepGradient sweep = new SweepGradient(centerX, centerY, new int[]{
                    0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF,
                    0xFF0000FF, 0xFFFF00FF, 0xFFFF0000
                }, null);
                RadialGradient radial = new RadialGradient(centerX, centerY, radius,
                    0xFFFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
                ComposeShader compose = new ComposeShader(sweep, radial, PorterDuff.Mode.SRC_OVER);
                huePaint.setShader(compose);
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (radius <= 0) return;

            // Draw color disc
            canvas.drawCircle(centerX, centerY, radius, huePaint);

            // Apply darkness mask if value < 1.0
            if (value < 1.0f) {
                int maskAlpha = Math.round((1.0f - value) * 255);
                valueMask.setColor(Color.argb(maskAlpha, 0, 0, 0));
                canvas.drawCircle(centerX, centerY, radius, valueMask);
            }

            // Draw thumb indicator
            float thumbR = saturation * radius;
            float rad = (float) Math.toRadians(hue);
            float thumbX = centerX + (float) (thumbR * Math.cos(rad));
            float thumbY = centerY + (float) (thumbR * Math.sin(rad));

            float density = getResources().getDisplayMetrics().density;
            float outerR = 12 * density;
            float innerR = 9 * density;

            // Shadow / dark rim
            Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
            shadow.setStyle(Paint.Style.STROKE);
            shadow.setStrokeWidth(3.5f * density);
            shadow.setColor(0x55000000);
            canvas.drawCircle(thumbX, thumbY, outerR + 0.5f * density, shadow);

            // White border
            canvas.drawCircle(thumbX, thumbY, outerR, thumbBorder);

            // Inner fill with current preview color
            int previewColor = Color.HSVToColor(new float[]{hue, saturation, value});
            thumbFill.setColor(previewColor);
            canvas.drawCircle(thumbX, thumbY, innerR, thumbFill);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    updateTouch(event.getX(), event.getY());
                    return true;
                case MotionEvent.ACTION_MOVE:
                    updateTouch(event.getX(), event.getY());
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
            }
            return super.onTouchEvent(event);
        }

        private void updateTouch(float x, float y) {
            float dx = x - centerX;
            float dy = y - centerY;
            float dist = (float) Math.hypot(dx, dy);

            saturation = Math.max(0f, Math.min(1f, dist / radius));
            float angle = (float) Math.toDegrees(Math.atan2(dy, dx));
            if (angle < 0) angle += 360f;
            hue = angle;

            invalidate();
            if (listener != null) {
                listener.onColorChange(hue, saturation);
            }
        }
    }
}
