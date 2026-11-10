package vn.honor.viettype;

import android.content.Context;
import android.content.res.Configuration;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Vietnamese input extension using native WeType candidate strip and toolbar.
 */
public final class Vietnamese {
    private static WeakReference<InputMethodService> current = new WeakReference<>(null);
    private static WeakReference<View> nativeCandidateView = new WeakReference<>(null);
    private static final StringBuilder raw = new StringBuilder();
    private static String rendered = "";
    private static boolean enabled = true, eligible = true, deleting, loading;
    private static volatile Lexicon lexicon;
    private static int expected = -1;
    private static boolean hideUnderline, committedWord, rawEditor;
    private static String spacedRaw = "", spacedWord = "", spacedPrevWord = "";
    private static int spacedEnd = -1;
    private static UserWords personal;
    private static boolean learnAllowed, publishing, closing, hostRefreshPosted;
    private static String previousWord="";
    private static View displayedView;
    private static List<String> displayedWords=new ArrayList<>();

    static {
        Compat16k.init();
    }
    static InputMethodService inputService(){return current.get();}
    private static void remember(String word) {
        String clean = UserWords.clean(word);
        if (learnAllowed && personal != null) personal.learn(previousWord, word);
        if (!clean.isEmpty()) previousWord = clean;
    }
    private static String extractLastWord(CharSequence text) {
        if (text == null || text.length() == 0) return "";
        int end = text.length();
        while (end > 0 && Character.isWhitespace(text.charAt(end - 1))) end--;
        int start = end;
        while (start > 0 && Character.isLetter(text.charAt(start - 1))) start--;
        return start < end ? UserWords.clean(text.subSequence(start, end).toString()) : "";
    }
    public static boolean onHostCandidates(Object view){if(publishing)return false;if(view instanceof View){nativeCandidateView=new WeakReference<>((View)view);CandidateToolbar.clearHostPreedit((View)view);}if(current.get()==null||!active())return true;if(!hostRefreshPosted){hostRefreshPosted=true;InputMethodService service=current.get();if(service!=null)new android.os.Handler(service.getMainLooper()).post(()->{hostRefreshPosted=false;refresh();});}return true;}
    public static boolean onHostCandidateClear(){return active()&&!publishing&&!closing;}


    // Reflection cache for native WeType candidate bar
    private static Class<?> candidateClass;
    private static Method candidateMethodX;
    private static Method candidateMethodY0;
    private static Constructor<?> candidateItemCtor;
    private static Field candidateItemTextField;
    private static Field candidateItemIdField;
    private static Field candidateItemIdLenField;
    private static boolean reflectionInitDone;

    private Vietnamese() {}

    private static synchronized void initReflection(ClassLoader loader) {
        if (reflectionInitDone) return;
        try {
            candidateClass = Class.forName("com.tencent.wetype.plugin.hld.candidate.ImeCandidateView", false, loader);
            candidateMethodX = candidateClass.getMethod("x", ArrayList.class, int.class, boolean.class, boolean.class);
            candidateMethodY0 = candidateClass.getMethod("y0");

            Class<?> itemClass = Class.forName("com.tencent.wetype.plugin.hld.candidate.b", false, loader);
            candidateItemCtor = itemClass.getConstructor(int.class, CharSequence.class);
            candidateItemTextField = itemClass.getField("text");
            try {
                candidateItemIdField = itemClass.getField("id");
            } catch (NoSuchFieldException e) {
                try {
                    candidateItemIdField = itemClass.getField("f26112id");
                } catch (Throwable ignored) {}
            }
            try {
                candidateItemIdLenField = itemClass.getField("id_len");
            } catch (Throwable ignored) {}
            reflectionInitDone = true;
        } catch (Throwable t) {
            android.util.Log.e("VietType", "Failed to initialize native candidate reflection", t);
        }
    }

    private static boolean clipboardSettingsInitDone;

    private static void initClipboardSettings(Context context) {
        if (clipboardSettingsInitDone) return;
        try {
            ClassLoader cl = context.getClassLoader();
            Class<?> a3Class = Class.forName("com.tencent.wetype.plugin.hld.utils.a3", false, cl);
            Object a3Instance = a3Class.getField("a").get(null);
            if(!context.getSharedPreferences("buwin_input_options",0).getBoolean("clipboard_choice_set",false))a3Class.getMethod("W3", boolean.class).invoke(a3Instance, true);
            a3Class.getMethod("t3", String.class, boolean.class).invoke(a3Instance, "ime_voice_input_long_click_trigger", false);
            a3Class.getMethod("t3", String.class, boolean.class).invoke(a3Instance, "ime_clipboard_if_show_in_candidate", true);

            Class<?> r2Class = Class.forName("com.tencent.wetype.plugin.hld.utils.r2", false, cl);
            Object r2Instance = r2Class.getField("a").get(null);
            r2Class.getMethod("F1", String.class, boolean.class).invoke(r2Instance, "ime_enable_image_group", true);
            r2Class.getMethod("F1", String.class, boolean.class).invoke(r2Instance, "ime_enable_image_group_for_image_check", true);
            clipboardSettingsInitDone = true;
        } catch (Throwable t) {
            android.util.Log.w("VietType", "Cannot pre-enable clipboard flags via reflection", t);
        }
    }

    public static void start(InputMethodService service, EditorInfo info) {
        current = new WeakReference<>(service);
        ScreenLockDismiss.register(service);
        VietnameseVoice.attach(service);
        ClipboardExtras.attach(service);
        hideUnderline = NativeSettings.option(service, "hide_composing_underline", true);
        AutoCaps.init(service);
        android.content.SharedPreferences prefs=service.getSharedPreferences("viettype",0);
        if(prefs.getInt("input_model_version",0)<19)prefs.edit().putBoolean("enabled",true).putInt("input_model_version",19).apply();
        enabled=prefs.getBoolean("enabled",true);
        int type = info == null ? 0 : info.inputType;
        InputConnection ic = connection();
        boolean transientNullRestart = type == 0 && service != null && service.isInputViewShown() && raw.length() > 0 && !rawEditor;
        boolean continuingWord = transientNullRestart || (raw.length() > 0 && rendered.length() > 0 && ic != null && matchesEditor(ic, rendered));
        boolean continuingContext = !continuingWord && service != null && service.isInputViewShown()
            && !previousWord.isEmpty()
            && (type == 0 || (ic != null && previousWord.equalsIgnoreCase(extractLastWord(ic.getTextBeforeCursor(64, 0)))));
        if (!continuingWord) {
            clear();
            if (!continuingContext) {
                forgetSpacedWord();
                previousWord = "";
            }
        }
        if (!transientNullRestart) {
            int variation = type & InputType.TYPE_MASK_VARIATION;
            rawEditor = info != null && (type & InputType.TYPE_MASK_CLASS) == InputType.TYPE_NULL;
            eligible = rawEditor || ((type & InputType.TYPE_MASK_CLASS) == InputType.TYPE_CLASS_TEXT
                && variation != InputType.TYPE_TEXT_VARIATION_PASSWORD
                && variation != InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                && variation != InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD);
            learnAllowed=eligible&&!rawEditor&&(info==null||(info.imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)==0);
            if (!continuingWord || (info != null && info.initialSelEnd >= 0)) {
                expected = info == null ? -1 : info.initialSelEnd;
            }
        }
        if(personal==null)personal=new UserWords(new java.io.File(service.getFilesDir(),"buwin-user-words.json"));
        if (!continuingWord && !continuingContext) {
            displayedView=null;displayedWords=new ArrayList<>();
        }
        Translator.init(service);
        initReflection(service.getClassLoader());
        initClipboardSettings(service);
        loadDictionary(service.getApplicationContext());
        if (service.isInputViewShown()) {
            refresh();
        }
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

    public static void finishClipboard() { finish(); }
    public static void commitClipboard(String text) {
        InputConnection ic = connection();
        if (ic == null || text == null) return;
        finish(); ic.commitText(text, 1); expected = -1; refresh();
    }
    public static void commitVoice(InputConnection input, String text) {
        if (!active() || input == null || text == null || text.length() == 0) return;
        finish();
        input.commitText(text, 1);
        expected = -1;
        refresh();
    }

    public static boolean active() { return current.get() != null && eligible; }
    public static boolean telexActive() { return active() && enabled; }

    public static InputMethodService getCurrentService() { return current.get(); }

    public static void showInput() {
        showInput(current.get());
    }

    public static void showInput(InputMethodService service) {
        if (service != null) current = new WeakReference<>(service);
        else service = current.get();
        if (service == null) return;
        if (raw.length() == 0) {
            start(service, service.getCurrentInputEditorInfo());
        }
        ScreenshotStore.startObserving();
        GlassGpuBackdrop.wakeAll();
        initClipboardSettings(service);
        try {
            ClassLoader loader = service.getClass().getClassLoader();
            Class<?> manager = Class.forName("com.tencent.wetype.plugin.hld.model.n0", false, loader);
            Class<?> layout = Class.forName("com.tencent.wetype.plugin.hld.keyboard.s", false, loader);
            Object instance = manager.getField("a").get(null);
            int type = (Integer) manager.getMethod("o0").invoke(instance);
            if (type >= 0 && type < 100) {
                Object english = null;for(Object value:layout.getEnumConstants())if(((Enum<?>)value).name().equals("EnglishQwerty")){english=value;break;}if(english==null)throw new NoSuchFieldException("EnglishQwerty enum value");
                manager.getMethod("b3", layout, android.os.Bundle.class).invoke(instance, english, null);
            }
        } catch (ReflectiveOperationException e) {
            android.util.Log.e("VietType", "Cannot select QWERTY layout; select English QWERTY manually", e);
        }
        AutoCaps.update();AutoCaps.schedule();
        refresh();
    }

    private static InputConnection connection() {
        InputMethodService s = current.get();
        InputConnection phrase = NativePanels.phraseConnection();
        if (phrase != null) return phrase;
        InputConnection inline = WorldTranslation.connection();
        return inline != null ? inline : s == null ? null : s.getCurrentInputConnection();
    }

    static boolean hasTypingWord() { return raw.length() != 0; }

    private static void clear() { raw.setLength(0); rendered = ""; deleting = false; committedWord = false; }

    public static void finish() {
        InputConnection ic = connection();
        if (ic != null && raw.length() > 0 && !committedWord) ic.finishComposingText();
        forgetSpacedWord();
        clear();
    }

    public static void finishInput() {
        InputMethodService service = current.get();
        if (service != null && service.isInputViewShown()) {
            // Keep active composing state across in-place restartInput() calls while keyboard is visible.
            return;
        }
        suggestionHandler.removeCallbacks(refreshAfterTyping);
        finish();
        closeNativeCandidates();
        previousWord = "";
        expected = -1;
    }

    public static void stop() { suggestionHandler.removeCallbacks(refreshAfterTyping); VietnameseVoice.cancel();SpaceCursor.cancel();ScreenshotStore.stopObserving();AutoCaps.cancel();GlassGpuBackdrop.stopAll();
        finish();
        closeNativeCandidates();previousWord="";
        expected = -1;
    }

    public static void selection(int oldStart, int oldEnd, int start, int end, int composingStart, int composingEnd) {
        AutoCaps.schedule();
        if (start < 0 || end < 0) return;
        if (raw.length() == 0) {
            expected = end;
            if (start == 0 && end == 0 && !rawEditor) {
                previousWord = "";
                refresh();
            } else if (start != end) {
                previousWord = "";
                refresh();
            }
            return;
        }
        if (start == expected && end > start && committedWord) {
            // Preserve active Telex state when browser omnibox appends inline autocomplete selection.
            return;
        }
        if (start == end && committedWord && expected >= 0 && end != expected && oldEnd != expected) {
            // The editor can report an older commit after a newer key has already been sent.
            return;
        }
        if (start != end || (end != expected && end != composingEnd)) { finish(); previousWord="";expected = end; refresh(); }
    }

    private static boolean matchesEditor(InputConnection ic, String word) {
        CharSequence before = ic.getTextBeforeCursor(word.length(), 0);
        return before == null ? rawEditor : word.contentEquals(before);
    }

    private static void verify(InputConnection ic) {
        if (raw.length() == 0) return;
        if (!matchesEditor(ic, rendered)) {
            if (!committedWord) ic.finishComposingText();
            clear();
        }
    }

    private static void forgetSpacedWord() {
        spacedRaw = spacedWord = spacedPrevWord = "";
        spacedEnd = -1;
    }

    private static boolean writeWord(InputConnection ic, String previous) {
        if (!committedWord) return ic.setComposingText(rendered, 1);
        if (rendered.startsWith(previous)) {
            String suffix = rendered.substring(previous.length());
            return suffix.isEmpty() || commitText(ic, suffix);
        }
        if (!ic.deleteSurroundingText(previous.length(), 0)) {
            if (!rawEditor) return false;
            for (int i = 0; i < previous.length(); i++)
                if (!sendDelete(ic)) return false;
        }
        return rendered.isEmpty() || commitText(ic, rendered);
    }

    private static boolean commitText(InputConnection ic, String text) {
        if (ic.commitText(text, 1)) return true;
        if (!rawEditor) return false;
        android.view.KeyEvent[] keys = android.view.KeyCharacterMap
            .load(android.view.KeyCharacterMap.VIRTUAL_KEYBOARD).getEvents(text.toCharArray());
        if (keys == null) return ic.sendKeyEvent(new android.view.KeyEvent(android.os.SystemClock.uptimeMillis(), text,
            android.view.KeyCharacterMap.VIRTUAL_KEYBOARD, 0));
        boolean handled = true;
        for (android.view.KeyEvent key : keys) handled &= ic.sendKeyEvent(key);
        return handled;
    }

    private static void deleteKey(InputConnection ic) {
        if (!ic.deleteSurroundingTextInCodePoints(1, 0) && rawEditor) sendDelete(ic);
    }

    private static boolean sendDelete(InputConnection ic) {
        long now = android.os.SystemClock.uptimeMillis();
        boolean down = ic.sendKeyEvent(new android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_DOWN,
            android.view.KeyEvent.KEYCODE_DEL, 0));
        boolean up = ic.sendKeyEvent(new android.view.KeyEvent(now, now, android.view.KeyEvent.ACTION_UP,
            android.view.KeyEvent.KEYCODE_DEL, 0));
        return down && up;
    }

    public static boolean press(Object key) {
        if (!active()) return false;
        try {
            Field field = key.getClass().getField("a");
            Object text = field.get(key);
            return text instanceof String && type((String) text);
        } catch (ReflectiveOperationException e) {
            android.util.Log.e("VietType", "Unsupported WeType key parameter", e);
            return false;
        }
    }

    private static final android.os.Handler suggestionHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    private static final Runnable refreshAfterTyping=Vietnamese::refresh;
    public static boolean type(String text) {
        InputConnection ic = connection();
        if (!active() || ic == null || text == null || text.isEmpty()) return false;
        forgetSpacedWord();
        boolean wroteLetter = false;
        ic.beginBatchEdit();
        try {
            for (int i = 0; i < text.length(); i++) {
                char c = text.charAt(i);
                if (Character.isLetter(c) && Character.UnicodeBlock.of(c) != Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS) {
                    if (raw.length() >= 64) finish();
                    if (raw.length() == 0) committedWord = hideUnderline || rawEditor;
                    String previous = rendered;
                    raw.append(c);
                    rendered = enabled ? Telex.render(raw.toString()) : raw.toString();
                    if (committedWord && !rendered.startsWith(previous) && !matchesEditor(ic, previous)) {
                        raw.setLength(0);
                        raw.append(c);
                        previous = "";
                        rendered = enabled ? Telex.render(raw.toString()) : raw.toString();
                        expected = -1;
                    }
                    if (!writeWord(ic, previous)) {
                        ic.finishComposingText();
                        clear();
                        if(!commitText(ic,String.valueOf(c)))return i>0;
                        wroteLetter = true;
                        if(expected>=0)expected++;
                        continue;
                    }
                    wroteLetter = true;
                    if (expected >= 0) expected += rendered.length() - previous.length();
                } else {
                    String resumeRaw = c == ' ' ? raw.toString() : "";
                    String resumeWord = c == ' ' ? rendered : "";
                    String resumePrev = previousWord;
                    if (raw.length() > 0) {
                        remember(rendered);
                    } else if (Character.isWhitespace(c) && previousWord.isEmpty()) {
                        String last = extractLastWord(ic.getTextBeforeCursor(64, 0));
                        if (!last.isEmpty()) previousWord = last;
                    }
                    finish();
                    if (!Character.isWhitespace(c)) previousWord = "";
                    String value = String.valueOf(c);
                    if (Character.isHighSurrogate(c) && i + 1 < text.length()) value += text.charAt(++i);
                    boolean written = commitText(ic, value);
                    if (expected >= 0) expected += value.length();
                    if (written && !resumeRaw.isEmpty()) {
                        spacedRaw = resumeRaw;
                        spacedWord = resumeWord;
                        spacedPrevWord = resumePrev;
                        spacedEnd = expected;
                    }
                }
            }
        } finally {
            ic.endBatchEdit();
            if (wroteLetter) AutoCaps.consumeLetter();
        }
        AutoCaps.schedule();
        suggestionHandler.removeCallbacks(refreshAfterTyping);
        if (raw.length() == 0 && !previousWord.isEmpty()) refresh();
        suggestionHandler.postDelayed(refreshAfterTyping, 32);
        return true;
    }

    private static void backspace() {
        InputConnection ic = connection();
        if (ic == null) return;
        verify(ic);
        if (rendered.length() > 0) {
            String previous = rendered;
            // Delete the last rendered character directly instead of stripping tones/accents
            int lastCharLen = Character.charCount(Character.codePointBefore(rendered, rendered.length()));
            rendered = rendered.substring(0, rendered.length() - lastCharLen);
            raw.setLength(0);
            raw.append(rendered);
            ic.beginBatchEdit();
            try {
                if (!writeWord(ic, previous)) { clear(); return; }
                if (rendered.length() == 0) {
                    if (!committedWord) ic.finishComposingText();
                    clear();
                }
            } finally { ic.endBatchEdit(); }
            if (expected >= 0) expected += rendered.length() - previous.length();
        } else if (raw.length() > 0) {
            clear();
            deleteKey(ic);
            expected = -1;
        } else {
            CharSequence selected = ic.getSelectedText(0);
            if (selected != null && selected.length() > 0) ic.commitText("", 1);
            else if (!spacedRaw.isEmpty() && expected == spacedEnd) {
                String suffix = spacedWord + " ";
                CharSequence before = ic.getTextBeforeCursor(suffix.length(), 0);
                if (suffix.contentEquals(before == null ? "" : before)
                        && ic.deleteSurroundingTextInCodePoints(1, 0)) {
                    raw.append(spacedWord);
                    rendered = spacedWord;
                    previousWord = spacedPrevWord;
                    committedWord = true;
                    if (expected >= 0) expected--;
                    forgetSpacedWord();
                    AutoCaps.update();
                    refresh();
                    return;
                }
                deleteKey(ic);
            } else deleteKey(ic);
            forgetSpacedWord();
            CharSequence afterDel = ic.getTextBeforeCursor(2, 0);
            if (afterDel == null || afterDel.length() == 0 || !Character.isWhitespace(afterDel.charAt(afterDel.length() - 1))) {
                previousWord = "";
            }
            expected = -1;
        }
        AutoCaps.update();
        refresh();
    }

    public static boolean doubleSpace(Object key){if(!active()||connection()==null||key==null)return false;try{if(((Number)ClipboardExtras.call(key,"e0")).intValue()!=6)return false;}catch(Exception e){return false;}InputConnection ic=connection();CharSequence before=ic.getTextBeforeCursor(4,0);if(before!=null&&before.length()>=2&&before.charAt(before.length()-1)==' '){int previous=Character.codePointBefore(before,before.length()-1);if(Character.isLetterOrDigit(previous)||previous=='"'||previous==')'||previous=='\''||previous==0x201d){finish();ic.beginBatchEdit();try{ic.deleteSurroundingText(1,0);ic.commitText(". ",1);}finally{ic.endBatchEdit();}previousWord="";expected=-1;AutoCaps.update();refresh();return true;}}return type(" ");}

    public static boolean function(int code, Object payload) {
        if (code == 8 && eligible && current.get() != null) { // Language switch
            finish();
            enabled = !enabled;
            InputMethodService s = current.get();
            if (s != null) {
                s.getSharedPreferences("viettype", 0).edit().putBoolean("enabled", enabled).apply();
                Toast.makeText(s, enabled ? "Tiếng Việt (Telex)" : "English", Toast.LENGTH_SHORT).show();
            }
            refresh();
            return true;
        }
        if (!active() || connection() == null) return false;
        if (code == 1) { // Backspace
            String phase = "";
            try { phase = String.valueOf(payload.getClass().getMethod("c").invoke(payload)); }
            catch (Exception ignored) {}
            if ("Last".equals(phase)) { if (!deleting) backspace(); deleting = false; }
            else { backspace(); deleting = true; }
            return true;
        }
        deleting = false;
        if (code == 6) return type(" ");
        if (code == 2) { // Enter
            finish();
            InputMethodService s = current.get();
            EditorInfo info = s == null ? null : s.getCurrentInputEditorInfo();
            int action = info == null ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
            if (info != null && (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
                && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED)
                connection().performEditorAction(action);
            else commitText(connection(), "\n");
            return true;
        }
        if (code != 9) finish(); // Shift
        return false;
    }

    public static View wrap(InputMethodService service, View original) {
        if (original == null) return null;
        ScreenLockDismiss.register(service);
        ScreenLockDismiss.observeInputView(service, original);
        AdaptiveUi.observe(original);
        GlassFooter.attach(service,original);
        current = new WeakReference<>(service);
        Translator.init(service);
        initReflection(service.getClassLoader());
        initClipboardSettings(service);
        View cv = findCandidateView(original);
        if (cv != null) {
            nativeCandidateView = new WeakReference<>(cv);
            CandidateToolbar.clearHostPreedit(cv);
        }
        loadDictionary(service.getApplicationContext());
        return original;
    }

    private static View findCandidateView(View view) {
        if (view == null) return null;
        if ("com.tencent.wetype.plugin.hld.candidate.ImeCandidateView".equals(view.getClass().getName())) {
            return view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findCandidateView(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void refresh() {
        InputMethodService service = current.get();
        if (service == null || !service.isInputViewShown()) return;
        if (android.os.Looper.myLooper() != service.getMainLooper()) {
            new android.os.Handler(service.getMainLooper()).post(Vietnamese::refresh);
            return;
        }
        View cv = nativeCandidateView.get();
        if (cv == null && service.getWindow() != null) {
            View decor = service.getWindow().findViewById(android.R.id.content);
            if (decor != null) {
                cv = findCandidateView(decor);
                if (cv != null) {
                    nativeCandidateView = new WeakReference<>(cv);
                    CandidateToolbar.clearHostPreedit(cv);
                }
            }
        }
        if (cv == null || !reflectionInitDone) return;

        if (!active()) {closeNativeCandidates();return;}
        List<String> suggestions=suggestions();
        if(suggestions.isEmpty()){closeNativeCandidates();return;}
        final List<String> words=new ArrayList<>(suggestions.subList(0,Math.min(3,suggestions.size())));
        List<String> previous = cv == displayedView ? displayedWords : Collections.emptyList();
        if (words.equals(previous)) { CandidateToolbar.show(cv); return; }
        showNativeCandidates(cv, words);
        if (cv == displayedView && words.equals(displayedWords)) {
            CandidateToolbar.animateChanges(cv, previous, words);
        }
    }

    // Match the longest available context before falling back to a shorter one.
    private static final String[][] NEXT_WORDS={
        {"cách nào mà không","cần","phải","bị"},
        {"có cách nào","để","khác","không"},
        {"không cần","phải","dùng","thiết"},
        {"không thể","nào","làm","dùng"},
        {"cách nào","để","khác","mà"},
        {"làm sao","để","biết","cho"},
        {"hôm nay","có","đi","làm"},
        {"bây giờ","phải","làm","mình"},
        {"tại sao","lại","không","vậy"},
        {"vì sao","lại","không","vậy"},
        {"như thế","nào","này","đó"},
        {"như vậy","thì","là","không"},
        {"có phải","là","không","bạn"},
        {"cảm ơn","bạn","nhiều","anh"},
        {"xin chào","bạn","anh","chị"},
        {"xin lỗi","bạn","vì","nhé"},
        {"cách","nào","đây","làm"},
        {"nào","để","khác","mà"},
        {"mà","không","có","lại"},
        {"không","cần","phải","thể"},
        {"làm","sao","gì","việc"},
        {"có","thể","cần","cách"},
        {"muốn","biết","làm","tìm"},
        {"tìm","hiểu","kiếm","cách"},
        {"như","thế","vậy","sau"},
        {"được","không","rồi","gì"},
        {"tôi","không","đang","muốn"},
        {"mình","không","đang","có"},
        {"bạn","có","đang","ơi"},
        {"anh","ơi","ấy","có"},
        {"em","ơi","không","đang"},
        {"chị","ơi","ấy","có"},
        {"nó","không","lại","cứ"},
        {"họ","không","đang","đã"},
        {"chúng","ta","tôi","mình"},
        {"người","ta","dùng","yêu"},
        {"ai","cũng","đó","biết"},
        {"là","gì","một","sao"},
        {"đang","làm","ở","đi"},
        {"đã","có","được","làm"},
        {"sẽ","không","được","làm"},
        {"vẫn","chưa","không","còn"},
        {"chưa","có","biết","được"},
        {"còn","không","có","lại"},
        {"phải","làm","không","có"},
        {"cần","phải","làm","gì"},
        {"nên","làm","không","mới"},
        {"đi","làm","chơi","ăn"},
        {"ăn","cơm","gì","sáng"},
        {"ở","đâu","nhà","đây"},
        {"về","nhà","việc","đâu"},
        {"ra","sao","ngoài","đây"},
        {"vào","đây","trong","lúc"},
        {"cho","mình","tôi","biết"},
        {"với","nhau","bạn","mình"},
        {"của","mình","bạn","tôi"},
        {"để","làm","mình","tôi"},
        {"vì","sao","vậy","thế"},
        {"nếu","không","có","bạn"},
        {"nhưng","mà","không","vẫn"},
        {"hoặc","là","không","có"},
        {"và","các","những","không"},
        {"thì","phải","sao","không"},
        {"lại","không","bị","còn"},
        {"bị","lỗi","sao","mất"},
        {"dùng","được","thử","để"},
        {"thấy","rất","không","sao"},
        {"biết","là","làm","không"},
        {"nghĩ","là","sao","vậy"},
        {"nói","là","chuyện","gì"},
        {"hỏi","thăm","xem","là"},
        {"xem","sao","thử","phim"},
        {"tải","về","xuống","ứng"},
        {"mở","ra","lên","ứng"},
        {"tắt","đi","máy","nguồn"},
        {"sửa","lỗi","lại","chữa"},
        {"mua","hàng","được","ở"},
        {"bán","hàng","không","giá"},
        {"gửi","cho","lại","tin"},
        {"nhận","được","hàng","tin"},
        {"gõ","tiếng","chữ","văn"},
        {"chỉnh","sửa","lại","cài"},
        {"cài","đặt","lại","thử"},
        {"xin","chào","lỗi","cảm"},
        {"chào","bạn","buổi","anh"},
        {"cảm","ơn","thấy","giác"},
        {"ơn","bạn","nhiều","anh"},
        {"rất","nhiều","vui","tốt"},
        {"quá","trời","nhiều","đi"},
        {"hơi","bị","lâu","khó"},
        {"hôm","nay","qua","nào"},
        {"nay","có","đi","làm"},
        {"ngày","mai","nay","nào"},
        {"buổi","sáng","tối","chiều"},
        {"bây","giờ","lâu","nhiêu"},
        {"lúc","nào","đó","này"},
        {"khi","nào","có","mà"},
        {"thời","gian","tiết","điểm"},
        {"điện","thoại","tử","máy"},
        {"máy","tính","ảnh","lạnh"},
        {"bàn","phím","làm","ăn"},
        {"ứng","dụng","xử","cử"},
        {"phần","mềm","trăm","nào"},
        {"mạng","xã","hội","internet"},
        {"tiếng","việt","anh","trung"},
        {"việt","nam","ngữ","hóa"},
        {"học","tập","sinh","hỏi"},
        {"công","việc","ty","cụ"},
        {"việc","làm","gì","này"},
        {"nhà","mình","hàng","ở"},
        {"tiền","bạc","mặt","lương"},
        {"giá","bao","nhiêu","rẻ"},
        {"bao","nhiêu","giờ","lâu"},
        {"nhiêu","tiền","đó","vậy"},
        {"sao","vậy","lại","không"},
        {"gì","vậy","đó","không"},
        {"đâu","rồi","vậy","đó"},
        {"thế","nào","giới","này"},
        {"vậy","à","sao","thì"},
        {"này","là","có","không"},
        {"đó","là","không","có"},
        {"đây","là","rồi","nhé"},
        {"những","người","điều","cái"},
        {"các","bạn","anh","loại"},
        {"một","chút","mình","cách"},
        {"hai","người","cái","ngày"},
        {"nhiều","hơn","người","lắm"},
        {"ít","nhất","khi","hơn"},
        {"hơn","nữa","là","nhiều"},
        {"nhất","là","định","trên"},
        {"tốt","hơn","nhất","lắm"},
        {"đúng","rồi","không","là"},
        {"rồi","nhé","đó","à"},
        {"ok","nhé","bạn","anh"},
        {"alo","bạn","anh","em"}
    };
    private static final String[] FALLBACK_NEXT_WORDS = {
        "không", "là", "có", "được", "và", "của"
    };

    static List<String> contextualPredictions(CharSequence before){
        return contextualPredictions(before, "");
    }

    static List<String> contextualPredictions(CharSequence before, String fallbackWord){
        String context = "";
        if (before != null && before.length() > 0) {
            char last = before.charAt(before.length() - 1);
            if (last == ' ' || last == '\t') {
                context = java.text.Normalizer.normalize(before, java.text.Normalizer.Form.NFC)
                    .toLowerCase(Locale.ROOT).trim().replaceAll("[ \t]+", " ");
            } else if (fallbackWord != null && !fallbackWord.isEmpty()) {
                // Handle Binder IPC lag right after committing space or candidate word
                String norm = java.text.Normalizer.normalize(before, java.text.Normalizer.Form.NFC)
                    .toLowerCase(Locale.ROOT).trim().replaceAll("[ \t]+", " ");
                String cleanFallback = fallbackWord.toLowerCase(Locale.ROOT).trim();
                if (norm.equals(cleanFallback) || norm.endsWith(" " + cleanFallback)) {
                    context = norm;
                } else {
                    context = norm.isEmpty() ? cleanFallback : norm + " " + cleanFallback;
                }
            }
        } else if (fallbackWord != null && !fallbackWord.isEmpty()) {
            context = fallbackWord.toLowerCase(Locale.ROOT).trim();
        }
        if (context.isEmpty()) return Collections.emptyList();
        String[] best=null;
        for(String[] entry:NEXT_WORDS){
            if(context.equals(entry[0])||context.endsWith(" "+entry[0])){
                if(best==null||entry[0].length()>best[0].length())best=entry;
            }
        }
        return best==null?Collections.emptyList():Arrays.asList(best).subList(1,best.length);
    }

    private static List<String> suggestions(){
        if(raw.length()==0){
            if(!NativeSettings.get("a3","O1",true))return new ArrayList<>();
            InputConnection input=connection();
            CharSequence before=input==null?null:input.getTextBeforeCursor(256,0);
            String lastWord = previousWord != null && !previousWord.isEmpty() ? previousWord : "";
            if (lastWord.isEmpty() && before != null && before.length() > 0) {
                char last = before.charAt(before.length() - 1);
                if (last == ' ' || last == '\t') {
                    lastWord = extractLastWord(before);
                }
            }
            List<String> contextual = contextualPredictions(before, lastWord);
            if (lastWord.isEmpty() && contextual.isEmpty()) return Collections.emptyList();
            LinkedHashSet<String> ranked = new LinkedHashSet<>();
            if (personal != null && !lastWord.isEmpty()) {
                ranked.addAll(personal.suggest("", lastWord, 7));
            }
            ranked.addAll(contextual);
            if (!lastWord.isEmpty() && ranked.size() < 3) {
                for (String fallback : FALLBACK_NEXT_WORDS) {
                    if (!fallback.equalsIgnoreCase(lastWord)) {
                        ranked.add(fallback);
                        if (ranked.size() >= 3) break;
                    }
                }
            }
            return new ArrayList<>(ranked);
        }
        LinkedHashSet<String> ranked=new LinkedHashSet<>();
        if(raw.length()>0)ranked.add(rendered);
        if(personal!=null)ranked.addAll(personal.suggest(rendered,previousWord,7));
        if(raw.length()>0&&lexicon!=null)ranked.addAll(lexicon.suggest(rendered,7));
        List<String> words=new ArrayList<>(ranked);if(words.size()>8)words=new ArrayList<>(words.subList(0,8));
        return words;
    }

    private static int candidateCount;
    static int candidateCount(){return candidateCount;}
    private static void showNativeCandidates(View cv, List<String> words) {
        candidateCount=words.size();
        try {
            ArrayList<Object> list = new ArrayList<>();
            for (String word : words) {
                Object item = candidateItemCtor.newInstance(0, word);
                candidateItemTextField.set(item, word);
                if (candidateItemIdField != null) {
                    byte[] bytes = word.getBytes(StandardCharsets.UTF_8);
                    candidateItemIdField.set(item, bytes);
                    if (candidateItemIdLenField != null) {
                        candidateItemIdLenField.set(item, bytes.length);
                    }
                }
                list.add(item);
            }
            publishing=true;
            try {
                if(cv==displayedView&&!displayedWords.isEmpty()){
                    Object scroll=ClipboardExtras.call(cv,"getAssociationContainerRv");
                    Object adapter=ClipboardExtras.call(scroll,"getAdapter");
                    @SuppressWarnings("unchecked") List<Object> backing=(List<Object>)ClipboardExtras.field(cv,"g0");
                    backing.clear();backing.addAll(list);ClipboardExtras.call(adapter,"e");cv.invalidate();
                }else candidateMethodX.invoke(cv,list,0,true,false);
                try{((View)ClipboardExtras.call(cv,"getStrikeContainerRl")).setVisibility(View.GONE);}catch(Exception ignored){}
                CandidateToolbar.show(cv);
                displayedView=cv;displayedWords=new ArrayList<>(words);
            }finally{publishing=false;}
        } catch (Throwable t) {
            android.util.Log.e("VietType", "Error showing native candidates", t);
        }
    }

    private static void closeNativeCandidates() {
        View cv=nativeCandidateView.get();if(cv==null||candidateMethodY0==null)return;
        if(cv.getHandler()!=null&&android.os.Looper.myLooper()!=cv.getHandler().getLooper()){cv.post(()->refresh());return;}
        try{closing=true;CandidateToolbar.hide(cv);candidateMethodY0.invoke(cv);CandidateToolbar.clearHostPreedit(cv);CandidateToolbar.tint(cv);}catch(Throwable ignored){}finally{closing=false;displayedView=null;displayedWords=new ArrayList<>();}
    }

    public static void dismissSuggestions(){finish();previousWord="";expected=-1;closeNativeCandidates();}

    static void dismissClipboardSuggestion(View.OnClickListener candidate, View right) {
        boolean wasClosing = closing;
        closing = true;
        try {
            candidate.onClick(right);
        } finally {
            closing = wasClosing;
        }
    }

    public static boolean onCandidateClicked(Object candidateObj) {
        if (!active() || candidateObj == null) return false;
        try {
            String text = null;
            if (candidateItemTextField != null) {
                Object val = candidateItemTextField.get(candidateObj);
                if (val instanceof String) text = (String) val;
            }
            if (text != null && !text.isEmpty() && displayedWords.contains(text)) {
                choose(text);
                return true; // Vietnamese suggestion handled, consume event
            }
        } catch (Throwable t) {
            android.util.Log.e("VietType", "Error handling candidate click", t);
        }
        return false;
    }

    private static void choose(String word) {
        InputConnection ic = connection();
        if (!active() || ic == null) return;
        verify(ic);
        remember(word);
        ic.beginBatchEdit();
        try {
            if (committedWord && !ic.deleteSurroundingText(rendered.length(), 0)) return;
            ic.commitText(word + " ", 1);
        } finally { ic.endBatchEdit(); }
        ic.finishComposingText();
        clear();
        expected = -1;
        refresh();
        suggestionHandler.removeCallbacks(refreshAfterTyping);
        suggestionHandler.postDelayed(refreshAfterTyping, 32);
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
}
