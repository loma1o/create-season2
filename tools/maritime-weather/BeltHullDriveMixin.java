package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.throughmud.BeltExcavation;
import dev.throughmud.FrontExcavation;
import dev.throughmud.GroundLoad;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(value=BeltExcavation.class,remap=false)
abstract class BeltHullDriveMixin {
    @WrapOperation(method="tick",at=@At(value="INVOKE",target="Ldev/throughmud/FrontExcavation;reportDrive(Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Lnet/minecraft/world/phys/Vec3;D)V"))
    private static void friends$driveHull(ServerSubLevel ship,Vec3 direction,double force,Operation<Void> original,
            ServerLevel level,@Local(ordinal=0) BeltExcavation.Contact contact) {
        original.call(ship,direction,force);
        // BnT reports tool effort but never runs the hull sweep used by native wheels.
        var velocity=Sable.HELPER.getVelocity(level,ship,contact.support());
        boolean blocked=velocity.dot(direction)<=0.62
            &&!GroundLoad.falling(velocity.y,velocity.horizontalDistance(),false);
        FrontExcavation.tick(level,ship,Direction.getNearest(direction.x,0,direction.z),
            direction,8,force,blocked,contact.tread());
    }
}
