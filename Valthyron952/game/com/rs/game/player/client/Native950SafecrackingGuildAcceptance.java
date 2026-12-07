package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.game.player.*;import com.rs.game.player.controllers.Controller;import com.rs.network.protocol.modern950.Native950Packets;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;import io.netty.channel.*;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Real encrypted trainer, bag metadata and fence transactions, including real saved-character roundtrips. */
public final class Native950SafecrackingGuildAcceptance {
 static int checks,inputs;static NPC trainer,robin,derek;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static Native950Safecracking.State state(Native950QuestTestFixture f){return Native950Safecracking.state(f.player);}
 static NPC npc(int id,int x,int y){NPC n=NPC.createNative950Diagnostic(id,new WorldTile(x,y,0));Native950World.getInstance().addAuthoredNpc(n,null,0);return n;}
 public static void main(String[]a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS Safe guild: "+checks+" checks / "+inputs+" encrypted inputs; trainer/reclaim/fence/typed native bag tooltip and saved quote custody");System.exit(0);}
 static void talk(Native950QuestTestFixture f,NPC n,int op){f.approachNpc(n);f.npcClick(n,op);f.run(2);}
 static void end(Native950QuestTestFixture f){for(int i=0;i<20&&f.dialogue()!=-1&&f.dialogue()!=1188;i++)f.cont();}
 static void tutorial(Native950QuestTestFixture f){talk(f,trainer,1);check(f.dialogue()==1184,"Trainer real NPC dialogue");f.cont();check(f.dialogue()==1188,"Trainer transcript menu");f.choose(1);end(f);}
 static void reset(Native950QuestTestFixture f){f.player.getControlerManager().removeControlerWithoutCheck();f.player.getDialogueManager().finishDialogue();f.clearInventory();f.player.getBank().bankTabs=new Item[1][0];f.player.setMoneyPouchValue(0);Native950FeatureState.put(f.player,204,null);Native950QuestProgress.set(f.player,282,40,0);f.level(Skills.THIEVING,99);Native950SafecrackingGuild.rolls=n->0;}
 static void stocked(Native950QuestTestFixture f,int tier,int loot,int points){reset(f);Native950Safecracking.State s=state(f);s.trained=true;s.tier=tier;s.loot=loot;s.points=points;Native950Safecracking.save(f.player,s);f.give(42611+tier,1);Native950SafecrackingGuild.publish(f.player);}
 static void run()throws Exception{Native950SafecrackingGuild.verify();check(Native950Cities.isAuthoredRow(11280,4761,5776,0),"Verified guild Robin placement is reachable without diagnostic spawning");check(Native950Cities.isAuthoredRow(11295,4772,5799,0)&&Native950Cities.isAuthoredRow(11298,4746,5787,0),"Trainer and reward trader existing guild rows retained");trainer=npc(11295,4772,5799);robin=npc(11280,4761,5776);derek=npc(11298,4746,5787);Native950QuestTestFixture f=new Native950QuestTestFixture("safe-guild-a",new WorldTile(4771,5799,0));try{
  reset(f);Native950QuestProgress.set(f.player,282,0,0);tutorial(f);check(!state(f).trained&&f.amount(42611)==0&&f.amount(5560)==0,"Quest gate gives no equipment");
  Native950QuestProgress.set(f.player,282,40,0);f.give(1351,27);tutorial(f);check(!state(f).trained&&f.amount(42611)==0,"Only one free slot cannot lose half the equipment");
  f.clearInventory();check(Native950Safecracking.guild(f.player),"actual guild completion");check(Native950Skilling.containers(f.player).canReceiveItems(new Item[]{new Item(42611,1),new Item(5560,1)}),"starter receipt preflight");tutorial(f);check(state(f).trained&&f.amount(42611)==1&&f.amount(5560)==1,"Earned first lesson grants both items once");
  check(f.dialogue()==1188,"Follow-up is actual four-question menu");check(Native950SafecrackingGuild.projection(f.player.getInventory().getItem(f.slot(42611)))==0,"New bag has native0-percent projection");
  check(Arrays.equals(Native950ItemVariables.of(f.player.getInventory().getItem(f.slot(42611))),new int[]{1,0}),"Actual item-domain base1 zero");
  f.player.getDialogueManager().finishDialogue();talk(f,trainer,1);f.cont();check(f.dialogue()==1188,"Subsequent menu");check(f.text(1188,7)==null||!f.text(1188,7).contains("lost"),"Owned bag is not reclaim option");f.choose(2);check(f.amount(42611)==1&&f.amount(5560)==1,"No repeat free grant");
  Native950Safecracking.State s=state(f);s.tier=3;s.loot=200;Native950Safecracking.save(f.player,s);f.clearInventory();talk(f,trainer,1);f.cont();f.choose(2);end(f);check(f.amount(42614)==1&&f.amount(5560)==0&&state(f).loot==0,"Lost highest-tier bag reclaimed free, contents discarded, no second scope");
  Item banked=f.player.getInventory().getItem(f.slot(42614));f.clearInventory();f.player.getBank().bankTabs=new Item[][]{{banked}};check(!Native950SafecrackingGuild.grant(new Native950SafecrackingGuild.Anchor(f.player,trainer),true),"Bank-owned bag blocks duplicate reclaim");
  f.player.getBank().bankTabs=new Item[1][0];f.give(1351,28);talk(f,trainer,1);f.cont();f.choose(2);end(f);check(state(f).trained&&f.amount(42614)==0,"Full reclaim preserves unlocked tier");
  // Actual controller refusals and changes before the one atomic grant.
  for(int mode=0;mode<4;mode++){reset(f);final int m=mode;f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(m==0)return false;if(m==1)Native950FeatureState.put(player,65000,new byte[]{7});if(m==2)player.getDialogueManager().finishDialogue();if(m==3)player.setLocation(player.transform(1,0,0));return true;}});tutorial(f);check(!state(f).trained&&f.amount(42611)==0&&f.amount(5560)==0,"Atomic trainer callback refusal "+mode);}
  reset(f);talk(f,robin,3);end(f);check(!state(f).trained&&f.player.getMoneyPouchValue()==0,"Fence requires learned bag");
  for(int tier=0;tier<4;tier++)for(boolean full:new boolean[]{false,true}){
   int units=full?Native950Safecracking.capacity(tier):3;stocked(f,tier,units,0);Item i=f.player.getInventory().getItem(f.slot(42611+tier));check(Native950SafecrackingGuild.projection(i)==units,"Projected actual bag units "+tier);
   check(Arrays.equals(Native950ItemVariables.of(i),new int[]{1,units}),"Native tooltip's three10-bit slices sum to current loot");
   double xp=f.player.getSkills().getXp(Skills.THIEVING);int[] row=Native950SafecrackingGuild.REWARDS[tier];talk(f,robin,3);end(f);
   int capacity=Native950Safecracking.capacity(tier),expectedXp=row[0]*units/capacity,expectedGp=row[2]*units/capacity,expectedPoints=Math.max(1,row[4]*units/capacity);
   check(state(f).loot==0&&state(f).points==expectedPoints&&state(f).quoteLoot==0,"Whole successful quote consumed once "+tier+"/"+full);
   check(f.player.getMoneyPouchValue()==expectedGp&&Math.abs(f.player.getSkills().getXp(Skills.THIEVING)-xp-expectedXp)<.001,"Proportional documented lower range "+tier+"/"+full);
   check(Native950SafecrackingGuild.projection(i)==0,"Native tooltip empties after cash-in");talk(f,robin,3);end(f);check(f.player.getMoneyPouchValue()==expectedGp&&state(f).points==expectedPoints,"Repeat fence pays nothing");
  }
  stocked(f,0,50,60000);talk(f,robin,3);end(f);check(state(f).loot==50&&f.player.getMoneyPouchValue()==0,"Full pilfer cap retains bag");
  stocked(f,0,50,59999);talk(f,robin,3);end(f);check(state(f).loot==50&&state(f).quotePoints==63,"Near cap preserves entire earned reward");
  // A full money pouch overflows to the backpack; refusal persists the same quote through logout.
  stocked(f,3,500,0);f.player.setMoneyPouchValue(Native950MoneyPouch.LIMIT);f.give(1351,27);Native950SafecrackingGuild.rolls=n->n-1;talk(f,robin,3);end(f);
  check(state(f).loot==500&&state(f).quoteCoins==393250&&state(f).quotePoints==757,"Full backpack retains deterministic pending full quote");
  byte[] saved=Native950FeatureState.stored(f.player).get(204);inputs+=f.inputs;f=f.relog("safe-guild-b");check(Arrays.equals(saved,Native950FeatureState.stored(f.player).get(204)),"Pending fence quote real save roundtrip");
  Native950SafecrackingGuild.rolls=n->{throw new AssertionError("A refused reward was rerolled");};f.player.getInventory().items.set(f.slot(1351),null);talk(f,robin,3);end(f);
  check(state(f).loot==0&&state(f).points==757&&f.amount(995)==393250&&f.player.getMoneyPouchValue()==Native950MoneyPouch.LIMIT,"Exact persisted quote retries into overflow coins");
  // Earn the500 upgrade, then exchange it through the existing original1594 shop.
  stocked(f,0,50,0);for(int k=0;k<8;k++){if(k>0){s=state(f);s.loot=50;Native950Safecracking.save(f.player,s);Native950SafecrackingGuild.publish(f.player);}talk(f,robin,3);end(f);}check(state(f).points==504,"Fence income reaches first reward cost");
  talk(f,derek,4);f.run(4);f.button(1594,22,1,0,-1);f.run(1);f.button(1594,58,1,-1,-1);f.run(1);check(state(f).tier==1&&state(f).points==4&&f.amount(42612)==1&&f.amount(42611)==0,"Earned points buy real native upgrade with typed bag tier="+state(f).tier+" points="+state(f).points+" pending="+(Native950SafecrackingShop.view(f.player)==null?-99:Native950SafecrackingShop.view(f.player).pending)+" status="+Native950SafecrackingShop.status(f.player,0)+" msgs="+f.messages());Native950SafecrackingShop.close(f.player);
  callbacks(f);metadata(f);destroy(f);earnedLoot(f);
  // Legacy v1 decodes unchanged and migrates only on a write.
  stocked(f,1,0,4);
  s=state(f);byte[] v1=Arrays.copyOf(s.encode(),111);v1[0]=1;Native950FeatureState.put(f.player,204,v1);check(state(f).valid&&state(f).tier==1&&state(f).points==4,"Exact v1 migration");Native950Safecracking.save(f.player,state(f));check(Native950FeatureState.stored(f.player).get(204).length==131,"Version2 bounded quote extension");
  byte[] future={3,7};Native950FeatureState.put(f.player,204,future);talk(f,trainer,1);end(f);talk(f,robin,3);end(f);check(Arrays.equals(future,Native950FeatureState.stored(f.player).get(204)),"Future save unchanged at both actors");
 }finally{inputs+=f.inputs;f.close();}}
 static void callbacks(Native950QuestTestFixture f){
  for(int mode=0;mode<8;mode++){
   stocked(f,0,50,0);f.give(1351,1);final int m=mode;final Item original=Native950SafecrackingGuild.held(f.player,0);
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean processMoneyPouch(){
    if(m==0)return false;if(m==1)player.getDialogueManager().finishDialogue();
    if(m==2)player.setLocation(player.transform(1,0,0));if(m==3)Native950FeatureState.put(player,65000,new byte[]{8});
    if(m==4){int slot=player.getInventory().items.lookupSlot(42611);player.getInventory().items.set(slot,Native950ItemState.copy(original));}
    if(m==5){int slot=player.getInventory().items.lookupSlot(1351);player.getInventory().items.set(slot,new Item(1351,1));}
    if(m==6)Native950SafecrackingGuild.stamp(original,1);
    if(m==7)check(!Native950SafecrackingGuild.fence(new Native950SafecrackingGuild.Anchor(player,robin)),"Recursive cash-in refused");return true;
   }});
   talk(f,robin,3);end(f);check(state(f).loot==(mode==7?0:50)&&state(f).points==(mode==7?63:0),"Fence callback preserves/commits once "+mode);
   check(f.player.getMoneyPouchValue()==(mode==7?24750:0),"No partial money credit "+mode);
  }
  stocked(f,0,50,0);f.player.setMoneyPouchValue(Native950MoneyPouch.LIMIT);
  f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int count){return false;}});
  talk(f,robin,3);end(f);check(state(f).loot==50&&f.amount(995)==0,"Overflow output veto preserves bag");
  reset(f);f.approachNpc(trainer);Native950FeatureState saved=Native950FeatureState.stored(f.player);for(int t=50000;t<50200;t++){try{Native950FeatureState.put(f.player,t,new byte[]{1});}catch(IllegalArgumentException full){break;}}
  check(!Native950SafecrackingGuild.grant(new Native950SafecrackingGuild.Anchor(f.player,trainer),false)&&f.amount(42611)==0,"Full feature envelope cannot grant unsavable training");saved.commit(f.player);
 }
 static void invoke(Object o,String name)throws Exception{java.lang.reflect.Method m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);m.invoke(o);}
 static Map<Integer,int[]> metadata(Native950QuestTestFixture f,int container)throws Exception{
  byte[] bytes=null;for(Native950QuestTestFixture.Frame row:f.frames)if(row.kind==ServerPacket.UPDATE_INV_FULL&&((row.body[0]&255)<<8|(row.body[1]&255))==container)bytes=row.body;
  check(bytes!=null,"Actual native full packet "+container);java.io.DataInputStream in=new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes));in.readUnsignedShort();int flags=in.readUnsignedByte(),n=in.readUnsignedShort();Map<Integer,int[]> out=new HashMap<>();
  for(int slot=0;slot<n;slot++){int id=in.readUnsignedByte()<<16|in.readUnsignedByte()<<8|in.readUnsignedByte();int amount=in.readUnsignedByte();if(amount==255)amount=in.readInt();int count=(flags&2)==0?0:in.readUnsignedByte();int[] v=new int[count*2];for(int k=0;k<count;k++){v[k*2]=in.readUnsignedShort();v[k*2+1]=in.readInt();}if(count>0)out.put(slot,v);}
  check(in.available()==0,"Exact native container boundary");return out;
 }
 static void metadata(Native950QuestTestFixture f)throws Exception{
  stocked(f,2,173,0);Native950Containers c=Native950Skilling.containers(f.player);f.frames.clear();invoke(f.input,"sendInventory");f.drain();int slot=f.slot(42613);
  check(Arrays.equals(metadata(f,93).get(slot),new int[]{1,173}),"Backpack publishes real bag fullness");
  Native950Containers.Snapshot snapshot=c.inventorySnapshot();Item item=f.player.getInventory().getItem(slot);Native950SafecrackingGuild.stamp(item,174);check(snapshot.itemVariables()[slot][1]==173,"Container snapshot captures immutable bag projection");Native950SafecrackingGuild.stamp(item,173);
  check(c.deposit(slot,42613,1).moved==1,"Typed loot bag deposits");f.frames.clear();invoke(f.input,"sendInventory");invoke(f.input,"sendBank");f.drain();
  Map<Integer,int[]> bank=metadata(f,95);int bankSlot=bank.keySet().iterator().next();check(bank.get(bankSlot)[1]==173&&metadata(f,93).isEmpty(),"Bank retains native fullness and backpack clears it");
  check(c.withdraw(bankSlot,42613,1).moved==1,"Typed bag withdraws");f.frames.clear();invoke(f.input,"sendInventory");f.drain();check(metadata(f,93).get(f.slot(42613))[1]==173,"Withdrawal retains exact native tooltip");
  f.run(2);f.itemOption(f.slot(42613),1);check(f.said("69% full"),"Real Inspect menu reports canonical fullness");
 }
 static void earnedLoot(Native950QuestTestFixture f){
  reset(f);tutorial(f);f.player.getDialogueManager().finishDialogue();Native950Safecracking.Safe row=Native950Safecracking.safes().get(6);WorldTile tile=new WorldTile(row.x,row.y,row.plane);World.getRegion(tile.getRegionId(),true);WorldObject o=World.getObjectWithId(tile,row.id);check(o!=null,"Real authored safe");f.approach(o);Native950Safecracking.rolls=n->0;f.objectClick(o,1,111233);f.run(15);
  check(state(f).loot==3&&state(f).remaining[row.index]>0,"Actually trained player earns carried loot at a real safe");check(Native950SafecrackingGuild.projection(Native950SafecrackingGuild.held(f.player,0))==3,"Successful safe refreshes native bag projection");
  talk(f,robin,3);end(f);check(state(f).loot==0&&state(f).points==3&&f.player.getMoneyPouchValue()==1485,"Complete earned trainer-safe-fence gameplay path");
 }
 static void destroy(Native950QuestTestFixture f){
  stocked(f,3,350,42);f.run(2);int slot=f.slot(42614);f.itemOption(slot,8);check(f.opened(1477,751,1183),"Typed bag Destroy opens original1183");
  f.response(1183,8);check(f.amount(42614)==1&&state(f).loot==350,"No retains bag and loot");
  f.run(1);f.itemOption(slot,8);f.response(1183,7);check(f.amount(42614)==0&&state(f).tier==3&&state(f).points==42,"Yes destroys exact typed bag retaining earned unlock");
  talk(f,trainer,1);f.cont();f.choose(2);end(f);check(f.amount(42614)==1&&state(f).loot==0&&state(f).points==42,"Actual Destroy then transcript reclaim clears lost contents");
  f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});f.run(2);f.itemOption(f.slot(42614),8);f.response(1183,7);check(f.amount(42614)==1,"Typed bag destruction obeys controller veto");
  f.player.getControlerManager().forceStop();
 }
}
