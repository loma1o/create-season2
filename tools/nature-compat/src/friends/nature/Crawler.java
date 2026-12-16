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


import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.sounds.*;
import net.minecraft.network.syncher.*;

// One entity and one navigator. Segments are animated exclusively by the client.
public final class Crawler extends Monster {
 static final Supplier<EntityType<Crawler>> TYPE=DeepHunter.TYPES.register("cave_centipede",()->
  EntityType.Builder.of(Crawler::new,MobCategory.MONSTER).sized(1.02f,.52f).clientTrackingRange(6).build("friends_nature_compat:cave_centipede"));
 private static final EntityDataAccessor<Boolean> WALL=SynchedEntityData.defineId(Crawler.class,EntityDataSerializers.BOOLEAN);
 static void register(IEventBus bus){
  bus.addListener(Crawler::attributes);bus.addListener(Crawler::spawn);
 }
 private static void attributes(EntityAttributeCreationEvent e){
  e.put(TYPE.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,24).add(Attributes.MOVEMENT_SPEED,.30)
    .add(Attributes.ARMOR,3).add(Attributes.ATTACK_DAMAGE,5).add(Attributes.FOLLOW_RANGE,20).build());
 }
 private static void spawn(RegisterSpawnPlacementsEvent e){
  e.register(TYPE.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Crawler::valid,RegisterSpawnPlacementsEvent.Operation.REPLACE);
 }
 static boolean valid(EntityType<Crawler> type,ServerLevelAccessor l,MobSpawnType reason,BlockPos pos,RandomSource random){
  if(reason!=MobSpawnType.NATURAL&&reason!=MobSpawnType.CHUNK_GENERATION)return true;
  return l.getLevel().dimension()==Level.OVERWORLD&&pos.getY()>=-144&&pos.getY()<=48&&!l.canSeeSky(pos)
   &&!l.getBiome(pos).is(Biomes.DEEP_DARK)&&Monster.checkMonsterSpawnRules(type,l,reason,pos,random)
   &&l.getLevel().getEntitiesOfClass(Crawler.class,new net.minecraft.world.phys.AABB(pos).inflate(48),Crawler::isAlive).isEmpty();
 }
 private Crawler(EntityType<? extends Crawler> t,Level l){super(t,l);xpReward=6;}
 @Override protected void defineSynchedData(SynchedEntityData.Builder b){super.defineSynchedData(b);b.define(WALL,false);}
 @Override protected PathNavigation createNavigation(Level level){return new WallClimberNavigation(this,level);}
 @Override public boolean onClimbable(){return entityData.get(WALL);}
 @Override public void tick(){
  super.tick();
  if(!level().isClientSide)entityData.set(WALL,horizontalCollision&&!isInWater()&&getTarget()!=null);
 }
 @Override protected void registerGoals(){
  goalSelector.addGoal(0,new FloatGoal(this));
  goalSelector.addGoal(2,new MeleeAttackGoal(this,1.14,false));
  goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.8));
  targetSelector.addGoal(1,new HurtByTargetGoal(this));
  targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
 }
 @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource s){return SoundEvents.SILVERFISH_HURT;}
 @Override protected SoundEvent getDeathSound(){return SoundEvents.SILVERFISH_DEATH;}
 @Override protected void playStepSound(BlockPos pos,net.minecraft.world.level.block.state.BlockState state){
  playSound(SoundEvents.SILVERFISH_STEP,.48f,.64f+random.nextFloat()*.13f);
 }
}
