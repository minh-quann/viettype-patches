import vn.honor.patches.CompactPayloads;
import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.builder.BuilderInstruction;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.instruction.*;
import com.android.tools.smali.dexlib2.immutable.reference.*;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.reandroid.arsc.chunk.TableBlock;
import com.reandroid.arsc.chunk.xml.ResXmlDocument;
import com.reandroid.arsc.value.ValueType;
import com.reandroid.arsc.chunk.xml.ResXmlElement;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.zip.*;

/** Remove feature code from an unsigned APK built with the Buwin feature-disable patches. */
public final class StripFeatureDex {
    private static final String HOST = "Lcom/tencent/wetype/plugin/hld/";
    private static final String RN_WEBVIEW = "Lcom/reactnativecommunity/webview/";
    private static final String CHAT = HOST + "aichat/activity/AiChatActivity;";
    private static final String UPGRADE = "Lcom/tencent/upgrade/ui/UpgradeActiveActivity;";
    private static final Pattern DEX = Pattern.compile("classes(?:[0-9]+)?\\.dex");
    private static final Set<String> WEB_ACTIVITIES = Set.of(
        CHAT, HOST + "ui/HldWebViewUI;", HOST + "ui/feedback/HldFeedbackUI;", UPGRADE);
    private static final Set<String> CUT_AT_RETURN = Set.of(
        HOST + "aichat/b;->i", HOST + "keyboard/S35RequestAIKeyboard;->a2",
        HOST + "ai/f;->O", HOST + "ai/f;->P", HOST + "settings/b;->v",
        HOST + "settings/b;->q", HOST + "model/h1;->K3", HOST + "utils/r2;->R",
        HOST + "utils/a3;->X1", HOST + "utils/a3;->f2",
        HOST + "utils/a3;->o2", HOST + "utils/a3;->p2", HOST + "utils/a3;->k2",
        HOST + "utils/a3;->l2", HOST + "utils/a3;->S1", HOST + "utils/a3;->r1", HOST + "utils/r2;->A",
        HOST + "model/h1;->OnCloudCorrectResult", HOST + "utils/a3;->Y");
    private static final Set<String> VOID_PRELOAD = Set.of(
        HOST + "aichat/a;->l", HOST + "aichat/a;->m", HOST + "aichat/a;->n",
        HOST + "aichat/a;->o", HOST + "aichat/b;->d", HOST + "keyboard/n;->M0");

    private static Method withBody(Method method, int registers, List<Instruction> code) {
        return new ImmutableMethod(method.getDefiningClass(), method.getName(), method.getParameters(),
            method.getReturnType(), method.getAccessFlags(), method.getAnnotations(),
            method.getHiddenApiRestrictions(), new ImmutableMethodImplementation(registers, code, List.of(), List.of()));
    }

    private static Method removeWebViewRegistration(Method method) {
        List<String> packages = new ArrayList<>();
        for (Instruction instruction : method.getImplementation().getInstructions()) {
            if (!(instruction instanceof ReferenceInstruction ref)
                    || !(ref.getReference() instanceof MethodReference ctor)
                    || !ctor.getName().equals("<init>") || !ctor.getParameterTypes().isEmpty()) continue;
            packages.add(ctor.getDefiningClass());
        }
        if (packages.size() != 9 || !packages.remove(RN_WEBVIEW + "l;"))
            throw new IllegalStateException("React package registration differs from Buwin 3.3.0");
        String list = "Ljava/util/ArrayList;";
        List<Instruction> body = new ArrayList<>();
        body.add(new ImmutableInstruction21c(Opcode.NEW_INSTANCE, 0, new ImmutableTypeReference(list)));
        body.add(invoke(Opcode.INVOKE_DIRECT, 1, list, "<init>", List.of(), "V"));
        for (String type : packages) {
            body.add(new ImmutableInstruction21c(Opcode.NEW_INSTANCE, 1, new ImmutableTypeReference(type)));
            body.add(new ImmutableInstruction35c(Opcode.INVOKE_DIRECT, 1, 1, 0, 0, 0, 0,
                new ImmutableMethodReference(type, "<init>", List.of(), "V")));
            body.add(invoke(Opcode.INVOKE_VIRTUAL, 2, list, "add", List.of("Ljava/lang/Object;"), "Z"));
        }
        body.add(new ImmutableInstruction11x(Opcode.RETURN_OBJECT, 0));
        return withBody(method, 3, body);
    }

    private static Instruction invoke(Opcode opcode, int count, String type, String name,
                                      List<String> parameters, String result) {
        return new ImmutableInstruction35c(opcode, count, 0, 1, 0, 0, 0,
            new ImmutableMethodReference(type, name, parameters, result));
    }

    private static Method trim(Method method) {
        String type = method.getDefiningClass();
        String name = method.getName();
        String key = type + "->" + name;
        if (type.equals("Lj5/n;") && name.equals("c") && method.getParameterTypes().size() == 3) {
            List<Instruction> body = new ArrayList<>();
            for (Instruction instruction : method.getImplementation().getInstructions()) {
                body.add(instruction);
                if (body.size() == 5) break;
            }
            if (body.size() != 5 || body.get(4).getOpcode() != Opcode.RETURN_OBJECT)
                throw new IllegalStateException("Missing Hermes-only executor patch");
            return withBody(method, method.getImplementation().getRegisterCount(), body);
        }
        if (type.equals("Lel/k;") && name.equals("u") && method.getParameterTypes().isEmpty())
            return removeWebViewRegistration(method);
        if (method.getImplementation() == null) return method;
        int registers = method.getImplementation().getRegisterCount();
        if (VOID_PRELOAD.contains(key) && method.getReturnType().equals("V"))
            return withBody(method, registers, List.of(new ImmutableInstruction10x(Opcode.RETURN_VOID)));

        boolean activity = WEB_ACTIVITIES.contains(type) && name.equals("onCreate");
        boolean lifecycle = type.equals(CHAT) && Set.of("onPause", "onResume", "onDestroy").contains(name);
        if (!CUT_AT_RETURN.contains(key) && !activity && !lifecycle) return method;
        List<Instruction> code = new ArrayList<>();
        int prefixLength = activity ? 3 : lifecycle ? 2 : method.getReturnType().equals("Z") ? 2 : 1;
        for (Instruction instruction : method.getImplementation().getInstructions()) {
            code.add(instruction);
            if (code.size() == prefixLength) break;
        }
        if (code.size() != prefixLength || !code.get(prefixLength - 1).getOpcode().name().startsWith("RETURN"))
            throw new IllegalStateException("Missing Buwin disable patch for " + key);
        return withBody(method, registers, code);
    }

    private static final String WEBKIT = "Landroid/webkit/";
    private static final String WEB_VIEW = WEBKIT + "WebView;";
    private static final String VIEW = "Landroid/view/View;";
    private static final DexRewriter WITHOUT_WEB_TYPES = new DexRewriter(new RewriterModule() {
        @Override public Rewriter<String> getTypeRewriter(Rewriters rewriters) {
            return new TypeRewriter() {
                @Override protected String rewriteUnwrappedType(String type) {
                    if (type.equals(WEB_VIEW)) return VIEW;
                    return webType(type) ? "Ljava/lang/Object;" : type;
                }
            };
        }
    });

    private static boolean webType(String descriptor) {
        return descriptor.startsWith(WEBKIT + "Web") || descriptor.startsWith(WEBKIT + "ConsoleMessage")
            || descriptor.startsWith(WEBKIT + "Js") || descriptor.startsWith(WEBKIT + "ValueCallback");
    }

    private static boolean usesWebView(Method method) {
        for (Instruction instruction : method.getImplementation().getInstructions()) {
            if (instruction instanceof ReferenceInstruction ref) {
                String reference = ref.getReference().toString();
                int start = reference.indexOf(WEBKIT);
                if (start >= 0 && webType(reference.substring(start))) return true;
            }
        }
        return false;
    }

    private static Method defaultReturn(Method method) {
        String result = method.getReturnType();
        List<Instruction> body = new ArrayList<>();
        int locals = 0;
        if (result.equals("V")) body.add(new ImmutableInstruction10x(Opcode.RETURN_VOID));
        else if (result.equals("J") || result.equals("D")) {
            locals = 2;
            body.add(new ImmutableInstruction21s(Opcode.CONST_WIDE_16, 0, 0));
            body.add(new ImmutableInstruction11x(Opcode.RETURN_WIDE, 0));
        } else {
            locals = 1;
            body.add(new ImmutableInstruction11n(Opcode.CONST_4, 0, 0));
            boolean object = result.startsWith("L") || result.startsWith("[");
            body.add(new ImmutableInstruction11x(object ? Opcode.RETURN_OBJECT : Opcode.RETURN, 0));
        }
        return withBody(method, Math.max(locals, method.getImplementation().getRegisterCount()), body);
    }

    private static Method removedConstructor(Method method) {
        return withBody(method, method.getImplementation().getRegisterCount(), List.of(
            new ImmutableInstruction11n(Opcode.CONST_4, 0, 0),
            new ImmutableInstruction11x(Opcode.THROW, 0)));
    }

    private static Method skipRemovedKeyboard(Method method, int parameterIndex) {
        MutableMethodImplementation body = new MutableMethodImplementation(method.getImplementation());
        int parameters = method.getParameterTypes().size() + 1;
        int firstParameter = body.getRegisterCount() - parameters;
        if (firstParameter < 2) throw new IllegalStateException("No scratch registers: " + method);
        body.addInstruction(0, new BuilderInstruction10x(Opcode.RETURN_VOID));
        var blocked = body.newLabelForIndex(0);
        var original = body.newLabelForIndex(1);
        body.addInstruction(0, new BuilderInstruction22x(Opcode.MOVE_FROM16, 0, firstParameter + parameterIndex));
        int index = 1;
        for (int id : new int[] {152, 508, 511, 512, 0, 2, 3, 4, 5, 6, 7}) {
            body.addInstruction(index++, new BuilderInstruction21s(Opcode.CONST_16, 1, id));
            body.addInstruction(index++, new BuilderInstruction22t(Opcode.IF_EQ, 0, 1, blocked));
        }
        body.addInstruction(index, new BuilderInstruction10t(Opcode.GOTO, original));
        return new ImmutableMethod(method.getDefiningClass(), method.getName(), method.getParameters(),
            method.getReturnType(), method.getAccessFlags(), method.getAnnotations(),
            method.getHiddenApiRestrictions(), body);
    }

    private static boolean removedInputKeyboard(String type) {
        return type.startsWith(HOST + "keyboard/S20CorrectionKeyboard")
            || type.startsWith(HOST + "keyboard/selfdraw/HandWriteKeyboard")
            || type.startsWith(HOST + "keyboard/selfdraw/HandWriteFullScreenKeyboard")
            || type.startsWith(HOST + "keyboard/selfdraw/S27HandwriteT9Keyboard")
            || type.startsWith(HOST + "keyboard/selfdraw/S28HandwriteT26Keyboard");
    }

    private static boolean dedicatedKeyboard(String type) {
        return type.startsWith(HOST + "keyboard/S35RequestAIKeyboard")
            || type.startsWith(HOST + "keyboard/S37ProductActivityKeyboard");
    }

    private static Method stripAiCode(Method method) {
        if (method.getImplementation() == null) return method;
        String type = method.getDefiningClass(), name = method.getName();
        if (type.equals(HOST + "model/n0;")) {
            if (name.equals("e1") && method.getParameterTypes().equals(List.of("Landroid/content/Context;", "I", "Z")))
                return skipRemovedKeyboard(method, 2);
            if (name.equals("a3") && method.getParameterTypes().size() == 5)
                return skipRemovedKeyboard(method, 1);
        }
        if (name.equals("<clinit>") || name.equals("getTAG")) return method;
        if (removedInputKeyboard(type) && !name.equals("<init>")
                && !name.equals("values") && !name.equals("valueOf")) return defaultReturn(method);
        if (dedicatedKeyboard(type)) {
            if (name.equals("<init>") && (type.endsWith("S35RequestAIKeyboard;") || type.endsWith("S37ProductActivityKeyboard;")))
                return removedConstructor(method);
            if (!name.equals("<init>") && !name.equals("values") && !name.equals("valueOf"))
                return defaultReturn(method);
        }
        if (type.equals(HOST + "ai/f;") && Set.of("Z", "V").contains(method.getReturnType())
                && !name.equals("<init>")) return defaultReturn(method);
        if (type.equals(HOST + "aichat/a;") && name.equals("e")) return defaultReturn(method);
        if (type.equals(HOST + "settings/b;") && Set.of("d", "e", "h", "m", "t").contains(name)
                && method.getReturnType().equals("V")) return defaultReturn(method);
        if (type.equals(HOST + "model/h1;") && name.equals("OnCloudLLMSearchResult")) return defaultReturn(method);
        return method;
    }

    private static Method stripWebCode(Method original) {
        Method method = trim(original);
        if (method != original || method.getImplementation() == null) return method;
        String type = method.getDefiningClass();
        String name = method.getName();
        if (type.equals("Lcom/tencent/mm/ui/t$a;") && name.equals("c")) {
            // Keep the shared inflater. Only its WebView branch becomes an ordinary View.
            MutableMethodImplementation body = new MutableMethodImplementation(method.getImplementation());
            List<BuilderInstruction> instructions = body.getInstructions();
            for (int i = 0; i < instructions.size(); i++) {
                BuilderInstruction instruction = instructions.get(i);
                if (instruction instanceof BuilderInstruction21c allocation
                        && allocation.getOpcode() == Opcode.NEW_INSTANCE
                        && allocation.getReference() instanceof TypeReference allocated
                        && allocated.getType().equals(WEB_VIEW)) {
                    body.replaceInstruction(i, new BuilderInstruction21c(Opcode.NEW_INSTANCE,
                        allocation.getRegisterA(), new ImmutableTypeReference(VIEW)));
                } else if (instruction instanceof BuilderInstruction35c call
                        && call.getOpcode() == Opcode.INVOKE_DIRECT
                        && call.getReference() instanceof MethodReference constructor
                        && constructor.getDefiningClass().equals(WEB_VIEW)
                        && constructor.getName().equals("<init>")) {
                    body.replaceInstruction(i, new BuilderInstruction35c(call.getOpcode(),
                        call.getRegisterCount(), call.getRegisterC(), call.getRegisterD(), call.getRegisterE(),
                        call.getRegisterF(), call.getRegisterG(), new ImmutableMethodReference(VIEW,
                            constructor.getName(), constructor.getParameterTypes(), constructor.getReturnType())));
                }
            }
            Method inflater = new ImmutableMethod(type, name, method.getParameters(), method.getReturnType(),
                method.getAccessFlags(), method.getAnnotations(), method.getHiddenApiRestrictions(), body);
            if (usesWebView(inflater)) throw new IllegalStateException("WebView remains in shared inflater");
            return inflater;
        }
        if (!usesWebView(method)) return method;
        if (name.equals("<init>")) return removedConstructor(method);
        return defaultReturn(method);
    }

    private static boolean removedWebClass(String type) {
        return type.startsWith(RN_WEBVIEW) || type.startsWith("Lorg/chromium/support_lib_boundary/")
            || type.startsWith("Lm1/") || type.startsWith("Ll1/");
    }

    private static final Set<String> FEATURE_LAYOUTS = Set.of("res/layout/layout0025.xml",
        "res/layout/layout008c.xml", "res/layout/layout00c6.xml", "res/layout/layout00c8.xml",
        "res/layout/layout00f5.xml", "res/layout/layout009c.xml", "res/layout/layout009d.xml",
        "res/layout/layout00b8.xml", "res/layout/layout00bd.xml", "res/layout/layout00be.xml",
        "res/layout/layout00bf.xml");

    private static byte[] withoutWebLayout(String name, byte[] original) throws IOException {
        if (!FEATURE_LAYOUTS.contains(name) && !new String(original, java.nio.charset.StandardCharsets.UTF_16LE).contains("WebView")
                && !new String(original, java.nio.charset.StandardCharsets.ISO_8859_1).contains("WebView"))
            return original;
        ResXmlDocument xml = new ResXmlDocument();
        xml.readBytes(new ByteArrayInputStream(original));
        if (FEATURE_LAYOUTS.contains(name)) {
            ResXmlElement root = xml.getDocumentElement();
            root.setName("android.widget.FrameLayout");
            root.removeElementsIf(child -> true);
            root.removeAttributeIf(attribute -> !Set.of("layout_width", "layout_height", "id").contains(attribute.getName()));
            xml.refresh();
            return xml.getBytes();
        }
        boolean changed = false;
        Iterator<ResXmlElement> elements = xml.recursiveElements();
        while (elements.hasNext()) {
            ResXmlElement element = elements.next();
            if (element.getName().equals("WebView") || element.getName().equals("android.webkit.WebView")) {
                element.setName("android.view.View");
                changed = true;
            }
        }
        if (!changed) return original;
        xml.refresh();
        return xml.getBytes();
    }

    private static boolean pruneCandidate(String type) {
        return ((dedicatedKeyboard(type) || removedInputKeyboard(type)) && type.contains("$"))
            || (type.startsWith(HOST + "aichat/") && type.contains("$"))
            || type.startsWith(HOST + "ai/f$")
            || type.startsWith("Lcom/tencent/wetype/pb/RequestAiStartUp$")
            || type.startsWith("Lcom/tencent/wetype/pb/WtTextPolish$TextPolish");
    }

    private static ClassDef rewriteClass(ClassDef original) {
        List<Method> methods = new ArrayList<>();
        for (Method method : original.getMethods()) methods.add(stripAiCode(stripWebCode(method)));
        Set<? extends Annotation> annotations = original.getAnnotations();
        if (dedicatedKeyboard(original.getType()) || removedInputKeyboard(original.getType()) || original.getType().startsWith(HOST + "aichat/")
                || original.getType().equals(HOST + "ai/f;")) {
            Set<Annotation> retained = new HashSet<>(annotations);
            retained.removeIf(annotation -> annotation.getType().equals("Ldalvik/annotation/MemberClasses;"));
            annotations = retained;
        }
        ClassDef rewritten = new ImmutableClassDef(original.getType(), original.getAccessFlags(),
            original.getSuperclass(), original.getInterfaces(), original.getSourceFile(), annotations,
            original.getFields(), methods);
        return WITHOUT_WEB_TYPES.getClassDefRewriter().rewrite(rewritten);
    }

    private static DexBackedDexFile readDex(ZipFile source, ZipEntry entry) throws IOException {
        try (InputStream input = source.getInputStream(entry)) {
            return DexBackedDexFile.fromInputStream(Opcodes.getDefault(), new BufferedInputStream(input));
        }
    }

    private static Set<String> featureReferences(DexPool pool) {
        Set<String> found = new HashSet<>();
        for (var entry : pool.typeSection.getItems()) {
            String type = entry.getKey().toString();
            while (type.startsWith("[")) type = type.substring(1);
            if (pruneCandidate(type)) found.add(type);
        }
        for (var entry : pool.stringSection.getItems()) {
            String value = entry.getKey().toString();
            if (value.startsWith("com.tencent.") && value.indexOf('$') >= 0) {
                String type = "L" + value.replace('.', '/') + ";";
                if (pruneCandidate(type)) found.add(type);
            }
        }
        return found;
    }

    private static Set<String> unreachableFeatureClasses(ZipFile source) throws IOException {
        Map<String, Set<String>> edges = new HashMap<>();
        Set<String> required = new HashSet<>();
        for (ZipEntry entry : Collections.list(source.entries())) {
            if (!DEX.matcher(entry.getName()).matches()) continue;
            DexBackedDexFile dex = readDex(source, entry);
            DexPool shared = new DexPool(dex.getOpcodes());
            for (ClassDef original : dex.getClasses()) {
                if (removedWebClass(original.getType())) continue;
                ClassDef type = rewriteClass(original);
                if (pruneCandidate(type.getType())) {
                    DexPool single = new DexPool(dex.getOpcodes());
                    single.internClass(type);
                    edges.put(type.getType(), featureReferences(single));
                } else shared.internClass(type);
            }
            required.addAll(featureReferences(shared));
        }
        ArrayDeque<String> pending = new ArrayDeque<>(required);
        while (!pending.isEmpty()) {
            for (String target : edges.getOrDefault(pending.remove(), Set.of())) {
                if (required.add(target)) pending.add(target);
            }
        }
        edges.keySet().removeAll(required);
        return edges.keySet();
    }

    private static boolean featureDrawable(String path) {
        return path.startsWith("res/drawable/") && path.endsWith(".xml")
            && !path.equals("res/drawable/icon_ai_send.xml")
            && path.matches(".*/(?:ai|icon_ai_.*|icon_(?:custom_toolbar|settings_item|toolbar)_text_polish"
                + "|icon_(?:settings_item|setup|toolbar)_ai|icon_topbar_askai|icon_.*handwrite.*|icon_.*correction.*|icon_app_setting_pinyin)\\.xml");
    }

    private static byte[] removeDrawablePayloads(ZipFile apk, Set<String> removed) throws IOException {
        TableBlock table = new TableBlock();
        try (InputStream input = apk.getInputStream(apk.getEntry("resources.arsc"))) {
            table.readBytes(input);
        }
        for (ZipEntry file : Collections.list(apk.entries())) {
            String path = file.getName();
            if (!featureDrawable(path)) continue;
            String name = path.substring("res/drawable/".length(), path.length() - 4);
            for (var pkg : table) {
                var entries = pkg.getEntries("drawable", name);
                while (entries.hasNext()) {
                    var value = entries.next().getResValue();
                    if (value == null || value.getValueType() != ValueType.STRING
                            || !path.equals(value.getValueAsString())) continue;
                    value.setValueType(ValueType.COLOR_ARGB8);
                    value.setData(0);
                    removed.add(path);
                }
            }
        }
        table.refresh();
        return table.getBytes();
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) throw new IllegalArgumentException("Usage: StripFeatureDex INPUT.apk OUTPUT.apk");
        Path input = Path.of(args[0]).toAbsolutePath();
        Path output = Path.of(args[1]).toAbsolutePath();
        if (input.equals(output) || Files.exists(output)) throw new IllegalArgumentException("Choose a new output path");
        Path temporary = Files.createTempFile(output.getParent(), ".buwin-strip-", ".apk");
        int removedClasses = 0, removedAssets = 0, trimmedMethods = 0, removedAiClasses = 0;
        try {
            try (ZipFile source = new ZipFile(input.toFile());
                 ZipOutputStream target = new ZipOutputStream(Files.newOutputStream(temporary))) {
                Set<String> unreachable = unreachableFeatureClasses(source);
                Set<String> removedDrawables = new HashSet<>();
                byte[] resourceTable = removeDrawablePayloads(source, removedDrawables);
                for (ZipEntry entry : Collections.list(source.entries())) {
                    String name = entry.getName();
                    if (CompactPayloads.remove(name) || removedDrawables.contains(name)) { removedAssets++; continue; }
                    if (name.matches("(?i)META-INF/(?:MANIFEST\\.MF|[^/]+\\.(?:SF|RSA|DSA|EC))")) continue;
                    ZipEntry replacementEntry = new ZipEntry(name);
                    if (!DEX.matcher(name).matches() && !name.equals("resources.arsc")
                            && !(name.startsWith("res/") && name.endsWith(".xml"))
                            && entry.getMethod() == ZipEntry.STORED) {
                        replacementEntry.setMethod(ZipEntry.STORED);
                        replacementEntry.setSize(entry.getSize());
                        replacementEntry.setCrc(entry.getCrc());
                    }
                    if (name.equals("resources.arsc")) {
                        CRC32 crc = new CRC32();
                        crc.update(resourceTable);
                        replacementEntry.setMethod(ZipEntry.STORED);
                        replacementEntry.setSize(resourceTable.length);
                        replacementEntry.setCrc(crc.getValue());
                    }
                    target.putNextEntry(replacementEntry);
                    try (InputStream contents = source.getInputStream(entry)) {
                        if (name.equals("resources.arsc")) target.write(resourceTable);
                        else if (name.startsWith("res/") && name.endsWith(".xml"))
                            target.write(withoutWebLayout(name, contents.readAllBytes()));
                        else if (!DEX.matcher(name).matches()) contents.transferTo(target);
                        else {
                            DexBackedDexFile dex = DexBackedDexFile.fromInputStream(
                                Opcodes.getDefault(), new BufferedInputStream(contents));
                            DexPool pool = new DexPool(dex.getOpcodes());
                            for (ClassDef cls : dex.getClasses()) {
                                if (removedWebClass(cls.getType())) { removedClasses++; continue; }
                                if (unreachable.contains(cls.getType())) { removedAiClasses++; continue; }
                                ClassDef rewritten = rewriteClass(cls);
                                for (Method method : cls.getMethods())
                                    if (stripAiCode(stripWebCode(method)) != method) trimmedMethods++;
                                pool.internClass(rewritten);
                            }
                            MemoryDataStore store = new MemoryDataStore();
                            pool.writeTo(store);
                            byte[] data = store.getData();
                            for (var type : pool.typeSection.getItems()) {
                                String descriptor = type.getKey().toString().replaceFirst("^\\[+", "");
                                if (webType(descriptor) || removedWebClass(descriptor))
                                    throw new IllegalStateException("Remaining WebView type " + descriptor + " in " + name);
                            }
                            target.write(data);
                        }
                    }
                    target.closeEntry();
                }
            }
            if (removedClasses == 0 || trimmedMethods < 15 || removedAssets == 0)
                throw new IllegalStateException("Incomplete feature removal");
            Files.move(temporary, output);
            System.out.printf("Removed %d WebView classes, %d unreachable AI classes and %d assets, cut %d remaining method bodies%n",
                removedClasses, removedAiClasses, removedAssets, trimmedMethods);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
