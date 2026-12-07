package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import com.rs.game.player.actions.Action;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Actual cache and encrypted interface confirmations, with disposable player custody. */
public final class Native950GraceAcceptance {
 static int checks;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}
  System.out.println("PASS Native950GraceAcceptance: "+checks+" necklace custody, porter, enchantment, prayer and save checks");System.exit(0);
 }
 static int held(Player p){return Native950GraceOfTheElves.charges(p.getEquipment().getItem(Equipment.SLOT_AMULET));}
 static void wear(Player p,int charges){p.getEquipment().getItems().set(Equipment.SLOT_AMULET,new Item(44550,1,charges));}
 static int bank(Player p,int id){Item item=p.getBank().getItem(id);return item==null?0:item.getAmount();}
 static final class Hold extends Action {public boolean start(Player p){return true;}public boolean process(Player p){return true;}public int processWithDelay(Player p){return 100;}public void stop(Player p){}}
 static void wornButton(Native950ProductionUiAcceptance.Fixture f,int option){int[] opcodes={18,122,89,100,81,126,49,66,31,59};int hash=1462<<16|31;
  io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);b.writeByte((opcodes[option-1]+f.clientCipher.getAsInt())&255);b.writeMedium(44550);b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(Equipment.SLOT_AMULET);f.send(b);f.drain();}
 static void run()throws Exception {try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()) {
  Player p=f.player;f.level(Skills.HITPOINTS,99);f.level(Skills.DEFENCE,99);Native950GraceOfTheElves.verify();
  f.give(44548,1);f.run(2);f.button(44548,2);f.drain();check(f.amount(44548)==1&&p.getEquipment().getItem(Equipment.SLOT_AMULET)==null,"First wear awaits untradeable warning");
  f.response(1188,13);f.drain();check(f.amount(44548)==1,"Cancel preserves tradeable necklace");f.run(2);f.button(44548,2);f.response(1188,8);f.drain();
  check(f.amount(44548)==0&&held(p)==0&&p.getEquipment().getItem(Equipment.SLOT_AMULET).getId()==44550,"First confirmed wear binds necklace");
  for(int[] tier:Native950DivinationPorter.TIERS){f.clear();wear(p,0);f.give(tier[0],1);check(Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,false,false),"Charge porter tier "+tier[0]);check(held(p)==tier[2]&&f.amount(tier[0])==0,"Exact charges tier "+tier[0]);}
  f.clear();wear(p,490);f.give(29285,1);check(!Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,false,false)&&held(p)==490&&f.amount(29285)==1,"Overflow warning is inert");
  f.response(1188,8);f.drain();check(held(p)==500&&f.amount(29285)==0,"Confirmed overflow consumes whole sign");
  f.clear();wear(p,490);f.give(29285,1);Native950FeatureState.put(p,223,new byte[]{1,0,2});check(!Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,true,false)&&held(p)==490&&f.amount(29285)==1,"Never consume leaves oversized sign");
  Native950FeatureState.put(p,223,new byte[]{1,0,1});check(Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,true,false)&&held(p)==500,"Always consume obeys configured loss");
  f.clear();wear(p,0);Native950DivinationPorter.save(p,5,7);f.give(29286,1);check(Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,false,false)&&held(p)==7&&Native950DivinationPorter.charges(p)==0,"Active sign transfers remaining charges only");
  f.clear();f.give(44548,1);f.give(51490,1);check(Native950GraceOfTheElves.use(p,f.slot(44548),f.slot(51490))&&f.amount(44548)==0&&Native950GraceOfTheElves.charges(p.getInventory().getItem(f.slot(44550)))==50,"Charging new backpack necklace binds and retains charges");
  f.clear();wear(p,5);p.getBank().bankTabs=new Item[][]{new Item[0]};p.getActionManager().setAction(new Hold());
  check(Native950DivinationPorter.bank(p,new Item[]{new Item(1511)}).length==0&&held(p)==4&&bank(p,1511)==1,"Gathered logs bank and debit together");
  int copper=Native950MetalBank.balances(p).getOrDefault(436,0);check(Native950DivinationPorter.bank(p,new Item[]{new Item(436)}).length==0&&held(p)==3&&Native950MetalBank.balances(p).getOrDefault(436,0)==copper+1,"Ore goes to metal bank");
  int material=Native950Archaeology.materialIds()[2],old=Native950Archaeology.materials(p)[2];check(Native950DivinationPorter.bank(p,new Item[]{new Item(material)}).length==0&&held(p)==2&&Native950Archaeology.materials(p)[2]==old+1,"Material goes to Archaeology storage");
  Native950GraceOfTheElves.toggle(p);check(Native950DivinationPorter.bank(p,new Item[]{new Item(1511)}).length==1&&held(p)==2,"Disabled porter preserves charge");Native950GraceOfTheElves.toggle(p);
  p.getBank().bankTabs=new Item[][]{new Item[]{new Item(1511,Integer.MAX_VALUE)}};check(Native950DivinationPorter.bank(p,new Item[]{new Item(1511)}).length==1&&held(p)==2,"Full bank stack loses neither reward nor charge");
  p.getBank().bankTabs=new Item[][]{new Item[0]};f.give(1751,1);check(Native950DivinationPorter.pickedUp(p,1751,1)==1&&held(p)==1&&f.amount(1751)==0&&bank(p,1751)==1,"Ground category transfers from backpack with exact debit");
  check(Native950DivinationPorter.bank(p,new Item[]{new Item(1511)}).length==0&&held(p)==0&&p.getEquipment().getItem(Equipment.SLOT_AMULET)!=null,"Final charge leaves empty necklace");
  for(int prayer:new int[]{20,25,29})check(Native950PrayerForms.drainInterval(p,1,prayer,600)==1200&&!Native950PrayerForms.freeDrain(p,1,prayer),"Normal Grace halves Seren drain "+prayer);
  check(Native950PrayerForms.drainInterval(p,1,21,600)==600,"Dark Form remains unaffected");
  f.clear();f.give(53921,1);check(Native950GraceOfTheElves.imbue(p,f.slot(53921))&&f.amount(53921)==0&&Native950GraceOfTheElves.capacity(p)==2000,"Facet consumed once for account unlock");
  for(int prayer:new int[]{20,25,29})check(Native950PrayerForms.freeDrain(p,1,prayer),"Facet removes affected drain "+prayer);check(!Native950PrayerForms.freeDrain(p,1,21),"Facet does not remove Dark Form drain");
  f.give(53921,1);check(!Native950GraceOfTheElves.imbue(p,f.slot(53921))&&f.amount(53921)==1,"Duplicate facet retained");
  wear(p,1950);f.give(51490,1);check(Native950GraceOfTheElves.charge(p,Equipment.SLOT_AMULET,true,-1,false,false)&&held(p)==2000,"Enchanted capacity reaches two thousand");
  Native950Save save=Native950Skilling.containers(p).saveSnapshot(p.getUsername(),p.getX(),p.getY(),p.getPlane()).withSkillProgress(Native950SkillProgress.capture(p));
  Path dir=Files.createTempDirectory(Paths.get("build"),"grace-save-");Native950SaveStore store=new Native950SaveStore(dir);store.save(save);Native950Save loaded=store.load(p.getUsername());
  check(Arrays.equals(save.skillProgress().features().get(223),loaded.skillProgress().features().get(223)),"Account unlock and settings survive disk save");
  check(save.itemStates().at(Native950ItemStates.EQUIPMENT,Equipment.SLOT_AMULET).equals(loaded.itemStates().at(Native950ItemStates.EQUIPMENT,Equipment.SLOT_AMULET)),"Two thousand stored porter charges and instance identity survive profile disk reload");
  check(Native950ItemState.capture(p.getEquipment().getItem(Equipment.SLOT_AMULET)).equals(Native950ItemState.capture(Native950ItemState.copy(p.getEquipment().getItem(Equipment.SLOT_AMULET)))),"Per-necklace state copies without aliasing");
  f.clear();wear(p,1);f.give(44804,1);p.getActionManager().setAction(new Hold());int metal=Native950MetalBank.balances(p).getOrDefault(436,0);
  Native950MiningSpirits.Result mined=Native950MiningSpirits.receive(p,436,44804,1,0);check(mined!=null&&mined.banked==2&&held(p)==0&&f.amount(44804)==0&&Native950MetalBank.balances(p).getOrDefault(436,0)==metal+2,"Stone spirit pair consumes one Grace charge");
  f.clear();wear(p,1);f.give(54916,1);p.getBank().bankTabs=new Item[][]{new Item[0]};p.getActionManager().setAction(new Hold());
  check(Native950WoodcuttingSpirits.receive(p,1521,1,null)==2&&held(p)==0&&f.amount(54916)==0&&bank(p,1521)==2,"Wood spirit pair consumes one Grace charge");
  f.clear();wear(p,1);f.give(44804,1);p.getActionManager().setAction(new Hold());Native950GraceOfTheElves.toggle(p);mined=Native950MiningSpirits.receive(p,436,44804,1,0);check(mined!=null&&mined.banked==0&&held(p)==1&&f.amount(436)==2,"Disabled Grace keeps both spirit ores in backpack");Native950GraceOfTheElves.toggle(p);
  f.clear();for(int skill:new int[]{Skills.CRAFTING,Skills.DIVINATION,Skills.SMITHING})f.level(skill,80);f.level(Skills.INVENTION,85);int[] components=Native950Invention.materials(p);components[Native950GraceFacet.component()]=7;Native950Invention.restoreMaterials(p,components);
  f.give(53920,1);f.give(6573,10);f.give(32208,5);double xp=f.xp(Skills.INVENTION);f.run(2);f.button(53920,1);f.drain();check(f.menu().isNativeOpen(),"Dark onyx core opens native Make interface");
  f.nativeButton(1371,20,0,-1);f.response(1370,30);f.run(6);check(f.amount(53921)==1&&f.amount(53920)==0&&f.amount(6573)==0&&f.amount(32208)==0&&Native950Invention.materials(p)[Native950GraceFacet.component()]==0,"Facet recipe consumes exact physical ingredients and seven Seren components");check(f.xp(Skills.INVENTION)==xp+2000,"Facet recipe awards 2000 Invention XP");
  wornButton(f,7);check(!Native950GraceOfTheElves.enabled(p),"Encrypted worn operation seven toggles porter");wornButton(f,7);check(Native950GraceOfTheElves.enabled(p),"Second worn toggle re-enables porter");
  wornButton(f,8);f.response(1188,18);check(Native950GraceOfTheElves.settings(p)[2]==2,"Encrypted worn operation eight opens settings");
  f.level(Skills.PRAYER,99);Prayer prayer=p.getPrayer();prayer.setPrayerBook(true);
  for(int index:new int[]{20,25,29}){prayer.closeAllPrayers();prayer.setPrayerpoints(990);prayer.switchPrayer(index,false);check(prayer.usingPrayer(1,index),"Affected prayer can activate "+index);long now=System.currentTimeMillis();prayer.processPrayerDrain(now+60000);check(prayer.getPrayerpoints()==990,"Actual drain scheduler charges zero with facet "+index);}
  prayer.closeAllPrayers();f.drain();check(f.transport.terminalFailure()==null,"Native transport remains healthy");
 }}
}
