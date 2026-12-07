package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.network.packet.PacketRepository;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;

/** Wiki's six herb Configure choices in the paired generic Select an option720 template.
 * The cache proves the generic template, not a herb-specific server-side call site. */
public final class Native950FarmingPlantPowerUi {
 public static final int FACE=720;
 static final int[] BUTTONS={1,20,23,26,29,32};
 static final String[] LABELS={"1 Seed (Minimum: 3 herbs)","2 Seeds (Minimum: 5 herbs)","4 Seeds (Minimum: 8 herbs)","7 Seeds (Minimum: 12 herbs)","10 Seeds (Minimum: 15 herbs)","Ask me each time I plant a seed."};
 private static final Object KEY=new Object();private Native950FarmingPlantPowerUi(){}
 static final class View {
  final WorldObject object;final Native950Farming.Plot plot;final Native950Farming.Crop crop;final WorldTile origin;final Object controller;final io.netty.channel.Channel channel;final byte[] garden;final long opened=System.nanoTime();
  final Native950Containers.Snapshot inventory;final Item[] identities;int settle=2;boolean busy;
  View(Player p,WorldObject o,Native950Farming.Crop c){object=new WorldObject(o);plot=Native950Farming.plot(p,o);crop=c;origin=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();garden=Native950FeatureState.stored(p).get(192);inventory=Native950Skilling.containers(p).inventorySnapshot();identities=p.getInventory().items.getItems().clone();}
 }
 static View view(Player p){Object v=p==null?null:p.getTemporaryAttributtes().get(KEY);return v instanceof View?(View)v:null;}
 static boolean current(Player p,View v){if(v==null||view(p)!=v||!Native950Farming.inReach(p,v.object)||!v.origin.matches(p)||v.channel!=p.getRealChannel()||v.controller!=p.getControlerManager().getControler()||!Native950InventionScreens.isOpen(p,FACE)||!Native950Farming.same(v.plot,Native950Farming.plot(p,v.object))||!Arrays.equals(v.garden,Native950FeatureState.stored(p).get(192)))return false;
  if(v.crop!=null){if(!v.inventory.same(Native950Skilling.containers(p).inventorySnapshot()))return false;for(int i=0;i<28;i++)if(v.identities[i]!=p.getInventory().getItem(i))return false;}return true;
 }
 public static void configure(Player p,WorldObject o){open(p,o,null);}
 static boolean plant(Player p,WorldObject o,Native950Farming.Crop crop){if(crop==null||!p.getInventory().containsItem(crop.planted(),1)){p.sendMessage("You need a seed to plant this patch.");return true;}open(p,o,crop);return true;}
 static void open(Player p,WorldObject o,Native950Farming.Crop crop){Native950FarmingGarden.State s=Native950FarmingGarden.state(p);if(!Native950Farming.inReach(p,o)||s==null||!s.joined||s.power==0||Native950Farming.family(o.getId())!=Native950FarmingPatches.HERB)return;Native950Farming.Plot plot=Native950Farming.plot(p,o);if(plot.seedId!=0||!plot.cleared||plot.weeds()!=0)return;
  verify();close(p);Native950DivinationOutfitTeleports.close(p);p.getDialogueManager().finishDialogue();p.getActionManager().forceStop();p.resetWalkSteps();p.setRouteEvent(null);Native950InventionScreens.openCentral(p,FACE,512,250);View v=new View(p,o,crop);p.getTemporaryAttributtes().put(KEY,v);for(int c:BUTTONS)send(p,Native950Packets.interfaceEvents(FACE,c,-1,-1,1));send(p,Native950Packets.interfaceEvents(FACE,18,-1,-1,2));render(p,v);
 }
 static boolean available(Player p,View v,int row){Native950FarmingGarden.State s=Native950FarmingGarden.state(p);return s!=null&&s.joined&&(row==5?v.crop==null:row>=0&&row<=s.power&&(v.crop==null||p.getInventory().containsItem(v.crop.planted(),Native950FarmingGarden.SEED_COUNTS[row])));}
 static void render(Player p,View v){Native950FarmingGarden.State s=Native950FarmingGarden.state(p);if(s==null)return;Object[] args=new Object[23];int count=v.crop==null?6:5,mask=0;args[0]=count;args[2]=v.crop==null?"Default number of seeds to plant:":"Number of seeds to plant:";
  for(int row=0;row<10;row++){String label=row<count?LABELS[row]:"",tip="";if(row<count&&!available(p,v,row)){mask|=1<<(row+1);tip=row>s.power?"Unlock this Plant Power tier at Sydekix's Shop of Balance.":"You do not have enough seeds.";}args[3+2*row]=label;args[4+2*row]=tip;}args[1]=mask;send(p,Native950Packets.runClientScript(10890,args));send(p,Native950Packets.runClientScript(10893,1));
 }
 public static boolean handle(Player p,Native950Actions.DialogueClickAction a){View v=view(p);if(a.interfaceId()!=FACE||v==null)return false;if(!current(p,v)){close(p);return true;}if(v.busy||a.slot()!=-1)return true;int row=-1;for(int i=0;i<BUTTONS.length;i++)if(a.componentId()==BUTTONS[i])row=i;if(!available(p,v,row))return true;
  if(!p.getControlerManager().processButtonClick(FACE,a.componentId(),-1,-1,PacketRepository.ACTION_BUTTON1_PACKET)||!current(p,v)||!available(p,v,row))return true;v.busy=true;
  if(v.crop!=null){close(p);Native950Farming.plantTier(p,v.object,v.crop.planted(),row);return true;}
  Native950FarmingGarden.State s=Native950FarmingGarden.state(p);s.ask=row==5;if(row<5)s.selected=row;try{Native950FeatureState.put(p,192,Native950FarmingGarden.encode(s));}catch(IllegalArgumentException full){v.busy=false;return true;}close(p);p.sendMessage(row==5?"You will be asked how many seeds to plant each time you attempt to plant a seed.":"You will now plant "+Native950FarmingGarden.SEED_COUNTS[row]+(row==0?" seed":" seeds")+" by default.");return true;
 }
 public static boolean handle(Player p,Native950Actions.InterfaceAction a){if(a.interfaceId()!=FACE||view(p)==null)return false;if(!current(p,view(p))){close(p);return true;}if(a.componentId()==18&&a.option()==1&&a.slot()==-1&&a.itemId()==-1)close(p);return true;}
 public static boolean closeModal(Player p){View v=view(p);if(v==null)return false;if(System.nanoTime()-v.opened>800000000L)close(p);return true;}
 public static void close(Player p){if(view(p)==null)return;p.getTemporaryAttributtes().remove(KEY);send(p,Native950Packets.runClientScript(10893,0));Native950InventionScreens.closeCentral(p,FACE);}
 public static void tick(Player p){View v=view(p);if(v==null)return;if(!current(p,v)){close(p);return;}if(v.settle>0&&--v.settle==0)render(p,v);}
 static void send(Player p,Native950Packets.Packet packet){Native950InventionScreens.send(p,packet);}
 public static void verify(){Native950QuestPinFile.verify("/native950/farming-plant-power-ui-950.properties");}
}
