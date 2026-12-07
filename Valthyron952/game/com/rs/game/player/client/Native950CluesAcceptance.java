package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.item.floor.FloorItem;import com.rs.game.npc.NPC;import com.rs.game.player.controllers.Controller;import com.rs.game.route.RouteFinder;import com.rs.game.route.strategy.*;import com.rs.game.tasks.WorldTasksManager;import io.netty.buffer.*;import java.io.*;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Read-only current cache, actual targets, native encrypted clue/casket controls, isolated save bytes. */
public final class Native950CluesAcceptance {
 static int checks;static void require(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 public static void main(String[]a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{check();return null;}).get(240,TimeUnit.SECONDS);System.out.println("PASS easy clues: "+checks+" checks;194 current cache pins; six real targets, encrypted Read/check/Dig/NPC/search/box/destroy/open, saved3-5-step trail and casket rewards, exhaustive known reward rows, atomic refusals, wiki drop-table easy-clue sources at 1/128 (Goblin, Goblin (Lumbridge), Man) and encrypted private pickup. No player files written.");}
 static void tick(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){WorldTasksManager.processTasks();f.run(1);}}
 static void at(Native950ProductionUiAcceptance.Fixture f,WorldTile t){f.input.walking();f.player.getActionManager().forceStop();f.player.resetWalkSteps();f.player.unlock();f.player.setNextWorldTile(null);f.player.setLocation(t);World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();tick(f,3);}
 static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getControlerManager().forceStop();at(f,new WorldTile(3217,3258,0));f.clear();Native950FeatureState.put(f.player,14,null);}
 static void button(Native950ProductionUiAcceptance.Fixture f,int id,int op){int h=1473<<16|5,slot=f.slot(id);int[] codes={18,122,89,49,66};ByteBuf b=Unpooled.buffer(10);b.writeByte((codes[op-1]+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(slot);f.send(b);}
 static void talk(Native950ProductionUiAcceptance.Fixture f,NPC n){ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);tick(f,3);}
 static void approach(Native950ProductionUiAcceptance.Fixture f,WorldObject o){for(int dx=-2;dx<o.getDefinitions().sizeX+2;dx++)for(int dy=-2;dy<o.getDefinitions().sizeY+2;dy++){WorldTile t=o.transform(dx,dy,0);if(!World.isFloorFree(t.getPlane(),t.getX(),t.getY()))continue;int r=RouteFinder.findRoute(0,t.getX(),t.getY(),t.getPlane(),1,new ObjectStrategy(o),false);if(r==0&&!RouteFinder.lastIsAlternative()){at(f,t);return;}}throw new AssertionError("Blocked clue object "+o);}
 static NPC npc(int index){Native950Clues.Step step=Native950Clues.STEPS[index];World.getRegion(step.tile().getRegionId(),true);Native950Clues.populateRegion(step.tile().getRegionId());for(NPC n:World.getNPCs())if(n!=null&&n.getId()==step.target&&n.withinDistance(step.tile(),18))return n;throw new AssertionError("Missing clue NPC");}
 static void npcApproach(Native950ProductionUiAcceptance.Fixture f,NPC n){for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){WorldTile t=n.transform(dx,dy,0);if(!World.isFloorFree(t.getPlane(),t.getX(),t.getY()))continue;int r=RouteFinder.findRoute(0,t.getX(),t.getY(),t.getPlane(),1,new EntityStrategy(n),false);if(r==0&&!RouteFinder.lastIsAlternative()){at(f,t);return;}}throw new AssertionError("No NPC approach");}
 static void solve(Native950ProductionUiAcceptance.Fixture f,Native950NpcView view){Native950Clues.State s=Native950Clues.read(f.player);Native950Clues.Step step=Native950Clues.STEPS[s.index];int old=s.done,id=step.item;
  if(step.kind==Native950Clues.NPC_STEP){NPC n=npc(s.index);npcApproach(f,n);view.synchronize(f.player,f.channel,15,true);f.drain();talk(f,n);}
  else if(step.kind==Native950Clues.SEARCH){World.getRegion(step.tile().getRegionId(),true);WorldObject o=World.getObjectWithSlot(step.tile(),2);require(o!=null&&(o.getId()==step.target||o.getId()==135602),"Current search object missing");approach(f,o);f.object(o,o.getId()==135602?2:1);tick(f,4);}
  else{at(f,step.tile());button(f,id,2);require(Native950Clues.read(f.player).done==old,"Dig completed instantly");tick(f,5);}
  s=Native950Clues.read(f.player);require(s.phase==0||s.done==old+1,"Clue target failed "+id);require(f.amount(id)==0,"Old clue retained");if(s.phase==2){require(f.amount(19005)==1,"Dig omitted scroll box");button(f,19005,1);tick(f,2);require(Native950Clues.read(f.player).phase==1&&f.amount(19005)==0,"Scroll box not atomic");}
 }
 static void seed(Native950ProductionUiAcceptance.Fixture f,int index,int done){Native950Clues.State s=new Native950Clues.State();s.phase=1;s.index=index;s.total=3;s.done=done;Native950FeatureState.put(f.player,14,Native950Clues.encode(s));f.give(s.item(),1);tick(f,2);}
 static void save(Native950ProductionUiAcceptance.Fixture f)throws Exception{Native950FeatureState.put(f.player,40002,new byte[]{1,4});byte[] old=Native950FeatureState.stored(f.player).get(14);ByteArrayOutputStream b=new ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new DataOutputStream(b));Native950FeatureState.EMPTY.restore(f.player);Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(b.toByteArray()))).restore(f.player);f.drain();require(Arrays.equals(old,Native950FeatureState.stored(f.player).get(14))&&Arrays.equals(new byte[]{1,4},Native950FeatureState.stored(f.player).get(40002)),"Clue/reward checkpoint lost state");}
 static void check()throws Exception{Native950Clues.verifyCacheBindings();require(Native950ClueAssets.PINS.size()==194,"Pin count");
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field vf=Native950Interactions.class.getDeclaredField("npcView");vf.setAccessible(true);vf.set(f.input,view);Native950GroundItemsView ground=new Native950GroundItemsView(Thread.currentThread(),p->f.channel.write(p));f.input.attachGroundItems(ground);
   try{
    // A genuine sealed scroll follows the public encrypted native entry, persists between steps, then opens once.
    f.give(42006,2);tick(f,2);button(f,42006,1);tick(f,2);Native950Clues.State s=Native950Clues.read(f.player);require(s.phase==1&&s.total>=3&&s.total<=5&&f.amount(42006)==1,"Sealed route/length failed");int total=s.total;button(f,42006,1);tick(f,2);require(f.amount(42006)==1,"Second active trail started");
    for(int i=0;i<total;i++){s=Native950Clues.read(f.player);button(f,s.item(),1);tick(f,1);require(f.player.getNative950Dialogues().interfaceId()==1186,"Clue text did not open");f.response(1186,8);f.response(1188,13);save(f);solve(f,view);}
    s=Native950Clues.read(f.player);require(s.phase==0&&s.completed==1&&s.caskets.size()==1&&f.amount(42001)==1,"Final casket missing");Item[] expected=s.caskets.get(0);save(f);button(f,42001,1);tick(f,2);require(f.amount(42001)==0&&Native950Clues.read(f.player).caskets.isEmpty(),"Casket not consumed with saved rewards");for(Item reward:expected)require(f.amount(reward.getId())>=reward.getAmount(),"Saved reward absent "+reward.getId());
    // Every catalogue target is reached independently; the Duke chest also works in its opened form.
    for(int i=0;i<6;i++){reset(f);seed(f,i,0);solve(f,view);require(Native950Clues.read(f.player).done==1,"Catalogue progress "+i);}
    reset(f);seed(f,3,0);Native950Clues.Step chest=Native950Clues.STEPS[3];WorldObject closed=World.getObjectWithSlot(chest.tile(),2);WorldObject opened=new WorldObject(135602,10,closed.getRotation(),closed);World.spawnObject(opened);try{solve(f,view);}finally{World.spawnObject(closed);}
    // Dig refusal/cancellation preserves clue and progress; missing exact landmark is not a reward location.
    reset(f);seed(f,5,0);button(f,3510,2);tick(f,4);require(Native950Clues.read(f.player).done==0,"Wrong tile dug clue");at(f,Native950Clues.STEPS[5].tile());button(f,3510,2);f.input.walking();tick(f,5);require(f.amount(3510)==1&&Native950Clues.read(f.player).done==0,"Cancelled dig completed");WorldTile mt=new WorldTile(2459,3504,0);WorldObject mushroom=World.getObjectWithSlot(mt,2);World.removeObject(mushroom);try{button(f,3510,2);tick(f,4);require(f.amount(3510)==1,"Missing dig landmark completed");}finally{World.spawnObject(mushroom);}
    // An orphaned step scroll (no trail state) is adopted on Read, then solves like a sealed start.
    reset(f);f.give(2677,1);tick(f,2);require(Native950Clues.read(f.player).phase==0,"Orphan had a trail");button(f,2677,1);tick(f,1);s=Native950Clues.read(f.player);require(s.phase==1&&s.index==3&&s.total>=3&&s.total<=5&&f.amount(2677)==1&&f.player.getNative950Dialogues().interfaceId()==1186,"Orphaned easy clue was not adopted");f.response(1186,8);f.response(1188,18);solve(f,view);require(Native950Clues.read(f.player).done==1,"Adopted clue did not solve");
    // Destroy clears only the active trail. The next sealed scroll can start; cancelled/stale confirms cannot delete.
    // r6 systemsui: Destroy is answered on the shared confirm-destroy box 1183 (No = 8, Yes = 7, opcode 101), as retail does.
    reset(f);seed(f,0,1);button(f,2681,5);f.response(1183,8);require(f.amount(2681)==1&&Native950Clues.read(f.player).phase==1,"Keep destroyed clue");button(f,2681,5);f.input.walking();f.response(1183,7);require(f.amount(2681)==1,"Stale destroy consumed clue");button(f,2681,5);f.response(1183,7);tick(f,1);require(f.amount(2681)==0&&Native950Clues.read(f.player).phase==0,"Destroy left active ownership");f.give(42006,1);tick(f,2);button(f,42006,1);tick(f,1);require(Native950Clues.read(f.player).phase==1,"New trail after destruction failed");
    // Every published supported reward row is delivered by encrypted casket opening, including reciprocal notes.
    for(Native950ClueRewards.Row row:Native950ClueRewards.ROWS){reset(f);Native950Clues.State rewardState=new Native950Clues.State();rewardState.completed=1;rewardState.caskets.add(new Item[]{new Item(row.id,row.max),new Item(995,5000)});Native950FeatureState.put(f.player,14,Native950Clues.encode(rewardState));f.give(42001,1);Item metadata=new Item(1205,1,7);f.player.getInventory().items.set(27,metadata);tick(f,2);button(f,42001,1);tick(f,2);require(f.amount(row.id)==row.max+(row.id==995?5000:0)&&f.amount(42001)==0,"Reward row not delivered "+row.id);require(f.player.getInventory().getItem(27)==metadata&&metadata.getCharges()==7,"Casket altered unrelated metadata");}
    failures(f);rewardEdges(f);drop(f,ground);
   }finally{f.player.getControlerManager().forceStop();view.close();for(NPC n:new ArrayList<NPC>(World.getNPCs()))if(n!=null){Native950World.getInstance().removeAuthoredNpc(n);World.removeNative950Npc(n);}}
  }
 }
 static void rewardSetup(Native950ProductionUiAcceptance.Fixture f){reset(f);Native950Clues.State s=new Native950Clues.State();s.completed=1;s.caskets.add(new Item[]{new Item(995,5000),new Item(556,150)});Native950FeatureState.put(f.player,14,Native950Clues.encode(s));f.give(42001,1);tick(f,2);}
 static void failures(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  rewardSetup(f);f.give(1511,18);tick(f,2);byte[] old=Native950FeatureState.stored(f.player).get(14);button(f,42001,1);tick(f,2);require(f.amount(42001)==1&&f.amount(995)==0&&Arrays.equals(old,Native950FeatureState.stored(f.player).get(14)),"Ten-space refusal lost reward");
  for(int mode=0;mode<4;mode++){rewardSetup(f);final int m=mode;old=Native950FeatureState.stored(f.player).get(14);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(m==0)return false;if(m==1)f.player.lock();if(m==2)f.player.getInventory().items.set(f.slot(42001),new Item(42001));return true;}public boolean canAddInventoryItem(int id,int n){return m!=3;}});button(f,42001,1);tick(f,2);require(f.amount(42001)==1&&f.amount(995)==0&&Arrays.equals(old,Native950FeatureState.stored(f.player).get(14)),"Callback refusal/mutation duplicated casket mode"+mode);f.player.getControlerManager().forceStop();}
  rewardSetup(f);f.give(995,Integer.MAX_VALUE);tick(f,2);old=Native950FeatureState.stored(f.player).get(14);button(f,42001,1);tick(f,1);require(f.amount(42001)==1&&f.amount(995)==Integer.MAX_VALUE&&Arrays.equals(old,Native950FeatureState.stored(f.player).get(14)),"Reward stack overflow consumed casket");
  rewardSetup(f);Item special=new Item(42001,1,1);f.player.getInventory().items.set(f.slot(42001),special);tick(f,2);button(f,42001,1);require(f.player.getInventory().getItem(f.slot(42001))==special&&f.amount(995)==0,"Casket source metadata lost");
  reset(f);f.give(42001,1);tick(f,2);button(f,42001,1);require(f.amount(42001)==1,"Unowned casket minted rewards");
  for(byte[] bad:new byte[][]{{1},{2,0,-1,0,0,0,0,0,0,0,0},{1,0,-1,0,0,0,0,0,0,0,1,2,0,0,0,1,0,0,0,1}}){boolean refused=false;try{Native950Clues.validateSaved(bad);}catch(IOException e){refused=true;}require(refused,"Bad economic state accepted");}
 }
 static void rewardEdges(Native950ProductionUiAcceptance.Fixture f)throws Exception {
  // Saved caskets remain FIFO even when one is destroyed and others share the same item stack.
  rewardSetup(f);Native950Clues.State s=Native950Clues.read(f.player);s.completed=2;
  s.caskets.add(new Item[]{new Item(995,2500),new Item(554,150)});
  Native950FeatureState.put(f.player,14,Native950Clues.encode(s));f.give(42001,1);save(f);
  button(f,42001,5);f.response(1183,7);tick(f,2);
  require(f.amount(42001)==1&&Native950Clues.read(f.player).caskets.size()==1&&f.amount(995)==0,"Destroy did not remove exactly first saved reward");
  save(f);button(f,42001,1);tick(f,2);
  require(f.amount(42001)==0&&f.amount(995)==2500&&f.amount(554)==150&&f.amount(556)==0,"Casket FIFO changed after save/destroy");
  require(Native950Clues.read(f.player).completed==2,"Opening rewrote completed trail counter");
  rewardSetup(f);f.give(42001,1);byte[] old=Native950FeatureState.stored(f.player).get(14);tick(f,2);button(f,42001,1);tick(f,1);
  require(f.amount(42001)==2&&f.amount(995)==0&&Arrays.equals(old,Native950FeatureState.stored(f.player).get(14)),"Surplus physical casket minted saved rewards");
  // The cap is shared with banked biscuits and is recomputed when a saved casket is finally opened.
  for(int owned:new int[]{0,198,200,205}) {
   reset(f);s=new Native950Clues.State();s.completed=1;s.caskets.add(new Item[]{new Item(19467,5),new Item(995,5000)});
   Native950FeatureState.put(f.player,14,Native950Clues.encode(s));f.give(42001,1);
   Item[][] previous=f.player.getBank().bankTabs;f.player.getBank().bankTabs=new Item[][]{owned==0?new Item[0]:new Item[]{new Item(19467,owned)}};
   try{save(f);button(f,42001,1);tick(f,2);int keep=Math.min(5,Math.max(0,200-owned));require(f.amount(19467)==keep&&f.amount(10476)==5-keep&&f.amount(42001)==0,"Saved biscuit conversion ignored bank cap "+owned);}finally{f.player.getBank().bankTabs=previous;}
  }
  // A full reward queue refuses the final step without consuming the active clue.
  reset(f);seed(f,0,2);s=Native950Clues.read(f.player);
  for(int i=0;i<Native950Clues.MAX_CASKETS;i++)s.caskets.add(new Item[]{new Item(995,5000),new Item(556,150)});
  s.completed=128;Native950FeatureState.put(f.player,14,Native950Clues.encode(s));old=Native950FeatureState.stored(f.player).get(14);save(f);
  require(!Native950Clues.complete(f.player,()->true,b->0)&&f.amount(2681)==1&&Arrays.equals(old,Native950FeatureState.stored(f.player).get(14)),"Full reward queue lost final clue");
  // Controller callbacks can replace the controller; the staged operation must retain its original context.
  rewardSetup(f);old=Native950FeatureState.stored(f.player).get(14);
  f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getControlerManager().forceStop();return true;}});
  button(f,42001,1);tick(f,2);
  require(f.amount(42001)==1&&f.amount(995)==0&&Arrays.equals(old,Native950FeatureState.stored(f.player).get(14)),"Changed controller committed saved casket");
  // A callback that changes banked biscuits must not let the original grant exceed the cap.
  reset(f);s=new Native950Clues.State();s.completed=1;s.caskets.add(new Item[]{new Item(19467,5),new Item(995,5000)});
  Native950FeatureState.put(f.player,14,Native950Clues.encode(s));f.give(42001,1);tick(f,2);old=Native950FeatureState.stored(f.player).get(14);
  Item[][] previous=f.player.getBank().bankTabs;f.player.getBank().bankTabs=new Item[][]{new Item[0]};
  try{f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){f.player.getBank().bankTabs[0]=new Item[]{new Item(19467,200)};return true;}});
   button(f,42001,1);tick(f,2);require(f.amount(42001)==1&&f.amount(19467)==0&&f.amount(995)==0&&Arrays.equals(old,Native950FeatureState.stored(f.player).get(14)),"Changed bank biscuit count committed stale rewards");
  }finally{f.player.getControlerManager().forceStop();f.player.getBank().bankTabs=previous;}
 }
 static void pickup(Native950ProductionUiAcceptance.Fixture f,Native950GroundItemsView ground,FloorItem floor){
  ground.refresh(f.player);f.drain();ByteBuf b=Unpooled.buffer(9);b.writeByte((22+f.clientCipher.getAsInt())&255);b.writeByte(128);b.writeShort(floor.getTile().getX());b.writeShort(floor.getTile().getY());b.writeMedium(floor.getId());f.send(b);tick(f,4);
 }
 static void drop(Native950ProductionUiAcceptance.Fixture f,Native950GroundItemsView ground){
  // r6 drops: every wiki easy-clue source at 1/128 (Goblin, Goblin (Lumbridge), Man pages), not only eight goblin ids.
  for(int id:new int[]{3264,3265,3266,3267,12353,12354,12355,12356,12357,7873,1}) {
   reset(f);NPC n=NPC.createNative950Diagnostic(id,f.player.transform(1,0,0));World.addNative950Npc(n);World.updateEntityRegion(n);
   try{
    require(Native950Clues.onDeath(f.player,n,b->0)==null,"Live Goblin dropped clue "+id);n.setHitpoints(0);
    FloorItem floor=Native950Clues.onDeath(f.player,n,b->{require(b==128,"Goblin rate changed "+id);return 0;});
    require(floor!=null&&floor.getId()==42006&&!floor.isPublicTransferAllowed(),"Goblin clue drop missing/private flag wrong "+id);
    require(Native950Clues.onDeath(f.player,n,b->0)==null,"Repeated death duplicated clue "+id);pickup(f,ground,floor);
    require(f.amount(42006)==1,"Private clue could not be taken "+id);
    // Every non-winning branch is a miss; each death can roll only once, including a prior miss.
    for(int roll=1;roll<128;roll++){n.setHitpoints(1);Native950Clues.worldTick();n.setHitpoints(0);final int value=roll;
     require(Native950Clues.onDeath(f.player,n,b->value)==null,"Nonzero clue roll won "+id+"/"+roll);
     require(Native950Clues.onDeath(f.player,n,b->0)==null,"Missed death rerolled "+id+"/"+roll);
    }
    n.setHitpoints(1);Native950Clues.worldTick();n.setHitpoints(0);f.give(42006,24);
    require(Native950Clues.onDeath(f.player,n,v->{throw new AssertionError("Capped player rolled");})==null&&f.amount(42006)==25,"Soft cap ignored "+id);
   }finally{World.removeNative950Npc(n);Native950Clues.worldTick();}
  }
  reset(f);NPC n=NPC.createNative950Diagnostic(12353,f.player.transform(1,0,0));World.addNative950Npc(n);World.updateEntityRegion(n);FloorItem pending=null;
  Item[][] previous=f.player.getBank().bankTabs;
  try{
   f.player.getBank().bankTabs=new Item[][]{new Item[]{new Item(42006,24)}};n.setHitpoints(0);pending=Native950Clues.onDeath(f.player,n,b->0);require(pending!=null,"24 banked clues prevented25th drop");
   n.setHitpoints(1);Native950Clues.worldTick();n.setHitpoints(0);require(Native950Clues.onDeath(f.player,n,b->{throw new AssertionError("Pending+bank cap rolled");})==null,"Pending clue ignored cap");
   World.removeGroundItem(pending);Native950Clues.worldTick();pending=null;n.setHitpoints(1);Native950Clues.worldTick();n.setHitpoints(0);
   pending=Native950Clues.onDeath(f.player,n,b->0);require(pending!=null,"Removed floor clue continued blocking cap");
  }finally{if(pending!=null)World.removeGroundItem(pending);f.player.getBank().bankTabs=previous;World.removeNative950Npc(n);Native950Clues.worldTick();}
  for(int id:new int[]{41,81,11259}){n=NPC.createNative950Diagnostic(id,f.player.transform(1,0,0));World.addNative950Npc(n);World.updateEntityRegion(n);n.setHitpoints(0);try{require(Native950Clues.onDeath(f.player,n,b->{throw new AssertionError("Unsupported NPC rolled");})==null,"Unpinned NPC dropped clue "+id);}finally{World.removeNative950Npc(n);}}
 }
}
