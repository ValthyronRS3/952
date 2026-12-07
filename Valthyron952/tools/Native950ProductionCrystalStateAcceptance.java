package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Equipment;
import com.rs.game.player.actions.invention.InventionData;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Generic item saves may carry any nonnegative integer; crystal tools enforce their own real capacity. */
public final class Native950ProductionCrystalStateAcceptance {
 static int checks;static final int[][] TOOLS={{32635,32636,5600},{32642,32643,5600},{32640,32641,300000}};
 static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static Item active(Player p,int k){return k==0?Native950FletchingKnife.active(p):k==1?Native950CraftingChisel.active(p):Native950SmithingHammer.active(p);}
 static int left(Player p,int k,Item i){return k==0?Native950FletchingKnife.remaining(p,i):k==1?Native950CraftingChisel.remaining(i):Native950SmithingHammer.remaining(i);}
 static void equip(Player p,int k){if(k==0)Native950FletchingKnife.equipped(p);else if(k==1)Native950CraftingChisel.equipped(p);else Native950SmithingHammer.equipped(p);}
 static void spend(Player p,int k){if(k==0)Native950FletchingKnife.spend(p);else if(k==1)Native950CraftingChisel.spend(p);else Native950SmithingHammer.strike(p);}
 static void reset(Native950ProductionUiAcceptance.Fixture f){f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,null);Native950ProductionJujuAcceptance.reset(f);f.player.setNative950FletchingUnlocks(1);}
 public static void main(String[] a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" crystal production tool state checks: new/used zero compatibility, exact last charge, invalid capacity/metadata/stack custody and no silent recharge");}
 static void run(Native950ProductionUiAcceptance.Fixture f){
  for(int kind=0;kind<3;kind++)for(int variant=0;variant<2;variant++)for(int worn=0;worn<2;worn++)for(int error=0;error<5;error++){
   reset(f);int id=TOOLS[kind][variant],full=TOOLS[kind][2];Item bad=new Item(id);
   if(error==0){bad.setCharges(full+1);bad.generateUUID();bad=Native950ItemState.decode(Native950ItemState.capture(bad).encode()).materialize(id,1);}
   if(error==1){bad.setCharges(1);bad.setCharges(-1);bad.generateUUID();}
   if(error==2){bad.setCharges(100);bad.generateUUID();bad.getAttributes().put(com.rs.game.player.TemporaryAttributes.Key.ITEM_DYE_DATA,"foreign");}
   if(error==3){bad.setInventionData(new InventionData(0));bad.generateUUID();}
   if(error==4)bad=new Item(id,2);
   if(worn==1)f.player.getEquipment().getItems().set(Equipment.SLOT_WEAPON,bad);else f.player.getInventory().items.set(0,bad);
   int charges=bad.getCharges();check(active(f.player,kind)==null&&left(f.player,kind,bad)==0,"Malformed crystal tool grants no live charges "+kind+":"+variant+":"+worn+":"+error);
   if(worn==1)equip(f.player,kind);spend(f.player,kind);
   check((worn==1?f.player.getEquipment().getItem(Equipment.SLOT_WEAPON):f.player.getInventory().getItem(0))==bad&&bad.getCharges()==charges&&bad.getId()==id&&f.amount(32208)==0,"Malformed tool is preserved, never recharged or converted "+kind+":"+error);
  }
  for(int kind=0;kind<3;kind++)for(int variant=0;variant<2;variant++){
   reset(f);Item fresh=new Item(TOOLS[kind][variant]);f.player.getInventory().items.set(0,fresh);check(active(f.player,kind)==fresh&&left(f.player,kind,fresh)==TOOLS[kind][2],"Existing new/legacy zero sentinel remains compatible "+kind+":"+variant);
   spend(f.player,kind);Item used=active(f.player,kind);check(used!=null&&used.getId()==TOOLS[kind][1]&&used.getCharges()==TOOLS[kind][2]-(kind==2?100:200),"Legitimate first use gets precise remaining charge "+kind+":"+variant);
   used.setCharges(kind==2?100:200);spend(f.player,kind);check(active(f.player,kind)==null&&f.amount(32208)==1,"Final real charge still yields exactly one seed "+kind+":"+variant);
  }
 }
}
