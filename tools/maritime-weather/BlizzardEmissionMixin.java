package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.antopfr.advancedweather.weather.effect.types.blizzard_particles.BlizzardParticleHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BlizzardParticleHandler.class, remap = false)
abstract class BlizzardEmissionMixin {
    @WrapOperation(method = "onClientTick", at = @At(value = "INVOKE",
            target = "Lnet/antopfr/advancedweather/util/PlayerChecks;isShielded(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
    private static boolean friends$checkFlakesAtSpawn(Level level, BlockPos player, Operation<Boolean> original) {
        // In the Overworld the provider checks the roof at each flake's own position.
        return level.dimension() != Level.OVERWORLD && original.call(level, player);
    }
}
