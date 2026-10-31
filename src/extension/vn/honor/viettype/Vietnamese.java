package vn.honor.viettype;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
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
    public static void stop() { finish(); current.clear(); expected = -1; }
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
        if (original == null || "viettype-root".equals(original.getTag())) return original;
        current = new WeakReference<>(service);
        Translator.init(service);
        LinearLayout root = new LinearLayout(service);
        root.setTag("viettype-root"); root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = new LinearLayout(service);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(service, 6), 0, dp(service, 6), 0);
        root.addView(row, new LinearLayout.LayoutParams(-1, dp(service, 42)));
        if (original.getParent() instanceof ViewGroup) ((ViewGroup) original.getParent()).removeView(original);
        root.addView(original, new LinearLayout.LayoutParams(-1, -2));
        bar = new WeakReference<>(row);
        loadDictionary(service.getApplicationContext());
        refresh(); return root;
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
        row.removeAllViews();
        boolean dark = (service.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(dark ? 0x50202A39 : 0x60FFFFFF); bg.setCornerRadius(dp(service, 16));
        row.setBackground(bg);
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
            .setTitle("Bàn phím tiếng Việt")
            .setMessage("Telex: aa → â, aw → ă, ee → ê, oo → ô, ow → ơ, uw hoặc w → ư, dd → đ.\n\nDấu: s sắc · f huyền · r hỏi · x ngã · j nặng. Gõ lại phím dấu để bỏ dấu; z để xóa dấu tiếng Việt.\n\nChạm VI/EN để đổi chế độ. Chạm gợi ý để chọn từ. Từ điển chạy cục bộ; không lưu nội dung gõ.\n\nÔ mật khẩu, email, URL và số dùng chế độ nhập gốc.\n\nBản vá VietType 0.1.0 — thử nghiệm.")
            .setPositiveButton("Đã hiểu", null).create();
        Window w = dialog.getWindow();
        if (w != null && s.getWindow() != null) {
            w.setType(WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG);
            w.getAttributes().token = s.getWindow().getWindow().getAttributes().token;
        }
        try { dialog.show(); } catch (WindowManager.BadTokenException e) { Toast.makeText(s, "Telex: aa â · aw ă · dd đ · s f r x j để đặt dấu", Toast.LENGTH_LONG).show(); }
    }
}
