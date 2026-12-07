package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.player.dialogue.impl.Banker;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Actual encrypted banker dialogue routes. No persistence endpoint, accounts or economy writes. */
public final class Native950GrandExchangeBankerAcceptance {
 private static int checks,inputs;
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{check();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("GE banker PASS: "+checks+" assertions / "+inputs+" encrypted inputs. Dialogue Collection, Bank and What is this place?; retained NPC params; stale, remote, nonbanker, moving and wrong-channel refusals. No profile/economy writes.");
 }
 private static void check()throws Exception {
  try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field vf=Native950Interactions.class.getDeclaredField("npcView");vf.setAccessible(true);vf.set(f.input,view);
   NPC banker=NPC.createNative950Diagnostic(494,f.player.transform(1,0,0));World.addNative950Npc(banker);World.updateEntityRegion(banker);
   NPC other=NPC.createNative950Diagnostic(1419,f.player.transform(0,1,0));World.addNative950Npc(other);World.updateEntityRegion(other);
   f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();Native950GrandExchangeUi ui=Native950GrandExchangeUi.forPlayer(f.player);WorldTile origin=new WorldTile(f.player);
   try {
    require(ui!=null,"Player has no exchange UI");require(Native950Bankers.isBanker(banker),"494 is not a paired-cache banker");
    talk(f,banker);Dialogue dialogue=f.player.getDialogueManager().getDialogue();require(dialogue instanceof Banker,"Talk did not open Banker");
    require(dialogue.parameters.length==2&&dialogue.parameters[1]==banker,"Router lost exact reached banker identity");
    response(f,1184,15);require(f.player.getNative950Dialogues().isOpen(1188),"Options did not open");
    require(f.player.getNative950Dialogues().acceptsResponse(1188,23,-1)&&!f.player.getNative950Dialogues().acceptsResponse(1188,28,-1),"Banker must render exactly four actionable rows (Transcript:Banker)"); // BIG8P2 bankui: bank, PIN settings, collection, What is this place?
    response(f,1188,18);require(!f.player.getDialogueManager().hasDialogue(),"Collection left old dialogue owned");
    require(dialogue.parameters[1]==banker,"Dialogue end cleared collection NPC parameter");require(ui.validContext(),"Collection dialogue option did not retain valid banker authority");
    require(f.player.getInterfaceManager().getInterfaceParentId(109)==((1477<<16)|736),"Collection109 mounted incorrectly");require(f.scripts.contains(4114),"Collection display was not populated");
    require(f.count(ServerPacket.UPDATE_GE_OFFER)>=8,"Collection must publish all eight slots even when empty");
    ui.close();response(f,1188,18);require(!ui.validContext(),"Late duplicate Collection reply reopened closed box");
    talk(f,banker);response(f,1184,15);response(f,1188,23);require(!ui.validContext()&&f.player.getDialogueManager().hasDialogue(),"What is this place? opened a service");require(!f.input.snapshot().bankOpen,"What is this place? opened bank");f.player.getDialogueManager().finishDialogue();
    talk(f,banker);response(f,1184,15);response(f,1188,8);require(f.input.snapshot().bankOpen,"Original Bank option regressed");require(!ui.validContext(),"Bank option unexpectedly opened collection");f.clear();
    talk(f,banker);response(f,1184,15);f.player.setLocation(origin.transform(10,0,0));World.updateEntityRegion(f.player);response(f,1188,18);require(!ui.validContext()&&!f.player.getDialogueManager().hasDialogue(),"Remote banker reply retained authority");
    f.player.setLocation(origin);World.updateEntityRegion(f.player);f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();
    ui.openCollection(other);require(!ui.validContext(),"Nonbanker NPC directly opened Collection");
    EmbeddedChannel replacement=new EmbeddedChannel();try{f.player.setRealChannel(replacement);ui.openCollection(banker);require(!ui.validContext(),"Old session channel opened Collection");}finally{f.player.setRealChannel(f.channel);replacement.finishAndReleaseAll();}
    ui.openCollection(banker);require(ui.validContext(),"Nearby registered banker could not reopen Collection");f.input.walking();require(!ui.validContext(),"Walking did not retire collection authority");
    f.player.getDialogueManager().startDialogue(new Banker(),banker.getId());response(f,1184,15);response(f,1188,18);require(!ui.validContext()&&!f.player.getDialogueManager().hasDialogue(),"Missing NPC parameter did not fail closed");
    talk(f,banker);response(f,1184,15);World.removeNative950Npc(banker);response(f,1188,18);require(!ui.validContext()&&!f.player.getDialogueManager().hasDialogue(),"Removed banker reply opened Collection");
    require(Native950GrandExchange.snapshot(f.player).get(0)==null,"No-store fixture acquired economic state");
   }finally{if(World.containsNPC(banker))World.removeNative950Npc(banker);if(World.containsNPC(other))World.removeNative950Npc(other);view.close();}
  }
 }
 private static void talk(Native950ProductionThirdPassAcceptance.Fixture f,NPC banker){ByteBuf b=Unpooled.buffer(4);b.writeByte((27+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(banker.getIndex()>>>8);b.writeByte(banker.getIndex()+128);f.send(b);inputs++;f.run(3);require(f.player.getDialogueManager().hasDialogue(),"Encrypted Talk-to27 did not reach dialogue");}
 private static void response(Native950ProductionThirdPassAcceptance.Fixture f,int face,int child){ByteBuf b=Unpooled.buffer(7);b.writeByte((101+f.clientCipher.getAsInt())&255);b.writeInt((face<<16)|child);b.writeByte(255);b.writeByte(127);f.send(b);inputs++;f.run(1);}
 private static void require(boolean valid,String message){checks++;if(!valid)throw new AssertionError(message);}
}
