package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import friends.nature.LandAccess;
import java.util.ArrayList;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import xaero.map.gui.dropdown.rightclick.RightClickOption;

@Mixin(targets = "xaero.map.mods.pac.SupportOpenPartiesAndClaims", remap = false)
abstract class MapClaimOption {
    // The following options receive options.size() as their index. Skip before insertion, not afterwards.
    @WrapOperation(method = "addRightClickOptions", at = @At(value = "INVOKE",
            target = "Ljava/util/ArrayList;add(Ljava/lang/Object;)Z"))
    private boolean friends$existingLandOnly(ArrayList<Object> options, Object option, Operation<Boolean> add) {
        if (LandAccess.PAUSED && option instanceof RightClickOption action
                && action.getDisplayName().getContents() instanceof TranslatableContents text
                && "gui.xaero_pac_claim_chunks".equals(text.getKey())) return false;
        return add.call(options, option);
    }
}
