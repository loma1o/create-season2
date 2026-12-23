package friends.maritime.mixin;

import com.momosoftworks.coldsweat.data.codec.configuration.BiomeTempData;
import com.momosoftworks.coldsweat.data.codec.impl.ConfigData;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.momosoftworks.coldsweat.config.ConfigSettings", remap = false)
abstract class BiomeClimateMixin {
    // Cold Sweat 2.4.5 loads world.toml after the biome JSON registry.
    @Redirect(method = "lambda$static$59", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Ljava/util/Map;putAll(Ljava/util/Map;)V"))
    private static void preferBiomeProfiles(Map<Holder<Biome>, BiomeTempData> registry,
                                            Map<Holder<Biome>, BiomeTempData> defaults) {
        for (var entry : defaults.entrySet()) {
            var profile = registry.get(entry.getKey());
            if (profile == null || profile.configType() != ConfigData.Type.JSON) {
                registry.put(entry.getKey(), entry.getValue());
            }
        }
    }
}
