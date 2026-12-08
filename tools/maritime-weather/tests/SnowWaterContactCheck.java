import friends.maritime.SnowWaterContact;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public class SnowWaterContactCheck {
    static int checks;
    static void check(boolean value, String name) {
        if (!value) throw new AssertionError(name);
        checks++;
    }
    public static void main(String[] args) {
        var plot = new BlockPos(10000000, 50, -10000000);
        Function<Vec3,Vec3> afloat = v -> v.subtract(Vec3.atLowerCornerOf(plot)).add(30, 144, 40);
        Function<Vec3,Vec3> submerged = v -> afloat.apply(v).add(0, -2, 0);
        Predicate<Vec3> sea = p -> p.y < 144 && p.x >= 30 && p.x < 31 && p.z >= 40 && p.z < 41;
        Predicate<Vec3> outside = p -> false;
        check(!SnowWaterContact.touches(plot,1,afloat,sea,outside), "above surface preserved");
        for (int layers=1; layers<=8; layers++) {
            check(SnowWaterContact.touches(plot,layers,submerged,sea,outside), "submerged layer count "+layers);
            check(!SnowWaterContact.touches(plot,layers,submerged,sea,p->true), "sealed dry cell "+layers);
        }
        check(!SnowWaterContact.touches(plot,8,submerged,sea,p->p.y>143), "full-height snow protected by dry air above");
        Function<Vec3,Vec3> tilted = v -> {
            var local=v.subtract(Vec3.atLowerCornerOf(plot));
            double c=Math.sqrt(0.5);
            return new Vec3(30+local.x*c-local.y*c,144.1-local.x*c+local.y*c,40+local.z);
        };
        check(SnowWaterContact.touches(plot,1,tilted,sea,outside), "tilted snow contacts water");
        check(!SnowWaterContact.touches(plot,1,submerged,p->false,outside), "absent water or unloaded terrain preserved");
        check(SnowWaterContact.touches(plot,1,submerged,p->sea.test(p)&&p.x>30.8,outside), "edge contact with dry center");
        check(!SnowWaterContact.touches(plot,1,afloat,p->p.y<144.02,outside), "water below actual snow probe preserved");
        check(!SnowWaterContact.touches(plot,1,Function.identity(),sea,outside), "plot coordinates are not world water coordinates");
        System.out.println("PASS: "+checks+" water-contact cases using shipped SnowWaterContact; no game/world launched");
    }
}
