package friends.nature.mixin;

import com.lightning.northstar.content.NorthstarBlockStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tallestred.piglinproliferation.common.blocks.FireRingBlock;

// Piglin Proliferation 2.0.16 declares all five properties itself, skipping
// the parent definition. Northstar 0.6.6 uses this key in CampfireBlock's constructor.
@Mixin(value=FireRingBlock.class,remap=false)
abstract class FireRingMixin {
    @Inject(method="createBlockStateDefinition",at=@At("TAIL"),require=1)
    private void friends$fireRingOxygen(StateDefinition.Builder<Block,BlockState> builder,CallbackInfo ci){
        builder.add(NorthstarBlockStateProperties.OXYGEN_DEPRIVED);
    }
}
