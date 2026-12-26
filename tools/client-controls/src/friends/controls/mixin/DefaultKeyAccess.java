package friends.controls.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface DefaultKeyAccess {
    @Mutable
    @Accessor("defaultKey")
    void friendsControls$setDefaultKey(InputConstants.Key key);

    @Accessor("keyModifierDefault")
    void friendsControls$setDefaultModifier(KeyModifier modifier);

    @Accessor("clickCount")
    int friendsControls$queued();

    @Accessor("clickCount")
    void friendsControls$setQueued(int count);
}
