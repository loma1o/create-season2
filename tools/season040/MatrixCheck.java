import net.neoforged.fml.loading.*;
import org.apache.maven.artifact.versioning.*;
public class MatrixCheck {
 public static void main(String[] args)throws Exception {
  var field=FMLLoader.class.getDeclaredField("versionInfo");field.setAccessible(true);
  field.set(null,new VersionInfo("21.1.256","4.0.45","1.21.1","20240808.144430"));
  var declared=VersionRange.createFromVersionSpec("[1.21,1.21.1)");
  if(declared.containsVersion(new DefaultArtifactVersion("1.21.1")))throw new AssertionError("Expected ordinary Maven rejection");
  if(!VersionSupportMatrix.testVersionSupportMatrix(declared,"minecraft","mod",(id,range)->range.containsVersion(new DefaultArtifactVersion("1.21.1"))))throw new AssertionError("Expected native 1.21 fallback");
  for(String range:new String[]{"[1.20,1.21)","[1.21.2,1.22)"})
   if(VersionSupportMatrix.testVersionSupportMatrix(VersionRange.createFromVersionSpec(range),"minecraft","mod",(id,r)->r.containsVersion(new DefaultArtifactVersion("1.21.1"))))throw new AssertionError(range);
  System.out.println("PASS: actual FML4.0.45 accepts Ars Additions range on MC1.21.1 via native1.21 fallback; two unrelated ranges remain rejected; no loader boot or game launched");
 }
}
