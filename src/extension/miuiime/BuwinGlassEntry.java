package miuiime;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import app.buwin.glass.LiquidGlass;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Add the Kyant controls as an expandable section of the original settings window. */
public final class BuwinGlassEntry {
    private static final String TAG = "buwin.kyant.dialog";

    private static WeakReference<LiquidGlass> activePreview = new WeakReference<>(null);

    public static void attach(Dialog dialog) {
        try {
            Context context = dialog.getContext();
            while (context instanceof ContextWrapper && !(context instanceof Activity)) {
                Context base = ((ContextWrapper) context).getBaseContext();
                if (base == context) return;
                context = base;
            }
            if (!(context instanceof Activity)) return;
            Activity activity = (Activity) context;
            View root = dialog.findViewById(android.R.id.content);
            if (!(root instanceof FrameLayout) || root.findViewWithTag(TAG) != null) return;
            FrameLayout frame = (FrameLayout) root;
            if (frame.getChildCount() != 1) return;
            View original = frame.getChildAt(0);
            frame.removeView(original);
            LinearLayout layout = new LinearLayout(activity);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.addView(original, new LinearLayout.LayoutParams(-1, 0, 1f));

            LinearLayout section = new LinearLayout(activity);
            section.setTag(TAG);
            section.setOrientation(LinearLayout.VERTICAL);
            boolean dark = (activity.getResources().getConfiguration().uiMode & 48) == 32;
            int text = dark ? 0xffedf3f9 : 0xff172734;
            int muted = dark ? 0xffa8b8c7 : 0xff526779;
            int accent = dark ? 0xff2979ff : 0xff2979ff;
            int cardBg = dark ? 0xff1e1e20 : 0xffffffff;
            int cardBorder = dark ? 0x22ffffff : 0x14000000;

            GradientDrawable cardShape = new GradientDrawable();
            cardShape.setColor(cardBg);
            cardShape.setCornerRadius(dp(activity, 20));
            cardShape.setStroke(dp(activity, 1), cardBorder);
            section.setBackground(cardShape);

            int pad = dp(activity, 16);
            section.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams sectionLp = new LinearLayout.LayoutParams(-1, -2);
            sectionLp.setMargins(pad, dp(activity, 8), pad, dp(activity, 12));

            SharedPreferences settings = activity.getSharedPreferences("buwin_liquid_glass", Context.MODE_MULTI_PROCESS);
            boolean isEnabled = settings.getBoolean("refraction_enabled", false);

            // Inline expansion area inside the settings dialog instead of opening a popup
            LinearLayout expanded = new LinearLayout(activity);
            expanded.setTag("buwin.kyant.expanded");
            expanded.setOrientation(LinearLayout.VERTICAL);
            expanded.setVisibility(isEnabled ? View.VISIBLE : View.GONE);

            // Toggle component (Try host app's native MMSwitchBtn first)
            View toggle = obtainNativeToggle(activity);
            if (toggle != null) {
                configureNativeToggle(toggle, isEnabled, activity, settings, expanded);

                int toggleWidth = dp(activity, 52);
                int toggleHeight = dp(activity, 32);
                try {
                    Class<?> dimensions = Class.forName("com.tencent.wetype.plugin.hld.q");
                    toggleWidth = activity.getResources().getDimensionPixelSize(dimensions.getField("SwitchBtnWidth").getInt(null));
                    toggleHeight = activity.getResources().getDimensionPixelSize(dimensions.getField("SwitchBtnHeight").getInt(null));
                } catch (Throwable ignored) {}

                LinearLayout headerRow = new LinearLayout(activity);
                headerRow.setOrientation(LinearLayout.HORIZONTAL);
                headerRow.setGravity(Gravity.CENTER_VERTICAL);
                headerRow.setMinimumHeight(dp(activity, 44));

                LinearLayout textCol = new LinearLayout(activity);
                textCol.setOrientation(LinearLayout.VERTICAL);

                TextView title = new TextView(activity);
                title.setText("Liquid Glass");
                title.setTextColor(text);
                title.setTypeface(null, Typeface.BOLD);
                title.setTextSize(16);
                textCol.addView(title);

                TextView subtitle = new TextView(activity);
                subtitle.setText("Khúc xạ và tán sắc ánh sáng quang học");
                subtitle.setTextColor(muted);
                subtitle.setTextSize(12);
                textCol.addView(subtitle);

                headerRow.addView(textCol, new LinearLayout.LayoutParams(0, -2, 1f));
                toggle.setTag("buwin.kyant.toggle");
                headerRow.addView(toggle, new LinearLayout.LayoutParams(toggleWidth, toggleHeight));
                final View finalToggle = toggle;
                headerRow.setClickable(true);
                headerRow.setFocusable(true);
                headerRow.setOnClickListener(v -> finalToggle.performClick());

                section.addView(headerRow, new LinearLayout.LayoutParams(-1, -2));
            } else {
                Switch enable = new Switch(activity);
                enable.setTag("buwin.kyant.toggle");
                enable.setText("Liquid Glass");
                enable.setTextColor(text);
                enable.setTypeface(null, Typeface.BOLD);
                enable.setMinHeight(dp(activity, 44));
                enable.setChecked(isEnabled);
                enable.setEnabled(android.os.Build.VERSION.SDK_INT >= 33);
                enable.setOnCheckedChangeListener((view, checked) -> {
                    onToggleChanged(activity, settings, expanded, checked);
                });
                section.addView(enable);
            }

            // Live preview area with draggable LiquidGlass element (Kyant0 style)
            addLivePreview(expanded, activity, settings, dark);

            // Sliders area (Refraction Height, Refraction Amount, Chromatic Aberration - NO BLUR)
            LinearLayout sliders = new LinearLayout(activity);
            sliders.setOrientation(LinearLayout.VERTICAL);
            expanded.addView(sliders);
            addSliderControls(sliders, text, muted, accent, activity, settings);

            // Footer action buttons
            LinearLayout footer = new LinearLayout(activity);
            footer.setOrientation(LinearLayout.HORIZONTAL);
            footer.setGravity(Gravity.CENTER_VERTICAL);
            footer.setPadding(0, dp(activity, 8), 0, 0);

            TextView resetBtn = new TextView(activity);
            resetBtn.setText("Khôi phục mặc định");
            resetBtn.setTextColor(accent);
            resetBtn.setTextSize(13);
            resetBtn.setPadding(dp(activity, 8), dp(activity, 6), dp(activity, 8), dp(activity, 6));
            resetBtn.setClickable(true);
            resetBtn.setFocusable(true);
            resetBtn.setOnClickListener(v -> {
                settings.edit()
                    .putInt(LiquidGlass.Control.HEIGHT.name(), LiquidGlass.Control.HEIGHT.initial)
                    .putInt(LiquidGlass.Control.AMOUNT.name(), LiquidGlass.Control.AMOUNT.initial)
                    .putInt(LiquidGlass.Control.DISPERSION.name(), LiquidGlass.Control.DISPERSION.initial)
                    .apply();
                sliders.removeAllViews();
                addSliderControls(sliders, text, muted, accent, activity, settings);
                LiquidGlass preview = activePreview.get();
                if (preview != null) {
                    preview.setTranslationX(0);
                    preview.setTranslationY(0);
                    preview.invalidate();
                }
                vn.honor.viettype.KeyboardGlass.refresh();
            });
            footer.addView(resetBtn);

            View spacer = new View(activity);
            footer.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

            TextView advanced = new TextView(activity);
            advanced.setText("Mở toàn bộ cài đặt  ›");
            advanced.setTextColor(accent);
            advanced.setTextSize(13);
            advanced.setPadding(dp(activity, 8), dp(activity, 6), dp(activity, 8), dp(activity, 6));
            advanced.setFocusable(true);
            advanced.setOnClickListener(view -> {
                dialog.dismiss();
                activity.startActivity(new Intent().setClassName(activity.getPackageName(),
                    "com.tencent.wetype.plugin.hld.reactnative.activity.ImeMainSettingActivity"));
            });
            footer.addView(advanced);

            expanded.addView(footer, new LinearLayout.LayoutParams(-1, -2));

            section.addView(expanded, new LinearLayout.LayoutParams(-1, -2));
            layout.addView(section, sectionLp);
            frame.addView(layout, new FrameLayout.LayoutParams(-1, -1));
        } catch (RuntimeException error) {
            android.util.Log.w("BuwinGlass", "Cannot add controls to the original glass settings", error);
        }
    }

    private static void addLivePreview(LinearLayout parent, Activity activity, SharedPreferences settings, boolean dark) {
        FrameLayout previewContainer = new FrameLayout(activity);
        int containerHeight = dp(activity, 130);
        previewContainer.setClipToPadding(true);

        GradientDrawable previewBg = new GradientDrawable();
        previewBg.setCornerRadius(dp(activity, 16));
        previewBg.setColor(dark ? 0xff151820 : 0xffedf2f7);
        previewContainer.setBackground(previewBg);
        previewContainer.setClipToOutline(true);

        ImageView backdrop = new ImageView(activity);
        backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap sampleBmp = createSampleBackdrop();
        backdrop.setImageBitmap(sampleBmp);
        previewContainer.addView(backdrop, new FrameLayout.LayoutParams(-1, -1));

        LiquidGlass lens = new LiquidGlass(activity);
        lens.setBackdropAnchor(backdrop);
        lens.backdrop(sampleBmp, sampleBmp.getWidth(), sampleBmp.getHeight(), 0, 0, true);
        activePreview = new WeakReference<>(lens);

        int lensWidth = dp(activity, 110);
        int lensHeight = dp(activity, 64);
        FrameLayout.LayoutParams lensParams = new FrameLayout.LayoutParams(lensWidth, lensHeight, Gravity.CENTER);
        previewContainer.addView(lens, lensParams);

        // Interactive drag gesture (action down / move)
        final float[] touchCoord = new float[4];
        lens.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    touchCoord[0] = event.getRawX();
                    touchCoord[1] = event.getRawY();
                    touchCoord[2] = v.getTranslationX();
                    touchCoord[3] = v.getTranslationY();
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - touchCoord[0];
                    float dy = event.getRawY() - touchCoord[1];
                    float maxX = (previewContainer.getWidth() - v.getWidth()) / 2f;
                    float maxY = (previewContainer.getHeight() - v.getHeight()) / 2f;
                    v.setTranslationX(Math.max(-maxX, Math.min(maxX, touchCoord[2] + dx)));
                    v.setTranslationY(Math.max(-maxY, Math.min(maxY, touchCoord[3] + dy)));
                    v.invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    return true;
            }
            return false;
        });

        LinearLayout.LayoutParams containerLp = new LinearLayout.LayoutParams(-1, containerHeight);
        containerLp.topMargin = dp(activity, 10);
        containerLp.bottomMargin = dp(activity, 6);
        parent.addView(previewContainer, containerLp);

        TextView hint = new TextView(activity);
        hint.setText("✦ Chạm và kéo thanh kính để xem hiệu ứng khúc xạ di chuyển");
        hint.setTextColor(dark ? 0x88ffffff : 0x88000000);
        hint.setTextSize(11);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, 0, 0, dp(activity, 6));
        parent.addView(hint);
    }

    private static Bitmap createSampleBackdrop() {
        Bitmap bitmap = Bitmap.createBitmap(480, 240, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        canvas.drawColor(0xff121826);
        paint.setColor(0xff00d2ff);
        canvas.drawCircle(90, 70, 140, paint);
        paint.setColor(0xff7b2cbf);
        canvas.drawCircle(390, 180, 160, paint);
        paint.setColor(0xffff7b00);
        canvas.drawCircle(290, 60, 110, paint);
        paint.setColor(0xff06d6a0);
        canvas.drawCircle(150, 210, 100, paint);

        paint.setColor(0xddffffff);
        paint.setTextSize(26);
        paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("LIQUID GLASS", 240, 110, paint);

        paint.setTextSize(14);
        paint.setColor(0xbbffffff);
        canvas.drawText("Kyant0 AGSL Refraction", 240, 145, paint);

        return bitmap;
    }

    private static View obtainNativeToggle(Context context) {
        try {
            Class<?> h0Class = Class.forName("com.tencent.wetype.plugin.hld.view.setting.h0");
            Object h0Instance = h0Class.getConstructor(Context.class).newInstance(context);
            View toggle = (View) h0Class.getMethod("getAccessoryCheckBox").invoke(h0Instance);
            if (toggle != null && toggle.getParent() instanceof ViewGroup) {
                ((ViewGroup) toggle.getParent()).removeView(toggle);
            }
            return toggle;
        } catch (Throwable t) {
            try {
                Class<?> switchClass = Class.forName("com.tencent.mm.ui.widget.MMSwitchBtn");
                try {
                    return (View) switchClass.getConstructor(Context.class).newInstance(context);
                } catch (NoSuchMethodException e) {
                    return (View) switchClass.getConstructor(Context.class, android.util.AttributeSet.class).newInstance(context, null);
                }
            } catch (Throwable t2) {
                return null;
            }
        }
    }

    private static void configureNativeToggle(View toggle, boolean isEnabled, Activity activity,
                                              SharedPreferences settings, LinearLayout expanded) {
        try {
            Method setCheck = toggle.getClass().getMethod("setCheck", boolean.class);
            setCheck.invoke(toggle, isEnabled);
        } catch (Throwable ignored) {}

        try {
            Class<?> listenerInterface = Class.forName("com.tencent.mm.ui.widget.MMSwitchBtn$a");
            Object proxy = Proxy.newProxyInstance(
                listenerInterface.getClassLoader(),
                new Class<?>[]{listenerInterface},
                (p, method, args) -> {
                    if (args != null && args.length == 1 && args[0] instanceof Boolean) {
                        boolean checked = (Boolean) args[0];
                        onToggleChanged(activity, settings, expanded, checked);
                    }
                    return null;
                }
            );
            Method setSwitchListener = toggle.getClass().getMethod("setSwitchListener", listenerInterface);
            setSwitchListener.invoke(toggle, proxy);
        } catch (Throwable ignored) {}
    }

    private static void onToggleChanged(Activity activity, SharedPreferences settings, LinearLayout expanded, boolean checked) {
        settings.edit().putBoolean("refraction_enabled", checked).commit();
        expanded.setVisibility(checked ? View.VISIBLE : View.GONE);
        if (checked) {
            vn.honor.viettype.KeyboardGlass.refresh();
        } else {
            activity.stopService(new Intent()
                .setClassName(activity.getPackageName(), "vn.honor.viettype.GlassCapture"));
            vn.honor.viettype.KeyboardGlass.clear();
            vn.honor.viettype.KeyboardGlass.refresh();
        }
    }

    private static void addSliderControls(LinearLayout parent, int labelColor, int mutedColor, int accentColor,
                                         Activity activity, SharedPreferences settings) {
        Context context = parent.getContext();
        // ONLY Refraction controls: HEIGHT, AMOUNT, DISPERSION (NO BLUR, NO CORNER)
        LiquidGlass.Control[] controls = new LiquidGlass.Control[]{
            LiquidGlass.Control.HEIGHT,
            LiquidGlass.Control.AMOUNT,
            LiquidGlass.Control.DISPERSION
        };

        for (LiquidGlass.Control control : controls) {
            LinearLayout rowHeader = new LinearLayout(context);
            rowHeader.setOrientation(LinearLayout.HORIZONTAL);
            rowHeader.setPadding(0, dp(context, 8), 0, dp(context, 2));

            TextView label = new TextView(context);
            label.setText(control.label);
            label.setTextColor(labelColor);
            label.setTextSize(13);
            label.setTypeface(null, Typeface.BOLD);
            rowHeader.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));

            int current = settings.getInt(control.name(), control.initial);
            TextView valueText = new TextView(context);
            valueText.setText(formatValue(control, current));
            valueText.setTextColor(accentColor);
            valueText.setTextSize(13);
            valueText.setTypeface(null, Typeface.BOLD);
            rowHeader.addView(valueText);

            parent.addView(rowHeader);

            View slider = createHostSlider(context, control, current, valueText, settings);
            if (slider != null) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(context, 32));
                lp.topMargin = dp(context, 2);
                lp.bottomMargin = dp(context, 6);
                parent.addView(slider, lp);
            } else {
                // Fallback: styled SeekBar (pill track with accent color)
                SeekBar fallbackBar = new SeekBar(context);
                fallbackBar.setMax(control.max);
                fallbackBar.setProgress(current);
                if (android.os.Build.VERSION.SDK_INT >= 21) {
                    ColorStateList tint = ColorStateList.valueOf(accentColor);
                    fallbackBar.setProgressTintList(tint);
                    fallbackBar.setThumbTintList(tint);
                }
                fallbackBar.setContentDescription(control.label);
                fallbackBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onStartTrackingTouch(SeekBar bar) {}
                    @Override public void onStopTrackingTouch(SeekBar bar) {}
                    @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                        valueText.setText(formatValue(control, value));
                        if (fromUser) {
                            applySliderValue(control, value, settings);
                        }
                    }
                });
                parent.addView(fallbackBar);
            }
        }
    }

    private static View createHostSlider(Context context, LiquidGlass.Control control, int current,
                                         TextView valueText, SharedPreferences settings) {
        // 1. Try ImeSliderVolumeSelector from host keyboard app
        try {
            Class<?> sliderClass = Class.forName("com.tencent.wetype.plugin.hld.view.ImeSliderVolumeSelector");
            View slider = null;
            try {
                slider = (View) sliderClass.getConstructor(Context.class, android.util.AttributeSet.class).newInstance(context, null);
            } catch (NoSuchMethodException e) {
                slider = (View) sliderClass.getConstructor(Context.class).newInstance(context);
            }

            sliderClass.getMethod("setMaxValue", int.class).invoke(slider, control.max);
            sliderClass.getMethod("setCurValue", int.class).invoke(slider, current);

            Class<?> listenerInterface = Class.forName("com.tencent.wetype.plugin.hld.view.ImeSliderVolumeSelector$b");
            Object proxy = Proxy.newProxyInstance(
                listenerInterface.getClassLoader(),
                new Class<?>[]{listenerInterface},
                (p, method, args) -> {
                    if ("a".equals(method.getName()) && args != null && args.length >= 1) {
                        int val = ((Number) args[0]).intValue();
                        valueText.setText(formatValue(control, val));
                        applySliderValue(control, val, settings);
                    }
                    return null;
                }
            );
            sliderClass.getMethod("setOnProgressChangedListener", listenerInterface).invoke(slider, proxy);
            return slider;
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            // Fall through to ImeSeekBar
        } catch (Throwable t) {
            android.util.Log.w("BuwinGlass", "Failed to instantiate ImeSliderVolumeSelector", t);
        }

        // 2. Try ImeSeekBar from host keyboard app
        try {
            Class<?> seekClass = Class.forName("com.tencent.wetype.plugin.hld.view.ImeSeekBar");
            View slider = null;
            try {
                slider = (View) seekClass.getConstructor(Context.class, android.util.AttributeSet.class).newInstance(context, null);
            } catch (NoSuchMethodException e) {
                slider = (View) seekClass.getConstructor(Context.class).newInstance(context);
            }

            seekClass.getMethod("setTotalSize", int.class).invoke(slider, control.max);
            seekClass.getMethod("setMinSize", int.class).invoke(slider, 0);
            seekClass.getMethod("setInitSeekSize", int.class).invoke(slider, current);

            Class<?> callbackInterface = Class.forName("com.tencent.wetype.plugin.hld.view.f");
            Object proxy = Proxy.newProxyInstance(
                callbackInterface.getClassLoader(),
                new Class<?>[]{callbackInterface},
                (p, method, args) -> {
                    if ("a".equals(method.getName()) && args != null && args.length >= 1) {
                        int val = ((Number) args[0]).intValue();
                        valueText.setText(formatValue(control, val));
                        applySliderValue(control, val, settings);
                    }
                    return null;
                }
            );
            seekClass.getMethod("setIImeSeekCallback", callbackInterface).invoke(slider, proxy);
            return slider;
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            // Fallback to styled SeekBar
        } catch (Throwable t) {
            android.util.Log.w("BuwinGlass", "Failed to instantiate ImeSeekBar", t);
        }

        return null;
    }

    private static void applySliderValue(LiquidGlass.Control control, int value, SharedPreferences settings) {
        settings.edit().putInt(control.name(), value).apply();
        LiquidGlass preview = activePreview.get();
        if (preview != null) {
            preview.invalidate();
        }
        vn.honor.viettype.KeyboardGlass.refresh();
    }

    private static String formatValue(LiquidGlass.Control control, int value) {
        return value + (control == LiquidGlass.Control.DISPERSION ? "%" : " dp");
    }

    private static int dp(Context context, float n) {
        return Math.round(n * context.getResources().getDisplayMetrics().density);
    }
}
