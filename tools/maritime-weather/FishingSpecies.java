package friends.maritime;
import java.util.*;
public final class FishingSpecies {
    public static final Map<String,String> NAMES;
    static {
        var names=new LinkedHashMap<String,String>();
        String[] ids={"cod","salmon","tropical","puffer","golden_bass","midnight_eel","storm_marlin","frostfin_char","ember_snapper","swamp_lurker","jungle_piranha","king_sturgeon","copper_trout","whiskered_catfish","lake_perch","mirror_carp","moonlit_koi","silver_herring","deep_grouper","sunfin_tuna","abyssal_angler","mudskip_gar","thunderfin","glacier_pike","coral_empress","emperor_arowana","void_skate","ancient_coelacanth","ua_pike","ua_perch","ua_lionfish"};
        String[] ru={"Треска","Лосось","Тропическая рыба","Иглобрюх","Золотой окунь","Полночный угорь","Штормовой марлин","Морозный голец","Огненный луциан","Болотный скрытень","Джунглевая пиранья","Королевский осётр","Медная форель","Усатый сом","Озёрный окунь","Зеркальный карп","Лунный кои","Серебристая сельдь","Глубинный групер","Солнечный тунец","Бездонный удильщик","Илистый панцирник","Громоплавник","Ледниковая щука","Коралловая императрица","Императорская арована","Скат пустоты","Древний целакант","Щука","Речной окунь","Крылатка"};
        for(int i=0;i<ids.length;i++)names.put(ids[i],ru[i]);NAMES=Collections.unmodifiableMap(names);
    }
    private FishingSpecies() {}
    public static String name(String id) {return NAMES.getOrDefault(id,id);}
}
