package friends.nature;

import net.antopfr.advancedweather.client.wind.ClientWind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;

@EventBusSubscriber(value=Dist.CLIENT, modid="friends_nature_compat")
public final class SeasonAir {
    private static final SoundEvent RUSTLE = SoundEvent.createVariableRangeEvent(
        ResourceLocation.fromNamespaceAndPath("presencefootstepsmono", "pf_presence.leaves.leaves_through"));
    private static final RandomSource random = RandomSource.create();
    private static float mist, target;
    private static int cooldown;
    private static final int PERIOD = 10;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        var level = client.level;
        var player = client.player;
        if (level == null || player == null || level.dimension()!=Level.OVERWORLD) {
            mist=target=0; cooldown=0; return;
        }
        if (client.isPaused() || !level.tickRateManager().runsNormally()) return;
        if (cooldown>0) cooldown--;
        mist += (target-mist)*0.035f;
        if (player.tickCount%PERIOD!=0) return;
        var eye=player.blockPosition().above();
        target=0;
        if (!level.hasChunkAt(eye) || player.isUnderWater()) return;
        var season=SeasonHelper.getSeasonState(level).getSeason();
        long t=Math.floorMod(level.getDayTime(),24000L);
        boolean sky=level.canSeeSky(eye);
        float wind=AtmosphereCurve.breeze(ClientWind.localKmh());
        if (sky && level.getBiome(eye).value().hasPrecipitation()) {
            float strength=switch(season) {
                case AUTUMN -> 1f;
                case SPRING -> 0.75f;
                case WINTER -> 0.5f;
                default -> 0.2f;
            };
            target=AtmosphereCurve.haze(t,strength,wind,level.getRainLevel(1));
        }
        // Probe a small patch twice per second. No world references or loops over loaded chunks.
        for(int i=0;i<28;i++) {
            var pos=eye.offset(random.nextInt(13)-6,random.nextInt(7)-1,random.nextInt(13)-6);
            if(!level.hasChunkAt(pos)) continue;
            var state=level.getBlockState(pos);
            if(!state.is(BlockTags.LEAVES)) continue;
            if(level.getBrightness(net.minecraft.world.level.LightLayer.SKY,pos)<6) continue;
            if(wind>0 && cooldown==0 && random.nextFloat()<0.55f+0.42f*wind) {
                float gain=season==Season.AUTUMN?0.85f:season==Season.WINTER?0.42f:0.70f;
                level.playLocalSound(pos,RUSTLE,SoundSource.WEATHER,gain*(float)Math.sqrt(wind),
                        0.72f+random.nextFloat()*0.22f,false);
                cooldown=19+random.nextInt(18)+(int)((1-wind)*25);
            }
            if(!level.isRaining() && wind<0.7f && level.isEmptyBlock(pos.below())
                    && level.getBiome(pos).value().hasPrecipitation()
                    && !level.getBiome(pos).value().coldEnoughToSnow(pos)) {
                if(season==Season.SUMMER && t>12200 && t<16100 && random.nextInt(3)==0)
                    level.addParticle(ParticleTypes.GLOW,pos.getX()+0.5,pos.getY()-0.7,pos.getZ()+0.5,0,0.008,0);
                if(season==Season.SPRING && t<11500 && random.nextInt(4)==0)
                    level.addParticle(ParticleTypes.FALLING_SPORE_BLOSSOM,pos.getX()+0.5,pos.getY()-0.1,pos.getZ()+0.5,0,-0.01,0);
            }
            break;
        }
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void fog(ViewportEvent.RenderFog event) {
        if (mist<0.005f || event.getType()!=FogType.NONE || event.getMode()!=FogRenderer.FogMode.FOG_TERRAIN
                || event.getFarPlaneDistance()<64 || event.getNearPlaneDistance()<event.getFarPlaneDistance()*0.55f) return;
        // Feather the start only. Leave the far plane, heavy weather and fluid fog intact.
        event.scaleNearPlaneDistance(1f-0.42f*mist);
        event.setCanceled(true);
    }
}
