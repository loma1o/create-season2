package friends.maritime;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** Targeted fixes for resource templates in the 1.21.1 pack. */
public final class StructureResource {
    private static final Set<String> BALLOONS = Set.of(
            "village/desert_construction_balloon", "village/plains_construction_balloon",
            "village/savanna_construction_balloon", "village/snowy_construction_balloon",
            "village/taiga_construction_balloon");

    private static final Set<String> CONNECTOR_KEYS = Set.of("id", "joint", "name", "target",
            "pool", "final_state", "placement_priority", "selection_priority");

    private StructureResource() {}

    public static CompoundTag convert(ResourceLocation id, CompoundTag data, int version,
                                      UnaryOperator<CompoundTag> vanilla) {
        if (version == 3955 && id.getNamespace().equals("aeronauticsdiscovery")
                && BALLOONS.contains(id.getPath())) {
            return balloon(vanilla.apply(data));
        }
        if (!id.getNamespace().equals("nova_structures") || version < 3463 || version >= 3955
                || data.contains("palettes")) return vanilla.apply(data);
        ListTag blocks = data.getList("blocks", Tag.TAG_COMPOUND);
        if (blocks.size() < 17 || blocks.size() > 131072) return vanilla.apply(data);
        ListTag palette = data.getList("palette", Tag.TAG_COMPOUND);
        boolean monument = (version == 3802 || version == 3837)
                && id.getPath().startsWith("trident_trials_monument/");
        var samples = new HashMap<CompoundTag, Integer>();
        BitSet repeats = new BitSet();
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag entry = blocks.getCompound(i);
            if (!entry.contains("nbt", Tag.TAG_COMPOUND) || !entry.contains("state", Tag.TAG_INT)) continue;
            int state = entry.getInt("state");
            if (state < 0 || state >= palette.size()) continue;
            CompoundTag be = entry.getCompound("nbt");
            String name = palette.getCompound(state).getString("Name");
            if (!repeatable(name, be, monument)) continue;
            Integer first = samples.putIfAbsent(be, i);
            if (first != null && blocks.getCompound(first).getInt("state") == state) repeats.set(i);
        }
        if (repeats.cardinality() < 16) return vanilla.apply(data);

        // Only repeated archaeology tags and plain monument connectors qualify.
        // Positions, states, entities and one of every distinct tag stay in the
        // vanilla conversion. Validate them before restoring independent copies.
        CompoundTag trial = data.copy();
        ListTag input = trial.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = repeats.nextSetBit(0); i >= 0; i = repeats.nextSetBit(i + 1))
            input.getCompound(i).remove("nbt");
        CompoundTag result = vanilla.apply(trial);
        ListTag output = result.getList("blocks", Tag.TAG_COMPOUND);
        if (output.size() != blocks.size()) return vanilla.apply(data);
        for (int first : samples.values())
            if (!blocks.getCompound(first).equals(output.getCompound(first))) return vanilla.apply(data);
        for (int i = repeats.nextSetBit(0); i >= 0; i = repeats.nextSetBit(i + 1)) {
            CompoundTag entry = output.getCompound(i);
            if (entry.contains("nbt")) return vanilla.apply(data);
            entry.put("nbt", blocks.getCompound(i).getCompound("nbt").copy());
            if (!entry.equals(blocks.getCompound(i))) return vanilla.apply(data);
        }
        return result;
    }

    private static boolean repeatable(String name, CompoundTag be, boolean monument) {
        if (monument) {
            return "minecraft:jigsaw".equals(name) && name.equals(be.getString("id"))
                    && be.getString("pool").startsWith("nova_structures:trident_monument/")
                    && CONNECTOR_KEYS.equals(be.getAllKeys());
        }
        return be.size() == 2 && "minecraft:brushable_block".equals(be.getString("id"))
                && be.getString("LootTable").startsWith("nova_structures:archaelogy/")
                && ("minecraft:suspicious_gravel".equals(name) || "minecraft:suspicious_sand".equals(name));
    }

    private static CompoundTag balloon(CompoundTag data) {
        // The entrance jigsaw uses the nonexistent final state minecraft:void
        // in Discovery 2.4.0. A structure void leaves the street surface intact.
        ListTag blocks = data.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag entry = blocks.getCompound(i);
            if (!entry.contains("nbt", Tag.TAG_COMPOUND)) continue;
            CompoundTag be = entry.getCompound("nbt");
            if ("minecraft:jigsaw".equals(be.getString("id"))
                    && "minecraft:building_entrance".equals(be.getString("name"))
                    && "minecraft:void".equals(be.getString("final_state"))) {
                CompoundTag fixed = data.copy();
                fixed.getList("blocks", Tag.TAG_COMPOUND).getCompound(i)
                        .getCompound("nbt").putString("final_state", "minecraft:structure_void");
                return fixed;
            }
        }
        return data;
    }
}
