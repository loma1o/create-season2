package friends.nature;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

public final class DeepRules {
 public static final TagKey<EntityType<?>> RATS=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.fromNamespaceAndPath("friends_nature_compat","prey"));
}
