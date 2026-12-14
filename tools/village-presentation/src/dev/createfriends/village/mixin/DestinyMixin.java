package dev.createfriends.village.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import net.conczin.mca.server.ServerInteractionManager;
import net.minecraft.server.level.ServerPlayer;
@Mixin(value=ServerInteractionManager.class,remap=false)
public abstract class DestinyMixin {
 @Inject(method="launchDestiny",at=@At("HEAD"),cancellable=true)
 private static void friends$disableDestiny(ServerPlayer player,CallbackInfo ci) {ci.cancel();}
}
