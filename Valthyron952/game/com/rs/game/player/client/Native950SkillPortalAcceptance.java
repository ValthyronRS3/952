package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.player.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

public final class Native950SkillPortalAcceptance {
 static int checks;
 static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  try{Native950World.getInstance().execute(()->{run();return null;}).get(240,TimeUnit.SECONDS);}catch(Throwable e){e.printStackTrace();System.exit(1);return;}
  System.out.println("PASS Native950SkillPortalAcceptance: "+checks+" native attunement, portal, requirement, fee and teleport checks");System.exit(0);
 }
 static void run(){try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
  Player p=f.player;f.level(Skills.HUNTER,17);f.give(44548,1);f.run(2);f.button(44548,3);f.response(1188,8);
  check(f.menu().isOpen(),"Backpack portal A opens initial destination chooser without Max Guild access");
  for(int page=0;page<3;page++)f.response(1188,23);f.response(1188,18);f.drain();
  check(Native950SkillPortals.selected(p,0)==12&&f.amount(44548)==0&&f.amount(44550)==1,"Native destination chooser binds necklace and attunes Puro-Puro");
  check(Native950SkillPortals.selected(p,1)==0,"Second portal remains separately unattuned");
  f.run(2);f.button(44550,3);f.response(1188,8);f.run(8);check(p.getX()==2592&&p.getY()==4319&&p.getPlane()==0,"Backpack Grace teleports to attuned Puro-Puro");
  check(p.getMoneyPouchValue()==0,"Initial attunement and subsequent teleport are free");
  f.level(Skills.DIVINATION,74);p.getSkills().setLevelWithoutRefresh(Skills.DIVINATION,99);check(Native950SkillPortals.refusal(p,5)!=null,"Boosted Divination cannot bypass portal requirement");f.level(Skills.DIVINATION,75);check(Native950SkillPortals.refusal(p,5)==null,"Brilliant wisp portal uses published75 requirement");
  f.level(Skills.FISHING,67);p.getSkills().setLevelWithoutRefresh(Skills.FISHING,68);check(Native950SkillPortals.refusal(p,16)==null,"Deep Sea Fishing accepts boostable Fishing access");
  check(Native950SkillPortals.garden(p,0)!=null,"Garden retains Plague's End gate");Native950FarmingSpiritTreesAcceptance.quest(p,204,true);f.level(Skills.HUNTER,99);check(Native950SkillPortals.garden(p,0)==null&&Native950SkillPortals.garden(p,1)!=null,"One mastered skill opens first portal only");
  check(Native950SkillPortals.fee(p,0,5)==100000,"Retuning starts at100000 coins");for(int i=0;i<15;i++)f.level(i,99);check(Native950SkillPortals.garden(p,1)==null&&Native950SkillPortals.fee(p,0,5)==70000,"Fifteen mastered skills unlock second portal and discount");
  for(int i=0;i<Skills.SKILL_COUNT;i++)f.level(i,99);check(Native950SkillPortals.fee(p,0,5)==50000,"Retune fee floors at50000");check(Native950SkillPortals.fee(p,0,12)==0,"Retuning to current destination is free");
  p.setLocation(new WorldTile(2282,3333,1));World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.resetMasks();f.run(2);
  WorldObject portal=World.getRegion(p.getRegionId(),true).getObjectWithType(1,2281&63,3333&63,0);check(portal!=null&&portal.getId()==92239,"Actual mapped Max Guild portal exists");
  check(Native950SkillPortals.matches(portal,98306,p)&&!Native950SkillPortals.matches(portal,92246,p),"Only current personalized portal model matches");
  p.setMoneyPouchValue(50000);f.object(portal,2);f.run(3);check(f.menu().isOpen(),"Mapped portal Retune opens destination menu through native object packet");f.response(1188,23);f.response(1188,13);
  check(p.getMoneyPouchValue()==0&&Native950SkillPortals.selected(p,0)==5,"Retune debits exact discounted pouch fee");
  int word=p.getVarsManager().getValue(4772);check(((word>>>22)&31)==5,"Client varbit shows attuned first portal");
  check(!Native950SkillPortals.attune(p,0,8,()->Native950SkillPortals.beside(p,portal),null)&&Native950SkillPortals.selected(p,0)==5,"Unaffordable retune preserves destination");
  check(Native950SkillPortals.attune(p,1,16,()->true,null)&&p.getVarsManager().getBitValue(25055)==16,"Second portal first tuning is free and supports high packed bit");
  check(p.getVarsManager().getBitValue(25054)==5,"Second portal projection preserves first portal");
  check(Native950SkillPortals.teleport(p,1,()->true,false),"Deep Sea Fishing route starts");f.run(8);check(p.getX()==2135&&p.getY()==7106,"Deep Sea Fishing arrives beside actual mapped rowboat");
  for(int row=2;row<Native950SkillPortals.TILES.length;row++){if(row==15||row==18)continue;int[] tile=Native950SkillPortals.TILES[row];WorldTile at=new WorldTile(tile[0],tile[1],tile[2]);World.getRegion(at.getRegionId(),true);check(World.isFloorFree(at.getPlane(),at.getX(),at.getY(),1),"Mapped portal arrival is walkable: "+Native950SkillPortals.NAMES[row]);}
  p.setLocation(new WorldTile(2282,3333,1));World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.resetMasks();
  p.getEquipment().getItems().set(Equipment.SLOT_WEAPON,new Item(772));Native950FeatureState.put(p,224,new byte[]{1,11,16});f.run(3);f.object(portal,2);f.run(3);
  check(Native950FairyRingUi.view(p)!=null&&Native950InventionScreens.isOpen(p,784),"Actual portal Other Destination opens native fairy-ring wheels");
  Native950FairyRingUi.view(p).select(Native950FairyRingUi.row("AIQ"));f.nativeButton(784,23,-1,-1);f.run(3);
  check(p.matches(Native950FairyRings.NODES.get("AIQ").arrival)&&p.getMoneyPouchValue()==0,"Portal fairy-ring selection teleports free and records normal history");
  f.drain();check(f.transport.terminalFailure()==null,"Portal transport healthy");
 }}
}
