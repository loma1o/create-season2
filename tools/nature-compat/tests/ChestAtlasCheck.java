package friends.nature;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.lang.reflect.Proxy;
import org.betterx.bclib.client.textures.SpriteLister;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

// Optional TSVs: boot, unfiltered reload, filtered reload. Key, dimensions and pixel bytes per sprite.
public final class ChestAtlasCheck {
    private static final String BLOCKS = "minecraft:textures/atlas/blocks.png\t";
    private static final String CHEST = "minecraft:textures/atlas/chest.png\t";

    private static Resource pixels(String pack) {
        return new Resource(null, () -> { throw new AssertionError("Unexpected decoding"); }) {
            @Override public String sourcePackId() { return pack; }
        };
    }

    // Exercise the runtime adapter separately from the directory membership checks.
    private static void route() {
        var vanilla=ResourceLocation.withDefaultNamespace("entity/chest/normal");
        var end=ResourceLocation.fromNamespaceAndPath("betterend","entity/chest/normal");
        var block=ResourceLocation.withDefaultNamespace("block/chest/normal");
        var plain=pixels("vanilla");
        var custom=pixels("file/custom.zip");
        var received=new ArrayList<String>();
        SpriteSource.SpriteSupplier supplier = loader -> { throw new AssertionError(); };
        SpriteSource listing=new SpriteSource() {
            @Override public SpriteSourceType type() { return null; }
            @Override public void run(ResourceManager resources, Output out) {
                out.add(vanilla,plain);
                out.add(vanilla,custom);
                out.add(end,plain);
                out.add(block,plain);
                out.add(vanilla,supplier);
                out.removeAll(end::equals);
            }
        };
        new ChestAtlasSource(listing).run(null,new SpriteSource.Output() {
            @Override public void add(ResourceLocation id, Resource resource) {
                received.add(id+"/"+resource.sourcePackId());
            }
            @Override public void add(ResourceLocation id, SpriteSource.SpriteSupplier item) {
                assert item==supplier;
                received.add("supplier");
            }
            @Override public void removeAll(Predicate<ResourceLocation> filter) {
                assert filter.test(end) && !filter.test(vanilla);
                received.add("filter");
            }
        });
        assert received.equals(List.of(vanilla+"/file/custom.zip",end+"/vanilla",block+"/vanilla",
                "supplier","filter")) : received;
    }

    private static Map<String,String> inventory(String path) throws Exception {
        var entries = new HashMap<String,String>();
        try (var reader = Files.newBufferedReader(Path.of(path))) {
            for (String line; (line=reader.readLine())!=null;) {
                int n = line.indexOf('\t', line.indexOf('\t')+1);
                if (n<0 || entries.put(line.substring(0,n),line.substring(n+1))!=null)
                    throw new AssertionError("Invalid or repeated key in " + path);
            }
        }
        return entries;
    }

    // Run the real BCLib lister over the filenames from the unfiltered reload.
    // Only the resource directory is synthetic. No GPU or decoded images are needed here.
    @SuppressWarnings("unchecked")
    private static void replay(Map<String,String> initial, Map<String,String> old) {
        Map<ResourceLocation,Resource> directory=new HashMap<>();
        Map<ResourceLocation,Resource> expected=new HashMap<>();
        var plain=pixels("vanilla");
        var custom=pixels("file/QA.zip");
        for (String key : old.keySet()) {
            if (!key.startsWith(BLOCKS) || initial.containsKey(key)) continue;
            var id=ResourceLocation.parse(key.substring(BLOCKS.length()));
            assert id.getPath().startsWith("entity/chest/") : id;
            directory.put(id.withPrefix("textures/").withSuffix(".png"),plain);
            if (!ChestAtlasSource.redundant(id.getNamespace(), id.getPath())) expected.put(id,plain);
        }
        assert !expected.isEmpty() && expected.size()<directory.size();
        var test=ResourceLocation.withDefaultNamespace("entity/chest/test_override");
        directory.put(test.withPrefix("textures/").withSuffix(".png"),custom);
        expected.put(test,custom);
        ResourceManager manager=(ResourceManager)Proxy.newProxyInstance(ResourceManager.class.getClassLoader(),
                new Class<?>[]{ResourceManager.class},(p,m,a)-> {
                    if (!"listResources".equals(m.getName())) throw new AssertionError(m);
                    assert "textures/entity/chest".equals(a[0]) : a[0];
                    var predicate=(Predicate<ResourceLocation>)a[1];
                    assert directory.keySet().stream().allMatch(predicate);
                    return directory;
                });
        var actual=new HashMap<ResourceLocation,Resource>();
        new ChestAtlasSource(new SpriteLister("entity/chest")).run(manager,new SpriteSource.Output(){
            @Override public void add(ResourceLocation id, Resource resource) {
                if (actual.put(id,resource)!=null) throw new AssertionError(id);
            }
            @Override public void add(ResourceLocation id,SpriteSource.SpriteSupplier supplier) {
                throw new AssertionError(id);
            }
            @Override public void removeAll(Predicate<ResourceLocation> filter) {
                throw new AssertionError();
            }
        });
        assert actual.equals(expected);
        System.out.printf("BCLib replay: %d of %d stock entries retained, plus the custom pack override.%n",
                actual.size()-1, directory.size()-1);
    }

    public static void main(String[] args) throws Exception {
        if (!ChestAtlasCheck.class.desiredAssertionStatus()) throw new AssertionError("run with -ea");
        route();
        assert ChestAtlasSource.redundant("minecraft","entity/chest/normal");
        assert ChestAtlasSource.redundant("everycomp","entity/chest/q/example");
        for (String ns : new String[]{"betterend", "bclib", "other", "x_everycomp", "minecraft_extra"})
            assert !ChestAtlasSource.redundant(ns, "entity/chest/normal");
        for (String p : new String[]{"block/chest/normal","entity/chest","entity/chestplate/normal",
                "copy/entity/chest/normal", "chest_opened", "item/chest"})
            assert !ChestAtlasSource.redundant("minecraft", p);
        if (args.length==0) return;
        assert args.length==2 || args.length==3;
        var initial=inventory(args[0]);
        var old=inventory(args[1]);
        replay(initial,old);
        if (args.length==2) return;
        var filtered=inventory(args[2]);
        assert old.entrySet().containsAll(initial.entrySet());
        assert filtered.entrySet().containsAll(initial.entrySet());
        assert old.entrySet().containsAll(filtered.entrySet());
        int skipped=0, kept=0;
        for (var entry : old.entrySet()) {
            String key=entry.getKey();
            if (initial.containsKey(key)) continue;
            assert key.startsWith(BLOCKS) : key;
            String id=key.substring(BLOCKS.length());
            assert entry.getValue().equals(initial.get(CHEST+id)) : id;
            String[] parts=id.split(":",2);
            if (ChestAtlasSource.redundant(parts[0],parts[1])) {
                assert !filtered.containsKey(key) : id;
                skipped++;
            } else {
                assert filtered.containsKey(key) : id;
                kept++;
            }
        }
        assert skipped>0 && kept>0;
        System.out.printf("All boot entries intact. Redundant chest copies skipped %d, preserved %d.%n", skipped, kept);
    }
}
