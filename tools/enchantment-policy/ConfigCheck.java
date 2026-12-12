import com.electronwill.nightconfig.core.*;
import com.leclowndu93150.thaumaturge.config.ThaumaturgeCommonConfig;
import friends.enchant.WorldPolicy;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec;
import java.util.*;
public final class ConfigCheck {
 static CommentedConfig defaults(UnmodifiableConfig src) {
  var out=CommentedConfig.inMemory();src.valueMap().forEach((key,value)->{
   if(value instanceof UnmodifiableConfig child)out.set(List.of(key),defaults(child));
   else if(value instanceof ModConfigSpec.ValueSpec spec)out.set(List.of(key),spec.getDefault());
  });return out;
 }
 public static void main(String[] args)throws Exception {
  var spec=ThaumaturgeCommonConfig.SPEC;var config=defaults(spec.getSpec());spec.correct(config);
  // Use the real sealed FML record; no fake implementation or loader boot.
  var constructor=Class.forName("net.neoforged.fml.config.LoadedConfig").getDeclaredConstructors()[0];constructor.setAccessible(true);
  spec.acceptConfig((IConfigSpec.ILoadedConfig)constructor.newInstance(config,null,null));
  if(!WorldPolicy.configureValues())throw new AssertionError("Expected native true defaults to change");
  if(ThaumaturgeCommonConfig.TAINT_FROM_FLUX.get() || ThaumaturgeCommonConfig.PHYSICAL_FLUX_TAINT_OUTBREAKS.get())throw new AssertionError("Outbreaks still enabled");
  if(ThaumaturgeCommonConfig.WUSS_MODE.get() || !ThaumaturgeCommonConfig.GENERATE_TAINTED_LANDS.get())throw new AssertionError("Natural locations or normal magic changed");
  if(WorldPolicy.configureValues())throw new AssertionError("Reload should be idempotent");
  if(!spec.isCorrect(config))throw new AssertionError("Native schema rejected configured values");
  System.out.println("PASS: actual Thaumaturge config loaded in memory, outbreaks disabled, WussMode/natural biomes retained, repeat idempotent; no world started");
 }
}
