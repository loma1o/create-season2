package friends.nature.mixin;

import dev.lopyluna.gnkinetics.content.utils.GearsRemapper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

// Keep GN's actual remap tables live. Neither a cached owner nor a registry
// snapshot is safe during startup. DirectReadHooks checks the original handlers.
@Mixin(value = BlockBehaviour.BlockStateBase.class, priority = 850, remap = false)
abstract class DirectBlockRead {
    @Unique
    private static Block friends$directBlock(Block original) {
        Block mapped = GearsRemapper.remapBlock(original);
        return mapped.equals(original) ? original : mapped;
    }
}

@Mixin(value = ItemStack.class, priority = 850, remap = false)
abstract class DirectItemRead {
    @Unique
    private static Item friends$directItem(Item original, ItemStack stack) {
        if (stack.isEmpty()) return original;
        Item mapped = GearsRemapper.remapItem(original);
        return mapped.equals(original) ? original : mapped;
    }
}
