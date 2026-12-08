package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.antopfr.advancedweather.client.state.ClientWeatherState;
import net.antopfr.advancedweather.weather.WeatherTypes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = LevelRenderer.class, remap = false)
abstract class SnowfallRangeMixin {
    @Shadow private ClientLevel level;
    @Unique private boolean friends$sparseSnow;

    @ModifyConstant(method = "renderSnowAndRain", constant = @Constant(intValue = 5))
    private int friends$fastRadius(int radius) {
        var weather = ClientWeatherState.getCurrentWeather();
        friends$sparseSnow = level.dimension() == Level.OVERWORLD
                && (weather == WeatherTypes.SNOW || weather == WeatherTypes.BLIZZARD);
        return friends$sparseSnow ? 10 : radius;
    }

    @ModifyConstant(method = "renderSnowAndRain", constant = @Constant(intValue = 10))
    private int friends$fancyRadius(int radius) {
        // Vanilla indexes a 32x32 direction table centred at (16,16).
        return friends$sparseSnow ? 15 : radius;
    }

    @WrapOperation(method = "renderSnowAndRain", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getHeight(Lnet/minecraft/world/level/levelgen/Heightmap$Types;II)I"))
    private int friends$thinSnowColumns(Level world, Heightmap.Types type, int x, int z, Operation<Integer> original) {
        if (friends$sparseSnow) {
            // Stable in world coordinates. Select one column from every 2x2 square.
            int hash = (x >> 1) * 0x632be5ab ^ (z >> 1) * 0x85157af5;
            hash ^= hash >>> 16;
            if ((hash & 3) != ((x & 1) | ((z & 1) << 1))) return Integer.MAX_VALUE;
        }
        return original.call(world, type, x, z);
    }
}
