import friends.maritime.SnowCatchup;
import friends.maritime.SnowLedger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** Policy and persisted ownership checks, without a server or world. */
public class SnowCatchupCheck {
    static int checks;
    static void check(boolean value,String name) { if(!value) throw new AssertionError(name); checks++; }
    public static void main(String[] args) {
        for(int layers=0;layers<=8;layers++) {
            check(SnowCatchup.layers(layers,0,false,false,false,true)==0,"summer stale snow");
            check(SnowCatchup.layers(layers,1,false,true,false,true)==layers,"permanent biome");
            check(SnowCatchup.layers(layers,0,false,false,true,true)==layers,"player layer");
            check(SnowCatchup.layers(layers,0,false,false,false,false)==layers,"ineligible surface");
            check(SnowCatchup.layers(layers,Float.NaN,false,false,false,true)==layers,"missing weather");
        }
        check(SnowCatchup.layers(0,1,false,false,false,true)==1,"ordinary snowfall cap");
        check(SnowCatchup.layers(0,1,true,false,false,true)==8,"blizzard depth");
        check(SnowCatchup.layers(8,.25f,false,false,false,true)==2,"old depth reconciles to accumulated cover");
        check(SnowCatchup.layers(0,.1f,false,false,false,true)==0,"tiny residual does not create blocks");
        check(SnowCatchup.layers(1,.1f,false,false,false,true)==1,"tiny residual keeps existing layer");
        var empty=SnowLedger.read(new CompoundTag());
        check(empty.checked==-1 && empty.placed.isEmpty() && empty.weather.isEmpty(),"legacy chunk");
        var ledger=new SnowLedger(); ledger.checked=8000;
        ledger.weather.add(-200L); ledger.weather.add(Long.MAX_VALUE);
        ledger.placed.add(600L);
        var encoded=CompoundTag.CODEC.encodeStart(NbtOps.INSTANCE,ledger.write()).getOrThrow();
        var restored=SnowLedger.read(CompoundTag.CODEC.parse(NbtOps.INSTANCE,encoded).getOrThrow());
        check(restored.checked==8000 && restored.weather.equals(ledger.weather) && restored.placed.equals(ledger.placed),"NBT round trip");
        System.out.println("PASS: "+checks+" catch-up and saved ownership checks; no game/world");
    }
}
