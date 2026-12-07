package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Real native Fill/Inspect and subsequent stored-resource changes reach the existing hover's count vars. */
public final class Native950OreBoxTooltipAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static int client(Native950QuestTestFixture f,int item){for(Native950OreBoxTooltip.Row r:Native950OreBoxTooltip.ROWS)if(r.item==item){if(!r.bit)return f.varps.getOrDefault(r.variable,-1);VarBitDefinitions d=VarBitDefinitions.getClientVarpBitDefinitions(r.variable);Integer v=f.varps.get(d.baseVar);if(v==null)return -1;return(v>>>d.startBit)&(int)((1L<<(d.endBit-d.startBit+1))-1);}throw new AssertionError(item);}
 static final class Gathering extends Action{public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 100;}public void stop(Player p){}}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{Native950QuestTestFixture f=new Native950QuestTestFixture("ore-hover",new WorldTile(3217,3258,0));try{run(f);f=f.relog("orehover2");f.run(1);check(client(f,436)==100&&client(f,44799)==Integer.MAX_VALUE,"Real saved profile restores tooltip counts on a new channel");check(Native950OreBox.stored(f.player,436)==100,"Publishing never debits saved stock");}finally{f.close();}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native ore-box hover: "+checks+" checks;47 cache count bindings, encrypted Fill/Inspect, bank/debit, two viewers and relog");}
 static void run(Native950QuestTestFixture f)throws Exception{
  f.run(1);check(Native950OreBoxTooltip.ROWS.size()==47,"All current ore and spirit rows");for(Native950OreBoxTooltip.Row r:Native950OreBoxTooltip.ROWS)check(client(f,r.item)==0,"Initial zero published for "+r.item);
  f.player.getInventory().items.set(0,new Item(44779));f.give(436,3);f.give(438,2);f.give(44799,300);f.run(2);f.player.getActionManager().setAction(new Gathering());Action action=f.player.getActionManager().getAction();f.itemOption(0,1);f.run(1);
  check(client(f,436)==3&&client(f,438)==2&&client(f,44799)==300,"Encrypted Fill updates native ore and spirit hover counts");check(f.player.getActionManager().getAction()==action,"Tooltip publication and Fill retain action");
  f.frames.clear();f.itemOption(0,3);f.run(1);check(f.said(Native950Mining.itemName(436))&&f.player.getActionManager().getAction()==action,"Inspect remains genuine non-interrupting chat: "+f.messages());
  for(Native950OreBoxTooltip.Row r:Native950OreBoxTooltip.ROWS)f.player.getOreBoxContents().put(r.item,r.bit?100:Integer.MAX_VALUE);f.run(1);
  for(Native950OreBoxTooltip.Row r:Native950OreBoxTooltip.ROWS)check(client(f,r.item)==(r.bit?100:Integer.MAX_VALUE),"Exact unsigned-safe native count "+r.item);
  f.frames.clear();f.itemOption(0,3);f.run(1);for(String line:f.messages())check(line.length()<=240,"Inspect chunks keep complete words within chat bound");for(Native950OreBoxTooltip.Row r:Native950OreBoxTooltip.ROWS)check(f.said(Native950Mining.itemName(r.item)+" "+(r.bit?100:Integer.MAX_VALUE)),"Inspect retains complete count for "+r.item);
  check(f.player.getVarsManager().getBitValue(43188)==100&&f.player.getVarsManager().getValue(11514)==Integer.MAX_VALUE,"Confirmed copper native bindings43188/11514");
  Set<Integer> bases=new HashSet<>();for(Native950OreBoxTooltip.Row r:Native950OreBoxTooltip.ROWS)bases.add(r.bit?VarBitDefinitions.getClientVarpBitDefinitions(r.variable).baseVar:r.variable);
  f.frames.clear();f.run(5);int duplicate=0;for(Native950QuestTestFixture.Frame frame:f.frames)if(frame.kind==ServerPacket.VARP_LARGE&&bases.contains(((frame.body[0]-128)&255)|((frame.body[1]&255)<<8)))duplicate++;check(duplicate==0,"Stable contents emit no repeated native count frames");
  try(Native950QuestTestFixture other=new Native950QuestTestFixture("oreother",new WorldTile(3218,3258,0),2)){other.run(1);check(client(other,436)==0&&client(other,44799)==0&&client(f,44799)==Integer.MAX_VALUE,"Different players never share tooltip counts");}
  f.player.getOreBoxContents().clear();f.player.getOreBoxContents().put(453,55);f.player.getOreBoxContents().put(44799,10);f.run(1);check(client(f,436)==0&&client(f,59209)==0,"Removing stock clears old tooltip values");
  check(Native950OreBoxStorage.consume(f.player,453,5),"Autoheater resource-debit API succeeds");f.run(1);check(client(f,453)==50,"Stored coal debit refreshes tooltip");
  check(Native950OreBox.consumeSpirits(f.player,44799,2)==2,"Mining stored-spirit debit succeeds");f.run(1);check(client(f,44799)==8,"Mining spirit debit refreshes tooltip");
  check(Native950OreBoxStorage.emptyBank(f.player,44779,false),"Ore-only bank transfer succeeds");f.run(1);check(client(f,453)==0&&client(f,44799)==8,"Bank ore empty preserves spirit hover count");
  f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});check(!Native950OreBoxStorage.consume(f.player,44799,1),"Rejected callback preserves stored spirit");f.run(1);check(client(f,44799)==8,"Rejected transaction does not decrement tooltip");f.player.getControlerManager().removeControlerWithoutCheck();
  f.player.getOreBoxContents().put(436,-3);f.run(1);check(client(f,436)==0&&Native950OreBox.stored(f.player,436)==-3,"Malformed negative runtime count hides without changing custody");
  f.player.getOreBoxContents().clear();f.player.getOreBoxContents().put(436,100);f.player.getOreBoxContents().put(44799,Integer.MAX_VALUE);f.run(1);
 }
}
