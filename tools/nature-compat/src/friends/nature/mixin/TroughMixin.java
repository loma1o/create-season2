package friends.nature.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import friends.nature.FarmCare;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.animal.Animal;
import org.athisworkshop.animalhusbandry.registry.ModAttachments;
import org.violetmoon.quark.content.automation.block.be.FeedingTroughBlockEntity;
import org.violetmoon.quark.content.automation.block.be.FeedingTroughBlockEntity.FeedResult;

@Mixin(value = FeedingTroughBlockEntity.class, remap = false)
public abstract class TroughMixin {
    // Recheck at consumption time: the native trough or grazing may have fed it while walking.
    @Inject(method = "tryFeedingAnimal", at = @At("HEAD"), cancellable = true)
    private void friends$serveRation(Animal animal, CallbackInfoReturnable<FeedResult> cir) {
        var care = FarmCare.owned(animal);
        if (care == null) return;
        cir.setReturnValue(FeedResult.NONE);
        if (care.daysSinceFed <= 0) return;
        Container trough = (Container)(Object)this;
        for (int i = 0; i < trough.getContainerSize(); i++) {
            var stack = trough.getItem(i);
            if (stack.isEmpty() || !animal.isFood(stack)) continue;
            var genes = ModAttachments.getGenetics(animal);
            int count = FarmCare.ration(care.daysSinceFed, stack.getCount(),
                genes != null && "glutton".equals(genes.trait));
            if (count == 0 || trough.removeItem(i, count).isEmpty()) return;
            care.daysSinceFed = 0;
            ModAttachments.setCareData(animal, care);
            trough.setChanged();
            animal.playSound(SoundEvents.GENERIC_EAT, 1.0f, 1.0f);
            cir.setReturnValue(FeedResult.FED);
            return;
        }
    }
}
