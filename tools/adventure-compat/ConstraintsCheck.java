import com.google.gson.*;
import java.nio.file.*;
import net.neoforged.fml.loading.*;
import org.apache.maven.artifact.versioning.*;

/** Use pinned FML version semantics, without booting loader or game. */
public final class ConstraintsCheck {
 public static void main(String[] args)throws Exception {
  var f=FMLLoader.class.getDeclaredField("versionInfo");f.setAccessible(true);
  f.set(null,new VersionInfo("21.1.256","4.0.45","1.21.1","20240808.144430"));
  var root=JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();
  var mods=root.getAsJsonObject("mods");int checks=0;
  for(var element:root.getAsJsonArray("dependencies")) {
   var d=element.getAsJsonObject();String id=d.get("modId").getAsString();
   if(!mods.has(id))throw new AssertionError("Missing required mod "+id+" from "+d.get("owner"));
   String spec=d.has("versionRange")?d.get("versionRange").getAsString():"*";
   if(spec.equals("*")) {checks++;continue;}
   var range=VersionRange.createFromVersionSpec(spec);
   var actual=new DefaultArtifactVersion(mods.get(id).getAsString());
   boolean valid=VersionSupportMatrix.testVersionSupportMatrix(range,id,"mod",(key,r)->r.containsVersion(actual));
   if(!valid)throw new AssertionError(d+" does not accept "+actual);
   checks++;
  }
  System.out.println("PASS: "+checks+" new required dependency edges accepted by Maven/FML native semantics; no loader boot");
 }
}
