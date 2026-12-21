package friends.maritime.mixin;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowyDirtBlock;

@Pseudo
@Mixin(targets={"eu.ha3.presencefootsteps.world.StateLookup"}, remap=false)
abstract class GrassStepsMixin {
    @ModifyVariable(method="getAssociation(Lnet/minecraft/world/level/block/state/BlockState;Ljava/lang/String;)Leu/ha3/presencefootsteps/world/SoundsKey;",
        at=@At("HEAD"), argsOnly=true, ordinal=0, require=1)
    private BlockState friends$ground(BlockState state) {
        return state != null && state.is(Blocks.GRASS_BLOCK) && !state.getValue(SnowyDirtBlock.SNOWY)
            ? Blocks.DIRT.defaultBlockState() : state;
    }
}
