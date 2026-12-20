package friends.nature;

import java.util.function.Predicate;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/** Limit only BCLib's extra directory scan. The chest atlas and explicit block sources stay intact. */
public record ChestAtlasSource(SpriteSource original) implements SpriteSource {
    public static boolean redundant(String namespace, String path) {
        if (!path.startsWith("entity/chest/")) return false;
        return switch (namespace) {
            case "atmospheric", "autumnity", "botania", "caverns_and_chasms", "ecologics",
                 "everycomp", "minecraft", "sophisticatedstorage", "thaumaturge", "upgrade_aquatic" -> true;
            default -> false; // BCLib, BetterEnd and unrelated namespaces keep the full scan.
        };
    }

    @Override public SpriteSourceType type() { return original.type(); }

    @Override public void run(ResourceManager resources, Output output) {
        original.run(resources, new Output() {
            @Override public void add(ResourceLocation id, Resource resource) {
                if (!redundant(id.getNamespace(), id.getPath()) || resource.sourcePackId().startsWith("file/"))
                    output.add(id, resource);
            }
            @Override public void add(ResourceLocation id, SpriteSupplier supplier) {
                output.add(id, supplier);
            }
            @Override public void removeAll(Predicate<ResourceLocation> filter) {
                output.removeAll(filter);
            }
        });
    }
}
