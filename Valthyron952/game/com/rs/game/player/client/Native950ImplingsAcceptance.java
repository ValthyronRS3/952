package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.actions.hunter.FlyingEntityHunter.FlyingEntities;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
import java.util.function.IntUnaryOperator;
/** Actual cache and original scheduler; every ordinary impling and every wiki jar-page loot row (SKILLS11P2 hunter), no account/socket writes. */
public final class Native950ImplingsAcceptance {
 static int captured,lootRows;
 public static void main(String[] args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));Native950World world=Native950World.getInstance();
  world.execute(()->{try(Native950ThievingHunterAcceptance.Fixture f=new Native950ThievingHunterAcceptance.Fixture()){
   require(Native950Implings.verifyCacheBindings(),"Impling cache bindings unavailable");
   World.removeNative950Npc(f.npc);f.npc=null;f.clear();f.give(10010,1);
   require(f.items.equip(f.player.getInventory().getItems().getThisItemSlot(10010),10010).moved==1,"Net equip failed");
   // SKILLS11P2 hunter: wiki "Impling netting" + each impling/jar page (the 910 net-only catch and bucket loot are gone).
   require(Native950HunterRareImplings.drifted().isEmpty(),"Impling loot names drifted: "+Native950HunterRareImplings.drifted());
   for(Native950HunterRareImplings.Kind k:Native950HunterRareImplings.kinds())if(k.ordinary){
    require(Native950HunterRareImplings.supported(k),"Impling not pinned "+k.name);
    int giel=k.npcIds[0],puroId=k.puro.iterator().next();
    // Gielinor: level gate, reach, miss, jar catch at the wiki Gielinor XP (net wielded, full bag).
    f.clear();f.npc=NPC.createNative950Diagnostic(giel,f.player.transform(1,0,0));world.addDiagnosticNpc(f.npc);
    require(Native950Hunter.isCatchable(f.npc,1)&&!Native950Hunter.isCatchable(f.npc,2),"Impling menu mapping "+k.name);
    f.give(11260,1);
    f.level(Skills.HUNTER,k.level-1);require(!Native950Hunter.start(f.player,f.npc,1),"Level gate missing "+k.name);f.level(Skills.HUNTER,99);
    double xp=f.player.getSkills().getXp(Skills.HUNTER);
    f.npc.setLocation(f.player.transform(5,0,0));require(!Native950Hunter.start(f.player,f.npc,1),"Remote catch accepted");f.npc.setLocation(f.player.transform(1,0,0));
    require(f.player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(f.npc,1,k,b->99)),"Failed catch start");f.ticks(4);
    require(f.player.getInventory().containsItem(11260,1)&&f.player.getSkills().getXp(Skills.HUNTER)==xp,"Miss consumed/rewarded");
    for(int i=1;i<28;i++)if(f.player.getInventory().getItem(i)==null)f.player.getInventory().items.set(i,new Item(1511,1));
    require(f.player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(f.npc,1,k,b->0)),"Full bag jar exchange refused");f.ticks(4);
    require(f.player.getInventory().containsItem(k.jar,1)&&!f.player.getInventory().containsItem(11260,1)&&f.player.getSkills().getXp(Skills.HUNTER)-xp==k.xp&&f.npc.hasFinished(),"Jar capture/Gielinor XP wrong "+k.name);captured++;
    world.clearNativeNpcs();
    // Gielinor without a jar and without a net: the jar table is rolled straight into the backpack, no jar.
    f.clear();f.player.getEquipment().getItems().set(3,null);
    f.npc=NPC.createNative950Diagnostic(giel,f.player.transform(1,0,0));world.addDiagnosticNpc(f.npc);xp=f.player.getSkills().getXp(Skills.HUNTER);
    require(Native950Hunter.start(f.player,f.npc,1),"Barehanded jarless catch refused "+k.name);
    f.player.getActionManager().forceStop();
    require(f.player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(f.npc,1,k,b->0)),"Barehanded catch start "+k.name);f.ticks(4);
    Native950HunterRareImplings.Line first=k.main.get(0);
    if(k.jar==15513)require(f.player.getInventory().containsItem(first.item,first.min),"Spirit direct loot wrong");
    else require(f.player.getInventory().containsItem(first.item,first.min)&&!f.player.getInventory().containsItem(k.jar,1)&&!f.player.getInventory().containsItem(11260,1),"Direct loot wrong "+k.name);
    require(f.player.getSkills().getXp(Skills.HUNTER)-xp==k.xp,"Barehanded Gielinor XP wrong "+k.name);captured++;
    world.clearNativeNpcs();
    // Puro-Puro id: net and empty jar required, Puro-Puro XP.
    f.clear();f.npc=NPC.createNative950Diagnostic(puroId,f.player.transform(1,0,0));world.addDiagnosticNpc(f.npc);f.give(11260,1);
    require(!Native950Hunter.start(f.player,f.npc,1),"Puro-Puro catch without a net accepted "+k.name);
    f.give(10010,1);require(f.items.equip(f.player.getInventory().getItems().getThisItemSlot(10010),10010).moved==1,"Net equip failed");
    f.player.getInventory().deleteItem(11260,1);require(!Native950Hunter.start(f.player,f.npc,1),"Puro-Puro catch without a jar accepted "+k.name);
    f.give(11260,1);xp=f.player.getSkills().getXp(Skills.HUNTER);
    require(f.player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(f.npc,1,k,b->0)),"Puro-Puro catch start");f.ticks(4);
    require(f.player.getInventory().containsItem(k.jar,1)&&f.player.getSkills().getXp(Skills.HUNTER)-xp==k.puroXp,"Puro-Puro XP wrong "+k.name);captured++;
    world.clearNativeNpcs();f.npc=null;
    // Every jar-page row, looted with a pinned roll: the row's item at its minimum quantity, the jar kept (9/10).
    int offset=0;
    for(int row=0;row<k.main.size();row++){
     Native950HunterRareImplings.Line line=k.main.get(row);
     f.clear();f.give(k.jar,1);int source=f.player.getInventory().getItems().getThisItemSlot(k.jar);double before=f.player.getSkills().getXp(Skills.HUNTER);
     final int pick=offset;final Native950HunterRareImplings.Kind kind=k;final boolean[] first1={true};
     require(Native950Implings.loot(f.player,source,k.jar,3,b->{if(first1[0]){first1[0]=false;require(b==kind.total,"main roll bound");return pick;}return b==10||b==100?1:0;}),"Loot row refused "+k.name+"/"+row);
     require(f.player.getInventory().containsItem(line.item,line.min)&&f.player.getInventory().containsItem(11260,1)&&!f.player.getInventory().containsItem(k.jar,1),"Wrong loot output "+k.name+"/"+line.name);
     require(f.player.getSkills().getXp(Skills.HUNTER)==before,"Jar opening awarded catch XP");lootRows++;offset+=line.weight;
    }
   }
   // Spirit impling charms: 2/3 of catches are charms looted on the spot (gold x6 here), no spirit jar, the jar kept (9/10).
   {Native950HunterRareImplings.Kind spirit=Native950HunterRareImplings.forJar(15513);
    f.clear();f.npc=NPC.createNative950Diagnostic(7866,f.player.transform(1,0,0));world.addDiagnosticNpc(f.npc);f.give(11260,1);
    final int[] seq={0,1,0,1};final int[] at={0};
    require(f.player.getActionManager().setAction(new Native950HunterRareImplings.CatchAction(f.npc,1,spirit,b->at[0]<seq.length?seq[at[0]++]:0)),"Spirit catch start");f.ticks(4);
    require(f.player.getInventory().containsItem(12158,6)&&f.player.getInventory().containsItem(11260,1)&&!f.player.getInventory().containsItem(15513,1),"Spirit charms not auto-looted");
    world.clearNativeNpcs();f.npc=null;}
   f.clear();Item firstJar=new Item(11238,1);f.player.getInventory().items.set(0,firstJar);f.player.getInventory().items.set(5,new Item(11238,1));
   require(Native950InventoryMenu.usesOrdinaryOperations(11238),"Impling jar bypasses ordinary inventory route");
   require(Native950Implings.loot(f.player,5,11238,3,rolls(0,1)),"Selected duplicate impling jar refused");
   require(f.player.getInventory().getItem(0)==firstJar&&f.player.getInventory().getItems().getNumberOf(11238)==1,"Loot consumed another duplicate jar");
   require(!Native950Implings.loot(f.player,5,11238,3,rolls(0,1)),"Stale selected jar looted another copy");
   f.clear();Item firstButterfly=new Item(10020,1);f.player.getInventory().items.set(0,firstButterfly);f.player.getInventory().items.set(5,new Item(10020,1));
   require(Native950Hunter.release(f.player,5,10020,1),"Selected duplicate butterfly refused");
   require(f.player.getInventory().getItem(0)==firstButterfly&&f.player.getInventory().getItems().getNumberOf(10020)==1,"Release consumed another butterfly");
   require(!Native950Hunter.release(f.player,5,10020,1),"Stale selected butterfly released another copy");
   f.clear();f.give(11238,1);for(int i=1;i<28;i++)f.player.getInventory().items.set(i,new Item(1511,1));
   require(!Native950Implings.loot(f.player,0,11238,3,rolls(0,1)),"Full backpack consumed jar");require(f.player.getInventory().containsItem(11238,1)&&!f.player.getInventory().containsItem(946,1),"Full backpack lost/duplicated rewards");
   f.player.getInventory().items.set(1,null);require(Native950Implings.loot(f.player,0,11238,3,rolls(0,1)),"Freed slot failed to resume");
   require(!Native950Implings.loot(f.player,0,11238,3,rolls(0,1)),"Stale jar action accepted");
   f.clear();f.give(11238,1);f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canAddInventoryItem(int id,int amount){return false;}});
   require(!Native950Implings.loot(f.player,0,11238,3,rolls(0,1)),"Controller veto consumed jar");require(f.player.getInventory().containsItem(11238,1),"Controller lost jar");f.player.getControlerManager().forceStop();
   f.clear();f.give(15513,1);require(Native950Implings.loot(f.player,0,15513,3,rolls(0,0,1)),"Spirit jar opening refused");require(f.player.getInventory().containsItem(12155,25)&&!f.player.getInventory().containsItem(12158,1),"Spirit jar must roll its jar page (pouch x25), charms only on capture");
   f.clear();f.give(11238,1);f.player.setHitpoints(1);require(Native950Implings.loot(f.player,0,11238,3,rolls(0,0)),"Broken jar failed");require(!f.player.getInventory().containsItem(11260,1)&&f.player.getHitpoints()==1,"Broken jar returned/caused death");
   world.clearNativeNpcs();
  }return null;}).get(120,TimeUnit.SECONDS);
  require(CoresManager.getNative950Scheduler().failed()==0,"Scheduler failed");
  System.out.println("PASS: "+captured+" impling captures (jar/Gielinor, barehanded direct loot, Puro-Puro net+jar), "+lootRows+" wiki jar-page loot rows; requirements, miss, reach, full inventory replacement, atomic loot rollback/resume, controller/stale guards, Spirit charm and nonlethal broken jar");
 }
 static IntUnaryOperator rolls(int... values){int[] at={0};return bound->{int value=at[0]<values.length?values[at[0]++]:0;if(value<0||value>=bound)throw new AssertionError("Test roll "+value+" exceeds "+bound);return value;};}
 static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
