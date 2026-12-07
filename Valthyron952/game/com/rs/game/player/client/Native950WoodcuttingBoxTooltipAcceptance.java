package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

/** The existing client hover must receive real shared-box contents via its authored container937. */
public final class Native950WoodcuttingBoxTooltipAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static boolean packet(Native950QuestTestFixture f,int... pairs){int[] ids=new int[30],counts=new int[30];Arrays.fill(ids,-1);for(int i=0;i<pairs.length;i+=2){ids[i/2]=pairs[i];counts[i/2]=pairs[i+1];}byte[] payload=Native950Packets.inventoryFull(937,false,ids,counts).payload();for(Native950QuestTestFixture.Frame x:f.frames)if(x.kind==ServerPacket.UPDATE_INV_FULL&&Arrays.equals(payload,x.body))return true;return false;}
 static int frames(Native950QuestTestFixture f){int n=0;for(Native950QuestTestFixture.Frame x:f.frames)if(x.kind==ServerPacket.UPDATE_INV_FULL&&x.body.length>=2&&((x.body[0]&255)<<8|(x.body[1]&255))==937)n++;return n;}
 static final class Gathering extends Action{public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 100;}public void stop(Player p){}}
 static Native950QuestTestFixture relog(Native950QuestTestFixture f)throws Exception{
  Native950Save base=Native950Skilling.containers(f.player).saveSnapshot(f.player.getUsername(),f.player.getX(),f.player.getY(),f.player.getPlane());Native950Save saved=Native950PlayerBinder.capture(f.player,base,1234);
  java.lang.reflect.Method decode=Native950SaveStore.class.getDeclaredMethod("decode",byte[].class,String.class);decode.setAccessible(true);Native950Save loaded=(Native950Save)decode.invoke(null,Native950SaveStore.encode(saved),saved.username());f.close();
  Native950QuestTestFixture next=new Native950QuestTestFixture("woodhover2",new WorldTile(loaded.x(),loaded.y(),loaded.plane()));Native950Skilling.containers(next.player).restore(loaded);Native950PlayerBinder.restore(next.player,loaded);next.run(1);return next;
 }
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{Native950QuestTestFixture f=new Native950QuestTestFixture("woodhover",new WorldTile(3217,3258,0));try{run(f);f=relog(f);check(packet(f,1511,350,1521,80,54916,Integer.MAX_VALUE),"Real character relog restores merged log and spirit hover quantities");check(Native950WoodcuttingItems.stored(f.player,54895,1511)==350,"Read-only hover retains over-capacity legacy custody");}finally{f.close();}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS native wood-box hover: "+checks+" checks; container937, Fill/Inspect, Grove, notes, spirits, bank, legacy overflow and relog");}
 static void run(Native950QuestTestFixture f)throws Exception{
  f.run(1);check(packet(f),"Empty30-slot native937 published on login");Native950ConstructionFort.state(f.player).built.put("grove",2);f.player.getInventory().items.set(0,new Item(54895));f.give(1511,2);f.give(54916,500);f.run(2);f.frames.clear();f.itemOption(0,1);f.run(1);check(packet(f,1511,2,54916,500),"Encrypted Fill publishes logs and spirits as actual inventory937");f.player.getActionManager().setAction(new Gathering());Action action=f.player.getActionManager().getAction();f.run(1);check(f.player.getActionManager().getAction()==action,"Passive tooltip sync never interrupts actions");
  f.frames.clear();f.itemOption(0,3);f.run(1);check(f.said("Your wood box contains"),"Inspect retains documented chat");
  f.frames.clear();check(Native950WoodcuttingBox.collect(f.player,5073),"Earned Grove nest collection succeeds");f.run(1);check(packet(f,1511,2,5073,1,54916,500),"Newly collected nest appears in native hover");
  f.input.walking();f.give(1512,3);f.run(2);f.frames.clear();f.useItemOnItem(1512,54895);f.run(1);check(packet(f,1511,5,5073,1,54916,500),"Encrypted noted logs refresh same shared hover");
  f.frames.clear();check(Native950WoodcuttingSpirits.receive(f.player,1521,1,null)==2,"Stored spirit funds ordinary log reward");f.run(1);check(packet(f,1511,5,5073,1,54916,499),"Woodcutting spirit debit refreshes hover");
  f.frames.clear();f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});f.give(1511,1);f.run(2);int stock=Native950WoodcuttingItems.stored(f.player,54895,1511);f.itemOption(0,1);f.run(1);check(Native950WoodcuttingItems.stored(f.player,54895,1511)==stock&&frames(f)==0,"Rejected Fill never publishes credited stock");f.player.getControlerManager().removeControlerWithoutCheck();
  f.frames.clear();check(Native950WoodcuttingBox.empty(f.player,54895,true,false),"Bank logs/nests succeeds");f.run(1);check(packet(f,54916,499),"Bank logs/nests clears icons while retaining spirits");
  f.frames.clear();check(Native950WoodcuttingBox.empty(f.player,54895,true,true),"Bank spirits succeeds");f.run(1);check(packet(f),"Final empty clears all30 tooltip slots");
  f.frames.clear();f.run(5);check(frames(f)==0,"Unchanged contents do not spam container frames");
  Native950WoodcuttingItems.restore(f.player,new int[]{-1,1,2,1511,120,54916,Integer.MAX_VALUE});f.frames.clear();f.run(1);check(packet(f,1511,120,54916,Integer.MAX_VALUE),"Maximum spirit count uses native extended quantity encoding");
  try(Native950QuestTestFixture other=new Native950QuestTestFixture("woodother",new WorldTile(3218,3258,0),2)){other.run(1);check(packet(other)&&Native950WoodcuttingItems.stored(other.player,54895,1511)==0,"Shared stock is per player, not global");}
  Map<Integer,Integer> all=new TreeMap<>();for(Native950WoodcuttingTables.Family row:Native950WoodcuttingTables.families())if(!row.is("nobox"))all.put(row.logId,1);/* SKILLS15 woodcutting: chima moss and bloodwood logs are not wood box items */for(int i=54915;i<=54924;i++)all.put(i,1);all.put(58255,1);for(Native950WoodcuttingTables.Nest row:Native950WoodcuttingTables.nestTypes())all.put(row.itemId,1);all.remove(-1);check(all.size()>30,"Legacy-overflow fixture exceeds native capacity");int[] saved=new int[3+all.size()*2],shown=new int[60];saved[0]=-1;saved[1]=1;saved[2]=all.size();int at=3,n=0;for(Map.Entry<Integer,Integer> row:all.entrySet()){saved[at++]=row.getKey();saved[at++]=1;if(n<60){shown[n++]=row.getKey();shown[n++]=1;}}Native950WoodcuttingItems.restore(f.player,saved);f.frames.clear();f.run(1);check(packet(f,shown),"Legacy overflow respects native30-slot display");check(Arrays.equals(saved,Native950WoodcuttingItems.snapshot(f.player)),"Undisplayed legacy rows are never discarded");f.frames.clear();f.itemOption(0,3);f.run(1);for(String line:f.messages())check(line.length()<=240,"Inspect preserves whole entries inside chat bound");for(int id:all.keySet())check(f.said(Native950Production.name(id)),"Inspect includes retained legacy row "+id);
  Native950WoodcuttingItems.restore(f.player,new int[]{54895,1,1511,170,54897,2,1511,180,1521,80});int[] migrated=Native950WoodcuttingItems.snapshot(f.player);int[] withSpirit=Arrays.copyOf(migrated,migrated.length+2);withSpirit[2]++;withSpirit[withSpirit.length-2]=54916;withSpirit[withSpirit.length-1]=Integer.MAX_VALUE;Native950WoodcuttingItems.restore(f.player,withSpirit);f.frames.clear();f.run(1);check(packet(f,1511,350,1521,80,54916,Integer.MAX_VALUE),"Merged old boxes retain full visible quantities");
 }
}
