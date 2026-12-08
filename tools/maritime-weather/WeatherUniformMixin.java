package friends.maritime.mixin;

import friends.maritime.ShipCover;
import net.antopfr.advancedweather.client.render.TerrainUniforms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TerrainUniforms.class, remap = false)
abstract class WeatherUniformMixin {
    @Inject(method = "set(Ljava/lang/String;[F)V", at = @At("HEAD"))
    private static void friends$remember(String name, float[] value, CallbackInfo ci) {
        if (net.neoforged.fml.ModList.get().isLoaded("iris")) friends.maritime.IrisGroundCover.capture(name,value);
        if (name.equals("AwSnow")) ShipCover.snow = value;
        if (name.equals("AwSnowMost")) ShipCover.sand = value[1] == 0f;
        if (name.equals("AwFrost")) ShipCover.frost = value;
    }
}
