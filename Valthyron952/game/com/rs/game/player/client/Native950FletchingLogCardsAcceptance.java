package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS15 fletching: a log's backpack Craft opens the retail "Choose a tool" (1179) first, with the Tinderbox card before
 * the Knife and, next to a lit fire, the Add to bonfire card after it (wiki Fire#Lighting, Bonfire#Adding logs,
 * File:Bonfire logs craft menu.png). Real encrypted backpack clicks, pause responses and ticks through
 * {@link Native950ProductionUiAcceptance.Fixture}. The chooser accessor is reached reflectively so the same class runs
 * against master's classes as the negative control (there the Make-X opens directly and check 1 fails).
 */
public final class Native950FletchingLogCardsAcceptance {
 private static int checks;
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){run(f);}return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS: log Craft chooser cards "+checks+" checks");
 }
 /** The open chooser's card item ids in slot order (empty on master, where the accessor does not exist). */
 public static int[] icons(Native950ProductionMenu m){try{return (int[])m.getClass().getMethod("toolIcons").invoke(m);}catch(ReflectiveOperationException absent){return new int[0];}}
 /** Picks the Knife card of the chooser a log's Craft now opens first; a no-op when the Make-X is already open (a log without cards). */
 public static void knife(Native950ProductionUiAcceptance.Fixture f){
  if(f.menu().isNativeOpen())return;int[] icons=icons(f.menu());
  for(int i=0;i<icons.length;i++)if(icons[i]==946){f.response(1179,12+5*i);return;}
  throw new AssertionError("No Knife card on the log's chooser: "+Arrays.toString(icons));
 }
 private static void run(Native950ProductionUiAcceptance.Fixture f){
  f.level(Skills.FLETCHING,99);f.level(Skills.FIREMAKING,99);
  f.clear();f.give(946,1);f.give(1511,5);f.run(2);f.button(1511,1);
  check(f.menu().isToolSelectionOpen()&&!f.menu().isNativeOpen(),"Craft on logs opens the retail Choose a tool before any Make-X (wiki Fire: select Craft on the logs, then Tinderbox in the dialogue box)");
  int[] away=icons(f.menu());
  check(away.length>=2&&away[0]==590&&index(away,946)>0&&index(away,24291)<0,"Tinderbox card first, Knife after it (File:Bonfire logs craft menu.png), no bonfire card away from a fire: "+Arrays.toString(away));
  knife(f);check(f.menu().isNativeOpen()&&f.menu().currentCategoryId()==6947,"Knife card opens the log's genuine native wood grid");
  f.nativeButton(1371,14,-1,-1);check(f.menu().isToolSelectionOpen()&&!f.menu().isNativeOpen()&&Arrays.equals(icons(f.menu()),away),"Make-X tool button reopens the chooser with the same cards");
  f.response(1179,13);check(f.menu().isToolSelectionOpen(),"Forged card component ignored");
  f.nativeButton(1179,12,-1,-1);check(f.menu().isToolSelectionOpen(),"Card requires its actual pause response");
  WorldTile origin=new WorldTile(f.player);double xp=f.player.getSkills().getXp(Skills.FIREMAKING);
  f.response(1179,12);check(!f.menu().isOpen()&&!f.menu().isToolSelectionOpen(),"Tinderbox card closes the chooser");
  for(int i=0;i<12&&World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR)==null;i++)tick(f,1);
  WorldObject fire=World.getObjectWithSlot(origin,Region.OBJECT_SLOT_FLOOR);
  check(fire!=null&&Native950Firemaking.isFireObject(fire)&&fire.getId()==Native950FiremakingCatalog.row(1511).fireObjectId,"Tinderbox card lights the clicked logs through the backpack Light route (fire "+Native950FiremakingCatalog.row(1511).fireObjectId+")");
  check(f.amount(1511)==4&&f.player.getSkills().getXp(Skills.FIREMAKING)>xp,"Lighting consumed one log and awarded Firemaking XP");
  tick(f,3);check(f.player.withinDistance(fire,1)&&Native950FiremakingCatalog.withinReach(f.player,fire),"Player stands within reach of the new fire");
  f.button(1511,1);
  int[] near=icons(f.menu());
  check(f.menu().isToolSelectionOpen()&&near.length==away.length+1&&near[0]==590&&index(near,946)>0&&near[near.length-1]==24291,"Next to a fire the chooser adds the Add to bonfire card last (wiki Bonfire; the production pages unchanged): "+Arrays.toString(near));
  xp=f.player.getSkills().getXp(Skills.FIREMAKING);
  f.response(1179,12+5*(near.length-1));check(!f.menu().isOpen()&&!f.menu().isToolSelectionOpen(),"Add to bonfire card closes the chooser");
  tick(f,16);check(f.amount(1511)<4&&f.player.getSkills().getXp(Skills.FIREMAKING)>xp,"Add to bonfire burns the clicked logs on the reachable fire");
  f.input.walking();tick(f,2);int before=f.amount(1511);
  f.button(1511,1);check(f.menu().isToolSelectionOpen(),"Chooser reopens");f.nativeButton(1179,100,-1,-1);check(!f.menu().isOpen()&&!f.menu().isToolSelectionOpen(),"Chooser Close relinquishes the session");
  f.response(1179,12);tick(f,6);check(f.amount(1511)==before&&!f.menu().isOpen(),"Stale card response cannot light anything");
  f.button(1511,1);f.input.walking();f.response(1179,12);tick(f,6);check(!f.menu().isOpen()&&f.amount(1511)==before,"Movement cancels the chooser before a card acts");
  // A fletchable that is not a log keeps the direct Make-X: the cards belong to burnable logs only.
  f.clear();f.give(50,1);f.give(1777,1);f.run(2);
  String[] options=ItemDefinitions.getItemDefinitions(50).inventoryOptions;int string=-1;
  if(options!=null)for(int i=0;i<options.length&&i<5;i++)if("String".equalsIgnoreCase(options[i]))string=i+1;
  if(string>0){f.button(50,string);check(f.menu().isNativeOpen()&&!f.menu().isToolSelectionOpen()&&icons(f.menu()).length==0,"Unstrung shortbow String opens the Make-X directly, no log cards");}
  else System.out.println("note: unstrung shortbow 50 has no backpack String option; direct Make-X check skipped");
 }
 /** A game tick with the world task queue: lighting defers its ignition one task tick (the firemaking fixture does the same). */
 private static void tick(Native950ProductionUiAcceptance.Fixture f,int count){for(int i=0;i<count;i++){com.rs.game.tasks.WorldTasksManager.processTasks();f.run(1);}}
 private static int index(int[] icons,int icon){for(int i=0;i<icons.length;i++)if(icons[i]==icon)return i;return -1;}
 private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);System.out.println("ok "+checks+" "+why);}
}
