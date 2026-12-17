package friends.nature.mixin;
import friends.nature.TemplateRepair;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(StructureTemplateManager.class)
abstract class TemplateImport {
    @ModifyArg(method="readStructure(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;",
        at=@At(value="INVOKE",target="Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;load(Lnet/minecraft/core/HolderGetter;Lnet/minecraft/nbt/CompoundTag;)V"),
        index=1, require=1)
    private CompoundTag friends$fixImportedBlocks(CompoundTag data) {
        return TemplateRepair.repair(data);
    }
}