package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Combined paired-cache gate for all user-authorized families; Soul Wars is deferred. */
public final class Native950BossRosterAcceptance {
    static final String[] REQUIRED={"general-graardor","commander-zilyana","kree-arra","kril-tsutsaroth","nex","nex-angel-of-death","vindicta-gorvek","helwyr","twin-furies","gregorovic","telos","vorago","araxxor","the-magister","legiones","solak","king-black-dragon","kalphite-queen","exiled-kalphite-queen","kalphite-king","corporeal-beast","giant-mole","chaos-elemental","dagannoth-kings","bork","queen-black-dragon","barrows-brothers","rise-of-the-six","tztok-jad","har-aken","demon-flash-mob","temple-of-aminishi","dragonkin-laboratory","the-shadow-reef","dungeoneering-floor-bosses","dominion-tower","nomad","barrelchest","culinaromancer","dream-mentor-bosses","pest-queen"};
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
        world.execute(()->{
            Native950BossHooks.preload();
            for(String key:REQUIRED)if(Native950BossRegistry.module(key)==null)throw new AssertionError("Missing active family: "+key+" "+Native950BossRegistry.failures());
            Native950BossRegistry.verifyModules();
            Native950BossPets.verify();
            if(!Native950BossHooks.failures().isEmpty())throw new AssertionError("Isolated hooks: "+Native950BossHooks.failures());
            return null;
        }).get(300,TimeUnit.SECONDS);
        System.out.println("PASS Native950BossRosterAcceptance: all41 active families loaded, complete registry data/cache/hook audit and global pet bindings; Soul Wars deferred");
        System.exit(0);
    }catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
