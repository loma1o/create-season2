package friends.nature.mixin;

import friends.nature.SearchWindow;
import friends.nature.VillagerSearch;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.conczin.mca.entity.ai.navigation.MCAWalkNodeEvaluator", remap = false)
abstract class VillagerSearchMixin extends WalkNodeEvaluator {
    @Unique private SearchWindow<BlockState> friends$blocks;

    @Inject(method = "prepare", at = @At("TAIL"), require = 1)
    private void friends$startSearch(PathNavigationRegion region, Mob mob, CallbackInfo ci) {
        // Projected building plans use a custom region and a different context.
        if (region.getClass() != PathNavigationRegion.class || currentContext == null
                || currentContext.getClass() != PathfindingContext.class
                || !(mob.level() instanceof ServerLevel level) || !level.getServer().isSameThread()) return;
        if (friends$blocks == null) friends$blocks = new SearchWindow<>();
        else friends$blocks.clear();
        currentContext = new VillagerSearch(region, mob, friends$blocks);
    }

    @Inject(method = "done", at = @At("TAIL"), require = 1)
    private void friends$endSearch(CallbackInfo ci) {
        if (friends$blocks != null) friends$blocks.clear();
    }
}
