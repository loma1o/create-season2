package friends.nature.mixin;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="com.github.alexthe666.alexsmobs.world.AMWorldRegistry", remap=false)
abstract class FaunaGroups {
    @Inject(method="addBiomeSpawns", at=@At("RETURN"))
    private static void friends$groups(Holder<Biome> biome, ModifiableBiomeInfo.BiomeInfo.Builder builder, CallbackInfo ci) {
        var entries = builder.getMobSpawnSettings().getSpawner(MobCategory.CREATURE);
        for (int i=0; i<entries.size(); i++) {
            var entry=entries.get(i);
            var id=BuiltInRegistries.ENTITY_TYPE.getKey(entry.type);
            if (!id.getNamespace().equals("alexsmobs")) continue;
            int weight=entry.getWeight().asInt();
            switch (id.getPath()) {
                case "seal" -> entries.set(i,new SpawnerData(entry.type,weight,2,4));
                case "hummingbird","blue_jay","endergrade" -> entries.set(i,new SpawnerData(entry.type,weight,1,2));
                case "mudskipper" -> entries.set(i,new SpawnerData(entry.type,weight,2,3));
            }
        }
    }
}

@Mixin(targets="com.github.alexthe666.alexsmobs.entity.ai.LeafcutterAntAIForageLeaves", remap=false)
abstract class GentleForage {
    @Inject(method="breakLeaves",at=@At("HEAD"),cancellable=true)
    private void friends$preserveLeaves(CallbackInfo ci) { ci.cancel(); }
}

@Mixin(targets="com.github.alexthe666.alexsmobs.entity.ai.HummingbirdAIPollinate", remap=false)
abstract class GentlePollination {
    @ModifyConstant(method="pollinate",constant=@Constant(intValue=200),require=1,allow=1)
    private int friends$pollinationDelay(int original) { return original*3; }
}

@Mixin(targets="com.github.alexthe666.alexsmobs.entity.EntityPotoo", remap=false)
abstract class QuietPotoo {
    @ModifyConstant(method="tick",constant=@Constant(intValue=40),require=1,allow=1)
    private int friends$callDelay(int original) { return 600; }
}