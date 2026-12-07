package com.rs.game.player.client;
import com.rs.game.WorldObject;import com.rs.game.WorldTile;import com.rs.game.item.Item;import com.rs.game.player.Player;import com.rs.game.player.dialogue.Dialogue;import com.rs.network.protocol.modern950.Native950Packets;import java.util.Arrays;
/** Transcript:Compost bin choices; compact native1211 contents popup and17396 quantity input. */
public final class Native950FarmingBinUi {
 private Native950FarmingBinUi(){}
 static final class Anchor {
  final Player p;final WorldObject object;final WorldTile at;final Object controller;final io.netty.channel.Channel channel;
  Anchor(Player p,WorldObject o){this.p=p;object=new WorldObject(o);at=new WorldTile(p);controller=p.getControlerManager().getControler();channel=p.getRealChannel();}
  boolean current(){return Native950FarmingExtras.ready(p,object)&&at.matches(p)&&controller==p.getControlerManager().getControler()&&channel==p.getRealChannel();}
 }
 static String body(Native950FarmingExtras.State s){return "Your compost bin contains the following processed items:<br>"+s.ready[0]+"x Compost<br>"+s.ready[1]+"x Supercompost<br>"+s.ready[2]+"x Ultracompost<br><br>Your compost bin is processing the following items:<br>"+s.pending[0]+"x Compost<br>"+s.pending[1]+"x Supercompost<br>"+s.pending[2]+"x Ultracompost";}
 public static void contents(Player p,WorldObject o,Native950FarmingExtras.State s){if(!Native950FarmingExtras.ready(p,o)||s==null)return;verify();Native950GatheringPopups.centre(p,body(s));}
 static void warning(Player p,String text,boolean chat){if(chat)p.sendMessage("<col=eb2f2f>"+text+"</col>");Native950GatheringPopups.centre(p,text,true);}
 /** Compact client popups have no server-owned modal or confirmation actors. */
 public static void close(Player p){Dialogue d=p.getDialogueManager().getDialogue();if(d instanceof BinDialogue)d.end();}
 public static void tick(Player p){Dialogue d=p.getDialogueManager().getDialogue();if(d instanceof BinDialogue){BinDialogue b=(BinDialogue)d;if(b.pending&&Native950BankHooks.prompt(p)==null){b.pending=false;if(b.live())b.render(Native950FarmingExtras.read(p));else b.end();}}}
 public static void verify(){Native950QuestPinFile.verify("/native950/farming-bin-ui-950.properties");}
 static void take(Player p,WorldObject o){
  boolean free=Native950FarmingGarden.unlocked(p,Native950FarmingGarden.BUCKETS),space=false;
  for(Item item:p.getInventory().items.getItems())if(item==null||!free&&item.getId()==1925&&Native950Leprechaun.ordinary(item)){space=true;break;}
  if(!space){warning(p,"You do not have enough free space to take compost from a compost bin.",true);return;}
  p.getDialogueManager().startDialogue(new BinDialogue(o,-1,-1));
 }
 static void deposit(Player p,WorldObject o,int slot,int id){p.getDialogueManager().startDialogue(new BinDialogue(o,slot,id));}
 static final class BinDialogue extends Dialogue {
  final WorldObject object;final int slot,id;Anchor anchor;Native950Containers.Snapshot inventory;Item[] identities;byte[] saved;boolean pending;
  BinDialogue(WorldObject o,int slot,int id){object=new WorldObject(o);this.slot=slot;this.id=id;}
  public void start(){Native950FarmingExtras.State s=Native950FarmingExtras.current(player);if(s==null){end();return;}anchor=new Anchor(player,object);inventory=Native950Skilling.containers(player).inventorySnapshot();identities=player.getInventory().items.getItems().clone();saved=Native950FeatureState.stored(player).get(6);render(s);}
  boolean live(){if(anchor==null||!anchor.current()||player.getDialogueManager().getDialogue()!=this||!Arrays.equals(saved,Native950FeatureState.stored(player).get(6))||!inventory.same(Native950Skilling.containers(player).inventorySnapshot()))return false;for(int i=0;i<28;i++)if(identities[i]!=player.getInventory().getItem(i))return false;return slot<0||identities[slot]!=null&&identities[slot].getId()==id&&Native950Leprechaun.ordinary(identities[slot]);}
  void render(Native950FarmingExtras.State s){if(id>0)sendOptionsDialogue("How many items would you like to place in the compost bin?","Choose amount.","Add all.","Add all, and don't ask me again.");else sendOptionsDialogue("What kind of compost would you like to take?","Compost: "+s.ready[0]+" available.","Supercompost: "+s.ready[1]+" available.","Ultracompost: "+s.ready[2]+" available.");}
  void submit(int amount,boolean noAsk){if(!live()){end();return;}Native950FarmingExtras.depositItems(player,object,slot,id,amount,noAsk,this::live);end();}
  public void run(int face,int component){if(face!=1188||component<8||component>18||(component-8)%5!=0)return;if(!live()){end();return;}if(pending){if(Native950BankHooks.prompt(player)!=null)return;pending=false;}int row=(component-8)/5;if(id<0){Native950FarmingExtras.collect(player,object,row,Integer.MAX_VALUE,this::live);end();return;}if(row>0){submit(Integer.MAX_VALUE,row==2);return;}pending=true;Native950BankHooks.prompt(player,Native950BankHooks.Kind.FARMING_BIN,"How many items would you like to place in the compost bin?",n->{if(!pending)return;pending=false;submit(n,false);});}
  public void finish(){pending=false;Native950BankHooks.cancelQuantityFor(player,Native950BankHooks.Kind.FARMING_BIN);}
 }
}
