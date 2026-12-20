package friends.nature;

import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(value=Dist.CLIENT, modid="friends_nature_compat")
public final class CabinAudio {
    private static volatile float gain=1;
    private static float target=1;
    private static SimpleSoundInstance drop;
    private static int age;
    private static java.lang.ref.WeakReference<ClientLevel> last=new java.lang.ref.WeakReference<>(null);

    public static float gain(SoundInstance sound) {
        float g=gain;
        if(g==1)return 1;
        var id=sound.getLocation();
        if(id.getNamespace().equals("friends_nature_compat")){
            String path=id.getPath();
            return path.startsWith("thunder_") || path.equals("surf") || path.equals("bird") ? g : 1;
        }
        return sound.getSource()==SoundSource.WEATHER ? g : 1;
    }

    private static BlockPos hit(Minecraft mc,Vec3 a,Vec3 b){
        if(!mc.level.hasChunkAt(BlockPos.containing(b)))return null;
        var result=mc.level.clip(new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
        return result.getType()==HitResult.Type.BLOCK ? result.getBlockPos() : null;
    }

    private static void silence(Minecraft mc){
        if(drop!=null)mc.getSoundManager().stop(drop);
        drop=null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        var level=mc.level;
        if(last.get()!=level || mc.player==null || level==null || level.dimension()!=Level.OVERWORLD){
            if(last.get()!=level)last=new java.lang.ref.WeakReference<>(level);
            silence(mc);
            gain=target=1;
            return;
        }
        if(mc.isPaused() || !level.tickRateManager().runsNormally())return;
        gain=CabinCurve.step(gain,target);
        if(drop!=null && ++age>=84)drop=null;
        if(mc.player.tickCount%5!=0)return;
        target=1;
        var eye=Sable.HELPER.projectOutOfSubLevel(level,mc.player.getEyePosition());
        if(mc.player.isUnderWater() || !level.hasChunkAt(BlockPos.containing(eye))){
            silence(mc);
            return;
        }
        var sky=eye.add(0,12,0);
        var ceiling=hit(mc,eye,sky);
        if(ceiling==null){silence(mc);return;}
        var ship=Sable.HELPER.getContaining(level,ceiling);
        if(ship!=null){
            int walls=0;
            for(var side:Direction.Plane.HORIZONTAL){
                var p=hit(mc,eye,eye.add(side.getStepX()*6,0,side.getStepZ()*6));
                if(p!=null && Sable.HELPER.getContaining(level,p)==ship)walls++;
            }
            target=CabinCurve.cover(walls);
        }
        float rain=level.getRainLevel(1);
        if(rain<=0.1f || !level.isRainingAt(BlockPos.containing(sky))){
            silence(mc);
            return;
        }
        // Sample the weather-facing layer, even with an interior ceiling below it.
        var p=hit(mc,sky,eye);
        if(p==null || Sable.HELPER.getContaining(level,p)!=ship){silence(mc);return;}
        var state=level.getBlockState(p);
        var s=state.getSoundType(level,p,null);
        boolean metal=s==SoundType.METAL || s==SoundType.COPPER || s==SoundType.ANVIL;
        boolean wood=s==SoundType.WOOD || state.is(BlockTags.PLANKS) || state.is(BlockTags.LOGS);
        if(!metal && !wood){silence(mc);return;}
        String id=metal?"roof_metal":"roof_wood";
        if(drop!=null){
            if(drop.getLocation().getPath().equals(id) && Sable.HELPER.getContaining(level,drop.getX(),drop.getZ())==ship)return;
            silence(mc);
        }
        // SoundEngineMixin in Sable wraps plot coordinates in MovingSoundInstanceDelegate.
        var sound=SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("friends_nature_compat",id));
        drop=new SimpleSoundInstance(sound,SoundSource.WEATHER,0.33f*rain,1,RandomSource.create(),
                p.getX()+0.5,p.getY()+0.5,p.getZ()+0.5);
        age=0;
        mc.getSoundManager().play(drop);
    }
}
