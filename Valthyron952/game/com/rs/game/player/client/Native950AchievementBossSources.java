package com.rs.game.player.client;

import com.rs.game.player.Player;
import static com.rs.game.player.client.Native950AchievementDefinitions.*;

/** Cache mode counters backed by actual encounter records, including old saved kills. */
final class Native950AchievementBossSources {
    private static final String[] HARD_KEYS={"giant-mole","vorago","general-graardor","kree-arra","kril-tsutsaroth",
        "commander-zilyana","gregorovic","helwyr","twin-furies","vindicta-gorvek","kerapac","zemouregal-vorkath",
        "kezalam","nakatra","amascut","arch-glacor"};
    private static final int[] HARD_TASKS={1294,1425,1626,1641,1656,1671,1691,1705,1720,1735,2992,3419,3479,3492,4051,3034};
    private static final String[] DUNGEONS={"temple-of-aminishi","dragonkin-laboratory","the-shadow-reef"};
    private static final int[][] SOLO_TASKS={{1455,1471,1488},{1514,1529,1544},{1573,1590,1607}};
    static void publish(Player p){
        Native950AchievementVorago.publish(p);Native950AchievementArchGlacor.publish(p);
        for(int i=0;i<HARD_KEYS.length;i++)counter(p,HARD_TASKS[i],Native950BossKillCount.hardModeKills(p,HARD_KEYS[i]));
        for(int dungeon=0;dungeon<DUNGEONS.length;dungeon++)for(int boss=0;boss<3;boss++)
            counter(p,SOLO_TASKS[dungeon][boss],Native950EliteDungeonRecords.count(p,DUNGEONS[dungeon],boss,true));
        Native950AchievementSources.bit(p,48687,Native950BRaksha.modeKills(p,false));
        Native950AchievementSources.bit(p,48688,Native950BRaksha.modeKills(p,true));
        Native950AchievementSources.bit(p,51440,Native950BZamorakRewards.get(p,Native950BZamorakRewards.KILLS_SOLO));
        Native950AchievementSources.bit(p,51441,Native950BZamorakRewards.get(p,Native950BZamorakRewards.KILLS_GROUP));
        Native950AchievementSources.bit(p,32627,Native950BossEnrage.best(p,"telos"));
        int araxxor=Native950BossEnrage.best(p,"araxxor"),telos=Native950BossEnrage.best(p,"telos");
        for(int i=0;i<3;i++)threshold(p,1249+i,araxxor,(i+1)*100);
        threshold(p,1416,telos,2000);threshold(p,1417,telos,4000);threshold(p,3162,telos,1000);
        int solo=Native950BZamorakRewards.get(p,Native950BZamorakRewards.BEST_SOLO),group=Native950BZamorakRewards.get(p,Native950BZamorakRewards.BEST_GROUP);
        Native950AchievementSources.bit(p,51446,solo);
        threshold(p,3143,solo,500);threshold(p,3144,solo,2000);threshold(p,3145,solo,4000);
        threshold(p,3688,group,500);threshold(p,3160,group,1000);threshold(p,3141,group,2000);threshold(p,3142,group,4000);
        threshold(p,3161,Math.max(solo,group),1000);
    }
    private static void threshold(Player p,int task,int value,int required){
        if(value>=required)Native950AchievementSources.publishAtLeast(p,get(task).completion.get(0),1);
    }
    private static void counter(Player p,int task,int count){
        Definition d=get(task);Condition c=d.completion.get(0);
        if(c.kind!=Kind.VARBIT||c.ids.length!=1||c.target!=5)throw new IllegalStateException("Changed boss counter "+task);
        Native950AchievementSources.bit(p,c.ids[0],count);
    }
    private Native950AchievementBossSources(){}
}
