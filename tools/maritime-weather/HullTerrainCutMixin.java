package friends.maritime.mixin;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.throughmud.FrontExcavation;
import dev.throughmud.LooseningData;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
@Mixin(value = FrontExcavation.class, remap = false)
abstract class HullTerrainCutMixin {
    // Only explicitly configured blades/rippers can use a hull-shaped cutting volume.
    // Dedicated mounted buckets, their companion plots and contraptions keep their own paths.
    @WrapOperation(method = "collectPlot", at = @At(value = "INVOKE", target =
        "Ldev/throughmud/FrontExcavation$HullSweep;collect(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/AABB;Ljava/util/Set;)V"))
    private static void friends$toolsOnly(@Coerce Object sweep, ServerLevel level, AABB bounds,
            Set<BlockPos> targets, Operation<Void> original, @Local LooseningData.Setting setting) {
        if (setting != null) original.call(sweep, level, bounds, targets);
    }
}
