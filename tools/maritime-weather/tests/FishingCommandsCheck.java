import friends.maritime.*;
import com.mojang.brigadier.*;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;

public class FishingCommandsCheck {
    static int checks;
    static void check(boolean value,String what){checks++;if(!value)throw new AssertionError(what);}
    public static void main(String[] args)throws Exception {
        var dispatcher=new CommandDispatcher<CommandSourceStack>();
        FishingService.register(new RegisterCommandsEvent(dispatcher,Commands.CommandSelection.ALL,null));
        var source=new CommandSourceStack(CommandSource.NULL,Vec3.ZERO,Vec2.ZERO,null,2,"test",Component.empty(),null,null);
        int adapted=0;
        try(var z=new ZipFile(args[0])) {
            for(var entry:Collections.list(z.entries())) {
                String name=entry.getName();if(!name.startsWith("data/reelrivals/function/")||!name.endsWith(".mcfunction"))continue;
                var id=ResourceLocation.parse("reelrivals:"+name.substring("data/reelrivals/function/".length(),name.length()-11));
                var original=new String(z.getInputStream(entry).readAllBytes(),StandardCharsets.UTF_8).lines().toList();
                var patched=FishingBalance.rewrite(id,original);
                if(!patched.equals(original))adapted++;
                for(String command:patched) {
                    if(!command.startsWith("friends_fishing ")&&!command.startsWith("$friends_fishing "))continue;
                    command=command.replace("$(min)","10").replace("$(max)","80").replace("$(species)","ua_pike").replace("$(disp)","King's Sturgeon");
                    if(command.startsWith("$"))command=command.substring(1);
                    var parsed=dispatcher.parse(command,source);
                    check(parsed.getExceptions().isEmpty()&&!parsed.getReader().canRead(),"actual Brigadier command shape: "+command);
                }
            }
        }
        check(adapted==16,"exact scope:16 adapted native functions, got "+adapted);
        for(String command:List.of("friends_fishing holders","friends_fishing holders season","friends_fishing holders alltime","friends_fishing records season ua_pike","friends_fishing records alltime king_sturgeon","friends_fishing sell","friends_fishing sellall","friends_fishing stats","friends_fishing legacy")) {
            var parsed=dispatcher.parse(command,source.withPermission(0));check(parsed.getExceptions().isEmpty()&&!parsed.getReader().canRead(),"ordinary player command "+command);
        }
        check(dispatcher.parse("friends_fishing next_season",source.withPermission(0)).getReader().canRead(),"ordinary player cannot reset season");
        check(dispatcher.parse("friends_fishing catch cod",source.withPermission(0)).getReader().canRead(),"ordinary player cannot forge a catch");
        System.out.println("PASS "+checks+" actual authored-command argument/permission checks against all native source adaptations; no world launched");
    }
}
