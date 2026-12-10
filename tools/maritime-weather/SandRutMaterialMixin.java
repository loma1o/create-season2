package friends.maritime.mixin;

import dev.throughmud.SoilPatch;
import dev.throughmud.SoilWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SoilWorld.class, remap = false)
abstract class SandRutMaterialMixin {
    @Redirect(method = "commit(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Ldev/throughmud/SoilPatch;ZZZ)Z",
        at = @At(value = "INVOKE", ordinal = 0, target =
        "Lnet/minecraft/world/level/block/Block;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState friends$keepSand(Block fallback, ServerLevel level, BlockPos pos,
            BlockState material, SoilPatch patch, boolean rolling, boolean bucket, boolean preserve) {
        if (material.is(Blocks.SAND) || material.is(Blocks.RED_SAND)) return material;
        return fallback.defaultBlockState();
    }
}
