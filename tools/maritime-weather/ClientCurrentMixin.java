package friends.maritime.mixin;
import friends.maritime.ClientSea;
import dev.ashok.sablewaves.client.CurrentHud;
import dev.ashok.sablewaves.ocean.OceanConditions;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = CurrentHud.class, remap = false)
abstract class ClientCurrentMixin {
    @Redirect(method = "draw", at = @At(value = "INVOKE",
            target = "Ldev/ashok/sablewaves/ocean/OceanConditions;updateAt(Lnet/minecraft/world/level/Level;D)V"))
    private void windAtObserver(OceanConditions ocean, Level level, double t) {
        ClientSea.update(ocean, level, t);
    }
}
