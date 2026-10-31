package vn.honor.viettype;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Immutable prefix index; frequency order is preserved from the source corpus. */
public final class Lexicon {
    private final Map<String, List<String>> prefixes = new HashMap<>();
    public Lexicon(InputStream input) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            if (!"# VietType prefix index v1".equals(reader.readLine())) throw new IOException("Unsupported Vietnamese prefix index");
            Map<String, String> canonical = new HashMap<>();
            String line;
            while ((line = reader.readLine()) != null) {
                int separator = line.indexOf('\t');
                if (separator < 1) continue;
                String prefix = line.substring(0, separator);
                List<String> items = new ArrayList<>();
                int start = separator + 1;
                while (start < line.length()) {
                    int end = line.indexOf('\t', start);
                    if (end < 0) end = line.length();
                    String word = line.substring(start, end);
                    String old = canonical.get(word);
                    if (old == null) canonical.put(word, word); else word = old;
                    items.add(word); start = end + 1;
                }
                prefixes.put(prefix, items);
            }
        }
    }
    public List<String> suggest(String typed, int limit) {
        String key = Telex.fold(typed);
        List<String> found = prefixes.get(key.substring(0, Math.min(key.length(), 12)));
        List<String> result = new ArrayList<>();
        if (found == null) return result;
        boolean accents = !typed.toLowerCase(Locale.ROOT).equals(key);
        for (String word : found) {
            if (!Telex.fold(word).startsWith(key) || word.equalsIgnoreCase(typed)) continue;
            if (accents && !word.startsWith(typed.toLowerCase(Locale.ROOT))) continue;
            result.add(Character.isUpperCase(typed.charAt(0)) ? Character.toUpperCase(word.charAt(0)) + word.substring(1) : word);
            if (result.size() == limit) break;
        }
        return result;
    }
}
