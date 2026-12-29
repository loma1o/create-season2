package friends.nature;

import com.seibel.distanthorizons.api.DhApi;
import com.seibel.distanthorizons.api.interfaces.config.IDhApiConfigValue;
import com.seibel.distanthorizons.core.config.Config;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

@EventBusSubscriber(value=Dist.CLIENT,modid="friends_nature_compat")
public final class DistantBudget {
    private static final String OWNER="Create Friends";
    private static long last, joined;
    private static int frames;
    private static double x,z;
    private static final HorizonPolicy policy=new HorizonPolicy();
    private static boolean disabled;

    public static float minimumOverdraw(float floor) {
        var entry=Config.Client.Advanced.Graphics.Culling.overdrawPrevention;
        return OWNER.equals(entry.getApiUser()) && entry.getTrueValue()<0f ? 0f : floor;
    }

    public static float vanillaFadeClip(float clip){
        var overdraw=Config.Client.Advanced.Graphics.Culling.overdrawPrevention;
        if(!OWNER.equals(overdraw.getApiUser()) || overdraw.getTrueValue()>=0f
                || Config.Client.Advanced.Debugging.lodOnlyMode.get())return clip;
        return HorizonPolicy.fadeClip(clip,Minecraft.getInstance().options.getEffectiveRenderDistance());
    }

    static double limit(){return throttled ? .72 : 0;}
    static int workers(){return applied;}
    private static int applied;
    private static boolean throttled;
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggingOut event){reset();}
    private static void reset(){
        frames=0;
        last=joined=0;
        policy.reset();
        apply(true);
    }

    // DH 3.5.0 exposes the writer name only on its backing entry. Respect other
    // writers even if their override happens to equal ours.
    private static <T extends Comparable<T>> boolean cap(IDhApiConfigValue<T> value,String writer,T target){
        T current=value.getApiValue();
        if(current!=null && !OWNER.equals(writer))return false;
        if(target==null || value.getTrueValue().compareTo(target)<=0){
            if(current!=null)value.clearValue();
            return false;
        }
        return target.equals(current) || (value.getCanBeOverrodeByApi() && value.setValue(target,OWNER));
    }
    private static void apply(boolean release){
        try {
            var config=DhApi.Delayed.configs;
            if(config==null)return;
            var radius=config.graphics().overdrawPreventionRadius();
            var writer=Config.Client.Advanced.Graphics.Culling.overdrawPrevention.getApiUser();
            // Only replace DH's automatic radius. Leave explicit choices and other mods alone.
            if(radius.getApiValue()==null || OWNER.equals(writer)){
                if(release || radius.getTrueValue()>=0f){
                    if(OWNER.equals(writer))radius.clearValue();
                }else if(radius.getApiValue()==null && radius.getCanBeOverrodeByApi()){
                    radius.setValue(0f,OWNER);
                }
            }
            var group=config.multiThreading();
            var count=group.threadCount();
            int before=applied;
            applied=cap(count,Config.Common.MultiThreading.numberOfThreads.getApiUser(),
                    release ? null : Integer.valueOf(policy.workers)) ? policy.workers : 0;
            throttled=cap(group.threadRuntimeRatio(),Config.Common.MultiThreading.threadRunTimeRatio.getApiUser(),
                    release || !policy.throttle ? null : Double.valueOf(.72));
            if(applied!=before)com.mojang.logging.LogUtils.getLogger().debug("Friends DH worker cap {} effective {}",applied,count.getValue());
        }catch(RuntimeException|LinkageError failure){
            disabled=true;
            com.mojang.logging.LogUtils.getLogger().warn("Adaptive DH budget unavailable",failure);
        }
    }
    @SubscribeEvent public static void frame(RenderFrameEvent.Post event){
        if(disabled)return;
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.level==null){
            if(joined!=0)reset();
            return;
        }
        long now=System.nanoTime();
        if(joined==0){joined=now;apply(false);}
        if(mc.screen!=null || !mc.isWindowActive() || mc.isPaused()){
            frames=0;last=0;
            return;
        }
        if(last==0){last=now;x=mc.player.getX();z=mc.player.getZ();return;}
        frames++;
        long dt=now-last;
        if(dt<2_000_000_000L)return;
        double dx=mc.player.getX()-x,dz=mc.player.getZ()-z;
        x=mc.player.getX();z=mc.player.getZ();
        double seconds=dt/1e9;
        policy.sample(frames/seconds,dx*dx+dz*dz>144*seconds*seconds);
        apply(false);
        frames=0;last=now;
    }
}
