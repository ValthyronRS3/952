package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
/** Native encrypted wizard text, list rows and authoritative shared-house lifecycle. Disposable registry only. */
public final class Native950HousingCommunityUiAcceptance {
 private static int checks;private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
 public static void main(String[] args)throws Exception{
  Cache.initFlatReadOnly(Paths.get(args[0]));System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Path dir=Files.createTempDirectory("housing-community-ui-");Native950Homesteads.useStoreForTests(new Native950HomesteadsStore(dir));
  Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){run(f);}finally{Native950Instances.releaseAll();}return null;}).get(120,TimeUnit.SECONDS);
  Files.deleteIfExists(dir.resolve("homesteads950.dat.bak"));Files.deleteIfExists(dir.resolve("homesteads950.dat"));Files.delete(dir);System.out.println("PASS: "+checks+" native Homestead UI checks, encrypted prompts/list, membership, privacy and scene controls.");System.exit(0);
 }
 private static void settle(Native950ProductionThirdPassAcceptance.Fixture f){if(f.player.getNextWorldTile()!=null){f.player.setLocation(f.player.getNextWorldTile());f.player.setNextWorldTile(null);World.updateEntityRegion(f.player);f.player.loadMapRegions();}f.player.resetWalkSteps();f.player.resetMasks();f.drain();}
 private static void input(Native950ProductionThirdPassAcceptance.Fixture f,ByteBuf packet){f.channel.writeInbound(packet);f.channel.runPendingTasks();check(f.transport.drainActions(action->{if(action instanceof Native950Actions.StringDialogueAction&&Native950HousingCommunityUi.text(f.player,(Native950Actions.StringDialogueAction)action))return;if(action instanceof Native950Actions.InterfaceAction){Native950Actions.InterfaceAction a=(Native950Actions.InterfaceAction)action;if(Native950HousingCommunityUi.process(f.player,a.interfaceId(),a.componentId(),a.slot(),a.itemId(),a.option()))return;}f.input.handle(action);})==1,"Encrypted community input decoded");settle(f);}
 private static void text(Native950ProductionThirdPassAcceptance.Fixture f,String value){byte[] bytes=(value+"\0").getBytes(StandardCharsets.ISO_8859_1);ByteBuf b=Unpooled.buffer();b.writeByte(17+f.clientCipher.getAsInt());b.writeByte(bytes.length);b.writeBytes(bytes);input(f,b);}
 private static void click(Native950ProductionThirdPassAcceptance.Fixture f,int component,int row){int hash=1511<<16|component;ByteBuf b=Unpooled.buffer();b.writeByte(18+f.clientCipher.getAsInt());b.writeMedium(-1);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(row);input(f,b);}
 private static void choose(Native950ProductionThirdPassAcceptance.Fixture f,int row){f.choose(row);settle(f);}
 private static void run(Native950ProductionThirdPassAcceptance.Fixture f){
  Player p=f.player;Player mate=Player.createNative950("estatemate",new WorldTile(p.getX()+1,p.getY(),p.getPlane()),new EmbeddedChannel());mate.setActive(true);World.addNative950Player(mate,2);World.updateEntityRegion(mate);
  Native950HousingState.EMPTY.withOwned(true).withTutorial(11).commit(p);Native950HousingState.EMPTY.withOwned(true).withTutorial(11).commit(mate);
  try{
   Native950HousingCommunityUi.openWizard(p);choose(f,0);check(Native950Homesteads.organiser(p),"Wizard creates durable unfinished membership");
   choose(f,0);check(p.getInterfaceManager().containsInterface(1469),"Invite opens bound native text prompt");text(f,"estatemate");check(Native950Homesteads.accept(mate),"Named invite reaches intended nearby owner");
   Native950HousingCommunityUi.openWizard(p);choose(f,1);text(f,"Cache Commons");check(!Native950Homesteads.activeMember(p),"Permanent name requires confirmation");choose(f,0);check(Native950Homesteads.activeMember(p)&&"Cache Commons".equals(Native950Homesteads.name(p)),"Confirmation finalises named estate");
   text(f,"Forged name");check("Cache Commons".equals(Native950Homesteads.name(p)),"Unsolicited text cannot rename estate");
   Native950HousingCommunityUi.openWizard(p);choose(f,2);check(Native950Homesteads.publicAccess(p),"Wizard privacy control makes public estate");f.menu().close();
   check(Native950HousingCommunityUi.openLists(p),"Native Homestead list opens");f.drain();check(p.getInterfaceManager().getInterfaceParentId(1511)==(1477<<16|736)&&f.scripts.contains(20836),"Native1511 uses authored row builder");
   click(f,5,-1);text(f,"Absent");click(f,6,0);check(!Native950Homesteads.inside(p),"Filtered empty list cannot select former row");
   click(f,5,-1);text(f,"Cache");click(f,6,0);check(Native950Homesteads.inside(p),"Frozen native list name enters actual estate");Native950HousingCommunityUi.tick(p);f.drain();check(f.varps.get(12902)==0,"Centre shows native Homestead controls");
   Native950Instances.Instance scene=Native950Instances.of(p);p.setLocation(scene.localTile(Native950Homesteads.PLOTS[0][0]+24,Native950Homesteads.PLOTS[0][1]+18,0));World.updateEntityRegion(p);Native950HousingCommunityUi.tick(p);f.drain();check(f.varps.get(12902)==(1<<26)&&Native950HousingScene.owner(p)==p,"Walking into own plot restores House Controls");
   p.setLocation(scene.localTile(Native950Homesteads.PLOTS[1][0]+24,Native950Homesteads.PLOTS[1][1]+18,0));World.updateEntityRegion(p);Native950HousingCommunityUi.tick(p);f.drain();check(Native950HousingScene.owner(p)==mate&&!Native950HousingUi.selectRoom(p,1,0),"Another member plot is read only");
   Native950Housing.leave(p);settle(f);check(Native950Homesteads.leaveMembership(p),"Free leave works after UI visit");check(Native950HousingState.get(p).owned,"Personal house retained after leave");
   check(Native950HousingCommunityUi.openLists(p),"Former member can see public list");check(Native950Homesteads.setPublic(mate,false),"Successor organiser changes privacy");click(f,6,0);check(!Native950Homesteads.inside(p),"Privacy change rejects stale public row");
   check(Native950HousingCommunityUi.openLists(p),"Reopen empty list");click(f,5,-1);Native950HousingCommunityUi.walking(p);text(f,"Cache");check(!p.getInterfaceManager().containsInterface(1511)&&!p.getInterfaceManager().containsInterface(1469),"Walking retires list/prompt and late text");
   check(f.transport.terminalFailure()==null&&f.transport.unhandledFrameCount()==0,"All native community input framed and mapped");
  }finally{Native950HousingCommunityUi.close(p);Native950Instances.onLogout(p);Native950Instances.onLogout(mate);World.removeNative950Player(mate);((EmbeddedChannel)mate.getRealChannel()).finishAndReleaseAll();}
 }
}
