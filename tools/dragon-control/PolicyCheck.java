import friends.dragons.TerrainPolicy;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtAccounter;
import java.io.*;

public final class PolicyCheck {
    static int checks;
    static void check(boolean ok, String message) {
        checks++;
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) throws Exception {
        for (boolean player : new boolean[]{false, true}) {
            for (boolean nativePermission : new boolean[]{false, true}) {
                check(TerrainPolicy.allowed(player, nativePermission) == (player && nativePermission), "Permission conjunction");
            }
        }
        check(!TerrainPolicy.playerAction(null), "Unknown source must not modify terrain");
        var data = new CompoundTag();
        check(!TerrainPolicy.recorded(data), "Old unstamped projectile must fail closed");
        data.putString("unrelated", "preserve");
        for (boolean player : new boolean[]{false, true, false}) {
            TerrainPolicy.record(data, player);
            var bytes = new ByteArrayOutputStream();
            NbtIo.writeCompressed(data, bytes);
            CompoundTag restored = NbtIo.readCompressed(new ByteArrayInputStream(bytes.toByteArray()), NbtAccounter.unlimitedHeap());
            check(TerrainPolicy.recorded(restored) == player, "Launch intent must survive native compressed NBT roundtrip");
            check("preserve".equals(restored.getString("unrelated")), "Other persistent data changed");
        }
        System.out.println("PASS: " + checks + " permission/NBT assertions; no game started");
    }
}
