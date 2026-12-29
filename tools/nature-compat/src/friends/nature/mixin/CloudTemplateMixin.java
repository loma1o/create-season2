package friends.nature.mixin;

import com.cloudworks.api.recipeparser.RecipeParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Mirrors the Docker repair in memory. An edited template must always reach the original parser. */
@Mixin(value = RecipeParser.class, remap = false)
abstract class CloudTemplateMixin {
    @Shadow private InputStream openJarResource(String path) { throw new AssertionError(); }

    @ModifyArg(method = "loadTemplates", index = 2, require = 1, allow = 1, at = @At(value = "INVOKE",
        target = "Lcom/cloudworks/api/recipeparser/RecipeParser;parseTemplate(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lcom/cloudworks/api/recipeparser/dsl/Template;"))
    private String friends$shapedCatalyst(String mod, String type, String input) {
        if (!"avaritia".equals(mod) || !"no_consume_catalyst_shaped".equals(type)) return input;
        try {
            var sha = MessageDigest.getInstance("SHA-256");
            byte[] normalized = input.replace("\r\n", "\n").getBytes(StandardCharsets.UTF_8);
            if (!HexFormat.of().formatHex(sha.digest(normalized)).equals(
                    "0d6b40710bddfc945a7fd773d4c58fe4eff845d2eef66cbcb73d153b98efadb9")) return input;
            try (InputStream file = openJarResource("/cloudworks/recipe_parser/templates/minecraft_crafting_shaped.rpml")) {
                if (file == null) return input;
                byte[] shaped = file.readNBytes(413);
                if (!HexFormat.of().formatHex(sha.digest(shaped)).equals(
                        "da94180bd6654de0cf40b8685c8aaa4a37b47c7e10be736b113ebb05480b66ae")) return input;
                return new String(shaped, StandardCharsets.UTF_8)
                    .replace("minecraft:crafting_shaped", "avaritia:no_consume_catalyst_shaped");
            }
        } catch (IOException | NoSuchAlgorithmException ex) {
            return input;
        }
    }
}
