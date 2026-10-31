package vn.honor.viettype;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.*;

/** Extension inserted into WeType's existing key listener. No native engine edits. */
public final class Vietnamese {
    private static WeakReference<InputMethodService> current = new WeakReference<>(null);
    private static WeakReference<LinearLayout> bar = new WeakReference<>(null);
    private static WeakReference<View> inputRoot = new WeakReference<>(null);
    private static WeakReference<View> pressedSuggestion = new WeakReference<>(null);
    private static android.os.Handler suggestionHandler;
    private static Runnable suggestionLongPress;
    private static boolean suggestionLongPressed;
    private static final StringBuilder raw = new StringBuilder();
    private static String rendered = "";
    private static boolean enabled = true, eligible = true, deleting, loading;
    private static volatile Lexicon lexicon;
    private static int expected = -1;
    private Vietnamese() {}

    public static void start(InputMethodService service, EditorInfo info) {
        current = new WeakReference<>(service);
        clear();
        enabled = service.getSharedPreferences("viettype", 0).getBoolean("enabled", true);
        int type = info == null ? 0 : info.inputType;
        int variation = type & InputType.TYPE_MASK_VARIATION;
        eligible = (type & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT
            && variation != InputType.TYPE_TEXT_VARIATION_PASSWORD
            && variation != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            && variation != InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            && variation != InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            && variation != InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS
            && variation != InputType.TYPE_TEXT_VARIATION_URI;
        expected = info == null ? -1 : info.initialSelEnd;
        Translator.init(service);
        loadDictionary(service.getApplicationContext());
        refresh();
    }
    private static synchronized void loadDictionary(final Context context) {
        if (lexicon != null || loading) return;
        loading = true;
        new Thread(() -> {
            try { lexicon = new Lexicon(context.getAssets().open("viettype/vi-prefix.tsv")); }
            catch (Exception e) { android.util.Log.e("VietType", "Cannot load Vietnamese dictionary", e); }
            finally { synchronized (Vietnamese.class) { loading = false; } }
            InputMethodService s = current.get();
            if (s != null) new android.os.Handler(s.getMainLooper()).post(Vietnamese::refresh);
        }, "VietType-dictionary").start();
    }
    public static boolean active() { return current.get() != null && enabled && eligible; }
    public static void showInput() {
        attachSuggestions();
        if (!active()) return;
        InputMethodService service = current.get();
        try {
            ClassLoader loader = service.getClass().getClassLoader();
            Class<?> manager = Class.forName("com.tencent.wetype.plugin.hld.model.n0", false, loader);
            Class<?> layout = Class.forName("com.tencent.wetype.plugin.hld.keyboard.s", false, loader);
            Object instance = manager.getField("a").get(null);
            int type = (Integer) manager.getMethod("o0").invoke(instance);
            if (type < 100) {
                Object english = layout.getField("EnglishQwerty").get(null);
                manager.getMethod("b3", layout, android.os.Bundle.class).invoke(instance, english, null);
            }
        } catch (ReflectiveOperationException e) {
            android.util.Log.e("VietType", "Cannot select QWERTY layout; select English QWERTY manually", e);
        }
        refresh();
    }
    private static InputConnection connection() {
        InputMethodService s = current.get();
        return s == null ? null : s.getCurrentInputConnection();
    }
    private static void clear() { raw.setLength(0); rendered = ""; deleting = false; }
    public static void finish() {
        InputConnection ic = connection();
        if (ic != null && raw.length() > 0) ic.finishComposingText();
        clear(); refresh();
    }
    public static void stop() { cancelSuggestionGesture(); finish(); current.clear(); expected = -1; }
    public static void selection(int oldStart, int oldEnd, int start, int end, int composingStart, int composingEnd) {
        if (raw.length() == 0) { expected = end; return; }
        if (start != end || (end != expected && end != composingEnd)) { finish(); expected = end; }
    }
    private static void verify(InputConnection ic) {
        if (raw.length() == 0) return;
        CharSequence before = ic.getTextBeforeCursor(rendered.length(), 0);
        if (before == null || !rendered.contentEquals(before)) { ic.finishComposingText(); clear(); }
    }
    public static boolean press(Object key) {
        if (!active()) return false;
        try {
            // The source APK's tj.h has public String a; keep linkage independent of obfuscated imports.
            Field field = key.getClass().getField("a");
            Object text = field.get(key);
            return text instanceof String && type((String) text);
        } catch (ReflectiveOperationException e) {
            android.util.Log.e("VietType", "Unsupported WeType key parameter", e);
            return false;
        }
    }
    public static boolean type(String text) {
        InputConnection ic = connection();
        if (!active() || ic == null || text == null || text.isEmpty()) return false;
        verify(ic);
        ic.beginBatchEdit();
        try {
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')) {
                    int previous = rendered.length();
                    if (raw.length() >= 64) finish();
                    raw.append(c);
                    rendered = Telex.render(raw.toString());
                    if (!ic.setComposingText(rendered, 1)) { clear(); return false; }
                    if (expected >= 0) expected += rendered.length() - previous;
                } else {
                    finish();
                    String value = String.valueOf(c);
                    if (Character.isHighSurrogate(c) && i + 1 < text.length()) value += text.charAt(++i);
                    ic.commitText(value, 1);
                    if (expected >= 0) expected += value.length();
                }
            }
        } finally { ic.endBatchEdit(); }
        refresh(); return true;
    }
    private static void backspace() {
        InputConnection ic = connection();
        if (ic == null) return;
        verify(ic);
        if (raw.length() > 0) {
            int previous = rendered.length();
            raw.setLength(raw.length() - 1);
            rendered = Telex.render(raw.toString());
            ic.setComposingText(rendered, 1);
            if (raw.length() == 0) ic.finishComposingText();
            if (expected >= 0) expected += rendered.length() - previous;
        } else {
            CharSequence selected = ic.getSelectedText(0);
            if (selected != null && selected.length() > 0) ic.commitText("", 1);
            else ic.deleteSurroundingTextInCodePoints(1, 0);
            expected = -1;
        }
        refresh();
    }
    public static boolean function(int code, Object payload) {
        if (!active() || connection() == null) return false;
        if (code == 1) {
            String phase = "";
            try { phase = String.valueOf(payload.getClass().getMethod("c").invoke(payload)); }
            catch (Exception ignored) { /* A single delete without phase metadata still works. */ }
            if ("Last".equals(phase)) { if (!deleting) backspace(); deleting = false; }
            else { backspace(); deleting = true; }
            return true;
        }
        deleting = false;
        if (code == 6) return type(" ");
        if (code == 2) {
            finish();
            InputMethodService s = current.get();
            EditorInfo info = s.getCurrentInputEditorInfo();
            int action = info == null ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
            if (info != null && (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
                && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED)
                connection().performEditorAction(action);
            else connection().commitText("\n", 1);
            return true;
        }
        if (code != 9) finish(); // Shift is handled by WeType so key labels/case keep working.
        return false;
    }
    private static int dp(Context c, int n) { return Math.round(c.getResources().getDisplayMetrics().density * n); }
    public static View wrap(InputMethodService service, View original) {
        if (original == null) return null;
        current = new WeakReference<>(service);
        Translator.init(service);
        inputRoot = new WeakReference<>(original);
        attachSuggestions();
        original.post(Vietnamese::attachSuggestions);
        loadDictionary(service.getApplicationContext());
        // Keep WeType's root identity and layout parameters: its inset calculations depend on them.
        return original;
    }
    private static ViewGroup findCandidateHost(View view) {
        if (view instanceof ViewGroup && view.getClass().getName().equals("com.tencent.wetype.plugin.hld.candidate.ImeCandidateView")) return (ViewGroup) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ViewGroup found = findCandidateHost(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }
    private static void attachSuggestions() {
        InputMethodService service = current.get();
        View root = inputRoot.get();
        if (service == null || root == null) return;
        ViewGroup host = findCandidateHost(root);
        if (host != null) attachSuggestionHost(service, host);
    }
    public static void attachSuggestionHost(InputMethodService service, ViewGroup host) {
        LinearLayout existing = bar.get();
        if (existing != null && existing.getParent() == host) { existing.bringToFront(); return; }
        LinearLayout row = new LinearLayout(service);
        row.setTag("buwin-suggestions");
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(service, 6), 0, dp(service, 6), 0);
        // Overlay in the existing candidate strip. Never add height to the IME root.
        if (host instanceof RelativeLayout) host.addView(row, new RelativeLayout.LayoutParams(-1, -1));
        else if (host instanceof FrameLayout) host.addView(row, new FrameLayout.LayoutParams(-1, -1));
        else host.addView(row, new ViewGroup.LayoutParams(-1, -1));
        row.bringToFront(); row.setElevation(dp(service, 2));
        bar = new WeakReference<>(row);
        refresh();
    }
    private static LinearLayout ownedSuggestions(ViewGroup host) {
        LinearLayout row = bar.get();
        return current.get() != null && row != null && row.getParent() == host ? row : null;
    }
    public static boolean drawSuggestions(ViewGroup host, Canvas canvas) {
        LinearLayout row = ownedSuggestions(host);
        if (row == null) return false;
        int saved = canvas.save();
        try {
            canvas.translate(row.getLeft(), row.getTop());
            row.draw(canvas);
        } finally { canvas.restoreToCount(saved); }
        // The host background has already been drawn by View.draw. Do not dispatch
        // any original candidate/association/toolbar children beneath this strip.
        return true;
    }
    public static boolean routeSuggestionsTouch(ViewGroup host, MotionEvent event) {
        LinearLayout row = ownedSuggestions(host);
        if (row == null) return false;
        float x = event.getX() - row.getLeft(), y = event.getY() - row.getTop();
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            cancelSuggestionGesture();
            for (int i = 0; i < row.getChildCount(); i++) {
                View child = row.getChildAt(i);
                if (child.isClickable() && hitSuggestion(child, x, y)) {
                    pressedSuggestion = new WeakReference<>(child); child.setPressed(true);
                    if (child.isLongClickable()) {
                        suggestionHandler = new android.os.Handler(android.os.Looper.getMainLooper());
                        suggestionLongPress = () -> {
                            if (pressedSuggestion.get() == child) suggestionLongPressed = child.performLongClick();
                        };
                        suggestionHandler.postDelayed(suggestionLongPress, ViewConfiguration.getLongPressTimeout());
                    }
                    break;
                }
            }
        } else if (action == MotionEvent.ACTION_UP) {
            View child = pressedSuggestion.get();
            boolean click = child != null && !suggestionLongPressed && hitSuggestion(child, x, y);
            cancelSuggestionGesture();
            if (click) child.performClick();
        } else if (action == MotionEvent.ACTION_CANCEL || action == MotionEvent.ACTION_POINTER_DOWN
            || (action == MotionEvent.ACTION_MOVE && pressedSuggestion.get() != null && !hitSuggestion(pressedSuggestion.get(), x, y))) {
            cancelSuggestionGesture();
        }
        // Consume the strip as a whole so the old Chinese candidates cannot receive taps.
        return true;
    }
    private static boolean hitSuggestion(View child, float x, float y) {
        return child.getVisibility() == View.VISIBLE && x >= child.getLeft() && x < child.getRight()
            && y >= child.getTop() && y < child.getBottom();
    }
    private static void cancelSuggestionGesture() {
        View child = pressedSuggestion.get(); if (child != null) child.setPressed(false);
        pressedSuggestion.clear();
        if (suggestionHandler != null && suggestionLongPress != null) suggestionHandler.removeCallbacks(suggestionLongPress);
        suggestionHandler = null; suggestionLongPress = null; suggestionLongPressed = false;
    }
    public static int enterIcon(View keyboard) {
        InputMethodService s = current.get();
        EditorInfo info = s == null ? null : s.getCurrentInputEditorInfo();
        int action = info == null || (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
            ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        String name = action == EditorInfo.IME_ACTION_SEARCH ? "abc_ic_search_api_material"
            : action == EditorInfo.IME_ACTION_DONE ? "icon_setting_check_mark"
            : action == EditorInfo.IME_ACTION_NEXT || action == EditorInfo.IME_ACTION_GO ? "abc_ic_go_search_api_material"
            : action == EditorInfo.IME_ACTION_SEND ? "icon_ai_send" : "icon_keys_return";
        int id = keyboard.getResources().getIdentifier(name, "drawable", keyboard.getContext().getPackageName());
        if (id == 0) id = keyboard.getResources().getIdentifier("icon_keys_return", "drawable", keyboard.getContext().getPackageName());
        return id;
    }
    public static boolean hideLanguageSwitch(Object key) {
        try {
            String id = (String) key.getClass().getMethod("getId").invoke(key);
            if ("space".equals(id)) {
                key.getClass().getMethod("setToLeftOf", String.class).invoke(key, "enter");
                return true;
            }
            if ("enSwitch".equals(id) || "chSwitch".equals(id)) {
                key.getClass().getMethod("setVisible", Boolean.class).invoke(key, Boolean.FALSE);
                key.getClass().getMethod("setWidth", Float.class).invoke(key, Float.valueOf(0));
                return true;
            }
        } catch (ReflectiveOperationException e) { android.util.Log.e("BuWin", "Cannot update native switch layout", e); }
        return false;
    }
    private static TextView label(Context context, String text, boolean bold) {
        TextView v = new TextView(context);
        v.setText(text); v.setTextSize(bold ? 14 : 16); v.setGravity(Gravity.CENTER);
        v.setPadding(dp(context, 8), 0, dp(context, 8), 0);
        v.setSingleLine(true); v.setEllipsize(android.text.TextUtils.TruncateAt.END);
        boolean dark = (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        v.setTextColor(dark ? Color.WHITE : Color.rgb(32, 38, 48));
        if (bold) v.setTypeface(null, android.graphics.Typeface.BOLD);
        return v;
    }
    private static void refresh() {
        LinearLayout row = bar.get();
        InputMethodService service = current.get();
        if (row == null || service == null) return;
        if (android.os.Looper.myLooper() != service.getMainLooper()) {
            new android.os.Handler(service.getMainLooper()).post(Vietnamese::refresh); return;
        }
        cancelSuggestionGesture();
        row.removeAllViews();
        boolean dark = (service.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(dark ? 0x50202A39 : 0x60FFFFFF); bg.setCornerRadius(dp(service, 16));
        row.setBackground(bg);
        // Cover only the existing strip; transparent backgrounds must not reveal original text below.
        if (row.getParent() instanceof ViewGroup) {
            ViewGroup host = (ViewGroup) row.getParent();
            for (int i = 0; i < host.getChildCount(); i++) {
                View child = host.getChildAt(i);
                if (child != row && child.getVisibility() == View.VISIBLE) child.setVisibility(View.INVISIBLE);
            }
            row.bringToFront();
        }
        TextView toggle = label(service, enabled ? "VI · Telex" : "EN", true);
        toggle.setContentDescription("Chuyển tiếng Việt / tiếng Anh");
        toggle.setOnClickListener(v -> {
            finish(); enabled = !enabled;
            service.getSharedPreferences("viettype", 0).edit().putBoolean("enabled", enabled).apply(); refresh();
        });
        toggle.setOnLongClickListener(v -> { showHelp(service); return true; });
        row.addView(toggle, new LinearLayout.LayoutParams(dp(service, 94), -1));
        if (!active() || rendered.isEmpty()) {
            TextView hint = label(service, !eligible ? "Nhập trực tiếp" : enabled ? "Tiếng Việt · Giữ VI để xem hướng dẫn" : "Tiếng Anh", false);
            hint.setTextSize(12); row.addView(hint, new LinearLayout.LayoutParams(0, -1, 1)); return;
        }
        List<String> words = new ArrayList<>(); words.add(rendered);
        if (lexicon != null) words.addAll(lexicon.suggest(rendered, 3));
        for (final String word : words) {
            TextView item = label(service, word, word.equals(rendered));
            item.setContentDescription("Chọn từ " + word);
            item.setOnClickListener(v -> choose(word));
            row.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
        }
    }
    private static void choose(String word) {
        InputConnection ic = connection();
        if (!active() || ic == null || raw.length() == 0) return;
        verify(ic);
        if (raw.length() == 0) return;
        ic.commitText(word + " ", 1); ic.finishComposingText(); clear(); expected = -1; refresh();
    }
    private static void showHelp(InputMethodService s) {
        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(s)
            .setTitle("BuWin Keyboard")
            .setMessage("Telex: aa → â, aw → ă, ee → ê, oo → ô, ow → ơ, uw hoặc w → ư, dd → đ.\n\nDấu: s sắc · f huyền · r hỏi · x ngã · j nặng. Gõ lại phím dấu để bỏ dấu; z để xóa dấu tiếng Việt.\n\nChạm VI/EN để đổi chế độ. Chạm gợi ý để chọn từ. Từ điển chạy cục bộ; không lưu nội dung gõ.\n\nÔ mật khẩu, email, URL và số dùng chế độ nhập gốc.\n\nBản vá BuWin Keyboard 0.1.2 — thử nghiệm.")
            .setPositiveButton("Đã hiểu", null).create();
        Window w = dialog.getWindow();
        if (w != null && s.getWindow() != null) {
            w.setType(WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG);
            w.getAttributes().token = s.getWindow().getWindow().getAttributes().token;
        }
        try { dialog.show(); } catch (WindowManager.BadTokenException e) { Toast.makeText(s, "Telex: aa â · aw ă · dd đ · s f r x j để đặt dấu", Toast.LENGTH_LONG).show(); }
    }
}
