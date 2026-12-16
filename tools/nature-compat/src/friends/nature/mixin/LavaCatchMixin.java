package friends.nature.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;
import com.scouter.netherdepthsupgrade.entity.entities.LavaFishingBobberEntity;
import friends.maritime.FishingCompat;
import friends.nature.FishCatalog;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=LavaFishingBobberEntity.class,remap=false)
abstract class LavaCatchMixin {
    // The lava rod bypasses vanilla retrieve and launches its item a block above the hook.
    @WrapOperation(method="spawnItemDrop",at=@At(value="INVOKE",
        target="Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean friends$lava(Level level, Entity drop, Operation<Boolean> spawn, Player fisher, ItemStack original) {
        boolean added=spawn.call(level,drop);
        if(!added || !friends.nature.Reel.personal() || !(fisher instanceof ServerPlayer player) || !(drop instanceof ItemEntity item)
                || level.dimension()!=Level.NETHER || !item.isAlive()) return added;
        var stack=item.getItem().copy();
        String id=FishCatalog.LAVA.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if(id==null || stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().contains("reelrivals")) return added;
        var functions=player.serverLevel().getServer().getFunctions();
        var fn=functions.get(ResourceLocation.parse("friends_fishing:species/"+id));
        if(fn.isEmpty() || functions.get(ResourceLocation.parse("reelrivals:catch/weigh")).isEmpty()
            || functions.get(ResourceLocation.parse("reelrivals:catch/score")).isEmpty()) return added;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,t->FishingCompat.mark(t,id));
        item.setItem(stack);
        functions.execute(fn.get(),player.createCommandSourceStack().withPosition(item.position())
            .withPermission(2).withSuppressedOutput());
        return added;
    }
}
