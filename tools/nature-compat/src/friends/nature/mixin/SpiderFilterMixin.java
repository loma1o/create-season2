package friends.nature.mixin;

import friends.nature.CaveClient;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Spider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
abstract class SpiderFilterMixin {
    @Inject(method="getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;",at=@At("HEAD"),cancellable=true)
    private void friends$spider(Entity entity,CallbackInfoReturnable<EntityRenderer<?>> ci){
        if(CaveClient.hide && CaveClient.substitute!=null && entity instanceof Spider)
            ci.setReturnValue(CaveClient.substitute);
    }
}
