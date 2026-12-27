package friends.controls.mixin;

import friends.controls.DrivingKeys;
import net.minecraft.core.BlockPos;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.letitwalk.client.PilotInput", remap = false)
abstract class PilotInputMixin {
    @Shadow private static BlockPos active;

    // One callback per transition. The third write clears control on world loss.
    @Inject(method = {"begin", "stop", "onClientTick"},
            at = @At(value = "FIELD", target = "Ldev/letitwalk/client/PilotInput;active:Lnet/minecraft/core/BlockPos;",
                    opcode = Opcodes.PUTSTATIC, shift = At.Shift.AFTER), require = 3, allow = 3)
    private static void friendsControls$pilotChanged(CallbackInfo ci) {
        DrivingKeys.setDriving(active != null);
    }
}
