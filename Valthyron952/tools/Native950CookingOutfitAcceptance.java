package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Skills;
import java.io.*;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
/** Actual outfit ownership, saved history and Cooking awards without private account files. */
public final class Native950CookingOutfitAcceptance {
 static int checks;static void check(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}static boolean near(double a,double b){return Math.abs(a-b)<.005;}
 static void reset(Native950ProductionUiAcceptance.Fixture f){Native950ProductionJujuAcceptance.reset(f);Native950FeatureState.put(f.player,180,null);f.level(Skills.COOKING,99);}
 static void wear(Native950ProductionUiAcceptance.Fixture f,int slot,int id){f.player.getEquipment().getItems().set(slot,new Item(id));}
 public static void main(String[] a)throws Exception{System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){ownership(f);awards(f);}return null;}).get(180,TimeUnit.SECONDS);System.out.println("PASS: "+checks+" Cooking outfit checks: inherited mitts ownership, stable saved roles, malformed data, full-set XP and real range/protean actions");}
 static void ownership(Native950ProductionUiAcceptance.Fixture f)throws Exception{
  reset(f);wear(f,Equipment.SLOT_HANDS,775);check(Native950CookingBoosts.outfitPercent(f.player)==0,"Unowned mitts provide no inherited XP");
  f.give(25184,1);check(Native950CookingBoosts.outfitPercent(f.player)==1,"Backpack mitts supply inherited one percent");f.clear();check(Native950CookingBoosts.outfitPercent(f.player)==1,"Verified owned mitts retain XP after storage");
  reset(f);f.player.getBank().bankTabs=new Item[][]{{new Item(25184)}};wear(f,Equipment.SLOT_HANDS,775);check(Native950CookingBoosts.outfitPercent(f.player)==1,"Banked mitts establish ownership");f.player.getBank().bankTabs=new Item[][]{new Item[0]};check(Native950CookingBoosts.outfitPercent(f.player)==1,"Formerly banked mitts stay owned");
  reset(f);wear(f,Equipment.SLOT_HANDS,25184);f.player.getEquipment().refresh(Equipment.SLOT_HANDS);wear(f,Equipment.SLOT_HANDS,775);check(Native950CookingBoosts.outfitPercent(f.player)==1,"Actual equipment refresh records worn mitts");
  byte[] history=Native950FeatureState.stored(f.player).get(180);ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.stored(f.player).encode(new DataOutputStream(bytes));Native950FeatureState decoded=Native950FeatureState.decodeSaved(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));check(Arrays.equals(history,decoded.get(180)),"Exact appended ownership bit survives saved envelope");Native950FeatureState.put(f.player,180,decoded.get(180));check(Native950CookingBoosts.outfitPercent(f.player)==1,"Restored ownership supplies inherited bonus");
  Native950FeatureState.put(f.player,180,Native950SkillingOutfitHistory.encode((1L<<47)|(1L<<46)|1L,4));check(Native950CookingBoosts.outfitPercent(f.player)==0,"Existing Diviner and Blacksmith flags never imply Cooking ownership");check(Native950SkillingOutfitHistory.mask(Native950FeatureState.stored(f.player).get(180))==((1L<<47)|(1L<<46)|1L),"Pre-existing roles preserved at exact offsets");
  byte[] invalid={2,8,9};Native950FeatureState.put(f.player,180,invalid);wear(f,Equipment.SLOT_HANDS,25184);f.player.getEquipment().refresh(Equipment.SLOT_HANDS);wear(f,Equipment.SLOT_HANDS,775);check(Native950CookingBoosts.outfitPercent(f.player)==0&&Arrays.equals(invalid,Native950FeatureState.stored(f.player).get(180)),"Unknown saved history cannot grant or overwrite mitts ownership");
  try{Native950SkillingOutfitHistory.encode(1L<<49,0);throw new AssertionError("Future bit accepted");}catch(IllegalArgumentException expected){check(true,"Bit49 remains reserved");}
  for(int mask=0;mask<16;mask++){reset(f);wear(f,Equipment.SLOT_HANDS,25184);f.player.getEquipment().refresh(Equipment.SLOT_HANDS);wear(f,Equipment.SLOT_HANDS,775);int[] ids={25180,25181,25182,25183},slots={0,4,7,10};for(int i=0;i<4;i++)if((mask&(1<<i))!=0)wear(f,slots[i],ids[i]);int pieces=Integer.bitCount(mask)+1;check(Native950CookingBoosts.outfitPercent(f.player)==pieces+(pieces==5?1:0),"Every companion outfit subset has exact inherited bonus "+mask);}
 }
 static void awards(Native950ProductionUiAcceptance.Fixture f){
  reset(f);wear(f,9,25184);f.player.getEquipment().refresh(9);wear(f,9,775);wear(f,0,34924);wear(f,4,25181);wear(f,7,25182);wear(f,10,25183);WorldObject range=f.station(9682);f.give(317,1);double xp=f.xp(Skills.COOKING);check(Native950Cooking.start(f.player,range,317,1),"Actual range action accepts inherited full outfit");f.run(8);check(f.amount(315)==1&&near(f.xp(Skills.COOKING)-xp,31.8),"Real food receives exact six percent once");
  f.clear();f.give(53120,1);f.run(2);xp=f.xp(Skills.COOKING);Native950ProductionProteansAcceptance.protein(f,range,53120,0,1);f.run(8);check(f.amount(53120)==0&&near(f.xp(Skills.COOKING)-xp,500*1.06),"Protean protein uses the same persistent inherited outfit");
 }
}
