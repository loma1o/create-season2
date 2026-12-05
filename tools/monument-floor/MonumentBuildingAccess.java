package friends.monumentfloor.mixin;

import java.util.List;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces.MonumentBuilding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MonumentBuilding.class, remap = false)
public interface MonumentBuildingAccess {
    @Accessor("childPieces")
    List<StructurePiece> friends$rooms();
}
