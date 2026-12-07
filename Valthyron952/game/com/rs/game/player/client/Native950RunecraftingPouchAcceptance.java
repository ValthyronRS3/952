package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.controllers.Controller;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Native pouch options, exact per-instance durability, legacy migration and altar conservation. */
public final class Native950RunecraftingPouchAcceptance {
 static int checks;static final Native950RunecraftingPouches.Pouch MASSIVE=Native950RunecraftingPouches.Pouch.MASSIVE;
 static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void reset(Native950QuestTestFixture f){f.player.getControlerManager().removeControlerWithoutCheck();f.input.walking();f.player.getActionManager().forceStop();f.player.resetWalkSteps();f.player.resetMasks();f.clearInventory();f.player.getBank().bankTabs[0]=new Item[0];for(int i=0;i<19;i++)f.player.getEquipment().getItems().set(i,null);Native950RunecraftingPouches.restore(f.player,Native950RunecraftingPouches.defaults());Native950FeatureState.put(f.player,194,null);Native950FeatureState.put(f.player,Native950ArchaeologyState.TAG_RELICS,null);f.level(Skills.RUNECRAFTING,110);f.run(1);}
 static Item pouch(Native950QuestTestFixture f){return f.player.getInventory().getItem(f.slot(24205));}
 static void click(Native950QuestTestFixture f,int id,int op){f.run(2);f.itemOption(f.slot(id),op);f.run(1);}
 static void fill(Native950QuestTestFixture f){click(f,f.amount(24205)>0?24205:24204,1);}
 static void empty(Native950QuestTestFixture f){click(f,24205,2);}
 static void conservation(Native950QuestTestFixture f){
  reset(f);f.give(24204,3);f.give(7936,18);fill(f);check(f.amount(24204)==2&&f.amount(24205)==1&&f.amount(7936)==0,"First Fill activates exactly one stacked pouch");
  check(Native950RunecraftingPouchTxn.charges(pouch(f))==738&&Native950RunecraftingPouches.stored(f.player,MASSIVE)==18,"One charge per essence");
  click(f,24204,1);check(f.amount(24204)==2&&f.amount(24205)==1,"Another fresh pouch cannot activate beside used pouch");
  empty(f);check(f.amount(7936)==18&&Native950RunecraftingPouches.stored(f.player,MASSIVE)==0,"Native Empty returns all essence");
  for(int n=1;n<42;n++){fill(f);check(Native950RunecraftingPouchTxn.charges(pouch(f))==756-18*(n+1),"Fill charge debit "+n);empty(f);check(f.amount(7936)==18,"Empty conserves essence "+n);}
  check(f.amount(24205)==0&&f.amount(24204)==2,"42 full fills then final Empty crumbles only used pouch");
  check(f.messages().stream().anyMatch(s->s.contains("crumbles to dust")),"Native crumble message");
  fill(f);check(f.amount(24204)==1&&Native950RunecraftingPouchTxn.charges(pouch(f))==738,"Next fresh pouch begins a distinct charge lifecycle");
  Item saved=pouch(f);f.player.getInventory().items.set(f.slot(24205),null);f.player.getBank().bankTabs[0]=new Item[]{saved};f.give(7936,1);click(f,24204,1);
  check(f.amount(24204)==1&&f.amount(7936)==1,"Banked used pouch refuses second activation");
  check(Native950RunecraftingPouches.available(f.player,7936)==0,"Banked filled pouch cannot feed altar");
 }
 static void guards(Native950QuestTestFixture f){
  for(int mode=0;mode<5;mode++){
   reset(f);f.give(24204,1);f.give(7936,18);final int variant=mode;final Item original=f.player.getInventory().getItem(f.slot(24204));
   f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int n){if(id!=7936)return true;
    if(variant==1)f.player.getInventory().items.set(f.slot(24204),new Item(24204));
    if(variant==2){int[] s=Native950RunecraftingPouches.snapshot(f.player);s[0]=7936;s[1]=1;Native950RunecraftingPouches.restore(f.player,s);}
    if(variant==3)Native950FeatureState.put(f.player,65534,new byte[]{1});
    if(variant==4)f.player.setLocation(f.player.transform(1,0,0));return variant!=0;}});
   Native950RunecraftingPouches.fill(f.player,MASSIVE,24204);check(f.amount(24204)==1&&f.amount(24205)==0&&f.amount(7936)==18&&Native950RunecraftingPouches.stored(f.player,MASSIVE)==0,"Controller veto/replacement/pouch mutation/feature mutation/movement refuses atomic fill "+mode);
  }
  reset(f);f.level(Skills.RUNECRAFTING,89);f.player.getSkills().setLevelWithoutRefresh(Skills.RUNECRAFTING,110);f.give(24204,1);f.give(7936,18);fill(f);check(f.amount(24204)==1&&f.amount(7936)==18,"Massive base90 cannot boost");
  reset(f);f.give(24204,1);f.give(7936,18);fill(f);Item original=pouch(f);int usedSlot=f.slot(24205);
  f.player.getInventory().items.set(1,new Item(1511));for(int i=2;i<28;i++)f.player.getInventory().items.set(i,new Item(1511));empty(f);
  check(Native950RunecraftingPouches.stored(f.player,MASSIVE)==18&&pouch(f)==original,"Full backpack preserves exact pouch and essence");
  f.player.getInventory().items.set(27,null);empty(f);check(Native950RunecraftingPouches.stored(f.player,MASSIVE)==17&&f.amount(7936)==1,"One free slot removes one essence");
  reset(f);f.give(24205,1);f.give(7936,1);pouch(f).setCharges(758);pouch(f).generateUUID();fill(f);check(f.amount(7936)==1&&pouch(f).getCharges()==758,"Malformed over-cap charge remains unchanged");
 }
 static void partialLastFill(Native950QuestTestFixture f){
  for(int mode=0;mode<3;mode++){
   reset(f);f.give(24205,1);pouch(f).setCharges(mode==1?3:2);pouch(f).generateUUID();f.give(7936,18);
   if(mode>0){int[] slots={0,4,7,9,10};for(int i=0;i<5;i++)f.player.getEquipment().getItems().set(slots[i],new Item(32357+i));}
   Native950BossRandom random=mode==1?Native950BossRandom.scripted(.1,.9):Native950BossRandom.scripted(.1);Native950BossRandom.overrideForTests(()->random);
   try{fill(f);}finally{Native950BossRandom.overrideForTests(null);}
   int accepted=mode==0?1:mode==1?4:18;
   check(Native950RunecraftingPouches.stored(f.player,MASSIVE)==accepted&&f.amount(7936)==18-accepted,"Final partial Fill conserves charge budget and protected essence "+mode);
   check(Native950RunecraftingPouchTxn.charges(pouch(f))==(mode==2?1:0),"Exact partial-last-fill charge balance "+mode);
   empty(f);check(f.amount(7936)==18&&f.amount(24205)==(mode==2?1:0),"Final Empty conserves all essence and only crumbles exhausted pouch "+mode);
  }
 }
 static void protection(Native950QuestTestFixture f){
  reset(f);Native950ArchaeologyState.Relics r=new Native950ArchaeologyState.Relics();r.unlocked=1L<<Native950ArchaeologyRelics.POUCH_PROTECTOR;r.loadouts[0][0]=Native950ArchaeologyRelics.POUCH_PROTECTOR;Native950ArchaeologyState.storeRelics(f.player,r);
  f.give(24204,1);f.give(7936,18);fill(f);check(Native950RunecraftingPouchTxn.charges(pouch(f))==756,"Pouch Protector spends no charges");
  reset(f);int[] slots={0,4,7,9,10};for(int i=0;i<5;i++)f.player.getEquipment().getItems().set(slots[i],new Item(32342+i));
  check(Native950RunecraftingPouchTxn.outfitProtection(f.player)==.25,"Basic ethereal25percent");
  f.player.getEquipment().getItems().set(0,new Item(32357));check(Native950RunecraftingPouchTxn.outfitProtection(f.player)==.25,"Infinity replacement accepts matching role");
  for(int i=0;i<5;i++)f.player.getEquipment().getItems().set(slots[i],new Item(32357+i));check(Native950RunecraftingPouchTxn.outfitProtection(f.player)==.5,"Infinity50percent");
  Native950BossRandom rng=Native950BossRandom.scripted(.1,.9);Native950BossRandom.overrideForTests(()->rng);
  try{f.give(24204,1);f.give(7936,18);fill(f);check(Native950RunecraftingPouchTxn.charges(pouch(f))==747,"Outfit prevention rolls separately for every essence");}finally{Native950BossRandom.overrideForTests(null);}
  reset(f);f.player.getEquipment().getItems().set(5,new Item(39437));check(Native950RunecraftingPouchTxn.outfitProtection(f.player)==0,"Catalyst does not pretend to be outfit");
  Native950BossRandom.overrideForTests(()->Native950BossRandom.scripted(.1));try{check(Native950RunecraftingPouchTxn.chargedEssence(f.player,18)==0,"Combined catalyst protects");}finally{Native950BossRandom.overrideForTests(null);}
 }
 static void altar(Native950QuestTestFixture f){
  reset(f);f.give(24204,1);f.give(7936,18);fill(f);pouch(f).setCharges(1);WorldObject altar=new WorldObject(2478,10,0,f.player.getX()+1,f.player.getY(),f.player.getPlane());World.spawnObject(altar);
  try{Item identity=pouch(f);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int n){if(id==556)f.player.getInventory().items.set(f.slot(24205),Native950ItemState.copy(identity));return true;}});
   check(Native950Runecrafting.start(f.player,altar),"Altar starts with only pouched essence");f.run(3);check(f.amount(556)==0&&Native950RunecraftingPouches.stored(f.player,MASSIVE)==18,"Replacement pouch during output callback cannot create free runes");
   f.player.getControlerManager().removeControlerWithoutCheck();f.player.getActionManager().forceStop();f.player.resetMasks();
   check(Native950Runecrafting.start(f.player,altar),"Final charge altar retry");f.run(3);check(f.amount(556)>0&&f.amount(24205)==0&&Native950RunecraftingPouches.stored(f.player,MASSIVE)==0,"Altar consumes and crumbles exhausted pouch atomically");
  }finally{World.removeObject(altar);}
 }
 static void saving(Native950QuestTestFixture f)throws Exception{
  reset(f);f.give(24204,1);f.give(7936,18);fill(f);byte[] state=Native950FeatureState.stored(f.player).get(194);Item item=Native950ItemState.copy(pouch(f));
  Native950QuestTestFixture re=f.relog("pouch-relog");try{check(Native950ItemState.same(item,pouch(re))&&Arrays.equals(state,Native950FeatureState.stored(re.player).get(194)),"Actual character codec preserves exact pouch charges and owner");empty(re);check(re.amount(7936)==18&&Native950RunecraftingPouchTxn.charges(pouch(re))==738,"Restored pouch empties without resetting charges");
   Native950InventoryDestroy.Offer offer=Native950InventoryDestroy.offer(re.player,Native950Skilling.containers(re.player),re.slot(24205),24205,"Destroy");check(offer.plan!=null,"Charged pouch supports actual destroy confirmation");
   check(Native950InventoryDestroy.destroy(re.player,Native950Skilling.containers(re.player),offer.plan,false).destroyed==1&&re.amount(24205)==0,"Confirmed destroy removes charged instance");
   byte[] invalid={1,0};ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.EMPTY.with(194,invalid).encode(new DataOutputStream(bytes));boolean rejected=false;try{Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));}catch(IOException expected){rejected=true;}check(rejected,"Corrupt owner field refuses character load");
  }finally{re.close();}
 }
 public static void main(String[] args)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950World.getInstance().execute(()->{try(Native950QuestTestFixture f=new Native950QuestTestFixture("pouch-native",new WorldTile(3217,3258,0))){conservation(f);guards(f);protection(f);partialLastFill(f);altar(f);saving(f);}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" native massive-pouch lifecycle and atomic custody checks.");}
}
