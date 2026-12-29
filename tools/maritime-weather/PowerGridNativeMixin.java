package friends.maritime.mixin;

import friends.maritime.PowerGridNative;
import java.io.InputStream;
import java.nio.file.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "org.patryk3211.powergrid.electricity.sim.solver.NativeMNA", remap = false)
abstract class PowerGridNativeMixin {
    @Redirect(method = "tryLoad", require = 0, allow = 1, at = @At(value = "INVOKE",
        target = "Ljava/lang/ClassLoader;getResourceAsStream(Ljava/lang/String;)Ljava/io/InputStream;"))
    private static InputStream friends$nativeResource(ClassLoader loader, String name) {
        InputStream original = loader.getResourceAsStream(name);
        return original != null ? original : PowerGridNative.fallback(Path.of("."), name);
    }
}
