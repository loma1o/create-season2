package friends.nature;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** A bound on empty sky specific to the shipped Create Friends 1024 noise router. */
@EventBusSubscriber(modid = "friends_nature_compat")
public final class KeepSky {
    private static final String PROFILE = "4d16abcf614bdad353e50bc7412b21d7e4ea8049abd29439d4c9984942f2012a";
    private static volatile boolean verified;

    @SubscribeEvent
    public static void start(ServerAboutToStartEvent event) {
        verified = false;
        if (KeepHeights.NATIVE) return;
        try {
            String actual = profile(event.getServer().getResourceManager());
            verified = PROFILE.equals(actual);
            LogUtils.getLogger().info("Mimicry sky bound enabled={} (router {})", verified, actual);
        } catch (IOException | NoSuchAlgorithmException e) {
            LogUtils.getLogger().debug("Using full-height Mimicry surveys", e);
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        verified = false;
    }

    public static boolean verified() { return verified; }

    private static String profile(ResourceManager resources) throws IOException, NoSuchAlgorithmException {
        var digest = MessageDigest.getInstance("SHA-256");
        for (String part : new String[]{"noise_settings/overworld", "density_function/overworld/depth",
                "density_function/overworld/offset", "density_function/overworld/base_3d_noise",
                "density_function/overworld/jaggedness", "density_function/overworld/factor",
                "density_function/overworld/sloped_cheese"}) {
            try (var stream = resources.open(ResourceLocation.withDefaultNamespace("worldgen/" + part + ".json"))) {
                digest.update(stream.readAllBytes());
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    public static int firstCell(int full, DensityFunction density, int x, int z) {
        // Only this router: above sea level the initial density is the terrain
        // density minus 0.703125. Both jaggedness and base 3D noise are zero.
        // Its slope is negative, caves can only remove material, and the same
        // wrapped column sampler is used as during native noise generation.
        int lo = 50; // first full eight-block cell above sea level (-256 + 50*8)
        int hi = full;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            double value = density.compute(new DensityFunction.SinglePointContext(x, mid * 8 - 256, z));
            if (!Double.isFinite(value)) return full;
            if (value > -0.75) lo = mid + 1;
            else hi = mid;
        }
        // Keep six entire extra cells above the terrain and water for aquifers.
        return Math.min(full, lo + 6);
    }
}
