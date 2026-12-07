package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.Equipment;
import com.rs.game.item.Item;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real encrypted entrances, permanent ropes, native form transition and once-only completed-kill credit. */
public final class Native950BKalphiteQueenAcceptance {
    static int checks;
    static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args){try{
        System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.1));Native950World world=Native950World.getInstance();world.manualTicksForTest(true);
        Native950SaveStore store=new Native950SaveStore(Files.createTempDirectory("950-queens-acceptance-"));
        world.execute(()->{run(world,store);return null;}).get(900,TimeUnit.SECONDS);
        System.out.println("PASS Native950BKalphiteQueenAcceptance: "+checks+" checks; encrypted ropes and public/private entrances, real phase transition and immunity matrix, final kill credit, independent Exiled identity, mapped exits and 950 decoded packets.");System.exit(0);
    }catch(Throwable t){t.printStackTrace();System.exit(1);}}
    static void run(Native950World world,Native950SaveStore store)throws Exception{
        Native950BossHooks.preload();Native950BossLairState.verify();
        Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);
        Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(world,"queen-a",1,new int[]{31,37,41,43},new WorldTile(3228,3106,0),content,store,bank);
        world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        try{
            a.give(954,2);tick(2);WorldObject surface=Native950BossSeamAcceptance.objectAt(82049,new WorldTile(3228,3107,0));check(surface!=null,"surface multiloc exists");
            a.object(surface,1,82050);tick(3);check(Native950BossLairState.value(a.player,16280)==1,"encrypted Attach rope persists first rope");
            a.object(surface,1,82051);tick(4);check(a.player.matches(new WorldTile(3420,9510,0)),"encrypted surface child enters hive");
            a.move(new WorldTile(3446,9496,0));WorldObject door=Native950BossSeamAcceptance.objectAt(48803,new WorldTile(3445,9497,0));check(door!=null,"queen multiloc exists");
            a.itemOnObject(954,door);tick(3);check(Native950BossLairState.value(a.player,16281)==1,"encrypted second rope stores progress");check(!a.player.getInventory().containsItem(954,1),"exactly two ropes consumed");
            for(boolean exiled:new boolean[]{false,true}){
                Native950BKalphiteQueenBase m=(Native950BKalphiteQueenBase)Native950BossRegistry.module(exiled?"exiled-kalphite-queen":"kalphite-queen");check(m!=null,"module loaded");m.verifyCacheBindings();
                a.move(m.outside);WorldObject entry=exiled?Native950BossSeamAcceptance.objectAt(82017,new WorldTile(2993,1612,0)):door;check(entry!=null,"entrance exists");
                a.object(entry,2,exiled?82017:23610);healed(a.player,exiled?20:5);check(m.arena.contains(a.player),"encrypted public entry "+m.key());
                NPC queen=find(world,m,null);check(queen!=null,"public queen spawned");check(queen.getHitpoints()==(exiled?5000:4000),"current wiki form LP");
                Native950BossBattle battle=Native950BossBattle.of(queen);check(battle.npcs().size()==m.guards.length+1,"correct bodyguards");
                prepare(a.player);a.move(new WorldTile(m.home.getX()-1,m.home.getY()+1,0));tick(2);a.npc(queen,2);tick(2);check(world.nativeCombat().engagedTarget(a.player)==queen,"encrypted Attack engages queen");check(Native950BossHud.shownStruct(a.player)==(exiled?4916:4915),"correct current-cache Queen HUD reaches player");check(Native950BossHud.sentVarbit(a.player,53294)==(exiled?50000:40000),"Queen HUD reports current form LP maximum");
                for(int style=0;style<4;style++){int actual=world.nativeCombat().abilityHit(a.player,queen,10,false,look(style),style);check(style==1||style==2?actual==0:actual>0,"ground immunity style "+style);}
                int before=Native950BossKillCount.kills(a.player,"kalphite-queen");queen.setHitpoints(1);int lethal=world.nativeCombat().abilityHit(a.player,queen,100000,false,Hit.HitLook.MELEE_DAMAGE,0);
                check(!queen.isDead()&&world.nativeCombat().fight(queen).untargetable(),"ground lethal begins moult, not death: actual="+lethal+" hp="+queen.getHitpoints()+" dead="+queen.isDead()+" state="+world.nativeCombat().fight(queen).state()+" hooks="+Native950BossHooks.failures());check(Native950BossKillCount.kills(a.player,"kalphite-queen")==before,"no first-form KC");
                healed(a.player,10);check(queen.getId()==m.second&&queen.getHitpoints()==(exiled?5000:4000),"new form gets fresh full LP: id="+queen.getId()+" hp="+queen.getHitpoints()+" targetable="+!world.nativeCombat().fight(queen).untargetable()+" hooks="+Native950BossHooks.failures());check(!world.nativeCombat().fight(queen).untargetable(),"transition finishes");check(Native950BossHud.sentVarp(a.player,10949)==1,"Queen HUD enters airborne phase");
                for(int style=0;style<4;style++){int actual=world.nativeCombat().abilityHit(a.player,queen,10,false,look(style),style);check(style==0?actual==0:actual>0,"flying immunity style "+style);}
                queen.setHitpoints(1);world.nativeCombat().abilityHit(a.player,queen,100000,false,Hit.HitLook.MAGIC_DAMAGE,2);check(queen.isDead(),"second form completes kill");check(Native950BossHud.struct(battle)==-1,"Queen death closes boss HUD");check(Native950BossKillCount.kills(a.player,"kalphite-queen")==before+1,"one shared KQ counter for completed kill");
                if(!exiled){for(NPC n:battle.npcs())if(n!=queen)check(n.isDead(),"regular guardians die with queen");}
                else {for(NPC n:battle.npcs())if(n!=queen)check(!n.isDead(),"exiled bodyguards persist");}
                healed(a.player,135);check(queen.getId()==m.first&&!queen.isDead(),"respawns in ground form");check(Native950BossHud.struct(battle)==(exiled?4916:4915),"Queen respawn restores correct HUD");
                a.move(m.outside);a.object(entry,3,exiled?82017:23610);healed(a.player,exiled?20:5);if(!exiled)Native950BossInstanceWindowAcceptance.startSolo(a);else Native950BossInstanceWindowAcceptance.startOpen(a);tick(3);Native950BossInstances.Session session=Native950BossInstances.of(a.player);check(session!=null&&m.key().equals(session.key()),"encrypted private entry");
                check(find(world,m,session)!=null,"private queen");WorldTile mapped=session.instance().tileOf(m.exit);WorldObject exit=Native950BossSeamAcceptance.objectAt(exiled?82018:3832,mapped);check(exit!=null,"mapped exit");
                a.move(session.instance().tileOf(m.arrival));a.object(exit,exiled?5:1,exiled?82018:3832);tick(4);check(Native950BossInstances.of(a.player)==null&&a.player.matches(m.outside),"encrypted private exit");
            }
            a.healthy("after both Queens");check(Native950BossHooks.failures().isEmpty(),"no isolated boss hook failures "+Native950BossHooks.failures());
        }finally{world.releaseForTest(a.session);a.released=true;}
    }
    static Hit.HitLook look(int style){return style==0?Hit.HitLook.MELEE_DAMAGE:style==1?Hit.HitLook.RANGE_DAMAGE:Hit.HitLook.MAGIC_DAMAGE;}
    static void tick(int n){Native950BossSeamAcceptance.tick(n);}
    static void healed(Player p,int n){for(int i=0;i<n;i++){p.setHitpoints(p.getMaxHitpoints());tick(1);}}
    static void prepare(Player p){for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.HITPOINTS,Skills.DEFENCE,Skills.RANGE,Skills.MAGIC,Skills.PRAYER})Native950KingBlackDragonAcceptance.level(p,skill,99);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277,1));p.getAppearence().generateAppearenceData();p.getCombatDefinitions().setAutoRetaliate(false);p.setHitpoints(p.getMaxHitpoints());}
    static NPC find(Native950World world,Native950BKalphiteQueenBase m,Native950BossInstances.Session session){for(NPC n:world.nativeNpcs())if(n.getId()==m.first||n.getId()==m.second){Native950BossBattle b=Native950BossBattle.of(n);if(b!=null&&b.session()==session)return n;}return null;}
}
