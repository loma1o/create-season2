package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// ArPhEx 6.0.5c global event handlers, grouped by the exact entry point.
// Do not intercept entity AI or cancel the shared NeoForge event.
@Pseudo
@Mixin(targets={"net.arphex.procedures.BreakBlockProcedure","net.arphex.procedures.GlobalBlockBrokenProcedure"},remap=false)
abstract class ArphexBlockBreakMixin {
 @Inject(method="onBlockBreak",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.GlobalBlockPlacedProcedure","net.arphex.procedures.SummonAltarProcedure"},remap=false)
abstract class ArphexBlockPlaceMixin {
 @Inject(method="onBlockPlace",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.PlayerChatTormentorProcedure"},remap=false)
abstract class ArphexChatMixin {
 @Inject(method="onChat",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.DwellerLifestealProcedure","net.arphex.procedures.EntityHurtWithoutSourceProcedure","net.arphex.procedures.Lifesteal2Procedure"},remap=false)
abstract class ArphexEntityAttackedMixin {
 @Inject(method="onEntityAttacked",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.EntityDiesProcedure"},remap=false)
abstract class ArphexEntityDeathMixin {
 @Inject(method="onEntityDeath",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.EntityJoinsWorldProcedure"},remap=false)
abstract class ArphexEntityJoinMixin {
 @Inject(method="onEntityJoin",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.EntityJumpsProcedure"},remap=false)
abstract class ArphexEntityJumpMixin {
 @Inject(method="onEntityJump",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.DwellerTargetProcedure"},remap=false)
abstract class ArphexEntitySetsAttackTargetMixin {
 @Inject(method="onEntitySetsAttackTarget",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.BloodWormOnInitialEntitySpawnProcedure","net.arphex.procedures.EntitySpawnProcedure","net.arphex.procedures.EntitySpawnsProcedure","net.arphex.procedures.MaggotOnInitialEntitySpawnProcedure"},remap=false)
abstract class ArphexEntitySpawnedMixin {
 @Inject(method="onEntitySpawned",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.BloodWormEntityVisualScaleProcedure","net.arphex.procedures.ClimbingProcedure","net.arphex.procedures.EntitiesTickProcedure","net.arphex.procedures.RushScareSolidBoundingBoxConditionProcedure","net.arphex.procedures.ScorpioidBloodlusterEntityVisualScaleProcedure","net.arphex.procedures.SpiderMothDwellerBoundingBoxScaleProcedure","net.arphex.procedures.SpiderMothDwellerEntityVisualScaleProcedure"},remap=false)
abstract class ArphexEntityTickMixin {
 @Inject(method="onEntityTick",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.SpiderShieldProcedure"},remap=false)
abstract class ArphexExtraDamageMixin {
 @Inject(method="onExtraDamage",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.EntityDespawnsProcedure"},remap=false)
abstract class ArphexExtraLeaveMixin {
 @Inject(method="onExtraLeave",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.DamageReductionProcedure"},remap=false)
abstract class ArphexExtraLivingDamageMixin {
 @Inject(method="onExtraLivingDamage",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.DamageAfterProcedure"},remap=false)
abstract class ArphexExtraLivingDamageReportedMixin {
 @Inject(method="onExtraLivingDamageReported",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.EntitySpawnReasonProcedure"},remap=false)
abstract class ArphexExtraSpawnMixin {
 @Inject(method="onExtraSpawn",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.NoDropDimensionProcedure"},remap=false)
abstract class ArphexGemDroppedMixin {
 @Inject(method="onGemDropped",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.HitBlockProcedure"},remap=false)
abstract class ArphexLeftClickBlockMixin {
 @Inject(method="onLeftClickBlock",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.CriticalHitProcedure"},remap=false)
abstract class ArphexPlayerCriticalHitMixin {
 @Inject(method="onPlayerCriticalHit",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.PlayerSleepsProcedure","net.arphex.procedures.PlayerTriesToSleepProcedure"},remap=false)
abstract class ArphexPlayerInBedMixin {
 @Inject(method="onPlayerInBed",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.PlayerJoinsProcedure"},remap=false)
abstract class ArphexPlayerLoggedInMixin {
 @Inject(method="onPlayerLoggedIn",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.DiesWithoutSourceProcedure","net.arphex.procedures.PlayerRespawnsProcedure"},remap=false)
abstract class ArphexPlayerRespawnedMixin {
 @Inject(method="onPlayerRespawned",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.DimensionTickProcedure","net.arphex.procedures.GameModeDetectorProcedure"},remap=false)
abstract class ArphexPlayerTickMixin {
 @Inject(method="onPlayerTick",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.RightClickBlockProcedure"},remap=false)
abstract class ArphexRightClickBlockMixin {
 @Inject(method="onRightClickBlock",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.RightClickEntityProcedure"},remap=false)
abstract class ArphexRightClickEntityMixin {
 @Inject(method="onRightClickEntity",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.AnyItemUsedProcedure"},remap=false)
abstract class ArphexUseItemStartMixin {
 @Inject(method="onUseItemStart",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.WorldLoadProcedure"},remap=false)
abstract class ArphexWorldLoadMixin {
 @Inject(method="onWorldLoad",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={"net.arphex.procedures.WorldTickProcedure"},remap=false)
abstract class ArphexWorldTickMixin {
 @Inject(method="onWorldTick",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
