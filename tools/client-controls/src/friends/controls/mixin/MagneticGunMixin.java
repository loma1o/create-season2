package friends.controls.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;

/** The tool also checks keyPlayerList after testing its real, rebindable rotate key. */
@Pseudo
@Mixin(targets = "com.enxv.aeronauticsstructuretool.client.tool.MagneticGunClientController", remap = false)
abstract class MagneticGunMixin {
    @Redirect(method = "isRotateKeyDown(Lnet/minecraft/client/Minecraft;)Z",
            slice = @Slice(from = @At(value = "FIELD",
                    target = "Lnet/minecraft/client/Options;keyPlayerList:Lnet/minecraft/client/KeyMapping;")),
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"),
            require = 0, allow = 1)
    private static boolean friendsControls$ignorePlayerList(KeyMapping playerList) {
        return false;
    }
}
