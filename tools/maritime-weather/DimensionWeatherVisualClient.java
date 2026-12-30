package friends.maritime;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.antopfr.advancedweather.client.wind.ClientWind;
import net.antopfr.advancedweather.weather.effect.types.lava_rain.LavaRainSky;
import net.antopfr.advancedweather.weather.wind.WindField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class DimensionWeatherVisualClient {
    private DimensionWeatherVisualClient() {}

    public static Vec3 upstream(Vec3 center, boolean lava) {
        ClientLevel level=Minecraft.getInstance().level;
        if(level==null)return center;
        double height=lava?DimensionWeatherVisual.LAVA_HEIGHT:
            DimensionWeatherVisual.VOID_HEIGHT+0.5*DimensionWeatherVisual.VOID_SPREAD;
        if(lava) {
            var opening=LavaRainSky.below(level,Mth.floor(center.x),center.y+height,Mth.floor(center.z));
            if(opening!=null)height=Math.min(height,opening.roof()-0.3-center.y);
        }
        Vec3 wind=WindField.sample(level,ClientWind.direction(),center.x,center.y+height,center.z,0.0f).velocity();
        if(!Double.isFinite(wind.x)||!Double.isFinite(wind.z))return center;
        double drift=DimensionWeatherVisual.compensationScale(wind.x,wind.z,height-1.6,lava);
        return center.add(-wind.x*drift,0.0,-wind.z*drift);
    }

    public static int budget(int count,int cap) {
        boolean reduced=Minecraft.getInstance().options.particles().get()==ParticleStatus.DECREASED;
        return DimensionWeatherVisual.budget(count,reduced,cap);
    }

    public static void emit(ClientLevel level,ParticleOptions type,boolean force,double x,double y,double z,
                     double vx,double vy,double vz,Operation<Void> original) {
        if(level.hasChunkAt(BlockPos.containing(x,y,z))) {
            // The upstream source is bounded, but can be outside the vanilla 32-block emitter limit.
            original.call(level,type,true,x,y,z,vx,vy,vz);
        }
    }
}
