package friends.nature;
import net.minecraft.world.level.Level;
import dev.ashok.sablewaves.client.WaveOverlayRenderer;
public final class FloatWave {
 public static double offset(Level level,double x,double y,double z){
  if(level.dimension()!=Level.OVERWORLD||Math.abs(y-level.getSeaLevel())>=.65)return 0;
  var ocean=WaveOverlayRenderer.activeOcean();
  if(ocean==null||!ocean.config().wavesEnabled)return 0;
  double h=ocean.waveElevation(x,z);
  return Double.isFinite(h)?Math.clamp(h*friends.maritime.BiomeWaves.gain(level,x,z),-1.1,1.1):0;
 }
}
