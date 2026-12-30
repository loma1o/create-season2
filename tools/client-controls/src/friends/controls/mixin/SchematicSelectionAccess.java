package friends.controls.mixin;

import com.simibubi.create.content.schematics.client.SchematicHandler;
import com.simibubi.create.content.schematics.client.ToolSelectionScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = SchematicHandler.class, remap = false)
public interface SchematicSelectionAccess {
    @Accessor("selectionScreen")
    ToolSelectionScreen friendsControls$selection();
}
