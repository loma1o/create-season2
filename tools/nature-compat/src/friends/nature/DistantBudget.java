package friends.nature;

import com.seibel.distanthorizons.api.DhApi;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(value=Dist.CLIENT,modid="friends_nature_compat")
public final class DistantBudget {
    private static long last;
    private static int frames, bad, good;
    private static double x,z;
    private static Double owned;
    private static boolean disabled;

    static double limit(){return owned==null?0:owned;}
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut event){reset();}
    private static void reset(){
        frames=bad=good=0;
        last=0;
        if(owned!=null) apply(false);
    }
    private static void apply(boolean low){
        try {
            var config=DhApi.Delayed.configs;
            if(config==null)return;
            var ratio=config.multiThreading().threadRuntimeRatio();
            // Never replace an active Chunky override or raise a user's lower setting.
            if(owned!=null && !owned.equals(ratio.getApiValue()))owned=null;
            if(owned!=null && (!low || ratio.getTrueValue()<=owned)){
                ratio.clearValue();
                owned=null;
            }
            if(low && owned==null && ratio.getApiValue()==null && ratio.getTrueValue()>.72
                && ratio.getCanBeOverrodeByApi() && ratio.setValue(.72,"Create Friends"))owned=.72;
        }catch(RuntimeException|LinkageError failure){
            disabled=true;
            com.mojang.logging.LogUtils.getLogger().warn("Adaptive DH budget unavailable",failure);
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event){
        if(disabled)return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.screen!=null || !mc.isWindowActive() || mc.isPaused()){
            if(last!=0 || owned!=null)reset();
            return;
        }
        long now=System.nanoTime();
        if(last==0){last=now;x=mc.player.getX();z=mc.player.getZ();return;}
        frames++;
        long dt=now-last;
        if(dt<2_000_000_000L)return;
        double dx=mc.player.getX()-x,dz=mc.player.getZ()-z;
        x=mc.player.getX();z=mc.player.getZ();
        double seconds=dt/1e9;
        boolean fastTravel=dx*dx+dz*dz>144*seconds*seconds;
        double fps=frames/seconds;
        if(fps<42 || fastTravel){
            good=0;
            if(++bad>=2){apply(true);bad=0;}
        }else{
            bad=0;
            if(fps>=50 || dx*dx+dz*dz<1){
                if(++good>=3){if(owned!=null)apply(false);good=0;}
            }else good=0;
        }
        frames=0;last=now;
    }
}
