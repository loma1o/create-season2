package friends.nature.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;

@Mixin(targets="net.antopfr.advancedweather.client.wind.WindLeafHandler",remap=false)
abstract class SeasonLeavesMixin {
 @Redirect(method="onClientTick",at=@At(value="INVOKE",target="Ljava/lang/Math;round(F)I"))
 private static int friends$attempts(float base){
  var level=Minecraft.getInstance().level;
  if(level==null||level.dimension()!=net.minecraft.world.level.Level.OVERWORLD)return Math.round(base);
  var season=SeasonHelper.getSeasonState(level).getSeason();
  if(season==Season.WINTER)return level.random.nextInt(10)==0?1:0;
  if(season==Season.AUTUMN)return Math.min(9,Math.round(base*1.8f));
  return Math.round(base);
 }
 @Redirect(method="onClientTick",at=@At(value="INVOKE",target="Lnet/minecraft/client/particle/ParticleEngine;add(Lnet/minecraft/client/particle/Particle;)V"))
 private static void friends$leaves(ParticleEngine engine,Particle leaf){
  var level=Minecraft.getInstance().level;
  if(level!=null&&level.dimension()==net.minecraft.world.level.Level.OVERWORLD){
   var season=SeasonHelper.getSeasonState(level).getSeason();
   var box=leaf.getBoundingBox();
   var pos=BlockPos.containing(box.getCenter().x,box.minY+0.12,box.getCenter().z);
   var state=level.getBlockState(pos);
   if(state.is(Blocks.SPRUCE_LEAVES)||state.is(Blocks.JUNGLE_LEAVES)||state.is(Blocks.MANGROVE_LEAVES)){
    if(season==Season.AUTUMN&&level.random.nextBoolean())return;
   }else if(season==Season.SPRING&&level.random.nextInt(4)==0){
    level.addParticle(ParticleTypes.CHERRY_LEAVES,box.getCenter().x,box.minY,box.getCenter().z,0,-0.01,0);
    return;
   }else if(season==Season.AUTUMN&&level.random.nextBoolean()){
    leaf.setColor(0.94f,0.42f+level.random.nextFloat()*0.32f,0.12f);
   }
  }
  engine.add(leaf);
 }
}