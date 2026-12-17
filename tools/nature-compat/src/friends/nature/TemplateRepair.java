package friends.nature;

import net.minecraft.nbt.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Predicate;

public final class TemplateRepair {
    private TemplateRepair() {}
    public static CompoundTag repair(CompoundTag root) {
        return repair(root, id -> BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id)));
    }

    // Only fix known legacy entries on template import, never live inventories or saved chunks.
    public static CompoundTag repair(CompoundTag root, Predicate<String> present) {
        var blocks=root.getList("blocks",Tag.TAG_COMPOUND);
        for(int i=0;i<blocks.size();i++) {
            var block=blocks.getCompound(i);
            if(!(block.get("nbt") instanceof CompoundTag tag))continue;
            if(tag.get("Items") instanceof ListTag items) {
                for(int slot=0;slot<items.size();slot++) {
                    var item=items.getCompound(slot);
                    String old=item.getString("id");
                    String replacement=switch(old) {
                        case "quark:frog_leg" -> "minecraft:chicken";
                        case "byg:emeraldite_shards" -> "minecraft:amethyst_shard";
                        case "artifacts:golden_hook" -> "minecraft:fishing_rod";
                        default -> null;
                    };
                    if(replacement!=null && !present.test(old))item.putString("id",replacement);
                }
            }
            if("minecraft:sculk_sensor".equals(tag.getString("id"))
                && tag.get("listener") instanceof CompoundTag listener
                && listener.contains("event_distance") && !listener.contains("selector")
                && !listener.contains("event") && listener.getInt("event_delay")==0)
                tag.remove("listener");
        }
        return root;
    }
}