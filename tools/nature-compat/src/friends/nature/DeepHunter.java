package friends.nature;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class DeepHunter extends Monster {
 static final String MOD="friends_nature_compat";
 static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,MOD);
 static final Supplier<EntityType<DeepHunter>> TYPE=TYPES.register("deep_hunter",()->EntityType.Builder.of(DeepHunter::new,MobCategory.MONSTER)
   .sized(1.15f,1.05f).clientTrackingRange(7).build(MOD+":deep_hunter"));
 static void register(IEventBus bus){
  Crawler.register(bus);
  TYPES.register(bus);
  bus.addListener(DeepHunter::attributes);
  bus.addListener(DeepHunter::spawn);
 }
 private static void attributes(EntityAttributeCreationEvent e){
  e.put(TYPE.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,36).add(Attributes.MOVEMENT_SPEED,.29)
   .add(Attributes.ATTACK_DAMAGE,7).add(Attributes.FOLLOW_RANGE,16).add(Attributes.STEP_HEIGHT,1).build());
 }
 private static void spawn(RegisterSpawnPlacementsEvent e){
  e.register(TYPE.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,DeepHunter::valid,RegisterSpawnPlacementsEvent.Operation.REPLACE);
 }
 static boolean valid(EntityType<DeepHunter> type,ServerLevelAccessor l,MobSpawnType reason,BlockPos pos,RandomSource random){
  if(reason!=MobSpawnType.NATURAL && reason!=MobSpawnType.CHUNK_GENERATION)return true;
  if(l.getLevel().dimension()!=Level.OVERWORLD||!CavePolicy.underground(pos.getY())||l.canSeeSky(pos)
    ||l.getBiome(pos).is(Biomes.DEEP_DARK)||!Monster.checkMonsterSpawnRules(type,l,reason,pos,random))return false;
  return l.getLevel().getEntitiesOfClass(DeepHunter.class,new net.minecraft.world.phys.AABB(pos).inflate(96),
    h->h.isAlive()&&h.distanceToSqr(Vec3.atCenterOf(pos))<=96*96).isEmpty();
 }
 private DeepHunter(EntityType<? extends DeepHunter> t,Level l){super(t,l);xpReward=8;}
 private LivingEntity prey;
 private Vec3 anchor;
 private int wait,wind,air,age,route,calm;
 public int crouchFrames;
 @Override protected boolean shouldDespawnInPeaceful(){return true;}
 @Override protected void registerGoals(){
  goalSelector.addGoal(0,new FloatGoal(this));
  goalSelector.addGoal(5,new RandomLookAroundGoal(this));
 }
 @Override public void handleEntityEvent(byte code){
  if(code==74)crouchFrames=16;
  else if(code==75)crouchFrames=0;
  else super.handleEntityEvent(code);
 }
 @Override public void tick(){
  super.tick();
  if(crouchFrames>0)crouchFrames--;
 }
 private boolean meal(ItemEntity i){
  var s=i.getItem();
  return i.isAlive()&&(s.is(Items.BEEF)||s.is(Items.PORKCHOP)||s.is(Items.MUTTON)||s.is(Items.RABBIT)||s.is(Items.CHICKEN));
 }
 private boolean stalkable(LivingEntity e){
  if(e==null||e.level()!=level()||!e.isAlive()||e.isPassenger()||e.isInvulnerable()||isAlliedTo(e))return false;
  if(e instanceof Player p)return !p.isCreative()&&!p.isSpectator()&&!p.isInvisible();
  if(e instanceof TamableAnimal t && t.isTame()||e instanceof OwnableEntity o&&o.getOwnerUUID()!=null||e.hasCustomName())return false;
  return e instanceof Bat || e.getType().is(DeepRules.RATS);
 }
 private void move(Vec3 to,double speed){
  if(route>0||distanceToSqr(to)>18*18)return;
  route=24;
  if(level().hasChunksAt(blockPosition().offset(-20,0,-20),blockPosition().offset(20,0,20)))
   getNavigation().moveTo(to.x,to.y,to.z,speed);
 }
 private void leave(int pause){
  if(wind>0)level().broadcastEntityEvent(this,(byte)75);
  wind=air=age=0;wait=pause;
  getNavigation().stop();
  if(prey!=null){
   Vec3 away=position().subtract(prey.position()).multiply(1,0,1).normalize();
   route=0;move(position().add(away.scale(5)),1.18);
  }
  prey=null;
 }
 private boolean bright(BlockPos pos){return level().getMaxLocalRawBrightness(pos)>=9;}
 private void hit(float damage){
  if(prey!=null&&distanceToSqr(prey)<4.0&&hasLineOfSight(prey)){
   swing(InteractionHand.MAIN_HAND);
   prey.hurt(damageSources().mobAttack(this),damage);
  }
  leave(50);
 }
 @Override protected void customServerAiStep(){
  super.customServerAiStep();
  if(anchor==null||distanceToSqr(anchor)>40*40)anchor=position();
  if(route>0)route--;
  if(wait>0){wait--;return;}
  if(bright(blockPosition())||getHealth()<=10&&prey!=null){
   if(prey!=null){leave(90);return;}
   if(tickCount%40==0){
    var to=net.minecraft.world.entity.ai.util.LandRandomPos.getPos(this,7,3);
    if(to!=null&&!bright(BlockPos.containing(to)))move(to,1.05);
   }
   return;
  }
  if(tickCount%12==0 && air==0){
   var food=level().getEntitiesOfClass(ItemEntity.class,getBoundingBox().inflate(7),this::meal).stream()
    .filter(this::hasLineOfSight).min(java.util.Comparator.comparingDouble(e->distanceToSqr(e))).orElse(null);
   if(food!=null){
    if(wind>0)level().broadcastEntityEvent(this,(byte)75);
    if(prey!=null){route=0;getNavigation().stop();}
    prey=null;wind=age=0;calm=50;
    if(distanceToSqr(food)<=3){
     var stack=food.getItem().copy();stack.shrink(1);
     if(stack.isEmpty())food.discard();else food.setItem(stack);
     getNavigation().stop();heal(4);wait=200;
    }else move(food.position(),1);
    return;
   }
  }
  if(calm>0){calm--;return;}
  if(getHealth()<=10){
   if(tickCount%60==0){
    var safe=net.minecraft.world.entity.ai.util.LandRandomPos.getPos(this,6,2);
    if(safe!=null&&!bright(BlockPos.containing(safe)))move(safe,1);
   }
   return;
  }
  if(prey==null){
   if(distanceToSqr(anchor)>14*14){move(anchor,1);return;}
   if(tickCount%20!=0)return;
   double best=16*16;
   for(var e:level().getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(15,5,15),this::stalkable)){
    double cost=distanceToSqr(e)*(e instanceof Player?1:.6);
    if(cost<best&&!bright(e.blockPosition())&&hasLineOfSight(e)){prey=e;best=cost;}
   }
   if(prey==null){
    if(tickCount%120==0 && getNavigation().isDone()){
     var to=net.minecraft.world.entity.ai.util.LandRandomPos.getPos(this,6,2);
     if(to!=null&&anchor.distanceToSqr(to)<144&&!bright(BlockPos.containing(to)))move(to,.65);
    }
    return;
   }
   getNavigation().stop();age=0;
  }
  double dist=distanceToSqr(prey);
  if(!stalkable(prey)||dist>256||++age>160||prey.distanceToSqr(anchor)>20*20||
      bright(prey.blockPosition())||!getSensing().hasLineOfSight(prey)){
   leave(50);return;
  }
  getLookControl().setLookAt(prey,30,30);
  if(air>0){
   if(dist<4)hit(12);else if(--air==0)leave(50);
   return;
  }
  if(wind>0){
   if(--wind==0){
    if(dist>100||!onGround()){leave(40);return;}
    if(dist<3.25){hit(7);return;}
    Vec3 jump=prey.position().subtract(position()).multiply(1,0,1).normalize().scale(Math.clamp(Math.sqrt(dist)*.16,.74,1.30));
    setDeltaMovement(jump.x,.42,jump.z);hasImpulse=true;air=14;
   }
  }else if(age>=16 && dist<=64 && onGround() && Math.abs(getY()-prey.getY())<2.1){
   getNavigation().stop();wind=16;level().broadcastEntityEvent(this,(byte)74);
   playSound(net.minecraft.sounds.SoundEvents.STONE_STEP,.55f,.65f);
   ((ServerLevel)level()).sendParticles(net.minecraft.core.particles.ParticleTypes.POOF,getX(),getY()+.1,getZ(),5,.36,.04,.36,.01);
  }else if(age>=16)move(prey.position(),.90);
 }
}
