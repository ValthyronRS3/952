package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** All five power bars fill through native streams, tendrils, golems, fonts and scheduled autos. */
public final class Native950AchievementTelosAnimaAcceptance {
    static int checks;static Native950World world;static Native950Content content;static Native950SaveStore saves;static NPC banker;
    static Native950BossSeamAcceptance.Client a;static Native950BTelos module;static Native950BTelosEncounter e;static boolean halt=true;
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
    static Player p(){return a.player;}
    static void tick(int n){for(int i=0;i<n;i++){if(a!=null&&!a.released)p().setHitpoints(50000);if(e!=null&&!e.complete&&!e.transition){if(halt)e.fight.setNextAttack(1000000);e.mechanics.rockAt=Long.MAX_VALUE;for(Native950BTelosMechanics.Add add:e.mechanics.adds)add.fight.setNextAttack(1000000);}Native950BossSeamAcceptance.tick(1);}}
    static boolean done(){Native950Achievements.refresh(p());return Native950Achievements.complete(p(),1409);}
    static int mask()throws Exception{java.lang.reflect.Field f=Native950AchievementTelos.class.getDeclaredField("fullAnima");f.setAccessible(true);return f.getInt(e.achievement);}
    static Native950BossSeamAcceptance.Client login(String name)throws Exception{Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(world,name,1,new int[]{19,29,41,53},Native950BTelos.LOBBY,content,saves,banker);Native950AchievementKbdKingAcceptance.prepare(c.player);c.player.getEquipment().getItems().set(Equipment.SLOT_ARROWS,new Item(882,10000));return c;}
    static void close(){if(a==null||a.released)return;world.nativeCombat().cancelAttack(p());if(e!=null)module.leave(p());e=null;world.releaseForTest(a.session);a.released=true;}
    static void enter(String name,int enrage,boolean practice)throws Exception{
        close();a=login(name);halt=true;tick(3);WorldObject roots=Native950BossSeamAcceptance.objectAt(103521,new WorldTile(3813,7053,0));a.object(roots,1,103521);tick(8);Native950BTelosAcceptance.reply(a,practice?18:13);tick(2);a.text(Integer.toString(enrage));tick(8);e=module.encounter(p());
        check(e!=null&&e.enrage==enrage&&e.battle.practice()==practice,"Encrypted native roots/enrage entry "+name);
        a.move(e.tile(3802,7060,0));tick(5);check(e.awake&&!e.transition&&e.achievement.startedAt>=0&&mask()==0,"New owner starts with no inherited full-phase receipts");position();
    }
    static void position(){WorldTile s=e.source(e.npc);WorldTile right=e.mechanics.free(new WorldTile(s.getX()+e.npc.getSize(),s.getY()+2,s.getPlane()),1);a.move(e.battle.tile(right));tick(2);}
    static void hit(int lp){position();a.npc(e.npc,2);tick(2);world.nativeCombat().abilityHit(p(),e.npc,lp,false,Hit.HitLook.RANGE_DAMAGE,1);world.nativeCombat().cancelAttack(p());}
    static void phase(){int previous=e.phase;e.npc.setHitpoints(e.pool*(4-e.phase)/40+1);hit(1000);tick(9);check(e.phase==previous+1&&!e.transition,"Actual accepted health gate enters phase "+e.phase);position();}
    static void special(int type){halt=false;e.autos=0;e.rotation=new int[]{type};e.rotationAt=0;e.busyUntil=0;e.fight.setNextAttack(0);tick(1);halt=true;}
    static void fillOrdinary(int phase)throws Exception{
        check(e.phase==phase,"Filling actual phase "+phase);
        if(phase==1){special(Native950BTelosEncounter.GRIP);tick(8);check(e.mechanics.anima>0&&e.gripUntil>e.now(),"Accepted native tendril pulses add anima");tick(20);position();special(Native950BTelosEncounter.UPPER);}
        for(int i=0;i<180&&(mask()&(1<<(phase-1)))==0;i++)tick(1);
        check((mask()&(1<<(phase-1)))!=0&&(phase==3?e.mechanics.marker:e.mechanics.anima)==100,"Real streams/golems reach the exact full bar in phase "+phase);
        if(phase==1){e.uppercut();check(e.mechanics.anima==80&&(mask()&1)!=0,"A later real uppercut drain preserves the completed phase receipt");tick(7);}
    }
    static void fonts(boolean record)throws Exception{
        check(e.phase==4&&e.mechanics.anima==0,"Phase four starts an empty owned resource");
        for(int font=0;font<3;font++){
            e.npc.setHitpoints(e.pool*(3-font)/160+1);hit(1000);tick(2);check(e.siphoning&&e.mechanics.drainingFont==font,"Real incoming HP threshold starts font "+font);
            NPC n=e.mechanics.fonts.get(font);WorldTile s=e.source(n);a.move(e.battle.tile(e.mechanics.free(new WorldTile(s.getX()-1,s.getY(),1),1)));tick(6);check(e.mechanics.shield,"Actual font absorption creates protective dome "+font);
            tick(16);check(!e.siphoning&&e.fontsDone==font+1&&!p().isDead(),"Actual bomb lands inside the font shield "+font);
            if(font==0)check(e.mechanics.anima==50&&(mask()&8)==0,"First completed font supplies only its actual partial charge");
            if(font==1&&record)check(e.mechanics.anima==100&&(mask()&8)!=0,"Second real font fills the phase-four resource");
            if(!record&&font<2){e.uppercut();tick(7);e.uppercut();tick(7);check((mask()&8)==0,"Actual uppercut drains keep this delayed font cycle below full");}
        }
    }
    static void phaseFive(){e.npc.setHitpoints(1);hit(1000);tick(9);check(e.phase==5&&e.npc.getId()==22908&&!e.complete,"Real phase-four lethal clamp creates the owned final actor");position();}
    static void fillFive(boolean survive)throws Exception{
        check(e.mechanics.anima==0,"Phase-five resource starts empty");tick(45);check(e.mechanics.anima==0&&(mask()&16)==0&&!e.mechanics.streams.isEmpty(),"Actual phase-five streams never grant boss anima");
        halt=false;e.fight.setNextAttack(0);for(int i=0;i<240&&e.mechanics.anima<100;i++)tick(1);halt=true;
        check(e.mechanics.anima==100&&(mask()&16)!=0&&!e.bombCharging,"Actual scheduled phase-five autos fill the bar before bomb warning");
        if(!survive)return;
        p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);p().getEquipment().getItems().set(Equipment.SLOT_SHIELD,new Item(1173));Native950DefensiveAcceptance.ready(p());Native950DefensiveAcceptance.cast(a,"immortality");
        check(Native950DefensiveAbilities.effectRemaining(p(),12)>0,"Encrypted Immortality prepares for actual final bomb");halt=false;
        for(int i=0;i<25&&!e.bombCharging;i++)tick(1);check(e.bombCharging&&e.mechanics.fullAutos==2,"Only two additional actual autos after full begin the warning");
        for(int i=0;i<25&&e.bombCharging;i++)tick(1);halt=true;
        check(!p().isDead()&&Native950DefensiveAbilities.effectRemaining(p(),12)==0&&e.mechanics.anima==0,"Actual bomb spends Immortality and resets anima");tick(10);
        check(e.mechanics.anima==0&&(mask()&16)!=0,"Reset resource and streams preserve the earlier phase-five full receipt");
        p().getEquipment().getItems().set(Equipment.SLOT_SHIELD,null);p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(861));
    }
    static void kill(){e.npc.setHitpoints(1);hit(1000);tick(3);check(e.complete&&e.npc.isDead(),"Genuine terminal combat death completes encounter");}
    static void cycle(String name,int enrage,boolean practice,int omit,boolean survive)throws Exception{
        enter(name,enrage,practice);
        for(int phase=1;phase<=3;phase++){if(omit!=phase)fillOrdinary(phase);phase();}
        fonts(omit!=4);if(enrage>=100){phaseFive();if(omit!=5)fillFive(survive);}
        int expected=(enrage>=100?31:15)&(omit>0?~(1<<(omit-1)):-1);check(mask()==expected,"Attempt contains only actual required full-phase receipts "+name);
        check(!done(),"Full bars alone do not award before the accepted kill");kill();boolean want=enrage>=100&&!practice&&omit==0;
        check(done()==want,"All five full bars,100% threshold and normal mode required "+name);
        byte[] journal=Native950FeatureState.stored(p()).get(301);e.died(e.fight,p());check(Arrays.equals(journal,Native950FeatureState.stored(p()).get(301)),"Duplicate terminal callback cannot change the journal");
        if(want){Native950BTelosRewards.claim(p());e=null;close();a=login(name);check(done(),"Full character save/relog preserves Stuffed with Anima");}
        close();
    }
    static void guards()throws Exception{
        enter("animareset",100,false);fillOrdinary(1);Native950BossFight old=e.fight;Native950AchievementTelos trace=e.achievement;
        e.died(old,p());check(!e.complete&&!old.npc().isDead(),"Alive or early-phase owner callback cannot finish encounter");
        close();enter("animareset",100,false);check(!done()&&mask()==0,"Logout/new attempt does not persist incomplete phase evidence");
        trace.animaFilled();check(mask()==0,"Old owner callback cannot stamp new attempt");
        e.mechanics.anima=100;tick(1);check(mask()==0,"An arbitrary HUD/resource assignment is not a source receipt");e.mechanics.anima=0;
        special(Native950BTelosEncounter.GRIP);tick(2);int before=e.mechanics.anima;e.mechanics.tick();e.mechanics.tick();check(e.mechanics.anima==before,"Same world tick cannot replay resource pulses");close();
    }
    static void failedScope()throws Exception{
        enter("animafailed",100,false);special(Native950BTelosEncounter.UPPER);
        boolean failed=false;
        try{Native950AchievementImpact.resolve(e.fight,()->{
            for(int i=0;i<180&&e.mechanics.anima<100;i++)tick(1);
            check(e.mechanics.anima==100,"Real stream reaches full inside an enclosing impact");
            try{check(mask()==0,"Full receipt waits for all enclosing impact callbacks");}catch(Exception ex){throw new RuntimeException(ex);}
            throw new IllegalStateException("intentional outer callback failure");
        });}catch(IllegalStateException expected){failed=true;}
        check(failed&&mask()==0,"Later enclosing failure suppresses an otherwise real full-bar receipt");
        e.uppercut();tick(7);for(int i=0;i<180&&mask()==0;i++)tick(1);check(mask()==1,"A later successful real refill can still record this phase");close();
    }
    static void run()throws Exception{
        Native950BossHooks.preload();module=(Native950BTelos)Native950BossRegistry.module("telos");content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());saves=new Native950SaveStore(Files.createTempDirectory("950-telos-anima-"));banker=NPC.createNative950Diagnostic(3418,new WorldTile(3215,3255,0));world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
        Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(1409).completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.target==1&&Arrays.equals(c.ids,new int[]{37126}),"Exact cache1409 binding");
        try{cycle("animafull",100,false,0,true);for(int omit:new int[]{1,2,3,4,5})cycle("animaomit"+omit,100,false,omit,false);cycle("anima99",99,false,0,false);cycle("animapract",100,true,0,false);guards();failedScope();check(Native950BossHooks.failures().isEmpty(),"No isolated Telos callback failures "+Native950BossHooks.failures());}
        finally{close();}
    }
    public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.9));world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{run();return null;}).get(1200,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementTelosAnimaAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable failure){failure.printStackTrace();System.exit(1);}}
}
