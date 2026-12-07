package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.lang.reflect.InvocationTargetException;

/** Local launcher: optional native population is ready before the existing frontend opens its sockets. */
public final class Native950LocalServer {
    public static void main(String[] args) throws Throwable {
        Native950LiveExchangePrices.start();
        if(Boolean.getBoolean(Native950LumbridgeBots.STARTUP_PROPERTY)||Boolean.getBoolean(Native950CityBots.STARTUP_PROPERTY)
                ||Boolean.getBoolean(Native950LiveBots.STARTUP_PROPERTY)) {
            String path=System.getenv("OPENNXT_CACHE_PATH");
            if(path==null||path.trim().isEmpty())throw new IllegalStateException("OPENNXT_CACHE_PATH is required");
            if(!Cache.isFlatReadOnly()) {
                if(Cache.STORE!=null)throw new IllegalStateException("Cannot replace a legacy cache");
                Cache.initFlatReadOnly(Paths.get(path));
            }
            Native950World world=Native950World.getInstance();
            world.execute(()->{
                if(Boolean.getBoolean(Native950LumbridgeBots.STARTUP_PROPERTY)&&world.lumbridgeBots().start()!=20)throw new IllegalStateException("Lumbridge population did not start");
                if(Boolean.getBoolean(Native950CityBots.STARTUP_PROPERTY)&&world.cityBots().start()!=Native950CityBots.ROLES.length)throw new IllegalStateException("City population did not start");
                if(Boolean.getBoolean(Native950LiveBots.STARTUP_PROPERTY)&&world.liveBots().start()<1)throw new IllegalStateException("Living-world population did not start");
                return null;
            }).get(300,TimeUnit.SECONDS);
        }
        // World 2 is the Leagues process (-Dvalthyron952.leagues=equilibrium). Native launch does not
        // pass ServerLauncher args[4], so stamp WORLD_ID here for Discord / news / login world id.
        if ("equilibrium".equals(System.getProperty("valthyron952.leagues"))) {
            com.rs.Settings.WORLD_ID = 2;
            // Only the leagues world announces, and it checks its own address.
            Native950Discord.watchUntilOnline("31.214.141.202", 43650);
        } else if (com.rs.Settings.WORLD_ID < 1) {
            com.rs.Settings.WORLD_ID = 1;
        }
        try { Class.forName("com.opennxt.MainKt").getMethod("main",String[].class).invoke(null,(Object)args); }
        catch(InvocationTargetException failure){throw failure.getCause();}
    }
    private Native950LocalServer() { }
}
