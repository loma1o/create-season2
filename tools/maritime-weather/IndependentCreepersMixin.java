package friends.maritime.mixin;

import com.vinlanx.explosionoverhaul.ExplosionClusterHandler;
import java.util.List;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ExplosionClusterHandler.class, remap = false)
abstract class IndependentCreepersMixin {
    // This list is used both for combining the effects and for removing nearby mobs.
    @Redirect(method = "calculateClusteredPower", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private static List<Creeper> friends$keepNeighbors(Level level, Class<Creeper> type, AABB bounds) {
        return List.of();
    }
}
