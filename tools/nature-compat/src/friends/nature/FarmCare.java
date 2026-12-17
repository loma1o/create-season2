package friends.nature;

import net.minecraft.world.entity.animal.Animal;
import org.athisworkshop.animalhusbandry.care.AnimalCareData;
import org.athisworkshop.animalhusbandry.registry.ModAttachments;
import org.athisworkshop.animalhusbandry.registry.neoforge.ModAttachmentsImpl;

public final class FarmCare {
    public static boolean flower(Animal a) {
        return "friendsandfoes:moobloom".equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(a.getType()).toString());
    }
    public static net.minecraft.world.entity.EntityType<?> careType(Animal a) {
        return flower(a) ? net.minecraft.world.entity.EntityType.COW : a.getType();
    }
    private FarmCare() {}

    // Do not create Animal Husbandry data for unrelated modded mobs.
    public static AnimalCareData owned(Animal animal) {
        if (!animal.hasData(ModAttachmentsImpl.CARE_DATA.get())) return null;
        var care = ModAttachments.getCareData(animal);
        return care != null && care.isDomesticated ? care : null;
    }

    public static float limit(float multiplier) {
        return Math.clamp(multiplier, 1.0f, 2.0f);
    }

    public static int ration(int days, int available, boolean glutton) {
        if (days <= 0 || available <= 0) return 0;
        return glutton && available >= 2 ? 2 : 1;
    }
}
