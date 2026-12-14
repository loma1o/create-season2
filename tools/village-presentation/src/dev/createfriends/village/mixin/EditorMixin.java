package dev.createfriends.village.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

import net.conczin.mca.client.gui.VillagerEditorScreen;
import net.conczin.mca.entity.ai.Genetics;
@Mixin(value=VillagerEditorScreen.class,remap=false)
public abstract class EditorMixin {
 @Inject(method="addGeneSlider",at=@At("HEAD"),cancellable=true)
 private void friends$hideBreastGene(int x,int y,int width,Genetics.GeneType gene,CallbackInfo ci) {
  if(gene==Genetics.BREAST)ci.cancel();
 }
}
