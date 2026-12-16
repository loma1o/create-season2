package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.MobCategory;
@Mixin(value=io.github.jason13official.silent_caves.impl.common.registry.ModEntities.class,remap=false)
abstract class GolemCategoryMixin {
 // Silent Caves 1.1.0 registers its test cube first, then the actual monster.
 @ModifyArg(method="register",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/EntityType$Builder;of(Lnet/minecraft/world/entity/EntityType$EntityFactory;Lnet/minecraft/world/entity/MobCategory;)Lnet/minecraft/world/entity/EntityType$Builder;",ordinal=1),index=1)
 private static MobCategory friends$monster(MobCategory ignored){return MobCategory.MONSTER;}
}
