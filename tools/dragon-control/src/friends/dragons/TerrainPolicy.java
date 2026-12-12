package friends.dragons;

import net.magister.liberanimalium.attack.entity.AttackProjectileEntity;
import net.magister.liberanimalium.chassis.FaunaBase;
import net.magister.liberanimalium.config.WorldRules;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;

/** Terrain permission follows the player action, not the current rider at impact. */
public final class TerrainPolicy {
    private static final String PLAYER_SHOT = "friends_dragons_player_shot";
    private TerrainPolicy() {}

    public static boolean allowed(boolean playerAction, boolean nativePermission) {
        return playerAction && nativePermission;
    }

    public static boolean steered(Entity source) {
        // Native steeredByRider checks the controlling passenger is the owner.
        return source instanceof FaunaBase dragon && dragon.steeredByRider();
    }

    public static void record(CompoundTag data, boolean playerAction) {
        data.putBoolean(PLAYER_SHOT, playerAction);
    }

    public static boolean recorded(CompoundTag data) {
        return data.getBoolean(PLAYER_SHOT);
    }

    public static void stamp(AttackProjectileEntity projectile) {
        // Called once after the native owner constructor. NeoForge persists this tag.
        record(projectile.getPersistentData(), steered(projectile.getOwner()));
    }

    public static boolean playerAction(Entity source) {
        if (source instanceof AttackProjectileEntity projectile) {
            // Absent flags (including old projectiles) fail closed. Mounting later
            // cannot authorize an AI shot; dismounting does not revoke a fired shot.
            return recorded(projectile.getPersistentData());
        }
        return steered(source);
    }

    public static boolean fire(Level level, Entity source) {
        return allowed(playerAction(source), WorldRules.maySetFire(level));
    }

    public static boolean breaks(Level level, Entity source) {
        return allowed(playerAction(source), WorldRules.mayBreakBlocks(level));
    }
}
