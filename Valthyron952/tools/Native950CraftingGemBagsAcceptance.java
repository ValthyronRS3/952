package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.io.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class Native950CraftingGemBagsAcceptance {
 static int checks;static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
 static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getControlerManager().removeControlerWithoutCheck();f.clear();for(int i=0;i<15;i++)f.player.getEquipment().getItems().set(i,null);Native950FeatureState.put(f.player,191,null);Native950FeatureState.put(f.player,188,null);f.player.getBank().bankTabs=new Item[][]{new Item[0]};f.level(Skills.CRAFTING,99);f.level(Skills.DUNGEONEERING,120);Native950Dungeoneering.changeTokens(f.player,-Native950Dungeoneering.tokens(f.player));Native950Dungeoneering.changeTokens(f.player,100000);}
 static Native950CraftingGemBags.Anchor anchor(Native950ProductionUiAcceptance.Fixture f,int id){return new Native950CraftingGemBags.Anchor(f.player,f.slot(id));}
 static int bank(Native950ProductionUiAcceptance.Fixture f,int id){Native950Containers.Snapshot s=Native950Skilling.containers(f.player).bankSnapshot();for(int i=0;i<s.ids.length;i++)if(s.ids[i]==id)return s.amounts[i];return 0;}
 public static void main(String[]args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{run();return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" gem bag checks: regular/upgraded capacity and exclusions, notes, native item pair, bank/deposit box, persistent custody, pickup priority, real trader purchase/upgrade and transactional refusals");}
 static void run()throws Exception{Native950CraftingGemBags.verify();try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){regular(f);upgraded(f);guards(f);pickup(f);shop(f);recovery(f);merchant(f);depositBox(f);}bankMenu();}
 static void regular(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  reset(f);f.give(18338,1);f.give(1624,70);f.give(1622,70);f.run(2);f.button(18338,1);f.run(2);Native950CraftingGemBags.State s=Native950CraftingGemBags.state(f.player);check(s.regular[0]==70&&s.regular[1]==30&&f.amount(1624)==0&&f.amount(1622)==40,"Regular100total follows inventoryorder and consumesnotes");check(Native950CraftingGemBags.fill(anchor(f,18338),-1)==0,"Regular fullbag leavesexcess");check(!Native950CraftingGemBags.pair(18338,1631)&&!Native950CraftingGemBags.pair(18338,1625),"Regular excludesdragonstone andsemi-precious");
  ByteArrayOutputStream b=new ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new DataOutputStream(b));Native950FeatureState restored=Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(b.toByteArray())));Native950FeatureState.put(f.player,191,null);restored.restore(f.player);check(Native950CraftingGemBags.state(f.player).regular[0]==70,"Real featureenvelope preservesgemcustody");check(Native950InventoryDestroy.offer(f.player,Native950Skilling.containers(f.player),f.slot(18338),18338,"Destroy").plan==null,"Nonempty ordinarybag cannotdestroy");
  f.clear();f.give(18338,1);f.run(2);f.button(18338,2);f.choose(0);f.run(2);check(f.amount(1623)==27&&Native950CraftingGemBags.state(f.player).regular[0]==43,"Native chosen withdraw returns27 unnotedgems");f.clear();f.give(18338,1);check(Native950CraftingGemBags.emptyBank(f.player,18338)==73&&bank(f,1623)==43&&bank(f,1621)==30,"Ordinary bankempty transfers remainder");
  byte[] invalid=new Native950CraftingGemBags.State().encode();invalid[1]=1;invalid[2]=0;check(!Native950CraftingGemBags.validSaved(invalid),"Overcapacity ordinarygemstate invalid");b.reset();Native950FeatureState.stored(f.player).with(191,invalid).encode(new DataOutputStream(b));boolean refused=false;try{Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(b.toByteArray())));}catch(IOException expected){refused=true;}check(refused,"Invalidgemcustody refusesprofile load");
 }
 static void upgraded(Native950ProductionUiAcceptance.Fixture f){
  reset(f);f.give(31455,1);for(int id:Native950CraftingPerks.GEMS)f.give(id+1,101);f.run(2);f.button(31455,1);f.run(2);for(int i=0;i<8;i++)check(Native950CraftingGemBags.state(f.player).upgraded[i]==100&&f.amount(Native950CraftingPerks.GEMS[i]+1)==1,"Upgraded100each includingnoted andsemi-precious "+i);
  f.clear();f.give(31455,1);check(Native950CraftingGemBags.emptyBank(f.player,31455)==800,"All800 upgradedgems banked");f.give(1624,3);f.give(1622,4);f.run(2);f.use(31455,1624);f.run(2);check(f.amount(1624)==0&&f.amount(1622)==4&&Native950CraftingGemBags.state(f.player).upgraded[3]==3,"Native bag-on-gem fills onlyselectedgemtype");f.use(1622,31455);f.run(2);check(f.amount(1622)==0&&Native950CraftingGemBags.state(f.player).upgraded[4]==4,"Reverse gem-on-bag route works");
  f.give(50805,1);f.give(1620,2);check(Native950CraftingGemBags.fill(anchor(f,31455),-1)==2,"Manual bagfill stillworks with measurepresent");check(!Native950CraftingMeasure.hasStored(f.player),"Bagfill leaves measurecustody separate");
 }
 static void guards(Native950ProductionUiAcceptance.Fixture f){
  reset(f);f.give(31455,1);f.give(1624,4);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});check(Native950CraftingGemBags.fill(anchor(f,31455),-1)==0&&f.amount(1624)==4&&!Native950CraftingGemBags.hasStored(f.player,31455),"Fillveto keepsnotes andcustody");f.player.getControlerManager().removeControlerWithoutCheck();Native950CraftingGemBags.fill(anchor(f,31455),-1);f.give(1622,2);Native950CraftingGemBags.fill(anchor(f,31455),-1);f.run(2);f.button(31455,2);int slot=f.slot(31455);f.player.getInventory().items.set(slot,new Item(31455));f.choose(0);f.run(2);check(f.amount(1623)==0&&Native950CraftingGemBags.state(f.player).upgraded[3]==4,"Deferred chooser rejectsreplacementbagidentity");
  Native950CraftingGemBags.Anchor a=anchor(f,31455);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});check(Native950CraftingGemBags.withdraw(new Native950CraftingGemBags.Anchor(f.player,slot),-1)==0&&Native950CraftingGemBags.state(f.player).upgraded[3]==4,"Withdrawal veto conservessavedgems");f.player.getControlerManager().removeControlerWithoutCheck();
 }
 static void pickup(Native950ProductionUiAcceptance.Fixture f){
  reset(f);f.give(18338,1);f.give(229,27);FloorItem item=World.addGroundItem(new Item(1623),new WorldTile(f.player),f.player,true,60,2,60,false);check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==1&&Native950CraftingGemBags.state(f.player).regular[0]==1,"Fullbackpack ordinarybag pickupstoresgem");check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==0,"Stalepickup cannotduplicate");
  reset(f);f.give(31455,1);f.give(50805,1);f.give(229,26);Native950CraftingPerks.State m=new Native950CraftingPerks.State();m.gems[3]=100;Native950CraftingPerks.save(f.player,m);item=World.addGroundItem(new Item(1623),new WorldTile(f.player),f.player,true,60,2,60,false);check(Native950GroundPickup.take(f.player,Native950Skilling.containers(f.player),item).moved==0&&!Native950CraftingGemBags.hasStored(f.player,31455),"Presentfullmeasure disablesbagautopickup");World.removeGroundItem(item);
 }
 static void shop(Native950ProductionUiAcceptance.Fixture f){
  reset(f);Native950DgRewardsShop.Reward upgrade=Native950DgRewardsShop.find("Gem bag (upgraded)"),ordinary=Native950DgRewardsShop.find("Gem bag");check(upgrade!=null&&upgrade.cost==20000&&upgrade.requirements.length==2,"Currentcache upgrade stock costs20000");f.level(Skills.CRAFTING,44);f.give(18338,1);int tokens=Native950Dungeoneering.tokens(f.player);check(Native950DgRewardsShop.buy(f.player,upgrade).contains("level45")||Native950DgRewardsShop.buy(f.player,upgrade).contains("level 45"),"Crafting44 refusesupgrade");f.level(Skills.CRAFTING,45);f.level(Skills.DUNGEONEERING,34);check(Native950DgRewardsShop.buy(f.player,upgrade).contains("level 35"),"Dungeoneering34 refusesupgrade");f.level(Skills.DUNGEONEERING,35);f.give(1623,1);Native950CraftingGemBags.fill(anchor(f,18338),-1);check(Native950DgRewardsShop.buy(f.player,upgrade).contains("Empty")&&Native950Dungeoneering.tokens(f.player)==tokens,"Nonempty ordinarybag refusesupgrade withouttokens");Native950CraftingGemBags.emptyBank(f.player,18338);
  f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});Native950DgRewardsShop.buy(f.player,upgrade);check(f.amount(18338)==1&&f.amount(31455)==0&&Native950Dungeoneering.tokens(f.player)==tokens,"Upgrade deliveryveto preservesbag andtokens");f.player.getControlerManager().removeControlerWithoutCheck();
  int slot=f.slot(18338);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getInventory().items.set(slot,new Item(18338));return true;}});Native950DgRewardsShop.buy(f.player,upgrade);check(f.amount(18338)==1&&f.amount(31455)==0&&Native950Dungeoneering.tokens(f.player)==tokens,"Controller swappedbag rejectsupgrade");f.player.getControlerManager().removeControlerWithoutCheck();f.give(229,27);String bought=Native950DgRewardsShop.buy(f.player,upgrade);check(f.amount(31455)==1&&f.amount(18338)==0&&Native950Dungeoneering.tokens(f.player)==tokens-20000,"Fullinventory upgrade exchangesonebag: "+bought);check(Native950DgRewardsShop.buy(f.player,ordinary).contains("already own"),"Cannotbuyregular whileupgradedowned");
  reset(f);Native950DgRewardsShop.Reward reward=Native950DgRewardsShop.find("Gravite staff");f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});tokens=Native950Dungeoneering.tokens(f.player);Native950DgRewardsShop.buy(f.player,reward);check(f.amount(reward.item)==0&&Native950Dungeoneering.tokens(f.player)==tokens,"Ordinaryreward deliveryveto no longerlosestokens");f.player.getControlerManager().removeControlerWithoutCheck();f.give(229,28);Native950DgRewardsShop.buy(f.player,reward);check(Native950Dungeoneering.tokens(f.player)==tokens,"Fullbackpack ordinaryreward preserves tokens");
 }
 static void recovery(Native950ProductionUiAcceptance.Fixture f){
  reset(f);f.give(31455,1);f.give(1632,25);Native950CraftingGemBags.fill(anchor(f,31455),-1);
  f.clear();Native950DgRewardsShop.buy(f.player,Native950DgRewardsShop.find("Gem bag"));
  Native950DgRewardsShop.buy(f.player,Native950DgRewardsShop.find("Gem bag (upgraded)"));
  check(f.amount(31455)==1&&Native950CraftingGemBags.state(f.player).upgraded[7]==25,"Replacing a lost upgraded bag retains its saved gems");
  check(Native950CraftingGemBags.withdraw(anchor(f,31455),7)==25&&f.amount(1631)==25,"Recovered bag returns all prior dragonstones");
  byte[] data=new Native950CraftingGemBags.State().encode();data[10]=101;
  check(!Native950CraftingGemBags.validSaved(data),"Upgraded compartment above100 refuses saved state");data[10]=0;data[0]=2;
  check(!Native950CraftingGemBags.validSaved(data)&&!Native950CraftingGemBags.validSaved(new byte[24]),"Unknown version and truncated gem custody fail closed");
 }
 static void merchant(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  reset(f);NPC npc=NPC.createNative950Diagnostic(9711,new WorldTile(f.player.getX()+1,f.player.getY(),f.player.getPlane()));Native950World.getInstance().addAuthoredNpc(npc,null,0);Native950NpcView view=new Native950NpcView(null,npc);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);view.synchronize(f.player,f.channel,15,true);f.drain();check(view.canInteract(f.player,npc.getIndex()),"ActualMarmaros publishedtonativeviewport");
  try {
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
   traderBuy(f,npc,"Gem bag");
   check(f.amount(18338)==0&&Native950Dungeoneering.tokens(f.player)==100000,"Actual trader delivery veto preserves ordinary reward and tokens");
   f.player.getControlerManager().removeControlerWithoutCheck();
   traderBuy(f,npc,"Gem bag");
   check(f.amount(18338)==1&&Native950Dungeoneering.tokens(f.player)==98000,"Encrypted Trade, Utility, Gem bag, Buy completes purchase");
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
   traderBuy(f,npc,"Gem bag (upgraded)");
   check(f.amount(18338)==1&&f.amount(31455)==0&&Native950Dungeoneering.tokens(f.player)==98000,"Actual trader upgrade veto preserves bag and tokens");
   f.player.getControlerManager().removeControlerWithoutCheck();
   traderBuy(f,npc,"Gem bag (upgraded)");
   check(f.amount(31455)==1&&f.amount(18338)==0&&Native950Dungeoneering.tokens(f.player)==78000,"Encrypted trader upgrade page consumes bag and 20k tokens");
   f.level(Skills.MAGIC,99); Native950DgRewardsShop.Reward staff=Native950DgRewardsShop.find("Gravite staff");
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){return false;}});
   traderBuy(f,npc,"Gravite staff");
   check(f.amount(staff.item)==0&&Native950Dungeoneering.tokens(f.player)==78000,"Actual ordinary weapon delivery veto preserves tokens");
   f.player.getControlerManager().removeControlerWithoutCheck();
   traderBuy(f,npc,"Gravite staff");
   check(f.amount(staff.item)==1&&Native950Dungeoneering.tokens(f.player)==78000-staff.cost,"Actual trader ordinary weapon purchase debits exact tokens");
  }
  finally{npc.finish();field.set(f.input,null);view.close();}
 }
 static void traderBuy(Native950ProductionUiAcceptance.Fixture f,NPC npc,String name){
  Native950DgRewardsShop.Reward reward=Native950DgRewardsShop.find(name);
  java.util.List<String> categories=new java.util.ArrayList<>(Native950DgRewardsShop.stock().keySet());
  java.util.List<Native950DgRewardsShop.Reward> rows=Native950DgRewardsShop.stock().get(reward.category);
  int index=rows.indexOf(reward);
  clickNpc(f,npc); f.response(1188,8+categories.indexOf(reward.category)*5);
  for(int page=0;page<index/4;page++)f.response(1188,28);
  f.response(1188,8+(index%4)*5);f.response(1188,8);f.run(2);
 }
 static void clickNpc(Native950ProductionUiAcceptance.Fixture f,NPC npc){io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(npc.getIndex()>>>8);b.writeByte(npc.getIndex()+128);f.send(b);f.run(4);check(f.player.getDialogueManager().hasDialogue(),"NativeTrade opensMarmaros rewardsmenu");}
 static void depositBox(Native950ProductionUiAcceptance.Fixture f){reset(f);f.give(31455,1);f.give(1624,9);Native950CraftingGemBags.fill(anchor(f,31455),-1);com.rs.game.WorldObject box=f.station(9398);check(Native950BankDepositBox.accepts(box,1),"Actualdepositbox hasDepositmenu");f.run(2);f.useObject(31455,f.slot(31455),(1473<<16)|5,box);f.run(6);check(f.amount(31455)==1&&bank(f,1623)==9&&!Native950CraftingGemBags.hasStored(f.player,31455),"Encrypted bag-on-depositbox emptiescontents andkeepsbag");}
 static void bankMenu(){try(Native950BankAcceptance.Fixture f=new Native950BankAcceptance.Fixture()){f.seed(0,new Item(995,1));f.player.getInventory().items.set(0,new Item(31455));Native950CraftingGemBags.State s=new Native950CraftingGemBags.State();s.upgraded[7]=8;Native950CraftingGemBags.save(f.player,s);f.nextTick();f.nextTick();long rejected=f.input.snapshot().rejectedActions;f.button(15,0,31455,8);f.nextTick();check(f.input.snapshot().rejectedActions==rejected&&!Native950CraftingGemBags.hasStored(f.player,31455)&&f.player.getInventory().getItem(0).getId()==31455,"Native bankoperation8 Empty emptiesbag withoutdepositingit");}}
}