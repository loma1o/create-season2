package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.throughmud.BeltExcavation;
import friends.maritime.BeltSlopeRuts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value = BeltExcavation.class, remap = false)
abstract class BeltSlopeContactMixin {
    private static double friends$slope(ServerSubLevel ship, BeltExcavation.TrackContact contact) {
        return contact.beltSupport() ? BeltSlopeRuts.slope(ship.logicalPose().transformNormal(new Vec3(0,1,0)).normalize().y) : 0;
    }
    @ModifyConstant(method="leaveTracks", constant=@Constant(doubleValue=0.25))
    private static double friends$slowSlope(double original, ServerLevel level, ServerSubLevel ship,
            @Coerce Object snapshot, @Local BeltExcavation.TrackContact contact) {
        return BeltSlopeRuts.speed(friends$slope(ship,contact));
    }
    @ModifyConstant(method="leaveTracks", constant=@Constant(doubleValue=0.0144))
    private static double friends$closerSlope(double original, ServerLevel level, ServerSubLevel ship,
            @Coerce Object snapshot, @Local BeltExcavation.TrackContact contact) {
        return BeltSlopeRuts.spacingSquared(friends$slope(ship,contact));
    }
    @WrapOperation(method="leaveTracks", at=@At(value="INVOKE", target=
        "Ldev/throughmud/Ruts;sweepBeltTrack(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;DDDD)V"))
    private static void friends$pressSlope(ServerLevel level, Vec3 previous, BlockPos pos, Vec3 hit,
            Vec3 direction, double width, double length, double pressure, double mass, Operation<Void> original,
            @Local(argsOnly=true) ServerSubLevel ship, @Local BeltExcavation.TrackContact contact) {
        if (!contact.beltSupport()) {
            original.call(level,previous,pos,hit,direction,width,length,pressure,mass);
            return;
        }
        double old=BeltSlopeRuts.enter(friends$slope(ship,contact));
        try { original.call(level,previous,pos,hit,direction,width,length,pressure,mass); }
        finally { BeltSlopeRuts.restore(old); }
    }
}
