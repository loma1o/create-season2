package friends.nature.mixin;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.world.entity.animal.Animal;
@Mixin(value=Animal.class,priority=850)
abstract class FlowerAnimalMixin {}