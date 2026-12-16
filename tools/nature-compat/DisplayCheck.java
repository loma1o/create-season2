import friends.nature.DisplayRules;
import friends.nature.RadarRules;
import java.util.zip.ZipFile;
public class DisplayCheck {
 static void check(boolean ok){if(!ok)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  String mod="collectorsalbum";
  int count=0;
  try(ZipFile jar=new ZipFile(args[0])){
   for(String path:jar.stream().map(e->e.getName()).filter(s->s.startsWith("assets/collectorsalbum/models/item/")&&s.endsWith("_card.json")).toList()){
    String key=path.substring(path.lastIndexOf('/')+1,path.length()-5);
    for(String q:new String[]{"","нагрудник","chestplate","@minecraft"})check(!DisplayRules.search(q).show(mod,key));
    for(String q:new String[]{"карточки","карточка нагрудник","@cards","@collectorsalbum","карта","@album"})check(DisplayRules.search(q).show(mod,key));
    count++;
   }
  }
  check(count==900);
  check(DisplayRules.search("КАРТОЧКИ нагрудник").text().equals("нагрудник"));
  check(!DisplayRules.search("карточки").show(mod,"common_card_pack"));
  check(DisplayRules.search("").show(mod,"common_card_pack"));
  check(DisplayRules.search("").show(mod,"album"));
  check(DisplayRules.search("").show("other","rare_card"));
  check(!DisplayRules.search("@album").show("other","rare_card"));
  for(int d=-64;d<=1024;d++){
   int alpha=DisplayRules.waterAlpha(d);
   int[] expected={204,207,209,212,214,217,219,222,224,227,230,232,235,237,240,242};
   check(alpha==expected[d<30?0:d>=170?15:(d-20)/10]);
  }
  for(int initial=0;initial<=2;initial++){
   int mode=initial;
   for(int click=1;click<=10;click++){
    mode=DisplayRules.nextCaveMode(mode);
    check(mode==((initial==0?0:1)+click)%2);
   }
  }
  for(int d=0;d<=100;d++){
   int r=RadarRules.radius(new int[]{17,d,0,d,d});
   check(r==(d<=4?48:d<=8?36:d<=12?24:d<=16?12:0));
   check(RadarRules.within(r,r*r)==(r>0));
   check(!RadarRules.within(r,r*r+0.001));
  }
  check(RadarRules.radius(new int[]{-1,-1,17,17,0})==0);
  check(RadarRules.radius(new int[]{17,17,0,1,1})==48);
  System.out.println("PASS radar thresholds,  "+count+" models, search, cave toggle and water depth -64..1024");
 }
}
