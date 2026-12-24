package friends.nature.mixin;

import friends.nature.Meals;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CakeBlock.class)
public abstract class CakeServingMixin {
    // At a successful vanilla bite, not merely a right-click on a cake.
    @Inject(method="eat",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V",shift=At.Shift.AFTER))
    private static void friends$bite(LevelAccessor level,BlockPos pos,BlockState state,Player player,
                                     CallbackInfoReturnable<InteractionResult> result){
        if(state.is(Blocks.CAKE)||state.getBlock() instanceof CandleCakeBlock){
            Meals.accept(player,Items.CAKE);
            friends.nature.MealLedger.consumed(player,Items.CAKE);
        }
    }
}
