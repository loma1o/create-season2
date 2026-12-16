package friends.nature;

import java.util.Locale;

public final class DisplayRules {
 private DisplayRules(){}
 public static int waterAlpha(int depth){
  int percent=90+Math.min(5,Math.max(0,depth-20)/10);
  return (percent*255+50)/100;
 }
 public record Search(String text,boolean album,boolean cards,boolean explicit){
  public boolean show(String namespace,String path){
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
