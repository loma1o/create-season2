package friends.maritime.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "dev.danzy.carwinch.content.winch.CarWinchRenderer", remap = false)
abstract class WinchRopeVisibilityMixin implements BlockEntityRenderer<BlockEntity> {
    // Match Simulated's rope winch: the strand can cross visible sections while
    // its owner block is hidden, and the camera/strand can use different ship spaces.
    @Override public boolean shouldRenderOffScreen(BlockEntity blockEntity) { return true; }
    @Override public boolean shouldRender(BlockEntity blockEntity, Vec3 camera) { return true; }
}
