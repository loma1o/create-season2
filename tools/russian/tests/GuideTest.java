package friends.russian;

import com.rieno.gadgetsandgizmos.lib.documentation.MarkdownDocument;
import com.rieno.gadgetsandgizmos.lib.documentation.MarkdownDocument.Node;
import net.irisshaders.iris.shaderpack.LanguageMap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

/** Offline. Takes original Markdown files or directories with the shader's own lang/*.lang files. */
public final class GuideTest {
    private static void structure(List<Node> nodes, List<String> protectedParts) {
        for (var n : nodes) {
            var tag = n.tag();
            if (tag.matches("h[1-6]|a|img|code|pre|table|tr|th|td")) {
                String literal = tag.equals("code") || tag.equals("pre") ? n.text() : "";
                protectedParts.add(tag + new TreeMap<>(n.attributes()) + literal);
            }
            structure(n.children(), protectedParts);
        }
    }

    private static void guide(Path path) throws Exception {
        String en = Files.readString(path);
        String ru = Tables.markdown(en);
        if (en.equals(ru) || !ru.matches("(?s).*[А-Яа-яЁё]+.*")) throw new AssertionError(path);
        String lf = en.replace("\r\n", "\n");
        if (!Tables.markdown(lf.replace("\n", "\r\n")).equals(ru.replace("\r\n", "\n").replace("\n", "\r\n"))) {
            throw new AssertionError("Line endings: " + path);
        }
        if (!Tables.markdown(en + "change").equals(en + "change")) throw new AssertionError("Unpinned input");
        var doc = MarkdownDocument.parse(en);
        var localized = GuidePages.render(doc, en);
        if (localized.equals(doc)) throw new AssertionError("Heading IDs: " + path);
        List<String> a = new ArrayList<>(), b = new ArrayList<>();
        structure(doc.nodes(), a);
        structure(localized.nodes(), b);
        System.out.printf("%s: %d protected elements, %d links%n", path, a.size(), a.stream().filter(s -> s.startsWith("a{")).count());
        if (!a.equals(b)) {
            int i = 0;
            while (i < Math.min(a.size(), b.size()) && a.get(i).equals(b.get(i))) i++;
            throw new AssertionError(path + " #"+i+" "+a.stream().skip(i).limit(2).toList()+" != "+b.stream().skip(i).limit(2).toList());
        }
    }

    private static void shader(Path directory) throws Exception {
        var languages = new HashMap<String, Map<String, String>>();
        try (var files = Files.list(directory)) {
            for (var path : files.filter(f -> f.toString().endsWith(".lang")).toList()) {
                var props = new Properties();
                try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) { props.load(reader); }
                var entries = new TreeMap<String,String>();
                props.forEach((k,v) -> entries.put((String)k,(String)v));
                languages.put(path.getFileName().toString().replace(".lang","").toLowerCase(java.util.Locale.ROOT), entries);
            }
        }
        var en = new TreeMap<>(languages.get("en_us"));
        var ru = languages.getOrDefault("ru_ru", Map.of());
        Tables.addShaderLabels(languages);
        var modified = languages.get("ru_ru");
        if (modified == null || modified.equals(ru) || !languages.get("en_us").equals(en)) throw new AssertionError(directory);
        for (var entry : ru.entrySet()) {
            String key = entry.getKey(), value = entry.getValue();
            if (!value.isBlank() && !value.equals(en.get(key)) && !value.equals(modified.get(key))) {
                throw new AssertionError(key);
            }
        }
        // Run on a class path with a Mixin-transformed Iris to exercise the actual constructor.
        var iris = new LanguageMap(directory);
        if (!en.equals(iris.getTranslations("en_us")) || !modified.equals(iris.getTranslations("ru_ru"))) {
            throw new AssertionError("Iris mismatch " + directory);
        }
        System.out.printf("%s: %d changed, %d en, %d ru%n", directory, modified.entrySet().stream()
                .filter(p -> !p.getValue().equals(ru.get(p.getKey()))).count(), en.size(), modified.size());
    }

    public static void main(String[] args) throws Exception {
        var unknown = new HashMap<>(Map.of("en_us", Map.of("profile.High","High")));
        Tables.addShaderLabels(unknown);
        if (unknown.size()!=1) throw new AssertionError("Unknown pack was modified");
        int failures = 0;
        for (String arg : args) {
            Path path = Path.of(arg);
            try {
                if (Files.isDirectory(path)) shader(path);
                else guide(path);
            } catch (AssertionError err) {
                failures++;
                System.err.println(err);
            }
        }
        if (failures != 0 || args.length == 0) throw new AssertionError(failures + " errors in " + args.length + " files");
    }
}
