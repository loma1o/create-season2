package friends.nature;

import dev.ryanhcode.sable.Sable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(value=Dist.CLIENT, modid="friends_nature_compat")
public final class CabinAudio {
    private static volatile float gain=1;
    private static float target=1;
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

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();
        var level=mc.level;
        if(last.get()!=level || mc.player==null || level==null || level.dimension()!=Level.OVERWORLD){
            if(last.get()!=level)last=new java.lang.ref.WeakReference<>(level);
            gain=target=1;
            return;
        }
        if(mc.isPaused() || !level.tickRateManager().runsNormally())return;
        gain=CabinCurve.step(gain,target);
        if(mc.player.tickCount%5!=0)return;
        target=1;
        var eye=Sable.HELPER.projectOutOfSubLevel(level,mc.player.getEyePosition());
        if(mc.player.isUnderWater() || !level.hasChunkAt(BlockPos.containing(eye)))return;
        var ceiling=hit(mc,eye,eye.add(0,12,0));
        if(ceiling==null)return;
        var ship=Sable.HELPER.getContaining(level,ceiling);
        if(ship!=null){
            int walls=0;
            for(var side:Direction.Plane.HORIZONTAL){
                var p=hit(mc,eye,eye.add(side.getStepX()*6,0,side.getStepZ()*6));
                if(p!=null && Sable.HELPER.getContaining(level,p)==ship)walls++;
            }
            target=CabinCurve.cover(walls);
        }
    }
}
