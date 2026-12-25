package friends.russian.mixin;

import friends.russian.Russian;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.rieno.gadgetsandgizmos.lib.documentation.MarkdownDocument;
import friends.russian.GuidePages;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;


@Pseudo
@Mixin(targets = "com.rieno.gadgetsandgizmos.lib.documentation.BundledDocumentationSource", remap = false)
abstract class GuideMarkdownMixin {
    @WrapOperation(method = "lambda$load$1", at = @At(value = "INVOKE",
            target = "Lcom/rieno/gadgetsandgizmos/lib/documentation/MarkdownDocument;parse(Ljava/lang/String;)Lcom/rieno/gadgetsandgizmos/lib/documentation/MarkdownDocument;"))
    private MarkdownDocument friendsRussian$read(String source, Operation<MarkdownDocument> call) {
        var original = call.call(source);
        return Russian.active() ? GuidePages.render(original, source) : original;
    }
}
