package friends.nature.mixin;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.*;

@Mixin(FishingHook.class)
public interface StandHookMixin {
 @Accessor("nibble") void friends$bite(int ticks);
 @Accessor("openWater") void friends$open(boolean open);
 @Invoker("calculateOpenWater") boolean friends$check(BlockPos pos);
}
