package friends.nature;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid="friends_nature_compat")
public final class HealthReport {
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("friends_health").executes(c->{
            var p=c.getSource().getPlayerOrException();
            var hp=p.getAttribute(Attributes.MAX_HEALTH);
            if(hp==null)return 0;
            p.sendSystemMessage(Component.literal("Здоровье в HP · база "+hp.getBaseValue()+" · максимум "+hp.getValue()
                +" · поглощение "+p.getAbsorptionAmount()+" · 2 HP = 1 сердце"));
            for(var m:hp.getModifiers()){
                String value=switch(m.operation()){
                    case ADD_VALUE -> m.amount()+" HP";
                    case ADD_MULTIPLIED_BASE -> m.amount()*100+"% базы";
                    case ADD_MULTIPLIED_TOTAL -> m.amount()*100+"% итога";
                };
                p.sendSystemMessage(Component.literal(m.id()+"  "+(m.amount()>0?"+":"")+value));
            }
            if(hp.getModifiers().isEmpty())p.sendSystemMessage(Component.literal("Модификаторов максимума нет"));
            return 1;
        }));
    }
}
