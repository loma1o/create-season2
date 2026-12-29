package friends.nature;

import java.util.Locale;

public final class DisplayRules {
 private DisplayRules(){}
 public static int nextCaveMode(int mode){return mode==0?1:0;}
 public static int waterAlpha(int depth){
  int percent=80+Math.clamp(depth/10-2,0,15);
  return (percent*255+50)/100;
 }
 public static boolean retiredPack(String namespace,String path){
  return namespace.equals("create_sa") && switch (path) {
   case "andesite_jetpack_chestplate", "copper_jetpack_chestplate",
        "brass_jetpack_chestplate", "netherite_jetpack_chestplate" -> true;
   default -> false;
  };
 }
 public record Search(String text,boolean album,boolean cards,boolean explicit){
  public boolean show(String namespace,String path){
   if(retiredPack(namespace,path))return false;
   boolean fromAlbum=namespace.equals("collectorsalbum");
   boolean card=fromAlbum && path.endsWith("_card");
   return album?fromAlbum:cards?card:explicit||!card;
  }
 }
 public static Search search(String query){
  String input=query.strip().toLowerCase(Locale.ROOT);
  int split=input.indexOf(' ');
  String first=split<0?input:input.substring(0,split);
  String rest=split<0?"":input.substring(split+1).strip();
  return switch(first){
   case "@collectorsalbum","@album" -> new Search(rest,true,false,true);
   case "карточки","карточка","карты","cards","@cards" -> new Search(rest,false,true,true);
   default -> new Search(query,false,false,input.contains("@collector")||input.contains("collectorsalbum:")||
      first.equals("карта")||first.equals("card")||input.endsWith(" card"));
  };
 }
}
