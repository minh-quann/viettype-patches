package vn.honor.viettype;

import java.lang.reflect.Method;
import java.util.*;

/** Run before Yoga measures the tree, so text and card geometry stay in sync. */
public final class AdaptiveUi {
    private static final Map<Object, Boolean> localized = Collections.synchronizedMap(new WeakHashMap<Object, Boolean>());
    private static final Map<Object, Boolean> rows = Collections.synchronizedMap(new WeakHashMap<Object, Boolean>());
    public static void direction(Object node, String direction) {
        if ("row".equals(direction) || "row-reverse".equals(direction)) rows.put(node, true);
        else rows.remove(node);
    }
    private static float density = 1;
    private static boolean installed;
    private static final Map<android.widget.TextView, Float> originalSizes = new WeakHashMap<>();
    private static final Set<android.view.View> observed = Collections.newSetFromMap(new WeakHashMap<android.view.View, Boolean>());
    public static void observe(android.view.View root) {
        if (root == null || !observed.add(root)) return;
        java.lang.ref.WeakReference<android.view.View> ref = new java.lang.ref.WeakReference<>(root);
        root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            android.view.View view = ref.get();
            if (view != null && view.isShown()) { nativeLabels(view); ClipboardExtras.adjust(view); }
        });
    }
    public static void init(android.content.Context context) {
        density = context.getResources().getDisplayMetrics().density;
        android.content.Context app = context.getApplicationContext();
        if (installed || !(app instanceof android.app.Application)) return;
        installed = true;
        ((android.app.Application)app).registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks() {
            public void onActivityCreated(android.app.Activity a, android.os.Bundle b) {
                android.view.View root = a.getWindow().getDecorView();
                root.getViewTreeObserver().addOnGlobalLayoutListener(() -> nativeLabels(root));
            }
            public void onActivityResumed(android.app.Activity a) { a.getWindow().getDecorView().post(() -> nativeLabels(a.getWindow().getDecorView())); }
            public void onActivityStarted(android.app.Activity a) {}
            public void onActivityPaused(android.app.Activity a) {}
            public void onActivityStopped(android.app.Activity a) {}
            public void onActivitySaveInstanceState(android.app.Activity a, android.os.Bundle b) {}
            public void onActivityDestroyed(android.app.Activity a) {}
        });
    }
    private static void nativeLabels(android.view.View view) {
        if (NativeSettings.TAG.equals(view.getTag()) || "buwin.clipboard.panel".equals(view.getTag())) return;
        // React views must be measured in Yoga, never resized behind its back.
        if (view.getClass().getName().startsWith("com.facebook.react.")) return;
        if (view instanceof android.widget.TextView && !(view instanceof android.widget.EditText)) {
            android.widget.TextView text = (android.widget.TextView)view;
            String label = String.valueOf(text.getText());
            if (Translator.isLabel(label)) {
                Float size = originalSizes.get(text);
                if (size == null) { size = text.getTextSize(); originalSizes.put(text, size); }
                int maximum = Math.max(11, Math.round(size / text.getResources().getDisplayMetrics().scaledDensity * .88f));
                if (android.os.Build.VERSION.SDK_INT >= 26 && text.getAutoSizeTextType() == 0) {
                    text.setIncludeFontPadding(true);
                    if (maximum > 11) text.setAutoSizeTextTypeUniformWithConfiguration(11, maximum, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
                    else {
                        float pixels = Math.min(size, 11f * text.getResources().getDisplayMetrics().scaledDensity);
                        if (text.getTextSize() != pixels) text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, pixels);
                    }
                }

            }
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup)view;
            for (int i = 0; i < group.getChildCount(); i++) nativeLabels(group.getChildAt(i));
        }
    }
    public static float font(float value) {
        return Float.isNaN(value) || value <= 0 ? value : Math.min(value, Math.max(11f, value * .88f));
    }
    public static void mark(Object node, String source) {
        if (source != null && (!source.equals(Translator.translate(source)) || Translator.isLabel(source))) localized.put(node, true);
    }
    private static Object call(Object node, String name, Class<?>[] types, Object... args) throws Exception {
        return node.getClass().getMethod(name, types).invoke(node, args);
    }
    private static Object call(Object node, String name) throws Exception { return call(node, name, new Class<?>[0]); }
    private static void number(Object node, String name, float value) throws Exception { call(node, name, new Class<?>[]{float.class}, value); }
    public static void layout(Object root) {
        try { visit(root, 0, false); }
        catch (Exception e) { android.util.Log.w("VietType", "Cannot adapt translated card", e); }
    }
    private static boolean visit(Object node, int depth, boolean parentRow) throws Exception {
        if (node == null || depth > 80) return false;
        boolean text = localized.containsKey(node);
        int children = ((Number)call(node, "b")).intValue();
        boolean row = rows.containsKey(node);
        for (int i = 0; i < children; i++)
            text |= visit(call(node, "a", new Class<?>[]{int.class}, i), depth + 1, row);
        if (!text) return false;
        // Virtual text/span nodes have no YogaNode. Propagate localization to
        // their real text parent without querying layout on the virtual node.
        if (Boolean.TRUE.equals(call(node, "O"))) return true;
        String type = String.valueOf(call(node, "u"));
        if (type.contains("RawText") || type.contains("TextInput")) return true;
        if (depth > 1 && parentRow) {
            // Shrink along a horizontal row only. Applying flexShrink to
            // vertical screen columns would collapse cards inside ScrollView.
            number(node, "setFlexShrink", 1f);
            number(node, "i1", 0f);
        }
        if (type.contains("Text")) {
            call(node, "setNumberOfLines", new Class<?>[]{int.class}, 0);
            call(node, "setIncludeFontPadding", new Class<?>[]{boolean.class}, true);
        }
        // Only content-sized text containers. Keep screen roots, percentage
        // heights, image-only containers and large panels under host control.
        if (depth > 1 && (type.contains("Text") || type.equals("RCTView"))) {
            String height = String.valueOf(call(node, "J"));
            try {
                float px = Float.parseFloat(height);
                if (px >= 20f * density && px <= 240f * density) {
                    number(node, "g1", px); // Preserve the original minimum height.
                    call(node, "a1");       // Yoga height:auto.
                    number(node, "d1", Float.NaN); // Remove the clipping maxHeight.
                }
            } catch (NumberFormatException ignored) {}
        }
        return true;
    }
}
