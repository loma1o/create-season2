import friends.maritime.StructureResource;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

/** The original, each reconstructed block and the fallback must be independent. */
public final class StructureResourceCheck {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static CompoundTag block(CompoundTag root, int index) {
        return root.getList("blocks", Tag.TAG_COMPOUND).getCompound(index);
    }

    private static void connectors(CompoundTag template) {
        var id = ResourceLocation.parse("nova_structures:trident_trials_monument/test");
        CompoundTag source = template.copy();
        ListTag palette = source.getList("palette", Tag.TAG_COMPOUND);
        palette.getCompound(0).putString("Name", "minecraft:jigsaw");
        palette.add(palette.getCompound(0).copy());
        for (int i = 0; i < 32; i++) {
            var be = new CompoundTag();
            be.putString("id", "minecraft:jigsaw");
            be.putString("name", "minecraft:bottom");
            be.putString("joint", "rollable");
            be.putString("target", "minecraft:empty");
            be.putString("pool", "nova_structures:trident_monument/pillar");
            be.putString("final_state", i % 2 == 0 ? "minecraft:air" : "minecraft:prismarine");
            be.putInt("placement_priority", 0);
            be.putInt("selection_priority", 0);
            if (i == 28) be.put("components", new CompoundTag());
            if (i == 29) be.putString("pool", "minecraft:empty");
            if (i == 30) block(source, i).putInt("state", 1);
            if (i == 31) be.putString("id", "minecraft:trial_spawner");
            block(source, i).put("nbt", be);
        }
        CompoundTag before = source.copy();
        CompoundTag result = StructureResource.convert(id, source, 3802, tag -> {
            for (int i = 0; i < 32; i++) check(block(tag, i).contains("nbt") == (i < 2 || i >= 28));
            return tag;
        });
        check(result.equals(before) && source.equals(before));
        block(result, 2).getCompound("nbt").remove("pool");
        check(block(result, 4).getCompound("nbt").contains("pool") && source.equals(before));
        AtomicInteger calls = new AtomicInteger();
        var fallback = StructureResource.convert(id, source, 3837, tag -> {
            if (calls.incrementAndGet() == 1) block(tag, 1).getCompound("nbt").remove("target");
            return tag;
        });
        check(calls.get() == 2 && fallback.equals(before) && source.equals(before));
        check(StructureResource.convert(id, source, 3953, tag -> tag) == source);
        var other = ResourceLocation.parse("nova_structures:other/test");
        check(StructureResource.convert(other, source, 3802, tag -> tag) == source);
    }

    public static void main(String[] args) {
        CompoundTag source = new CompoundTag();
        ListTag blocks = new ListTag(), palette = new ListTag();
        CompoundTag state = new CompoundTag();
        state.putString("Name", "minecraft:suspicious_gravel");
        palette.add(state);
        source.put("palette", palette);
        source.put("blocks", blocks);
        for (int i = 0; i < 32; i++) {
            CompoundTag entry = new CompoundTag(), be = new CompoundTag();
            ListTag pos = new ListTag();
            for (int v : new int[]{i, 1, 0}) pos.add(IntTag.valueOf(v));
            entry.put("pos", pos);
            entry.putInt("state", 0);
            be.putString("id", "minecraft:brushable_block");
            be.putString("LootTable", "nova_structures:archaelogy/conduit_ruin");
            if (i == 30) be.putLong("LootTableSeed", 5);
            if (i == 31) be.putString("LootTable", "nova_structures:archaelogy/crypt");
            entry.put("nbt", be);
            blocks.add(entry);
        }
        CompoundTag before = source.copy();
        ResourceLocation id = ResourceLocation.parse("nova_structures:conduit_ruin/room/test");
        CompoundTag result = StructureResource.convert(id, source, 3688, tag -> {
            check(block(tag, 0).contains("nbt") && !block(tag, 1).contains("nbt"));
            check(block(tag, 30).getCompound("nbt").getLong("LootTableSeed") == 5);
            check(block(tag, 31).getCompound("nbt").getString("LootTable").endsWith("/crypt"));
            return tag;
        });
        check(result.equals(before) && source.equals(before));
        block(result, 2).getCompound("nbt").remove("id");
        check(block(result, 1).getCompound("nbt").contains("id") && source.equals(before));
        for (int index : new int[]{0, 3}) {
            AtomicInteger calls = new AtomicInteger();
            CompoundTag fallback = StructureResource.convert(id, source, 3688, tag -> {
                if (calls.incrementAndGet() == 1) block(tag, index).putInt("state", 15);
                return tag;
            });
            check(calls.get() == 2 && fallback.equals(before) && source.equals(before));
        }
        check(StructureResource.convert(id, source, 3955, tag -> tag) == source);
        check(StructureResource.convert(ResourceLocation.parse("test:other"), source, 3688, tag -> tag) == source);
        CompoundTag door = block(source, 0).getCompound("nbt");
        door.putString("id", "minecraft:jigsaw");
        door.putString("name", "minecraft:building_entrance");
        door.putString("final_state", "minecraft:void");
        ResourceLocation balloon = ResourceLocation.parse("aeronauticsdiscovery:village/plains_construction_balloon");
        CompoundTag corrected = StructureResource.convert(balloon, source, 3955, tag -> tag);
        check(block(corrected, 0).getCompound("nbt").getString("final_state").equals("minecraft:structure_void"));
        check(door.getString("final_state").equals("minecraft:void"));
        check(StructureResource.convert(id, source, 3955, tag -> tag) == source);
        connectors(before);
        System.out.println("PASS archaeology, monument connectors, fallback and balloon scope");
    }
}
