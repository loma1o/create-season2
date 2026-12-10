package friends.maritime.mixin;

import com.vinlanx.explosionoverhaul.ExplosionClusterHandler;
import com.vinlanx.explosionoverhaul.ServerExplosionHandler;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ServerExplosionHandler.class, remap = false)
abstract class CreeperSourceMixin {
    @Redirect(method = "onExplosion", at = @At(value = "INVOKE", target =
        "Lcom/vinlanx/explosionoverhaul/ExplosionClusterHandler;calculateClusteredPower(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;F)F"))
    private float friends$keepCreeperSeparate(Level level, Vec3 pos, float power,
            ServerLevel server, Explosion explosion, List<BlockPos> blocks) {
        if (explosion.getDirectSourceEntity() instanceof Creeper) return power;
        return ExplosionClusterHandler.calculateClusteredPower(level, pos, power);
    }
}
