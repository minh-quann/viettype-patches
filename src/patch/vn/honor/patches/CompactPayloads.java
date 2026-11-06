package vn.honor.patches;

import java.util.Set;

/** Optional payloads for the native input features disabled by the Telex patch. */
public final class CompactPayloads {
    private CompactPayloads() {}

    private static final Set<String> STRIPPED_ASSETS = Set.of(
        "lib/arm64-v8a/libjsc.so", "lib/arm64-v8a/libjscexecutor.so",
        "res/raw/model_16k_20210121_iter07.bin",
        "res/raw/configure_16k_20221221_online.json");

    public static boolean remove(String name) {
        if (STRIPPED_ASSETS.contains(name)) return true;
        if (name.startsWith("assets/config/beta/") || name.startsWith("assets/config/dev/")) {
            // Keep English dictionary and base configs, strip ALL Chinese models, handwriting, wubi, pinyin
            if (name.endsWith("/")
                    || name.endsWith("/bwen.bin")
                    || name.endsWith("/enfont.bin")
                    || name.endsWith("/index.json")) {
                return false;
            }
            return true;
        }
        if (name.startsWith("assets/keyboard/output/")) {
            return name.matches("assets/keyboard/output/(?:HandWrite|S27Handwrite|S28Handwrite|S1ChineseT9"
                + "|S7Stroke|S8DoublePin|S9DoublePin|S17WuBi).*\\.json");
        }
        if (name.startsWith("assets/assets/raw/src_setup_setupmain_videos_ime_app_board_banner_")
                && name.endsWith(".mp4")) return true;
        if (!name.startsWith("assets/assets/") && !name.startsWith("assets/apng/")) return false;
        return name.matches("(?i).*(?:ask_?ai|text_?polish|banner_ai_text_image|icon_setup_ai|candidate_request_ai"
            + "|handwrit|five.?strokes|_pinyin_|fuzzypinyin|pinxieplus_correction).*");
    }
}
