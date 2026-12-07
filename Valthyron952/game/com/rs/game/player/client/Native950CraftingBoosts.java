package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.function.IntSupplier;

/** Artisan outfit's additive experience and modified bandana's banked material saving. */
public final class Native950CraftingBoosts {
    private static final int[][] PIECES={{Equipment.SLOT_HAT,25185,32281},{Equipment.SLOT_CHEST,25186},{Equipment.SLOT_LEGS,25187},{Equipment.SLOT_FEET,25188},{Equipment.SLOT_HANDS,25189}};
    /** Raw leather/hide/cloth materials used by current Crafting rows, excluding finished armour and untanned hides. */
    private static final int[] MATERIALS={1741,1743,1745,2505,2507,2509,3224,3470,6155,6289,10820,24374,25545,41217,41223,48025,56075,57456,59001,60778};
    static IntSupplier rolls=()->com.rs.utils.Utils.random(10000);
    private Native950CraftingBoosts(){ }
    private static boolean wearing(Player p,int slot,int id){Item item=p==null||p.getEquipment()==null?null:p.getEquipment().getItem(slot);return item!=null&&item.getId()==id&&Native950CraftingAssets.item(id);}
    static int outfitPercent(Player p){
        int pieces=0;for(int[] row:PIECES)for(int i=1;i<row.length;i++)if(wearing(p,row[0],row[i])){pieces++;break;}
        return pieces+(pieces==5?1:0);
    }
    static void experience(Player p,double base){double bonus=base*outfitPercent(p)/100.0+Native950CraftingPerks.experienceBonus(p,base);if(bonus>0)p.getSkills().addXp(Skills.CRAFTING,bonus);}
    static boolean material(int id){for(int candidate:MATERIALS)if(id==candidate)return Native950CraftingAssets.item(id);return false;}
    /** Multi-material blends have no documented choice rule; ordinary leather/cloth rows have exactly one eligible kind. */
    static int savedInput(Native950Production.Recipe recipe,Item[] inputs){
        if(recipe==null||recipe.skill!=Skills.CRAFTING||inputs==null||!(recipe.label.startsWith("Sew:")||recipe.label.startsWith("Craft:")||recipe.label.startsWith("Weave:")||recipe.label.startsWith("Wrap:")||recipe.label.startsWith("Line:")))return -1;
        return oneMaterial(inputs);
    }
    private static int oneMaterial(Item[] inputs){
        int chosen=-1;for(Item item:inputs)if(material(item.getId())){if(chosen>=0&&chosen!=item.getId())return -1;chosen=item.getId();}return chosen;
    }
    static void completed(Player p,Native950Production.Recipe recipe,Item[] inputs){
        experience(p,recipe.xp);
        Native950CraftingPerks.completed(p,recipe,inputs);
        if(!wearing(p,Equipment.SLOT_HAT,32281))return;int saved=savedInput(recipe,inputs);
        save(p,saved);
    }
    static void tailored(Player p,Item[] inputs){if(wearing(p,Equipment.SLOT_HAT,32281))save(p,oneMaterial(inputs));}
    private static void save(Player p,int saved){
        if(saved<0||rolls.getAsInt()>=500)return;
        Native950CookingBoosts.bankOrDrop(p,saved);
        p.sendFilteredMessage("Your modified artisan's bandana saves a piece of "+Native950Production.name(saved).toLowerCase(java.util.Locale.ROOT)+" and sends it to your bank.");
    }
    static void verifyCacheBindings(){
        String[] names={"Artisan's bandana","Modified artisan's bandana","Artisan's top","Artisan's legs","Artisan's boots","Artisan's gloves"};
        int n=0;for(int[] row:PIECES)for(int i=1;i<row.length;i++){int id=row[i];if(!Native950CraftingAssets.item(id)||!names[n++].equals(Native950Production.name(id)))throw new IllegalStateException("Changed950 artisan outfit "+id);}
    }
}
