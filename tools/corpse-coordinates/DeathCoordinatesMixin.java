package friends.corpsefix.mixin;

import de.maxhenkel.corpse.corelib.death.Death;
import dev.ryanhcode.sable.Sable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Corpse takes max(player Y, root vehicle Y). Compare both in world
 * coordinates when the seat is stored on a Sable sub-level. */
@Mixin(value = Death.class, remap = false)
abstract class DeathCoordinatesMixin {
    @Redirect(method = "fromPlayer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getY()D"), require = 1, allow = 1)
    private static double friends$vehicleHeight(Entity vehicle, Player player) {
        if (Sable.HELPER.getContaining(vehicle) != null && Sable.HELPER.getContaining(player) == null) {
            return Sable.HELPER.projectOutOfSubLevel(vehicle.level(), vehicle.position()).y;
        }
        return vehicle.getY();
    }
}
