package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.network.modern.Native950Isaac;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Actual asynchronous world admission, persisted re-entry and encrypted Appearance Done / rat Attack. */
public final class Native950TutorialAdmissionAcceptance {
 static int checks,inputs; static Native950World world;
 static void ok(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 static <T>T on(Callable<T> c)throws Exception{return world.execute(c).get(60,TimeUnit.SECONDS);}
 static Player player(){for(Player p:World.getPlayers())if(p!=null&&p.isNative950())return p;throw new AssertionError("missing player");}
 static List<Native950Packets.Packet> bootstrap(){return Arrays.asList(Native950Packets.openTop(1477),
  Native950Packets.openSub(1477,31,1482,true),Native950Packets.openSub(1477,104,1473,true),
  Native950Packets.varbitSmall(39917,98),Native950Packets.varbitSmall(49044,100),Native950Packets.varbitSmall(60098,1));}
 static Native950Content content(){Native950ItemCatalog items=new Native950ItemCatalog(Collections.emptyList()).withLegacyDrops();
  return new Native950Content(items,new Native950Content.BankUi(517,201,15,317,39,new int[11],new int[11],Collections.emptyList(),Collections.emptyList()),new Native950Content.BankerNpc(494,"Banker",3217,3257,0,1,1,3));}
 public static void main(String[]a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));world=Native950World.getInstance();
  Path dir=Paths.get(a.length>1?a[1]:"temp/tutorial-admission-test");Files.createDirectories(dir);Native950SaveStore saves=new Native950SaveStore(Files.createTempDirectory(dir,"profiles-"));
  List<Native950Packets.Packet> source=bootstrap(), filtered=Native950TutorialAdmission.bootstrap(source,true);
  ok(Native950TutorialAdmission.bootstrap(source,false)==source,"ordinary bootstrap unchanged");ok(filtered.size()==3,"exact three baked completion assertions removed");for(int i=0;i<3;i++)ok(filtered.get(i)==source.get(i),"remaining packet identity/order");
  try(Login fresh=new Login(saves,"ti_new",true)){
   on(()->{Player p=player();ok(Native950TutorialIsland.phase(p)==0,"new account enrolled appearance first");ok(Native950TutorialIsland.onIsland(p),"island spawn");ok(World.canMoveNPC(p,1),"spawn is floor-clear");
    for(int i=0;i<Skills.SKILL_COUNT;i++){ok(p.getSkills().getLevel(i)==(i==Skills.HITPOINTS?10:1),"normal level "+i);ok(p.getSkills().getXp(i)==(i==Skills.HITPOINTS?1155:0),"normal XP "+i);}
    ok(p.getMoneyPouchValue()==0,"zero money pouch");ok(p.getBank().bankTabs.length==1&&p.getBank().bankTabs[0].length==1&&p.getBank().bankTabs[0][0].getId()==995&&p.getBank().bankTabs[0][0].getAmount()==25,"authentic25 banked coins");for(Item i:p.getInventory().getItems().getItems())ok(i==null,"no developer inventory");for(Item i:p.getEquipment().getItems().getItems())ok(i==null,"no developer equipment");
    ok(p.getInterfaceManager().getWindowsPane()==1420,"mandatory native appearance root");return null;});
   Native950Save initial=saves.load("ti_new");ok(initial!=null&&initial.skillProgress().features().get(221)[1]==0,"first durable checkpoint enrolls before client control");ok(Arrays.equals(initial.bankIds(),new int[]{995})&&Arrays.equals(initial.bankAmounts(),new int[]{25}),"25 bank coins saved before first control");
   final Native950TutorialAppearance.State original=on(()->Native950TutorialAppearance.view(player()));
   fresh.walk(3799,4259,false);fresh.walk(3801,4259,true);Thread.sleep(1400);fresh.pump();
   on(()->{Player p=player();ok(p.getX()==3800&&p.getY()==4259&&!p.hasWalkSteps(),"ground/minimap input must not move while creator owns the screen");ok(Native950TutorialAppearance.view(p)==original,"blocked movement preserves valid preview");return null;});
   fresh.button(58);fresh.until(()->player().getInterfaceManager().getInterfaceParentId(798)==((1420<<16)|186),10);
   fresh.button(798,6);fresh.until(()->player().getInterfaceManager().getInterfaceParentId(798)!=((1420<<16)|186),10);
   // Recreate the already-stuck live state: an earlier route moved the character after the preview opened.
   on(()->{Player p=player();p.setLocation(new WorldTile(3799,4259,0));World.updateEntityRegion(p);Native950TutorialIsland.tick(p);
    Native950TutorialAppearance.State recovered=Native950TutorialAppearance.view(p);ok(recovered!=null&&recovered!=original&&recovered.origin.matches(p),"stale creator is retired and reopened at its authoritative location");ok(Native950TutorialIsland.phase(p)==0,"stale recovery preserves mandatory saved phase");return null;});
   fresh.button(58);fresh.until(()->player().getInterfaceManager().getInterfaceParentId(798)==((1420<<16)|186),10);
   fresh.button(798,6);fresh.until(()->player().getInterfaceManager().getInterfaceParentId(798)!=((1420<<16)|186),10);
   fresh.button(51);fresh.until(()->Native950TutorialIsland.phase(player())==1,15);
   on(()->{Player p=player();ok(p.getInterfaceManager().getWindowsPane()==1477,"Done restores1477");ok(p.getInterfaceManager().containsInterface(1458),"once-only prayer mount restored");ok(p.getInterfaceManager().containsInterface(1482),"scene restored");ok(p.getInterfaceManager().containsInterface(1473),"inventory restored");ok(!Native950TutorialAdmission.restoreHud(p),"replayed Done cannot restore foreign root");return null;});
   fresh.until(()->Collections.frequency(fresh.mounts,1458)>=2,5);
   ok(fresh.mounts.contains(1458)&&Collections.frequency(fresh.mounts,1458)>=2,"wire carries prayer mount both before and after appearance");
   ok(fresh.top.contains(1420)&&fresh.top.get(fresh.top.size()-1)==1477,"wire returns from appearance root");
  }
  try(Login resume=new Login(saves,"ti_new",false)){on(()->{Player p=player();ok(Native950TutorialIsland.phase(p)==1,"tagged profile resumes through ordinary attach");ok(p.getBank().bankTabs[0].length==1&&p.getBank().bankTabs[0][0].getAmount()==25,"resume does not duplicate bank grant");ok(p.getInterfaceManager().getWindowsPane()==1477,"completed appearance does not reopen");return null;});}
  try(Login interrupted=new Login(saves,"ti_stuck",true)){on(()->{Player p=player();p.setLocation(new WorldTile(3799,4259,0));World.updateEntityRegion(p);ok(Native950TutorialIsland.phase(p)==0,"interrupted creator stays pending");return null;});}
  Native950Save pending=saves.load("ti_stuck");ok(pending.x()==3799&&pending.skillProgress().features().get(221)[1]==0,"old stuck location and pending phase saved");
  try(Login recovered=new Login(saves,"ti_stuck",false)){on(()->{Player p=player();Native950TutorialAppearance.State s=Native950TutorialAppearance.view(p);ok(p.getX()==3799&&s!=null&&s.origin.matches(p)&&Native950TutorialIsland.phase(p)==0,"pending creator resumes at saved location without reset");ok(p.getBank().bankTabs[0][0].getAmount()==25,"pending relog preserves original bank25");return null;});
   recovered.button(58);recovered.until(()->player().getInterfaceManager().getInterfaceParentId(798)==((1420<<16)|186),10);recovered.button(798,6);recovered.until(()->player().getInterfaceManager().getInterfaceParentId(798)!=((1420<<16)|186),10);recovered.button(51);recovered.until(()->Native950TutorialIsland.phase(player())==1,15);
  }
  Native950Save old;
  try(Login prior=new Login(saves,"ti_old",false)){on(()->{Player p=player();ok(!Native950TutorialIsland.active(p),"old attach does not enroll");p.getInventory().addItem(436,1);return null;});}
  old=saves.load("ti_old");ok(old!=null&&old.skillProgress().features().get(221)==null,"untagged profile baseline");final Native950Save before=old;
  try(Login returning=new Login(saves,"ti_old",true)){on(()->{Player p=player();ok(!Native950TutorialIsland.active(p),"existing level1 profile untouched");ok(p.getX()==before.x()&&p.getY()==before.y(),"existing location preserved");ok(p.getInventory().containsItem(436,1),"existing items preserved");ok(!Native950TutorialAppearance.isOpen(p),"existing player bypasses appearance");return null;});}
  Native950NpcCombatProfile profile=on(()->Native950NpcCombatCatalog.fromRunningCache(25282));ok(profile!=null&&profile.hp==25&&profile.maxHitLifePoints()==0&&profile.attackSpeed==4,"actual current tutorial rat profile");ok(profile.attackAnimation()==5327&&profile.blockAnim==5328&&profile.deathAnim==5329,"same-model pinned animations");
  try(Login fighter=new Login(saves,"ti_fight",true)){
   fighter.button(51);fighter.until(()->Native950TutorialIsland.phase(player())==1,15);
   NPC rat=on(()->{Player p=player();Native950TutorialIsland.set(p,Native950TutorialIsland.KILL);p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(1205));p.getEquipment().refresh(Equipment.SLOT_WEAPON);p.getSkills().setXp(Skills.ATTACK,13034431);p.getSkills().setXp(Skills.STRENGTH,13034431);p.getSkills().set(Skills.ATTACK,99);p.getSkills().set(Skills.STRENGTH,99);
    NPC n=NPC.createNative950Diagnostic(25282,new WorldTile(p.getX()+1,p.getY(),0));world.addAuthoredNpc(n,null,0);return n;});
   fighter.until(()->world.nativeCombat()!=null&&rat.getNative950CombatProfile()!=null,10);Thread.sleep(750);fighter.pump();fighter.npc(rat);
   fighter.until(()->Native950TutorialIsland.phase(player())==Native950TutorialIsland.COMBAT_DONE,45);
   on(()->{ok(rat.isDead(),"credited real combat death");ok(player().getHitpoints()==player().getMaxHitpoints(),"zero-damage tutorial rat");return null;});
   // The tutor/panel chain is covered by FlowAcceptance; retain this real fight's combat state
   // across the final lesson checkpoint instead of starting teleport with a never-fought player.
   on(()->{Player p=player();ok(p.getNative950Combat().engagedTarget(p)==null,"rat death ends active player attack");
    Native950TutorialIsland.set(p,Native950TutorialIsland.LEAVE);p.getInventory().addItem(42297,1);p.getInventory().addItem(42298,1);return null;});
   fighter.until(()->{Player p=player();long now=com.rs.utils.Utils.currentTimeMillis();return p.getAttackingDelay()+10000<=now&&p.getAttackedByDelay()+10000<=now;},25);
   fighter.button(1465,34);fighter.until(()->player().getInterfaceManager().containsInterface(1092),5);
   fighter.button(1092,17);fighter.until(()->player().getActionManager().getAction() instanceof com.rs.game.player.actions.HomeTeleport,5);
   fighter.until(()->Native950TutorialIsland.phase(player())==Native950TutorialIsland.DONE&&player().matches(new WorldTile(3233,3221,0)),25);
   on(()->{Player p=player();ok(p.getAttackedBy()==null,"dead rat no longer holds combat ownership");
    ok(!Native950TutorialIsland.active(p),"real rat fight can finish Tutorial Island without relogging");
    ok(p.getInventory().containsItem(1511,1)&&p.getInventory().containsItem(317,1)&&!p.getInventory().containsItem(42297,1)&&!p.getInventory().containsItem(42298,1),"post-combat Home Teleport commits normal departure conversion");return null;});
  }
  Native950Save graduated=saves.load("ti_fight");ok(graduated!=null&&graduated.x()==3233&&graduated.y()==3221
    &&graduated.skillProgress().features().get(221)[1]==Native950TutorialIsland.DONE,"post-combat mainland arrival and completion saved together");
  ok(world.reservedSlots()==0,"all authenticated admission slots released");
  System.out.println("PASS Tutorial admission: "+checks+" checks, "+inputs+" encrypted inputs; new/resumed/existing profiles, HUD restoration and real rat kill through mainland teleport");System.exit(0);
 }
 interface Condition{boolean test();}
 static final class Login implements AutoCloseable{
  final EmbeddedChannel channel=new EmbeddedChannel();final Native950Isaac in=new Native950Isaac(new int[]{91,2,3,4}),out=new Native950Isaac(new int[]{141,52,53,54});final List<Integer> mounts=new ArrayList<>(),top=new ArrayList<>();
  Login(Native950SaveStore store,String name,boolean enroll)throws Exception{
   Native950World.SceneConfig scene=new Native950World.SceneConfig(3222,3222,0,1,7,0,0,0);
   CompletableFuture<Native950Session> f=enroll?world.attachTutorialAccounts(channel,name,new Native950Isaac(new int[]{91,2,3,4}),new Native950Isaac(new int[]{141,52,53,54}),new byte[]{0},scene,bootstrap(),content(),store):world.attach(channel,name,new Native950Isaac(new int[]{91,2,3,4}),new Native950Isaac(new int[]{141,52,53,54}),new byte[]{0},scene,bootstrap(),content(),store);
   long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(60);while(!f.isDone()&&System.nanoTime()<end){pump();Thread.sleep(20);}f.get(1,TimeUnit.SECONDS);pump();
  }
  void button(int c)throws Exception{button(1420,c);}
  void button(int face,int c)throws Exception{int h=face<<16|c;ByteBuf b=Unpooled.buffer(10);b.writeByte((18+in.getAsInt())&255);b.writeMedium(-1);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(-1);on(()->{channel.writeInbound(b);channel.runPendingTasks();return null;});inputs++;}
  void walk(int x,int y,boolean minimap)throws Exception{ByteBuf b=Unpooled.buffer(minimap?19:6);b.writeByte(((minimap?78:88)+in.getAsInt())&255);b.writeShort(y);b.writeByte(128);b.writeByte(x+128);b.writeByte(x>>>8);if(minimap)b.writeZero(13);on(()->{channel.writeInbound(b);channel.runPendingTasks();return null;});inputs++;}
  void npc(NPC n)throws Exception{ByteBuf b=Unpooled.buffer(4);b.writeByte((92+in.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);on(()->{channel.writeInbound(b);channel.runPendingTasks();return null;});inputs++;}
  void until(Condition c,int seconds)throws Exception{long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(seconds);while(System.nanoTime()<end){pump();if(on(()->c.test()))return;Thread.sleep(25);}throw new AssertionError("Timed out: phase="+on(()->Native950TutorialIsland.phase(player())));}
  void pump(){try{on(()->{pumpOwned();return null;});}catch(Exception e){throw new RuntimeException(e);}}
  void pumpOwned(){channel.runPendingTasks();Object m;while((m=channel.readOutbound())!=null)try{if(!(m instanceof ByteBuf))throw new AssertionError("unframed "+m);ByteBuf b=(ByteBuf)m;while(b.isReadable()){int op=(b.readUnsignedByte()-out.getAsInt())&255;if(op>=128)op=((op-128)<<8)|((b.readUnsignedByte()-out.getAsInt())&255);ServerPacket k=null;for(ServerPacket v:ServerPacket.values())if(v.opcode()==op)k=v;if(k==null)throw new AssertionError("opcode "+op);int len=k.size();if(len==-1)len=b.readUnsignedByte();else if(len==-2)len=b.readUnsignedShort();byte[] body=new byte[len];b.readBytes(body);if(k==ServerPacket.IF_OPENSUB)mounts.add(((body[17]&255)<<8)|((body[16]-128)&255));if(k==ServerPacket.IF_OPENTOP){for(int id:new int[]{1477,1420})if(Arrays.equals(body,Native950Packets.openTop(id).payload()))top.add(id);}}}finally{ReferenceCountUtil.release(m);}channel.checkException();}
  public void close()throws Exception{on(()->{channel.close();return null;});long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);while(world.reservedSlots()>0&&System.nanoTime()<end){pump();Thread.sleep(20);}pump();on(()->{channel.finishAndReleaseAll();return null;});ok(world.reservedSlots()==0,"closed session released");}
 }
}



