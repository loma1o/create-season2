package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import friends.maritime.DimensionWeatherVisual;
import friends.maritime.DimensionWeatherVisualClient;
import net.antopfr.advancedweather.weather.effect.types.ash_particles.AshOverlay;
import net.antopfr.advancedweather.weather.effect.types.ash_particles.AshParticleHandler;
import net.antopfr.advancedweather.weather.effect.types.brimstone_particles.BrimstoneOverlay;
import net.antopfr.advancedweather.weather.effect.types.brimstone_particles.BrimstoneParticleHandler;
import net.antopfr.advancedweather.weather.effect.types.chorus_petals.ChorusPetalHandler;
import net.antopfr.advancedweather.weather.effect.types.ground_fog.GroundFogParticle;
import net.antopfr.advancedweather.weather.effect.types.lava_rain.LavaRainHandler;
import net.antopfr.advancedweather.weather.effect.types.lava_rain.LavaRainSky;
import net.antopfr.advancedweather.weather.effect.types.void_rain.VoidRainHandler;
import net.antopfr.advancedweather.weather.effect.types.void_storm.VoidStormHandler;
import net.antopfr.advancedweather.weather.effect.types.void_storm.VoidStormOverlay;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value=LavaRainHandler.class,remap=false)
abstract class DimensionWeatherVisualLavaRainMixin {
    @ModifyArg(method="onClientTick",at=@At(value="INVOKE",
        target="Lnet/antopfr/advancedweather/weather/effect/types/lava_rain/LavaRainHandler;fallAsStreaks(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/phys/Vec3;FZ)I"),
        index=1,require=1,allow=1)
    private static Vec3 friends$upstream(Vec3 center) { return DimensionWeatherVisualClient.upstream(center,true); }

    @ModifyConstant(method="fallAsStreaks",constant=@Constant(doubleValue=18.0),require=2,allow=2)
    private static double friends$radius(double radius) { return DimensionWeatherVisual.LAVA_RADIUS; }

    @ModifyConstant(method="fallAsStreaks",constant=@Constant(doubleValue=26.0),require=1,allow=1)
    private static double friends$height(double height) { return DimensionWeatherVisual.LAVA_HEIGHT; }

    @ModifyConstant(method="fallAsStreaks",constant=@Constant(floatValue=36.0f),require=1,allow=1)
    private static float friends$count(float count) { return DimensionWeatherVisual.LAVA_ATTEMPTS; }

    @ModifyExpressionValue(method="fallAsStreaks",at=@At(value="INVOKE",target="Ljava/lang/Math;round(F)I"),require=1,allow=1)
    private static int friends$budget(int count) { return DimensionWeatherVisualClient.budget(count,DimensionWeatherVisual.MAX_LAVA_ATTEMPTS); }

    @WrapOperation(method="fallAsStreaks",at=@At(value="INVOKE",
        target="Lnet/antopfr/advancedweather/weather/effect/types/lava_rain/LavaRainSky;below(Lnet/minecraft/world/level/Level;IDI)Lnet/antopfr/advancedweather/weather/effect/types/lava_rain/LavaRainSky$Opening;"),require=1,allow=1)
    private static LavaRainSky.Opening friends$loadedCavern(Level level,int x,double y,int z,Operation<LavaRainSky.Opening> original) {
        return level.hasChunkAt(BlockPos.containing(x,y,z))?original.call(level,x,y,z):null;
    }
    @WrapOperation(method="fallAsStreaks",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V"),require=1,allow=1)
    private static void friends$emit(ClientLevel level,ParticleOptions type,boolean force,double x,double y,double z,
                                    double vx,double vy,double vz,Operation<Void> original) {
        DimensionWeatherVisualClient.emit(level,type,force,x,y,z,vx,vy,vz,original);
    }
}

@Mixin(value=VoidRainHandler.class,remap=false)
abstract class DimensionWeatherVisualVoidRainMixin {
    @ModifyArg(method="onClientTick",at=@At(value="INVOKE",
        target="Lnet/antopfr/advancedweather/weather/effect/types/void_rain/VoidRainHandler;fallAsStreaks(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/world/phys/Vec3;FZ)V"),
        index=1,require=1,allow=1)
    private static Vec3 friends$upstream(Vec3 center) { return DimensionWeatherVisualClient.upstream(center,false); }

    @ModifyConstant(method="fallAsStreaks",constant=@Constant(doubleValue=20.0),require=2,allow=2)
    private static double friends$radius(double radius) { return DimensionWeatherVisual.VOID_RADIUS; }

    @ModifyConstant(method="fallAsStreaks",constant=@Constant(doubleValue=14.0),require=1,allow=1)
    private static double friends$height(double height) { return DimensionWeatherVisual.VOID_HEIGHT; }

    @ModifyConstant(method="fallAsStreaks",constant=@Constant(doubleValue=10.0),require=1,allow=1)
    private static double friends$spread(double spread) { return DimensionWeatherVisual.VOID_SPREAD; }

    @ModifyConstant(method="fallAsStreaks",constant=@Constant(floatValue=30.0f),require=1,allow=1)
    private static float friends$count(float count) { return DimensionWeatherVisual.VOID_ATTEMPTS; }

    @ModifyExpressionValue(method="fallAsStreaks",at=@At(value="INVOKE",target="Ljava/lang/Math;round(F)I"),require=1,allow=1)
    private static int friends$budget(int count) { return DimensionWeatherVisualClient.budget(count,DimensionWeatherVisual.MAX_VOID_ATTEMPTS); }

    @WrapOperation(method="fallAsStreaks",at=@At(value="INVOKE",
        target="Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V"),require=1,allow=1)
    private static void friends$emit(ClientLevel level,ParticleOptions type,boolean force,double x,double y,double z,
                                    double vx,double vy,double vz,Operation<Void> original) {
        DimensionWeatherVisualClient.emit(level,type,force,x,y,z,vx,vy,vz,original);
    }
}

@Mixin(value=AshParticleHandler.class,remap=false)
abstract class DimensionWeatherVisualAshMixin {
    @ModifyConstant(method="onClientTick",constant=@Constant(intValue=96),require=1,allow=1)
    private static int friends$count(int count) { return DimensionWeatherVisual.ashCount(count); }
}

@Mixin(value=BrimstoneParticleHandler.class,remap=false)
abstract class DimensionWeatherVisualBrimstoneMixin {
    @ModifyExpressionValue(method="onClientTick",at=@At(value="FIELD",target="Lnet/antopfr/advancedweather/config/AWClientConfig;brimstoneCount:I"),require=1,allow=1)
    private static int friends$count(int count) { return DimensionWeatherVisual.brimstoneCount(count); }
}

@Mixin(value=VoidStormHandler.class,remap=false)
abstract class DimensionWeatherVisualMotesMixin {
    @ModifyConstant(method="spawnMotes",constant=@Constant(floatValue=28.0f),require=1,allow=1)
    private static float friends$count(float count) { return 35.0f; }
}

@Mixin(value={AshOverlay.class,BrimstoneOverlay.class},remap=false)
abstract class DimensionWeatherVisualNetherOverlayMixin {
    @ModifyArg(method="onClientTick",at=@At(value="INVOKE",
        target="Lfoundry/veil/api/client/render/shader/uniform/ShaderUniformAccess;setFloat(F)V",ordinal=1),index=0,require=1,allow=1)
    private static float friends$intensity(float strength) { return DimensionWeatherVisual.overlay(strength); }
}

@Mixin(value=VoidStormOverlay.class,remap=false)
abstract class DimensionWeatherVisualEndOverlayMixin {
    @ModifyArg(method="onClientTick",at=@At(value="INVOKE",
        target="Lfoundry/veil/api/client/render/shader/uniform/ShaderUniformAccess;setFloat(F)V",ordinal=0),index=0,require=1,allow=1)
    private static float friends$intensity(float strength) { return DimensionWeatherVisual.voidOverlay(strength); }
}

@Mixin(value=ChorusPetalHandler.class,remap=false)
abstract class DimensionWeatherVisualPetalsMixin {
    @ModifyConstant(method="onClientTick",constant=@Constant(floatValue=10.0f),require=1,allow=1)
    private static float friends$count(float count) { return 12.5f; }
}

@Mixin(value=GroundFogParticle.class,remap=false)
abstract class DimensionWeatherVisualEndMistMixin {
    @ModifyExpressionValue(method="tick",at=@At(value="FIELD",
        target="Lnet/antopfr/advancedweather/weather/effect/types/ground_fog/GroundFogParticle;baseAlpha:F"),require=1,allow=1)
    private float friends$endMist(float alpha) {
        ClientLevel level=Minecraft.getInstance().level;
        return DimensionWeatherVisual.endMistAlpha(alpha,level!=null&&level.dimension().equals(Level.END));
    }
}
