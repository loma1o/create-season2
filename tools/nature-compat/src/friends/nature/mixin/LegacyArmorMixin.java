package friends.nature.mixin;

import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import org.spongepowered.asm.mixin.Mixin;

// The optional bridge belongs to another mixin. Inspect it only after it has merged.
@Mixin(value = HumanoidArmorLayer.class, priority = 850, remap = false)
abstract class LegacyArmorMixin {}
