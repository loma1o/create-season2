import java.nio.charset.StandardCharsets;
import java.util.zip.ZipFile;
import com.cloudworks.api.recipeparser.dsl.TemplateTokenizer;
import com.cloudworks.api.recipeparser.dsl.TemplateParser;

public final class ParserCheck {
    static boolean parse(String jar) throws Exception {
        try (ZipFile zip = new ZipFile(jar)) {
            var entry = zip.getEntry("cloudworks/recipe_parser/templates/avaritia_no_consume_catalyst_shaped.rpml");
            String text = new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
            if (!text.contains("avaritia:no_consume_catalyst_shaped")) throw new AssertionError("Recipe type changed");
            return new TemplateParser(new TemplateTokenizer(text).tokenize()).parse() != null;
        }
    }
    public static void main(String[] args) throws Exception {
        boolean failed = false;
        try { parse(args[0]); } catch (RuntimeException expected) { failed = true; }
        if (!failed) throw new AssertionError("Original pinned template unexpectedly passed");
        if (!parse(args[1])) throw new AssertionError("Repaired template failed");
        System.out.println("PASS: actual pinned CloudWorks tokenizer/parser rejects original and accepts repaired Avaritia template. No Minecraft startup.");
    }
}
