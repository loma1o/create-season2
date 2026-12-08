package friends.maritime;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;

/** Server-only, saved with the chunk. Never inferred from the current season alone. */
public final class SnowLedger {
    public long checked=-1;
    public final Set<Long> weather=new HashSet<>(), placed=new HashSet<>();
    public static SnowLedger read(CompoundTag tag) {
        var value=new SnowLedger(); value.checked=tag.contains("checked")?tag.getLong("checked"):-1;
        for(long pos:tag.getLongArray("weather")) value.weather.add(pos);
        for(long pos:tag.getLongArray("placed")) value.placed.add(pos);
        return value;
    }
    public CompoundTag write() {
        var tag=new CompoundTag(); tag.putLong("checked",checked);
        tag.putLongArray("weather",weather.stream().mapToLong(Long::longValue).toArray());
        tag.putLongArray("placed",placed.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }
}
