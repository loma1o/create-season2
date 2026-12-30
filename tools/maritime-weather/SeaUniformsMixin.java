package friends.maritime.mixin;

import friends.maritime.ShaderSea;
import net.antopfr.advancedweather.client.state.ClientWeatherState;
import net.antopfr.advancedweather.weather.WeatherTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import net.irisshaders.iris.gl.uniform.FloatSupplier;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.uniforms.CommonUniforms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.irisshaders.iris.uniforms.FrameUpdateNotifier;
import net.irisshaders.iris.shaderpack.properties.PackDirectives;

@Pseudo
@Mixin(value = CommonUniforms.class, remap = false)
abstract class SeaUniformsMixin {
    @Inject(method = "generalCommonUniforms", at = @At("TAIL"))
    private static void friends$uniforms(UniformHolder holder, FrameUpdateNotifier frames, PackDirectives pack, CallbackInfo ci) {
        ShaderSea.register(holder);
        friends.maritime.DhReadyMask.register(holder);
        holder.uniform1f(UniformUpdateFrequency.PER_TICK,"friendsStormLight",(FloatSupplier)()->{
            var level=Minecraft.getInstance().level;
            if(level==null || level.dimension()!=Level.OVERWORLD)return 0f;
            return Math.min(1f, level.getSkyFlashTime() * 0.5f);
        });
        holder.uniform1f(UniformUpdateFrequency.PER_FRAME,"friendsSkyRealm",(FloatSupplier)()->{
            var level=Minecraft.getInstance().level;
            if(level==null)return 0f;
            if(level.dimension()==Level.OVERWORLD)return 1f;
            return level.dimension().location().getNamespace().equals("northstar") ? -1f : 0f;
        });
        holder.uniform1f(UniformUpdateFrequency.PER_FRAME,"friendsSubmersion",
            (FloatSupplier)friends.maritime.Dive::density);
        holder.uniform1f(UniformUpdateFrequency.PER_FRAME,"friendsMistAmount",(FloatSupplier)()->{
            var mc=Minecraft.getInstance();
            if(mc.level==null || mc.level.dimension()!=Level.OVERWORLD ||
                mc.gameRenderer.getMainCamera().getFluidInCamera()!=FogType.NONE)return 0f;
            float t=mc.getTimer().getGameTimeDeltaPartialTick(false);
            return Math.min(1f,ClientWeatherState.presence(WeatherTypes.FOG,t)
                    +ClientWeatherState.presence(WeatherTypes.DENSE_FOG,t));
        });
        holder.uniform1f(UniformUpdateFrequency.PER_FRAME,"friendsMistFar",
            (FloatSupplier)()->ClientWeatherState.fogDistanceLerp.getCurrentFar());
        holder.uniform1f(UniformUpdateFrequency.PER_FRAME,"friendsMorningMist",
            (FloatSupplier)SeaUniformsMixin::friends$morningMist);
        holder.uniform1f(UniformUpdateFrequency.PER_FRAME,"friendsMistDay",(FloatSupplier)()->{
            var level=Minecraft.getInstance().level;
            if(level==null)return 0f;
            float sun=net.minecraft.util.Mth.cos(level.getSunAngle(1f));
            return net.minecraft.util.Mth.clamp(0.5f+sun*1.35f,0f,1f);
        });
        holder.uniform1f(net.irisshaders.iris.gl.uniform.UniformUpdateFrequency.PER_FRAME,
            "friendsCloudTime", (net.irisshaders.iris.gl.uniform.FloatSupplier)
                () -> (float)friends.maritime.WeatherClock.cloudSeconds());
        holder.uniform1f(net.irisshaders.iris.gl.uniform.UniformUpdateFrequency.PER_FRAME,
            "friendsCloudAltitude", (net.irisshaders.iris.gl.uniform.FloatSupplier)
                () -> 160.0f + net.antopfr.advancedweather.config.AWClientConfig.get().cloudHeightOffset);
    }

    @org.spongepowered.asm.mixin.Unique
    private static float friends$morningMist() {
        var client = Minecraft.getInstance();
        var level = client.level;
        var camera = client.gameRenderer.getMainCamera();
        if (level == null || level.dimension() != Level.OVERWORLD
                || camera.getFluidInCamera() != FogType.NONE) return 0f;
        long distance = Math.abs(Math.floorMod(level.getDayTime() + 11400L, 24000L) - 12000L);
        float dawn = Math.max(0f, 1f - distance / 2100f);
        if (dawn == 0f || !level.hasChunkAt(camera.getBlockPosition())
                || !level.canSeeSky(camera.getBlockPosition())) return 0f;
        float wind = net.antopfr.advancedweather.client.wind.ClientWind.localKmh();
        float breeze = Float.isFinite(wind) ? Math.clamp((wind - 3f) / 25f, 0f, 1f) : 0f;
        return 0.19f * dawn * dawn * (3f - 2f * dawn) * (1f - 0.85f * breeze)
                * (1f - level.getRainLevel(1f));
    }

    // AW publishes cover after the sky pass. Iris' shared custom-uniform cache updates
    // earlier, so cover must be sampled by each actual program when terrain is drawn.
    @Inject(method = "addDynamicUniforms", at = @At("TAIL"))
    private static void friends$ground(net.irisshaders.iris.gl.uniform.DynamicUniformHolder holder,
            net.irisshaders.iris.gl.state.FogMode fog, CallbackInfo ci) {
        friends.maritime.IrisGroundCover.register(holder);
    }
}
