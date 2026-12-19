package friends.nature;

import friends.nature.mixin.GhastGoalsAccess;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

@EventBusSubscriber(modid="friends_nature_compat")
public final class ChargingGhasts {
    private static final String CHARGER = "friends_kamikaze";
    private static final int WINDUP_TICKS = 40;

    @SubscribeEvent
    public static void select(FinalizeSpawnEvent event) {
        if (!event.isSpawnCancelled() && event.getSpawnType() == MobSpawnType.NATURAL
                && event.getEntity() instanceof Ghast ghast
                && ghast.level().dimension() == Level.NETHER && ghast.getRandom().nextInt(5) == 0) {
            ghast.addTag(CHARGER);
        }
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Ghast ghast)
                || !ghast.getTags().contains(CHARGER)) return;
        var goals = ((GhastGoalsAccess)ghast).friends$goalSelector();
        goals.removeAllGoals(goal -> true);
        goals.addGoal(0, new Charge(ghast, level));
    }

    private static final class Charge extends Goal {
        private final Ghast ghast;
        private final ServerLevel level;
        private ServerPlayer target;
        private int age;

        private Charge(Ghast ghast, ServerLevel level) {
            this.ghast = ghast;
            this.level = level;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() {
            target = null;
            double range = 32 * 32;
            for (ServerPlayer player : level.players()) {
                double distance = ghast.distanceToSqr(player);
                if (distance < range && eligible(player) && ghast.hasLineOfSight(player)) {
                    range = distance;
                    target = player;
                }
            }
            return target != null;
        }

        @Override public boolean canContinueToUse() {
            return target != null && target.level() == level && eligible(target)
                && ghast.distanceToSqr(target) < 40 * 40 && ghast.hasLineOfSight(target) && age < 140;
        }

        private boolean eligible(ServerPlayer player) {
            return player.isAlive() && !player.isCreative() && !player.isSpectator();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void start() {
            age = 0;
            ghast.setCharging(true);
            target.displayClientMessage(Component.translatable("friends_nature_compat.ghast.windup"), true);
            level.playSound(null, ghast.blockPosition(), SoundEvents.GHAST_WARN, SoundSource.HOSTILE, 3f, .8f);
        }

        @Override public void stop() {
            target = null;
            ghast.setCharging(false);
            ghast.setDeltaMovement(Vec3.ZERO);
        }

        @Override public void tick() {
            if (target == null) return;
            Vec3 origin = ghast.getBoundingBox().getCenter();
            Vec3 delta = target.getEyePosition().subtract(origin);
            Vec3 direction = delta.normalize();
            face(direction);
            if (++age <= WINDUP_TICKS) {
                ghast.setDeltaMovement(Vec3.ZERO);
                if (age % 5 == 0) {
                    Vec3 mouth = origin.add(direction.scale(1.7));
                    level.sendParticles(ParticleTypes.FLAME, mouth.x, mouth.y, mouth.z,
                        5 + age / 4, .45, .3, .45, .025);
                    level.sendParticles(ParticleTypes.SMOKE, mouth.x, mouth.y, mouth.z,
                        3, .22, .2, .22, .012);
                }
                if (age == WINDUP_TICKS) {
                    level.playSound(null, ghast.blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.HOSTILE, 3f, .9f);
                }
                return;
            }
            if (delta.lengthSqr() <= 2.8 * 2.8) {
                burst();
                ghast.discard();
                return;
            }
            ghast.setDeltaMovement(direction.scale(.48));
        }

        private void face(Vec3 direction) {
            if (direction.horizontalDistanceSqr() < 1e-8) return;
            float yaw = (float)(Mth.atan2(direction.z, direction.x) * (180.0 / Math.PI)) - 90f;
            ghast.setYRot(yaw);
            ghast.setYHeadRot(yaw);
            ghast.setYBodyRot(yaw);
        }

        private void burst() {
            Vec3 center = ghast.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
            level.playSound(null, ghast.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3f, 1f);
            var source = level.damageSources().explosion(ghast, ghast);
            for (ServerPlayer player : level.players()) {
                double distance = center.distanceTo(player.getBoundingBox().getCenter());
                if (distance < 4 && eligible(player) && ghast.hasLineOfSight(player)) {
                    float limit = level.getDifficulty() == Difficulty.HARD ? 12.5f : 18f;
                    float damage = Math.min(limit, (float)(24 - 4 * distance));
                    if (player.hurt(source, damage)) {
                        player.knockback(.6, center.x - player.getX(), center.z - player.getZ());
                    }
                }
            }
        }
    }
}
