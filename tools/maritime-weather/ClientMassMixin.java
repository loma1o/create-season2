package friends.maritime.mixin;

import dev.ryanhcode.sable.network.packets.tcp.ClientboundDimensionPhysicsPacket;
import friends.maritime.ShipMaterials;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// SableCommonEvents.syncDataPacket sends this once, after all block property packets.
@Mixin(value=ClientboundDimensionPhysicsPacket.class,remap=false)
abstract class ClientMassMixin {
    @Inject(method="handle",at=@At("RETURN"))
    private void friends$afterProperties(CallbackInfo ci){
        Minecraft.getInstance().execute(ShipMaterials::installMass);
    }
}
