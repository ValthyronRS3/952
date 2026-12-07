package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The cache's tutorial, Manor and Anachronia Farmers' Markets, all on native1594. */
public final class Native950PofMarketUi {
 public static final int FACE=1594,MANOR=41334,TUTORIAL=41288,RANCH=37029;
 static final int[] CARDS={21,18,15,12};
 private static final Object KEY=new Object();private static List<Row> rows;
 private Native950PofMarketUi(){}
 static final class Row {
  final int shop,tab,slot,struct,item,cost;final int[] quantities=new int[4];final String name;Native950PofMarket.Entry entry;
  Row(String[] s){shop=Integer.parseInt(s[0]);tab=Integer.parseInt(s[1]);slot=Integer.parseInt(s[2]);struct=Integer.parseInt(s[3]);item=Integer.parseInt(s[4]);cost=Integer.parseInt(s[5]);for(int i=0;i<4;i++)quantities[i]=Integer.parseInt(s[6+i]);name=s[10];}
 }
 static synchronized List<Row> rows(){if(rows!=null)return rows;List<Row> result=new ArrayList<>();List<Native950PofMarket.Entry> entries=new ArrayList<>();
  entries.addAll(Native950PofMarket.tutorial());entries.addAll(Native950PofMarket.upgrades());entries.addAll(Native950PofMarket.animals());entries.addAll(Native950PofMarket.misc());entries.addAll(Native950PofRanch.upgrades());entries.addAll(Native950PofRanch.animals());
  try(InputStream in=Native950PofMarketUi.class.getResourceAsStream("/native950/farming-market-ui-950.tsv")){if(in==null)throw new IOException("Missing native farm market");BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));r.readLine();String line;while((line=r.readLine())!=null){if(line.isEmpty())continue;Row row=new Row(line.split("\t",-1));for(Native950PofMarket.Entry e:entries)if(e.label.equalsIgnoreCase(row.name)){row.entry=e;break;}if(row.struct>=53314&&row.struct<=53317)row.entry=Native950PofMarket.planter(row.item);if(row.struct>=4236&&row.struct<=4245)row.entry=Native950PofFarmhands.market().get(row.struct-4236);if(row.entry!=null&&row.entry.price!=row.cost)throw new IOException("Farm market price mismatch "+row.struct);result.add(row);}}
  catch(IOException bad){throw new IllegalStateException(bad);}if(result.size()!=100)throw new IllegalStateException("Farm market roster changed");rows=Collections.unmodifiableList(result);return rows;
 }
 static Row row(int shop,int tab,int slot){for(Row r:rows())if(r.shop==shop&&r.tab==tab&&r.slot==slot)return r;return null;}
 static Row row(int shop,int struct){for(Row r:rows())if(r.shop==shop&&r.struct==struct)return r;return null;}
 static final class View {
  final NPC npc;final Channel channel;final Object controller;final WorldTile origin;final int shop;final long opened=System.nanoTime();
  int tab,settle=3,quantity;Row selected,pending;long shown;boolean busy;Native950Containers.Snapshot inventory;Item[] identities;
  View(Player p,NPC n,int shop){npc=n;channel=p.getRealChannel();controller=p.getControlerManager().getControler();origin=new WorldTile(p);this.shop=shop;}
 }
 static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
 static boolean near(Player p,NPC n){return Native950Production.Recipe.ready(p)&&n!=null&&n.isNative950()&&(n.getId()==Native950PofData.GRANNY||n.getId()==Native950PofData.PREHISTORIC_POTTERINGTON)&&World.containsNPC(n)&&!n.hasFinished()&&!n.isDead()&&!n.isCantInteract()&&p.getPlane()==n.getPlane()&&p.withinDistance(n,3)&&!p.hasWalkSteps()&&p.getNextWorldTile()==null;}
 static int shop(Player p,NPC n){Native950PofState s=Native950PofState.of(p);if(n.getId()==Native950PofData.PREHISTORIC_POTTERINGTON)return s.tutorial>=Native950PofTutorial.DONE?RANCH:-1;return s.tutorial>=Native950PofTutorial.DONE?MANOR:s.tutorial>=Native950PofTutorial.BUILD_PEN?TUTORIAL:-1;}
 static boolean current(Player p,View v){return v!=null&&view(p)==v&&near(p,v.npc)&&shop(p,v.npc)==v.shop&&p.getRealChannel()==v.channel&&p.getControlerManager().getControler()==v.controller&&v.origin.matches(p)&&!p.closeInterfaceLocked&&Native950InventionScreens.isOpen(p,FACE)&&p.getVarsManager().getValue(5148)==v.shop;}
 static long balance(Player p){Native950PofState s=Native950PofState.of(p);long n=s.beans;for(Item i:p.getInventory().items.getItems())if(i!=null&&i.getId()==43968&&i.getAmount()>0&&Native950ItemState.capture(i).isEmpty())n+=i.getAmount();return n;}
 static long fingerprint(Player p,int shop){Native950PofState s=Native950PofState.of(p);long n=balance(p);n=n*31+s.unlocks;n=n*31+s.farmhands;n=n*31+s.rootDeeds;n=n*31+s.totemsOwned;n=n*31+s.tutorial;for(int x:s.deeds)n=n*31+x;for(int x:s.kitsBought)n=n*31+x;for(Row r:rows())if(r.shop==shop&&r.entry!=null)n=n*31+Objects.hashCode(r.entry.locked(p,s));return n;}
 static boolean unchanged(Player p,View v){if(!current(p,v)||v.shown!=fingerprint(p,v.shop)||v.inventory==null||!v.inventory.same(Native950Skilling.containers(p).inventorySnapshot()))return false;for(int i=0;i<28;i++)if(v.identities[i]!=p.getInventory().getItem(i))return false;return true;}
 public static void openNearest(Player p,boolean ranch){int id=ranch?Native950PofData.PREHISTORIC_POTTERINGTON:Native950PofData.GRANNY;for(NPC n:World.getNPCs())if(n!=null&&n.getId()==id&&near(p,n)){open(p,n);return;}p.sendMessage("Speak to "+(ranch?"Prehistoric":"Granny")+" Potterington to open the Farmers' Market.");}
 public static void open(Player p,NPC n){if(!near(p,n))return;int shop=shop(p,n);if(shop<0){Native950PofDialogue.open(p,Native950PofDialogue.npcPage(n.getId(),"Talk to me first, dear - I'll show you around the farm before you go shopping."));return;}verify();close(p);Native950DgRewardsUi.close(p);Native950SafecrackingShop.close(p);Native950HunterMarkShop.close(p);Native950FarmingGardenUi.close(p);Native950LeprechaunUi.close(p);p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);
  Native950ArchaeologyUi.varp(p,5148,shop);Native950ArchaeologyUi.varp(p,5149,(int)Math.min(Integer.MAX_VALUE,balance(p)));bit(p,27175,1);bit(p,27176,0);Native950InventionScreens.openCentral(p,FACE,640,550);View v=new View(p,n,shop);p.getTemporaryAttributtes().put(KEY,v);
  for(int c:new int[]{0,1,2,3,49,58,64,99,118})events(p,c,-1,-1,c==118?30:2);for(int tab=0;tab<tabs(v);tab++){int max=0;for(Row r:rows())if(r.shop==shop&&r.tab==tab)max=Math.max(max,r.slot);events(p,CARDS[tab]+1,0,max,30);events(p,CARDS[tab]+2,0,max,2);}cards(p,v);refresh(p,v);
 }
 static int tabs(View v){return v.shop==TUTORIAL?1:v.shop==RANCH?3:4;}
 static void cards(Player p,View v){for(int c:CARDS)for(int j=0;j<3;j++)send(p,Native950Packets.runClientScript(11,FACE<<16|c+j));for(Row r:rows())if(r.shop==v.shop){int c=CARDS[r.tab];send(p,Native950Packets.runClientScript(3412,v.shop,r.struct,FACE<<16|c,FACE<<16|c+1,FACE<<16|c+2,4,r.slot));}send(p,Native950Packets.runClientScript(11093,v.tab+1));}
 static int status(Player p,Row r){if(r.entry==null)return 2;String why=r.entry.locked(p,Native950PofState.of(p));if(why!=null){String text=why.toLowerCase(Locale.ROOT);return text.contains("already own")||text.contains("already hired")||text.contains("bought all")||text.contains("maximum of ten")?1:2;}return balance(p)<r.cost?3:0;}
 static void refresh(Player p,View v){v.shown=fingerprint(p,v.shop);v.inventory=Native950Skilling.containers(p).inventorySnapshot();v.identities=p.getInventory().items.getItems().clone();long beans=balance(p);Native950ArchaeologyUi.varp(p,5149,(int)Math.min(Integer.MAX_VALUE,beans));send(p,Native950Packets.interfaceText(FACE,30,"Beans: "+beans));send(p,Native950Packets.interfaceText(FACE,31,""));for(Row r:rows())if(r.shop==v.shop){int c=CARDS[r.tab];send(p,Native950Packets.runClientScript(19889,v.shop,r.slot,r.struct,FACE<<16|c,FACE<<16|c+1,status(p,r),-1,r.cost,0,0));}if(v.selected!=null)send(p,Native950Packets.runClientScript(19889,v.shop,-1,v.selected.struct,-1,-1,status(p,v.selected),-1,0,0,1));}
 static void clear(Player p,View v){v.pending=null;v.quantity=0;send(p,Native950Packets.hideInterface(FACE,34,true));bit(p,27176,0);}
 static void request(Player p,View v,Row r,int op){if(r==null||op<1||op>4||v.busy||!unchanged(p,v))return;if(status(p,r)!=0){if(r.entry!=null){String why=r.entry.locked(p,Native950PofState.of(p));if(why!=null)p.sendMessage(why);}return;}int n=r.quantities[op-1];if(n<1||n>25||(long)n*r.cost>balance(p))return;v.pending=r;v.quantity=n;send(p,Native950Packets.runClientScript(11092,v.shop,r.struct,n,n*r.cost,0));send(p,Native950Packets.hideInterface(FACE,34,false));}
 static boolean purchase(Player p,View v){if(v.busy||v.pending==null||!unchanged(p,v)||status(p,v.pending)!=0)return false;Row r=v.pending;int n=v.quantity;v.busy=true;try{String message=Native950PofMarket.buy(p,Native950PofState.of(p),r.entry,n,()->unchanged(p,v));p.sendMessage(message);if(current(p,v)){clear(p,v);refresh(p,v);Native950Pof.publish(p,Native950PofState.of(p),false);}return message.startsWith("You buy");}finally{v.busy=false;}}
 public static boolean handle(Player p,Native950Actions.InterfaceAction a){View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;if(p.getVarsManager().getValue(5148)!=v.shop){close(p);return false;}if(!current(p,v)){close(p);return true;}if(v.busy||a.itemId()!=-1)return true;if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),a.slot(),a.itemId(),PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v))return true;int c=a.componentId(),op=a.option(),slot=a.slot();if(c==64&&op==1&&slot==-1){close(p);return true;}if(!unchanged(p,v)){clear(p,v);refresh(p,v);return true;}
  if(c>=0&&c<tabs(v)&&op==1&&slot==-1){clear(p,v);v.tab=c;v.selected=null;bit(p,27175,c+1);send(p,Native950Packets.hideInterface(FACE,33,true));send(p,Native950Packets.runClientScript(11093,c+1));return true;}
  if(c==49&&op==1&&slot==-1){clear(p,v);return true;}if(c==58&&op==1&&slot==-1){purchase(p,v);return true;}if(c==99&&op==1&&slot==-1){send(p,Native950Packets.hideInterface(FACE,33,true));v.selected=null;return true;}
  Row r=row(v.shop,v.tab,slot);if(c==CARDS[v.tab]+2&&op==1&&r!=null){v.selected=r;send(p,Native950Packets.runClientScript(1365,r.struct));refresh(p,v);return true;}if(c==CARDS[v.tab]+1&&r!=null){request(p,v,r,op);return true;}if(c==118&&slot==-1&&v.selected!=null)request(p,v,v.selected,op);return true;
 }
 public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0){cards(p,v);refresh(p,v);}else if(!v.busy&&!unchanged(p,v)){clear(p,v);refresh(p,v);}}
 public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(p.getVarsManager().getValue(5148)!=v.shop){close(p);return false;}if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
 public static void close(Player p){View v=view(p);if(v==null)return;p.getTemporaryAttributtes().remove(KEY);if(p.getVarsManager().getValue(5148)==v.shop){Native950InventionScreens.closeCentral(p,FACE);}}
 static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}static void bit(Player p,int id,int n){p.getVarsManager().setVarBit(id,n);send(p,Native950Packets.varbitSmall(id,n));}static void events(Player p,int c,int low,int high,int mask){send(p,Native950Packets.interfaceEvents(FACE,c,low,high,mask));}
 public static void verify(){rows();Native950QuestPinFile.verify("/native950/farming-market-ui-950.properties");}
}
