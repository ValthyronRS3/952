package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual scheduled charges and force arrivals against the cache950 arena's four external walls. */
public final class Native950AchievementKalphiteWallsAcceptance {
    static int checks;static Native950World world;
    static final int[][] POS={{2973,1763,2974,1772,2974,1774},{2980,1757,2988,1759,2990,1759},{2970,1753,2973,1747,2973,1746},{2965,1757,2961,1758,2960,1758}};
    static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static void tick(int n){Native950AchievementKalphiteKingAcceptance.ticks(n);}
    static void halt(Native950BKalphiteKingEncounter e){Native950AchievementKalphiteKingAcceptance.halt(e);}
    static boolean complete(Player p){Native950Achievements.refresh(p);return Native950Achievements.complete(p,1323);}
    static Native950ForceMovement.Plan pending(Native950BKalphiteKingEncounter e,Player p)throws Exception{
        java.lang.reflect.Field f=Native950AchievementKalphiteWalls.class.getDeclaredField("members");f.setAccessible(true);Object member=((Map<?,?>)f.get(e.walls)).get(p.getUsername().toLowerCase(Locale.ROOT));if(member==null)return null;
        java.lang.reflect.Field pending=member.getClass().getDeclaredField("pending");pending.setAccessible(true);return (Native950ForceMovement.Plan)pending.get(member);
    }
    static void charge(Native950BKalphiteKingEncounter e,Native950BossSeamAcceptance.Client c,int side,int mode)throws Exception{
        int[] pos=POS[side];e.changeForm(0);halt(e);e.fight.teleport(e.fight.battle().tile(new WorldTile(pos[0],pos[1],0)));
        c.move(e.fight.battle().tile(new WorldTile(pos[2],pos[3],0)));tick(2);halt(e);e.charge(c.player);tick(5);halt(e);
        Native950ForceMovement.Plan plan=pending(e,c.player);check(plan!=null,"Actual charge queued a wall arrival "+side);
        if(mode==1){Native950AchievementEvents.forceArrived(c.player,plan);check(!complete(c.player),"Premature force callback cannot complete wall achievement");}
        if(mode==2)c.player.setNextWorldTile(new WorldTile(c.player));
        if(mode==3)c.player.setNextForceMovement(new ForceMovement(plan.finalTile(),2,ForceMovement.NORTH));
        if(mode==4){Native950AchievementKalphiteKingAcceptance.kill(c,e);check(!complete(c.player),"Killing before final wall arrival cannot award");return;}
        tick(3);halt(e);
        if(mode<2)check(c.player.matches(e.fight.battle().tile(new WorldTile(pos[4],pos[5],0))),"Scheduled charge actually reaches cache wall "+side);
    }
    static void scenario(int mode)throws Exception{
        String name="wallach"+mode;Native950BossSeamAcceptance.Client c=Native950AchievementKalphiteKingAcceptance.login(name,1),guest=null;
        Native950BKalphiteKingEncounter e=null;
        try{
            e=Native950AchievementKalphiteKingAcceptance.enter(c);Native950AchievementKalphiteKingAcceptance.start(c,e);
            boolean want=mode==0||mode==8;
            if(mode==8){guest=Native950AchievementKalphiteKingAcceptance.login(name+"g",2);Native950AchievementKalphiteKingAcceptance.joined(guest,c,e);}
            int sides=mode==1?3:4;
            for(int i=0;i<sides;i++)charge(e,c,mode==2?0:i,mode==3&&i==3?2:mode==4&&i==3?3:mode==5&&i==3?4:mode==0&&i==0?1:0);
            if(mode==6){Native950BossInstances.leave(c.player);tick(2);check(Native950BossInstances.rejoin(c.player,Native950BKalphiteKing.KEY),"Same character re-enters live encounter");Native950AchievementKalphiteKingAcceptance.contact(c,e);}
            if(mode==7)e.fight.battle().setPractice(true);
            if(mode==9){e.reset(e.fight);tick(5);Native950AchievementKalphiteKingAcceptance.start(c,e);}
            if(mode==8){check(!complete(guest.player),"Uncharged contributor has no premature award");}
            if(!e.fight.npc().isDead()){Native950AchievementKalphiteKingAcceptance.contact(c,e);Native950AchievementKalphiteKingAcceptance.kill(c,e);}
            check(complete(c.player)==want,"Four real wall receipts required at final death mode="+mode);
            if(guest!=null){check(!complete(guest.player),"Teammate cannot inherit another player's wall receipts");Native950AchievementKalphiteKingAcceptance.close(guest);guest=null;}
            byte[] journal=Native950FeatureState.stored(c.player).get(301);Native950BossRewards.death(e.fight.npc(),c.player);check(Arrays.equals(journal,Native950FeatureState.stored(c.player).get(301)),"Duplicate kill cannot change wall journal");
            Native950BossInstances.leave(c.player);Native950AchievementKalphiteKingAcceptance.close(c);c=Native950AchievementKalphiteKingAcceptance.login(name,1);check(complete(c.player)==want,"Full character relog preserves wall completion "+mode);
        }finally{if(guest!=null)Native950AchievementKalphiteKingAcceptance.close(guest);Native950AchievementKalphiteKingAcceptance.close(c);if(e!=null&&!e.fight.battle().closed())e.fight.battle().close();}
    }
    static void exclusions()throws Exception{
        Native950BossSeamAcceptance.Client c=Native950AchievementKalphiteKingAcceptance.login("wallreject",1);Native950BKalphiteKingEncounter e=Native950AchievementKalphiteKingAcceptance.enter(c);Native950AchievementKalphiteKingAcceptance.start(c,e);
        try{
            for(int side=0;side<3;side++)charge(e,c,side,0);
            // A real sub-three-tile charge becomes Wall Impale and does not supply the missing western wall.
            e.fight.teleport(e.fight.battle().tile(new WorldTile(2961,1757,0)));c.move(e.fight.battle().tile(new WorldTile(2960,1758,0)));tick(2);halt(e);e.charge(c.player);tick(8);halt(e);
            check(pending(e,c.player)==null,"Wall Impale never queues a charge arrival");
            // A genuine long westward charge can end short of the wall and still must not supply the side.
            e.fight.teleport(e.fight.battle().tile(new WorldTile(2973,1757,0)));c.move(e.fight.battle().tile(new WorldTile(2972,1758,0)));tick(2);halt(e);e.charge(c.player);tick(8);halt(e);
            check(c.player.getX()>e.fight.battle().tile(new WorldTile(2960,1758,0)).getX(),"Actual centre charge ends on open arena floor");
            Native950AchievementKalphiteKingAcceptance.contact(c,e);Native950AchievementKalphiteKingAcceptance.kill(c,e);check(!complete(c.player),"Impale and open-floor charge cannot replace missing wall");
        }finally{Native950AchievementKalphiteKingAcceptance.close(c);if(!e.fight.battle().closed())e.fight.battle().close();}
    }
    static void run()throws Exception{
        Native950BossHooks.preload();Native950AchievementKalphiteKingAcceptance.world=world;Native950AchievementKalphiteKingAcceptance.module=(Native950BKalphiteKing)Native950BossRegistry.module("kalphite-king");
        Native950AchievementKalphiteKingAcceptance.content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());Native950AchievementKalphiteKingAcceptance.saves=new Native950SaveStore(Files.createTempDirectory("950-wall-"));
        Native950AchievementKalphiteKingAcceptance.bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(Native950AchievementKalphiteKingAcceptance.bank,null,0);world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        for(int i=0;i<10;i++)scenario(i);exclusions();check(Native950BossHooks.failures().isEmpty(),"No callback failures "+Native950BossHooks.failures());
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementKalphiteWallsAcceptance: "+checks+" own checks + "+Native950AchievementKalphiteKingAcceptance.checks+" route checks");System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
