package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.utils.Utils;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real encrypted coffins, crypt routes, prayers and lethal attacks; levels, gear and endpoint HP are fixtures. */
public final class Native950AchievementBarrowsAcceptance {
 static int checks;static Native950World world;static Native950BBarrowsBrothers module;static Native950Content content;static Native950SaveStore saves;static NPC bank;static Native950BossSeamAcceptance.Client client;
 static final int[][] MOUNDS={{66116,3567,3288},{66116,3575,3298},{66115,3576,3281},{66116,3564,3277},{66115,3554,3282},{66116,3557,3298}};
 static final int[][] COFFINS={{66017,3544,9585},{63177,3554,9651},{66020,3533,9639},{66018,3534,9614},{66019,3567,9612},{66016,4072,5709}};
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);System.out.println("ok "+(++checks)+" "+why);}
 static void tick(int n){for(int i=0;i<n;i++){if(client!=null&&!client.player.isDead()){client.player.setHitpoints(50000);client.player.getPrayer().setPrayerpoints(990);}Native950BossSeamAcceptance.tick(1);}}
 static Player p(){return client.player;}static Native950BBarrowsRun run(){return module.run(p());}
 static boolean done(int id){Native950Achievements.refresh(p());return Native950Achievements.complete(p(),id);}
 static void login(String name)throws Exception{client=new Native950BossSeamAcceptance.Client(world,name,1,new int[]{71,89,107,131},new WorldTile(3566,3288,0),content,saves,bank);for(int skill:new int[]{0,1,2,3,5})Native950KingBlackDragonAcceptance.level(p(),skill,99);p().getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1277));p().getAppearence().generateAppearenceData();p().getCombatDefinitions().setAutoRetaliate(false);tick(2);}
 static void close(){world.releaseForTest(client.session);client.released=true;client.channel.finishAndReleaseAll();client=null;}
 static WorldObject object(int id,int x,int y){WorldObject o=Native950BossSeamAcceptance.objectAt(id,new WorldTile(x,y,0));check(o!=null,"Cache object "+id+" at "+x+","+y);return o;}
 static WorldObject near(int id,WorldTile center,int radius){for(int x=center.getX()-radius;x<=center.getX()+radius;x++)for(int y=center.getY()-radius;y<=center.getY()+radius;y++){WorldObject o=Native950BossSeamAcceptance.objectAt(id,new WorldTile(x,y,0));if(o!=null)return o;}throw new AssertionError("Missing object "+id);}
 static void walk(int x,int y){client.walk(x,y);for(int i=0;i<90;i++){tick(1);if(!p().hasWalkSteps()&&i>3)break;}check(p().getPlane()==0&&p().withinDistance(new WorldTile(x,y,0),2),"Encrypted walk arrives near "+x+","+y+" actual="+p());}
 static void prayer(int style){p().getPrayer().closeAllPrayers();p().getPrayer().setPrayerBook(false);p().setPrayerDelay(-1);int row=-1;for(int i=0;i<60;i++)if(Native950PrayerSlots.engineIndex(false,i)==13-style){row=i;break;}check(row>=0,"Pinned protection row exists");client.button(1458,40,1,row,-1);tick(2);check(Native950CombatPrayer.protecting(p(),style),"Encrypted protection prayer active "+style);}
 static int style(int ordinal){return ordinal==0?2:ordinal==3?1:0;}
 static void enter(int ordinal){int[] row=MOUNDS[ordinal];WorldObject mound=Native950BossSeamAcceptance.objectAt(66115,new WorldTile(row[1],row[2],0));if(mound==null)mound=Native950BossSeamAcceptance.objectAt(66116,new WorldTile(row[1],row[2],0));check(mound!=null,"Cache mound exists "+ordinal);client.walk(row[1]-1,row[2]);tick(45);client.object(mound,1,mound.getId());tick(15);check(Native950BBarrowsBrothers.context(p())==ordinal,"Encrypted mound enters crypt "+ordinal+" actual="+p());}
 static NPC living(int ordinal){Native950BBarrowsRun r=run();if(r.battle==null)return null;for(NPC n:r.battle.npcs())if(Native950BBarrowsBrothers.ordinal(n.getId())==ordinal&&!n.isDead()&&!n.hasFinished())return n;return null;}
 static NPC coffin(int ordinal){int[] row=COFFINS[ordinal];WorldObject o=object(row[0],row[1],row[2]);client.object(o,1,o.getId());tick(20);NPC n=living(ordinal);check(n!=null,"Encrypted sarcophagus spawns original brother "+ordinal);return n;}
 static void kill(NPC n){Native950BBarrowsEncounter e=(Native950BBarrowsEncounter)Native950BossCombat.fight(n).encounter();n.setHitpoints(1);client.npc(n,2);for(int i=0;i<40&&!n.isDead();i++)tick(1);check(n.isDead(),"Encrypted Attack actually defeats "+n.getId());world.nativeCombat().stop(p());tick(2);check(e.achievementDied,"Real death hook consumed once");}
 static void leave(int ordinal){WorldObject stairs=near(6702+ordinal,Native950BBarrowsBrothers.CRYPTS[ordinal],18);client.object(stairs,1,stairs.getId());tick(35);check(Native950BBarrowsBrothers.context(p())<0&&Native950AchievementBarrows.area(p()),"Encrypted crypt stairs retain visit "+ordinal);}
 static void completeVisit()throws Exception{
  login("barrowsfull");try{
   for(int i=0;i<5;i++){prayer(style(i));enter(i);if(i==0){run().hidden=5;run().save();}check(run().hidden==5,"Deterministic hidden brother is Verac");NPC n=coffin(i);Native950BBarrowsEncounter e=(Native950BBarrowsEncounter)Native950BossCombat.fight(n).encounter();check(e.achievementAttacks>0&&!e.achievementUnprotected,"Actual correctly protected basics observed "+i);kill(n);check(done(3640),"Prayer mastery earned through actual original brother "+i);check(run().achievementVisit.kills==(1<<(i+1))-1,"Only genuine killed identities enter visit mask");check(!done(3641),"Incomplete visit cannot award");leave(i);check(run().achievementVisit.kills==(1<<(i+1))-1,"Stairs preserve killed identities");}
   prayer(0);enter(5);int[] row=COFFINS[5];WorldObject coffin=object(row[0],row[1],row[2]);client.object(coffin,1,coffin.getId());tick(20);check(p().getNative950Dialogues().isOpen(1188),"Hidden Verac gives native tunnel prompt");Native950BossAminishiAcceptance.reply(client,8);tick(5);check(Native950BBarrowsBrothers.context(p())==6&&run().achievementVisit.kills==31,"Real tunnel movement retains first five kills");
   // Maze route selection/door puzzle setup is covered by original Barrows acceptance. Reposition in the same tunnel as a fixture.
   p().setLocation(new WorldTile(3550,9695,0));World.updateEntityRegion(p());tick(2);WorldObject chest=object(10284,3551,9695);client.object(chest,1,6774);tick(15);NPC last=living(5);check(last!=null,"Encrypted chest opens and summons sixth original brother");kill(last);check(done(3641)&&run().achievementVisit.kills==63,"Six actual original deaths complete continuous visit before chest loot");byte[] journal=Native950FeatureState.stored(p()).get(301);Native950BBarrowsEncounter e=(Native950BBarrowsEncounter)Native950BossCombat.fight(last).encounter();e.died(Native950BossCombat.fight(last),p());check(Arrays.equals(journal,Native950FeatureState.stored(p()).get(301)),"Duplicate death cannot alter earned journal");
   close();login("barrowsfull");check(done(3640)&&done(3641),"Both earned achievements survive full codec save/relog");check(run().achievementVisit.kills==0,"Disconnect resets unearned continuous visit state");
  }finally{close();}
 }
 static NPC fixtureBrother(int ordinal){module.enter(p(),ordinal);tick(2);Native950BBarrowsRun r=run();r.hidden=(ordinal+1)%6;r.save();NPC n=r.spawn(ordinal);check(n!=null,"Owner spawns fresh challenge brother");return n;}
 static void fresh() {Native950BBarrowsRun r=run();r.closeBattle();r.fresh();r.save();}
 static void negativePrayer(int mode)throws Exception{
  login("barrowspray"+mode);try{
   if(mode==1)prayer(2);NPC n=fixtureBrother(0);Native950BossFight f=Native950BossCombat.fight(n);Native950BBarrowsEncounter e=(Native950BBarrowsEncounter)f.encounter();
   if(mode==0){tick(12);check(e.achievementUnprotected,"Actual unprotected basic failure latched");prayer(2);tick(10);}
   if(mode==1){tick(12);f.setNextAttack(100000);tick(4);check(e.achievementAttacks>0&&!e.achievementUnprotected,"Prior prayer attacks clean before final retaliatory hit");p().getPrayer().closeAllPrayers();Native950LunarCombat.armVengeance(p());n.setHitpoints(1);f.setNextAttack(0);for(int i=0;i<12&&!n.isDead();i++)tick(1);check(n.isDead()&&e.achievementUnprotected,"Actual Vengeance final unprotected projectile kills source after receipt");}
   if(mode==2){f.setNextAttack(100000);client.npc(n,2);tick(2);world.nativeCombat().stop(p());check(e.achievementAttacks==0,"No resolved basic attack fixture");}
   if(mode!=1)kill(n);check(!done(3640),"Refuses invalid prayer mastery mode "+mode);
  }finally{close();}
 }
 static void visitReset(int mode)throws Exception{
  login("barreset"+mode);try{
   NPC n=fixtureBrother(0);tick(10);kill(n);check(run().achievementVisit.kills==1,"Real first kill establishes visit");
   if(mode==0){client.move(new WorldTile(p()));tick(1);check(run().achievementVisit.kills==0,"Committed same-tile teleport resets visit");}
   if(mode==1){module.leave(p(),0);tick(2);check(run().achievementVisit.kills==1,"Owned climb to surface retains progress");client.move(module.portalDestination());tick(1);check(run().achievementVisit.kills==0,"Barrows-destination teleport also resets visit");}
   if(mode==2){module.leave(p(),0);tick(2);walk(3565,3311);check(run().achievementVisit.kills==1,"Standing at cache archway boundary retains visit");walk(3565,3312);check(run().achievementVisit.kills==0,"Walking north of archway resets visit");}
   if(mode==3){close();login("barreset"+mode);check(run().achievementVisit.kills==0,"Full disconnect/relog clears only visit evidence");check((run().flags&1)!=0,"Ordinary saved Barrows progress survives disconnect");}
   if(mode==4){run().fresh();run().save();check(run().achievementVisit.kills==1,"New chest run does not clear continuous visit evidence");}
   if(mode==5){fresh();module.enter(p(),1);tick(2);run().hidden=0;run().save();client.give(30030,1);tick(2);WorldObject o=object(63177,3554,9651);client.itemOnObject(30030,o);tick(15);check((run().flags&2)!=0&&run().amulets==1,"Encrypted amulet actually bypasses second brother");check(run().achievementVisit.kills==1&&!done(3641),"Amulet bypass grants no visit kill");}
  }finally{close();}
 }
 static void runAll(Path out)throws Exception{
  module=(Native950BBarrowsBrothers)Native950BossRegistry.module("barrows-brothers");module.verifyCacheBindings();content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());Files.createDirectories(out);saves=new Native950SaveStore(Files.createTempDirectory(out,"save-"));bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));world.addAuthoredNpc(bank,null,0);world.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);
  for(int[] r:new int[][]{{3640,57582},{3641,57583}}){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(r[0]);check(d!=null&&d.completion.size()==1&&d.completion.get(0).target==1&&d.completion.get(0).ids[0]==r[1],"Exact current cache achievement binding "+r[0]);}
  check(Native950BossSeamAcceptance.objectAt(66099,new WorldTile(3564,3311,0))!=null&&Native950BossSeamAcceptance.objectAt(66102,new WorldTile(3566,3311,0))!=null,"Current cache entrance posts pin north boundary");
  completeVisit();for(int i=0;i<3;i++)negativePrayer(i);for(int i=0;i<6;i++)visitReset(i);check(Native950BossHooks.failures().isEmpty(),"No boss callback failures "+Native950BossHooks.failures());
 }
 public static void main(String[] args){try{System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.2));world=Native950World.getInstance();world.manualTicksForTest(true);world.execute(()->{runAll(Paths.get(args[1]));return null;}).get(900,TimeUnit.SECONDS);System.out.println("PASS Native950AchievementBarrowsAcceptance: "+checks+" checks");System.exit(0);}catch(Throwable failure){System.out.println("FAIL after "+checks);failure.printStackTrace();System.exit(1);}}
}
