package friends.maritime;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

public final class FishingRecords {
    private FishingRecords() {}
    public static boolean scoring(ResourceLocation id) {
        String path=id.getPath();
        return id.getNamespace().equals("reelrivals")
            &&(path.equals("catch/score")||path.startsWith("catch/score/"));
    }
    public static void before(ResourceLocation id,CommandSourceStack source) {
        if(!scoring(id)||!(source.getEntity() instanceof ServerPlayer player))return;
        var board=source.getServer().getScoreboard();
        var timer=board.getObjective("rr.t");
        if(timer==null)return;
        var caught=board.getPlayerScoreInfo(ScoreHolder.forNameOnly("#last"),timer);
        if(caught==null||caught.value()<=0)return;
        // rr.pb starts absent for a new player, making the upstream > comparison fail.
        var personal=board.getObjective("rr.pb");
        if(personal!=null)board.getOrCreatePlayerScore(player,personal);
        record(board,player,"cf.fish.season","Сезон: вес ×0,1 кг",caught.value());
        record(board,player,"cf.fish.alltime","За всё время: вес ×0,1 кг",caught.value());
    }
    private static void record(Scoreboard board,ScoreHolder player,String name,String title,int weight) {
        Objective objective=board.getObjective(name);
        if(objective==null)objective=board.addObjective(name,ObjectiveCriteria.DUMMY,
            Component.literal(title),ObjectiveCriteria.RenderType.INTEGER,false,null);
        var score=board.getOrCreatePlayerScore(player,objective);
        if(weight>score.get())score.set(weight);
    }
}
