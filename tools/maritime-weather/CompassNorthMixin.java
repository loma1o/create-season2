package friends.maritime.mixin;

import friends.maritime.Wind;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=CompassItemPropertyFunction.class,remap=false)
abstract class CompassNorthMixin {
    @Shadow protected abstract float getRotationTowardsCompassTarget(Entity entity,long time,BlockPos target);

    @Inject(method="getCompassRotation",at=@At("HEAD"),cancellable=true)
    private void friends$north(ItemStack stack,ClientLevel level,int seed,Entity entity,CallbackInfoReturnable<Float> ci){
        if(!stack.is(Items.COMPASS) || stack.has(DataComponents.LODESTONE_TRACKER)
                || stack.has(dev.simulated_team.simulated.index.SimDataComponents.LODESTONE_COMPASS_SUBLEVEL_TRACKER))return;
        BlockPos here=Wind.measurementBlock(level,entity.blockPosition());
        ci.setReturnValue(getRotationTowardsCompassTarget(entity,level.getGameTime(),here.north(10000)));
    }
}
