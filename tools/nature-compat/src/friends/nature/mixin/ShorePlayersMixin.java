package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.ashok.sablewaves.visual.OceanEffects;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = OceanEffects.class, remap = false)
abstract class ShorePlayersMixin {
    // Surface effects only. A nearby player still sees the shore if a friend dives.
    @ModifyExpressionValue(method="tickShore", at=@At(value="INVOKE",
        target="Lnet/minecraft/server/level/ServerLevel;players()Ljava/util/List;"),require=1,allow=1)
    private List<ServerPlayer> friends$shoreViewers(List<ServerPlayer> viewers) {
        for (ServerPlayer viewer : viewers) {
            if (viewer.isUnderWater()) {
                var surface = new ArrayList<>(viewers);
                surface.removeIf(ServerPlayer::isUnderWater);
                return surface;
            }
        }
        return viewers;
    }
}
