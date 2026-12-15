package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import friends.nature.FarmCare;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.mcavillagejobs.Workers", remap = false)
public abstract class RancherMixin {
    @Redirect(method = "rancher", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/animal/Animal;canFallInLove()Z"))
    private static boolean friends$leaveOwnedPairsToPlayers(Animal animal) {
        return animal.canFallInLove() && FarmCare.owned(animal) == null;
    }
}
