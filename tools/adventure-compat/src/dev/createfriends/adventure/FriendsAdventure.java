package dev.createfriends.adventure;

import net.neoforged.fml.common.Mod;

@Mod("friends_adventure")
public final class FriendsAdventure {
    public FriendsAdventure() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(WeatherRitual::tick);
        org.slf4j.LoggerFactory.getLogger("Create Friends Adventure").info("Elixirum 0.2.2 NeoForge bridge and ingredient progression loaded");
    }
}
