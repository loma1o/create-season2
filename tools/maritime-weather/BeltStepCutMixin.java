package friends.maritime.mixin;

import dev.throughmud.BeltExcavation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value=BeltExcavation.class, remap=false)
abstract class BeltStepCutMixin {
    // A stalled BnT belt must climb the existing obstacle rather than grade it
    // away and lower its support surface beneath the rigid chassis.
    // Keep reportDrive and all independently designated bucket/tool paths intact.
    @Redirect(method="tick", at=@At(value="INVOKE", target=
        "Ldev/throughmud/Ruts;stepAhead(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;D)Lnet/minecraft/core/BlockPos;"))
    private static BlockPos friends$leaveStepIntact(ServerLevel level, Vec3 point, Vec3 direction, double reach) {
        return null;
    }
}
