package friends.maritime.mixin;
import com.simibubi.create.content.contraptions.ContraptionHandlerClient;
import friends.maritime.CannonPickRay;
import net.createmod.catnip.data.Couple;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=ContraptionHandlerClient.class,remap=false)
abstract class CannonPickRayMixin {
    @Inject(method="getRayInputs",at=@At("RETURN"),cancellable=true)
    private static void friends$nearCannonFirst(LocalPlayer player,CallbackInfoReturnable<Couple<Vec3>> result) {
        result.setReturnValue(CannonPickRay.repair(player,result.getReturnValue()));
    }
}
