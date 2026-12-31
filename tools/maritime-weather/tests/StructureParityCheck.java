import friends.maritime.StructureResource;
import java.util.zip.ZipFile;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.util.datafix.DataFixers;

/** Run on the mapped game classpath with the Dungeons & Taverns and Discovery jars, in that order. */
public final class StructureParityCheck {
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        if (SharedConstants.getCurrentVersion().getDataVersion().getVersion() != 3955)
            throw new AssertionError("Review conversion rules for the new game data version");
        check(args[0], "nova_structures", 2806);
        check(args[1], "aeronauticsdiscovery", 5);
    }

    private static void check(String file, String namespace, int expectedCount) throws Exception {
        String prefix = "data/" + namespace + "/structure/";
        boolean balloon = namespace.equals("aeronauticsdiscovery");
        var fixer = DataFixers.getDataFixer();
        int checked = 0, simplified = 0;
        try (ZipFile jar = new ZipFile(file)) {
            var files = jar.entries();
            while (files.hasMoreElements()) {
                var entry = files.nextElement();
                String name = entry.getName();
                if (!name.startsWith(prefix) || !name.endsWith(".nbt")) continue;
                String path = name.substring(prefix.length(), name.length() - 4);
                if (balloon && !path.matches("village/[^/]+_construction_balloon")) continue;
                var id = ResourceLocation.fromNamespaceAndPath(namespace, path);
                CompoundTag source;
                try (var stream = jar.getInputStream(entry)) {
                    source = NbtIo.readCompressed(stream, NbtAccounter.create(192L << 20));
                }
                var copy = source.copy();
                int version = NbtUtils.getDataVersion(source, 500);
                boolean[] reduced = {false};
                var actual = StructureResource.convert(id, source, version, tag -> {
                    reduced[0] = tag != source;
                    return DataFixTypes.STRUCTURE.updateToCurrentVersion(fixer, tag, version);
                });
                if (!source.equals(copy)) throw new AssertionError("Modified input " + id);
                var expected = DataFixTypes.STRUCTURE.updateToCurrentVersion(fixer, copy, version);
                if (balloon) {
                    int entrances = 0;
                    for (Tag block : expected.getList("blocks", Tag.TAG_COMPOUND)) {
                        var be = ((CompoundTag) block).getCompound("nbt");
                        if ("minecraft:jigsaw".equals(be.getString("id"))
                                && "minecraft:building_entrance".equals(be.getString("name"))
                                && "minecraft:void".equals(be.getString("final_state"))) {
                            be.putString("final_state", "minecraft:structure_void");
                            entrances++;
                        }
                    }
                    if (entrances != 1) throw new AssertionError("Review entrance " + id);
                }
                if (!actual.equals(expected)) throw new AssertionError("Template mismatch " + id);
                if (reduced[0]) simplified++;
                checked++;
            }
        }
        if (checked != expectedCount || (!balloon && simplified == 0))
            throw new AssertionError("Review pinned templates " + namespace + " " + checked);
        System.out.println("PASS " + namespace + " checked " + checked + ", repeated tags reduced in " + simplified);
    }
}
