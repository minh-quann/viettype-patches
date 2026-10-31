package vn.honor.viettype.tests;

import android.app.*;
import android.content.*;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.LinearLayout;
import vn.honor.viettype.*;

/** Device-side tests use real Android composing spans, without changing the user's IME. */
public final class RuntimeTests extends Instrumentation {
    private int assertions;
    public static final class FakeService extends InputMethodService {
        final Editable text = new SpannableStringBuilder();
        final EditorInfo info = new EditorInfo();
        final BaseInputConnection editor;
        public FakeService(Context context) {
            attachBaseContext(context);
            Selection.setSelection(text, 0);
            info.inputType = InputType.TYPE_CLASS_TEXT;
            info.initialSelStart = info.initialSelEnd = 0;
            editor = new BaseInputConnection(new View(context), true) {
                @Override public Editable getEditable() { return text; }
            };
        }
        @Override public InputConnection getCurrentInputConnection() { return editor; }
        @Override public EditorInfo getCurrentInputEditorInfo() { return info; }
    }
    public static final class Key {
        public String a;
        Key(String value) { a = value; }
    }
    public static final class Delete {
        final String phase;
        Delete(String phase) { this.phase = phase; }
        public String c() { return phase; }
    }
    private void equal(String actual, String wanted) {
        assertions++;
        if (!wanted.equals(actual)) throw new AssertionError("Expected [" + wanted + "] got [" + actual + "]");
        checkpoint("passed equal " + assertions);
    }
    private void check(boolean value, String label) {
        assertions++; if (!value) throw new AssertionError(label);
        checkpoint("passed " + label);
    }
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle();
        Thread diagnostic = new Thread(() -> {
            try { Thread.sleep(8000); } catch (InterruptedException ignored) { return; }
            StringBuilder trace = new StringBuilder("Test timeout diagnostics:\n");
            for (java.util.Map.Entry<Thread, StackTraceElement[]> entry : Thread.getAllStackTraces().entrySet()) {
                if (!entry.getKey().getName().equals("main") && !entry.getKey().getName().startsWith("Instr:")) continue;
                trace.append(entry.getKey().getName()).append('\n');
                for (StackTraceElement frame : entry.getValue()) trace.append("  ").append(frame).append('\n');
            }
            progress(trace.toString());
        }, "VietType-test-diagnostics");
        diagnostic.start();
        try {
            progress("Loading test dictionary synchronously");
            java.lang.reflect.Field dictionary = Vietnamese.class.getDeclaredField("lexicon");
            dictionary.setAccessible(true);
            dictionary.set(null, new Lexicon(getTargetContext().getAssets().open("viettype/vi-prefix.tsv")));
            progress("Test dictionary ready");
            progress("Testing input controller");
            onUi(() -> runTests());
            onUi(() -> runSuggestionTests());
            progress("Input and suggestions passed; verifying patched DEX");
            verifyPatchedDex();
            progress("Patched DEX passed; verifying installed Morphe Manager API");
            verifyManagerCompatibility();
            verifyAsyncDictionary();
            result.putString("stream", "\nPASS " + assertions + " Android runtime assertions\n");
            diagnostic.interrupt();
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            android.util.Log.e("VietTypeTests", "Failed", error);
            result.putString("stream", "\nFAIL: " + error + "\n");
            diagnostic.interrupt();
            finish(Activity.RESULT_CANCELED, result);
        }
    }
    private void progress(String text) {
        checkpoint(text);
        Bundle status = new Bundle(); status.putString("stream", text + "\n"); sendStatus(0, status);
    }
    private void checkpoint(String text) {
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(new java.io.File(getTargetContext().getFilesDir(), "stage.txt"), true)) {
            out.write((text + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception ignored) {}
    }
    private void onUi(Runnable action) {
        java.util.concurrent.atomic.AtomicReference<Throwable> error = new java.util.concurrent.atomic.AtomicReference<>();
        runOnMainSync(() -> { try { action.run(); } catch (Throwable failure) { error.set(failure); } });
        if (error.get() != null) throw new AssertionError("UI test failed", error.get());
    }
    private void runTests() {
        Context context = getTargetContext();
        checkpoint("main thread entered");
        context.getSharedPreferences("viettype", 0).edit().putBoolean("enabled", true).commit();
        FakeService s = new FakeService(context);
        checkpoint("fake service created");
        Vietnamese.start(s, s.info);
        checkpoint("start completed");
        check(Vietnamese.active(), "Vietnamese active in text field");
        check(Vietnamese.press(new Key("tieengs")), "Existing WeType key reflection linkage");
        equal(s.text.toString(), "tiếng");
        check(BaseInputConnection.getComposingSpanStart(s.text) == 0, "Uses a real composing span");
        Vietnamese.function(1, new Delete("First"));
        equal(s.text.toString(), "tiêng");
        Vietnamese.function(1, new Delete("Last"));
        equal(s.text.toString(), "tiêng");
        Vietnamese.type("s");
        Vietnamese.function(6, null);
        equal(s.text.toString(), "tiếng ");
        check(BaseInputConnection.getComposingSpanStart(s.text) == -1, "Space ends composing span");
        Vietnamese.type("Vieetj");
        equal(s.text.toString(), "tiếng Việt");
        Vietnamese.finish();
        equal(s.text.toString(), "tiếng Việt");
        Vietnamese.function(1, new Delete("Last"));
        equal(s.text.toString(), "tiếng Việ");
        Vietnamese.type("😀");
        equal(s.text.toString(), "tiếng Việ😀");
        Vietnamese.function(1, new Delete("Last"));
        equal(s.text.toString(), "tiếng Việ");
        // Move cursor into existing text: no replacement of a previous word.
        Selection.setSelection(s.text, 0);
        Vietnamese.selection(9, 9, 0, 0, -1, -1);
        Vietnamese.type("ddawng");
        equal(s.text.toString(), "đăngtiếng Việ");
        Vietnamese.finish();
        Selection.setSelection(s.text, 0, 4);
        Vietnamese.function(1, new Delete("Last"));
        equal(s.text.toString(), "tiếng Việ");
        // Switching editors never carries raw Telex keys across apps.
        FakeService next = new FakeService(context);
        Vietnamese.start(next, next.info);
        Vietnamese.type("as");
        equal(next.text.toString(), "á");
        equal(s.text.toString(), "tiếng Việ");
        Vietnamese.stop();
        check(!Vietnamese.active(), "Session is released on finishInput");
        next.info.inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
        Vietnamese.start(next, next.info);
        check(!Vietnamese.active(), "Passwords use the original keyboard path");
        next.info.inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
        Vietnamese.start(next, next.info);
        check(!Vietnamese.active(), "Email uses the original keyboard path");
        next.info.inputType = InputType.TYPE_CLASS_NUMBER;
        Vietnamese.start(next, next.info);
        check(!Vietnamese.active(), "Numeric fields use the original keyboard path");
        next.info.inputType = InputType.TYPE_CLASS_TEXT;
        Vietnamese.start(next, next.info);
        View original = new LinearLayout(context);
        View wrapped = Vietnamese.wrap(next, original);
        check(wrapped instanceof LinearLayout && ((LinearLayout) wrapped).getChildCount() == 2, "Original keyboard preserved below suggestion row");
        equal(Translator.translate("键盘高度调节"), "Điều chỉnh chiều cao bàn phím");
        equal(Translator.translate("Unknown untouched text"), "Unknown untouched text");
        equal(Translator.translate(null) == null ? "null" : "bad", "null");
        Vietnamese.stop();
    }
    private void runSuggestionTests() {
        FakeService s = new FakeService(getTargetContext());
        Vietnamese.start(s, s.info);
        LinearLayout wrapped = (LinearLayout) Vietnamese.wrap(s, new LinearLayout(getTargetContext()));
        LinearLayout row = (LinearLayout) wrapped.getChildAt(0);
        Vietnamese.type("tie");
        check(row.getChildCount() >= 3, "Vietnamese dictionary suggestions appear");
        String chosen = ((android.widget.TextView) row.getChildAt(2)).getText().toString();
        check(row.getChildAt(2).performClick(), "Can select Vietnamese suggestion");
        equal(s.text.toString(), chosen + " ");
        check(BaseInputConnection.getComposingSpanStart(s.text) == -1, "Selecting a suggestion ends composing");
        row.getChildAt(0).performClick();
        check(!Vietnamese.active(), "VI/EN toggle changes mode");
        check(!Vietnamese.press(new Key("as")), "EN mode returns keys to WeType");
        row.getChildAt(0).performClick();
        check(Vietnamese.active(), "Can return to Telex");
        Vietnamese.type("vieetj");
        equal(s.text.toString(), chosen + " việt");
        Vietnamese.stop();
    }
    private void verifyPatchedDex() throws Exception {
        java.io.File target = new java.io.File(getTargetContext().getCodeCacheDir(), "patched-dex.jar");
        // Test artifact only: replace an earlier read-only test file if present.
        if (target.exists() && !target.delete()) throw new java.io.IOException("Cannot replace old test DEX");
        try (java.io.InputStream in = getTargetContext().getAssets().open("patched-dex.jar");
             java.io.OutputStream out = new java.io.FileOutputStream(target)) {
            byte[] bytes = new byte[8192]; int n; while ((n = in.read(bytes)) >= 0) out.write(bytes, 0, n);
        }
        if (!target.setReadOnly()) throw new java.io.IOException("Cannot mark test DEX read-only");
        ClassLoader boot = ClassLoader.getSystemClassLoader().getParent();
        dalvik.system.DexClassLoader loader = new dalvik.system.DexClassLoader(target.getPath(), getTargetContext().getCodeCacheDir().getPath(), null, boot);
        String[] names = {"vn.honor.viettype.Vietnamese", "vn.honor.viettype.Telex", "vn.honor.viettype.Translator",
            "com.tencent.wetype.plugin.hld.WxHldService", "com.tencent.wetype.plugin.hld.key.d",
            "com.facebook.react.views.text.ReactRawTextShadowNode", "com.tencent.tinker.loader.app.TinkerApplication"};
        for (String name : names) {
            Class<?> cls = Class.forName(name, false, loader);
            check(cls.getDeclaredMethods().length > 0, "ART resolves patched class " + name);
        }
        Class<?> telex = Class.forName("vn.honor.viettype.Telex", true, loader);
        equal((String) telex.getMethod("render", String.class).invoke(null, "tieengs"), "tiếng");
    }
    private void verifyManagerCompatibility() throws Exception {
        android.content.pm.ApplicationInfo info = getTargetContext().getPackageManager().getApplicationInfo("app.morphe.manager", 0);
        String paths = info.sourceDir;
        if (info.splitSourceDirs != null) for (String split : info.splitSourceDirs) paths += java.io.File.pathSeparator + split;
        ClassLoader boot = ClassLoader.getSystemClassLoader().getParent();
        dalvik.system.DexClassLoader manager = new dalvik.system.DexClassLoader(paths, getTargetContext().getCodeCacheDir().getPath(), null, boot);
        java.io.File mpp = new java.io.File(getTargetContext().getCodeCacheDir(), "viettype.mpp");
        if (mpp.exists() && !mpp.delete()) throw new java.io.IOException("Cannot replace old test MPP");
        try (java.io.InputStream in = getTargetContext().getAssets().open("viettype.mpp");
             java.io.OutputStream out = new java.io.FileOutputStream(mpp)) {
            byte[] bytes = new byte[8192]; int n; while ((n = in.read(bytes)) >= 0) out.write(bytes, 0, n);
        }
        if (!mpp.setReadOnly()) throw new java.io.IOException("Cannot mark test MPP read-only");
        dalvik.system.DexClassLoader loader = new dalvik.system.DexClassLoader(mpp.getPath(), getTargetContext().getCodeCacheDir().getPath(), null, manager);
        Class<?> patch = Class.forName("vn.honor.patches.VietTypePatches", true, loader);
        equal(patch.getField("vietnameseResources").get(null).getClass().getSimpleName(), "ResourcePatch");
        equal(patch.getField("vietnameseInput").get(null).getClass().getSimpleName(), "BytecodePatch");
    }
    private void verifyAsyncDictionary() throws Exception {
        java.lang.reflect.Field dictionary = Vietnamese.class.getDeclaredField("lexicon");
        dictionary.setAccessible(true); dictionary.set(null, null);
        onUi(() -> {
            FakeService s = new FakeService(getTargetContext());
            Vietnamese.start(s, s.info);
            Vietnamese.wrap(s, new LinearLayout(getTargetContext()));
        });
        for (int i = 0; i < 200 && dictionary.get(null) == null; i++) Thread.sleep(25);
        check(dictionary.get(null) != null, "Production asynchronous dictionary loader completes");
        onUi(() -> Vietnamese.stop());
    }
}
