package miuiime;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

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
            Switch enable = new Switch(activity);
            enable.setText("Liquid Glass");
            enable.setTextColor(text);
            enable.setTypeface(null, Typeface.BOLD);
            enable.setMinHeight(dp(activity, 44));
            enable.setChecked(isEnabled);
            enable.setEnabled(android.os.Build.VERSION.SDK_INT >= 34);
            section.addView(enable);

            // Inline expansion area inside the settings dialog instead of opening a popup
            LinearLayout expanded = new LinearLayout(activity);
            expanded.setOrientation(LinearLayout.VERTICAL);
            expanded.setVisibility(isEnabled ? View.VISIBLE : View.GONE);

            LinearLayout sliders = new LinearLayout(activity);
            sliders.setOrientation(LinearLayout.VERTICAL);
            expanded.addView(sliders);
            app.buwin.glass.LiquidGlassControls.addStyled(sliders, text, accent,
                () -> vn.honor.viettype.KeyboardGlass.refresh(),
                app.buwin.glass.LiquidGlass.Control.AMOUNT,
                app.buwin.glass.LiquidGlass.Control.DISPERSION,
                app.buwin.glass.LiquidGlass.Control.BLUR);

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

            enable.setOnCheckedChangeListener((view, checked) -> {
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
            });

            section.addView(expanded, new LinearLayout.LayoutParams(-1, -2));
            layout.addView(section, new LinearLayout.LayoutParams(-1, -2));
            frame.addView(layout, new FrameLayout.LayoutParams(-1, -1));
        } catch (RuntimeException error) {
            android.util.Log.w("BuwinGlass", "Cannot add controls to the original glass settings", error);
        }
    }

    private static int dp(Context context, int n) {
        return Math.round(n * context.getResources().getDisplayMetrics().density);
    }
}
