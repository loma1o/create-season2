import friends.nature.DisplayRules;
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
   check(alpha==(d<30?230:d<40?232:d<50?235:d<60?237:d<70?240:242));
  }
  System.out.println("PASS "+count+" models, search and water depth -64..1024");
 }
}
