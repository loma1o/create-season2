package friends.maritime.mixin;
import friends.maritime.Wind;
import friends.maritime.LocalSea;
import dev.ashok.sablewaves.ocean.*;
import dev.ashok.sablewaves.sea.AlmanacItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = AlmanacItem.class, remap = false)
abstract class AlmanacMixin {
    @Redirect(method = "use", at = @At(value = "INVOKE", target =
        "Ldev/ashok/sablewaves/ocean/OceanStateManager;get(Lnet/minecraft/server/level/ServerLevel;)Ldev/ashok/sablewaves/ocean/OceanConditions;"))
    private OceanConditions atPlayer(ServerLevel server, Level level, Player player, InteractionHand hand) {
        var shared = OceanStateManager.get(server);
        if (!Wind.active(level) || shared == null) return shared;
        var ocean = LocalSea.forObject(player, level, player.getX(), player.getZ(), shared);
        ocean.updateAt(level, level.getGameTime() * 0.05);
        return ocean;
    }
}
