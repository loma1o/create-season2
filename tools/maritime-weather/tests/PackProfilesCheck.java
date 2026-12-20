package friends.maritime;

import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.ZipFile;

public final class PackProfilesCheck {
    public static void main(String[] args) throws Exception {
        if(args.length!=4)throw new IllegalArgumentException("Expected Complementary, MakeUp, Photon, Solas");
        int i=0;
        for(String file:args)try(var zip=new ZipFile(file)){
            String source=new String(zip.getInputStream(zip.getEntry("shaders/shaders.properties")).readAllBytes(),StandardCharsets.ISO_8859_1);
            String edited=PackProfiles.select(source);
            if(!PackProfiles.select(source+" ").equals(source+" "))throw new AssertionError("Unpinned archive");
            Properties props=new Properties();
            props.load(new StringReader(edited));
            Set<String> names=new TreeSet<>();
            for(String key:props.stringPropertyNames())if(key.startsWith("profile.")){
                names.add(key.substring(8));
                Set<String> seen=new HashSet<>();
                String data=props.getProperty(key);
                for(String option:data.split("\\s+")){
                    if(option.startsWith("profile.")&&!props.containsKey(option))throw new AssertionError(option);
                    String name=option.replaceFirst("^!","").split("[=:]")[0];
                    if(!seen.add(name))throw new AssertionError(name);
                }
                if(!data.contains("CLOUD")||!data.contains("WATER"))throw new AssertionError(data);
            }
            Set<String> expected=switch(i++){
                case 1->Set.of("shadowless_medium","low","high");
                case 2->Set.of("low","medium","high");
                default->Set.of("LOW","MEDIUM","HIGH");
            };
            if(!names.equals(expected))throw new AssertionError(file+names);
            System.out.println(file+" "+names);
        }
    }
}
