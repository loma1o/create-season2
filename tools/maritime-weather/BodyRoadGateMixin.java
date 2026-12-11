package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import friends.maritime.BodyCutScope;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(targets="dev.throughmud.FrontExcavation$HullSweep",remap=false)
abstract class BodyRoadGateMixin {
    @WrapOperation(method="collect(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/AABB;Ljava/util/Set;ZLjava/util/Map;Lnet/minecraft/world/phys/Vec3;Z)V",at=@At(value="INVOKE",target="Ldev/throughmud/Ruts;roadTarget(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean friends$bodySoilOnly(ServerLevel level,BlockPos pos,BlockState state,Operation<Boolean> original) {
        return original.call(level,pos,state)&&(!BodyCutScope.active()||BodyCutScope.soft(level,pos,state));
    }
}
