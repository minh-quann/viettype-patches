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
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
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
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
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

    private static final List<String> EXTRA_REMOVED_FILES = List.of(
        "res/raw/model_16k_20210121_iter07.bin",
        "res/raw/configure_16k_20221221_online.json",
        "assets/assets/raw/src_setup_setupmain_videos_ime_app_board_banner_voice_no_limit.mp4",
        "assets/assets/raw/src_setup_setupmain_videos_ime_app_board_banner_voice_no_limit_dark.mp4",
        "assets/raw/src_setup_setupmain_videos_ime_app_board_banner_voice_no_limit.mp4",
        "assets/raw/src_setup_setupmain_videos_ime_app_board_banner_voice_no_limit_dark.mp4");

    private static void removeUnusedNativePayloads(ResourcePatchContext ctx) throws IOException {
        // The native engine configures its built-in dictionaries even in Vietnamese mode.
        // Removing them causes libwxhld wxime_config_dict to dereference a null dictionary.
        // Keep the original index and all dictionary files together.
        for (String extra : EXTRA_REMOVED_FILES) {
            try {
                ctx.delete(extra, null);
            } catch (Exception ignored) {}
        }
    }

    private static void stripUnusedAssetsAndModels(ResourcePatchContext ctx) {
        try {
            // Strip Chinese dictionary/model entries from index.json
            for (String configPath : Arrays.asList("assets/config/beta/index.json", "assets/config/dev/index.json")) {
                try {
                    File indexFile = ctx.get(configPath, true);
                    if (indexFile.isFile()) {
                        String json = new String(java.nio.file.Files.readAllBytes(indexFile.toPath()), StandardCharsets.UTF_8);
                        JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
                        JsonArray filtered = new JsonArray();
                        String parent = configPath.substring(0, configPath.lastIndexOf('/') + 1);
                        for (JsonElement el : arr) {
                            if (el.isJsonObject()) {
                                JsonElement nameEl = el.getAsJsonObject().get("name");
                                if (nameEl != null) {
                                    String fileName = parent + nameEl.getAsString();
                                    if (!CompactPayloads.remove(fileName)) {
                                        filtered.add(el);
                                    }
                                }
                            }
                        }
                        java.nio.file.Files.write(indexFile.toPath(), new Gson().toJson(filtered).getBytes(StandardCharsets.UTF_8));
                    }
                } catch (Throwable ignored) {}
            }
            // Strip handwriting models, Chinese dictionaries, and unused assets
            for (String path : ctx.listApkEntries("")) {
                if (CompactPayloads.remove(path) && !path.startsWith("res/")) {
                    try {
                        ctx.delete(path, null);
                    } catch (Throwable ignored) {}
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void patchNativeLibrariesFor16Kb(ResourcePatchContext ctx) {
        try {
            List<String> entries = ctx.listApkEntries("");
            for (String entry : entries) {
                if (entry.endsWith(".so")) {
                    try {
                        File so = ctx.get(entry, true);
                        if (so != null && so.isFile()) {
                            patchElfFor16Kb(so);
                        }
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {}
    }

    private static void patchElfFor16Kb(File soFile) {
        if (!soFile.isFile() || soFile.length() < 64) return;
        try (RandomAccessFile raf = new RandomAccessFile(soFile, "rw")) {
            byte[] magic = new byte[4];
            raf.readFully(magic);
            if (magic[0] != 0x7f || magic[1] != 'E' || magic[2] != 'L' || magic[3] != 'F') return;
            byte elfClass = raf.readByte();
            if (elfClass != 2) return; // 64-bit ELF only

            raf.seek(32);
            long e_phoff = Long.reverseBytes(raf.readLong());
            raf.seek(54);
            int e_phentsize = Short.reverseBytes(raf.readShort()) & 0xffff;
            raf.seek(56);
            int e_phnum = Short.reverseBytes(raf.readShort()) & 0xffff;

            for (int i = 0; i < e_phnum; i++) {
                long phOffset = e_phoff + (long) i * e_phentsize;
                raf.seek(phOffset);
                int p_type = Integer.reverseBytes(raf.readInt());
                if (p_type == 0x6474e552) { // PT_GNU_RELRO
                    raf.seek(phOffset);
                    raf.writeInt(0); // Set to PT_NULL
                }
            }
        } catch (Exception ignored) {}
    }

    public static final ResourcePatch vietnameseResources = PatchKt.resourcePatch(
        "Việt hóa BuWin Keyboard", "Dịch tài nguyên Android, nhãn bàn phím và bundle React Native sang tiếng Việt.", true, b -> {
            b.compatibleWith(target());
            b.execute(ctx -> {
                try {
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
                    removeUnusedNativePayloads(ctx);
                    stripUnusedAssetsAndModels(ctx);
                    copy(ctx, "native/arm64-v8a/libcompat16k.so", "lib/arm64-v8a/libcompat16k.so");
                    patchNativeLibrariesFor16Kb(ctx);
                    for (String bundle : Arrays.asList("feedback", "general", "setup", "platform"))
                        copy(ctx, "hermes/" + bundle + ".hbc", "assets/" + bundle + ".hbc");
                    try(Reader localized=new InputStreamReader(resource("localized/index.json"),StandardCharsets.UTF_8)){List<String> paths=new Gson().fromJson(localized,new TypeToken<List<String>>(){}.getType());for(String path:paths)copy(ctx,"localized/"+path,path);}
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

    private static final Set<String> UNWANTED_COMPONENTS = new HashSet<>(Arrays.asList(
        // Background & battery draining services
        "com.tencent.matrix.backtrace.WarmUpService",
        "com.kwai.koom.javaoom.monitor.analysis.HeapAnalysisService",
        "com.tencent.mm.sandbox.ExceptionMonitorMMService",
        "com.tencent.wetype.plugin.hld.service.ActivationGuideForegroundService",
        "com.tencent.wetype.plugin.hld.ui.filetransfer.FileTransferForegroundService",
        // Tinker update services
        "com.tencent.rfix.lib.engine.TinkerResultService",
        "com.tencent.tinker.lib.service.TinkerPatchForeService",
        "com.tencent.tinker.lib.service.TinkerPatchService",
        "com.tencent.tinker.lib.service.TinkerPatchService$InnerService",
        "com.tencent.tinker.lib.service.DefaultTinkerResultService",
        "com.tencent.wetype.HldTinkerResultService",
        // Push services & receivers
        "com.xiaomi.push.service.receivers.PingReceiver",
        "com.xiaomi.push.service.XMPushService",
        "com.xiaomi.push.service.XMJobService",
        "com.xiaomi.mipush.sdk.PushMessageHandler",
        "com.xiaomi.mipush.sdk.MessageHandleService",
        "com.tencent.wetype.push.mi.MiPushReceiver",
        "com.tencent.wetype.push.huawei.HwMessageService",
        "com.huawei.hms.support.api.push.PushMsgReceiver",
        "com.huawei.hms.support.api.push.PushReceiver",
        "com.huawei.hms.support.api.push.service.HmsMsgService",
        "com.huawei.hms.support.api.push.PushProvider",
        "com.huawei.hms.aaid.InitProvider",
        "com.huawei.agconnect.core.provider.AGConnectInitializeProvider",
        "com.huawei.agconnect.core.ServiceDiscovery",
        "com.tencent.wetype.push.honor.HonorPushService",
        "com.tencent.wetype.push.vivo.VivoPushMessageReceiver",
        "com.vivo.push.sdk.service.CommandClientService",
        "com.heytap.msp.push.service.CompatibleDataMessageCallbackService",
        "com.heytap.msp.push.service.DataMessageCallbackService",
        // Monitor & telemetry receivers & providers
        "com.tencent.rmonitor.natmem.NatMemReceiver",
        "com.tencent.mm.sandbox.ExceptionMonitorMMBroadcastReceiver",
        "io.sentry.android.core.SentryInitProvider",
        "io.sentry.android.core.SentryPerformanceProvider",
        "com.tencent.rmonitor.launch.AppLaunchMonitorInstaller",
        "com.tencent.upgrade.download.UpdateFileProvider",
        "com.tencent.wetype.plugin.hld.reactnative.activity.FeedbackChatActivity",
        "com.tencent.wetype.ipcinvoker.service.MainProcessIPCService",
        "com.tencent.wetype.ipcinvoker.service.HldProcessIPCService"
    ));

    private static void brandManifest(File file) throws Exception {
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
        for (String tag : Arrays.asList("application", "service", "activity")) {
            NodeList nodes = document.getElementsByTagName(tag);
            for (int i = 0; i < nodes.getLength(); i++) {
                Element node = (Element) nodes.item(i);
                String name = node.getAttribute("android:name");
                if (tag.equals("application") || name.endsWith("WxHldService") || name.endsWith("ImeMainSettingActivity"))
                    node.setAttribute("android:label", "BuWin Keyboard");
                if (name.endsWith("ImeMainSettingActivity"))
                    node.setAttribute("android:icon", "@mipmap/mipmap0003");
                if (name.endsWith("WeTypeHookLauncherActivity")) {
                    NodeList filters = node.getElementsByTagName("intent-filter");
                    for (int j = filters.getLength() - 1; j >= 0; j--) {
                        node.removeChild(filters.item(j));
                    }
                    node.setAttribute("android:exported", "false");
                }
            }
        }
        for (String tag : Arrays.asList("service", "receiver", "provider")) {
            NodeList nodes = document.getElementsByTagName(tag);
            for (int i = nodes.getLength() - 1; i >= 0; i--) {
                Element node = (Element) nodes.item(i);
                String name = node.getAttribute("android:name");
                if (name.endsWith("WxImeInterService")) {
                    node.setAttribute("android:exported", "false");
                } else if (UNWANTED_COMPONENTS.contains(name)) {
                    node.getParentNode().removeChild(node);
                }
            }
        }
        Element root = document.getDocumentElement();
        for (String perm : Arrays.asList("android.permission.READ_MEDIA_IMAGES", "android.permission.READ_EXTERNAL_STORAGE")) {
            Element p = document.createElement("uses-permission");
            p.setAttribute("android:name", perm);
            root.appendChild(p);
        }
        Element clipboardActivity = document.createElement("activity");
        clipboardActivity.setAttribute("android:name", "vn.honor.viettype.ClipboardPermissionActivity");
        clipboardActivity.setAttribute("android:exported", "false");
        clipboardActivity.setAttribute("android:label", "Ảnh chụp trong bảng tạm");
        document.getElementsByTagName("application").item(0).appendChild(clipboardActivity);
        Element voiceActivity = document.createElement("activity");
        voiceActivity.setAttribute("android:name", "vn.honor.viettype.VoicePermissionActivity");
        voiceActivity.setAttribute("android:exported", "false");
        voiceActivity.setAttribute("android:theme", "@android:style/Theme.Translucent.NoTitleBar");
        voiceActivity.setAttribute("android:label", "Quyền ghi âm giọng nói");
        document.getElementsByTagName("application").item(0).appendChild(voiceActivity);
        Element nativeSettings=document.createElement("activity");
        nativeSettings.setAttribute("android:name","vn.honor.viettype.NativeSettingsActivity");
        nativeSettings.setAttribute("android:exported","false");
        nativeSettings.setAttribute("android:label","Cài đặt bàn phím");
        nativeSettings.setAttribute("android:screenOrientation","unspecified");
        nativeSettings.setAttribute("android:configChanges","orientation|screenSize|keyboardHidden");
        document.getElementsByTagName("application").item(0).appendChild(nativeSettings);
        Element gpuProvider = document.createElement("provider");
        gpuProvider.setAttribute("android:name", "vn.honor.viettype.GlassGpuProvider");
        gpuProvider.setAttribute("android:authorities", "com.monet.inputmethod.hyper.buwin.gpu");
        gpuProvider.setAttribute("android:exported", "true");
        gpuProvider.setAttribute("android:process", ":hld");
        document.getElementsByTagName("application").item(0).appendChild(gpuProvider);
        Element queries = document.createElement("queries");
        Element intent = document.createElement("intent");
        Element action = document.createElement("action");
        action.setAttribute("android:name", "android.speech.RecognitionService");
        intent.appendChild(action); queries.appendChild(intent); root.appendChild(queries);
        TransformerFactory.newInstance().newTransformer().transform(new DOMSource(document), new StreamResult(file));
    }

    private static TableBlock loadTableBlock(InputStream data) throws IOException {
        try {
            for (java.lang.reflect.Method m : TableBlock.class.getMethods()) {
                if (m.getName().equals("load")) {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 1 && p[0] == InputStream.class) {
                        return (TableBlock) m.invoke(null, data);
                    }
                    if (p.length == 2 && p[0] == InputStream.class) {
                        return (TableBlock) m.invoke(null, data, null);
                    }
                }
            }
            TableBlock table = new TableBlock();
            for (java.lang.reflect.Method m : TableBlock.class.getMethods()) {
                if (m.getName().equals("readBytes")) {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 1 && p[0] == InputStream.class) {
                        m.invoke(table, data);
                        return table;
                    }
                    if (p.length == 2 && p[0] == InputStream.class) {
                        m.invoke(table, data, null);
                        return table;
                    }
                }
            }
            throw new IOException("Cannot find TableBlock load/readBytes method");
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable target = e.getTargetException();
            if (target instanceof IOException) throw (IOException) target;
            throw new IOException(target);
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    private static void translateModule(File module, Map<String, String> map) throws IOException {
        File temporary = new File(module.getParentFile(), module.getName() + ".viettype-tmp");
        int count = 0;
        try (ZipFile input = new ZipFile(module); ZipOutputStream output = new ZipOutputStream(new FileOutputStream(temporary))) {
            Enumeration<? extends ZipEntry> entries = input.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.startsWith("META-INF/") && (name.endsWith(".RSA") || name.endsWith(".SF") || name.endsWith(".DSA") || name.endsWith("MANIFEST.MF"))) continue;
                output.putNextEntry(new ZipEntry(name));
                try (InputStream data = input.getInputStream(entry)) {
                    if (name.equals("resources.arsc")) {
                        TableBlock table = loadTableBlock(data);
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
            @Override public Rewriter<com.android.tools.smali.dexlib2.iface.Method> getMethodRewriter(Rewriters rewriters) {
                return new MethodRewriter(rewriters) {
                    @Override public com.android.tools.smali.dexlib2.iface.Method rewrite(com.android.tools.smali.dexlib2.iface.Method method) {
                        com.android.tools.smali.dexlib2.iface.Method rewritten=super.rewrite(method);
                        if(method.getDefiningClass().equals("Lmiuiime/de1;") && method.getName().equals("<clinit>")) {
                            var body=new com.android.tools.smali.dexlib2.builder.MutableMethodImplementation(rewritten.getImplementation());
                            int inserted=0;
                            for(int i=body.getInstructions().size()-1;i>=0;i--){
                                Instruction instruction=body.getInstructions().get(i);
                                if(instruction.getOpcode()!=Opcode.SPUT_OBJECT || !(instruction instanceof ReferenceInstruction))continue;
                                String field=((ReferenceInstruction)instruction).getReference().toString();
                                if(!field.equals("Lmiuiime/de1;->a:Ljava/util/List;"))continue;
                                int register=((OneRegisterInstruction)instruction).getRegisterA();
                                var entry=new com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference(
                                    "Lmiuiime/BuwinGlassEntry;","keyColors",List.of("Ljava/util/List;"),"Ljava/util/List;");
                                body.addInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,register,1,entry));
                                body.addInstruction(i+1,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,register));
                                inserted++;
                            }
                            if(inserted!=1)throw new IllegalStateException("Keyboard color groups changed");
                            return new com.android.tools.smali.dexlib2.immutable.ImmutableMethod(method.getDefiningClass(),
                                method.getName(),method.getParameters(),method.getReturnType(),method.getAccessFlags(),
                                method.getAnnotations(),method.getHiddenApiRestrictions(),body);
                        }
                        boolean previewOpen = method.getDefiningClass().equals("Lmiuiime/he1;")
                            && method.getName().equals("P") && method.getParameterTypes().equals(List.of("Landroid/app/Activity;"));
                        boolean previewLayer = method.getDefiningClass().equals("Lmiuiime/mb;") && method.getName().equals("k");
                        if (previewOpen || previewLayer) {
                            var body = new com.android.tools.smali.dexlib2.builder.MutableMethodImplementation(rewritten.getImplementation());
                            var entry = new com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference(
                                "Lmiuiime/BuwinGlassEntry;", previewOpen ? "openPreview" : "previewBackdrop",
                                List.of(previewOpen ? "Landroid/app/Activity;" : "Ljava/lang/Object;"), "V");
                            int register = body.getRegisterCount() - 1;
                            if (previewOpen) {
                                body.addInstruction(0, new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc(
                                    Opcode.INVOKE_STATIC_RANGE, register, 1, entry));
                            } else {
                                for (Instruction instruction : body.getInstructions()) {
                                    if (instruction.getOpcode() == Opcode.CHECK_CAST
                                        && ((ReferenceInstruction) instruction).getReference().toString().equals("Lmiuiime/rt0;")) {
                                        register = ((OneRegisterInstruction) instruction).getRegisterA();
                                        break;
                                    }
                                }
                                for (int i = body.getInstructions().size() - 1; i >= 0; i--) {
                                    if (body.getInstructions().get(i).getOpcode() == Opcode.RETURN_OBJECT) {
                                        body.addInstruction(i, new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc(
                                            Opcode.INVOKE_STATIC_RANGE, register, 1, entry));
                                    }
                                }
                            }
                            return new com.android.tools.smali.dexlib2.immutable.ImmutableMethod(method.getDefiningClass(),
                                method.getName(), method.getParameters(), method.getReturnType(), method.getAccessFlags(),
                                method.getAnnotations(), method.getHiddenApiRestrictions(), body);
                        }
                        if (method.getDefiningClass().equals("Lmiuiime/hc0;") && method.getName().equals("e")) {
                            var body = new com.android.tools.smali.dexlib2.builder.MutableMethodImplementation(rewritten.getImplementation());
                            var entry = new com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference(
                                "Lmiuiime/BuwinGlassEntry;", "appearance", List.of("Ljava/lang/Object;"), "V");
                            int inserted = 0;
                            for (int i = body.getInstructions().size() - 1; i >= 0; i--) {
                                Instruction instruction = body.getInstructions().get(i);
                                if (!(instruction instanceof ReferenceInstruction)
                                    || !(((ReferenceInstruction) instruction).getReference() instanceof MethodReference)) continue;
                                MethodReference ref = (MethodReference) ((ReferenceInstruction) instruction).getReference();
                                if (!ref.getDefiningClass().equals("Lmiuiime/nd0;") || !ref.getName().equals("k")
                                    || ref.getParameterTypes().size() != 6) continue;
                                if (!(instruction instanceof com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction))
                                    throw new IllegalStateException("Unexpected embedded appearance toggle instruction");
                                int start = ((com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction) instruction).getStartRegister();
                                body.addInstruction(i, new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc(
                                    Opcode.INVOKE_STATIC_RANGE, start + 4, 1, entry));
                                inserted++;
                            }
                            if (inserted != 1) throw new IllegalStateException("Embedded appearance card changed");
                            return new com.android.tools.smali.dexlib2.immutable.ImmutableMethod(method.getDefiningClass(),
                                method.getName(), method.getParameters(), method.getReturnType(), method.getAccessFlags(),
                                method.getAnnotations(), method.getHiddenApiRestrictions(), body);
                        }
                        if (method.getDefiningClass().equals("Lmiuiime/ff1;") && method.getName().equals("a")
                            && method.getParameterTypes().size() == 6) {
                            var body = new com.android.tools.smali.dexlib2.builder.MutableMethodImplementation(rewritten.getImplementation());
                            var entry = new com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference(
                                "Lmiuiime/BuwinGlassEntry;", "bindMaterial", List.of("Landroid/view/View;"), "V");
                            int inserted = 0;
                            for (int i = body.getInstructions().size() - 1; i >= 0; i--) {
                                Instruction instruction = body.getInstructions().get(i);
                                if (!(instruction instanceof ReferenceInstruction)
                                    || !(((ReferenceInstruction) instruction).getReference() instanceof MethodReference)) continue;
                                MethodReference ref = (MethodReference) ((ReferenceInstruction) instruction).getReference();
                                if (!ref.getName().equals("setBackground")
                                    || !ref.getParameterTypes().equals(List.of("Landroid/graphics/drawable/Drawable;"))) continue;
                                int register;
                                if (instruction instanceof com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction)
                                    register = ((com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction) instruction).getRegisterC();
                                else if (instruction instanceof com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction)
                                    register = ((com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction) instruction).getStartRegister();
                                else throw new IllegalStateException("Unexpected WeType background instruction");
                                body.addInstruction(i + 1, new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc(
                                    Opcode.INVOKE_STATIC_RANGE, register, 1, entry));
                                inserted++;
                            }
                            if (inserted != 1) throw new IllegalStateException("WeType background carrier changed");
                            return new com.android.tools.smali.dexlib2.immutable.ImmutableMethod(method.getDefiningClass(),
                                method.getName(), method.getParameters(), method.getReturnType(), method.getAccessFlags(),
                                method.getAnnotations(), method.getHiddenApiRestrictions(), body);
                        }
                        if (method.getDefiningClass().equals("Lmiuiime/nd0;") && method.getName().equals("d")
                            && method.getParameterTypes().size() == 6) {
                            var body = new com.android.tools.smali.dexlib2.builder.MutableMethodImplementation(rewritten.getImplementation());
                            int p0 = body.getRegisterCount() - 6;
                            var prepareRef = new com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference(
                                "Lmiuiime/BuwinGlassEntry;", "prepareColorItem",
                                List.of("Ljava/lang/String;", "Ljava/lang/String;", "I", "Ljava/lang/Object;", "Ljava/lang/Object;"), "V");
                            body.addInstruction(0, new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc(
                                Opcode.INVOKE_STATIC_RANGE, p0, 5, prepareRef));

                            int inserted = 0;
                            for (int i = body.getInstructions().size() - 1; i >= 0; i--) {
                                Instruction instruction = body.getInstructions().get(i);
                                if (!(instruction instanceof ReferenceInstruction)
                                    || !(((ReferenceInstruction) instruction).getReference() instanceof MethodReference)) continue;
                                MethodReference ref = (MethodReference) ((ReferenceInstruction) instruction).getReference();
                                if (!ref.getDefiningClass().equals("Lmiuiime/wb;") || !ref.getName().equals("a")
                                    || ref.getParameterTypes().size() != 3) continue;

                                int modReg;
                                if (instruction instanceof com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction)
                                    modReg = ((com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction) instruction).getRegisterC();
                                else if (instruction instanceof com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction)
                                    modReg = ((com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction) instruction).getStartRegister();
                                else throw new IllegalStateException("Unexpected wb.a instruction");

                                var wrapRef = new com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference(
                                    "Lmiuiime/BuwinGlassEntry;", "wrapColorModifier",
                                    List.of("Ljava/lang/Object;"), "Ljava/lang/Object;");

                                body.addInstruction(i, new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c(
                                    Opcode.INVOKE_STATIC, 1, modReg, 0, 0, 0, 0, wrapRef));
                                body.addInstruction(i + 1, new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x(
                                    Opcode.MOVE_RESULT_OBJECT, modReg));
                                inserted++;
                            }
                            if (inserted != 1) throw new IllegalStateException("Embedded color item preview circle changed, inserted=" + inserted);
                            return new com.android.tools.smali.dexlib2.immutable.ImmutableMethod(method.getDefiningClass(),
                                method.getName(), method.getParameters(), method.getReturnType(), method.getAccessFlags(),
                                method.getAnnotations(), method.getHiddenApiRestrictions(), body);
                        }
                        if(!method.getDefiningClass().equals("Lmiuiime/fe1;")||!method.getName().equals("<init>")||method.getParameterTypes().size()!=4)return rewritten;
                        com.android.tools.smali.dexlib2.builder.MutableMethodImplementation body=new com.android.tools.smali.dexlib2.builder.MutableMethodImplementation(rewritten.getImplementation());
                        int registers=body.getRegisterCount();
                        body.addInstruction(0,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n(Opcode.CONST_4,registers-2,0));
                        body.addInstruction(1,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n(Opcode.CONST_4,registers-1,0));
                        return new com.android.tools.smali.dexlib2.immutable.ImmutableMethod(method.getDefiningClass(),method.getName(),method.getParameters(),method.getReturnType(),method.getAccessFlags(),method.getAnnotations(),method.getHiddenApiRestrictions(),body);
                    }
                };
            }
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
        var rewritten = rewriter.getDexFileRewriter().rewrite(original);
        if (original.getClasses().stream().noneMatch(cls -> cls.getType().equals("Lmiuiime/he1;"))) {
            DexPool.writeTo(store, rewritten);
        } else {
            DexPool pool = new DexPool(original.getOpcodes());
            for (var cls : rewritten.getClasses()) pool.internClass(cls);
            int bridgeClasses = 0;
            try (InputStream extension = new BufferedInputStream(resource("extensions/viettype.dex"))) {
                var dex = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), extension);
                for (var cls : dex.getClasses()) {
                    if (cls.getType().startsWith("Lmiuiime/")) {
                        pool.internClass(cls);
                        bridgeClasses++;
                    }
                }
            }
            if (bridgeClasses == 0) throw new IOException("Missing embedded glass settings bridge");
            pool.writeTo(store);
        }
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
            if (file.getName().contains("Qwerty")) remapQwerty(object);
            polishKeyboard(object);
            try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) { gson.toJson(object, writer); }
        }
    }

    @SuppressWarnings("unchecked")
    private static Object remapQwerty(Object value) {
        if (value instanceof String) {
            if (value.equals("dot")) return "buwin_emoji";
            if (value.equals("emoji")) return "buwin_unused_emoji";
            return value;
        }
        if (value instanceof List) {
            List<Object> list = (List<Object>) value;
            for (int i=0; i<list.size(); i++) list.set(i, remapQwerty(list.get(i)));
        } else if (value instanceof Map) {
            Map<String,Object> map = (Map<String,Object>) value;
            for (String key : new ArrayList<>(map.keySet())) map.put(key, remapQwerty(map.get(key)));
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    private static void polishKeyboard(Object value) {
        if (value instanceof List) { for (Object item : (List<?>) value) polishKeyboard(item); return; }
        if (!(value instanceof Map)) return;
        Map<String, Object> key = (Map<String, Object>) value;
        Object labelValue = key.get("mainText");
        if (labelValue instanceof List) {
            List<?> labels = (List<?>) labelValue;
            List<Number> sizes = new ArrayList<>();
            Object sizeValue = key.get("mainTextSize");
            List<?> widths = key.get("width") instanceof List ? (List<?>) key.get("width") : Collections.emptyList();
            List<?> oldSizes = sizeValue instanceof List ? (List<?>) sizeValue : Collections.emptyList();
            boolean translatedLabel = false;
            for (int i = 0; i < labels.size(); i++) {
                String label = String.valueOf(labels.get(i));
                float base = i < oldSizes.size() && oldSizes.get(i) instanceof Number ? ((Number)oldSizes.get(i)).floatValue() : 48f;
                if (label.length() > 1 && (label.indexOf(' ') >= 0 || !java.nio.charset.StandardCharsets.US_ASCII.newEncoder().canEncode(label))) {
                    translatedLabel = true;
                    float width = i < widths.size() && widths.get(i) instanceof Number ? ((Number)widths.get(i)).floatValue() : 130f;
                    float available = Math.max(20f, width - 28f);
                    base = Math.min(base * .85f, available / Math.max(1f, label.length() * .56f));
                    base = Math.max(20f, base);
                }
                sizes.add(Math.round(base));
            }
            if (translatedLabel) key.put("mainTextSize", sizes);
        }
        Object id = key.get("id");
        if (id instanceof List) {
            List<?> ids = (List<?>) id;
            int n = ids.size();
            if (ids.contains("enSwitch") || ids.contains("chSwitch")) {
                key.put("type", Collections.nCopies(n, 1));
                key.put("drawerType", Collections.nCopies(n, "normalType"));
                key.put("mainText", Collections.nCopies(n, "."));
                key.put("floatText", Collections.nCopies(n, ""));
                key.put("touchFunctionCode", Collections.nCopies(n, 0));
                key.put("clickFunctionCode", Collections.nCopies(n, 0));
                key.put("longClickable", Collections.nCopies(n, false));
                key.put("mainTextSize", Collections.nCopies(n, 60));
            }
            if (ids.contains("buwin_emoji")) {
                key.put("width", Collections.nCopies(n, 118));
                key.put("type", Collections.nCopies(n, 2));
                key.put("drawerType", Collections.nCopies(n, "imageType"));
                key.put("mainText", Collections.nCopies(n, ""));
                key.put("floatText", Collections.nCopies(n, ""));
                key.put("imgSrc", Collections.nCopies(n, "@drawable/icon_keys_emoji"));
                key.put("iconWidth", Collections.nCopies(n, 64));key.put("iconHeight", Collections.nCopies(n, 64));
                key.put("touchFunctionCode", Collections.nCopies(n, 0));
                key.put("clickFunctionCode", Collections.nCopies(n, 0));
                key.put("longClickable", Collections.nCopies(n, false));
                key.put("swipeable", Collections.nCopies(n, false));
            }
            if (ids.contains("buwin_unused_emoji")) {
                key.put("touchFunctionCode", Collections.nCopies(n, 0));
                key.put("clickFunctionCode", Collections.nCopies(n, 0));
                key.put("longClickable", Collections.nCopies(n, false));
                key.put("isVisible", Collections.nCopies(n, false));
                key.put("width", Collections.nCopies(n, 0));
                key.put("mergeWidth", Collections.nCopies(n, 0));
            }
            if (ids.contains("enter")) {
                Object formulas=key.get("alignFormula");if(formulas instanceof List){List<Object> adjusted=new ArrayList<>();for(Object formula:(List<?>)formulas)adjusted.add(String.valueOf(formula).replace("2*baseKeyWidth+2*lineGap","1.8*baseKeyWidth+2*lineGap"));key.put("alignFormula",adjusted);}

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

    private static void translateNativePhraseLabels(BytecodePatchContext ctx) {
        Map<String,String> labels;
        try(Reader reader=new InputStreamReader(resource("viettype/translations.json"),StandardCharsets.UTF_8)){
            labels=new Gson().fromJson(reader,new TypeToken<Map<String,String>>(){}.getType());
        }catch(IOException e){throw new IllegalStateException(e);}
        List<String> classes=new ArrayList<>();ctx.classDefForEach(c->{if(c.getType().startsWith("Lcom/tencent/wetype/plugin/hld/customphrase/")||c.getType().startsWith("Lcom/tencent/wetype/plugin/hld/translatingwhilewriting/")||c.getType().startsWith("Lcom/tencent/wetype/plugin/hld/sms/")||c.getType().equals("Lcom/tencent/wetype/plugin/hld/utils/n1;")||c.getType().equals("Lcom/tencent/wetype/plugin/hld/candidate/q;")||c.getType().equals("Lcom/tencent/wetype/plugin/hld/candidate/f0;"))classes.add(c.getType());return Unit.INSTANCE;});
        for(String type:classes)for(MutableMethod method:ctx.mutableClassDefBy(type).getMethods()){
            if(method.getImplementation()==null)continue;
            for(int i=method.getImplementation().getInstructions().size()-1;i>=0;i--){Instruction ins=method.getImplementation().getInstructions().get(i);
                if(ins.getOpcode()!=Opcode.CONST_STRING&&ins.getOpcode()!=Opcode.CONST_STRING_JUMBO)continue;
                String source=((StringReference)((ReferenceInstruction)ins).getReference()).getString(),value=labels.get(source);
                if(value==null||value.equals(source)||source.chars().noneMatch(c->c>=0x3400&&c<=0x9fff))continue;
                int reg=((OneRegisterInstruction)ins).getRegisterA();insert(method,i+1,"const-string v"+reg+", "+new Gson().toJson(value));
            }
        }
    }

    private static void insert(MutableMethod method, int index, String code) {
        InstructionExtensions.INSTANCE.addInstructions(method, index, code);
    }

    private static void gate(MutableMethod m, String call) {
        int locals = m.getImplementation().getRegisterCount() - 1 - m.getParameterTypes().size();
        if (locals < 1) throw new IllegalStateException("No scratch register: " + m.getName());
        insert(m, 0, call + "\nmove-result v0\nif-eqz v0, :viettype_original\nreturn-void\n:viettype_original\nnop");
    }

    private static void closeActivity(BytecodePatchContext ctx, String type, String parent) {
        insert(method(ctx,type,"onCreate","Landroid/os/Bundle;"),0,
            "invoke-super/range {p0 .. p1}, " + parent + "->onCreate(Landroid/os/Bundle;)V\n"
            + "invoke-virtual/range {p0 .. p0}, Landroid/app/Activity;->finish()V\nreturn-void");
    }

    private static void filterToolResults(MutableMethod method, String hook) {
        for (int i = method.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
            Instruction instruction = method.getImplementation().getInstructions().get(i);
            if (instruction.getOpcode() != Opcode.RETURN_OBJECT) continue;
            int register = ((OneRegisterInstruction) instruction).getRegisterA();
            replaceToolReturn(method,i,register,"invoke-static/range {v" + register + " .. v" + register + "}, "
                + "Lvn/honor/viettype/ToolGrid;->" + hook);
        }
    }

    private static void replaceToolReturn(MutableMethod method, int index, int register, String hook) {
        // Retain any branch labels on the original return site.
        method.getImplementation().replaceInstruction(index,
            new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x(Opcode.NOP));
        insert(method,index+1,hook + "\nreturn-object v" + register);
    }

    private static void removeAiAndWebView(BytecodePatchContext ctx) {
        String host = "Lcom/tencent/wetype/plugin/hld/";
        MutableMethod webViewInit = method(ctx, "Lcom/tencent/wetype/HldApplicationLike;",
            "initPieWebView", "Ljava/lang/String;");
        insert(webViewInit, 0, "sget p0, Landroid/os/Build$VERSION;->SDK_INT:I\n"
            + "const/16 p1, 0x1c\nif-lt p0, p1, :buwin_webview_disabled\n"
            + "invoke-static {}, Landroid/webkit/WebView;->disableWebView()V\n"
            + ":buwin_webview_disabled\nreturn-void");
        insert(method(ctx, host + "keyboard/n;", "M0"), 0, "return-void");
        insert(method(ctx, host + "aichat/b;", "d"), 0, "return-void");
        MutableMethod assetsProbe = method(ctx,host + "model/k1$k;","a");
        for (int i = assetsProbe.getImplementation().getInstructions().size()-1; i >= 0; i--) {
            Instruction instruction = assetsProbe.getImplementation().getInstructions().get(i);
            if (!(instruction instanceof ReferenceInstruction)
                || !(((ReferenceInstruction)instruction).getReference() instanceof StringReference)
                || !((StringReference)((ReferenceInstruction)instruction).getReference()).getString().equals("swbd86.bin")) continue;
            int register = ((OneRegisterInstruction)instruction).getRegisterA();
            insert(assetsProbe,i+1,"const-string v" + register + ", \"bwen.bin\"");
        }
        MutableMethod javascript = method(ctx,"Lj5/n;","c","Ljava/lang/String;","Ljava/lang/String;","Landroid/content/Context;");
        insert(javascript,0,"invoke-static/range {p3 .. p3}, Lj5/m;->F(Landroid/content/Context;)V\n"
            + "invoke-static {}, Lcom/facebook/hermes/reactexecutor/HermesExecutor;->a()V\n"
            + "new-instance v0, Lcom/facebook/hermes/reactexecutor/a;\n"
            + "invoke-direct {v0}, Lcom/facebook/hermes/reactexecutor/a;-><init>()V\nreturn-object v0");
        String base = "Lcom/tencent/mm/ui/f;";
        String chat = host + "aichat/activity/AiChatActivity;";
        for (String activity : Arrays.asList(chat, host + "ui/HldWebViewUI;",
            host + "ui/feedback/HldFeedbackUI;", host + "ui/feedback/HldFeedbackScaleImageUI;"))
            closeActivity(ctx,activity,base);
        closeActivity(ctx,"Lcom/tencent/upgrade/ui/UpgradeActiveActivity;","Landroid/app/Activity;");
        closeActivity(ctx,"Lcom/tencent/upgrade/ui/UpgradeDialogActivity;","Landroid/app/Activity;");
        for (String lifecycle : Arrays.asList("onResume","onPause","onDestroy"))
            insert(method(ctx,chat,lifecycle),0,"invoke-super/range {p0 .. p0}, " + base + "->" + lifecycle + "()V\nreturn-void");

        // Suppress AI chat & assistant feature flags
        for (String aiBool : Arrays.asList("q", "u", "v", "w", "x")) {
            suppressMethod(ctx, host + "ai/f;", aiBool, "const/4 v0, 0x0\nreturn v0");
        }

        // Suppress Chinese cloud predictive input (open_cloud_input)
        suppressMethod(ctx, host + "feature/a;", "L1", "const/4 v0, 0x0\nreturn v0");

        // Privacy consent auto-agreed to prevent initial dialog blocking settings
        insert(method(ctx, host + "utils/a3;", "D0"), 0, "const/4 v0, 0x1\nreturn v0");

        // Suppress update checks & Shiply update manager
        suppressMethod(ctx, host + "upgrade/shiply/n;", "q", "return-void", "Z", host + "upgrade/shiply/n$a;");
        suppressMethod(ctx, host + "upgrade/shiply/n;", "N", "return-void", "Landroid/content/Context;");
        suppressMethod(ctx, host + "upgrade/shiply/n;", "O", "return-void", "Landroid/content/Context;");

        for (String setting : Arrays.asList("X1","f2","o2","p2","k2","l2","S1","r1","Y"))
            insert(method(ctx,host + "utils/a3;",setting),0,"const/4 v0, 0x0\nreturn v0");
        insert(method(ctx,host + "utils/r2;","A"),0,"const/4 v0, 0x0\nreturn v0");
        insert(method(ctx,host + "model/h1;","OnCloudCorrectResult",
            "Lcom/tencent/wxhld/info/CloudTextCorrectCandidate;"),0,"return-void");
        insert(method(ctx,host + "utils/a3;","K","Z"),0,"const/16 v0, 0x64\nreturn v0");
        insert(method(ctx,host + "utils/a3;","F2","I"),0,
            "const/4 v0, 0x2\nif-eq p1, v0, :buwin_check_manage\nconst/4 v0, 0x1\nreturn v0\n:buwin_check_manage\nconst/16 v0, 0x40\nif-eq p1, v0, :buwin_disable_kb\nconst/4 v0, 0x1\nreturn v0\n:buwin_disable_kb\nconst/4 v0, 0x0\nreturn v0");
        MutableMethod keyboardSwitch = method(ctx,host + "model/n0;","a3","I","Landroid/os/Bundle;",
            "Z","Z",host + "model/v0;");
        insert(keyboardSwitch,0,"move/from16 v0, p1\nif-ltz v0, :buwin_keep_layout\nconst/16 v1, 0x8\n"
            + "if-lt v0, v1, :buwin_latin_layout\nconst/16 v1, 0x6b\nif-eq v0, v1, :buwin_latin_layout\n"
            + "const/16 v1, 0x6c\nif-eq v0, v1, :buwin_latin_layout\nconst/16 v1, 0x67\n"
            + "if-ne v0, v1, :buwin_keep_layout\nconst/16 v0, 0x66\nmove/16 p1, v0\ngoto :buwin_keep_layout\n"
            + ":buwin_latin_layout\nconst/16 v0, 0x64\nmove/16 p1, v0\n:buwin_keep_layout\nnop");
        insert(method(ctx,host + "utils/r2;","R"),0,"const/4 v0, 0x0\nreturn v0");
        insert(method(ctx,host + "aichat/b;","i",host + "aichat/b$a;"),0,"return-void");
        insert(method(ctx,host + "model/h1;","K3","Lcom/tencent/wxhld/info/CloudLLMSearchParam;","Lbo/l;"),0,"return-void");
        String config = "Lcom/tencent/wetype/pb/ImeLocalCustomToolbarConfigOuterClass$ImeLocalCustomToolbarConfig;";
        MutableMethod savedToolbar = method(ctx,host + "utils/a3;","N");
        for (int index = savedToolbar.getImplementation().getInstructions().size() - 1; index >= 0; index--) {
            Instruction instruction = savedToolbar.getImplementation().getInstructions().get(index);
            if (instruction.getOpcode() != Opcode.RETURN_OBJECT) continue;
            int register = ((OneRegisterInstruction) instruction).getRegisterA();
            replaceToolReturn(savedToolbar,index,register,"invoke-static/range {v" + register + " .. v" + register + "}, "
                + "Lvn/honor/viettype/ToolGrid;->filterAiToolbarConfig(Ljava/lang/Object;)Ljava/lang/Object;\n"
                + "move-result-object v" + register + "\ncheck-cast v" + register + ", " + config);
        }
        MutableClass askAiSetting = ctx.mutableClassDefBy(
            host + "model/migration/rules/config_fields/main_setting/fileds/x;");
        for (MutableMethod getter : askAiSetting.getMethods()) {
            if (getter.getParameterTypes().isEmpty() && getter.getReturnType().equals("Ljava/lang/Boolean;"))
                insert(getter,0,"sget-object v0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;\nreturn-object v0");
        }
        filterToolResults(method(ctx,host + "settings/a;","a"),"removeAiTools(Ljava/util/List;)V");
        filterToolResults(method(ctx,host + "view/settingkeyboard/S10SettingCustomToolbarView;","t"),"removeAiTools(Ljava/util/List;)V");
        filterToolResults(method(ctx,host + "toolbar/a$a;","c","Z","Z"),"removeAiToolbarItems(Ljava/lang/Object;)V");
        insert(method(ctx,host + "keyboard/S35RequestAIKeyboard;","a2"),0,"return-void");
        insert(method(ctx,host + "ai/f;","O","Landroid/os/Bundle;"),0,"return-void");
        insert(method(ctx,host + "ai/f;","P","Z","Landroid/os/Bundle;"),0,"return-void");
        insert(method(ctx,host + "settings/b;","v","Ljava/lang/String;","[B","Z"),0,"return-void");
        insert(method(ctx,host + "settings/b;","q","Ljava/lang/String;","Lrl/b$a;","Lbo/a;","Lbo/a;"),0,"return-void");
    }

    private static void suppressMethod(BytecodePatchContext ctx, String type, String name, String code, String... parameters) {
        try {
            MutableClass cls = ctx.mutableClassDefBy(type);
            if (cls == null) return;
            for (MutableMethod m : cls.getMethods()) {
                if (!m.getName().equals(name)) continue;
                List<String> types = new ArrayList<>();
                for (CharSequence p : m.getParameterTypes()) types.add(p.toString());
                if (types.equals(Arrays.asList(parameters))) {
                    // Guard: "return-void" stubs must only patch void methods, else the verifier rejects the class
                    boolean voidStub = code.startsWith("return-void");
                    if (voidStub != m.getReturnType().equals("V")) return;
                    if (m.getImplementation() != null) {
                        insert(m, 0, code);
                        System.out.println("VietType: neutralized " + type + "->" + name);
                    }
                    return;
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void suppressBackgroundTelemetryAndMonitors(BytecodePatchContext ctx) {
        // Suppress Tencent Matrix profiler & BatteryCanary background tasks
        suppressMethod(ctx, "Lcom/tencent/wetype/MatrixBoot;", "initMatrix", "return-void", "Landroid/app/Application;");

        // Suppress WeType network telemetry and traffic monitor
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/report/k0;", "c", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/report/k0;", "a", "return-void");

        // Suppress Tencent RMonitor & Bugly profilers
        suppressMethod(ctx, "Lcom/tencent/rmonitor/launch/AppLaunchMonitorInstaller;", "onCreate", "const/4 v0, 0x1\nreturn v0");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/launch/AppLaunchMonitorInstaller;", "install", "return-void", "Landroid/content/Context;");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/natmem/NatMemReceiver;", "onReceive", "return-void", "Landroid/content/Context;", "Landroid/content/Intent;");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/RMonitorProxy;", "startMonitors", "return-void", "Ljava/util/List;");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/RMonitorProxy;", "isInitOk", "const/4 v0, 0x0\nreturn v0");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/RMonitor;", "startMonitors", "return-void", "Ljava/util/List;");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/RMonitor;", "startMonitors", "return-void", "[I");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/RMonitor;", "startMonitor", "return-void", "Ljava/lang/String;");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/RMonitor;", "isInitOk", "const/4 v0, 0x0\nreturn v0");
        suppressMethod(ctx, "Lcom/tencent/rmonitor/sla/AttaReportImpl;", "report", "return-void", "Ljava/lang/String;", "Ljava/lang/String;");
        suppressMethod(ctx, "Lcom/tencent/wetap/business/WetapBusinessApi;", "report_batch", "return-void", "[Ljava/lang/String;");
        suppressMethod(ctx, "Lcom/tencent/wetap/business/WetapBusinessApi;", "report_instant", "return-void", "Ljava/lang/String;", "Ljava/lang/String;");
        suppressMethod(ctx, "Lcom/tencent/wetap/business/WetapBusinessApi;", "report_single", "return-void", "Ljava/lang/String;", "Ljava/lang/String;");
        suppressMethod(ctx, "Lcom/tencent/wetap/business/WetapBusinessApi;", "net_start_auto_report_cache", "return-void");
        suppressMethod(ctx, "Lcom/tencent/bugly/battery/BatteryMetricMonitor;", "start", "return-void");
        suppressMethod(ctx, "Lcom/tencent/bugly/traffic/TrafficMonitor;", "start", "return-void");
        suppressMethod(ctx, "Lcom/tencent/bugly/traffic/TrafficMonitor;", "saveAndReportTrafficInfo", "return-void", "Z");

        // Suppress push alarms and receivers
        suppressMethod(ctx, "Lcom/xiaomi/push/service/receivers/PingReceiver;", "onReceive", "return-void", "Landroid/content/Context;", "Landroid/content/Intent;");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/mi/MiPushReceiver;", "onReceivePassThroughMessage", "return-void", "Landroid/content/Context;", "Lcom/xiaomi/mipush/sdk/MiPushMessage;");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/mi/MiPushReceiver;", "onNotificationMessageArrived", "return-void", "Landroid/content/Context;", "Lcom/xiaomi/mipush/sdk/MiPushMessage;");
        suppressMethod(ctx, "Lcom/huawei/hms/support/api/push/PushReceiver;", "onReceive", "return-void", "Landroid/content/Context;", "Landroid/content/Intent;");

        // Ensure WxImeInterService immediately stops self instead of lingering in the background
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/WxImeInterService;", "onStartCommand",
            "invoke-virtual {p0}, Landroid/app/Service;->stopSelf()V\nconst/4 v0, 0x2\nreturn v0",
            "Landroid/content/Intent;", "I", "I");

        // Suppress BackgroundKiller (stops self-killing the main process which causes constant restart respawns and CPU battery spikes)
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/utils/d;", "a", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/utils/WxImeUtil;", "J1", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/utils/WxImeUtil;", "L1", "return-void", "I");

        // Suppress restartKbInHide & background IPC restarts
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/WxHldService$a;", "h", "return-void", "Z", "Z", "Lbo/a;", "Lbo/a;");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/WxHldService$a;", "i", "return-void", "Lcom/tencent/wetype/plugin/hld/WxHldService$a;", "Z", "Z", "Lbo/a;", "Lbo/a;", "I", "Ljava/lang/Object;");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/WxHldService;", "f1", "return-void", "Z");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/WxHldService$j0;", "invokeSuspend", "sget-object v0, Lsn/d0;->a:Lsn/d0;\nreturn-object v0", "Ljava/lang/Object;");

        // Suppress Resource Center & dictionary online checks
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/rescenter/u;", "S", "const/4 v0, 0x0\nreturn v0");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/rescenter/u;", "Z", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/rescenter/u;", "d0", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/rescenter/u;", "n0", "return-void", "J");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/rescenter/f;", "e", "return-void");

        // Suppress Tinker Patch Manager ("WxIme.PatchMgr") background checks
        suppressMethod(ctx, "Lbl/d;", "c", "return-void", "Z");
        suppressMethod(ctx, "Lbl/d;", "g", "return-void");
        suppressMethod(ctx, "Lbl/d;", "h", "return-void");

        // Suppress ROM Push Dispatcher and vendor SDK registrations
        suppressMethod(ctx, "Lfm/a;", "c", "const/4 v0, 0x0\nreturn-object v0", "Landroid/content/Context;");
        suppressMethod(ctx, "Lfm/a;", "d", "const/4 v0, 0x0\nreturn-object v0", "Landroid/content/Context;");
        suppressMethod(ctx, "Lfm/a;", "e", "return-void", "Landroid/content/Context;", "Ljava/lang/String;", "J", "Lhm/a;");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/honor/a;", "a", "return-void", "Landroid/content/Context;", "Ljava/lang/String;", "J");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/honor/a;", "f", "const/4 v0, 0x0\nreturn v0", "Ljava/lang/String;", "J");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/huawei/a;", "a", "return-void", "Landroid/content/Context;", "Ljava/lang/String;", "J");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/huawei/a;", "f", "const/4 v0, 0x0\nreturn-object v0");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/mi/a;", "a", "return-void", "Landroid/content/Context;", "Ljava/lang/String;", "J");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/mi/a;", "f", "const/4 v0, 0x0\nreturn-object v0");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/vivo/b;", "a", "return-void", "Landroid/content/Context;", "Ljava/lang/String;", "J");
        suppressMethod(ctx, "Lcom/tencent/wetype/push/vivo/b;", "f", "const/4 v0, 0x0\nreturn v0", "Ljava/lang/String;", "J");

        // Suppress handwriting engine background processing
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/handwrite/b;", "s", "return-void");

        // Suppress Halley cloud network telemetry & reporting
        suppressMethod(ctx, "Lra/c;", "run", "return-void");
        suppressMethod(ctx, "Lma/a;", "a", "const/4 v0, 0x0\nreturn v0", "[B", "I", "Z", "Ljava/lang/Object;", "Lcom/tencent/halley/common/c/b$a;", "I");

        // Suppress Bugly CrashReport background network upload
        suppressMethod(ctx, "Lcom/tencent/feedback/eup/CrashReport;", "initCrashReport", "return-void", "Landroid/content/Context;", "Ljava/lang/String;", "Z");
        suppressMethod(ctx, "Lcom/tencent/feedback/eup/CrashReport;", "initCrashReport", "return-void", "Landroid/content/Context;", "Ljava/lang/String;", "Z", "Lcom/tencent/feedback/eup/c;");
        suppressMethod(ctx, "Lcom/tencent/feedback/eup/CrashReport;", "initCrashReport", "return-void", "Landroid/content/Context;", "Ljava/lang/String;", "Z", "Lcom/tencent/feedback/eup/c;", "J");

        // Suppress WetapBusinessApi background cloud sync, telemetry, ABTest, remote cmd & feature polling
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/q;", "N", "return-void", "Landroid/content/Context;", "Z");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/q;", "V", "return-void", "Ljava/lang/String;", "Ljava/lang/String;", "Z");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/q;", "W", "return-void", "[Ljava/lang/String;", "Z");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/q;", "Z", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/q;", "e0", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/q;", "f0", "const/4 v0, 0x0\nreturn v0");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/q;", "F", "return-void");

        // Suppress background usage & session reporters
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/report/e0;", "onWindowShown", "return-void", "Lcom/tencent/wetype/plugin/hld/j;");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/report/e0;", "onWindowHidden", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/report/e0;", "onFinishInput", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/report/e0;", "v1", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/report/e0;", "w1", "return-void", "J");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/model/report/e0;", "x1", "return-void");

        // Suppress performance telemetry & ANR/frame monitors
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/performance/d;", "onWindowShown", "return-void", "Lcom/tencent/wetype/plugin/hld/j;");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/performance/d;", "A", "return-void", "Ljava/lang/String;", "Ljava/lang/String;", "I", "Z", "Z");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/performance/d;", "D", "return-void", "Z");
        for (String m : Arrays.asList("c", "d", "e", "t", "u", "v", "w", "y", "z")) {
            suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/performance/d;", m, "return-void");
        }

        // Suppress ABTest background network fetch
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/abtest/g;", "onWindowShown", "return-void", "Lcom/tencent/wetype/plugin/hld/j;");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/abtest/g;", "onWindowHidden", "return-void");
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/abtest/g;", "k0", "return-void", "I");
        for (String m : Arrays.asList("c", "d", "g0", "h0", "i0", "j0", "m0", "n0", "o0", "p0", "q0", "t0")) {
            suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/abtest/g;", m, "return-void");
        }

        // Suppress remote command & feature config background polling
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/cmd/l;", "onWindowShown", "return-void", "Lcom/tencent/wetype/plugin/hld/j;");
        for (String m : Arrays.asList("c", "j", "l")) {
            suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/cmd/l;", m, "return-void", "Z");
        }
        for (String m : Arrays.asList("d", "e", "f", "m", "q", "r", "s", "t")) {
            suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/cmd/l;", m, "return-void");
        }
        suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/feature/j;", "onWindowShown", "return-void", "Lcom/tencent/wetype/plugin/hld/j;");
        for (String m : Arrays.asList("g", "k", "m")) {
            suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/feature/j;", m, "return-void", "Z", "Z");
        }
        for (String m : Arrays.asList("c", "d", "e", "f", "u", "w", "x", "y", "z", "A", "B", "D", "E", "F", "G")) {
            suppressMethod(ctx, "Lcom/tencent/wetype/plugin/hld/feature/j;", m, "return-void");
        }

        // Suppress RMonitor / Bugly FPS & Matrix lifecycle background threads
        for (String m : Arrays.asList("createSubThread", "tryFetchDataDelay", "onForeground", "onBackground")) {
            suppressMethod(ctx, "Lcom/tencent/bugly/impl/FPSCallbackWrapper;", m, "return-void");
        }
        for (String m : Arrays.asList("runInMonitorThread", "runInLogThread", "runInDumpThread")) {
            suppressMethod(ctx, "Lcom/tencent/bugly/common/thread/ThreadManager$Companion;", m, "return-void", "Ljava/lang/Runnable;", "J");
        }
        suppressMethod(ctx, "Lcom/tencent/matrix/lifecycle/MatrixLifecycleThread;", "checkTimeout", "return-void", "Ljava/util/concurrent/ConcurrentHashMap;");
    }

    public static final ResourcePatch compactKeyboard = PatchKt.resourcePatch(
        "Thu gọn dữ liệu bàn phím", "Bỏ model viết tay, từ điển tiếng Trung và tài nguyên không dùng.", true, b -> {
            b.compatibleWith(target());
            b.dependsOn(vietnameseResources);
            b.execute(ctx -> {
                stripUnusedAssetsAndModels(ctx);
                return Unit.INSTANCE;
            });
            return Unit.INSTANCE;
        });

    public static final BytecodePatch vietnameseInput = PatchKt.bytecodePatch(
        "Telex và gợi ý tiếng Việt", "Bộ gõ Telex, chuyển VI/EN và gợi ý từ tiếng Việt cục bộ; giữ giao diện kính lỏng.", true, b -> {
            b.compatibleWith(target()); b.dependsOn(compactKeyboard);
            b.extendWith(() -> resource("extensions/viettype.dex"));
            b.execute(ctx -> {
                removeAiAndWebView(ctx);
                suppressBackgroundTelemetryAndMonitors(ctx);
                String keyListener = "Lcom/tencent/wetype/plugin/hld/key/d;";
                String candidate = "Lcom/tencent/wetype/plugin/hld/candidate/ImeCandidateView;";

                // A single Vietnamese producer owns both candidate update routes.
                gate(method(ctx,candidate,"x","Ljava/util/ArrayList;","I","Z","Z"),"invoke-static/range {p0 .. p0}, " + EXT + "->onHostCandidates(Ljava/lang/Object;)Z");
                gate(method(ctx,candidate,"f","Ljava/util/ArrayList;","Lcom/tencent/wetype/plugin/hld/candidate/t0;","Ljava/util/ArrayList;","Lcom/tencent/wetype/plugin/hld/candidate/r;"),"invoke-static/range {p0 .. p0}, " + EXT + "->onHostCandidates(Ljava/lang/Object;)Z");
                gate(method(ctx,candidate,"h","Ljava/util/List;","Lcom/tencent/wetype/plugin/hld/candidate/t0;","Z","Lcom/tencent/wxhld/info/CloudTextRecommendPosition;"),"invoke-static/range {p0 .. p0}, " + EXT + "->onHostCandidates(Ljava/lang/Object;)Z");
                gate(method(ctx,candidate,"p1","Ljava/lang/CharSequence;"),"invoke-static {}, " + EXT + "->active()Z");
                gate(method(ctx,candidate,"q","[Lcom/tencent/wxhld/info/PendingInput;","Ljava/lang/CharSequence;","I","Z","Z"),"invoke-static {}, " + EXT + "->active()Z");
                gate(method(ctx,candidate,"y0"),"invoke-static {}, " + EXT + "->onHostCandidateClear()Z");
                MutableMethod toolbarTouch=method(ctx,candidate,"dispatchTouchEvent","Landroid/view/MotionEvent;");
                insert(toolbarTouch,0,"invoke-static/range {p0 .. p1}, Lvn/honor/viettype/ToolbarSwipe;->touch(Landroid/view/View;Landroid/view/MotionEvent;)Z\nmove-result v0\nif-eqz v0, :buwin_toolbar_native\nconst/4 v0, 0x1\nreturn v0\n:buwin_toolbar_native\nnop");
                MutableMethod spaceTouch=method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/n;","onTouch","Landroid/view/View;","Landroid/view/MotionEvent;");
                insert(spaceTouch,0,"invoke-static/range {p0 .. p2}, Lvn/honor/viettype/KeyGestures;->touch(Ljava/lang/Object;Landroid/view/View;Landroid/view/MotionEvent;)Z\nmove-result v0\nif-eqz v0, :buwin_normal_touch\nreturn v0\n:buwin_normal_touch\nnop");
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/n;","draw","Landroid/graphics/Canvas;"),0,
                    "invoke-static/range {p0 .. p0}, Lvn/honor/viettype/NativeKeys;->update(Ljava/lang/Object;)V");
                MutableMethod keyboardLoaded=method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/n;","M1","Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/bean/KeyboardData;");
                for(int j=keyboardLoaded.getImplementation().getInstructions().size()-1;j>=0;j--)if(keyboardLoaded.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)
                    insert(keyboardLoaded,j,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/NativeKeys;->reset(Ljava/lang/Object;)V");
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/j;","r0","Landroid/content/Context;","Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/n;"),0,
                    "invoke-static/range {p0 .. p0}, Lvn/honor/viettype/PopupSkin;->captureKey(Ljava/lang/Object;)V");
                MutableMethod popupCorner=method(ctx,"Lcom/tencent/wetype/plugin/hld/floatview/f;","h");
                for(int j=popupCorner.getImplementation().getInstructions().size()-1;j>=0;j--)if(popupCorner.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN){int reg=((OneRegisterInstruction)popupCorner.getImplementation().getInstructions().get(j)).getRegisterA();insert(popupCorner,j,"invoke-static/range {v"+reg+" .. v"+reg+"}, Lvn/honor/viettype/PopupSkin;->corner(F)F\nmove-result v"+reg);}
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/floatview/o;","setConnectAnchor","Z"),0,
                    "invoke-static/range {p0 .. p1}, Lvn/honor/viettype/PopupSkin;->connected(Ljava/lang/Object;Z)Z\nmove-result p1");
                MutableMethod nativeHit=method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/j;","o0","I","I");
                insert(nativeHit,0,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/NativeKeys;->ownedEmoji(Ljava/lang/Object;)Z\nmove-result v0\nif-eqz v0, :buwin_native_hit\nconst/4 v0, 0x0\nreturn v0\n:buwin_native_hit\nnop");
                MutableMethod settingsCreate=method(ctx,"Lcom/tencent/wetype/plugin/hld/reactnative/activity/c;","onCreate","Landroid/os/Bundle;");
                boolean nativeSettingsRouted=false;
                for(int j=0;j<settingsCreate.getImplementation().getInstructions().size();j++){Opcode op=settingsCreate.getImplementation().getInstructions().get(j).getOpcode();if(op==Opcode.INVOKE_SUPER||op==Opcode.INVOKE_SUPER_RANGE){InstructionExtensions.INSTANCE.addInstructionsWithLabels(settingsCreate,j+1,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/NativeSettings;->redirect(Landroid/app/Activity;)Z\nmove-result v0\nif-eqz v0, :buwin_original_settings\nreturn-void",new app.morphe.patcher.util.smali.ExternalLabel("buwin_original_settings",settingsCreate.getImplementation().getInstructions().get(j+1)));nativeSettingsRouted=true;break;}}
                if(!nativeSettingsRouted)throw new IllegalStateException("Settings lifecycle superclass changed");
                MutableMethod settingsRoot=method(ctx,"Lcom/tencent/wetype/plugin/hld/reactnative/activity/c;","B0");
                for(int j=settingsRoot.getImplementation().getInstructions().size()-1;j>=0;j--)if(settingsRoot.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_OBJECT){int reg=((OneRegisterInstruction)settingsRoot.getImplementation().getInstructions().get(j)).getRegisterA();insert(settingsRoot,j,"invoke-static {p0, v"+reg+"}, Lvn/honor/viettype/EmojiOptions;->settings(Landroid/app/Activity;Landroid/view/View;)Landroid/view/View;\nmove-result-object v"+reg+"\ninvoke-static {p0, v"+reg+"}, Lvn/honor/viettype/AutoCaps;->settings(Landroid/app/Activity;Landroid/view/View;)Landroid/view/View;\nmove-result-object v"+reg);}
                MutableMethod emojiOpen=method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/S11EmojiKeyboard;","onFinishInflate");
                insert(emojiOpen,emojiOpen.getImplementation().getInstructions().size()-1,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/EmojiOptions;->opened(Landroid/view/View;)V");
                for(String draw:Arrays.asList("onDraw","dispatchDraw","onDrawForeground"))
                    gate(method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/n;",draw,"Landroid/graphics/Canvas;"),"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/EmojiOptions;->hideKeys(Landroid/view/View;)Z");
                for(String draw:Arrays.asList("onDraw","dispatchDraw"))
                    gate(method(ctx,"Lcom/tencent/wetype/plugin/hld/candidate/ImeCandidateView;",draw,"Landroid/graphics/Canvas;"),"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/EmojiOptions;->hideKeys(Landroid/view/View;)Z");
                MutableMethod emojiRow=method(ctx,"Lcom/tencent/wetype/plugin/hld/emoji/u;","d","Ldd/d;","I","Z");
                insert(emojiRow,0,"invoke-static/range {p0 .. p3}, Lvn/honor/viettype/EmojiOptions;->prepare(Ljava/lang/Object;Ljava/lang/Object;IZ)Z\nmove-result p3");
                for(int j=emojiRow.getImplementation().getInstructions().size()-1;j>=0;j--)if(emojiRow.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)
                    insert(emojiRow,j,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/EmojiOptions;->bound(Ljava/lang/Object;)V");
                MutableMethod translationAttach=method(ctx,"Lcom/tencent/wetype/plugin/hld/translatingwhilewriting/k;","onAttachedToWindow");
                for(int j=translationAttach.getImplementation().getInstructions().size()-1;j>=0;j--)if(translationAttach.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)insert(translationAttach,j,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/WorldTranslation;->bind(Ljava/lang/Object;)V");
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/translatingwhilewriting/k;","u0","Ljava/lang/String;"),0,"invoke-static/range {p1 .. p1}, Lvn/honor/viettype/WorldTranslation;->header(Ljava/lang/String;)Ljava/lang/String;\nmove-result-object p1");
                MutableMethod translatedHeader=method(ctx,"Lcom/tencent/wetype/plugin/hld/translatingwhilewriting/k;","u0","Ljava/lang/String;");
                for(int j=translatedHeader.getImplementation().getInstructions().size()-1;j>=0;j--)if(translatedHeader.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)insert(translatedHeader,j,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/WorldTranslation;->label(Ljava/lang/Object;)V");
                gate(method(ctx,"Lcom/tencent/wetype/plugin/hld/translatingwhilewriting/k$m;","a","Lcom/tencent/wetype/plugin/hld/translatingwhilewriting/m;"),"invoke-static/range {p1 .. p1}, Lvn/honor/viettype/WorldTranslation;->select(Ljava/lang/Object;)Z");
                MutableMethod toolbarIconMethod = method(ctx, "Lcom/tencent/wetype/plugin/hld/toolbar/c;", "n", "Ljava/lang/Integer;");
                insert(toolbarIconMethod, 0, "invoke-static {p0}, Lvn/honor/viettype/WorldTranslation;->overrideToolbarIcon(Ljava/lang/Integer;)I\nmove-result v0\nif-eqz v0, :cond_orig_icon\nreturn v0\n:cond_orig_icon");
                MutableMethod toolbarHideMethod = method(ctx, "Lcom/tencent/wetype/plugin/hld/toolbar/c;", "o", "Lkotlin/coroutines/d;");
                insert(toolbarHideMethod, 0, "invoke-static {}, Lvn/honor/viettype/WorldTranslation;->handleHideKeyboard()Ljava/lang/Object;\nmove-result-object v0\nif-eqz v0, :cond_orig_hide\nreturn-object v0\n:cond_orig_hide");
                MutableMethod guide=method(ctx,"Lrd/i;","k0","I","I","Ljava/util/Map;");
                for(int j=guide.getImplementation().getInstructions().size()-1;j>=0;j--)if(guide.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_OBJECT){int reg=((OneRegisterInstruction)guide.getImplementation().getInstructions().get(j)).getRegisterA();insert(guide,j,"invoke-static {p1, v"+reg+"}, Lvn/honor/viettype/NativePanels;->guide(ILandroid/view/View;)V");}
                gate(method(ctx,"Lcom/tencent/wetype/plugin/hld/candidate/selfdraw/selfview/d;","P","Landroid/content/Context;","Landroid/graphics/Canvas;","Landroid/graphics/Rect;"),"invoke-static/range {p0 .. p3}, Lvn/honor/viettype/CandidateToolbar;->drawCandidate(Ljava/lang/Object;Landroid/content/Context;Landroid/graphics/Canvas;Landroid/graphics/Rect;)Z");
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/candidate/selfdraw/selfview/d;","Z","I"),0,"invoke-static/range {p0 .. p1}, Lvn/honor/viettype/CandidateToolbar;->slotWidth(Ljava/lang/Object;I)I\nmove-result p1");
                MutableMethod candidateBound=method(ctx,"Lcom/tencent/wetype/plugin/hld/candidate/o0;","h","Lcom/tencent/wetype/plugin/hld/candidate/b;","I","F","F","I","F","Z","Z","Z");
                for(int j=candidateBound.getImplementation().getInstructions().size()-1;j>=0;j--)if(candidateBound.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)insert(candidateBound,j,"invoke-static/range {p0 .. p1}, Lvn/honor/viettype/CandidateToolbar;->bindItem(Ljava/lang/Object;Ljava/lang/Object;)V");
                translateNativePhraseLabels(ctx);
                MutableMethod phraseLayout=method(ctx,"Lcom/tencent/wetype/plugin/hld/customphrase/ImeCustomPhraseEditView;","s");
                for(int j=phraseLayout.getImplementation().getInstructions().size()-1;j>=0;j--)if(phraseLayout.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)
                    insert(phraseLayout,j,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/NativePanels;->phrase(Ljava/lang/Object;)V");
                // These tiles are swapped outside the original IME root observer.
                MutableClass tiles=ctx.mutableClassDefBy("Lcom/tencent/wetype/plugin/hld/view/settingkeyboard/S10SettingItemView;");
                for(MutableMethod tile:tiles.getMethods())if(tile.getImplementation()!=null&&Arrays.asList("<init>","K","J","setText").contains(tile.getName())){
                    for(int j=tile.getImplementation().getInstructions().size()-1;j>=0;j--)if(tile.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)
                        insert(tile,j,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/ToolGrid;->fit(Landroid/view/View;)V");
                }

                for(String model:Arrays.asList("k","m")){
                    MutableMethod bind=method(ctx,"Lcom/tencent/wetype/plugin/hld/view/settingkeyboard/"+model+";","a");
                    for(int j=bind.getImplementation().getInstructions().size()-1;j>=0;j--)if(bind.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)
                        insert(bind,j,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/ToolGrid;->fitModel(Ljava/lang/Object;)V");
                }

                // Hook native candidate selection to commit Vietnamese word and close candidate bar
                gate(method(ctx, candidate, "a", "Lcom/tencent/wetype/plugin/hld/candidate/b;", "I", "J", "J"),
                    "invoke-static/range {p1 .. p1}, " + EXT + "->onCandidateClicked(Ljava/lang/Object;)Z");

                // Enable screenshot detection and clipboard image suggestions
                MutableMethod clipboardCandidate = method(ctx, candidate, "L0", "I",
                    "Lcom/tencent/wetype/plugin/hld/candidate/u0;", "Ljava/util/Map;");
                int closeButton = -1;
                for (int i = 0; i < clipboardCandidate.getImplementation().getInstructions().size(); i++) {
                    Instruction instruction = clipboardCandidate.getImplementation().getInstructions().get(i);
                    if (instruction instanceof ReferenceInstruction
                            && ((ReferenceInstruction) instruction).getReference() instanceof MethodReference) {
                        MethodReference reference = (MethodReference) ((ReferenceInstruction) instruction).getReference();
                        if (reference.getDefiningClass().equals(candidate) && reference.getName().equals("getCloseCandidateIv")) {
                            if (closeButton >= 0) throw new IllegalStateException("Ambiguous clipboard close button");
                            closeButton = i;
                        }
                    }
                }
                if (closeButton < 0) throw new IllegalStateException("Missing clipboard close button");
                insert(clipboardCandidate, closeButton, "invoke-static/range {p0 .. p0}, "
                    + "Lvn/honor/viettype/CandidateToolbar;->bindClipboardDismiss(Landroid/view/View;)V");
                MutableMethod r2G = method(ctx, "Lcom/tencent/wetype/plugin/hld/utils/r2;", "G");
                insert(r2G, 0, "const/4 v0, 0x1\nreturn v0");
                MutableMethod a3J1 = method(ctx, "Lcom/tencent/wetype/plugin/hld/utils/a3;", "J1");
                insert(a3J1, 0, "const/4 v0, 0x1\nreturn v0");

                gate(method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/n;","g2","Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/j;"),"invoke-static/range {p1 .. p1}, Lvn/honor/viettype/Vietnamese;->doubleSpace(Ljava/lang/Object;)Z");
                // Key listener hooks
                gate(method(ctx, keyListener, "P", "Ltj/h;"), "invoke-static {}, " + EXT + "->active()Z");
                gate(method(ctx, keyListener, "R", "Ltj/h;", "Z"),
                    "invoke-static/range {p1 .. p1}, " + EXT + "->press(Ljava/lang/Object;)Z");
                gate(method(ctx, keyListener, "O", "I", "Ljava/lang/Object;"),
                    "invoke-static/range {p1 .. p2}, " + EXT + "->function(ILjava/lang/Object;)Z");


                // IME service lifecycle
                insert(method(ctx, SERVICE, "onStartInput", "Landroid/view/inputmethod/EditorInfo;", "Z"), 0,
                    "invoke-static/range {p0 .. p1}, " + EXT + "->start(Landroid/inputmethodservice/InputMethodService;Landroid/view/inputmethod/EditorInfo;)V");
                insert(method(ctx, SERVICE, "onFinishInput"), 0, "invoke-static {}, " + EXT + "->finishInput()V");
                insert(method(ctx, SERVICE, "onFinishInputView", "Z"), 0,
                    "invoke-static/range {p0 .. p1}, Lvn/honor/viettype/ScreenLockDismiss;->onFinishInputView(Landroid/inputmethodservice/InputMethodService;Z)V");
                insert(method(ctx, SERVICE, "onWindowHidden"), 0, "invoke-static {}, " + EXT + "->stop()V");
                MutableMethod computeInsets = method(ctx, SERVICE, "onComputeInsets", "Landroid/inputmethodservice/InputMethodService$Insets;");
                for (int i = computeInsets.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                    if (computeInsets.getImplementation().getInstructions().get(i).getOpcode() == Opcode.RETURN_VOID) {
                        insert(computeInsets, i, "invoke-static/range {p0 .. p1}, Lvn/honor/viettype/ScreenLockDismiss;->onComputeInsets(Landroid/inputmethodservice/InputMethodService;Landroid/inputmethodservice/InputMethodService$Insets;)V");
                    }
                }
                gate(method(ctx,
                    "Lcom/tencent/wetype/plugin/hld/reactnative/module/CallNativeMethodWithoutCallback;",
                    "navigateScene", "Landroid/app/Activity;", "Lcom/facebook/react/bridge/ReadableMap;"),
                    "invoke-static/range {p1 .. p2}, Lvn/honor/viettype/GlassSettingsEntry;->open(Landroid/app/Activity;Ljava/lang/Object;)Z");
                MutableMethod show = method(ctx, SERVICE, "onStartInputView", "Landroid/view/inputmethod/EditorInfo;", "Z");
                for (int i = show.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                    if (show.getImplementation().getInstructions().get(i).getOpcode() == Opcode.RETURN_VOID) {
                        show.getImplementation().replaceInstruction(i,
                            new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x(Opcode.NOP));
                        insert(show, i+1, "invoke-static/range {p0 .. p0}, " + EXT + "->showInput(Landroid/inputmethodservice/InputMethodService;)V\nreturn-void");
                    }
                }
                insert(method(ctx, SERVICE, "onUpdateSelection", "I", "I", "I", "I", "I", "I"), 0,
                    "invoke-static/range {p1 .. p6}, " + EXT + "->selection(IIIIII)V");
                MutableMethod view = method(ctx, SERVICE, "onCreateInputView");
                for (int i = view.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                    if (view.getImplementation().getInstructions().get(i).getOpcode() != Opcode.RETURN_OBJECT) continue;
                    int reg = ((OneRegisterInstruction) view.getImplementation().getInstructions().get(i)).getRegisterA();
                    if (view.getImplementation().getRegisterCount() > 16) throw new IllegalStateException("Input view registers changed");
                    insert(view, i, "invoke-static {p0, v" + reg + "}, " + EXT + "->wrap(Landroid/inputmethodservice/InputMethodService;Landroid/view/View;)Landroid/view/View;\nmove-result-object v" + reg);
                }

                // Skip the first-run Chinese layout picker and initialize QWERTY.
                insert(method(ctx, "Lcom/tencent/wetype/plugin/hld/ui/HldChooseKeyboardUI$a;", "a"), 0,
                    "invoke-static {}, Lvn/honor/viettype/DefaultLayout;->ready()Z\nmove-result v0\nreturn v0");
                MutableMethod chooseLayout = method(ctx, "Lcom/tencent/wetype/plugin/hld/ui/HldChooseKeyboardUI;", "onCreate", "Landroid/os/Bundle;");
                boolean setupHooked = false;
                for (int i=0;i<chooseLayout.getImplementation().getInstructions().size();i++) {
                    Instruction instruction=chooseLayout.getImplementation().getInstructions().get(i);
                    if (instruction.getOpcode()==Opcode.INVOKE_SUPER || instruction.getOpcode()==Opcode.INVOKE_SUPER_RANGE) {
                        insert(chooseLayout,i+1,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/DefaultLayout;->finishSetup(Landroid/app/Activity;)V\nreturn-void");
                        setupHooked=true;break;
                    }
                }
                if(!setupHooked)throw new IllegalStateException("Layout setup lifecycle changed");

                // The host otherwise reuses app_bundles/buildin_<same host version>
                // across updates. Give this bundle generation its own cache key.
                insert(method(ctx, "Lcom/tencent/wetype/plugin/hld/reactnative/bundle/h;", "v"), 0,
                    "const-string v0, \"buildin_buwin_3_3_0_028\"\nreturn-object v0");

                insert(method(ctx, "Lcom/facebook/react/uimanager/k;", "setFlexDirection", "Ljava/lang/String;"), 0,
                    "invoke-static/range {p0 .. p1}, Lvn/honor/viettype/AdaptiveUi;->direction(Ljava/lang/Object;Ljava/lang/String;)V");

                // Keep Android text views and Yoga text measurement consistent.
                insert(method(ctx, "Lcom/facebook/react/views/text/ReactBaseTextShadowNode;", "setNumberOfLines", "I"), 0,
                    "const/4 p1, 0x0");
                insert(method(ctx, "Lcom/facebook/react/views/text/ReactTextView;", "setNumberOfLines", "I"), 0,
                    "const/4 p1, 0x0");

                // Keep the original navigation and scroll container, replace Chinese word segmentation with full text.
                gate(method(ctx,"Lcom/tencent/wetype/plugin/hld/keyboard/S34ClipboardBombKeyboard;","F0"),"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/ClipboardPreview;->render(Ljava/lang/Object;)Z");
                for(String sizeMethod:Arrays.asList("n","u")){
                    MutableMethod size=method(ctx,"Lcom/tencent/wetype/plugin/hld/utils/k2;",sizeMethod,"I","I");
                    insert(size,0,"invoke-static {}, Lvn/honor/viettype/ClipboardPreview;->candidateSize()F\nmove-result v0\nreturn v0");
                }
                // Explicit pinning and screenshot controls in the native clipboard.
                String clipboardKeyboard = "Lcom/tencent/wetype/plugin/hld/keyboard/S15CustomPhraseAndClipboardKeyboard;";
                MutableMethod clipboardOpen = method(ctx, clipboardKeyboard, "g0", "Ltj/f;", "Landroid/os/Bundle;");
                int initTab = -1;
                for (int i = 0; i < clipboardOpen.getImplementation().getInstructions().size(); i++) {
                    Instruction instruction = clipboardOpen.getImplementation().getInstructions().get(i);
                    if (!(instruction instanceof ReferenceInstruction)) continue;
                    if (((ReferenceInstruction) instruction).getReference().toString()
                            .equals(clipboardKeyboard + "->V0(Landroid/os/Bundle;)V")) {
                        if (initTab >= 0) throw new IllegalStateException("Ambiguous clipboard tab initialization");
                        initTab = i;
                    }
                }
                if (initTab < 0) throw new IllegalStateException("Missing clipboard tab initialization");
                insert(clipboardOpen, initTab + 1, "invoke-static {p0, p2}, Lvn/honor/viettype/ClipboardPanel;"
                    + "->selectRequestedClipboard(Ljava/lang/Object;Landroid/os/Bundle;)V");
                MutableMethod clipboardToolbar = method(ctx, "Lcom/tencent/wetype/plugin/hld/keyboard/S15CustomPhraseAndClipboardKeyboard;", "b0");
                for (int i=clipboardToolbar.getImplementation().getInstructions().size()-1;i>=0;i--)
                    if (clipboardToolbar.getImplementation().getInstructions().get(i).getOpcode()==Opcode.RETURN_VOID)
                        insert(clipboardToolbar,i,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/ClipboardExtras;->toolbar(Ljava/lang/Object;)V");
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/float/f;","q","Z"),0,"invoke-static {}, Lvn/honor/viettype/LandscapeLayout;->managed()Z\nmove-result v0\nif-eqz v0, :buwin_float_original\ninvoke-static/range {p0 .. p1}, Lvn/honor/viettype/LandscapeLayout;->apply(Ljava/lang/Object;Z)Z\nmove-result v0\nreturn v0\n:buwin_float_original\nnop");
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/float/f;","j0","Z","Z","Ljava/lang/String;"),0,"invoke-static/range {p1 .. p2}, Lvn/honor/viettype/LandscapeLayout;->manual(ZZ)V");
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/candidate/f0;","s","I","Z","Lbo/l;"),0,"invoke-static/range {p1 .. p1}, Lvn/honor/viettype/NativeHints;->obsolete(I)Z\nmove-result v0\nif-eqz v0, :buwin_current_tip\nreturn-void\n:buwin_current_tip\nnop");
                MutableMethod popupLayout=method(ctx,"Lcom/tencent/wetype/plugin/hld/floatview/o;","onLayout","Z","I","I","I","I");
                for(int j=popupLayout.getImplementation().getInstructions().size()-1;j>=0;j--)if(popupLayout.getImplementation().getInstructions().get(j).getOpcode()==Opcode.RETURN_VOID)insert(popupLayout,j,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/PopupSkin;->fit(Ljava/lang/Object;)V");
                String deletePopup = "Lcom/tencent/wetype/plugin/hld/floatview/a;";
                String popupHolder = "Lcom/tencent/wetype/plugin/hld/floatview/b;";
                String popupSkin = "Lvn/honor/viettype/PopupSkin;";
                String popupData = "Lcom/tencent/wetype/plugin/hld/floatview/w;";
                insert(method(ctx, popupData, "<init>", "Ljava/lang/String;", "Ljava/lang/String;", "Z",
                    "Ljava/lang/String;", "I", "Z", "Z", "Lbo/a;"), 0,
                    "invoke-static {p5, p7}, " + popupSkin + "->showActionLabel(IZ)Z\nmove-result p7");
                String manager = "Lcom/tencent/wetype/plugin/hld/floatview/q;";
                String key = "Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/j;";
                String keyboardView = "Lcom/tencent/wetype/plugin/hld/keyboard/selfdraw/n;";
                insert(method(ctx, manager, "E", "Lcom/tencent/wetype/plugin/hld/floatview/q$a;",
                    "Landroid/content/Context;", key, keyboardView, keyboardView, "Lbo/l;"), 0,
                    "invoke-static/range {p3 .. p4}, " + popupSkin
                    + "->captureDeleteAnchor(Ljava/lang/Object;Landroid/view/View;)V");
                String hitCoordinate = popupSkin + "->deleteHitCoordinate(Landroid/view/View;FZ)F";
                insert(method(ctx, "Lcom/tencent/wetype/plugin/hld/floatview/s;", "e", "F", "F", "Z", "F"), 0,
                    "const/4 v0, 0x0\ninvoke-static {p0, p1, v0}, " + hitCoordinate + "\nmove-result p1\n"
                    + "const/4 v0, 0x1\ninvoke-static {p0, p4, v0}, " + hitCoordinate + "\nmove-result p4");
                MutableMethod bindDeletePopup = method(ctx, deletePopup, "T", "I", popupHolder,
                    "Lcom/tencent/wetype/plugin/hld/floatview/w;");
                MutableMethod selectDeletePopup = method(ctx, deletePopup, "V", popupHolder, "I", "Z");
                String bindAction = "Lvn/honor/viettype/PopupSkin;->bindAction(Landroid/view/View;Ljava/lang/Object;)V";
                for (MutableMethod update : Arrays.asList(bindDeletePopup, selectDeletePopup)) {
                    String hook = update == bindDeletePopup
                        ? "move-object/from16 v0, p0\nmove-object/from16 v1, p2\ninvoke-static {v0, v1}, "
                        : "invoke-static {p0, p1}, ";
                    for (int i = update.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                        if (update.getImplementation().getInstructions().get(i).getOpcode() == Opcode.RETURN_VOID)
                            insert(update, i, hook + bindAction);
                    }
                }
                insert(method(ctx,"Lcom/tencent/wetype/plugin/hld/floatview/o;","getItemWidth"),0,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/PopupSkin;->actionWidth(Ljava/lang/Object;)I\nmove-result v0\nif-lez v0, :buwin_original_item_width\nreturn v0\n:buwin_original_item_width\nnop");
                MutableMethod recordClipboard=method(ctx,"Lcom/tencent/wetype/plugin/hld/dao/b;","b","Lcom/tencent/wetype/plugin/hld/clipboard/b0;");
                insert(recordClipboard,0,"invoke-static/range {p1 .. p1}, Lvn/honor/viettype/ClipboardHistory;->recorded(Ljava/lang/Object;)V");
                MutableMethod bindClipboard = method(ctx, "Lcom/tencent/wetype/plugin/hld/clipboard/y;", "i", "Lcom/tencent/wetype/plugin/hld/clipboard/b0;", "I", "I", "F", "I", "Z", "Z", "Lcom/tencent/wetype/plugin/hld/clipboard/r$a;");
                for (int i=bindClipboard.getImplementation().getInstructions().size()-1;i>=0;i--)
                    if (bindClipboard.getImplementation().getInstructions().get(i).getOpcode()==Opcode.RETURN_VOID)
                        insert(bindClipboard,i,"invoke-static/range {p0 .. p0}, Lvn/honor/viettype/ClipboardExtras;->bind(Ljava/lang/Object;)V");
                MutableMethod hold = method(ctx,"Lcom/tencent/wetype/plugin/hld/clipboard/y;","onLongClick","Landroid/view/View;");
                insert(hold,0,"invoke-static/range {p0 .. p1}, Lvn/honor/viettype/ClipboardExtras;->longPress(Ljava/lang/Object;Landroid/view/View;)Z\nmove-result v0\nif-eqz v0, :buwin_original_hold\nreturn v0\n:buwin_original_hold\nnop");
                for (String query : Arrays.asList("m","j","o","d")) {
                    MutableMethod expire = query.equals("d") ? method(ctx,"Lcom/tencent/wetype/plugin/hld/dao/b;",query) : method(ctx,"Lcom/tencent/wetype/plugin/hld/dao/b;",query,"J");
                    for (int i=expire.getImplementation().getInstructions().size()-1;i>=0;i--) {
                        if (expire.getImplementation().getInstructions().get(i).getOpcode()!=Opcode.RETURN_OBJECT)continue;
                        int reg=((OneRegisterInstruction)expire.getImplementation().getInstructions().get(i)).getRegisterA();
                        insert(expire,i,"invoke-static/range {v"+reg+" .. v"+reg+"}, Lvn/honor/viettype/ClipboardExtras;->protectPinned(Ljava/lang/Object;)Ljava/lang/Object;\nmove-result-object v"+reg+"\ncheck-cast v"+reg+", Ljava/util/List;");
                    }
                }
                for (String query : Arrays.asList("k","l","p")) {
                    MutableMethod list = method(ctx,"Lcom/tencent/wetype/plugin/hld/dao/b;",query);
                    for (int i=list.getImplementation().getInstructions().size()-1;i>=0;i--) {
                        Instruction instruction=list.getImplementation().getInstructions().get(i);
                        if (!(instruction instanceof ReferenceInstruction) || !(((ReferenceInstruction)instruction).getReference() instanceof StringReference))continue;
                        String sql=((StringReference)((ReferenceInstruction)instruction).getReference()).getString();
                        if (!sql.startsWith("SELECT * FROM clipboard_record") || !sql.contains("order by createTime Desc"))continue;
                        String sorted=sql.replace("order by createTime Desc","order by CASE WHEN expireTimestamp=9223372036854775807 THEN 0 ELSE 1 END, createTime Desc");
                        int reg=((OneRegisterInstruction)instruction).getRegisterA();
                        insert(list,i+1,"const-string v"+reg+", \""+sorted+"\"");
                    }
                }

                // Fit translated text before Yoga measures the cards.
                insert(method(ctx, "Lcom/facebook/react/views/text/ReactBaseTextShadowNode;", "setFontSize", "F"), 0,
                    "invoke-static/range {p1 .. p1}, Lvn/honor/viettype/AdaptiveUi;->font(F)F\nmove-result p1");
                insert(method(ctx, "Lcom/facebook/react/views/text/ReactRawTextShadowNode;", "setText", "Ljava/lang/String;"), 0,
                    "invoke-static/range {p0 .. p1}, Lvn/honor/viettype/AdaptiveUi;->mark(Ljava/lang/Object;Ljava/lang/String;)V");
                insert(method(ctx, "Lcom/facebook/react/uimanager/f0;", "W", "F", "F"), 0,
                    "invoke-static/range {p0 .. p0}, Lvn/honor/viettype/AdaptiveUi;->layout(Ljava/lang/Object;)V");

                MutableMethod languageLabel = method(ctx, "Lcom/tencent/wetype/plugin/hld/translatingwhilewriting/m;", "b");
                for (int i = languageLabel.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                    if (languageLabel.getImplementation().getInstructions().get(i).getOpcode() != Opcode.RETURN_OBJECT) continue;
                    int reg = ((OneRegisterInstruction) languageLabel.getImplementation().getInstructions().get(i)).getRegisterA();
                    insert(languageLabel, i, "invoke-static/range {v" + reg + " .. v" + reg + "}, " + TRANSLATOR + "->translate(Ljava/lang/String;)Ljava/lang/String;\nmove-result-object v" + reg);
                }

                // Use the Vietnamese language already present in the host protocol.
                MutableMethod languages = method(ctx, "Lcom/tencent/wetype/plugin/hld/translatingwhilewriting/q;", "g0");
                for (int i = languages.getImplementation().getInstructions().size() - 1; i >= 0; i--) {
                    if (languages.getImplementation().getInstructions().get(i).getOpcode() != Opcode.RETURN_OBJECT) continue;
                    int reg = ((OneRegisterInstruction) languages.getImplementation().getInstructions().get(i)).getRegisterA();
                    insert(languages, i, "invoke-static/range {v" + reg + " .. v" + reg + "}, Lvn/honor/viettype/VietnameseFeatures;->languages(Ljava/lang/Object;)Ljava/lang/Object;\nmove-result-object v" + reg + "\ncheck-cast v" + reg + ", Ljava/util/List;");
                }
                insert(method(ctx, "Lcom/tencent/wetype/plugin/hld/model/h1;", "M3", "Lcom/tencent/wxhld/info/CloudGeneralSearchParam;", "Lbo/l;"), 0,
                    "invoke-static/range {p1 .. p1}, Lvn/honor/viettype/VietnameseFeatures;->translationRequest(Ljava/lang/Object;)V");

                // Every microphone entrance funnels through this host method.
                gate(method(ctx, "Lcom/tencent/wetype/plugin/hld/voice/i;", "D2", "Landroid/content/Context;", "Lpm/hb;", "Z", "Z", "Lbo/l;"),
                    "invoke-static/range {p1 .. p1}, Lvn/honor/viettype/VietnameseVoice;->start(Landroid/content/Context;)Z");

                // Route settings voice tool click directly to VietnameseVoice, bypassing Spelling Plus cloud prompt
                MutableMethod settingsClick = method(ctx, "Lcom/tencent/wetype/plugin/hld/settings/b;", "b",
                    "Landroid/content/Context;", "Landroid/view/View;", "I", "Lkotlin/jvm/functions/Function2;");
                insert(settingsClick, 0, "sget v0, Lcom/tencent/wetype/plugin/hld/s;->s10_plus_voice_input:I\n"
                    + "move/from16 v1, p3\n"
                    + "if-ne v1, v0, :buwin_voice_input\ngoto :buwin_not_voice\n"
                    + ":buwin_voice_input\ninvoke-static/range {p1 .. p1}, Lvn/honor/viettype/VietnameseVoice;->start(Landroid/content/Context;)Z\n"
                    + "return-void\n:buwin_not_voice\nnop");

                // Translator and React Native strings
                insert(method(ctx, "Lcom/tencent/tinker/loader/app/TinkerApplication;", "attachBaseContext", "Landroid/content/Context;"), 0,
                    "invoke-static {}, Lvn/honor/viettype/Compat16k;->init()V");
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

                // Enter icon logic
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
