package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import eu.ha3.presencefootsteps.world.Association;
import eu.ha3.presencefootsteps.world.AssociationPool;
import eu.ha3.presencefootsteps.world.SoundsKey;
import friends.nature.DryFooting;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets="eu.ha3.presencefootsteps.world.PFSolver",remap=false)
abstract class DryFootstepMixin {
    // PF looks up the world below each foot, even when the player is on a moving deck.
    // Replace only the liquid fallback, after the solver's per-tick world cache.
    @ModifyReturnValue(method="findAssociation(Leu/ha3/presencefootsteps/world/AssociationPool;Lnet/minecraft/world/entity/LivingEntity;DZ)Leu/ha3/presencefootsteps/world/Association;",
            at=@At("RETURN"),require=1)
    private Association friends$deck(Association found, AssociationPool pool, LivingEntity entity,
            double offset, boolean right) {
        if (found == null || (!SoundsKey.WATERFINE.equals(found.dry())
                && !found.state().getFluidState().is(FluidTags.WATER)) || !DryFooting.dry(entity)) return found;
        var floor = DryFooting.floor(entity);
        if (floor == null) return Association.NOT_EMITTER;
        var at = entity.blockPosition().below();
        return Association.of(floor, at, entity, pool.get(at, floor, ""),
                Association.NOT_EMITTER.wet(), Association.NOT_EMITTER.foliage());
    }
}

@Mixin(targets="eu.ha3.presencefootsteps.sound.generator.TerrestrialStepSoundGenerator",remap=false)
abstract class DrySwimStepMixin {
    @Shadow @Final protected LivingEntity entity;

    @ModifyReturnValue(method="hasStoppingConditions",at=@At("RETURN"),require=1,allow=1)
    private boolean friends$realSwim(boolean inLiquid) {
        return inLiquid && (entity.isInLava() || !DryFooting.dry(entity));
    }
}
