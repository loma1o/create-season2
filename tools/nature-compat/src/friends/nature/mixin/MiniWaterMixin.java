package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.*;
@Mixin(targets="xaero.common.minimap.write.MinimapWriter",remap=false)
abstract class MiniWaterMixin {
 @ModifyExpressionValue(method="applyTransparentLayer(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/world/level/block/Block;Lnet/minecraft/world/level/block/state/BlockState;ILnet/minecraft/core/BlockPos;IZFZ)V",
   at=@At(value="INVOKE",target="Lxaero/common/minimap/write/MinimapWriter;addBlockColorMultipliers(ILnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)I"))
 private int friends$water(int color,@Local(argsOnly=true) Block block,@Local(argsOnly=true,ordinal=0) int layerDepth){
  return block==Blocks.WATER ? (color&0xffffff)|(friends.nature.DisplayRules.waterAlpha(layerDepth)<<24) : color;
 }
}
