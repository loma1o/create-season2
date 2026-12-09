package friends.maritime.mixin;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.tonicarter.cameramonitoring.compat.SableCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = SableCompat.class, remap = false)
abstract class PanelLensMixin {
    @Inject(method = "lens", at = @At("HEAD"), cancellable = true)
    private static void friends$worldLens(Object local, Object owner, CallbackInfoReturnable<Object> ci) {
        if (local instanceof Vec3 point && owner instanceof BlockEntity block && block.getLevel() != null
                && SableCompanion.INSTANCE.getContaining(block.getLevel(), block.getBlockPos()) instanceof ClientSubLevel ship) {
            ci.setReturnValue(ship.renderPose().transformPosition(point));
        }
    }
}
