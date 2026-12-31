package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.Sable;
import friends.maritime.VillageDetail;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep every event and its first plume. Only thin the extra copies in that burst.
 * The cooking particles, signal height, Sable movement and collision stay native. */
@Mixin(CampfireBlockEntity.class)
abstract class CampfireBurstMixin {
    @WrapWithCondition(method = "particleTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/CampfireBlock;makeParticles(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;ZZ)V"),
        require = 1, allow = 1)
    private static boolean friends$keepCampfirePuff(Level level, BlockPos pos, boolean signal, boolean extra,
                                                    @Local(ordinal = 0) int index) {
        if (index == 0 || extra || !level.isClientSide()) return true;
        var mc = Minecraft.getInstance();
        if (level != mc.level || !mc.gameRenderer.getMainCamera().isInitialized()) return true;
        var eye = mc.gameRenderer.getMainCamera().getPosition();
        return VillageDetail.keepPuff(index, pos.distToCenterSqr(eye))
                || Sable.HELPER.getContaining(level, pos) != null;
    }
}
