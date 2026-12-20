package friends.nature;

import dev.ryanhcode.sable.Sable;
import net.antopfr.advancedweather.client.wind.ClientWind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import sereneseasons.api.season.*;

@EventBusSubscriber(value=Dist.CLIENT, modid="friends_nature_compat")
public final class WeatherAudio {
    private static final RandomSource random=RandomSource.create();
    private static int shore,roof,wild,hull;
    private static long last=-1000;
    private static java.lang.ref.WeakReference<ClientLevel> previous=new java.lang.ref.WeakReference<>(null);

    private static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("friends_nature_compat",id));
    }

    public static boolean thunder(Level level,double x,double y,double z) {
        var client=Minecraft.getInstance();
        if(!client.isSameThread() || client.level!=level || level.dimension()!=Level.OVERWORLD) return false;
        var point=new Vec3(x,y,z);
        double d=client.gameRenderer.getMainCamera().getPosition().distanceTo(point);
        if(!Double.isFinite(d))return false;
        if(d>512)return true;
        boolean far=StormCurve.far(d,random.nextDouble());
        var next=new SimpleSoundInstance(sound(far?"thunder_far":"thunder_near"),SoundSource.WEATHER,
                StormCurve.gain(d),0.94f+random.nextFloat()*0.11f,random,point.x,point.y,point.z);
        int wait=StormCurve.delay(d);
        if(wait==0)client.getSoundManager().play(next);
        else client.getSoundManager().playDelayed(next,wait);
        return true;
    }

    private static void at(ClientLevel level,BlockPos pos,String id,SoundSource source,float volume){
        level.playLocalSound(pos,sound(id),source,volume,0.93f+random.nextFloat()*0.14f,false);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        var level=mc.level;
        var player=mc.player;
        if(level==null || player==null || mc.isPaused() || level.dimension()!=Level.OVERWORLD
                || !level.tickRateManager().runsNormally() || player.tickCount%20!=0)return;
        long now=level.getGameTime();
        if(previous.get()!=level || now<last) {
            previous=new java.lang.ref.WeakReference<>(level);
            shore=roof=hull=0; wild=3;
        }
        last=now;
        if(shore>0)shore--;
        if(roof>0)roof--;
        if(wild>0)wild--;
        if(hull>0)hull--;
        var eye=BlockPos.containing(player.getEyePosition());
        if(!level.hasChunkAt(eye) || player.isUnderWater())return;
        var rain=level.getRainLevel(1);
        var wind=AtmosphereCurve.breeze(ClientWind.localKmh());
        int light=level.getBrightness(LightLayer.SKY,eye);
        if(roof==0 && rain>0.1f){
            for(int i=1;i<=8;i++){
                var p=eye.above(i);
                var state=level.getBlockState(p);
                if(state.isAir()) continue;
                if(level.isRainingAt(p.above()) && !state.is(BlockTags.LEAVES)){
                    var s=state.getSoundType(level,p,null);
                    boolean metal=s==SoundType.METAL || s==SoundType.COPPER || s==SoundType.ANVIL;
                    if(metal || s==SoundType.WOOD || state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS)){
                        at(level,p,metal?"roof_metal":"roof_wood",SoundSource.WEATHER,0.33f*rain);
                        roof=5;
                    }
                }
                break;
            }
        }
        if(light<5 && !level.canSeeSky(eye)){
            if(wild==0){
                wild=10+random.nextInt(19);
                for(int i=0;i<8;i++){
                    var p=eye.offset(random.nextInt(13)-6,random.nextInt(5)+1,random.nextInt(13)-6);
                    if(!level.hasChunkAt(p) || !level.isEmptyBlock(p))continue;
                    var top=level.getBlockState(p.above());
                    if(top.is(BlockTags.BASE_STONE_OVERWORLD) || top.is(BlockTags.DRIPSTONE_REPLACEABLE)){
                        at(level,p,"drip",SoundSource.AMBIENT,0.22f);
                        break;
                    }
                }
            }
        } else if(wild==0 && rain<0.05f && wind<0.63f && level.isDay()){
            var season=SeasonHelper.getSeasonState(level).getSeason();
            wild=4;
            if(season!=Season.WINTER){
                for(int i=0;i<18;i++){
                    var p=eye.offset(random.nextInt(19)-9,random.nextInt(7),random.nextInt(19)-9);
                    if(!level.hasChunkAt(p) || !level.getBlockState(p).is(BlockTags.LEAVES)
                            || level.getBiome(p).value().coldEnoughToSnow(p)) continue;
                    at(level,p,"bird",SoundSource.AMBIENT,season==Season.SPRING?0.34f:0.23f);
                    wild=(season==Season.SPRING?12:season==Season.SUMMER?20:35)+random.nextInt(19);
                    break;
                }
            }
        }
        if(shore!=0 && hull!=0)return;
        var ship=Sable.HELPER.getTrackingOrVehicleSubLevel(player);
        if(light<6 && ship==null)return;
        for(int i=0;i<12;i++){
            int dx=random.nextInt(17)-8,dz=random.nextInt(17)-8;
            var p=eye.offset(dx,0,dz);
            if(!level.hasChunkAt(p))continue;
            var water=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p).below();
            if(Math.abs(water.getY()-eye.getY())>9 || !level.getFluidState(water).is(FluidTags.WATER)
                    || !level.getBiome(water).is(BiomeTags.IS_OCEAN))continue;
            if(ship!=null && hull==0 && (wind>0.22f || Sable.HELPER.getVelocity(level,ship,player.position()).lengthSqr()>0.25)){
                at(level,eye.below(2),"creak",SoundSource.AMBIENT,0.12f+0.13f*wind);
                hull=13+random.nextInt(17);
            }
            if(shore==0){
                var edge=water.offset(-Integer.signum(dx)*2,0,-Integer.signum(dz)*2);
                if(ship==null && (!level.hasChunkAt(edge) || !level.getBlockState(edge).isSolid()
                        || !level.getFluidState(edge).isEmpty()))continue;
                at(level,water.above(),"surf",SoundSource.AMBIENT,0.24f+0.29f*wind);
                shore=6+random.nextInt(4);
            }
            break;
        }
    }
}
