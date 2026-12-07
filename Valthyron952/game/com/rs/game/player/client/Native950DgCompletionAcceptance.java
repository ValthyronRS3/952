package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.player.client.ui.Native950Bindings;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.item.floor.FloorItem;import com.rs.game.npc.NPC;import com.rs.game.player.*;import com.rs.game.player.controllers.Controller;import com.rs.game.player.actions.Action;import com.rs.utils.Utils;import java.nio.file.*;import java.util.*;import java.util.concurrent.TimeUnit;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
public final class Native950DgCompletionAcceptance {
 static int checks;static void check(boolean v,String s){if(!v)throw new AssertionError(s);System.out.println("ok "+(++checks)+" "+s);}static void tick(Player p,int n){Native950DgPass2Acceptance.safe(p,n);}
 public static void main(String[] args)throws Exception{
  System.setProperty(Utils.TEST_CLOCK_PROPERTY,"true");System.setProperty(Native950World.SPAWNS_PROPERTY,"true");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(0));Native950World w=Native950World.getInstance();w.manualTicksForTest(true);Native950SaveStore saves=new Native950SaveStore(Files.createTempDirectory("950-vile-custody-"));w.execute(()->{run(w,saves);return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" native WINterface checks");System.exit(0);
 }
 static void run(Native950World w,Native950SaveStore saves)throws Exception{
  Native950BossHooks.preload();w.nativeCombat().rollsForTest(Native950BossSeamAcceptance.HARMLESS);Native950Content content=Native950InstanceAcceptance.content(Native950Bindings.tryLoad());NPC bank=NPC.createNative950Diagnostic(494,new WorldTile(3217,3257,0));w.addAuthoredNpc(bank,null,0);
  Native950BossSeamAcceptance.Client a=new Native950BossSeamAcceptance.Client(w,"throw-a",1,new int[]{71,73,79,83},Native950Dungeoneering.outside(),content,saves,bank),b=new Native950BossSeamAcceptance.Client(w,"throw-b",2,new int[]{89,97,101,103},Native950Dungeoneering.outside(),content,saves,bank);
  try{for(Native950BossSeamAcceptance.Client c:new Native950BossSeamAcceptance.Client[]{a,b}){for(int sk=0;sk<Skills.SKILL_NAME.length;sk++)Native950KingBlackDragonAcceptance.level(c.player,sk,99);c.player.getCombatDefinitions().setAutoRetaliate(false);for(int fl=1;fl<=12;fl++)Native950Dungeoneering.progress(c.player).complete(fl,99);}

   Player p=a.player;long[] now={1000000000L};Native950DgCompletionUi.clock=()->now[0];
   Native950DgFloor f=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));int before=Native950Dungeoneering.tokens(p);double xp=p.getSkills().getXp(Skills.DUNGEONEERING);win(w,a,f);reply(a,13);tick(p,1);check(!Native950DgCompletionUi.active(p)&&Native950Dungeoneering.tokens(p)==before,"Genuine No not yet keeps floor and pays nothing");
   Native950DgBossEncounter initial=Native950BDungeoneeringFloorBosses.of(p);a.object(initial.exit.object(),1,initial.exit.object().getId());tick(p,2);reply(a);tick(p,2);
   check(Native950ArchaeologyUi.isOpen(p,933)&&Native950DgCompletionUi.result(p)!=null,"Actual solo vote opens original933 in boss room");
   check(Native950BDungeoneeringFloorBosses.owns(p)&&!f.ended,"Result retains actual floor and boss context");
   Native950DgCompletionUi.Result r=Native950DgCompletionUi.result(p);check(r.reward!=null&&Native950Dungeoneering.tokens(p)==before+r.reward.tokens&&p.getSkills().getXp(Skills.DUNGEONEERING)>xp,"Actual earned reward paid once before display");
   check(Native950DgPass2Acceptance.varc(a,1239)==r.baseXp*10&&Native950DgPass2Acceptance.varc(a,1319)==1&&Native950DgPass2Acceptance.varc(a,8412)==99,"Native floor level and tenthsXP variables");
   int paid=Native950Dungeoneering.tokens(p);a.button(933,177,1,-1,-1);tick(p,1);check(Native950Dungeoneering.tokens(p)==paid&&Native950ArchaeologyUi.isOpen(p,933),"Encrypted Skip preserves earned result");
   a.button(933,180,1,-1,-1);tick(p,3);check(Native950Dungeoneering.run(p)==null&&f.ended&&Native950Dungeoneering.outside().matches(p),"Encrypted Leave retires owned result and both copies");
   a.button(933,183,1,-1,-1);tick(p,1);check(Native950Dungeoneering.run(p)==null&&Native950Dungeoneering.tokens(p)==paid,"Stale Ready cannot launch or duplicate rewards");
   f=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));win(w,a,f);reply(a);tick(p,2);a.button(933,183,1,-1,-1);tick(p,6);check(Native950Dungeoneering.run(p)!=null&&Native950Dungeoneering.run(p).floor==2&&f.ended,"Encrypted Ready advances to available next floor");Native950Dungeoneering.exit(p,false);tick(p,3);
   a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));tick(p,1);Native950DgParty.form(p);Native950DgParty.invite(p,b.player.getDisplayName());Native950DgParty.accept(b.player);
   f=Native950DgTasksAcceptance.start(a,1,1,0,Native950DgParty.members(p));win(w,a,f);reply(a);tick(p,2);check(!Native950DgCompletionUi.active(p),"First party vote keeps dungeon active for remaining member");
   now[0]+=60_000_000_000L;tick(p,2);check(Native950DgCompletionUi.active(p)&&Native950DgCompletionUi.active(b.player),"One-minute remaining-member vote timeout opens both results");
   a.button(933,183,1,-1,-1);tick(p,1);check(Native950DgPass2Acceptance.varc(a,1397)==1&&Native950DgPass2Acceptance.varc(b,1397)==1&&Native950DgCompletionUi.active(p),"Encrypted Ready publishes green status to both members without finishing early");
   a.button(933,180,1,-1,-1);tick(p,2);check(!Native950DgCompletionUi.active(p)&&Native950DgCompletionUi.active(b.player)&&!f.ended,"One party Leave preserves other result and floor");
   check(Native950DgPass2Acceptance.varc(b,1397)==2&&Native950DgPass2Acceptance.varc(b,1398)==0,"Departed member turns red while waiting member remains amber");
   now[0]+=30_000_000_000L;tick(b.player,6);check(Native950Dungeoneering.run(b.player)!=null&&Native950Dungeoneering.run(b.player).floor==2&&Native950Dungeoneering.run(p)==null&&f.ended,"Thirty-second default continues remaining member only");Native950Dungeoneering.exit(b.player,false);tick(b.player,3);
   Native950DgParty.leave(p);Native950DgParty.leave(b.player);
   Native950KingBlackDragonAcceptance.level(p,Skills.DUNGEONEERING,1);f=Native950DgTasksAcceptance.start(a,1,0,0,Collections.singletonList(p));win(w,a,f);reply(a);tick(p,1);a.button(933,183,1,-1,-1);tick(p,6);
   check(Native950Dungeoneering.run(p)!=null&&Native950Dungeoneering.run(p).floor==1,"Ready repeats current floor when next level is unavailable");Native950Dungeoneering.exit(p,false);tick(p,3);Native950KingBlackDragonAcceptance.level(p,Skills.DUNGEONEERING,99);
   // A cancellation callback during the timed party completion may invalidate only its own custody.
   a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));tick(p,1);Native950DgParty.form(p);Native950DgParty.invite(p,b.player.getDisplayName());Native950DgParty.accept(b.player);
   f=Native950DgTasksAcceptance.start(a,1,1,0,Native950DgParty.members(p));win(w,a,f);reply(a);int tokensA=Native950Dungeoneering.tokens(p),tokensB=Native950Dungeoneering.tokens(b.player);int[] callbacks={0};
   b.player.getActionManager().setAction(new Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 1;}public void stop(Player p){callbacks[0]++;Native950DgCompletionUi.tick(p);p.setNextWorldTile(Native950Dungeoneering.outside());}});
   now[0]+=60_000_000_000L;tick(p,3);
   check(callbacks[0]==1&&Native950DgCompletionUi.active(p)&&!Native950DgCompletionUi.active(b.player),"Reentrant cancellation cannot claim an invalid departing member");
   check(Native950Dungeoneering.tokens(p)>tokensA&&Native950Dungeoneering.tokens(b.player)==tokensB,"Only still-authorized member earns payout after all callbacks");a.button(933,180,1,-1,-1);tick(p,3);Native950DgParty.leave(b.player);
   f=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));win(w,a,f);reply(a);tick(p,1);paid=Native950Dungeoneering.tokens(p);Native950ArchaeologyUi.close(p);tick(p,3);
   check(!Native950DgCompletionUi.active(p)&&Native950Dungeoneering.run(p)==null&&f.ended&&Native950Dungeoneering.tokens(p)==paid,"Closed result retires once without replaying payout");a.button(933,180,1,-1,-1);tick(p,1);check(Native950Dungeoneering.tokens(p)==paid,"Closed result ignores stale Leave");
   a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));tick(p,1);Native950DgParty.form(p);Native950DgParty.invite(p,b.player.getDisplayName());Native950DgParty.accept(b.player);
   f=Native950DgTasksAcceptance.start(a,1,1,0,Native950DgParty.members(p));win(w,a,f);reply(a);now[0]+=60_000_000_000L;tick(p,1);a.button(933,183,1,-1,-1);tick(p,1);b.button(933,183,1,-1,-1);tick(p,6);
   check(f.ended&&Native950Dungeoneering.run(p)!=null&&Native950Dungeoneering.run(b.player)!=null&&Native950Dungeoneering.run(p).generated==Native950Dungeoneering.run(b.player).generated&&Native950Dungeoneering.run(p).floor==2,"Both actual Ready buttons launch one shared next floor");Native950Dungeoneering.exit(p,false);Native950Dungeoneering.exit(b.player,false);tick(p,3);Native950DgParty.leave(p);Native950DgParty.leave(b.player);
   Native950ArchaeologyState.Relics baseRelics=Native950ArchaeologyState.relics(p),activeRelics=Native950ArchaeologyState.relics(p);activeRelics.loadouts[activeRelics.active][0]=Native950ArchaeologyRelicEffects.DEATHLESS;Native950ArchaeologyState.storeRelics(p,activeRelics);
   f=Native950DgTasksAcceptance.start(a,1,1,0,Collections.singletonList(p));a.clearSaid();p.setHitpoints(1);w.nativeCombat().playerDied(p);tick(p,16);check(Native950Dungeoneering.run(p).deaths==1&&a.said("(-0% experience)"),"Actual floor death keeps recorded death and reports Deathless zero penalty");win(w,a,f);reply(a);tick(p,1);Native950DgCompletionUi.Result deathlessResult=Native950DgCompletionUi.result(p);
   check(deathlessResult!=null&&deathlessResult.deaths==0&&deathlessResult.rawDeaths==1&&p.getVarsManager().getBitValue(2365)==0,"Deathless result displays effective zero while retaining actual death snapshot");a.button(933,180,1,-1,-1);tick(p,3);Native950ArchaeologyState.storeRelics(p,baseRelics);
   a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));tick(p,1);Native950DgParty.form(p);Native950DgParty.invite(p,b.player.getDisplayName());Native950DgParty.accept(b.player);
   f=Native950DgTasksAcceptance.start(a,1,1,0,Native950DgParty.members(p));win(w,a,f);reply(a);b.player.setHitpoints(1);w.nativeCombat().playerDied(b.player);check(Native950Dungeoneering.run(b.player).deaths==1,"Party member records actual death while vote waits");now[0]+=60_000_000_000L;tick(p,1);
   check(Native950DgCompletionUi.active(p)==Native950DgCompletionUi.active(b.player),"Vote deadline never excludes an owned member during respawn");tick(p,16);
   check(Native950DgCompletionUi.active(p)&&Native950DgCompletionUi.active(b.player)&&Native950DgCompletionUi.result(b.player).rawDeaths==1,"Both original members receive results after native respawn settles");a.button(933,180,1,-1,-1);b.button(933,180,1,-1,-1);tick(p,3);
   for(int mode=0;mode<6;mode++){
    final int policy=mode;Player second=b.player;second.getControlerManager().removeControlerWithoutCheck();a.move(Native950Dungeoneering.outside());b.move(new WorldTile(3451,3717,0));tick(p,1);Native950DgParty.form(p);Native950DgParty.invite(p,second.getDisplayName());Native950DgParty.accept(second);
    f=Native950DgTasksAcceptance.start(a,1,1,0,Native950DgParty.members(p));win(w,a,f);reply(a);Native950Dungeoneering.run(second).deaths=1;
    Native950ArchaeologyState.Relics original=Native950ArchaeologyState.relics(second);int oldTokens=Native950Dungeoneering.tokens(second);int[] calls={0};Action replacement=new Action(){public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 1;}public void stop(Player p){}};
    second.getDialogueManager().startDialogue(new com.rs.game.player.dialogue.Dialogue(){public void start(){}public void run(int face,int component){}public void finish(){calls[0]++;switch(policy){
     case 0:Native950ArchaeologyState.Relics relic=Native950ArchaeologyState.relics(player);relic.loadouts[relic.active][0]=Native950ArchaeologyRelicEffects.DEATHLESS;Native950ArchaeologyState.storeRelics(player,relic);break;
     case 1:Native950Dungeoneering.progress(player).complete(13,99);break;
     case 2:player.getControlerManager().startControler(new Controller(){public void start(){}});break;
     case 3:player.getActionManager().setAction(replacement);break;
     case 4:Native950Dungeoneering.changeTokens(player,1);break;
     case 5:Native950Dungeoneering.run(player).deaths++;break;
    }}});
    now[0]+=60_000_000_000L;tick(p,1);
    check(calls[0]==1&&Native950DgCompletionUi.active(p)&&!Native950DgCompletionUi.active(second)&&Native950Dungeoneering.tokens(second)==oldTokens+(policy==4?1:0),"Completion rejects changed relic/progress/controller/action/currency/deaths callback "+policy);
    if(policy==3)check(second.getActionManager().getAction()==replacement,"Replacement action survives completion refusal");
    Native950ArchaeologyState.storeRelics(second,original);second.getControlerManager().removeControlerWithoutCheck();Native950Dungeoneering.exit(second,false);tick(second,3);a.button(933,180,1,-1,-1);tick(p,3);Native950DgParty.leave(second);
   }
   f=Native950DgTasksAcceptance.start(b,1,1,0,Collections.singletonList(b.player));win(w,b,f);reply(b);tick(b.player,1);int savedTokens=Native950Dungeoneering.tokens(b.player);double savedXp=b.player.getSkills().getXp(Skills.DUNGEONEERING);w.releaseForTest(b.session);b.released=true;
   check(!Native950DgCompletionUi.active(b.player)&&f.ended,"Actual logout retires open result and floor");
   Native950BossSeamAcceptance.Client relog=new Native950BossSeamAcceptance.Client(w,"throw-b",2,new int[]{109,113,127,131},Native950Dungeoneering.outside(),content,saves,bank);
   try{tick(relog.player,2);check(Native950Dungeoneering.outside().matches(relog.player)&&Native950Dungeoneering.tokens(relog.player)==savedTokens&&relog.player.getSkills().getXp(Skills.DUNGEONEERING)==savedXp&&Native950Dungeoneering.run(relog.player)==null,"Real saved relog preserves one payout without reviving result");relog.button(933,183,1,-1,-1);tick(relog.player,2);check(Native950Dungeoneering.run(relog.player)==null&&Native950Dungeoneering.tokens(relog.player)==savedTokens,"Old Ready is powerless in replacement session");relog.healthy("result relog");}finally{w.releaseForTest(relog.session);relog.released=true;}
   check(Native950DgFloor.LIVE.isEmpty(),"No floor leaks after native choices and reconnect");a.healthy("WINterface");
  }finally{Native950DgCompletionUi.clock=System::nanoTime;if(!a.released){w.releaseForTest(a.session);a.released=true;}if(!b.released){w.releaseForTest(b.session);b.released=true;}}
 }
 static void safe(Player p,int n){tick(p,n);}
 static void reply(Native950BossSeamAcceptance.Client c){reply(c,8);}
 static void reply(Native950BossSeamAcceptance.Client c,int component){io.netty.buffer.ByteBuf body=io.netty.buffer.Unpooled.buffer(6);body.writeInt((1188<<16)|component);body.writeByte(255);body.writeByte(127);c.send(101,body);tick(c.player,1);}
    static void win(Native950World w,Native950BossSeamAcceptance.Client c,Native950DgFloor f){
        Native950DgLayout.Room boss=f.layout.boss(),parent=boss.parent();int dir=parent.dirTo(boss);
        f.rooms.get(parent).revealed=true;f.rooms.get(parent).cleared[dir]=true;
        Native950DgFloorAcceptance.standAt(c,f,parent,dir);
        if(!f.rooms.get(boss).revealed){WorldObject o=parent.door(dir)==Native950DgLayout.DOOR_KEY?Native950DgFloorAcceptance.frontObject(f,parent,dir):Native950DgFloorAcceptance.doorObject(f,parent,dir);Native950DgFloorAcceptance.click(c,o);}
        Native950DgFloorAcceptance.click(c,Native950DgFloorAcceptance.doorObject(f,parent,dir));safe(c.player,4);
        Native950DgBossEncounter e=Native950BDungeoneeringFloorBosses.of(c.player);check(e!=null,"Native boss door enters actual encounter");
        if(e.frozen!=null)e.frozen.ate=true;e.npc.setHitpoints(1);Native950DgBossAcceptance.kill(w,c,e);
        if(e.room.key.equals("grave"))for(int phase=0;phase<3&&!e.complete;phase++){safe(c.player,15);e.npc.setHitpoints(1);Native950DgBossAcceptance.kill(w,c,e);}
        check(e.complete&&Native950Dungeoneering.run(c.player).bossDefeated,"Native combat defeats actual floor boss");
        Native950DgTasksAcceptance.approach(c,e.exit.object());c.object(e.exit.object(),1,e.exit.object().getId());safe(c.player,3);check(c.player.getDialogueManager().hasDialogue(),"Ladder offers genuine continue vote");
    }
}
