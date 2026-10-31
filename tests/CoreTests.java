import vn.honor.viettype.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class CoreTests {
    private static int count;
    private static void equal(String actual, String expected) {
        count++;
        if (!actual.equals(expected)) throw new AssertionError("Expected [" + expected + "] but got [" + actual + "]");
    }
    public static void main(String[] args) throws Exception {
        String[][] examples = {
            {"aa", "â"}, {"aw", "ă"}, {"ee", "ê"}, {"oo", "ô"}, {"ow", "ơ"}, {"uw", "ư"}, {"dd", "đ"},
            {"as", "á"}, {"af", "à"}, {"ar", "ả"}, {"ax", "ã"}, {"aj", "ạ"},
            {"tieengs", "tiếng"}, {"vieetj", "việt"}, {"Vieetj", "Việt"}, {"VIEETJ", "VIỆT"},
            {"ddawng", "đăng"}, {"ddoofng", "đồng"}, {"ddoongf", "đồng"},
            {"nguowif", "người"}, {"nguwowif", "người"},
            {"dduowngf", "đường"}, {"tuowngr", "tưởng"}, {"thuwowngr", "thưởng"},
            {"nuowsc", "nước"}, {"uoww", "uow"}, {"muwaf", "mừa"}, {"muawf", "mừa"},
            {"muaf", "mùa"}, {"quas", "quá"}, {"quys", "quý"}, {"gif", "gì"}, {"gias", "giá"},
            {"quawng", "quăng"}, {"quow", "quơ"}, {"quoocs", "quốc"}, {"giuowngf", "giường"},
            {"hoaf", "hoà"}, {"hoachj", "hoạch"}, {"khoer", "khoẻ"}, {"huyfnh", "huỳnh"},
            {"khuya", "khuya"}, {"khuyru", "khuỷu"},
            {"ass", "as"}, {"aff", "af"}, {"aaa", "aa"}, {"eee", "ee"}, {"ooo", "oo"},
            {"aww", "aw"}, {"oww", "ow"}, {"uww", "uw"}, {"ddd", "dd"}, {"asz", "a"},
            {"asf", "à"}, {"arx", "ã"}, {"ajs", "á"}, {"", ""}
            , {"aaz", "a"}, {"dduowngfz", "duong"}, {"w", "ư"}, {"ww", "w"}, {"thw", "thư"}, {"thws", "thứ"}
        };
        for (String[] sample : examples) equal(Telex.render(sample[0]), sample[1]);
        // Every raw-prefix remains replayable when backspacing through dấu and horn keys.
        String raw = "nguwowif";
        String[] prefixes = {"", "n", "ng", "ngu", "ngư", "ngưo", "ngươ", "ngươi", "người"};
        for (int i = raw.length(); i >= 0; i--) equal(Telex.render(raw.substring(0, i)), prefixes[i]);
        equal(Telex.fold("ĐƯỜNG tiếng Việt"), "duong tieng viet");
        Lexicon lexicon = new Lexicon(new ByteArrayInputStream("# VietType prefix index v1\ntie\ttiếng\ttiền\ttiến\ttien\ntieng\ttiếng\n".getBytes(StandardCharsets.UTF_8)));
        equal(lexicon.suggest("tie", 3).toString(), "[tiếng, tiền, tiến]");
        equal(lexicon.suggest("Tiế", 3).toString(), "[Tiếng, Tiến]");
        equal(lexicon.suggest("zzz", 3).toString(), "[]");
        equal(lexicon.suggest("tiếng", 3).toString(), "[]");
        long start = System.nanoTime();
        Lexicon full = new Lexicon(new FileInputStream("resources/viettype/vi-prefix.tsv"));
        if (full.suggest("tie", 3).isEmpty() || full.suggest("ngu", 3).isEmpty()) throw new AssertionError("Missing common Vietnamese suggestions");
        System.out.println("PASS " + count + " assertions; full lexicon loaded in " + ((System.nanoTime()-start)/1000000) + "ms");
    }
}
