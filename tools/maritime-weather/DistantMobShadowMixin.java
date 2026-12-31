package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import friends.maritime.SeaShaderSource;
import friends.maritime.ShaderVariants;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.shadows.ShadowRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Only Iris's auxiliary shadow list. Leave normal visibility, players, vehicles,
 * important silhouettes and packs outside the pinned adapters alone. */
@Mixin(value = ShadowRenderer.class, remap = false)
abstract class DistantMobShadowMixin {
    @WrapOperation(method = "renderEntities", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDD)Z"), require = 1, allow = 1)
    private boolean friends$mobShadow(EntityRenderDispatcher renderer, Entity entity, Frustum frustum,
                                      double x, double y, double z, Operation<Boolean> original) {
        boolean visible = original.call(renderer, entity, frustum, x, y, z);
        if (!visible || !(entity instanceof Mob mob)) return visible;
        double distance2 = mob.distanceToSqr(x, y, z);
        boolean keep = distance2 <= 48 * 48 || mob.isPassenger() || mob.isVehicle()
                || mob.getBbWidth() >= 1.8f || mob.getBbHeight() > 2.5f || mob.hasCustomName()
                || mob.getMaxHealth() >= 80 || mob.isCurrentlyGlowing() || mob.isOnFire() || mob.isLeashed();
        if (!keep) {
            String pack = Iris.getCurrentPackName();
            keep = SeaShaderSource.PACK.equals(pack)
                    ? !SeaShaderSource.supported || !SeaShaderSource.projectedMaterialSupported
                    : !ShaderVariants.active(pack);
        }
        return keep;
    }
}
