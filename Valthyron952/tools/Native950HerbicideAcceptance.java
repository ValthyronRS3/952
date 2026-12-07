package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
public final class Native950HerbicideAcceptance {
 static int checks;static void check(boolean ok,String text){checks++;if(!ok)throw new AssertionError(text);}
 static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getControlerManager().removeControlerWithoutCheck();Native950HerbicideUi.close(f.player);f.clear();for(int i=0;i<15;i++)f.player.getEquipment().getItems().set(i,null);f.player.getBank().bankTabs=new Item[][]{new Item[0]};Native950Toolbelt.state(f.player).clear();Native950FeatureState.put(f.player,48,null);Native950FeatureState.put(f.player,90,null);Native950FeatureState.put(f.player,70,null);Native950PofState.forget(f.player);f.level(Skills.HERBLORE,99);f.level(Skills.DUNGEONEERING,99);f.give(19675,1);}
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(150,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" Herbicide checks: legacy cleaner state,17 native choices, collector purchase/toggle, real kill drops, bag priority and failed transaction conservation");}
 static void run(Native950ProductionUiAcceptance.Fixture f)throws Exception{Native950Herbicide.verify();migration(f);settings(f);purchase(f);collect(f);realDrop(f);merchant(f);}
 static void migration(Native950ProductionUiAcceptance.Fixture f){
  reset(f);byte[] old=ByteBuffer.allocate(17).put((byte)1).putInt(7).putInt(5).putInt(31).putInt(341).array();Native950FeatureState.put(f.player,48,old);
  Native950Herbicide.State s=Native950Herbicide.state(f.player);check(s.valid&&s.herbs==Native950Herbicide.ALL&&s.flags==0&&!s.extended,"Version1 herb bands expand to17 exact choices with collector disabled");
  Native950Herbicide.select(f.player,0);s=Native950Herbicide.state(f.player);check(s.extended&&s.herbs==(Native950Herbicide.ALL^1)&&s.legacy[0]==7&&s.legacy[1]==5&&s.legacy[3]==341,"Individual choice migrates state preserving all belt,bone,seed fields");
  Native950DropCleaners.toggle(f.player,Native950DropCleaners.Kind.BONE,1);s=Native950Herbicide.state(f.player);check(s.legacy[1]==7&&s.herbs==(Native950Herbicide.ALL^1),"Old bone settings write preserves individual herb selection");
  Native950DropCleaners.selectAll(f.player,Native950DropCleaners.Kind.HERB,false);check(Native950Herbicide.state(f.player).herbs==0,"Old select-all API remains compatible with extended state");
  byte[] bad=Arrays.copyOf(old,18);check(!Native950Herbicide.validSaved(bad),"Trailing cleaner bytes refuse");bad=Native950Herbicide.state(f.player).encode();bad[21]=4;check(!Native950Herbicide.validSaved(bad),"Unknown collector flags refuse");
  Native950FeatureState.put(f.player,48,bad);Native950DropCleaners.toggle(f.player,Native950DropCleaners.Kind.BONE,0);check(Arrays.equals(bad,Native950FeatureState.stored(f.player).get(48)),"Invalid extended state survives ordinary cleaner write unchanged");
 }
 static void button(Native950ProductionUiAcceptance.Fixture f,int component,int slot,int item,int option){int hash=(1006<<16)|component;int[] codes={18,122};io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((codes[option-1]+f.clientCipher.getAsInt())&255);b.writeMedium(item);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);f.send(b);}
 static void settings(Native950ProductionUiAcceptance.Fixture f){
  reset(f);f.run(2);f.button(19675,1);check(Native950HerbicideUi.opened(f.player),"Encrypted Inspect opens native1006");
  button(f,12,-1,-1,1);check(Native950Herbicide.state(f.player).herbs==1&&f.player.getVarsManager().getValue(1086)==1,"Guam checkbox publishes exact varp1086 bit0");
  double xp=f.xp(Skills.HERBLORE);check(Native950DropCleaners.consume(f.player,new Item(199))&&Math.abs(f.xp(Skills.HERBLORE)-xp-5)<.001,"Selected guam burns for5XP");check(!Native950DropCleaners.consume(f.player,new Item(203)),"Tarromin remains untouched despite formerly sharing band0");
  button(f,12,0,-1,1);button(f,161,-1,201,1);button(f,12,-1,-1,2);check(Native950Herbicide.state(f.player).herbs==1,"Forged actor/item/option cannot change settings");
  button(f,177,-1,-1,1);check(Native950Herbicide.state(f.player).herbs==Native950Herbicide.ALL,"Native Toggle all selects17herbs");button(f,177,-1,-1,1);check(Native950Herbicide.state(f.player).herbs==0,"Native Toggle all clears all");
  for(int i=0;i<Native950Herbicide.COMPONENTS.length;i++){button(f,Native950Herbicide.COMPONENTS[i],-1,-1,1);check(Native950Herbicide.state(f.player).herbs==(1<<i),"Each native checkbox sets its own exact herb bit "+i);button(f,Native950Herbicide.COMPONENTS[i],-1,-1,1);}
  button(f,178,-1,-1,1);check(Native950Herbicide.state(f.player).flags==0,"Collector cannot enable before purchase");
  int slot=f.slot(19675);f.player.getInventory().items.set(slot,new Item(19675));button(f,12,-1,-1,1);check(!Native950HerbicideUi.opened(f.player)&&Native950Herbicide.state(f.player).herbs==0,"Swapped selected Herbicide invalidates native window");
  f.run(2);f.button(19675,1);button(f,75,-1,-1,1);check(!Native950HerbicideUi.opened(f.player),"Native Close75 releases window");
  Native950Herbicide.select(f.player,0);f.player.getEquipment().getItems().set(Equipment.SLOT_HAT,new Item(25190));xp=f.xp(Skills.HERBLORE);
  check(Native950DropCleaners.consume(f.player,new Item(199))&&Math.abs(f.xp(Skills.HERBLORE)-xp-5.05)<.001,"Botanist mask adds1percent to destruction XP");
  f.player.getSkills().setLevelWithoutRefresh(Skills.HERBLORE,1);Native950Herbicide.select(f.player,4);check(!Native950DropCleaners.consume(f.player,new Item(207)),"Drained current level cannot destroy uncleanable ranarr");
 }
 static void purchase(Native950ProductionUiAcceptance.Fixture f){
  reset(f);Native950PofState farm=Native950PofState.of(f.player);farm.beans=20000;Native950PofState.save(f.player,farm);f.give(Native950PofData.BEANS,6000);
  f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){return false;}});
  Native950Herbicide.buyUpgrade(f.player,farm);check(farm.beans==20000&&f.amount(Native950PofData.BEANS)==6000&&!Native950Herbicide.upgraded(f.player),"Bean deletion veto preserves pouch,backpack and entitlement");f.player.getControlerManager().removeControlerWithoutCheck();
  Native950Herbicide.buyUpgrade(f.player,farm);check(farm.beans==0&&f.amount(Native950PofData.BEANS)==1000&&Native950Herbicide.upgraded(f.player)&&Native950Herbicide.state(f.player).flags==1,"Upgrade spends25000 pouch first and starts disabled");
  Native950Herbicide.buyUpgrade(f.player,farm);check(f.amount(Native950PofData.BEANS)==1000&&farm.beans==0,"Repeated upgrade consumes no beans");
  reset(f);farm=Native950PofState.of(f.player);farm.beans=25000;f.clear();check(Native950Herbicide.buyUpgrade(f.player,farm).contains("own a herbicide")&&farm.beans==25000,"Upgrade requires physical or belted Herbicide ownership");
  f.player.getBank().bankTabs=new Item[][]{{new Item(19675)}};Native950Herbicide.buyUpgrade(f.player,farm);check(farm.beans==0&&Native950Herbicide.upgraded(f.player),"Banked Herbicide qualifies for purchase");
  reset(f);farm=Native950PofState.of(f.player);farm.beans=10000;f.give(Native950PofData.BEANS,15000);int slot=f.slot(Native950PofData.BEANS);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){f.player.getInventory().items.set(slot,new Item(id,n));return true;}});
  Native950Herbicide.buyUpgrade(f.player,farm);check(farm.beans==10000&&f.amount(Native950PofData.BEANS)==15000&&!Native950Herbicide.upgraded(f.player),"Swapped bean stack refuses whole upgrade transaction");f.player.getControlerManager().removeControlerWithoutCheck();
 }
 static void enable(Native950ProductionUiAcceptance.Fixture f){Native950Herbicide.State s=Native950Herbicide.state(f.player);s.flags=3;Native950Herbicide.save(f.player,s);}
 static void collect(Native950ProductionUiAcceptance.Fixture f){
  reset(f);enable(f);Native950Herbicide.select(f.player,3);
  Native950DropCleaners.toggle(f.player,Native950DropCleaners.Kind.SEED,4);
  check(Native950Herbicide.state(f.player).flags==3&&Native950Herbicide.state(f.player).herbs==8,"Legacy seed setting retains collector entitlement and individual choice");
  try{java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new java.io.DataOutputStream(bytes));Native950FeatureState restored=Native950FeatureState.decodeSaved(new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes.toByteArray())));Native950Herbicide.State saved=Native950Herbicide.decode(restored.get(48));check(saved.valid&&saved.flags==3&&saved.herbs==8&&saved.legacy[3]==16,"Real feature envelope preserves collector and exact selections");}catch(java.io.IOException e){throw new AssertionError(e);}
  reset(f);enable(f);double xp=f.xp(Skills.HERBLORE);check(Native950DropCleaners.consume(f.player,new Item(199,2))&&f.amount(199)==2&&f.xp(Skills.HERBLORE)==xp,"Unselected herbs collect to backpack without cleaning XP");check(!Native950DropCleaners.consume(f.player,new Item(200))&&!Native950DropCleaners.consume(f.player,new Item(249)),"Collector excludes notes and clean herbs");
  reset(f);enable(f);f.give(48056,1);f.give(229,26);check(Native950DropCleaners.consume(f.player,new Item(199,2))&&Native950Dnd.get(f.player,"herbbag.199")==2&&f.amount(199)==0,"Collector sends unnoted drops to Herb bag with full backpack");
  Native950Dnd.put(f.player,"herbbag.199",50);check(!Native950DropCleaners.consume(f.player,new Item(199))&&Native950Dnd.get(f.player,"herbbag.199")==50,"Full bag and backpack leave drop for floor");
  f.player.getInventory().items.set(2,null);check(Native950DropCleaners.consume(f.player,new Item(199))&&f.amount(199)==1,"Full bag falls back to available backpack slot");
  reset(f);enable(f);f.give(48056,1);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){Native950Herbicide.toggleCollector(f.player);return true;}});
  check(!Native950DropCleaners.consume(f.player,new Item(199))&&f.amount(199)==0&&Native950Dnd.get(f.player,"herbbag.199")==0,"Collector setting changed by delivery callback invalidates bag delivery");f.player.getControlerManager().removeControlerWithoutCheck();
  reset(f);enable(f);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){Native950Herbicide.toggleCollector(f.player);return true;}});
  check(!Native950DropCleaners.consume(f.player,new Item(199))&&f.amount(199)==0,"Changed collector setting also invalidates ordinary backpack delivery");f.player.getControlerManager().removeControlerWithoutCheck();
  reset(f);enable(f);f.clear();Native950Herbicide.State s=Native950Herbicide.state(f.player);s.legacy[0]|=2;Native950Herbicide.save(f.player,s);Native950Toolbelt.state(f.player).put(19675,19675);
  check(Native950DropCleaners.consume(f.player,new Item(199))&&f.amount(199)==1,"Learned toolbelt Herbicide collects drops");Native950Toolbelt.state(f.player).clear();check(!Native950DropCleaners.consume(f.player,new Item(199)),"Upgrade alone without carried cleaner has no effect");
 }
 static void realDrop(Native950ProductionUiAcceptance.Fixture f){
  reset(f);enable(f);f.give(48056,1);Native950DropTables.Table table=Native950DropTables.table(181);double sum=0,chosen=-1;for(Native950DropTables.Row r:table.main){if(r.itemId==199){chosen=sum+r.chance/2;break;}sum+=r.chance;}check(chosen>=0,"Actual Chaos druid table has guam row");
  final double pick=chosen;final int before=(int)table.pre.stream().filter(r->r.itemId!=Native950DropTables.EASY_CLUE).count();Native950DropTables.Rolls old=Native950NpcDrops.wikiRolls;
  NPC npc=NPC.createNative950Diagnostic(181,new WorldTile(f.player));try{
   Native950NpcDrops.wikiRolls=new Native950DropTables.Rolls(){int count;public double unit(){return count++==before?pick:.999999;}public int between(int low,int high){return low;}};
   java.util.List<FloorItem> floor=Native950Loot.createDeathDrops(npc,f.player);check(Native950Dnd.get(f.player,"herbbag.199")>0&&floor.stream().noneMatch(i->i.getId()==199),"Real native Chaos druid drop routes guam to bag instead of floor");for(FloorItem i:floor)World.removeGroundItem(i);
  }finally{Native950NpcDrops.wikiRolls=old;npc.finish();}
 }
 static void merchant(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  reset(f);Native950PofState farm=Native950PofState.of(f.player);farm.tutorial=Native950PofTutorial.DONE;farm.beans=25000;Native950PofState.save(f.player,farm);
  NPC npc=NPC.createNative950Diagnostic(25839,new WorldTile(f.player.getX()+1,f.player.getY(),f.player.getPlane()));Native950World.getInstance().addAuthoredNpc(npc,null,0);Native950NpcView view=new Native950NpcView(null,npc);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);view.synchronize(f.player,f.channel,15,true);f.drain();
  try{io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(4);b.writeByte((27+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(npc.getIndex()>>>8);b.writeByte(npc.getIndex()+128);f.send(b);f.run(3);check(Native950PofMarketUi.view(f.player)!=null,"Actual Granny Farmers' Market opens native1594");
   f.nativeButton(1594,2,-1,-1);f.run(1);f.nativeButton(1594,16,8,-1);f.run(1);f.nativeButton(1594,58,-1,-1);f.run(1);check(Native950Herbicide.upgraded(f.player)&&Native950PofState.of(f.player).beans==0,"Encrypted Farmers' Market Misc rewards collector purchase spends25000beans");
   f.run(2);f.button(19675,1);button(f,178,-1,-1,1);check(Native950Herbicide.state(f.player).flags==3&&f.player.getVarsManager().getValue(8096)%8==5,"Native collector178 toggles actual8096 bit2 after unlockbit0");
  }finally{npc.finish();field.set(f.input,null);view.close();}
 }
}
