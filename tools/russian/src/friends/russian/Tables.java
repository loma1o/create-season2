package friends.russian;

import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

/** Tables outside the usual Minecraft language files. Never handle an unknown shader or guide page. */
public final class Tables {
    private Tables() {}

    static Map<String, String> read(String resource) {
        try (var stream = Tables.class.getResourceAsStream("/friends/russian/" + resource + ".json")) {
            if (stream == null) return Map.of();
            var reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            var copy = new HashMap<String, String>();
            JsonParser.parseReader(reader).getAsJsonObject().entrySet()
                    .forEach(entry -> copy.put(entry.getKey(), entry.getValue().getAsString()));
            return Map.copyOf(copy);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static final class Guides {
        static final Map<String, String> captions = read("captions");
    }

    static String hash(String text) {
        try {
            var bytes = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String caption(String text) {
        if (text == null || text.isBlank()) return text;
        return Guides.captions.getOrDefault(hash(text), text);
    }

    /** Only replace prose in the exact bundled document. Preserve fenced examples and the source line endings. */
    public static String markdown(String source) {
        if (source == null || source.isBlank()) return source;
        String normalized = source.replace("\r\n", "\n");
        var changes = read("guides/" + hash(normalized));
        if (changes.isEmpty()) return source;
        String[] lines = normalized.split("\n", -1);
        changes.forEach((index, line) -> lines[Integer.parseInt(index)] = line);
        return String.join(source.contains("\r\n") ? "\r\n" : "\n", lines);
    }

    /** Iris uses its own per-pack map. A global entry for option.CLOUDS would interfere with other packs. */
    public static void addShaderLabels(Map<String, Map<String, String>> locales) {
        var english = locales.get("en_us");
        if (english == null || english.isEmpty()) return;
        var source = new StringBuilder();
        new TreeMap<>(english).forEach((key, value) -> source.append(key).append('\0').append(value).append('\0'));
        var extra = read("shaders/" + hash(source.toString()));
        if (extra.isEmpty()) return;
        var merged = new HashMap<>(locales.getOrDefault("ru_ru", Map.of()));
        extra.forEach((key, translation) -> {
            String current = merged.get(key);
            if (current == null || current.isBlank() || current.equals(english.get(key))) {
                merged.put(key, translation);
            }
        });
        locales.put("ru_ru", Map.copyOf(merged));
    }
}
