package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import friends.nature.EmptyEffectScan;
import java.util.List;
import java.util.function.Predicate;
import net.arphex.entity.GeckoPreviewEntity;
import net.arphex.extras.ExtraProceduresSupport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "net.arphex.procedures.WorldRenderTestProcedure", remap = false)
abstract class ArphexEffectScanMixin {
    @Unique private static final EmptyEffectScan friends$effectMiss = new EmptyEffectScan();

    // Only the 125-block search for procedural effects. Keep trail drawing,
    // the separate 25-block search and native hit ordering on every frame.
    @Redirect(method = "execute(Lnet/neoforged/bus/api/Event;)V", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/arphex/extras/ExtraProceduresSupport;entitiesInCubeWithNearestFirst(Lnet/minecraft/world/level/LevelAccessor;DDDDLjava/util/function/Predicate;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static List<Entity> friends$scanEffects(LevelAccessor world, double x, double y, double z,
            double radius, Predicate<Entity> filter, Predicate<Entity> nearest) {
        Minecraft client = Minecraft.getInstance();
        if (radius != 125.0 || !(world instanceof ClientLevel level) || !client.isSameThread()
                || level != client.level || client.player == null || client.player.level() != level) {
            return ExtraProceduresSupport.entitiesInCubeWithNearestFirst(world, x, y, z, radius, filter, nearest);
        }
        var viewer = client.player;
        long ticket = friends$effectMiss.begin(level, viewer.getId(), viewer.getMainHandItem().getItem(),
                viewer.getItemBySlot(EquipmentSlot.FEET).getItem(), x, y, z, level.getGameTime(), System.nanoTime());
        if (ticket == 0) return List.of();
        var matches = ExtraProceduresSupport.entitiesInCubeWithNearestFirst(world, x, y, z, radius, filter, nearest);
        friends$effectMiss.complete(ticket, matches.isEmpty());
        return matches;
    }
}

@Pseudo
@Mixin(targets = "net.arphex.init.EntityAnimationFactory", remap = false)
abstract class ArphexAnimationTargetMixin {
    // All 127 animation targets in 6.0.5c implement this interface. Use the
    // factory's own early return, leaving the shared entity tick untouched.
    @ModifyExpressionValue(method = "onEntityTick", require = 1, allow = 1,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isClientSide()Z"))
    private static boolean friends$animationTarget(boolean clientSide, EntityTickEvent.Pre event) {
        return clientSide && event.getEntity() instanceof GeckoPreviewEntity;
    }
}
