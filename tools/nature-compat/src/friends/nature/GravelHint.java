package friends.nature;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import noobanidus.mods.lootr.common.api.LootrTags;
import noobanidus.mods.lootr.common.block.LootrBrushableBlock;
import noobanidus.mods.lootr.common.block.entity.LootrBrushableBlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum GravelHint implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation ID = ResourceLocation.parse("friends_nature_compat:brush");

    public static boolean available(BlockAccessor target) {
        if (!(target.getBlock() instanceof LootrBrushableBlock)
                || !target.getBlockState().is(LootrTags.Blocks.GRAVELS)
                || !(target.getBlockEntity() instanceof LootrBrushableBlockEntity gravel)) return false;
        var player = target.getPlayer();
        return player != null && !gravel.hasClientOpened(player);
    }

    @Override public ResourceLocation getUid() { return ID; }

    @Override public void appendTooltip(ITooltip tooltip, BlockAccessor target, IPluginConfig config) {
        if (available(target)) tooltip.add(Component.translatable("hint.friends_nature_compat.brush")
                .withStyle(ChatFormatting.YELLOW));
    }
}
