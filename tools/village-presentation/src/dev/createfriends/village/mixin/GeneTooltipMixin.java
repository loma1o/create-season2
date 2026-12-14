package dev.createfriends.village.mixin;
import java.util.ArrayList;
import java.util.Iterator;
import net.conczin.mca.client.gui.InteractScreen;
import net.conczin.mca.entity.ai.Genetics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
@Mixin(value=InteractScreen.class,remap=false)
public abstract class GeneTooltipMixin {
 @Redirect(method="drawTextPopups",at=@At(value="INVOKE",target="Lnet/conczin/mca/entity/ai/Genetics;iterator()Ljava/util/Iterator;"))
 private Iterator<Genetics.Gene> friends$visibleGenes(Genetics genetics) {
  var visible=new ArrayList<Genetics.Gene>();
  for(var gene:genetics) {
   if(gene.getType()!=Genetics.BREAST)visible.add(gene);
  }
  return visible.iterator();
 }
}
