package friends.maritime.mixin;

import friends.maritime.FishingBalance;
import java.util.List;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.ExecutionCommandSource;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=CommandFunction.class,remap=false)
interface FishingFunctionMixin {
    @ModifyVariable(method="fromLines",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private static List<String> friends$fishingBalance(List<String> value,ResourceLocation id,
            CommandDispatcher<?> dispatcher,ExecutionCommandSource<?> source,List<String> original) {
        return FishingBalance.rewrite(id,value);
    }
}
