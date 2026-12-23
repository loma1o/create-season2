package friends.maritime.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ClientLevel.class)
abstract class SkyFlashMixin {
    @ModifyConstant(method="getSkyColor", constant=@Constant(floatValue=0.45f), require=1, allow=1)
    private float friends$quietSky(float vanilla) {
        return vanilla * 0.18f;
    }
}
