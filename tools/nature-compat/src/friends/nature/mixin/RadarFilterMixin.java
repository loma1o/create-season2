package friends.nature.mixin;

import com.slainlight.mimicry.MimicEntity;
import friends.nature.RadarRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.lang.ref.WeakReference;

@Mixin(targets="xaero.hud.minimap.radar.state.RadarList",remap=false)
abstract class RadarFilterMixin {
 @Unique private static WeakReference<ClientLevel> friends$lastLevel=new WeakReference<>(null);
 @Unique private static BlockPos friends$lastPos;
 @Unique private static long friends$lastTick;
 @Unique private static int friends$radius;
 @Inject(method="add(Lnet/minecraft/world/entity/Entity;)Z",at=@At("HEAD"),cancellable=true,require=1)
 private void friends$filter(Entity entity,CallbackInfoReturnable<Boolean> ci){
  if(!(entity instanceof Mob mob))return;
  if((mob instanceof TamableAnimal t && t.isTame()) ||
     (mob instanceof AbstractHorse h && h.isTamed()) ||
     (mob instanceof OwnableEntity o && o.getOwnerUUID()!=null))return;
  if(mob instanceof friends.nature.Colossus g&&g.dormant()){ci.setReturnValue(false);return;}
  if(mob instanceof MimicEntity m && (m.isDormant() || m.isOpenAsChest())){
   ci.setReturnValue(false);
   return;
  }
  var mc=Minecraft.getInstance();
  Player player=mc.player;
  ClientLevel level=mc.level;
  if(player==null || level==null || level!=entity.level())return;
  if(!RadarRules.within(friends$range(level,player.blockPosition()),player.distanceToSqr(mob)))ci.setReturnValue(false);
 }
 @Unique private static int friends$range(ClientLevel level,BlockPos pos){
  // The permanent Nether ceiling must not suppress the whole dimension.
  if(level.dimension()!=Level.OVERWORLD)return 48;
  long now=level.getGameTime();
  if(friends$lastLevel.get()==level && friends$lastPos!=null && now>=friends$lastTick &&
     now-friends$lastTick<20 && friends$lastPos.distSqr(pos)<64)return friends$radius;
  if(friends$lastLevel.get()!=level)friends$lastLevel=new WeakReference<>(level);
  friends$lastPos=pos;
  friends$lastTick=now;
  return friends$radius=RadarRules.radius(new int[]{
    friends$cover(level,pos),friends$cover(level,pos.north(3)),friends$cover(level,pos.south(3)),
    friends$cover(level,pos.east(3)),friends$cover(level,pos.west(3))});
 }
 @Unique private static int friends$cover(ClientLevel level,BlockPos pos){
  int x=pos.getX(),z=pos.getZ();
  var chunk=level.getChunkSource().getChunkNow(x>>4,z>>4);
  if(chunk==null)return -1;
  int top=Math.min(level.getMaxBuildHeight()-1,chunk.getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15));
  int depth=0;
  var cursor=new BlockPos.MutableBlockPos();
  for(int y=pos.getY()+2;y<=top && depth<17;y++){
   var state=chunk.getBlockState(cursor.set(x,y,z));
   if(state.is(BlockTags.BASE_STONE_OVERWORLD)||state.is(BlockTags.DIRT)||state.is(BlockTags.SAND)||
      state.is(BlockTags.TERRACOTTA)||state.is(Blocks.GRAVEL)||state.is(Blocks.CLAY)||
      state.is(Blocks.TUFF)||state.is(Blocks.CALCITE)||state.is(Blocks.DRIPSTONE_BLOCK)||
      state.is(Blocks.SANDSTONE)||state.is(Blocks.RED_SANDSTONE)||state.is(Blocks.BEDROCK))depth++;
  }
  return depth;
 }
}
