package friends.nature.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import friends.nature.KeepHeights;
import friends.nature.KeepSky;
import java.util.function.Predicate;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(NoiseBasedChunkGenerator.class)
abstract class KeepSkyMixin {
    // Change only the initial loop index, never NoiseSettings, the aquifer,
    // a block state or any height request outside this mod's private predicate.
    @ModifyVariable(method = "iterateNoiseColumn", index = 25, at = @At(value = "STORE", ordinal = 0),
            require = 1, allow = 1)
    private int friends$sky(int original, @Local(argsOnly = true) Predicate<?> stop,
            @Local(argsOnly = true, ordinal = 0) int x, @Local(argsOnly = true, ordinal = 1) int z,
            @Local NoiseChunk column) {
        if (!(stop instanceof KeepHeights) || original != 159 || !KeepSky.verified()) return original;
        var generator = (NoiseBasedChunkGenerator)(Object)this;
        if (!generator.stable(NoiseGeneratorSettings.OVERWORLD)) return original;
        return KeepSky.firstCell(original, ((KeepDensity)(Object)column).friends$initialDensity(), x, z);
    }
}
