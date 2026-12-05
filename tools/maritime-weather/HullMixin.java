package friends.maritime.mixin;
import friends.maritime.Wind;
import friends.maritime.LocalSea;
import dev.ashok.sablewaves.ocean.OceanConditions;
import dev.ashok.sablewaves.physics.WavePhysicsHooks;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(value = WavePhysicsHooks.class, remap = false)
abstract class HullMixin {
    @ModifyArgs(method = "onPrePhysicsTick", at = @At(value = "INVOKE",
        target = "Ldev/ashok/sablewaves/physics/WaveForceEngine;apply(Lnet/minecraft/server/level/ServerLevel;Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ldev/ryanhcode/sable/api/physics/handle/RigidBodyHandle;Ldev/ashok/sablewaves/ocean/OceanConditions;D)V"))
    private void shipConditions(Args args) {
        ServerLevel level = args.get(0);
        if (!Wind.active(level)) return;
        ServerSubLevel ship = args.get(1);
        var position = ship.logicalPose().position();
        var ocean = LocalSea.forObject(ship, level, position.x(), position.z(), args.get(3));
        ocean.update(level, args.get(4));
        args.set(3, ocean);
    }

    @ModifyArgs(method = "onPrePhysicsTick", at = @At(value = "INVOKE",
        target = "Ldev/ashok/sablewaves/visual/OceanEffects;tickWake(Lnet/minecraft/server/level/ServerLevel;Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ldev/ryanhcode/sable/api/physics/handle/RigidBodyHandle;Ldev/ashok/sablewaves/ocean/OceanConditions;DJ)V"))
    private void wakeConditions(Args args) {
        ServerLevel level = args.get(0);
        if (!Wind.active(level)) return;
        ServerSubLevel ship = args.get(1);
        var position = ship.logicalPose().position();
        args.set(3, LocalSea.forObject(ship, level, position.x(), position.z(), args.get(3)));
    }
}
