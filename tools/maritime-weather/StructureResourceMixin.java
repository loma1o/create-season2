package friends.maritime.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.datafixers.DataFixer;
import friends.maritime.StructureResource;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StructureTemplateManager.class)
abstract class StructureResourceMixin {
    @Unique private static final ThreadLocal<ResourceLocation> friends$resource = new ThreadLocal<>();

    // Only the resource loader has both a path and an NBT conversion step.
    // Never patch player-saved templates, chunk NBT or the global data fixer.
    @WrapMethod(method = "loadFromResource", require = 1, allow = 1)
    private Optional<StructureTemplate> friends$identify(ResourceLocation id,
            Operation<Optional<StructureTemplate>> original) {
        ResourceLocation previous = friends$resource.get();
        friends$resource.set(id);
        try {
            return original.call(id);
        } finally {
            if (previous == null) friends$resource.remove();
            else friends$resource.set(previous);
        }
    }

    @WrapOperation(method = "readStructure(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/datafix/DataFixTypes;updateToCurrentVersion(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;I)Lnet/minecraft/nbt/CompoundTag;"),
        require = 1, allow = 1)
    private CompoundTag friends$read(DataFixTypes type, DataFixer fixer, CompoundTag data,
            int version, Operation<CompoundTag> original) {
        ResourceLocation id = friends$resource.get();
        if (id == null || type != DataFixTypes.STRUCTURE
                || SharedConstants.getCurrentVersion().getDataVersion().getVersion() != 3955)
            return original.call(type, fixer, data, version);
        return StructureResource.convert(id, data, version, tag -> original.call(type, fixer, tag, version));
    }
}
