package friends.maritime.mixin;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(FogRenderer.class)
public interface PanelFogAccess {
    @Accessor("fogRed") static float friends$getRed() { throw new AssertionError(); }
    @Accessor("fogRed") static void friends$setRed(float value) { throw new AssertionError(); }
    @Accessor("fogGreen") static float friends$getGreen() { throw new AssertionError(); }
    @Accessor("fogGreen") static void friends$setGreen(float value) { throw new AssertionError(); }
    @Accessor("fogBlue") static float friends$getBlue() { throw new AssertionError(); }
    @Accessor("fogBlue") static void friends$setBlue(float value) { throw new AssertionError(); }
    @Accessor("targetBiomeFog") static int friends$getTarget() { throw new AssertionError(); }
    @Accessor("targetBiomeFog") static void friends$setTarget(int value) { throw new AssertionError(); }
    @Accessor("previousBiomeFog") static int friends$getPrevious() { throw new AssertionError(); }
    @Accessor("previousBiomeFog") static void friends$setPrevious(int value) { throw new AssertionError(); }
    @Accessor("biomeChangedTime") static long friends$getTime() { throw new AssertionError(); }
    @Accessor("biomeChangedTime") static void friends$setTime(long value) { throw new AssertionError(); }
}
