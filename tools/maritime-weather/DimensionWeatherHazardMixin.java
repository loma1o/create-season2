package friends.maritime.mixin;

import friends.maritime.DimensionWeatherHazard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="net.antopfr.advancedweather.weather.effect.types.lava_rain.LavaRainBurn", remap=false)
abstract class DimensionWeatherHazardMixin {
    @ModifyConstant(method="lambda$onLevelTick$0", constant=@Constant(floatValue=0.35f), require=1, allow=1)
    private static float friends$burnChance(float original) {
        return DimensionWeatherHazard.BURN_CHANCE;
    }

    @ModifyConstant(method="lambda$onLevelTick$1", constant=@Constant(floatValue=3.0f), require=1, allow=1)
    private static float friends$burnDuration(float original) {
        return DimensionWeatherHazard.BURN_SECONDS;
    }

    // Preserve the native cavern check but avoid burning players under a nearby ceiling.
    @Inject(method="isExposed", at=@At("HEAD"), cancellable=true, require=1)
    private static void friends$roof(ServerLevel level, LivingEntity entity, CallbackInfoReturnable<Boolean> ci) {
        var cursor = new BlockPos.MutableBlockPos();
        int x = entity.getBlockX(), z = entity.getBlockZ();
        if (DimensionWeatherHazard.roofWithinReach(entity.getBoundingBox().maxY,
                level.getMinBuildHeight(), level.getMaxBuildHeight(),
                y -> Heightmap.Types.MOTION_BLOCKING.isOpaque().test(level.getBlockState(cursor.set(x, y, z))))) {
            ci.setReturnValue(false);
        }
    }
}
