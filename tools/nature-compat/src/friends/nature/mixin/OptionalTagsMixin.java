package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;
import net.minecraft.tags.TagLoader.EntryWithSource;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TagLoader.class, remap = false)
abstract class OptionalTagsMixin {
    @Inject(method = "load", at = @At("RETURN"))
    private void friends$optional(ResourceManager resources,
            CallbackInfoReturnable<Map<ResourceLocation, List<EntryWithSource>>> callback) {
        var tags = callback.getReturnValue();
        friends$fix(tags, "create:upright_on_belt", "mod/createbionics", "createbionics:replete_item");
        friends$fix(tags, "idas:has_structure/byg_redwood_biomes", "mod/idas", "byg:redwood_thicket");
        friends$fix(tags, "idas:has_structure/bygmohogany_biomes", "mod/idas", "byg:tropical_rainforest");
        friends$fix(tags, "idas:has_structure/bopmohogany_biomes", "mod/idas", "biomesoplenty:rainforest");
        friends$fix(tags, "idas:has_structure/bopredwood_biomes", "mod/idas", "biomesoplenty:redwood_forest");
    }

    private static void friends$fix(Map<ResourceLocation, List<EntryWithSource>> tags,
            String name, String source, String target) {
        var entries = tags.get(ResourceLocation.parse(name));
        if (entries == null) return;
        var iterator = entries.listIterator();
        while (iterator.hasNext()) {
            var row = iterator.next();
            var entry = row.entry();
            if (!row.remove() && source.equals(row.source()) && entry.isRequired()
                    && !entry.isTag() && target.equals(entry.getId().toString())) {
                iterator.set(new EntryWithSource(TagEntry.optionalElement(entry.getId()), source));
            }
        }
    }
}
