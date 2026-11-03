package vn.honor.viettype;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pure Java syllable engine. Replaying raw keys makes backspace deterministic. */
public final class Telex {
    private static final String[] VOWELS = {
        "aáàảãạ", "ăắằẳẵặ", "âấầẩẫậ", "eéèẻẽẹ", "êếềểễệ", "iíìỉĩị",
        "oóòỏõọ", "ôốồổỗộ", "ơớờởỡợ", "uúùủũụ", "ưứừửữự", "yýỳỷỹỵ"
    };
    private Telex() {}

    public static String fold(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "");
    }
    private static char base(char c) {
        char lower = Character.toLowerCase(c);
        for (String row : VOWELS) if (row.indexOf(lower) >= 0) return row.charAt(0);
        return lower;
    }
    private static boolean vowel(char c) { return "aăâeêioôơuưy".indexOf(base(c)) >= 0; }
    private static char matchCase(char replacement, char original) {
        return Character.isUpperCase(original) ? Character.toUpperCase(replacement) : replacement;
    }
    private static void replace(StringBuilder s, int i, char c) { s.setCharAt(i, matchCase(c, s.charAt(i))); }

    public static String render(String raw) {
        StringBuilder s = new StringBuilder();
        int tone = 0;
        int directW = -1;
        for (int n = 0; n < raw.length(); n++) {
            char key = raw.charAt(n), k = Character.toLowerCase(key);
            int target = toneTarget(s);
            int newTone = "sfrxj".indexOf(k) + 1;
            if (newTone > 0 && target >= 0) {
                if (tone == newTone) { tone = 0; s.append(key); }
                else tone = newTone;
                continue;
            }
            if (k == 'z' && (tone != 0 || !fold(s.toString()).equals(s.toString().toLowerCase(Locale.ROOT)))) {
                tone = 0;
                for (int i = 0; i < s.length(); i++) {
                    char c = s.charAt(i);
                    String plain = fold(String.valueOf(c));
                    if (plain.length() == 1) replace(s, i, plain.charAt(0));
                }
                directW = -1;
                continue;
            }
            if (k == 'd') {
                int d = lastBase(s, "dđ");
                if (d >= 0) {
                    if (base(s.charAt(d)) == 'd') { replace(s, d, 'đ'); continue; }
                    replace(s, d, 'd'); s.append(key); continue;
                }
            }
            if (k == 'a' || k == 'e' || k == 'o') {
                String group = k == 'a' ? "aâ" : k == 'e' ? "eê" : "oô";
                int i = lastBase(s, group);
                if (i >= 0) {
                    char b = base(s.charAt(i));
                    if (b == k) { replace(s, i, k == 'a' ? 'â' : k == 'e' ? 'ê' : 'ô'); continue; }
                    replace(s, i, k); s.append(key); continue;
                }
            }
            if (k == 'w') {
                int i = lastBase(s, "aăoơuư");
                if (i >= 0) {
                    char b = base(s.charAt(i));
                    if (directW == i && b == 'ư' && n > 0 && Character.toLowerCase(raw.charAt(n - 1)) == 'w') {
                        replace(s, i, 'w'); directW = -1; continue;
                    }
                    if (b == 'ơ' && i > 0 && base(s.charAt(i - 1)) == 'ư') {
                        replace(s, i - 1, 'u'); replace(s, i, 'o'); s.append(key); continue;
                    }
                    boolean afterQu = i == 2 && Character.toLowerCase(s.charAt(0)) == 'q' && base(s.charAt(1)) == 'u';
                    if (b == 'o' && i > 0 && "uư".indexOf(base(s.charAt(i - 1))) >= 0 && !afterQu) {
                        replace(s, i - 1, 'ư'); replace(s, i, 'ơ'); continue;
                    }
                    if (b == 'a' && i > 0 && base(s.charAt(i - 1)) == 'u' && !afterQu) {
                        replace(s, i - 1, 'ư'); continue;
                    }
                    if ("aou".indexOf(b) >= 0) { replace(s, i, b == 'a' ? 'ă' : b == 'o' ? 'ơ' : 'ư'); continue; }
                    replace(s, i, b == 'ă' ? 'a' : b == 'ơ' ? 'o' : 'u'); s.append(key); continue;
                }
                directW = s.length(); s.append(matchCase('ư', key)); continue;
            }
            // A selected Vietnamese vowel carries its shape and tone into the raw replay.
            boolean accented=false;
            for(String row:VOWELS){int index=row.indexOf(k);if(index>0){tone=index;s.append(matchCase(row.charAt(0),key));accented=true;break;}}
            if(!accented)s.append(key);
        }
        int i = toneTarget(s);
        if (tone > 0 && i >= 0) {
            char c = s.charAt(i), b = base(c);
            for (String row : VOWELS) if (row.charAt(0) == b) { replace(s, i, row.charAt(tone)); break; }
        }
        return Normalizer.normalize(s, Normalizer.Form.NFC);
    }
    private static int lastBase(StringBuilder s, String chars) {
        for (int i = s.length() - 1; i >= 0; i--) if (chars.indexOf(base(s.charAt(i))) >= 0) return i;
        return -1;
    }
    private static int lastVowel(StringBuilder s) { return lastBase(s, "aăâeêioôơuưy"); }
    private static int toneTarget(StringBuilder s) {
        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < s.length(); i++) if (vowel(s.charAt(i))) positions.add(i);
        if (positions.size() > 1 && positions.get(0) == 1 && s.length() > 1) {
            char first = Character.toLowerCase(s.charAt(0)), second = base(s.charAt(1));
            if ((first == 'q' && second == 'u') || (first == 'g' && second == 'i')) positions.remove(0);
        }
        if (positions.isEmpty()) return -1;
        for (int p : positions) if (base(s.charAt(p)) == 'ê' || base(s.charAt(p)) == 'ơ') return p;
        int count = positions.size();
        if (count == 1) return positions.get(0);
        if (count >= 3) return positions.get(count - 2);
        int a = positions.get(0), b = positions.get(1);
        String pair = "" + base(s.charAt(a)) + base(s.charAt(b));
        if (b < s.length() - 1 || pair.equals("oa") || pair.equals("oe") || pair.equals("uy")) return b;
        return a;
    }
}
