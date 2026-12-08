package friends.maritime.mixin;
import friends.maritime.ChunkSnow;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=Level.class,remap=false)
abstract class WeatherSnowWriteMixin {
    @Inject(method="setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",at=@At("RETURN"))
    private void friends$remember(BlockPos pos,BlockState state,int flags,int recursion,CallbackInfoReturnable<Boolean> ci) {
        if(ci.getReturnValueZ()) ChunkSnow.observe((Level)(Object)this,pos,state);
    }
}
