package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Fourth-pass ordinary Crafting content. Every row comes from
 * resources/native950/crafting-fourthpass-950.tsv; the 950 product record named there supplies the
 * level, base experience, materials, output quantity and tools, so no wiki or 910 number is retyped
 * here. The file only chooses which record to expose, through which trigger, with which animation
 * and cadence.
 */
final class Native950CraftingFourthPass {
    private Native950CraftingFourthPass(){}

    /** Production-category ids used by param2640/2641/2696, mapped onto this engine's Skills constants. */
    static int skillOf(int category){
        switch(category){
            case 7:return Skills.PRAYER;
            case 9:return Skills.HERBLORE;
            case 11:return Skills.CRAFTING;
            case 12:return Skills.RUNECRAFTING;
            case 13:return Skills.MINING;
            case 14:return Skills.SMITHING;
            case 15:return Skills.FISHING;
            case 16:return Skills.COOKING;
            case 18:return Skills.WOODCUTTING;
            case 19:return Skills.FLETCHING;
            case 21:return Skills.FARMING;
            case 22:return Skills.CONSTRUCTION;
            case 23:return Skills.HUNTER;
            case 24:return Skills.SUMMONING;
            case 26:return Skills.DIVINATION;
            default:return -1;
        }
    }

    /** Semi-precious gems can shatter below Crafting 50; low/high feed the skilling-success function. */
    static final int CRUSHED_GEM=1633,FORCED_SUCCESS_LEVEL=50;
    private static final Map<Integer,int[]> CRUSHABLE=new LinkedHashMap<>();
    static{
        CRUSHABLE.put(1625,new int[]{128,250,38});  // uncut opal   -> 3.8 XP when crushed
        CRUSHABLE.put(1627,new int[]{100,245,50});  // uncut jade   -> 5 XP
        CRUSHABLE.put(1629,new int[]{100,245,50});  // uncut red topaz
    }
    static boolean crushable(Native950Production.Recipe r){
        if(r==null||!r.label.startsWith("Cut gem:"))return false;
        for(Item i:r.consumed())if(CRUSHABLE.containsKey(i.getId()))return true;
        return false;
    }
    /** Wiki "Skilling success chance": interpolate, scale by 10,000 and roll against 0..2,550,000. */
    static int interpolate(int low,int high,int level){
        if(level<1)level=1;
        return low+(int)Math.floor(((long)(high-low)*(level-1))/98.0);
    }
    static boolean cutSucceeds(int uncut,int level,int roll){
        int[] row=CRUSHABLE.get(uncut);
        if(row==null)return true;
        if(level>=FORCED_SUCCESS_LEVEL)return true;
        long chance=10000L*interpolate(row[0],row[1],level);
        return roll<chance;
    }
    static double crushedXp(int uncut){int[] row=CRUSHABLE.get(uncut);return row==null?0:row[2]/10.0;}

    /** Thread spools hold five uses, four for hard-leather products (RS Wiki: Thread). */
    static final int THREAD=1734,HARD_LEATHER=1743;
    static boolean usesThread(Native950Production.Recipe r){
        if(r==null)return false;
        for(int tool:r.tools())if(tool==THREAD)return true;
        return false;
    }
    static int threadUses(Native950Production.Recipe r){
        for(Item i:r.consumed())if(i.getId()==HARD_LEATHER)return 4;
        return 5;
    }

    // ---------------------------------------------------------------- rows

    private static Object store;
    private static List<Native950Production.Recipe> cached;
    private static Map<String,Integer> rewardSkills=Collections.emptyMap();

    /** Additional rows appended to Native950Crafting.recipes(); never replaces an earlier pass row. */
    static synchronized List<Native950Production.Recipe> extra(){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();
        if(store==Cache.STORE&&cached!=null)return cached;
        List<Native950Production.Recipe> rows=new ArrayList<>();
        Map<String,Integer> skills=new HashMap<>();
        for(String[] row:table()){
            String family=row[0];
            if(family.equals("object")||family.equals("npc")||family.equals("sequence")||family.equals("item"))continue;
            Native950Production.Recipe r=record(family,number(row,1),number(row,2),number(row,3),
                    ids(cell(row,4)),ids(cell(row,5)),outputs(cell(row,6)),skills);
            if(r!=null)rows.add(r);
        }
        store=Cache.STORE;rewardSkills=Collections.unmodifiableMap(skills);
        cached=Collections.unmodifiableList(rows);return cached;
    }

    /** Rows whose reward experience belongs to another skill (urn rune steps) award it on completion. */
    static int rewardSkill(Native950Production.Recipe r){
        if(r==null)return -1;extra();
        Integer value=rewardSkills.get(r.label);
        return value==null?-1:value;
    }
    static double rewardXp(Native950Production.Recipe r){
        if(rewardSkill(r)<0)return 0;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(r.produced()[0].getId());
        int xp=d.getCSOpcode(2697,-1);
        return xp<0?0:xp/10.0;
    }

    /**
     * Decodes one 950 production record. Relaxations over Native950CraftingAssets.product, each of
     * which the plain reader rejects outright: a Runecrafting secondary requirement (param2641==12)
     * becomes a second level gate, a reward with no experience at all (tanning) becomes a 0 XP row,
     * and a reward whose experience belongs to another skill (urn rune steps) is recorded for the
     * action to award instead of Crafting experience.
     */
    private static Native950Production.Recipe record(String family,int product,int animation,int delay,
            int[] prefer,int[] extraTools,Item[] returns,Map<String,Integer> skills){
        if(!Native950CraftingAssets.item(product))return null;
        if(animation!=-1&&!Native950CraftingAssets.pin("sequence",animation,20,7))return null;
        if(delay<0||delay>20)return null;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(product);
        if(d.getCSOpcode(2640,0)!=11)return null;
        int output=d.getCSOpcode(2989,product);
        if(!Native950CraftingAssets.item(output))return null;
        ItemDefinitions reward=ItemDefinitions.getItemDefinitions(output);
        // Crafting wiki pass: a production-only record's own award (param2696/2697) wins over its output item's.
        if(output!=product&&d.getCSOpcode(2697,-1)>=0)reward=d;
        if(reward.getCSOpcode(2698,0)!=0)return null;
        int secondary=d.getCSOpcode(2641,0),secondaryLevel=d.getCSOpcode(2646,0);
        if(secondary!=0&&(secondary!=12||secondaryLevel<1||secondaryLevel>120))return null;
        int level=d.getCSOpcode(2645,0),quantity=d.getCSOpcode(2653,1);
        // Tanners provide a service with no Crafting requirement (RS3 Wiki: Tanner).
        // Their cache proxy level2 must not become a player level gate.
        if(family.equals("Tan")||family.equals("Tan dear")||family.equals("Tan free"))level=1;
        int rewardCategory=reward.getCSOpcode(2696,-1),xp=reward.getCSOpcode(2697,-1);
        int rewardSkill=rewardCategory<0?Skills.CRAFTING:skillOf(rewardCategory);
        if(rewardSkill<0)return null;
        if(xp<0)xp=0;
        if(level<1||level>120||quantity<1||quantity>1000)return null;

        List<Item> ingredients=new ArrayList<>();
        for(int i=0;i<10;i++){
            int input=d.getCSOpcode(2655+i,0),amount=d.getCSOpcode(2665+i,0);
            if(input==0)continue;
            if(!Native950CraftingAssets.item(input)||amount<1||amount>100000)return null;
            ingredients.add(new Item(input,amount));
        }
        List<int[]> interchangeable=new ArrayList<>();
        for(int i=0;i<10;i++){
            int struct=d.getCSOpcode(2675+i,0);
            if(struct==0)continue;
            if(!Native950CraftingAssets.pin("struct",struct,22,5))return null;
            RS3GeneralRequirementMap map=RS3GeneralRequirementMap.getMap(struct);
            if(map==null)return null;
            // Metal-bank and other alternative members are one choice per batch, not extra materials.
            List<Integer> chosen=new ArrayList<>();int amount=0;
            for(int want:prefer)for(int n=0;n<10;n++){
                int input=map.getIntValue(2655+n),count=map.getIntValue(2665+n);
                if(input!=want||count<1||count>100000||!Native950CraftingAssets.item(input))continue;
                if(amount==0)amount=count;
                if(amount==count&&!chosen.contains(input))chosen.add(input);
            }
            if(chosen.isEmpty())return null;
            ingredients.add(new Item(chosen.get(0),amount));
            if(chosen.size()>1){
                int[] family2=new int[chosen.size()];
                for(int n=0;n<chosen.size();n++)family2[n]=chosen.get(n);
                interchangeable.add(family2);
            }
        }
        if(ingredients.isEmpty())return null;

        Set<Integer> tools=new LinkedHashSet<>();
        for(int i=0;i<3;i++){int tool=d.getCSOpcode(2650+i,0);if(tool>0)tools.add(tool);}
        for(int tool:extraTools)tools.add(tool);
        for(int tool:tools)if(!Native950CraftingAssets.item(tool))return null;
        int[] toolIds=new int[tools.size()];int n=0;for(int tool:tools)toolIds[n++]=tool;

        List<Item> produced=new ArrayList<>();
        produced.add(new Item(output,quantity));
        for(Item item:returns){
            if(!Native950CraftingAssets.item(item.getId()))return null;
            produced.add(item);
        }
        String label=family+": "+ItemDefinitions.getItemDefinitions(output).name;
        boolean elsewhere=rewardSkill!=Skills.CRAFTING;
        Native950Production.Recipe r=new Native950Production.Recipe(label,Skills.CRAFTING,level,
                elsewhere?0:xp/10.0,animation,delay,ingredients.toArray(new Item[0]),
                produced.toArray(new Item[0]),toolIds);
        for(int[] choices:interchangeable)r=r.withAlternatives(choices[0],choices);
        if(secondary==12)r=r.withRequirement(Skills.RUNECRAFTING,secondaryLevel);
        if(elsewhere)skills.put(label,rewardSkill);
        return Native950CraftingAssets.withMetalBankIfNeeded(r);
    }

    // ---------------------------------------------------------------- tanning

    /** Only the "dearer" and the free tanner carry their own record family; everyone else is standard. */
    private static final int SBOTT=1041,REUBEN=32553;
    private static final int[] TANNERS={680,804,1041,2320,2824,20281,20778,24556,28212,32553};
    static boolean isTanner(NPC npc,int option){
        if(npc==null||option!=1||!npc.isNative950())return false;
        int id=npc.getId();boolean known=false;
        for(int candidate:TANNERS)if(candidate==id)known=true;
        if(!known||!Native950CraftingAssets.pin("npc",id,18,7))return false;
        // The pinned950 file is the only source of the menu; legacy NPC definitions are not admitted.
        return "Tan hide".equalsIgnoreCase(npc.getNative950MenuOption(1));
    }
    /** Lets the original spawn rows publish these tanners without opening their whole regions. */
    static boolean tannerCandidate(int id){
        for(int candidate:TANNERS)if(candidate==id)return Native950CraftingAssets.pin("npc",id,18,7);
        return false;
    }
    private static String tanFamily(int npcId){return npcId==SBOTT?"Tan dear:":npcId==REUBEN?"Tan free:":"Tan:";}
    static List<Native950Production.Recipe> tanning(int npcId){
        String family=tanFamily(npcId);
        List<Native950Production.Recipe> rows=new ArrayList<>();
        for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.label.startsWith(family))rows.add(r);
        return rows;
    }
    static List<Native950ProductionMenu.Choice> tannerChoices(Player p,NPC npc){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        if(p==null||npc==null||!isTanner(npc,1))return list;
        for(Native950Production.Recipe r:tanning(npc.getId()))
            if(Native950CraftingAssets.hasPrimary(p,r))
                list.add(Native950ProductionMenu.Choice.nativeRecipe(label(r),r,tanningDisplay(npc.getId(),r),n->startTanning(p,npc,r,n)));
        return list;
    }
    private static int tanningDisplay(int npcId,Native950Production.Recipe recipe){
        int category=npcId==SBOTT?6990:npcId==REUBEN?10594:6989;
        Native950ProductionUiCatalog.Category cards=Native950ProductionUiCatalog.byId(category);
        if(cards!=null)for(int display:cards.displayIds){
            if(Native950ProductionUiCatalog.outputId(display)!=recipe.produced()[0].getId())continue;
            ItemDefinitions definition=ItemDefinitions.getItemDefinitions(display);
            if(!recipe.usesInput(definition.getCSOpcode(2655,-1)))continue;
            return display;
        }
        throw new IllegalStateException("No exact native tanning card for "+npcId+":"+recipe.label);
    }
    static boolean startTanning(Player p,NPC npc,Native950Production.Recipe r,int quantity){
        if(p==null||npc==null||r==null||quantity<1||quantity>10000)return false;
        if(!isTanner(npc,1)||!tanning(npc.getId()).contains(r))return false;
        Native950FaceLock.lock(p,npc);
        return p.getActionManager().setAction(new Native950ProductionAction(r,quantity){
            @Override protected boolean environment(Player p){
                return isTanner(npc,1)&&!npc.hasFinished()&&!npc.isDead()
                    &&p.getNextWalkDirection()==-1&&!p.hasTeleported()
                    &&p.withinDistance(npc,4);
            }
        });
    }
    private static String label(Native950Production.Recipe r){
        int coins=0;
        for(Item i:r.consumed())if(i.getId()==995)coins=i.getAmount();
        return Native950Production.name(r.produced()[0].getId())+(coins>0?" ("+coins+" coins)":" (free)");
    }

    /** Hide-on-tanner: the hide the player selected must be the first material of an offered row. */
    static List<Native950Production.Recipe> hideRecipes(NPC npc,int itemId){
        List<Native950Production.Recipe> rows=new ArrayList<>();
        if(!isTanner(npc,1))return rows;
        for(Native950Production.Recipe r:tanning(npc.getId()))
            for(Item i:r.consumed())if(i.getId()==itemId&&itemId!=995){rows.add(r);break;}
        return rows;
    }

    // ---------------------------------------------------------------- file

    private static List<String[]> table(){
        List<String[]> rows=new ArrayList<>();
        try(InputStream in=Native950CraftingFourthPass.class.getResourceAsStream("/native950/crafting-fourthpass-950.tsv")){
            if(in==null)throw new IllegalStateException("Missing crafting-fourthpass-950.tsv");
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
            String line;
            while((line=reader.readLine())!=null){
                if(line.isEmpty()||line.startsWith("#"))continue;
                String[] cells=line.split("\t",-1);
                if(cells.length<2)throw new IllegalStateException("Malformed crafting fourth-pass row: "+line);
                rows.add(cells);
            }
        }catch(IOException e){throw new IllegalStateException(e);}
        return rows;
    }
    static int rowCount(){int n=0;for(String[] row:table()){String f=row[0];if(!f.equals("object")&&!f.equals("npc")&&!f.equals("sequence")&&!f.equals("item"))n++;}return n;}
    private static String cell(String[] row,int index){return index<row.length?row[index].trim():"";}
    private static int number(String[] row,int index){
        String value=cell(row,index);
        if(value.isEmpty())throw new IllegalStateException("Missing numeric cell "+index+" in "+Arrays.toString(row));
        return Integer.parseInt(value);
    }
    private static int[] ids(String value){
        if(value.isEmpty())return new int[0];
        String[] parts=value.split(",");
        int[] result=new int[parts.length];
        for(int i=0;i<parts.length;i++)result[i]=Integer.parseInt(parts[i].trim());
        return result;
    }
    private static Item[] outputs(String value){
        if(value.isEmpty())return new Item[0];
        String[] parts=value.split(",");
        Item[] result=new Item[parts.length];
        for(int i=0;i<parts.length;i++){
            String[] pair=parts[i].trim().split(":");
            result[i]=new Item(Integer.parseInt(pair[0]),pair.length>1?Integer.parseInt(pair[1]):1);
        }
        return result;
    }
}
