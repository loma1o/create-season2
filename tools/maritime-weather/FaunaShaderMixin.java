package friends.maritime.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import foundry.veil.impl.client.render.shader.processor.VanillaShaderProcessor;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Veil 4.6 walks the operand of every return, including a void return with no operand.
 * Keep the four discarded vertices out of the remaining shading code in exactly
 * the same way, without repackaging FAUNA's shader or changing other renderers. */
@Mixin(value = VanillaShaderProcessor.class, remap = false)
abstract class FaunaShaderMixin {
    @ModifyVariable(method = "modify", at = @At("HEAD"), index = 6, argsOnly = true)
    private static String friends$skipMaskedFaces(String source,
            @Local(argsOnly = true) ResourceLocation name) {
        if (name == null || !name.getNamespace().equals("faunaengine")
                || !name.getPath().equals("shaders/core/fauna_cubes.vsh")) return source;
        int range = source.indexOf("if (Range == 3) {", source.indexOf("void main()"));
        int end = source.lastIndexOf('}');
        if (range < 0 || range >= end) return source;
        String body = source.substring(range, end);
        // Only this loop-free 1.4 shader has four exits right after discardVertex().
        if (!body.contains("if (top != (side == 0))") || body.contains("for (")
                || body.contains("while (") || body.contains("switch (")
                || body.split("discardVertex\\(\\);\\s*return;", -1).length != 5
                || body.split("return;", -1).length != 5) return source;
        // The GL preprocessor also flattens chained comparisons and rewrites
        // do/while as while. Use one explicit iteration and an intermediate bool.
        body = body.replace("if (top != (side == 0))",
                "bool friendsFront = side == 0;\n        if (top != friendsFront)");
        return source.substring(0, range) + "for (int friendsFace = 0; friendsFace < 1; ++friendsFace) {\n"
                + body.replace("return;", "break;") + "\n}\n" + source.substring(end);
    }
}
