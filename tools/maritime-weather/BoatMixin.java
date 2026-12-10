package friends.maritime.mixin;
import friends.maritime.Wind;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import friends.maritime.LocalSea;
import friends.maritime.BiomeWaveResponse;
import friends.maritime.BiomeWaves;
import dev.ashok.sablewaves.ocean.OceanConditions;
import dev.ashok.sablewaves.physics.BoatWaveHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = BoatWaveHooks.class, remap = false)
abstract class BoatMixin {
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
