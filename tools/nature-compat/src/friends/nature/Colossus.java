package friends.nature;

import java.util.function.Supplier;
import io.github.jason13official.silent_caves.impl.common.entity.SilencingGolem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Colossus extends Monster {
 static final Supplier<EntityType<Colossus>> TYPE=DeepHunter.TYPES.register("stone_colossus",()->EntityType.Builder.of(Colossus::new,MobCategory.MONSTER)
   .sized(1.95f,3.35f).clientTrackingRange(8).build("friends_nature_compat:stone_colossus"));
 static void register(IEventBus bus){
  bus.addListener(Colossus::attributes);bus.addListener(Colossus::placement);
  FISH.register(bus);
 }
 static final DeferredRegister.Items FISH=DeferredRegister.createItems("friends_nature_compat");
 static {
  for(String name:new String[]{"opal_loach","echo_eel"})
   FISH.registerSimpleItem(name,new net.minecraft.world.item.Item.Properties().food(net.minecraft.world.food.Foods.COD));
 }
 static void attributes(EntityAttributeCreationEvent event){
  event.put(TYPE.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,96).add(Attributes.ARMOR,6)
    .add(Attributes.KNOCKBACK_RESISTANCE,.9).add(Attributes.MOVEMENT_SPEED,.19).add(Attributes.ATTACK_DAMAGE,12)
    .add(Attributes.FOLLOW_RANGE,16).add(Attributes.STEP_HEIGHT,1.1).build());
 }
 static void placement(RegisterSpawnPlacementsEvent event){
  event.register(io.github.jason13official.silent_caves.impl.common.registry.ModEntities.SILENCING_GOLEM,SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Colossus::valid,RegisterSpawnPlacementsEvent.Operation.REPLACE);
 }
 static boolean valid(EntityType<SilencingGolem> type,ServerLevelAccessor l,MobSpawnType reason,BlockPos pos,RandomSource random){
  if(reason!=MobSpawnType.NATURAL&&reason!=MobSpawnType.CHUNK_GENERATION)return true;
  if(pos.getY() < -160||pos.getY()>50||l.getLevel().dimension()!=Level.OVERWORLD||l.canSeeSky(pos)
    ||l.getBiome(pos).is(Biomes.DEEP_DARK)||!l.getBlockState(pos.below()).is(BlockTags.BASE_STONE_OVERWORLD)
    ||!Monster.checkMonsterSpawnRules(type,l,reason,pos,random))return false;
  ServerLevel server=l.getLevel();
  if(!server.hasChunksAt(pos.offset(-3,0,-3),pos.offset(3,0,3)))return false;
  for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)for(int y=0;y<5;y++)
   if(!l.isEmptyBlock(pos.offset(x,y,z)))return false;
  return server.getEntitiesOfClass(SilencingGolem.class,new net.minecraft.world.phys.AABB(pos).inflate(128),
    e->e.isAlive()&&e.distanceToSqr(Vec3.atCenterOf(pos))<=128*128).isEmpty();
 }
 private Colossus(EntityType<? extends Colossus> type,Level l){super(type,l);xpReward=18;}
 private static final EntityDataAccessor<Integer> STATE=SynchedEntityData.defineId(Colossus.class,EntityDataSerializers.INT);
 static final int SLEEP=0,WARN=1,CHASE=2,RAISE=3,REST=4,HOME=5;
 private Vec3 anchor;
 private Player focus;
 private int timer,repath,unseen;
 @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(STATE,SLEEP);}
 public int state(){return entityData.get(STATE);}
 public boolean dormant(){return state()==SLEEP;}
 private void phase(int next,int ticks){
  entityData.set(STATE,next);timer=ticks;repath=0;
  if(next!=CHASE&&next!=HOME)getNavigation().stop();
 }
 @Override public void addAdditionalSaveData(CompoundTag t){
  super.addAdditionalSaveData(t);
  if(anchor!=null)t.putLong("Hall",BlockPos.containing(anchor).asLong());
 }
 @Override public void readAdditionalSaveData(CompoundTag t){
  super.readAdditionalSaveData(t);
  if(t.contains("Hall"))anchor=Vec3.atBottomCenterOf(BlockPos.of(t.getLong("Hall")));
 }
 private boolean eligible(Player p){
  return p!=null&&p.level()==level()&&p.isAlive()&&!p.isSpectator()&&!p.isCreative()&&!p.isPassenger()
    &&!isAlliedTo(p)&&p.distanceToSqr(anchor)<=144&&Math.abs(p.getY()-anchor.y)<5;
 }
 private void warn(Player player){
  focus=player;unseen=0;phase(WARN,34);playSound(SoundEvents.DEEPSLATE_BREAK,1,.6f);
 }
 @Override public boolean hurt(DamageSource source,float amount){
  boolean hit=super.hurt(source,amount);
  if(hit&&!level().isClientSide&&dormant()&&source.getEntity() instanceof Player p){
   if(anchor==null)anchor=position();
   if(eligible(p))warn(p);
  }
  return hit;
 }
 private void returnHome(){focus=null;phase(HOME,180);}
 @Override protected void customServerAiStep(){
  super.customServerAiStep();
  if(anchor==null)anchor=position();
  if(timer>0)timer--;
  if(repath>0)repath--;
  if(dormant()){
   if(tickCount%20!=0)return;
   if(distanceToSqr(anchor)>9){returnHome();return;}
   var p=level().getNearestPlayer(this,7);
   if(eligible(p)&&hasLineOfSight(p))warn(p);
   return;
  }
  if(state()==HOME){
   if(distanceToSqr(anchor)<3||timer==0){
    // If a wall was built, settle locally instead of digging, teleporting or retrying forever.
    if(timer==0)anchor=position();
    phase(SLEEP,0);
   }else if(repath==0){getNavigation().moveTo(anchor.x,anchor.y,anchor.z,1);repath=30;}
   return;
  }
  if(!eligible(focus)||distanceToSqr(anchor)>100){returnHome();return;}
  double dist=distanceToSqr(focus);
  if(state()==WARN&&dist>64){returnHome();return;}
  getLookControl().setLookAt(focus,20,20);
  if(state()==WARN||state()==REST){
   if(timer==0)phase(CHASE,160);
   return;
  }
  if(state()==RAISE){
   if(timer==0){
    playSound(SoundEvents.STONE_BREAK,1,.55f);
    ((ServerLevel)level()).sendParticles(ParticleTypes.POOF,getX(),getY()+.25,getZ(),12,1,.12,1,.015);
    if(dist<12.25&&Math.abs(focus.getY()-getY())<2.5&&hasLineOfSight(focus)&&doHurtTarget(focus))
     focus.knockback(.75,getX()-focus.getX(),getZ()-focus.getZ());
    phase(REST,24);
   }
   return;
  }
  if(timer==0){returnHome();return;}
  if(dist<9&&hasLineOfSight(focus)){
   phase(RAISE,13);playSound(SoundEvents.STONE_HIT,1,.55f);return;
  }
  if(repath==0){
   if(hasLineOfSight(focus)){unseen=0;getNavigation().moveTo(focus,1.17);}
   else if(++unseen>=2){returnHome();return;}
   repath=20;
  }
 }
 @Override protected void dropCustomDeathLoot(ServerLevel l,DamageSource source,boolean recentlyHit){
  super.dropCustomDeathLoot(l,source,recentlyHit);
  if(recentlyHit)spawnAtLocation(Items.AMETHYST_SHARD,2+random.nextInt(4));
 }
}
