package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;import io.netty.buffer.*;import java.nio.file.Paths;import java.util.concurrent.TimeUnit;
/** Cache-pinned guides, real spawn anchor and encrypted native talk/options/continue cancellation. */
public final class Native950IngredientGuidesAcceptance {
 public static void main(String[]a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{check();return null;}).get(90,TimeUnit.SECONDS);
  System.out.println("PASS: Millie/Gillie exact cache identities; Millie real-map anchor and idempotent population; encrypted Talk/options/NPC speech/Continue and removed-NPC/walking cancellation; no item or quest progress fabricated.");
 }
 static void check()throws Exception{
  Native950IngredientGuides.verifyCacheBindings();WorldTile mill=new WorldTile(3169,3306,0);World.getRegion(mill.getRegionId(),true);
  require(Native950IngredientGuides.populateRegion(mill.getRegionId())==1&&Native950IngredientGuides.populateRegion(mill.getRegionId())==0,"Millie real-map population failed");
  for(NPC n:World.getNPCs())if(n!=null&&n.getId()==3806&&n.matches(mill)){Native950World.getInstance().removeAuthoredNpc(n);World.removeNative950Npc(n);break;}
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
   NPC[] guides={NPC.createNative950Diagnostic(3806,f.player.transform(1,0,0)),NPC.createNative950Diagnostic(3807,f.player.transform(0,1,0))};
   for(NPC n:guides){World.addNative950Npc(n);World.updateEntityRegion(n);}f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();
   try{for(NPC n:guides){
    int before=f.count(ServerPacket.RUNCLIENTSCRIPT);talk(f,n);f.run(3);require(f.player.getDialogueManager().getDialogue() instanceof Native950IngredientGuides.Guide,"Encrypted Talk did not route to guide");
    Native950IngredientGuides.Guide guide=(Native950IngredientGuides.Guide)f.player.getDialogueManager().getDialogue();
    for(int choice=0;choice<3;choice++){
     f.response(1188,8+5*choice);f.run(1);require(guide.speech&&guide.lastText!=null,"Guide omitted requested explanation");
     if(choice==0)require(guide.lastText.contains(n.getId()==3806?"hopper":"empty bucket"),"Guide omitted essential ingredient instruction");
     f.response(1184,15);f.run(1);require(!guide.speech,"NPC Continue did not restore the guide options");
    }
    require(f.count(ServerPacket.RUNCLIENTSCRIPT)>before&&f.amount(1931)==0&&f.amount(1925)==0,"Guide fabricated supplies or omitted native rendering");
    f.response(1188,23);require(!f.player.getDialogueManager().hasDialogue(),"Goodbye did not close guide");
   }
   talk(f,guides[0]);f.run(2);f.input.walking();f.response(1188,8);f.run(1);require(!f.player.getDialogueManager().hasDialogue(),"Walking retained guide ownership");
   talk(f,guides[1]);f.run(2);World.removeNative950Npc(guides[1]);f.response(1188,8);f.run(1);require(!f.player.getDialogueManager().hasDialogue(),"Removed guide accepted stale response");
   }finally{for(NPC n:guides)if(!n.hasFinished())World.removeNative950Npc(n);view.close();}
  }
 }
 static void talk(Native950ProductionUiAcceptance.Fixture f,NPC n){ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);}
 static void require(boolean b,String m){if(!b)throw new IllegalStateException(m);}
}