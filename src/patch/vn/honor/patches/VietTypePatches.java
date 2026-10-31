package vn.honor.patches;

import app.morphe.patcher.patch.*;
import app.morphe.patcher.extensions.InstructionExtensions;
import app.morphe.patcher.util.proxy.mutableTypes.*;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction;
import kotlin.Unit;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import com.reandroid.arsc.chunk.TableBlock;
import com.reandroid.arsc.item.TableString;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction21c;
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction31c;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.*;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

public final class VietTypePatches {
    private static final String SERVICE = "Lcom/tencent/wetype/plugin/hld/WxHldService;";
    private static final String EXT = "Lvn/honor/viettype/Vietnamese;";
    private static final String TRANSLATOR = "Lvn/honor/viettype/Translator;";
    private static Compatibility target() {
        return new Compatibility("com.monet.inputmethod.hyper", "BuWin Keyboard", "Bản mod 3.3.0 từ Download",
            ApkFileType.APK, Integer.valueOf(0x7CB8E8), null,
            Collections.singletonList(new AppTarget("3.3.0", 999999, false, Integer.valueOf(24), "WeType kính lỏng NPatch")), FormFactor.MOBILE);
    }
    private static InputStream resource(String name) {
        InputStream stream = VietTypePatches.class.getClassLoader().getResourceAsStream(name);
        if (stream == null) throw new IllegalStateException("Missing bundle resource: " + name);
        return stream;
    }
    private static void copy(ResourcePatchContext ctx, String from, String to) {
        try (InputStream input = resource(from); OutputStream output = new FileOutputStream(file(ctx, to))) {
            byte[] data = new byte[8192]; int n; while ((n = input.read(data)) >= 0) output.write(data, 0, n);
        } catch (IOException e) { throw new IllegalStateException("Cannot write " + to, e); }
    }
    private static File file(ResourcePatchContext ctx, String path) {
        File f = ctx.get(path, false);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        return f;
    }
    public static final ResourcePatch vietnameseResources = PatchKt.resourcePatch(
        "Việt hóa BuWin Keyboard", "Dịch tài nguyên Android, nhãn bàn phím và bundle React Native sang tiếng Việt.", true, b -> {
            b.compatibleWith(target());
            b.execute(ctx -> {
                try {
                    // Guard this specific modified input; generic Tencent WeType is not interchangeable.
                    File config = ctx.get("assets/npatch/config.json", true);
                    if (!config.isFile() || !new String(java.nio.file.Files.readAllBytes(config.toPath()), StandardCharsets.UTF_8)
                        .contains("com.monet.inputmethod.hyper")) throw new IllegalStateException("Cần đúng APK WeType kính lỏng NPatch 3.3.0.");
                    Map<String, String> map;
                    try (Reader reader = new InputStreamReader(resource("viettype/translations.json"), StandardCharsets.UTF_8)) {
                        map = new Gson().fromJson(reader, new TypeToken<Map<String, String>>() {}.getType());
                    }
                    ctx.decode(new String[]{"res/values*/**"}, null);
                    File values = ctx.get("res", false);
                    int count = translateXml(values, map);
                    if (count == 0) throw new IllegalStateException("Không tìm thấy chuỗi cần dịch: resource APK không khớp.");
                    File keyboards = ctx.get("assets/keyboard/output", true);
                    translateJsonFiles(keyboards, map);
                    brandManifest(ctx.get("AndroidManifest.xml", true));
                    for (String bundle : Arrays.asList("feedback", "general", "setup", "platform"))
                        copy(ctx, "hermes/" + bundle + ".hbc", "assets/" + bundle + ".hbc");
                    translateModule(ctx.get("assets/npatch/modules/com.xposed.wetypehook.apk", true), map);
                    copy(ctx, "viettype/translations.json", "assets/viettype/translations.json");
                    copy(ctx, "viettype/vi-frequency.txt", "assets/viettype/vi-frequency.txt");
                    copy(ctx, "viettype/vi-prefix.tsv", "assets/viettype/vi-prefix.tsv");
                    copy(ctx, "viettype/NOTICE.txt", "assets/viettype/NOTICE.txt");
                    System.out.println("VietType: translated " + count + " Android resource entries.");
                } catch (Exception e) { throw new IllegalStateException("Không thể Việt hóa APK", e); }
                return Unit.INSTANCE;
            }); return Unit.INSTANCE;
        });
    private static int translateXml(File parent, Map<String, String> map) throws Exception {
        int count = 0;
        File[] dirs = parent.listFiles(f -> f.isDirectory() && f.getName().startsWith("values"));
        if (dirs == null) return 0;
        for (File dir : dirs) {
            File[] files = dir.listFiles(f -> f.getName().endsWith(".xml"));
            if (files == null) continue;
            for (File f : files) {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                Document document = factory.newDocumentBuilder().parse(f);
                NodeList strings = document.getElementsByTagName("string");
                boolean changed = false;
                for (int i = 0; i < strings.getLength(); i++) {
                    Element node = (Element) strings.item(i);
                    String value = node.getTextContent(), translated = map.get(value);
                    if (node.getAttribute("name").equals("monet_name") || node.getAttribute("name").equals("str0301")) translated = "BuWin Keyboard";
                    if (translated != null && !translated.equals(value)) {
                        // Preserve markup/spans and formatting in complex resources.
                        if (node.getElementsByTagName("*").getLength() != 0) continue;
                        node.setTextContent(translated); changed = true; count++;
                    }
                }
                if (changed) {
                    Transformer transformer = TransformerFactory.newInstance().newTransformer();
                    transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
                    transformer.transform(new DOMSource(document), new StreamResult(f));
                }
            }
        }
        return count;
    }
    private static void brandManifest(File file) throws Exception {
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        for (String tag : Arrays.asList("application", "service", "activity")) {
            NodeList nodes = document.getElementsByTagName(tag);
            for (int i = 0; i < nodes.getLength(); i++) {
                Element node = (Element) nodes.item(i);
                String name = node.getAttribute("android:name");
                if (tag.equals("application") || name.endsWith("WxHldService") || name.endsWith("WeTypeHookLauncherActivity"))
                    node.setAttribute("android:label", "BuWin Keyboard");
            }
        }
        TransformerFactory.newInstance().newTransformer().transform(new DOMSource(document), new StreamResult(file));
    }
    private static void translateModule(File module, Map<String, String> map) throws IOException {
        File temporary = new File(module.getParentFile(), module.getName() + ".viettype-tmp");
        int count = 0;
        try (ZipFile input = new ZipFile(module); ZipOutputStream output = new ZipOutputStream(new FileOutputStream(temporary))) {
            Enumeration<? extends ZipEntry> entries = input.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                // Nested module is loaded from assets by NPatch; it is not installed as a signed application.
                if (name.startsWith("META-INF/") && (name.endsWith(".RSA") || name.endsWith(".SF") || name.endsWith(".DSA") || name.endsWith("MANIFEST.MF"))) continue;
                output.putNextEntry(new ZipEntry(name));
                try (InputStream data = input.getInputStream(entry)) {
                    if (name.equals("resources.arsc")) {
                        TableBlock table = TableBlock.load(data);
                        for (TableString item : table.getStringPool()) {
                            if (item.hasStyle()) continue;
                            String translated = map.get(item.get());
                            if (translated != null) { item.set(translated); count++; }
                        }
                        table.refresh(); output.write(table.getBytes());
                    } else if (name.matches("classes[0-9]*\\.dex")) {
                        output.write(translateModuleDex(data, map));
                    } else {
                        byte[] buffer = new byte[8192]; int n;
                        while ((n = data.read(buffer)) >= 0) output.write(buffer, 0, n);
                    }
                }
                output.closeEntry();
            }
        }
        if (count == 0) { temporary.delete(); throw new IOException("WeTypeHook module resources do not match"); }
        java.nio.file.Files.move(temporary.toPath(), module.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        System.out.println("VietType: translated " + count + " embedded module strings.");
    }
    private static byte[] translateModuleDex(InputStream input, Map<String, String> map) throws IOException {
        DexBackedDexFile original = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), new BufferedInputStream(input));
        DexRewriter rewriter = new DexRewriter(new RewriterModule() {
            @Override public Rewriter<Instruction> getInstructionRewriter(Rewriters rewriters) {
                return instruction -> {
                    if (instruction.getOpcode() != Opcode.CONST_STRING && instruction.getOpcode() != Opcode.CONST_STRING_JUMBO) return instruction;
                    String source = ((StringReference) ((ReferenceInstruction) instruction).getReference()).getString();
                    if (!source.equals("品牌强调色") && !source.equals("浅色模式按键色") && !source.equals("深色模式按键色")) return instruction;
                    String translated = map.get(source);
                    if (translated == null) throw new IllegalStateException("Missing module label translation");
                    int reg = ((OneRegisterInstruction) instruction).getRegisterA();
                    ImmutableStringReference value = new ImmutableStringReference(translated);
                    return instruction.getOpcode() == Opcode.CONST_STRING
                        ? new ImmutableInstruction21c(Opcode.CONST_STRING, reg, value)
                        : new ImmutableInstruction31c(Opcode.CONST_STRING_JUMBO, reg, value);
                };
            }
        });
        MemoryDataStore store = new MemoryDataStore();
        DexPool.writeTo(store, rewriter.getDexFileRewriter().rewrite(original));
        return store.getData();
    }
    @SuppressWarnings("unchecked")
    private static Object translateObject(Object value, Map<String, String> map) {
        if (value instanceof String) return map.getOrDefault(value, (String) value);
        if (value instanceof Map) {
            Map<String, Object> object = (Map<String, Object>) value;
            for (String key : new ArrayList<>(object.keySet())) object.put(key, translateObject(object.get(key), map));
        } else if (value instanceof List) {
            List<Object> list = (List<Object>) value;
            for (int i = 0; i < list.size(); i++) list.set(i, translateObject(list.get(i), map));
        }
        return value;
    }
    private static void translateJsonFiles(File directory, Map<String, String> map) throws IOException {
        File[] files = directory.listFiles(f -> f.getName().endsWith(".json"));
        if (files == null) throw new IOException("Missing keyboard JSON assets");
        Gson gson = new Gson();
        for (File file : files) {
            Object object;
            try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) { object = gson.fromJson(reader, Object.class); }
            translateObject(object, map);
            polishKeyboard(object);
            try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) { gson.toJson(object, writer); }
        }
    }
    @SuppressWarnings("unchecked")
    private static void polishKeyboard(Object value) {
        if (value instanceof List) { for (Object item : (List<?>) value) polishKeyboard(item); return; }
        if (!(value instanceof Map)) return;
        Map<String, Object> key = (Map<String, Object>) value;
        Object id = key.get("id");
        if (id instanceof List) {
            List<?> ids = (List<?>) id;
            int n = ids.size();
            if (ids.contains("enSwitch") || ids.contains("chSwitch")) {
                key.put("isVisible", Collections.nCopies(n, false));
                for (String dimension : Arrays.asList("width", "mergeWidth", "leftPadding", "rightPadding")) key.put(dimension, Collections.nCopies(n, 0));
            }
            if (ids.contains("space")) {
                Object anchor = key.get("toLeftOf");
                if (anchor instanceof List) {
                    List<Object> anchors = (List<Object>) anchor;
                    for (int i = 0; i < anchors.size(); i++) if (anchors.get(i).equals("enSwitch") || anchors.get(i).equals("chSwitch")) anchors.set(i, "enter");
                }
            }
            if (ids.contains("enter")) {
                key.put("mainText", Collections.nCopies(n, ""));
                key.put("drawerType", Collections.nCopies(n, "imageType"));
                key.put("imgSrc", Collections.nCopies(n, "@drawable/icon_keys_return"));
                key.put("iconWidth", Collections.nCopies(n, 64)); key.put("iconHeight", Collections.nCopies(n, 64));
            }
        }
        for (Object child : key.values()) if (child instanceof List || child instanceof Map) polishKeyboard(child);
    }
    private static MutableMethod method(BytecodePatchContext ctx, String type, String name, String... parameters) {
        MutableClass cls = ctx.mutableClassDefBy(type);
        List<MutableMethod> found = new ArrayList<>();
        for (MutableMethod method : cls.getMethods()) {
            if (!method.getName().equals(name)) continue;
            List<String> types = new ArrayList<>();
            for (CharSequence p : method.getParameterTypes()) types.add(p.toString());
            if (types.equals(Arrays.asList(parameters))) found.add(method);
        }
        if (found.size() != 1) throw new IllegalStateException("APK fingerprint mismatch: " + type + "->" + name);
        MutableMethod m = found.get(0);
        if (m.getImplementation() == null) throw new IllegalStateException("Missing implementation: " + name);
        return m;
    }
    private static void insert(MutableMethod method, int index, String code) {
        InstructionExtensions.INSTANCE.addInstructions(method, index, code);
    }
    private static void gate(MutableMethod m, String call) {
        int locals = m.getImplementation().getRegisterCount() - 1 - m.getParameterTypes().size();
        if (locals < 1) throw new IllegalStateException("No scratch register: " + m.getName());
        insert(m, 0, call + "\nmove-result v0\nif-eqz v0, :viettype_original\nreturn-void\n:viettype_original\nnop");
    }
    public static final BytecodePatch vietnameseInput = PatchKt.bytecodePatch(
        "Telex và gợi ý tiếng Việt", "Bộ gõ Telex, chuyển VI/EN và gợi ý từ tiếng Việt cục bộ; giữ giao diện kính lỏng.", true, b -> {
            b.compatibleWith(target()); b.dependsOn(vietnameseResources);
            b.extendWith(() -> resource("extensions/viettype.dex"));
            b.execute(ctx -> {
                String keyListener = "Lcom/tencent/wetype/plugin/hld/key/d;";
                String candidate = "Lcom/tencent/wetype/plugin/hld/candidate/ImeCandidateView;";
                gate(method(ctx, candidate, "dispatchDraw", "Landroid/graphics/Canvas;"),
                    "invoke-static/range {p0 .. p1}, " + EXT + "->drawSuggestions(Landroid/view/ViewGroup;Landroid/graphics/Canvas;)Z");
                insert(method(ctx, candidate, "dispatchTouchEvent", "Landroid/view/MotionEvent;"), 0,
                    "invoke-static/range {p0 .. p1}, " + EXT + "->routeSuggestionsTouch(Landroid/view/ViewGroup;Landroid/view/MotionEvent;)Z\nmove-result v0\nif-eqz v0, :buwin_original_touch\nconst/4 v0, 0x1\nreturn v0\n:buwin_original_touch\nnop");
                gate(method(ctx, "Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/b$d;", "a", "Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/bean/KeyData;"),
                    "invoke-static/range {p1 .. p1}, " + EXT + "->hideLanguageSwitch(Ljava/lang/Object;)Z");
                gate(method(ctx, keyListener, "P", "Ltj/h;"), "invoke-static {}, " + EXT + "->active()Z");
                gate(method(ctx, keyListener, "R", "Ltj/h;", "Z"),
                    "invoke-static/range {p1 .. p1}, " + EXT + "->press(Ljava/lang/Object;)Z");
                gate(method(ctx, keyListener, "O", "I", "Ljava/lang/Object;"),
                    "invoke-static/range {p1 .. p2}, " + EXT + "->function(ILjava/lang/Object;)Z");
                insert(method(ctx, SERVICE, "onStartInput", "Landroid/view/inputmethod/EditorInfo;", "Z"), 0,
                    "invoke-static/range {p0 .. p1}, " + EXT + "->start(Landroid/inputmethodservice/InputMethodService;Landroid/view/inputmethod/EditorInfo;)V");
                insert(method(ctx, SERVICE, "onFinishInput"), 0, "invoke-static {}, " + EXT + "->stop()V");
                MutableMethod show = method(ctx, SERVICE, "onStartInputView", "Landroid/view/inputmethod/EditorInfo;", "Z");
                for (int i = show.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                    if (show.getImplementation().getInstructions().get(i).getOpcode() == Opcode.RETURN_VOID)
                        insert(show, i, "invoke-static {}, " + EXT + "->showInput()V");
                }
                insert(method(ctx, SERVICE, "onUpdateSelection", "I", "I", "I", "I", "I", "I"), 0,
                    "invoke-static/range {p1 .. p6}, " + EXT + "->selection(IIIIII)V");
                MutableMethod view = method(ctx, SERVICE, "onCreateInputView");
                for (int i = view.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                    if (view.getImplementation().getInstructions().get(i).getOpcode() != Opcode.RETURN_OBJECT) continue;
                    int reg = ((OneRegisterInstruction) view.getImplementation().getInstructions().get(i)).getRegisterA();
                    // onCreateInputView has a small register file, checked explicitly before 35c invoke.
                    if (view.getImplementation().getRegisterCount() > 16) throw new IllegalStateException("Input view registers changed");
                    insert(view, i, "invoke-static {p0, v" + reg + "}, " + EXT + "->wrap(Landroid/inputmethodservice/InputMethodService;Landroid/view/View;)Landroid/view/View;\nmove-result-object v" + reg);
                }
                insert(method(ctx, "Lcom/tencent/tinker/loader/app/TinkerApplication;", "onCreate"), 0,
                    "invoke-static/range {p0 .. p0}, " + TRANSLATOR + "->init(Landroid/content/Context;)V");
                insert(method(ctx, "Lcom/facebook/react/views/text/ReactRawTextShadowNode;", "setText", "Ljava/lang/String;"), 0,
                    "invoke-static/range {p1 .. p1}, " + TRANSLATOR + "->translate(Ljava/lang/String;)Ljava/lang/String;\nmove-result-object p1");
                insert(method(ctx, "Lcom/facebook/react/views/text/TextTransform;", "a", "Ljava/lang/String;", "Lcom/facebook/react/views/text/TextTransform;"), 0,
                    "invoke-static/range {p0 .. p0}, " + TRANSLATOR + "->translate(Ljava/lang/String;)Ljava/lang/String;\nmove-result-object p0");
                insert(method(ctx, "Lcom/tencent/wetype/plugin/hld/reactnative/view/b;", "setTitle", "Ljava/lang/String;"), 0,
                    "invoke-static/range {p1 .. p1}, " + TRANSLATOR + "->translate(Ljava/lang/String;)Ljava/lang/String;\nmove-result-object p1");
                insert(method(ctx, "Lcom/facebook/react/views/textinput/ReactTextInputManager;", "setPlaceholder", "Lcom/facebook/react/views/textinput/ReactEditText;", "Ljava/lang/String;"), 0,
                    "invoke-static/range {p2 .. p2}, " + TRANSLATOR + "->translate(Ljava/lang/String;)Ljava/lang/String;\nmove-result-object p2");
                MutableMethod enter = method(ctx, "Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/n;", "o0", "Ljava/lang/String;", "I", "Z");
                for (int i = enter.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                    com.android.tools.smali.dexlib2.iface.instruction.Instruction instruction = enter.getImplementation().getInstructions().get(i);
                    if (!(instruction instanceof ReferenceInstruction)) continue;
                    com.android.tools.smali.dexlib2.iface.reference.Reference ref = ((ReferenceInstruction) instruction).getReference();
                    if (ref instanceof com.android.tools.smali.dexlib2.iface.reference.FieldReference && ((com.android.tools.smali.dexlib2.iface.reference.FieldReference) ref).getName().equals("icon_keys_return")) {
                        int reg = ((OneRegisterInstruction) instruction).getRegisterA();
                        insert(enter, i + 1, "invoke-static/range {p0 .. p0}, " + EXT + "->enterIcon(Landroid/view/View;)I\nmove-result v" + reg);
                    }
                }
                insert(enter, 0, "const/16 p3, 0x1");
                return Unit.INSTANCE;
            }); return Unit.INSTANCE;
        });
}
