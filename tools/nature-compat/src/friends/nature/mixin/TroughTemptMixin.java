package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import friends.nature.FarmCare;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.violetmoon.quark.content.automation.module.FeedingTroughModule;

@Mixin(value = FeedingTroughModule.class, remap = false)
public abstract class TroughTemptMixin {
    @Inject(method = "modifyTempt", at = @At("HEAD"), cancellable = true)
    private static void friends$ignoreWhenFed(ServerLevel level, Animal animal,
            Predicate<ItemStack> food, CallbackInfoReturnable<Player> cir) {
        var care = FarmCare.owned(animal);
        if (care != null && care.daysSinceFed <= 0) cir.setReturnValue(null);
    }
}
