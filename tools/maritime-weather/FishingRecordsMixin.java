package friends.maritime.mixin;
import friends.maritime.FishingRecords;
import friends.maritime.FishingCompat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ExecutionCommandSource;
import net.minecraft.commands.execution.ExecutionContext;
import net.minecraft.commands.execution.Frame;
import net.minecraft.commands.execution.tasks.CallFunction;
import net.minecraft.commands.functions.InstantiatedFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=CallFunction.class,remap=false)
abstract class FishingRecordsMixin {
    @Shadow @Final private InstantiatedFunction<?> function;
    @Inject(method="execute(Lnet/minecraft/commands/ExecutionCommandSource;Lnet/minecraft/commands/execution/ExecutionContext;Lnet/minecraft/commands/execution/Frame;)V",at=@At("HEAD"))
    private void friends$fishing(ExecutionCommandSource<?> source,ExecutionContext<?> context,Frame frame,CallbackInfo ci) {
        if(source instanceof CommandSourceStack command)FishingRecords.before(function.id(),command);
    }
    @Inject(method="execute(Lnet/minecraft/commands/ExecutionCommandSource;Lnet/minecraft/commands/execution/ExecutionContext;Lnet/minecraft/commands/execution/Frame;)V",at=@At("RETURN"))
    private void friends$fishingCompat(ExecutionCommandSource<?> source,ExecutionContext<?> context,Frame frame,CallbackInfo ci) {
        if(source instanceof CommandSourceStack command)FishingCompat.after(function.id(),command);
    }
}
