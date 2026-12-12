import com.electronwill.nightconfig.core.*;
import com.electronwill.nightconfig.toml.TomlParser;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.magister.bookofdragons.config.ModCommonConfig;
import net.magister.liberanimalium.spawn.SpawnSettings;
import net.magister.liberanimalium.spawn.Census;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Exercises the original pinned classes without starting FML, Minecraft or a world. */
public final class NativeCheck {
    static int checks;
    static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    static CommentedConfig defaults(UnmodifiableConfig src) {
        var out = CommentedConfig.inMemory();
        src.valueMap().forEach((key, value) -> {
            if (value instanceof UnmodifiableConfig child) out.set(List.of(key), defaults(child));
            else if (value instanceof ModConfigSpec.ValueSpec spec) out.set(List.of(key), spec.getDefault());
            else throw new AssertionError("Unknown native spec entry " + key);
        });
        return out;
    }
    public static void main(String[] args) throws Exception {
        Path test = Path.of(args[0]);
        var spec = ModCommonConfig.SPEC;
        var config = defaults(spec.getSpec());
        var overrides = new TomlParser().parse(Files.readString(test.resolve("config/bookofdragons-common.toml")));
        var expected = Map.of("griefing", List.of("dragonsSetFire", "dragonsBreakBlocks"), "grabbing", List.of("grabPlayers"));
        check(overrides.valueMap().keySet().equals(expected.keySet()), "Unexpected configuration sections");
        for (var entry : expected.entrySet()) {
            UnmodifiableConfig section = overrides.get(entry.getKey());
            check(section.valueMap().keySet().equals(new HashSet<>(entry.getValue())), "Unexpected override keys");
            for (String key : entry.getValue()) {
                check(Boolean.TRUE.equals(section.get(key)), "Native capability must be enabled: " + key);
                config.set(List.of(entry.getKey(), key), section.get(key));
            }
        }
        // Native isCorrect also checks generated comments; populate those without allowing value corrections.
        int[] corrections = {0};
        spec.correct(config, (action, path, before, after) -> corrections[0]++);
        check(corrections[0] == 0 && spec.isCorrect(config), "Pinned native schema rejects configuration values");
        var constructor = Class.forName("net.neoforged.fml.config.LoadedConfig").getDeclaredConstructors()[0];
        constructor.setAccessible(true);
        spec.acceptConfig((IConfigSpec.ILoadedConfig) constructor.newInstance(config, null, null));
        check(ModCommonConfig.dragonsMaySetFire(), "Native ignition unavailable");
        check(ModCommonConfig.dragonsMayBreakBlocks(), "Native block destruction unavailable");
        check(ModCommonConfig.dragonsMayGrabPlayers(), "Native player grabbing unavailable");
        check(ModCommonConfig.incapacitationOn(), "Native pet recovery changed");
        check(ModCommonConfig.strangerReactionShare() == 1.0f, "Native reactions changed");
        check(ModCommonConfig.windOn(), "Optional native wind setting changed");
        var json = JsonParser.parseString(Files.readString(test.resolve("config/paxi/datapacks/friends_dragons_balance/data/bookofdragons/spawn_settings.json"))).getAsJsonObject();
        var s = SpawnSettings.parse(json, "bookofdragons");
        SpawnSettings.installAll(Map.of("bookofdragons", s));
        check(SpawnSettings.of("bookofdragons").equals(s), "Native host settings installation failed");
        check(s.enabled() && s.periodTicks() == 1200, "Native spawn cadence changed");
        check(s.roostlessRadius() == 512 && s.densityRadius() == 256, "Native search radii changed");
        check(s.densityCap() == 6 && s.speciesShare() == 0.35, "Density budget not accepted");
        check(s.despawn().unwatchedTicks() == 6000 && s.despawn().chancePerTick() == 0.0005, "Despawn changed");
        check(s.guard().homeRadius() == 192 && s.guard().livedTicks() == 36000, "Home protection changed");
        for (int players = 1; players <= 5; players++) {
            check(s.roostlessCap(players) == 10 + 2 * (players - 1), "Regional player scaling");
            for (double abundance : new double[]{0, 0.25, 0.5, 1}) {
                double exact = s.roostlessCap(players) * s.speciesShare() * abundance;
                for (double roll : new double[]{0, 0.2, 0.5, 0.999999}) {
                    int cap = s.speciesRoostlessShare(players, abundance, roll);
                    check(cap >= Math.floor(exact) && cap <= Math.ceil(exact), "Species cap rounding");
                }
            }
        }
        // Verify the actual census semantics: owned/roosted entries are not wandering wild stock.
        var at = new Vec3(0, 144, 0);
        var wild = new Census.Entry("bookofdragons", "bookofdragons:nightfury", true, false, at, 0);
        var roosted = new Census.Entry("bookofdragons", "bookofdragons:nightfury", true, true, at, 0);
        var owned = new Census.Entry("bookofdragons", "bookofdragons:nightfury", false, false, at, 0);
        var distant = new Census.Entry("bookofdragons", "bookofdragons:nightfury", true, false, new Vec3(513, 144, 0), 0);
        var census = new Census(List.of(wild, roosted, owned, distant));
        check(census.roostless("bookofdragons", at, 512) == 1, "Census regional boundary or ownership semantics changed");
        check(census.near("bookofdragons", at, 256) == 2, "Density must include wild roosted residents");
        System.out.println("PASS: " + checks + " native config/spawn/census assertions; no FML, game or world started");
    }
}
