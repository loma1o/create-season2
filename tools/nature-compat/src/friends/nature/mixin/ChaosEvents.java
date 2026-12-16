package friends.nature.mixin;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Born in Chaos 1.7.6. Skip unrelated global subscribers including seasonal
// invasions and the spirit slow. Never cancel the shared NeoForge event.
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.PositiveFertilizerProcedure"},remap=false)
abstract class ChaosBonemealMixin {
 @Inject(method="onBonemeal",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.AxeAtackProcedure",
 "net.mcreator.borninchaosv.procedures.BabySpiderAtackProcedure",
 "net.mcreator.borninchaosv.procedures.BlockSkeletonTrasherProcedure",
 "net.mcreator.borninchaosv.procedures.BloodyGadflyAtacProcedure",
 "net.mcreator.borninchaosv.procedures.BoneBarrierProProcedure",
 "net.mcreator.borninchaosv.procedures.ChillingHorrorEventMobsAttacksProcedure",
 "net.mcreator.borninchaosv.procedures.CorpseflyatacProcedure",
 "net.mcreator.borninchaosv.procedures.CursedMarkAtacProcedure",
 "net.mcreator.borninchaosv.procedures.DimonBaitProcedure",
 "net.mcreator.borninchaosv.procedures.DireHoundLeaderAtackProcedure",
 "net.mcreator.borninchaosv.procedures.DreadHoundAtacProcedure",
 "net.mcreator.borninchaosv.procedures.FirelightDProcedure",
 "net.mcreator.borninchaosv.procedures.GluttonfishatackProcedure",
 "net.mcreator.borninchaosv.procedures.IceBarrierAttackProcedure",
 "net.mcreator.borninchaosv.procedures.InfernalSpiritAtackProcedure",
 "net.mcreator.borninchaosv.procedures.InsectProtectionTrigerProcedure",
 "net.mcreator.borninchaosv.procedures.KrampusAttackProcedure",
 "net.mcreator.borninchaosv.procedures.KrampusHenchmanAttackProcedure",
 "net.mcreator.borninchaosv.procedures.LifestealerAtackProcedure",
 "net.mcreator.borninchaosv.procedures.LifestealerTFAtackProcedure",
 "net.mcreator.borninchaosv.procedures.LordPumpkinheadatackProcedure",
 "net.mcreator.borninchaosv.procedures.LordPumpkinheadsHatHitProcedure",
 "net.mcreator.borninchaosv.procedures.LordsFelsteedatackProcedure",
 "net.mcreator.borninchaosv.procedures.LordTheHeadlessAtackProcedure",
 "net.mcreator.borninchaosv.procedures.MissionaryHatpProcedure",
 "net.mcreator.borninchaosv.procedures.MotherSpiderAtackProcedure",
 "net.mcreator.borninchaosv.procedures.MrPumpkinAtacProcedure",
 "net.mcreator.borninchaosv.procedures.NightmareStalkerDamProcedure",
 "net.mcreator.borninchaosv.procedures.PiritAtacProcedure",
 "net.mcreator.borninchaosv.procedures.PumpkinbruiserAtacProcedure",
 "net.mcreator.borninchaosv.procedures.SerPumpkinheadAtacProcedure",
 "net.mcreator.borninchaosv.procedures.SkeletonThrasherDProcedure",
 "net.mcreator.borninchaosv.procedures.SpinyShellArmorKazhdyiTikDliaShliemaProcedure",
 "net.mcreator.borninchaosv.procedures.SpiritGuideAtacProcedure",
 "net.mcreator.borninchaosv.procedures.SpiritofChaosAtackProcedure",
 "net.mcreator.borninchaosv.procedures.VampiricTouchAtackProcedure",
 "net.mcreator.borninchaosv.procedures.ZombieBruiseratackProcedure",
 "net.mcreator.borninchaosv.procedures.ZombieclownatacProcedure",
 "net.mcreator.borninchaosv.procedures.ZombiefishermanatackProcedure",
 "net.mcreator.borninchaosv.procedures.ZombieLumberjackAtackProcedure"},remap=false)
abstract class ChaosEntityAttackedMixin {
 @Inject(method="onEntityAttacked",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.ChaoticSpringEventDropProcedure",
 "net.mcreator.borninchaosv.procedures.ChillingHorrorEventDropProcedure",
 "net.mcreator.borninchaosv.procedures.DarkWardActivProcedure",
 "net.mcreator.borninchaosv.procedures.DeathTotemKoghdaPriedmietNakhoditsiaVRukieProcedure",
 "net.mcreator.borninchaosv.procedures.EasterDropProcedure",
 "net.mcreator.borninchaosv.procedures.ExperienceContainerDeathProcedure",
 "net.mcreator.borninchaosv.procedures.HalloweenEventDropProcedure",
 "net.mcreator.borninchaosv.procedures.KillinganimalsProcedure",
 "net.mcreator.borninchaosv.procedures.KillingVillagersProcedure",
 "net.mcreator.borninchaosv.procedures.LivingCocoonDeadProcedure",
 "net.mcreator.borninchaosv.procedures.LivingcocoonplayersideDeadProcedure",
 "net.mcreator.borninchaosv.procedures.LunarSpruceCowboyPProcedure",
 "net.mcreator.borninchaosv.procedures.ObsessiondeadProcedure",
 "net.mcreator.borninchaosv.procedures.RampagePProcedure",
 "net.mcreator.borninchaosv.procedures.ZombieMaggotsProcedure"},remap=false)
abstract class ChaosEntityDeathMixin {
 @Inject(method="onEntityDeath",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.AttackoftheDisobedientProcedure",
 "net.mcreator.borninchaosv.procedures.BabyspidercontrolledAtackProcedure",
 "net.mcreator.borninchaosv.procedures.MinionsattacktargetProcedure",
 "net.mcreator.borninchaosv.procedures.MissionaryAtacktargetProcedure"},remap=false)
abstract class ChaosEntitySetsAttackTargetMixin {
 @Inject(method="onEntitySetsAttackTarget",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.ChaoticSpringEventSpawnProcedure",
 "net.mcreator.borninchaosv.procedures.ChillingHorrorEventSpawnProcedure",
 "net.mcreator.borninchaosv.procedures.HalloweenEventSpawnProcedure"},remap=false)
abstract class ChaosEntitySpawnedMixin {
 @Inject(method="onEntitySpawned",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.PositiveTamingProcedure"},remap=false)
abstract class ChaosEntityTamedMixin {
 @Inject(method="onEntityTamed",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.WarningSoundProcedure"},remap=false)
abstract class ChaosPlayerTickMixin {
 @Inject(method="onPlayerTick",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.EvilCarvedPumpkinPProcedure",
 "net.mcreator.borninchaosv.procedures.FragileScorchedPlanksPProcedure",
 "net.mcreator.borninchaosv.procedures.HewnScorchedLogPProcedure"},remap=false)
abstract class ChaosRightClickBlockMixin {
 @Inject(method="onRightClickBlock",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.DarkRitualDaggerPProcedure",
 "net.mcreator.borninchaosv.procedures.DreadHoundPriNazhatiiPravoiKnopkiNaSushchnostProcedure",
 "net.mcreator.borninchaosv.procedures.SwarmerPreparationProcedure",
 "net.mcreator.borninchaosv.procedures.ThornshellCrabPriShchielchkiePKMPoSushchnostiProcedure",
 "net.mcreator.borninchaosv.procedures.TransmutingElixirclicProcedure"},remap=false)
abstract class ChaosRightClickEntityMixin {
 @Inject(method="onRightClickEntity",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
@Pseudo
@Mixin(targets={
 "net.mcreator.borninchaosv.procedures.EatingRottenFleshProcedure"},remap=false)
abstract class ChaosUseItemFinishMixin {
 @Inject(method="onUseItemFinish",at=@At("HEAD"),cancellable=true,require=1)
 private static void friends$skip(CallbackInfo ci){ci.cancel();}
}
