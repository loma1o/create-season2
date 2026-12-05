package friends.maritime.mixin;
import friends.maritime.Wind;
import friends.maritime.LocalSea;
import dev.ashok.sablewaves.ocean.OceanConditions;
import dev.ashok.sablewaves.physics.BoatWaveHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = BoatWaveHooks.class, remap = false)
abstract class BoatMixin {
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
