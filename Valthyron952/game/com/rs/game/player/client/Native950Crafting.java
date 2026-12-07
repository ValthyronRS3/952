package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.crafting.LeatherCrafting.LeatherData;
import com.rs.game.player.actions.crafting.Spinning.SpinningItem;
import java.util.*;

/** Ordinary910 Crafting families, with the paired950 cache's current product records. */
public final class Native950Crafting {
    private Native950Crafting(){}
    public static void verifyCacheBindings(){Native950CraftingAssets.verifyAll();Native950CraftingBowProjects.verify();Native950CraftingChisel.verifyCacheBindings();Native950CraftingBoosts.verifyCacheBindings();Native950CraftingSkills15.verifyCacheBindings();if(recipes().size()!=EXPECTED_RECIPES)throw new IllegalStateException("Unexpected950 Crafting recipe count: "+recipes().size());}
    /** 726 after the wiki pass; SKILLS15 adds the round shield, three broodoo shields, four darkmeyer repairs and chima bowstring. */
    public static final int EXPECTED_RECIPES=735;
    private static Object store;
    private static List<Native950Production.Recipe> cached;
    // Product families from JewellerySmithing and CraftingRs3Dialogue; no legacy interface ids.
    static final int[] GOLD={1635,1637,1639,1641,1643,1645,6575,1654,1656,1658,1660,1662,1664,6577,1673,1675,1677,1679,1681,1683,6579,11069,11072,11076,11085,11092,11115,11130};
    static final int[] GLASS={1919,4527,4525,229,6667,567,4542,10980,48960,48961};
    static final int[] POTTERY={1787,1789,1791,5352},FIRED={1931,2313,1923,5350};
    public static synchronized List<Native950Production.Recipe> recipes(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();
        if(store==Cache.STORE&&cached!=null)return cached;store=Cache.STORE;
        List<Native950Production.Recipe> list=new ArrayList<>();
        // Tools come from the record alone: plain leather needs a needle only, hard leather needs thread.
        for(LeatherData old:LeatherData.values())if(old.getFinalProduct()!=1169)add(list,"Sew",old.getFinalProduct(),25594,3,new Item[]{new Item(old.getLeatherId(),old.getLeatherAmount())});
        for(SpinningItem old:SpinningItem.values())for(int input:old.getBeforeId()){
            Native950Production.Recipe r=Native950CraftingAssets.product("Spin",old.getAfterId(),Skills.CRAFTING,896,3,new Item[]{new Item(input,1)});
            // Sinew/root alternatives become individually selectable recipes where the cache supports them.
            if(r!=null&&!containsProductAndInput(list,r))list.add(r);
        }
        for(int id:GOLD)add(list,"Jewellery",id,32626,3,new Item[]{new Item(2357,1)});
        // Furnace output is unstrung; blessed symbols in the old enum bypassed two separate operations.
        for(int id:new int[]{1714,1720,5525})add(list,"Silver",id,32626,3,new Item[]{new Item(2355,1)});
        for(int id:new int[]{1692,1694,1696,1698,1700,1702,6581,1716})add(list,"String",id,-1,1,new Item[]{new Item(1759,1)});
        for(int id:new int[]{1393,1395,1397,1399})add(list,"Battlestaff",id,-1,2,new Item[0]);
        for(int id:GLASS)add(list,"Glass",id,884,3,new Item[]{new Item(1775,1)},1785);
        for(int id:POTTERY)add(list,"Pottery",id,896,2,new Item[]{new Item(1761,1)});
        for(int id:FIRED)add(list,"Fire pottery",id,32626,5,new Item[0]);
        add(list,"Melt glass",1775,32626,3,new Item[]{new Item(1783,1)});
        // A fourth-pass row replaces an identical earlier row (same label and materials) rather than
        // duplicating it; the newer row is the one that carries the record's interchangeable inputs.
        for(Native950Production.Recipe r:Native950CraftingFourthPass.extra()){
            for(Iterator<Native950Production.Recipe> it=list.iterator();it.hasNext();){
                Native950Production.Recipe old=it.next();
                if(old.label.equals(r.label)&&Arrays.toString(old.consumed()).equals(Arrays.toString(r.consumed())))it.remove();
            }
            list.add(r);
        }
        // Crafting wiki pass: cadence corrections, dropped rows and the rows the fourth pass did not expose.
        list=Native950CraftingWikiPass.apply(list);
        // SKILLS15 crafting: hand-item sequences on the earlier rows, then the round shield, broodoo shields and darkmeyer repairs.
        list=Native950CraftingSkills15.apply(list);
        cached=Collections.unmodifiableList(list);return cached;
    }
    private static boolean containsProductAndInput(List<Native950Production.Recipe> list,Native950Production.Recipe r){
        for(Native950Production.Recipe old:list)if(old.label.equals(r.label)&&Arrays.toString(old.consumed()).equals(Arrays.toString(r.consumed())))return true;return false;
    }
    private static void add(List<Native950Production.Recipe> list,String group,int id,int anim,int delay,Item[] preferred,int... tools){
        Native950Production.Recipe r=Native950CraftingAssets.product(group,id,Skills.CRAFTING,anim,delay,preferred,tools);if(r!=null)list.add(r);
    }
    static final String[] INVENTORY_FAMILIES={"Sew:","Glass:","String:","Battlestaff:","Craft:","Cut gem:","Urn rune:"};
    private static boolean inventory(Native950Production.Recipe r){for(String family:INVENTORY_FAMILIES)if(r.label.startsWith(family))return true;return Native950CraftingWikiPass.optionRow(r)||Native950CraftingWikiPass.addRow(r);}
    public static List<Native950Production.Recipe> pair(int first,int second){
        List<Native950Production.Recipe> list=new ArrayList<>();if(first==second)return list;
        for(Native950Production.Recipe r:recipes())if(inventory(r)&&endpoint(r,first)&&endpoint(r,second))list.add(r);return list;
    }
    private static boolean endpoint(Native950Production.Recipe r,int id){if(r.usesInput(id))return true;for(int tool:r.tools())if(tool==id||Native950CraftingChisel.alias(tool,id))return true;return false;}
    /** True when a Crafting "Cut gem:" row cuts this uncut gem (the legacy Production gem row then stays hidden). */
    static boolean cutsGem(int uncut){for(Native950Production.Recipe r:recipes())if(r.label.startsWith("Cut gem:")&&r.usesInput(uncut))return true;return false;}
    public static List<Native950Production.Recipe> inventoryRecipes(int id,String operation){
        List<Native950Production.Recipe> list=new ArrayList<>();
        // "Craft" covers hides, gems, glass and cloth; the urn rune and gem steps carry their own "Add <rune/gem>";
        // the wiki pass's own backpack options (Grind, Mould, Facet...) each open only their own family.
        String own=Native950CraftingWikiPass.optionFamily(operation);
        if(own!=null){
            for(Native950Production.Recipe r:recipes())if(r.label.startsWith(own)&&r.usesInput(id))list.add(r);
            return list;
        }
        boolean rune=operation!=null&&operation.regionMatches(true,0,"Add ",0,4);
        if(!"Craft".equalsIgnoreCase(operation)&&!rune)return list;
        for(Native950Production.Recipe r:recipes()){
            boolean step=Native950CraftingWikiPass.addRow(r);
            if(!inventory(r)||rune!=step||Native950CraftingWikiPass.optionRow(r))continue;
            if(r.usesInput(id))list.add(r);
        }return list;
    }
    public static Native950ItemCatalog.Entry itemEntry(int id){
        boolean found=false;for(Native950Production.Recipe r:recipes())if(Native950CraftingAssets.includes(r,id)){found=true;break;}
        if(!found)return null;ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);String[] options=new String[5];
        for(int i=0;d.inventoryOptions!=null&&i<Math.min(5,d.inventoryOptions.length);i++)if(!inventoryRecipes(id,d.inventoryOptions[i]).isEmpty())options[i]=d.inventoryOptions[i];
        Native950ItemCatalog.Entry entry=Native950CraftingAssets.entry(id,options);
        // Noted materials (the seed bag's Croesus fungi) are admitted by the wiki pass's material check.
        if(entry==null&&Native950CraftingWikiPass.material(id))entry=new Native950ItemCatalog.Entry(id,d.name,d.isStackable(),options);
        return entry;
    }
    public static List<Native950ProductionMenu.Choice> inventoryChoices(Player p,List<Native950Production.Recipe> recipes){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();for(Native950Production.Recipe r:recipes)if(inventory(r)&&!Native950CraftingScripture.recipe(r))
            list.add(Native950CraftingLongProjects.handles(r)?Native950CraftingLongProjects.choice(p,r,null):Native950CraftingBowMaterials.owns(r)?Native950CraftingBowMaterials.choice(p,r):Native950CraftingBowProjects.handles(r)?Native950CraftingBowProjects.choice(p,r):new Native950ProductionMenu.Choice(label(r),r,n->startInventory(p,r,n)));return list;
    }
    public static boolean startInventory(Player p,Native950Production.Recipe r,int quantity){
        if(p==null||r==null||!recipes().contains(r)||!inventory(r)||quantity<1||quantity>10000)return false;
        if(Native950CraftingLongProjects.handles(r))return Native950CraftingLongProjects.start(p,r,null,quantity);
        if(Native950CraftingScripture.recipe(r))return false; // Restoration has the documented Yes/No transaction.
        if(Native950CraftingBowMaterials.owns(r))return Native950CraftingBowMaterials.start(p,r,quantity);
        if(Native950CraftingBowProjects.handles(r))return Native950CraftingBowProjects.start(p,r,quantity);
        return p.getActionManager().setAction(new Native950CraftingAction(r,quantity));
    }
    private static String station(WorldObject o){
        if(o==null||o.getType()<0||o.getType()>22||!(Native950SmithingWorkshopEffects.station(o)||Native950CraftingAssets.pin("object",o.getId(),16,8)))return "";
        ObjectDefinitions d=Native950SmithingWorkshopEffects.definition(o);if(!d.loaded||d.transforms!=null||d.sizeX<1||d.sizeX>16||d.sizeY<1||d.sizeY>16)return "";
        if("Spinning wheel".equalsIgnoreCase(d.name))return "Spin";
        // Retail names both forms of the wheel; the option string is "Form" on every one of them.
        if("Pottery wheel".equalsIgnoreCase(d.name)||"Potter's wheel".equalsIgnoreCase(d.name))return "Pottery";
        if("Pottery oven".equalsIgnoreCase(d.name))return "Fire pottery";
        if("Furnace".equalsIgnoreCase(d.name))return "Furnace";
        if("Loom".equalsIgnoreCase(d.name))return "Weave";
        if("Sand pit".equalsIgnoreCase(d.name)||"Sandpit".equalsIgnoreCase(d.name))return "Sand";
        if("Robust glass machine".equalsIgnoreCase(d.name))return "Glass machine";
        if("Woodcutting stump".equalsIgnoreCase(d.name))return "Stump"; // SKILLS15 crafting: Fremennik round shield ("Cut-wood")
        return "";
    }
    public static boolean isStation(WorldObject o){return !station(o).isEmpty();}
    public static boolean accepts(WorldObject o,int option){
        String kind=station(o);if(kind.isEmpty()||option<1||option>5)return false;
        String[] ops=Native950SmithingWorkshopEffects.definition(o).options;if(ops==null||option>ops.length)return false;String op=ops[option-1];
        // Some retail ovens carry "Use" instead of "Fire"; looms and sand pits have one option each.
        return kind.equals("Spin")?"Spin".equalsIgnoreCase(op):kind.equals("Pottery")?"Form".equalsIgnoreCase(op)
            :kind.equals("Fire pottery")?("Fire".equalsIgnoreCase(op)||"Use".equalsIgnoreCase(op))
            :kind.equals("Weave")?"Weave".equalsIgnoreCase(op)
            :kind.equals("Sand")?"Get sand from".equalsIgnoreCase(op)
            :kind.equals("Glass machine")?"Fill".equalsIgnoreCase(op)
            :kind.equals("Stump")?"Cut-wood".equalsIgnoreCase(op)
            :("Smelt".equalsIgnoreCase(op)||"Use".equalsIgnoreCase(op)||"Craft".equalsIgnoreCase(op));
    }
    public static boolean inReach(Player p,WorldObject o){
        return p!=null&&isStation(o)&&p.getNextWalkDirection()==-1&&!p.hasTeleported()&&Native950Mining.current(o)&&Native950Mining.inReach(p,o);
    }
    public static List<Native950ProductionMenu.Choice> choices(Player p,WorldObject o){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();if(!inReach(p,o))return list;String kind=station(o);
        for(Native950Production.Recipe r:recipes()){
            boolean matches=kind.equals("Furnace")?(r.label.startsWith("Jewellery:")||r.label.startsWith("Silver:")||r.label.startsWith("Melt glass:")):r.label.startsWith(kind+":");
            if(matches&&kind.equals("Glass machine")&&!Native950CraftingWikiPass.machineMakes(o,r))continue;
            if(matches&&(Native950CraftingAssets.hasPrimary(p,r)||Native950CraftingLongProjects.held(p,r)))list.add(Native950CraftingLongProjects.handles(r)?Native950CraftingLongProjects.choice(p,r,o):new Native950ProductionMenu.Choice(label(r),r,n->startStation(p,o,r,n)));
        }return list;
    }
    public static boolean startStation(Player p,WorldObject o,Native950Production.Recipe r,int quantity){
        if(p==null||r==null||quantity<1||quantity>10000||!recipes().contains(r)||!inReach(p,o))return false;
        String kind=station(o);boolean matches=kind.equals("Furnace")?(r.label.startsWith("Jewellery:")||r.label.startsWith("Silver:")||r.label.startsWith("Melt glass:")):r.label.startsWith(kind+":");
        if(!matches)return false;p.setNextFaceWorldTile(o);
        if(Native950CraftingLongProjects.handles(r))return Native950CraftingLongProjects.start(p,r,o,quantity);
        if(kind.equals("Glass machine"))return Native950CraftingWikiPass.machineMakes(o,r)&&p.getActionManager().setAction(new Native950CraftingWikiPass.MachineAction(o,r));
        return p.getActionManager().setAction(new Native950ProductionAction(r,quantity){@Override protected boolean environment(Player p){return inReach(p,o);}
            @Override protected boolean complete(Player p){Native950AchievementLumbridgeProduction.Receipt receipt=Native950AchievementLumbridgeProduction.capture(p,this,o,r);if(!super.complete(p))return false;Native950AchievementCrafting.station(p,o,r,receipt);return true;}});
    }
    private static String label(Native950Production.Recipe r){return Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")";}
}
