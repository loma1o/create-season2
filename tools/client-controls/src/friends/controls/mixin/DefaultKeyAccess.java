package friends.controls.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface DefaultKeyAccess {
    @Accessor("clickCount")
    int friendsControls$queued();

    @Accessor("clickCount")
    void friendsControls$setQueued(int count);
}
