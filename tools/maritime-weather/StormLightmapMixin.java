package friends.maritime.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LightTexture.class)
abstract class StormLightmapMixin {
    // Interpolate from the same sky brightness as the non-flash branch.
    @ModifyConstant(method="updateLightTexture", constant=@Constant(floatValue=1f, ordinal=0),
        slice=@Slice(from=@At(value="INVOKE", target="Lnet/minecraft/client/multiplayer/ClientLevel;getSkyFlashTime()I")),
        require=1)
    private float friends$softLight(float full, @Local(index=3) float sky) {
        float base = sky * 0.95f + 0.05f;
        return base + (full - base) * 0.14f;
    }
}
