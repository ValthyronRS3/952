package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real Heart menu admission and final boss deaths; isolated temporary accounts. */
public final class Native950AchievementHeartSpeedAcceptance {
    static final int[][] ROWS={{3957,57323,3,0,120},{3958,57324,3,0,69},{3959,57325,3,1,150},{3960,57326,3,1,108},
        {3963,57319,1,0,120},{3964,57320,1,0,45},{3965,57321,1,1,150},{3966,57322,1,1,90}};
    static int checks;static Native950World w;static Native950SaveStore saves;static Native950Content content;static NPC banker;
    static Native950BossSeamAcceptance.Client a,b;static Native950BossInstances.Session current;
    static void check(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);System.out.println("ok "+checks+" "+why);}
    static void tick(int n){for(int i=0;i<n;i++){for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b))if(c!=null&&!c.player.isDead())c.player.setHitpoints(50000);Native950BossSeamAcceptance.tick(1);}}
    static void reply(int component){io.netty.buffer.ByteBuf out=io.netty.buffer.Unpooled.buffer(6);out.writeInt((1188<<16)|component);out.writeByte(255);out.writeByte(127);a.send(101,out);tick(3);}
    static boolean emitted(String text){for(Native950BossSeamAcceptance.Frame f:a.frames)if(new String(f.body,java.nio.charset.StandardCharsets.ISO_8859_1).contains(text))return true;return false;}
    static Native950BossSeamAcceptance.Client login(String name,int index)throws Exception{Native950BossSeamAcceptance.Client c=new Native950BossSeamAcceptance.Client(w,name,index,new int[]{31+index,9,27,43},Native950HeartRoom.ALL[1].lobby,content,saves,banker);Native950BossAminishiAcceptance.prepare(c.player);for(int skill=0;skill<25;skill++)Native950KingBlackDragonAcceptance.level(c.player,skill,99);c.player.getCombatDefinitions().setAutoRetaliate(false);return c;}
    static void close(){for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b))if(c!=null)Native950BossInstances.leave(c.player);tick(2);if(current!=null){current.expire();tick(2);current=null;}}
    static WorldObject menu(int faction,int count){close();Native950HeartRoom r=Native950HeartRoom.ALL[faction];Native950BossStatus.clearAll(a.player);a.move(r.lobby);tick(2);Native950BSysHeartOfGielinor.setCount(a.player,faction,count);WorldObject o=Native950BossSeamAcceptance.objectAt(r.barrier,r.barrierTile);check(o!=null,"Cache barrier "+faction);a.object(o,1,r.barrier);tick(10);return o;}
    /** DIALOGUE-UI: the barrier opens the 1591 instance window; hard mode greys out practice (client script 11053), so a hard
     *  practice request makes a plain hard-mode instance. Max players and min combat are typed so earlier choices never leak. */
    static Native950BossInstances.Session open(int faction,boolean hard,boolean practice,boolean group){
        Native950HeartRoom r=Native950HeartRoom.ALL[faction];menu(faction,120);check(Native950BossInstanceWindow.isOpen(a.player),"Encrypted barrier opens the instance window "+r.name);int cost=Native950BSysHeartOfGielinor.cost(a.player,faction);
        check(Native950BossInstances.of(a.player)==null&&Native950BSysHeartOfGielinor.count(a.player,faction)==120,"The window spends nothing before Start");
        if(hard)Native950BossInstanceWindowAcceptance.press(a,4);if(practice)Native950BossInstanceWindowAcceptance.press(a,109);
        if(!hard){Native950BossInstanceWindowAcceptance.press(a,68);Native950BossInstanceWindowAcceptance.count(a,group?50:1);}Native950BossInstanceWindowAcceptance.press(a,77);Native950BossInstanceWindowAcceptance.count(a,1);
        a.button(1591,56,1,-1,-1);tick(3);
        current=Native950BossInstances.of(a.player);check(current!=null,"Encrypted Start creates "+r.name);Native950BossInstances.Settings s=current.settings();
        check(s.hardMode==hard&&s.practice==(practice&&!hard)&&s.maxPlayers==(hard||!group?1:50),"Exact mode, practice and capacity "+r.name);
        check(s.protection==Native950BossInstances.Protection.FFA&&s.minCombat==1&&s.spawnSpeed==0,"Typed min combat 1, FFA and Standard speed");
        check(Native950BSysHeartOfGielinor.count(a.player,faction)==120-cost,"Creation spends current KC cost exactly once");return current;
    }
    static void clean(int faction){TreeMap<Integer,Integer> j=Native950AchievementEvents.decode(Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG));for(int[] r:ROWS)if(r[2]==faction){j.remove(r[0]<<16);Native950AchievementSources.bit(a.player,r[1],0);}Native950FeatureState.put(a.player,Native950AchievementEvents.TAG,Native950AchievementEvents.encode(j));}
    static boolean done(int task){Native950Achievements.refresh(a.player);return Native950Achievements.complete(a.player,task);}
    static void none(int faction,String why){for(int[] r:ROWS)if(r[2]==faction)check(!done(r[0]),why+" "+r[0]);}
    static WorldTile contact(NPC n){for(int x=-1;x<=n.getSize();x++)for(int y=-1;y<=n.getSize();y++){if(x>=0&&x<n.getSize()&&y>=0&&y<n.getSize())continue;WorldTile p=n.transform(x,y,0);if(Native950BossAreas.floorFree(p,1))return p;}throw new AssertionError("No contact");}
    static NPC engage(){NPC n=Native950BGwd1Acceptance.family(w,current.key(),current).get(0);a.move(contact(n));tick(2);a.npc(n,2);tick(1);check(w.nativeCombat().engagedTarget(a.player)==n,"Encrypted Attack engages owned boss");w.nativeCombat().cancelAttack(a.player);w.nativeCombat().fight(n).setNextAttack(1000000);check(w.nativeCombat().abilityHit(a.player,n,100,false)>0,"Real player damage starts attempt");return n;}
    static void prepareFinal(NPC n){
        Native950BossFight f=w.nativeCombat().fight(n);
        if(f.encounter() instanceof Native950BGregorovic.Encounter&&current.settings().hardMode){Native950BGregorovic.Encounter e=(Native950BGregorovic.Encounter)f.encounter();
            for(int i=0;i<30&&!e.joining;i++)w.nativeCombat().abilityHit(a.player,n,40000,false);
            check(!n.isDead()&&e.joining,"Hard Gregorovic first lethal enters real wight phase");for(int[] r:ROWS)if(r[2]==3&&r[3]==1)check(!done(r[0]),"First lethal is not final completion "+r[0]);
            for(int i=0;i<6;i++){NPC add=null;for(NPC q:e.adds)if(q.getId()>=22447&&q.getId()<=22449&&!q.isDead()&&!q.hasFinished()){add=q;break;}check(add!=null,"Owned wight "+i);a.move(contact(add));tick(2);for(int hit=0;hit<10&&!add.isDead();hit++)Native950BossCombat.scriptedPlayerAuto(current.battle().fight(add),a.player,1000,1);check(add.isDead(),"Actual ranged auto kills wight "+i);tick(5);}
            check(!e.joining&&e.wightsKilled==6&&!f.invulnerable(),"All six wights release the final boss");a.move(contact(n));tick(2);Native950BossPlayer.clear(a.player);f.setNextAttack(1000000);
        }
    }
    static void kill(NPC n,long elapsed){Native950BossBattle battle=current.battle();battle.restartClock();battle.resumeClock(elapsed);int before=current.settings().hardMode?Native950BossKillCount.hardModeKills(a.player,current.key()):Native950BossKillCount.kills(a.player,current.key());for(int i=0;i<35&&!n.isDead();i++)w.nativeCombat().abilityHit(a.player,n,40000,false);check(n.isDead(),"Production final boss death");int after=current.settings().hardMode?Native950BossKillCount.hardModeKills(a.player,current.key()):Native950BossKillCount.kills(a.player,current.key());check(after==before+(current.settings().practice?0:1),"Expected actual kill credit");}
    static void ui(){
        for(int f=0;f<4;f++)for(boolean hard:new boolean[]{false,true})for(boolean practice:new boolean[]{false,true}){open(f,hard,practice,false);Native950HeartRoom r=Native950HeartRoom.ALL[f];b.move(r.lobby);tick(2);check(!Native950BossInstances.join(b.player,r.key,a.name),"One-player instance refuses guest");}
        open(1,false,false,true);b.move(Native950HeartRoom.ALL[1].lobby);tick(2);Native950BSysHeartOfGielinor.setCount(b.player,1,0);check(Native950BossInstances.join(b.player,current.key(),a.name)&&Native950BSysHeartOfGielinor.count(b.player,1)==0,"Group choice still admits a guest without creation KC");
        Native950HeartRoom r=Native950HeartRoom.ALL[1];menu(1,120);Native950KingBlackDragonAcceptance.level(a.player,Skills.MAGIC,79);a.button(1591,56,1,-1,-1);tick(3);check(Native950BossInstances.of(a.player)==null&&Native950BSysHeartOfGielinor.count(a.player,1)==120,"Start repeats level80 admission");Native950KingBlackDragonAcceptance.level(a.player,Skills.MAGIC,99);
        menu(1,120);Native950BSysHeartOfGielinor.setCount(a.player,1,0);a.button(1591,56,1,-1,-1);tick(3);check(Native950BossInstances.of(a.player)==null,"Start repeats KC admission");
        menu(1,120);a.move(r.grave);tick(2);check(!Native950BossInstanceWindow.isOpen(a.player),"Walking away retires the window");a.button(1591,56,1,-1,-1);tick(3);check(Native950BossInstances.of(a.player)==null&&Native950BSysHeartOfGielinor.count(a.player,1)==120,"A retired window cannot create or spend");
        WorldObject barrier=menu(1,120);Native950BossInstanceWindowAcceptance.press(a,51);check(Native950BossInstances.of(a.player)==null&&Native950BSysHeartOfGielinor.count(a.player,1)==120&&!Native950BossInstanceWindow.isOpen(a.player),"Close preserves KC");
        a.object(barrier,2,r.barrier);tick(12);current=Native950BossInstances.of(a.player);check(current!=null&&!current.settings().hardMode&&current.settings().maxPlayers==50,"Quick traverse preserves normal group defaults");
        Native950BossInstances.leave(a.player);tick(2);Native950BSysHeartOfGielinor.setCount(a.player,1,0);a.move(r.lobby);tick(2);a.object(barrier,4,r.barrier);tick(12);check(Native950BossInstances.of(a.player)==current&&Native950BSysHeartOfGielinor.count(a.player,1)==0,"Encrypted rejoin remains free and retains capacity");
    }
    static void run()throws Exception{
        content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());banker=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(banker,null,0);a=login("hartspeed",1);b=login("hartguest",2);tick(3);
        w.nativeCombat().rollsForTest(Native950BossAminishiAcceptance.HARMLESS);Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.5));
        for(int[] r:ROWS){Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(r[0]).completion.get(0);check(c.kind==Native950AchievementDefinitions.Kind.VARBIT&&c.target==1&&c.ids.length==1&&c.ids[0]==r[1],"Cache task binding "+r[0]);}
        ui();
        for(int[] row:ROWS)for(int offset=0;offset>=-1;offset--){clean(row[2]);open(row[2],row[3]==1,false,false);NPC n=engage();Native950BossRewards.death(n,a.player);none(row[2],"Living forged reward refused");prepareFinal(n);long elapsed=(row[4]*1000L+599)/600+offset;kill(n,elapsed);for(int[] r:ROWS)if(r[2]==row[2])check(done(r[0])==(r[3]==row[3]&&elapsed<(r[4]*1000L+599)/600),"Strict real-death boundary "+r[0]+" at "+elapsed);byte[] old=Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG);Native950BossRewards.death(n,a.player);check(Arrays.equals(old,Native950FeatureState.stored(a.player).get(Native950AchievementEvents.TAG)),"Duplicate death cannot change journal");}
        for(int f:new int[]{1,3}){clean(f);open(f,false,false,true);NPC n=engage();kill(n,0);none(f,"Group capacity with one player cannot earn solo speeds");{clean(f);open(f,false,true,false);n=engage();prepareFinal(n);kill(n,0);none(f,"Practice final kill cannot award");}}
        for(int f:new int[]{1,3}){clean(f);for(boolean hard:new boolean[]{false,true}){open(f,hard,false,false);NPC n=engage();prepareFinal(n);kill(n,0);}}
        for(int[] r:ROWS)check(done(r[0]),"All eight actual completions "+r[0]);close();w.releaseForTest(a.session);a.released=true;a=login("hartspeed",1);for(int[] r:ROWS)check(done(r[0]),"Actual native save/relog retains "+r[0]);
        check(Native950BossHooks.failures().isEmpty(),"No boss callback failures");for(Native950BossSeamAcceptance.Client c:Arrays.asList(a,b)){c.healthy("Heart speed awards");w.releaseForTest(c.session);c.released=true;}
    }
    public static void main(String[]args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));w=Native950World.getInstance();w.manualTicksForTest(true);saves=new Native950SaveStore(Files.createTempDirectory("950-heart-speed-"));w.execute(()->{run();return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementHeartSpeedAcceptance "+checks+" checks");System.exit(0);}catch(Throwable t){t.printStackTrace();System.exit(1);}}
}
