import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipFile;

public final class DimensionWindSoundsCheck {
    private static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    public static void main(String[] args) throws Exception {
        Map<String,Double> levels=Map.of("wind_light",0.045,"wind_heavy",0.04,"blizzard",0.06,
            "bizarre_wind",0.05,"hellfire",0.07,"enderstorm",0.06);
        JsonObject selected=JsonParser.parseString(Files.readString(Path.of(args[0]))).getAsJsonObject();
        try(var jar=new ZipFile(args[1]);var reader=new InputStreamReader(jar.getInputStream(jar.getEntry("assets/advancedweather/sounds.json")),StandardCharsets.UTF_8)) {
            JsonObject nativeSounds=JsonParser.parseReader(reader).getAsJsonObject();
            check(selected.keySet().equals(levels.keySet()),"only intended continuous wind/weather beds overridden");
            for(var entry:levels.entrySet()) {
                String name=entry.getKey();JsonObject adjusted=selected.getAsJsonObject(name),original=nativeSounds.getAsJsonObject(name);
                JsonObject sample=adjusted.getAsJsonArray("sounds").get(0).getAsJsonObject(),nativeSample=original.getAsJsonArray("sounds").get(0).getAsJsonObject();
                check(adjusted.get("replace").getAsBoolean()&&adjusted.get("subtitle").equals(original.get("subtitle")),name+" replacement/subtitle");
                check(sample.get("name").equals(nativeSample.get("name"))&&sample.get("stream").getAsBoolean(),name+" native streamed recording");
                check(sample.get("volume").getAsDouble()==entry.getValue()&&sample.get("volume").getAsDouble()<nativeSample.get("volume").getAsDouble(),name+" volume");
                check(jar.getEntry("assets/advancedweather/sounds/"+name+".ogg")!=null,name+" recording exists");
            }
        }
        System.out.println("PASS: six pinned continuous sound levels; original thunder and Geiger retained");
    }
}
