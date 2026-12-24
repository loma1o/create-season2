package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import friends.nature.MealLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Count an executed bite, never a click, a cut, an empty plate or a dropped serving.
 * These blocks bypass LivingEntity.completeUsingItem. Leave every diet/effect calculation intact. */
@Mixin(value={vectorwing.farmersdelight.common.block.PieBlock.class,
    com.baisylia.culturaldelights.block.custom.RusticLoafBlock.class,
    dev.averageanime.block.type.cake.CakeFoodBlock.class,
    dev.averageanime.block.type.misc.ConsumableBlock.class},remap=false)
abstract class PieServingMixin {
    @Inject(method="consumeBite",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V",shift=At.Shift.AFTER))
    private void friends$slice(Level level,BlockPos pos,BlockState state,Player player,
                              CallbackInfoReturnable<InteractionResult> ci,@Local ItemStack serving){
        MealLedger.consumed(player,serving.getItem());
    }
}

@Mixin(value=dev.averageanime.block.type.cake.CakeCandleBlock.class,remap=false)
abstract class CandleServingMixin {
    @Inject(method="eatSliceFromCandle",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V",shift=At.Shift.AFTER))
    private void friends$slice(Level level,BlockPos pos,BlockState state,Player player,
                              CallbackInfoReturnable<InteractionResult> ci,@Local ItemStack serving){
        MealLedger.consumed(player,serving.getItem());
    }
}

@Mixin(value=dev.averageanime.block.type.display.FoodBlock.class,remap=false)
abstract class TableServingMixin {
    @Inject(method="tryEat",at=@At(value="INVOKE",target="Ldev/averageanime/block/type/display/FoodBlock;dropContainerOnEat(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V"))
    private void friends$ate(Player player,Level level,BlockPos pos,BlockState state,
                              CallbackInfoReturnable<Boolean> ci,@Local Item food){
        MealLedger.consumed(player,food);
    }
}

@Mixin(value={dev.averageanime.block.type.plate.GenericDisplayPlateBlock.class,
    dev.averageanime.block.type.bowl.GenericDisplayBowlBlock.class},remap=false)
abstract class PlateServingMixin {
    @WrapOperation(method="tryEat",at=@At(value="INVOKE",target="Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack friends$served(ItemStack stack,Level level,LivingEntity entity,Operation<ItemStack> original){
        Item food=stack.getItem();
        var container=original.call(stack,level,entity);
        if(entity instanceof Player player)MealLedger.consumed(player,food);
        return container;
    }
}

@Mixin(value={com.teamabnormals.atmospheric.common.block.YuccaGateauBlock.class,
    com.mrh0.createaddition.blocks.cake.CACakeBlock.class,
    net.dakotapride.creategarnished.block.PoundCakeBlock.class,
    io.redspace.ironsspellbooks.block.ice_spider_egg.CookedIceSpiderEggBlock.class},remap=false)
abstract class SweetServingMixin {
    @Inject(method="eat",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V",shift=At.Shift.AFTER))
    private static void friends$bite(LevelAccessor level,BlockPos pos,BlockState state,Player player,
                                     CallbackInfoReturnable<InteractionResult> ci){
        MealLedger.consumed(player,state.getBlock().asItem());
    }
}

@Mixin(value=net.mehvahdjukaar.amendments.common.block.DirectionalCakeBlock.class,remap=false)
abstract class StackedCakeMixin {
    @Shadow @Final public net.mehvahdjukaar.amendments.common.CakeRegistry.CakeType type;
    @Inject(method="eatSliceD",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V",shift=At.Shift.AFTER))
    private void friends$layer(LevelAccessor level,BlockPos pos,BlockState state,Player player,Direction dir,
                               CallbackInfoReturnable<InteractionResult> ci){
        MealLedger.consumed(player,type.cake.asItem());
    }
}

@Mixin(value=com.upo.createmechanicalconfection.content.blocks.BaseCakeBlock.class,remap=false)
abstract class CogServingMixin {
    @Shadow protected abstract ItemStack getCakeSliceItem(BlockState state);
    @Inject(method="consumeBite",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V",shift=At.Shift.AFTER))
    private void friends$bite(Level level,BlockPos pos,BlockState state,Player player,
                              CallbackInfoReturnable<InteractionResult> ci){
        if(level.isClientSide)return;
        var slice=getCakeSliceItem(state);
        MealLedger.consumed(player,slice.isEmpty()?state.getBlock().asItem():slice.getItem());
    }
}

@Mixin(value=dev.xkmc.fruitsdelight.content.block.MangosteenCakeBlock.class,remap=false)
abstract class FruitServingMixin {
    @Inject(method="eat(Lnet/minecraft/world/entity/player/Player;)V",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V",shift=At.Shift.AFTER))
    private void friends$fruit(Player player,CallbackInfo ci){
        MealLedger.consumed(player,((Block)(Object)this).asItem());
    }
}

@Mixin(value={com.teamabnormals.autumnity.common.block.TurkeyBlock.class,
    com.teamabnormals.autumnity.common.block.CookedTurkeyBlock.class},remap=false)
abstract class TurkeyServingMixin {
    // Foul Taste calls FoodData.eat twice for one serving.
    @Inject(method="restoreHunger",at=@At("RETURN"))
    private void friends$turkey(LevelAccessor level,Player player,CallbackInfo ci){
        MealLedger.consumed(player,((Block)(Object)this).asItem());
    }
}

@Mixin(value=com.teamabnormals.autumnity.common.block.PancakeBlock.class,remap=false)
abstract class PancakeServingMixin {
    @Inject(method="eatCake",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V",ordinal=0,shift=At.Shift.AFTER))
    private void friends$pancake(Level level,BlockPos pos,BlockState state,Player player,ItemStack held,
                                 CallbackInfoReturnable<ItemInteractionResult> ci){
        MealLedger.consumed(player,state.getBlock().asItem());
    }
}

@Mixin(value=net.mehvahdjukaar.supplementaries.common.block.blocks.PancakeBlock.class,remap=false)
abstract class StackServingMixin {
    @Inject(method="useWithoutItem",at=@At(value="INVOKE",target="Lnet/minecraft/world/food/FoodData;eat(IF)V",shift=At.Shift.AFTER))
    private void friends$pancake(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit,
                                 CallbackInfoReturnable<InteractionResult> ci){
        MealLedger.consumed(player,state.getBlock().asItem());
    }
}
