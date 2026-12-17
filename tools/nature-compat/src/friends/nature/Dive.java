package friends.nature;

import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

@EventBusSubscriber(modid="friends_nature_compat")
public final class Dive extends Goal {
 private static final String FLAG="friends_nature:diver";
 private final Ghast gh;
 private Player target;
 private int wait,limit,retry;
 private Dive(Ghast g){gh=g;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
 @SubscribeEvent(priority=EventPriority.LOWEST) public static void spawn(FinalizeSpawnEvent e){
  if(e.getEntity() instanceof Ghast g && g.getType()==EntityType.GHAST && e.getSpawnType()==MobSpawnType.NATURAL
      && g.level().dimension()==Level.NETHER && !e.isSpawnCancelled() && !g.getPersistentData().contains(FLAG))
   g.getPersistentData().putBoolean(FLAG,g.getRandom().nextInt(5)==0);
 }
 @SubscribeEvent public static void join(EntityJoinLevelEvent e){
  if(e.getLevel() instanceof ServerLevel && e.getEntity() instanceof Ghast g && g.getPersistentData().getBoolean(FLAG)){
   g.goalSelector.removeAllGoals(goal->goal instanceof Dive || goal.getClass().getName().equals("net.minecraft.world.entity.monster.Ghast$GhastShootFireballGoal"));
   g.goalSelector.addGoal(0,new Dive(g));
  }
 }
 @SubscribeEvent(priority=EventPriority.LOWEST) public static void hit(LivingIncomingDamageEvent e){
  if(e.getEntity() instanceof Player && e.getSource().is(DamageTypeTags.IS_EXPLOSION)
    && e.getSource().getDirectEntity() instanceof Ghast g && g.getPersistentData().getBoolean(FLAG)){
   e.setAmount(Math.min(14f,e.getAmount()));
   e.addReductionModifier(DamageContainer.Reduction.ARMOR,(container,reduction)->reduction*.65f);
  }
 }
 public boolean requiresUpdateEveryTick(){return true;}
 public boolean canUse(){
  if(gh.tickCount<retry||!(gh.getTarget() instanceof Player p)||gh.distanceToSqr(p)>1024||!gh.hasLineOfSight(p))return false;
  target=p;return true;
 }
 public boolean canContinueToUse(){
  return limit>0 && target!=null && target.isAlive() && !target.isSpectator() && !target.isCreative()
   && target.level()==gh.level() && gh.distanceToSqr(target)<1600 && gh.hasLineOfSight(target);
 }
 public void start(){wait=40;limit=140;gh.playSound(SoundEvents.GHAST_WARN,3f,.6f);gh.setCharging(true);}
 public void stop(){target=null;gh.setCharging(false);retry=gh.tickCount+50;gh.setDeltaMovement(gh.getDeltaMovement().scale(.2));}
 public void tick(){
  limit--;
  gh.lookAt(target,30,30);
  if(gh.tickCount%3==0)((ServerLevel)gh.level()).sendParticles(ParticleTypes.FLAME,gh.getX(),gh.getY(0.5),gh.getZ(),8,1.4,1.3,1.4,.04);
  gh.getMoveControl().setWantedPosition(gh.getX(),gh.getY(),gh.getZ(),0);
  if(wait-->0){gh.setDeltaMovement(gh.getDeltaMovement().scale(.6));return;}
  var delta=target.getBoundingBox().getCenter().subtract(gh.getBoundingBox().getCenter());
  if(delta.lengthSqr()<2.8*2.8){
   gh.level().explode(gh,gh.getX(),gh.getY(.5),gh.getZ(),4f,Level.ExplosionInteraction.NONE);
   gh.discard();return;
  }
  gh.setDeltaMovement(delta.normalize().scale(.64));
 }
}