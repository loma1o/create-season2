package friends.nature;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.minecraft.world.effect.*;

@EventBusSubscriber(modid="friends_nature_compat")
public final class Sanctuary {
 // Fowl Play's other twelve species already use their own avoidance sensors.
 private static final Set<String> BIRDS=Set.of(
  "alexsmobs:hummingbird","alexsmobs:blue_jay","alexsmobs:potoo",
  "fowlplay:penguin","ecologics:penguin","upgrade_aquatic:goose","autumnity:turkey",
  "naturalist:bird","naturalist:duck","naturalist:ostrich","naturalist:turkey",
  "naturalist:vulture","northstar:venus_vulture","simplymore:crow");
 @SubscribeEvent public static void avoid(EntityTickEvent.Post ev){
  if(!(ev.getEntity() instanceof PathfinderMob bird)||bird.level().isClientSide()||
     (bird.tickCount+bird.getId())%30!=0||!bird.isAlive()||bird.isNoAi()||bird.isPassenger()||
     bird.isVehicle()||bird.isLeashed()||bird instanceof OwnableEntity pet&&pet.getOwnerUUID()!=null||
     !BIRDS.contains(BuiltInRegistries.ENTITY_TYPE.getKey(bird.getType()).toString()))return;
  var scarecrow=BuiltInRegistries.ENTITY_TYPE.getOptional(net.minecraft.resources.ResourceLocation.parse("fowlplay:scarecrow")).orElse(null);
  if(scarecrow==null)return;
  Entity near=null;double best=144;
  for(Entity e:bird.level().getEntities(bird,bird.getBoundingBox().inflate(12),e->e.getType()==scarecrow&&e.isAlive())){
   double dist=bird.distanceToSqr(e);if(dist<best&&bird.hasLineOfSight(e)){near=e;best=dist;}
  }
  if(near==null)return;
  var away=DefaultRandomPos.getPosAway(bird,10,5,near.position());
  if(away!=null&&away.distanceToSqr(near.position())>best)
   bird.getNavigation().moveTo(away.x,away.y,away.z,1.15);
 }
 @SubscribeEvent public static void chill(LivingDamageEvent.Post ev){
  if(ev.getNewDamage()<=0||ev.getEntity().level().isClientSide())return;
  var source=ev.getSource().getDirectEntity();
  if(source instanceof Mob&&BuiltInRegistries.ENTITY_TYPE.getKey(source.getType()).toString().equals("born_in_chaos_v1:restless_spirit"))
   ev.getEntity().addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,20,0));
 }
}
