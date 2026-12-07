package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.cache.loaders.NPCDefinitions;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Skills;import com.rs.network.protocol.modern950.*;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Literal950 addition records and actual per-viewer VARBIT frames; no rendered-client parity claim. */
public final class Native950DivinationCacheActorsAcceptance {
 static int checks,inputs;static Native950DndGuthixianCache gc;
 static void check(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static final class Bits{byte[] data;int bit;Bits(byte[] b){data=b;}int read(int n){int x=0;for(int i=0;i<n;i++,bit++)x=x<<1|((data[bit>>3]>>(7-(bit&7)))&1);return x;}}
 static int added(Native950QuestTestFixture f,Native950NpcViewport view,NPC n){
  n.resetMasks();Native950Packets.Packet packet=view.frame(f.player,15,true,Collections.singletonList(n));Bits b=new Bits(packet.payload());
  check(b.read(8)==0,"Rebuilt actor frame starts with no retained actors");check(b.read(16)==n.getIndex(),"Exact world actor index");b.read(15);b.read(1);b.read(3);int id=b.read(16);check(b.read(2)==2,"Cache actor remains on authored plane2");b.read(1);b.read(15);
  f.channel.write(packet);f.drain();check(f.count(Native950Protocol.ServerPacket.NPC_INFO)>0,"Real encrypted NPC_INFO accepted");return id;
 }
 static void retain(Native950QuestTestFixture f,Native950NpcViewport view,NPC n){n.resetMasks();Native950Packets.Packet p=view.frame(f.player,15,false,Collections.singletonList(n));Bits b=new Bits(p.payload());check(b.read(8)==1&&b.read(1)==0,"Already visible actor remains retained without replacement on form change");f.channel.write(p);f.drain();}
 static void enter(Native950QuestTestFixture f){Native950Divination.Colony c=Native950Divination.colony("flickering");f.level(Skills.DIVINATION,90);Native950DndGuthixianCache.setCounter(f.player,800);WorldObject r=World.getObjectWithType(new WorldTile(c.riftX,c.riftY,0),10);f.objectClick(r,5,r.getId());f.run(3);gc.worldTick();gc.playerTick(f.player);f.drain();check(gc.visit(f.player)!=null,"Actual Cache entry");}
 static void statue(Native950QuestTestFixture f){WorldObject s=World.getObjectWithType(new WorldTile(5773,5774,2),10);f.approach(s);f.objectClick(s,1,s.getId());f.run(2);f.drain();}
 static void near(Native950QuestTestFixture f,NPC n){f.move(n.getX()+3,n.getY()+3,2);f.player.resetMasks();}
 static void form(Native950QuestTestFixture f,int parent,boolean cres){Integer value=f.varbits.get(25550);check(value!=null&&value==(cres?1:0),"Actual native selector matches viewer form");NPCDefinitions d=NPCDefinitions.getNPCDefinitions(parent);NPCDefinitions child=NPCDefinitions.getNPCDefinitions(d.transformTo[value]);check(child.getId()==parent+(cres?2:1),"Authored parent resolves exact viewer-specific child");check(cres?"Disable".equals(child.menuOptions[0]):child.menuOptions[0]==null,"Native menu matches viewer eligibility");}
 public static void main(String[]a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable t){t.printStackTrace();System.exit(1);}System.out.println("PASS Cache automaton native forms: "+checks+" checks / "+inputs+" encrypted inputs; actual parent addition bytes, independent human/Cres menus, retained refresh, exact ownership, subdual and lifecycle.");System.exit(0);}
 static void run()throws Exception{
  gc=Native950DndGuthixianCache.live();Native950DivinationCacheActors.verify();check(true,"13 paired raw assets and all form semantics verified");
  Native950Divination.Colony c=Native950Divination.colony("flickering");
  try(Native950QuestTestFixture human=new Native950QuestTestFixture("cachehuman",c.standing(),1);Native950QuestTestFixture cres=new Native950QuestTestFixture("cachecres",c.standing(),2)){
   try{
    enter(human);enter(cres);statue(cres);check(gc.visit(cres.player).cres&&!gc.visit(human.player).cres,"Simultaneous viewers have independent forms");
    for(Native950DndGuthixianCache.Kind k:Native950DndGuthixianCache.Kind.values()){
     Native950DndGuthixianCache.Auto a=gc.autos.stream().filter(x->x.kind==k).findFirst().get();gc.reactivate(a);NPC original=a.npc;near(human,original);near(cres,original);
     Native950NpcViewport hv=new Native950NpcViewport(15,255,Native950NpcViewport.NO_MASKS),cv=new Native950NpcViewport(15,255,Native950NpcViewport.NO_MASKS);
     check(added(human,hv,original)==k.active-2&&added(cres,cv,original)==k.active-2,"Both viewers receive stable authored parent "+k);
     check(added(human,new Native950NpcViewport(),original)==k.active-2,"Production entity-mask path retains exact parent "+k);form(human,k.active-2,false);form(cres,k.active-2,true);check(original.getId()==k.active&&NPCDefinitions.getNPCDefinitions(original.getId()).renderEmote==2831&&original.getSize()==2,"Authoritative active child/BAS/collision remain intact "+k);
     int points=gc.visit(human.player).points;human.approachNpc(original);human.npcClick(original,1);human.run(2);check(a.active()&&gc.visit(human.player).points==points,"Forged human Disable cannot score or subdue "+k);
     // Two retained clients see opposite forms after their existing native HUD publication, without actor replacement.
     statue(human);statue(cres);near(human,original);near(cres,original);retain(human,hv,original);retain(cres,cv,original);form(human,k.active-2,true);form(cres,k.active-2,false);
     human.approachNpc(original);human.npcClick(original,1);human.run(2);check(!a.active()&&a.npc!=original&&original.hasFinished()&&gc.visit(human.player).points==points+k.points,"Actual Cres Disable uses same authoritative actor "+k);
     near(human,a.npc);near(cres,a.npc);check(added(human,hv,a.npc)==k.subdued&&added(cres,cv,a.npc)==k.subdued,"Subdued child is identical for both viewers "+k);
     check(Native950DivinationCacheActors.definition(original)==original.getId(),"Retired actor never receives delegated definition");gc.reactivate(a);near(human,a.npc);check(added(human,hv,a.npc)==k.active-2,"Reactivated actor restores variable parent "+k);
     // A same-ID object is not an owned Cache actor, including if another system registers it.
     NPC forged=NPC.createNative950Diagnostic(k.active,new WorldTile(a.npc));check(Native950DivinationCacheActors.definition(forged)==k.active,"Unregistered same-ID identity refused");Native950World.getInstance().addAuthoredNpc(forged,null,0);check(Native950DivinationCacheActors.definition(forged)==k.active,"Registered foreign same-ID identity remains unchanged");Native950Dnd.despawnNpc(forged);
     WorldTile at=new WorldTile(a.npc);a.npc.setLocation(new WorldTile(3200,3200,0));check(Native950DivinationCacheActors.definition(a.npc)==k.active,"Off-Cache owned actor is not delegated");a.npc.setLocation(at);
     gc.visit(human.player).cresUntil=gc.tick;gc.playerTick(human.player);human.drain();form(human,k.active-2,false);gc.visit(cres.player).cooldownUntil=0;statue(cres);gc.visit(human.player).cooldownUntil=0;
    }
    Native950DndGuthixianCache.Auto a=gc.autos.get(0);near(cres,a.npc);Native950NpcViewport retained=new Native950NpcViewport(15,255,Native950NpcViewport.NO_MASKS);check(added(cres,retained,a.npc)==a.kind.active-2,"Parent established before logout");gc.onLogout(cres.player);gc.onLogin(cres.player);cres.drain();form(cres,a.kind.active-2,false);retain(cres,retained,a.npc);
    check(Native950DivinationCacheActors.definition(gc.wisps[0])==20508,"Unrelated Cache wisp remains unchanged");inputs=human.inputs+cres.inputs;
   }finally{gc.onLogout(human.player);gc.onLogout(cres.player);}
  }
 }
}
