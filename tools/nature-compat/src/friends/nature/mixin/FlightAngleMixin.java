package friends.nature.mixin;

import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(PlayerRenderer.class)
abstract class FlightAngleMixin {
    // At parallel headings, rounding can put dot/(|a||b|) just outside acos's domain.
    // A NaN here contaminates the whole player matrix, including layers and copied poses.
    @ModifyArg(method="setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
        at=@At(value="INVOKE",target="Ljava/lang/Math;acos(D)D"),index=0,require=1)
    private double friends$flightCosine(double cos) {
        return Double.isFinite(cos) ? Math.clamp(cos,-1.0,1.0) : 1.0;
    }
}
