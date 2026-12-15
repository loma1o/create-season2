package friends.nature.mixin;

import com.slainlight.mimicry.Mimicry;
import friends.nature.CaveRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import noobanidus.mods.lootr.common.block.LootrChestBlock;
import noobanidus.mods.lootr.common.block.entity.LootrChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=LootrChestBlock.class,remap=false)
abstract class LootrAmbushMixin {
    // Lootr owns the block, textures and individual inventories throughout the encounter.
    @Inject(method="useWithoutItem",at=@At("HEAD"),cancellable=true)
    private void friends$ambush(BlockState state, Level world, BlockPos pos, Player player,
            BlockHitResult hit, CallbackInfoReturnable<InteractionResult> ci) {
        if (!(world instanceof ServerLevel level) || player.isSpectator() || player.isCreative()
            || level.getDifficulty()==Difficulty.PEACEFUL || state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE
            || !(level.getBlockEntity(pos) instanceof LootrChestBlockEntity chest)
            || chest.hasBeenOpened() || chest.getPersistentData().getBoolean("friends_mimic_seen")
            || ChestBlock.isChestBlockedAt(level,pos)) return;
        var key=chest.getInfoLootTable();
        if (key==null || !CaveRules.eligible(key.location().getPath())) return;
        boolean king=key.location().toString().equals("mimicry:chests/kings_coffer");
        int chance=Mimicry.percent(level,Mimicry.MIMIC_CHANCE);
        if (!king && RandomSource.create(level.getSeed() ^ pos.asLong()*-7046029254386353131L).nextInt(100)>=chance) return;
        var mob=Mimicry.MIMIC.create(level);
        if(mob==null)return;
        if(king)mob.crown();
        var front=state.getValue(ChestBlock.FACING);
        for (BlockPos spot : new BlockPos[]{pos.relative(front),pos.above(),pos.relative(front.getClockWise()),pos.relative(front.getCounterClockWise())}) {
            if(!level.hasChunkAt(spot))continue;
            mob.moveTo(spot.getX()+0.5,spot.getY(),spot.getZ()+0.5,front.toYRot(),0);
            if(!level.noCollision(mob))continue;
            if(!level.addFreshEntity(mob))return;
            chest.getPersistentData().putBoolean("friends_mimic_seen",true);
            chest.setChanged();
            mob.wake(player);
            ci.setReturnValue(InteractionResult.CONSUME);
            return;
        }
    }
}
