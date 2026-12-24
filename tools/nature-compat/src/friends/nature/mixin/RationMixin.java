package friends.nature.mixin;

import java.util.Map;
import friends.nature.Meals;
import net.appleseed.appleseed.api.hook.DietHookRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleCakeBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=DietHookRegistry.class,remap=false)
public abstract class RationMixin {
    @Inject(method="modifyItemFoodGains",at=@At("RETURN"),cancellable=true)
    private static void friends$served(Player p,ItemStack stack,Map<String,Float> in,CallbackInfoReturnable<Map<String,Float>> result){
        result.setReturnValue(Meals.gains(p,stack.getItem(),result.getReturnValue()));
    }
    @Inject(method="modifyTooltipNutrition",at=@At("RETURN"),cancellable=true)
    private static void friends$display(ItemStack stack,Player p,Map<String,Float> in,CallbackInfoReturnable<Map<String,Float>> result){
        result.setReturnValue(Meals.gains(p,stack.getItem(),result.getReturnValue()));
    }
    @Inject(method="shouldProcessBlockFood",at=@At("HEAD"),cancellable=true)
    private static void friends$noPreemptiveBite(Player p,Block block,BlockPos pos,CallbackInfoReturnable<Boolean> result){
        if(block==Blocks.CAKE||block instanceof CandleCakeBlock)result.setReturnValue(false);
    }
    @Inject(method="modifyBlockFoodGains",at=@At("RETURN"),cancellable=true)
    private static void friends$serving(Player p,Block block,Map<String,Float> in,CallbackInfoReturnable<Map<String,Float>> result){
        result.setReturnValue(Meals.gains(p,block.asItem(),result.getReturnValue()));
    }
}
