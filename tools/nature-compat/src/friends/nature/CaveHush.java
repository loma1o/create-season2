package friends.nature;
import io.github.jason13official.silent_caves.impl.common.entity.SilencingGolem;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
@net.neoforged.fml.common.EventBusSubscriber(value=net.neoforged.api.distmarker.Dist.CLIENT,modid="friends_nature_compat")
public final class CaveHush {
 public static volatile float gain=1;
 private static float target=1;
 @SubscribeEvent public static void tick(ClientTickEvent.Post e){
  var mc=Minecraft.getInstance();var p=mc.player;
  if(p==null||mc.level==null||p.isSpectator()||p.isCreative()||!p.isAlive()){gain=target=1;return;}
  if(p.tickCount%8==0){
   target=1;
   for(var g:mc.level.getEntitiesOfClass(SilencingGolem.class,p.getBoundingBox().inflate(32),SilencingGolem::isAlive))
    target=Math.min(target,Math.clamp((p.distanceTo(g)-5)/27,.22f,1f));
  }
  gain+=Math.clamp(target-gain,-.045f,.06f);
 }
}
