package friends.maritime.mixin;

import net.antopfr.advancedweather.client.frost.FrozenGround;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = FrozenGround.class, remap = false)
public interface SnowWindAccessor {
    @Accessor("plasterX")
    static float windX() { throw new AssertionError(); }
    @Accessor("plasterZ")
    static float windZ() { throw new AssertionError(); }
}
