package dev.createfriends.adventure;

import net.antopfr.advancedweather.api.AdvancedWeatherAPI;
import net.antopfr.advancedweather.weather.WeatherTypes;
import net.antopfr.advancedweather.weather.WeatherManager;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Route only Occultism's three weather jobs through the authoritative AW API. */
public final class WeatherRitual extends SavedData {
    private long until;
    private String requested="CLEAR", previous="CLEAR";
    private boolean previousManual;
    private static WeatherRitual get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(WeatherRitual::new,WeatherRitual::load),"friends_adventure_weather");
    }
    private static WeatherRitual load(CompoundTag tag,HolderLookup.Provider lookup) {
        WeatherRitual data=new WeatherRitual();data.until=tag.getLong("until");
        data.requested=tag.getString("requested");data.previous=tag.getString("previous");data.previousManual=tag.getBoolean("previousManual");return data;
    }
    public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup) {
        tag.putLong("until",until);tag.putString("requested",requested);tag.putString("previous",previous);tag.putBoolean("previousManual",previousManual);return tag;
    }
    public static void apply(ServerLevel level,int clearTicks,int rainTicks,boolean rain,boolean thunder) {
        if(!level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD))return;
        WeatherRitual state=get(level);
        if(state.until==0) {
            state.previous=AdvancedWeatherAPI.getCurrentWeather(level).name();
            state.previousManual=WeatherManager.get(level).getMode(level).name().equals("MANUAL");
        }
        WeatherTypes target=thunder?WeatherTypes.THUNDERSTORM:rain?WeatherTypes.HEAVY_RAIN:WeatherTypes.CLEAR;
        if(AdvancedWeatherAPI.setWeather(level,target)) {
            state.requested=target.name();state.until=level.getGameTime()+Math.max(6000,rainTicks);state.setDirty();
        }
    }
    public static void tick(LevelTickEvent.Post event) {
        if(!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD) || level.getGameTime()%20!=0)return;
        WeatherRitual state=get(level);
        if(state.until==0 || level.getGameTime()<state.until)return;
        if(AdvancedWeatherAPI.getCurrentWeather(level).name().equals(state.requested)) {
            if(state.previousManual)AdvancedWeatherAPI.setWeather(level,WeatherTypes.valueOf(state.previous));
            else AdvancedWeatherAPI.startAutoWeather(level);
        }
        state.until=0;state.setDirty();
    }
}
