package friends.nature;

import java.util.Set;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.common.Tags;

@EventBusSubscriber(modid="friends_nature_compat")
public final class Encounters {
 private static final Set<String> ALLOWED=Set.of("millipede_marauder","beetle_bulwark","moth_moontracker","silverfish_spectre","spider_prowler");
 private record Variant(TagKey<Biome> biome,ResourceLocation id){
  Variant(String tag,String type){this(TagKey.create(Registries.BIOME,ResourceLocation.parse(tag)),ResourceLocation.parse(type));}
 }
 private static final Variant[] VARIANTS={new Variant("endermanoverhaul:soulsand_valley_spawns","endermanoverhaul:soulsand_valley_enderman"),
   new Variant("endermanoverhaul:end_islands_spawns","endermanoverhaul:end_islands_enderman"),
   new Variant("endermanoverhaul:windswept_hills_spawns","endermanoverhaul:windswept_hills_enderman"),
   new Variant("endermanoverhaul:flower_fields_spawns","endermanoverhaul:flower_fields_enderman"),
   new Variant("endermanoverhaul:swamp_spawns","endermanoverhaul:swamp_enderman"),
   new Variant("endermanoverhaul:savanna_spawns","endermanoverhaul:savanna_enderman"),
   new Variant("endermanoverhaul:warped_forest_spawns","endermanoverhaul:warped_forest_enderman"),
   new Variant("endermanoverhaul:coral_spawns","endermanoverhaul:coral_enderman"),
   new Variant("endermanoverhaul:nether_wastes_spawns","endermanoverhaul:nether_wastes_enderman"),
   new Variant("endermanoverhaul:desert_spawns","endermanoverhaul:desert_enderman"),
   new Variant("endermanoverhaul:snowy_spawns","endermanoverhaul:snowy_enderman"),
   new Variant("endermanoverhaul:ice_spikes_spawns","endermanoverhaul:ice_spikes_enderman"),
   new Variant("endermanoverhaul:end_spawns","endermanoverhaul:end_enderman"),
   new Variant("endermanoverhaul:badlands_spawns","endermanoverhaul:badlands_enderman"),
   new Variant("endermanoverhaul:crimson_forest_spawns","endermanoverhaul:crimson_forest_enderman"),
   new Variant("endermanoverhaul:cave_spawns","endermanoverhaul:cave_enderman"),
   new Variant("endermanoverhaul:mushroom_fields_spawns","endermanoverhaul:mushroom_fields_enderman"),
   new Variant("endermanoverhaul:dark_oak_spawns","endermanoverhaul:dark_oak_enderman")};
 public static boolean protectedTarget(Entity e,Entity user){
  return !(e instanceof Mob mob)||e.isPassenger()||e.isVehicle()||e.getType().is(Tags.EntityTypes.BOSSES)
   ||e.getType().is(Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED)||mob.getMaxHealth()>=100
   ||e instanceof OwnableEntity pet&&pet.getOwnerUUID()!=null&&!pet.getOwnerUUID().equals(user==null?null:user.getUUID());
 }
 private static final String BORN="born_in_chaos_v1";
 // Extra forms are transformations, never independent natural spawns.
 private static final Set<String> FORMS=Set.of("door_knight","decaying_zombie","siamese_skeletons","restless_spirit",
  "pumpkin_spirit","decrepit_skeleton","siamese_skeletonsleft","siamese_skeletonsright","seared_spirit_not_despawn");
 private static void attribute(Mob mob,net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> key,double value){
  var attribute=mob.getAttribute(key);
  if(attribute!=null)attribute.setBaseValue(value);
 }
 private static void tune(Mob mob,double hp,double range){
  var max=mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
  if(max!=null&&max.getBaseValue()!=hp){
   float health=mob.getHealth();
   max.setBaseValue(hp);
   if(health>mob.getMaxHealth())mob.setHealth(mob.getMaxHealth());
  }
  var follow=mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
  if(follow!=null)follow.setBaseValue(range);
 }
 @SubscribeEvent public static void allow(EntityJoinLevelEvent ev){
  if(!(ev.getEntity() instanceof Mob mob))return;
  if(mob instanceof Crawler){ev.setCanceled(true);return;}
  var id=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
  if(!ev.getLevel().isClientSide()){
   if(id.toString().equals("alexsmobs:bone_serpent")){
    attribute(mob, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 8);
   }else if(id.toString().equals("luminous_nether:guzzleghast")){
    attribute(mob, net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE, 8);
    attribute(mob, net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED, 0.32);
    attribute(mob, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, 0.27);
   }
  }
  if(id.getNamespace().equals("arphex")){
   if(!ALLOWED.contains(id.getPath()))ev.setCanceled(true);
   else if(id.getPath().equals("spider_prowler"))tune(mob,200,35);
  }else if(id.getNamespace().equals(BORN)){
   if(!FORMS.contains(id.getPath()))ev.setCanceled(true);
   else if(id.getPath().equals("restless_spirit")){
    tune(mob,18,22);
    var attack=mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
    if(attack!=null)attack.setBaseValue(3);
   }
  }
 }
 @SubscribeEvent(priority=EventPriority.LOWEST)
 public static void spawn(FinalizeSpawnEvent ev){
  if(ev.getSpawnType()!=MobSpawnType.NATURAL||ev.isSpawnCancelled()||!(ev.getLevel() instanceof ServerLevel level))return;
  Mob original=ev.getEntity();
  var id=BuiltInRegistries.ENTITY_TYPE.getKey(original.getType());
  var pos=original.blockPosition();
  if(id.getNamespace().equals("arphex")){
   boolean sky=level.canSeeSky(pos);
   boolean eligible=switch(id.getPath()){
    case "moth_moontracker" -> level.isNight()&&pos.getY()>=144;
    case "spider_prowler" -> !sky&&pos.getY() < -100
      &&level.noCollision(original,original.getBoundingBox().inflate(0.7,0,0.7).expandTowards(0,2,0))
      &&level.getEntities(original,original.getBoundingBox().inflate(256),e->e.getType()==original.getType()
        &&e.isAlive()&&e.distanceToSqr(original)<256*256).isEmpty();
    case "silverfish_spectre" -> !sky&&pos.getY()<=-64;
    case "millipede_marauder" -> !sky&&pos.getY()<=16;
    case "beetle_bulwark" -> !sky&&pos.getY()<=48;
    default -> false;
   };
   if(level.dimension()!=Level.OVERWORLD||!eligible)ev.setSpawnCancelled(true);
   return;
  }
  if(level.dimension()==Level.OVERWORLD&&(original.getType()==EntityType.ZOMBIE||original.getType()==EntityType.SKELETON)){
   int roll=original.getRandom().nextInt(100);
   String path=null;
   if(original.getType()==EntityType.ZOMBIE&&!original.isBaby()){
    if(roll<7)path="decaying_zombie";
    else if(roll<12&&pos.getY()>=level.getSeaLevel()&&level.canSeeSky(pos))path="door_knight";
   }else if(original.getType()==EntityType.SKELETON&&roll<6&&!level.canSeeSky(pos)){
    if(roll<4)path="siamese_skeletons";
    else if(pos.getY()<=0&&!biomeHasSpirit(level,original))path="restless_spirit";
   }
   if(path!=null)swap(ev,level,original,ResourceLocation.fromNamespaceAndPath(BORN,path));
   return;
  }
  if(original.getType()!=EntityType.ENDERMAN||original.getRandom().nextInt(5)>=2)return;
  var biome=level.getBiome(pos);
  Variant chosen=null;
  int choices=0;
  for(var v:VARIANTS){
   if(!biome.is(v.biome()))continue;
   if(v.id().getPath().equals("cave_enderman")&&(pos.getY()>=level.getSeaLevel()||level.canSeeSky(pos)
      ||biome.is(net.minecraft.world.level.biome.Biomes.DEEP_DARK)
      ||level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)))continue;
   if(original.getRandom().nextInt(++choices)==0)chosen=v;
  }
  if(chosen==null)return;
  swap(ev,level,original,chosen.id());
 }
 private static boolean biomeHasSpirit(ServerLevel level,Mob mob){
  var spirit=BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath(BORN,"restless_spirit")).orElse(null);
  return spirit==null||!level.getEntities(mob,mob.getBoundingBox().inflate(64),e->e.getType()==spirit&&e.isAlive()).isEmpty();
 }
 private static void swap(FinalizeSpawnEvent ev,ServerLevel level,Mob original,ResourceLocation id){
  var type=BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
  if(type==null||!(type.create(level) instanceof Mob next))return;
  next.moveTo(original.getX(),original.getY(),original.getZ(),original.getYRot(),original.getXRot());
  if(!level.noCollision(next)||!next.checkSpawnObstruction(level))return;
  next.finalizeSpawn(level,ev.getDifficulty(),MobSpawnType.NATURAL,null);
  if(level.addFreshEntity(next))ev.setSpawnCancelled(true);
 }
}
