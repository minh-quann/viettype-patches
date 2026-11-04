package miuiime;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** Add the Kyant controls as a section of the original settings window. */
public final class BuwinGlassEntry {
    private static final String TAG = "buwin.kyant.dialog";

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
            int text = dark ? 0xffeaf3fb : 0xff173245;
            int accent = dark ? 0xff9dd7ff : 0xff075b88;
            section.setBackgroundColor(dark ? 0xff182833 : 0xffe9f3fa);
            int pad = dp(activity, 20);
            section.setPadding(pad, dp(activity, 5), pad, dp(activity, 8));
            SharedPreferences settings = activity.getSharedPreferences("buwin_liquid_glass", Context.MODE_MULTI_PROCESS);
            boolean isEnabled = settings.getBoolean("refraction_enabled", false);

            // Inline expansion area inside the settings dialog instead of opening a popup
            LinearLayout expanded = new LinearLayout(activity);
            expanded.setTag("buwin.kyant.expanded");
            expanded.setOrientation(LinearLayout.VERTICAL);
            expanded.setVisibility(isEnabled ? View.VISIBLE : View.GONE);

            // Toggle component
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

                TextView title = new TextView(activity);
                title.setText("Liquid Glass");
                title.setTextColor(text);
                title.setTypeface(null, Typeface.BOLD);
                title.setTextSize(16);

                headerRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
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
                enable.setEnabled(android.os.Build.VERSION.SDK_INT >= 34);
                enable.setOnCheckedChangeListener((view, checked) -> {
                    onToggleChanged(activity, settings, expanded, checked);
                });
                section.addView(enable);
            }

            LinearLayout sliders = new LinearLayout(activity);
            sliders.setOrientation(LinearLayout.VERTICAL);
            expanded.addView(sliders);
            addSliderControls(sliders, text, accent, activity, settings);

            TextView advanced = new TextView(activity);
            advanced.setText("Mở toàn bộ cài đặt bàn phím  ›");
            advanced.setTextColor(accent);
            advanced.setTextSize(14);
            advanced.setGravity(Gravity.CENTER_VERTICAL);
            advanced.setMinHeight(dp(activity, 42));
            advanced.setFocusable(true);
            advanced.setOnClickListener(view -> {
                dialog.dismiss();
                activity.startActivity(new Intent().setClassName(activity.getPackageName(),
                    "com.tencent.wetype.plugin.hld.reactnative.activity.ImeMainSettingActivity"));
            });
            expanded.addView(advanced, new LinearLayout.LayoutParams(-1, -2));

            section.addView(expanded, new LinearLayout.LayoutParams(-1, -2));
            layout.addView(section, new LinearLayout.LayoutParams(-1, -2));
            frame.addView(layout, new FrameLayout.LayoutParams(-1, -1));
        } catch (RuntimeException error) {
            android.util.Log.w("BuwinGlass", "Cannot add controls to the original glass settings", error);
        }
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

    private static void addSliderControls(LinearLayout parent, int labelColor, int accentColor,
                                         Activity activity, SharedPreferences settings) {
        Context context = parent.getContext();
        SharedPreferences wetype = context.getSharedPreferences("wetype_settings", Context.MODE_MULTI_PROCESS);
        app.buwin.glass.LiquidGlass.Control[] controls = new app.buwin.glass.LiquidGlass.Control[]{
            app.buwin.glass.LiquidGlass.Control.AMOUNT,
            app.buwin.glass.LiquidGlass.Control.DISPERSION,
            app.buwin.glass.LiquidGlass.Control.BLUR
        };

        for (app.buwin.glass.LiquidGlass.Control control : controls) {
            TextView label = new TextView(context);
            label.setTextColor(labelColor);
            label.setTextSize(13);
            label.setPadding(0, dp(context, 8), 0, dp(context, 2));

            int current;
            if (control == app.buwin.glass.LiquidGlass.Control.CORNER) {
                current = wetype.getInt("corner_radius", settings.getInt(control.name(), control.initial));
            } else {
                current = settings.getInt(control.name(), control.initial);
            }
            label.setText(formatLabel(control, current));
            parent.addView(label);

            View slider = createHostSlider(context, control, current, label, settings, wetype);
            if (slider != null) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(context, 32));
                lp.topMargin = dp(context, 4);
                lp.bottomMargin = dp(context, 6);
                parent.addView(slider, lp);
            } else {
                // Fallback: standard styled SeekBar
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
                        label.setText(formatLabel(control, value));
                        if (fromUser) {
                            applySliderValue(control, value, settings, wetype);
                        }
                    }
                });
                parent.addView(fallbackBar);
            }
        }
    }

    private static View createHostSlider(Context context, app.buwin.glass.LiquidGlass.Control control, int current,
                                         TextView label, SharedPreferences settings, SharedPreferences wetype) {
        // 1. Try ImeSliderVolumeSelector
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
                        label.setText(formatLabel(control, val));
                        applySliderValue(control, val, settings, wetype);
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

        // 2. Try ImeSeekBar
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
                        label.setText(formatLabel(control, val));
                        applySliderValue(control, val, settings, wetype);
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

    private static void applySliderValue(app.buwin.glass.LiquidGlass.Control control, int value,
                                        SharedPreferences settings, SharedPreferences wetype) {
        settings.edit().putInt(control.name(), value).apply();
        if (control == app.buwin.glass.LiquidGlass.Control.CORNER) {
            wetype.edit().putInt("corner_radius", value).apply();
        } else if (control == app.buwin.glass.LiquidGlass.Control.BLUR) {
            wetype.edit().putInt("blur_radius", value * 4).apply();
        }
        vn.honor.viettype.KeyboardGlass.refresh();
    }

    private static String formatLabel(app.buwin.glass.LiquidGlass.Control control, int value) {
        return control.label + " · " + value + (control == app.buwin.glass.LiquidGlass.Control.DISPERSION ? "%" : " dp");
    }

    private static int dp(Context context, float n) {
        return Math.round(n * context.getResources().getDisplayMetrics().density);
    }
}
