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
 private static final Set<String> ALLOWED=Set.of("centipede_stalker","millipede_marauder","beetle_bulwark","moth_moontracker","silverfish_spectre");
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
 @SubscribeEvent public static void allow(EntityJoinLevelEvent ev){
  if(!(ev.getEntity() instanceof Mob mob))return;
  var id=BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
  if(id.getNamespace().equals("arphex")&&!ALLOWED.contains(id.getPath()))ev.setCanceled(true);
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
    case "silverfish_spectre" -> !sky&&pos.getY()<=-64;
    case "centipede_stalker" -> !sky&&pos.getY()<=-24;
    case "millipede_marauder" -> !sky&&pos.getY()<=16;
    case "beetle_bulwark" -> !sky&&pos.getY()<=48;
    default -> false;
   };
   if(level.dimension()!=Level.OVERWORLD||!eligible)ev.setSpawnCancelled(true);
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
  var type=BuiltInRegistries.ENTITY_TYPE.getOptional(chosen.id()).orElse(null);
  if(type==null||!(type.create(level) instanceof Mob next))return;
  next.moveTo(original.getX(),original.getY(),original.getZ(),original.getYRot(),original.getXRot());
  if(!level.noCollision(next)||!next.checkSpawnObstruction(level))return;
  next.finalizeSpawn(level,ev.getDifficulty(),MobSpawnType.NATURAL,null);
  if(level.addFreshEntity(next))ev.setSpawnCancelled(true);
 }
}
