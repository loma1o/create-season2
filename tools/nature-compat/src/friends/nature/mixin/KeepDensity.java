package friends.nature.mixin;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(NoiseChunk.class)
public interface KeepDensity {
    @Accessor("initialDensityNoJaggedness")
    DensityFunction friends$initialDensity();
}
