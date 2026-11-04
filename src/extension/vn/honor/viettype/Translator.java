package vn.honor.viettype;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

/** Translate React Native raw text before spans are built; HBC remains untouched. */
public final class Translator {
    private static volatile Map<String, String> translations = Collections.emptyMap();
    private static boolean ready;
    private static volatile Set<String> labels = Collections.emptySet();
    public static boolean isLabel(String text) { return text != null && labels.contains(text); }
    public static synchronized void init(Context context) {
        if (ready) return;
        Compat16k.init();
        AdaptiveUi.init(context);
        ClipboardExtras.init(context);
        try (InputStream stream = context.getAssets().open("viettype/translations.json")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192]; int n;
            while ((n = stream.read(buffer)) >= 0) bytes.write(buffer, 0, n);
            JSONObject json = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
            Map<String, String> map = new HashMap<>();
            Iterator<String> keys = json.keys();
            while (keys.hasNext()) { String key = keys.next(); map.put(key, json.getString(key)); }
            labels = Collections.unmodifiableSet(new HashSet<String>(map.values()));
            translations = Collections.unmodifiableMap(map); ready = true;
        } catch (Exception e) { android.util.Log.e("VietType", "Cannot load translation table", e); }
    }
    public static String translate(String text) {
        if (text == null) return null;
        String translated = translations.get(text);
        if (translated != null) return translated;
        String trimmed = text.trim(); translated = translations.get(trimmed);
        if (translated != null) return text.substring(0, text.indexOf(trimmed)) + translated + text.substring(text.indexOf(trimmed) + trimmed.length());
        return text;
    }
}
