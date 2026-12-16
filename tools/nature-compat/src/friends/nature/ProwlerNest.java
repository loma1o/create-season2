package friends.nature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.neoforged.neoforge.registries.DeferredRegister;

// Probe a small patch of existing cave floor. No carving or cross-chunk writes.
public final class ProwlerNest extends Feature<NoneFeatureConfiguration> {
 static final DeferredRegister<Feature<?>> REGISTRY=DeferredRegister.create(Registries.FEATURE,"friends_nature_compat");
 static {REGISTRY.register("prowler_nest",ProwlerNest::new);}
 public ProwlerNest(){super(NoneFeatureConfiguration.CODEC);}
 private static boolean rock(WorldGenLevel world,BlockPos pos){
  var state=world.getBlockState(pos);
  return state.is(Blocks.DEEPSLATE)||state.is(Blocks.STONE)||state.is(Blocks.TUFF);
 }
 public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
  var world=ctx.level();var rand=ctx.random();
  if(world.getLevel().dimension()!=net.minecraft.world.level.Level.OVERWORLD)return false;
  var type=BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse("arphex:spider_prowler")).orElse(null);
  if(type==null)return false;
  var origin=ctx.origin();
  var start=new BlockPos((origin.getX()&~15)+5+rand.nextInt(6),origin.getY(),(origin.getZ()&~15)+5+rand.nextInt(6));
  for(int dy=0;dy<32;dy++){
   var pos=start.below(dy);
   if(pos.getY()<=world.getMinBuildHeight()+2||pos.getY() < -220)break;
   if(!world.isEmptyBlock(pos)||!rock(world,pos.below()))continue;
   if(!clear(world,pos))continue;
   if(!(type.create(world.getLevel()) instanceof Mob mob))return false;
   mob.moveTo(pos.getX()+0.5,pos.getY(),pos.getZ()+0.5,rand.nextFloat()*360,0);
   mob.setPersistenceRequired();
   if(!world.addFreshEntity(mob))return false;
   var loot=pos.offset(2,0,2);
   world.setBlock(loot,Blocks.CHEST.defaultBlockState(),2);
   if(world.getBlockEntity(loot) instanceof ChestBlockEntity chest)
    chest.setLootTable(BuiltInLootTables.ABANDONED_MINESHAFT,rand.nextLong());
   for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
    if(Math.max(Math.abs(x),Math.abs(z))!=2||(x==2&&z==2))continue;
    var edge=pos.offset(x,0,z);
    if(x==-2&&z==-2)world.setBlock(edge,Blocks.SKELETON_SKULL.defaultBlockState(),2);
    else if(rand.nextInt(3)==0)world.setBlock(edge,Blocks.COBWEB.defaultBlockState(),2);
   }
   return true;
  }
  return false;
 }
 private static boolean clear(WorldGenLevel world,BlockPos pos){
  for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
   var base=pos.offset(x,0,z);
   if(!rock(world,base.below()))return false;
   for(int h=0;h<3;h++)if(!world.isEmptyBlock(base.above(h)))return false;
  }
  return true;
 }
}
