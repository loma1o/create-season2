package friends.maritime.mixin;
import friends.maritime.Wind;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import friends.maritime.LocalSea;
import friends.maritime.BiomeWaveResponse;
import friends.maritime.BiomeWaves;
import dev.ashok.sablewaves.SeaTags;
import dev.ashok.sablewaves.ocean.OceanConditions;
import dev.ashok.sablewaves.physics.BoatWaveHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = BoatWaveHooks.class, remap = false)
abstract class BoatMixin {
    // Waves 3 scans downwards starting one block above the hull. A trough
    // can put the whole scan under water. Recover only the connected free
    // surface, without lifting a boat through a roof or into a pool above it.
    @Inject(method = "waterSurfaceUnder(Lnet/minecraft/world/level/Level;DDD)D",
            at = @At("RETURN"), cancellable = true, require = 1)
    private static void friends$recoverTrough(Level level, double x, double y, double z,
                                               CallbackInfoReturnable<Double> result) {
        if (!Double.isNaN(result.getReturnValueD()) || !Wind.active(level)) return;
        var pos = BlockPos.containing(x, y, z).mutable();
        if (!level.hasChunkAt(pos)) return;
        int base = pos.getY();
        int end = Math.min(base + 9, level.getMaxBuildHeight() - 1);
        for (int h = base; h <= end; h++) {
            pos.setY(h);
            var state = level.getBlockState(pos);
            if (!state.getCollisionShape(level, pos).isEmpty()) return;
            if (SeaTags.isSeaWater(state.getFluidState())) continue;
            if (h >= base + 3 && state.getFluidState().isEmpty()) {
                // Match the native surface convention exactly (top water Y + 0.885).
                result.setReturnValue((h - 1) + 0.885);
            }
            return;
        }
    }

    @ModifyExpressionValue(method="ride",at=@At(value="INVOKE",target="Ldev/ashok/sablewaves/ocean/OceanConditions;totalAmplitude()D"),require=1)
    private double friends$boatShoalBudget(double value,@Local(argsOnly=true)OceanConditions ocean){
        return value/(((BiomeWaveResponse)(Object)ocean).friends$biomeWaveGain()*BiomeWaves.STRENGTH);
    }

    @ModifyExpressionValue(method="ride",at=@At(value="INVOKE",target="Ldev/ashok/sablewaves/physics/WaterProbe;isSeaBiome(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"),require=1)
    private boolean friends$inlandBoat(boolean original,@Local(argsOnly=true)Level level){
        return original||Wind.active(level);
    }

    @ModifyArgs(method = "onEntityTick", at = @At(value = "INVOKE", target =
        "Ldev/ashok/sablewaves/physics/BoatWaveHooks;ride(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Ldev/ashok/sablewaves/ocean/OceanConditions;)V"))
    private void boatConditions(Args args) {
        Level level = args.get(0);
        if (!Wind.active(level)) return;
        Entity boat = args.get(1);
        var ocean = LocalSea.forObject(boat, level, boat.getX(), boat.getZ(), args.get(2));
        ocean.update(level, 0.05);
        args.set(2, ocean);
    }
}
