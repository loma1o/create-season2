package friends.maritime.mixin;

import net.antopfr.advancedweather.client.frost.RoofMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = RoofMap.class, remap = false)
public interface RoofTextureAccessor {
    @Accessor("texture")
    static int friends$texture() { throw new AssertionError(); }
}
