import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.security.MessageDigest;
import com.reandroid.arsc.chunk.TableBlock;
import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.dexbacked.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.*;

public class ArtifactChecks {
    private static int assertions;
    private static void check(boolean value, String label) {
        assertions++; if (!value) throw new AssertionError(label);
    }
    private static byte[] bytes(ZipFile zip, String name) throws Exception {
        try (InputStream in = zip.getInputStream(zip.getEntry(name))) { return in.readAllBytes(); }
    }
    private static TableBlock table(byte[] data) throws Exception { return TableBlock.load(new ByteArrayInputStream(data)); }
    public static void main(String[] args) throws Exception {
        try (ZipFile original = new ZipFile("../original/liquid-glass-3.3.0.apk");
             ZipFile patched = new ZipFile("dist/buwin-keyboard-0.1.2.apk");
             ZipFile mpp = new ZipFile("dist/buwin-keyboard-0.1.2.mpp")) {
            check(mpp.getEntry("classes.dex") != null, "Android MPP DEX present");
            check(mpp.getEntry("vn/honor/patches/VietTypePatches.class") != null, "JVM patch classes present");
            check(mpp.getEntry("extensions/viettype.dex") != null, "Input extension present");
            check(patched.getEntry("assets/viettype/translations.json") != null, "Translation asset installed");
            check(patched.getEntry("assets/viettype/vi-frequency.txt") != null, "Dictionary asset installed");
            check(patched.getEntry("assets/viettype/vi-prefix.tsv") != null, "Prebuilt Vietnamese prefix index installed");
            for (ZipEntry entry : Collections.list(original.entries())) {
                String name = entry.getName();
                if (name.startsWith("lib/") || name.equals("assets/npatch/config.json") || name.equals("assets/npatch/loader.bin")) {
                    check(Arrays.equals(bytes(original, name), bytes(patched, name)), "Original binary retained: " + name);
                }
            }
            check(table(bytes(patched, "resources.arsc")).getStringPool().getString("BuWin Keyboard") != null, "BuWin app name in compiled resources");
            File module = new File("build/module-validation.apk");
            try (OutputStream out = new FileOutputStream(module)) { out.write(bytes(patched, "assets/npatch/modules/com.xposed.wetypehook.apk")); }
            try (ZipFile nested = new ZipFile(module)) {
                check(table(bytes(nested, "resources.arsc")).getStringPool().getString("Mức làm mờ") != null, "Embedded glass settings translated");
                DexBackedDexFile dex = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), new BufferedInputStream(nested.getInputStream(nested.getEntry("classes.dex"))));
                Set<String> values = new HashSet<>();
                for (StringReference reference : dex.getStringReferences()) values.add(reference.getString());
                check(values.contains("Màu nhấn thương hiệu"), "Hardcoded module accent label translated");
                check(!values.contains("品牌强调色") && !values.contains("浅色模式按键色") && !values.contains("深色模式按键色"), "Three hardcoded Chinese module labels removed");
            }
            Map<String, Integer> calls = new HashMap<>();
            for (ZipEntry entry : Collections.list(patched.entries())) {
                if (!entry.getName().matches("classes[0-9]*\\.dex")) continue;
                DexBackedDexFile dex = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), new BufferedInputStream(patched.getInputStream(entry)));
                for (ClassDef cls : dex.getClasses()) {
                    if (!Arrays.asList("Lcom/tencent/wetype/plugin/hld/WxHldService;", "Lcom/tencent/wetype/plugin/hld/key/d;", "Lcom/facebook/react/views/text/ReactRawTextShadowNode;", "Lcom/tencent/tinker/loader/app/TinkerApplication;", "Lcom/tencent/wetype/plugin/hld/candidate/ImeCandidateView;").contains(cls.getType())) continue;
                    int found = 0;
                    for (Method method : cls.getMethods()) {
                        if (method.getImplementation() == null) continue;
                        for (Instruction instruction : method.getImplementation().getInstructions()) {
                            if (!(instruction instanceof ReferenceInstruction)) continue;
                            Reference reference = ((ReferenceInstruction) instruction).getReference();
                            if (reference instanceof MethodReference && ((MethodReference) reference).getDefiningClass().startsWith("Lvn/honor/viettype/")) found++;
                        }
                    }
                    calls.put(cls.getType(), found);
                }
            }
            check(calls.getOrDefault("Lcom/tencent/wetype/plugin/hld/WxHldService;", 0) == 5, "All five IME lifecycle hooks present");
            check(calls.getOrDefault("Lcom/tencent/wetype/plugin/hld/key/d;", 0) == 3, "All three key event hooks present");
            check(calls.getOrDefault("Lcom/facebook/react/views/text/ReactRawTextShadowNode;", 0) == 1, "React Native translation hook present");
            check(calls.getOrDefault("Lcom/tencent/tinker/loader/app/TinkerApplication;", 0) == 1, "Application translation initialization hook present");
            check(calls.getOrDefault("Lcom/tencent/wetype/plugin/hld/candidate/ImeCandidateView;", 0) == 2, "Native candidate drawing and touch dispatch both replaced");
        }
        System.out.println("PASS " + assertions + " APK/MPP artifact assertions");
    }
}
