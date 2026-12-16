package friends.nature;

import com.teamabnormals.caverns_and_chasms.common.entity.monster.Mime;
import com.teamabnormals.caverns_and_chasms.common.entity.monster.creeper.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid="friends_nature_compat")
public final class CavePursuit {
 private static final ResourceLocation ID=ResourceLocation.parse("friends_nature_compat:pursuit");
 @SubscribeEvent public static void join(EntityJoinLevelEvent e){
  var obj=e.getEntity();
  if(!(obj instanceof Mime || obj instanceof Peeper)||e.getLevel().isClientSide())return;
  var attr=obj instanceof Mime m?m.getAttribute(Attributes.ATTACK_DAMAGE):((Peeper)obj).getAttribute(Attributes.MOVEMENT_SPEED);
  if(attr!=null&&!attr.hasModifier(ID))
   attr.addTransientModifier(new AttributeModifier(ID,obj instanceof Mime?-.13:.31,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
 }
 @SubscribeEvent public static void tick(EntityTickEvent.Post e){
  var obj=e.getEntity();
  if(!(obj instanceof Peeper||obj instanceof Deeper)||obj.level().isClientSide()||!obj.isAlive())return;
  var c=(net.minecraft.world.entity.monster.Creeper)obj;
  var target=c.getTarget();
  if(c.isNoAi()||target==null||!target.isAlive()||!c.getSensing().hasLineOfSight(target))return;
  double d=c.distanceToSqr(target);
  if(c instanceof Peeper){
   if(d<10.24||d<22&&c.getSwelling(1)>0)c.setSwellDir(1);
  }else if(c.getSwellDir()>0&&d>1.44&&d<49&&c.onGround()){
   var dir=target.position().subtract(c.position()).multiply(1,0,1).normalize();
   var v=c.getDeltaMovement();
   if(v.horizontalDistanceSqr()<.025)c.setDeltaMovement(v.add(dir.scale(.075)));
  }
 }
}
