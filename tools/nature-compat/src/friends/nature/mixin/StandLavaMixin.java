package friends.nature.mixin;
import com.scouter.netherdepthsupgrade.entity.entities.LavaFishingBobberEntity;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.*;

// NDU shadows the vanilla bite timer and has its own open-lava probe.
@Mixin(value=LavaFishingBobberEntity.class,remap=false)
public interface StandLavaMixin {
 @Accessor("nibble") void friends$lavaBite(int ticks);
 @Accessor("openLava") void friends$openLava(boolean open);
 @Invoker("calculateOpenLava") boolean friends$checkLava(BlockPos pos);
}
