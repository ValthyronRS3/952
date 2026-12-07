package com.rs.game.player.client;
import com.rs.cache.loaders.InventionDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/** Dark Facet of Grace37171357: backpack Combine,85 Invention,7 Seren components and2000 XP. */
final class Native950GraceFacet {
 static final int CORE=53920;
 private Native950GraceFacet(){}
 static int component(){int slot=InventionDefinitions.getMaterialIndex(124);if(slot<0||slot>=Native950Invention.MATERIAL_SLOTS||!"Seren components".equals(Native950Invention.materialName(slot)))throw new IllegalStateException("Changed Seren component identity");return slot;}
 static Native950Production.Recipe recipe(){return new Native950Production.Recipe("Dark Facet of Grace",Skills.INVENTION,85,2000,-1,1,
  new Item[]{new Item(CORE),new Item(6573,10),new Item(32208,5)},new Item[]{new Item(53921)}).withGate(p->{String why=Native950Invention.requirement(p);return why!=null?why:Native950Invention.materials(p)[component()]<7?"You need seven Seren components.":null;});}
 static boolean open(Player p,int slot) {
  if(!Native950RunePouches.live(p)||slot<0||slot>=28)return true;Item core=p.getInventory().getItem(slot);if(!Native950Nexus.ordinary(core)||core.getId()!=CORE)return true;
  Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();if(menu==null)return true;
  Native950Production.Recipe recipe=recipe();menu.openChoices("Combine dark onyx core",Collections.singletonList(Native950ProductionMenu.Choice.nativeProduct("Dark Facet of Grace",53921,()->1,
    ()->p.getInventory().getItem(slot)!=core?"The core has changed.":recipe.refusal(p,p.getSkills().getLevel(Skills.INVENTION)),n->p.getActionManager().setAction(new Native950ProductionAction(recipe,1){
     protected boolean environment(Player player){return player.getInventory().getItem(slot)==core;}
     protected boolean complete(Player player){return craft(player,recipe);}
    }))));return true;
 }
 static boolean craft(Player p,Native950Production.Recipe recipe) {
  if(recipe.refusal(p,p.getSkills().getLevel(Skills.INVENTION))!=null)return false;
  int[] before=Native950Invention.materials(p),after=before.clone();after[component()]-=7;
  Native950Containers.EquipmentChange plan=Native950RunePouchCosts.plan(p,recipe.consumed(),recipe.produced());if(plan==null)return false;
  Native950FeatureState state=Native950FeatureState.stored(p);
  if(!Native950GraceOfTheElves.commit(p,plan,state,state,recipe.consumed(),recipe.produced(),()->Arrays.equals(before,Native950Invention.materials(p))&&recipe.refusal(p,p.getSkills().getLevel(Skills.INVENTION))==null,
   ()->Native950Invention.restoreMaterials(p,after)))return false;
  p.getSkills().addXp(Skills.INVENTION,2000);return true;
 }
}
