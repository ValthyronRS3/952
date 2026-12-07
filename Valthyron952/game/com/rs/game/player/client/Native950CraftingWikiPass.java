package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;

/**
 * Crafting RS3-wiki pass (26 Sep 2026; wiki pages and the wiki's recipe bucket in temp/crafting). Rows come from
 * resources/native950/crafting-wikipass-950.tsv and are applied after the fourth pass:
 * <ul>
 *   <li>record rows expose a 950 production record through a trigger family. Unlike the fourth-pass reader this one
 *       honours the whole record: a production-only record's own award (param2696/2697), the secondary skill
 *       requirement (param2641 category, param2646 level), the secondary award (param2698/2699), the record's own
 *       cadence (param5446, used when the row gives none), and quest (2641=61) or unlock (2641=62) gates;</li>
 *   <li>{@code hand} rows carry a wiki recipe that has no usable record (pre-nature amulet at a furnace);</li>
 *   <li>{@code delay}/{@code drop} rows correct cadence or remove an earlier row where the wiki disagrees.</li>
 * </ul>
 * Quest and unlock gates are enforced only when this port can answer them (a quest it implements); every other gate
 * is listed by {@link #unenforced()} so the report can state it, as Fletching does for its records.
 */
final class Native950CraftingWikiPass {
    private Native950CraftingWikiPass(){}

    static final int EXTRA_FINE_SAND=48674,CLAY_RING_UNFIRED=20052,CLAY_RING_FULL_XP_LEVEL=4;
    /** Extra fine sand: "Either 0 or 1 extra fine sand will be produced, with an average of 0.1" per kilogram. */
    private static final Map<Integer,Integer> SANDSTONE_KG=new HashMap<>();
    static{SANDSTONE_KG.put(6971,1);SANDSTONE_KG.put(6973,2);SANDSTONE_KG.put(6975,5);SANDSTONE_KG.put(6977,10);}
    static final int SAND_PERCENT_PER_KG=10;

    /** Backpack options that name their own family; "Craft" keeps the fourth-pass families. */
    private static final String[] OPTION_FAMILIES={"Grind","Mould","Facet","Socket","Wrap","Line","Inlay","Sharpen",
            "Smooth","Carve","Chisel","Crush","Combine","Restore","Create book","Craft armour",
            "Make-Shield","Fix"}; // SKILLS15 crafting: tribal mask "Make-Shield", ripped darkmeyer "Fix"
    static String optionFamily(String operation){
        if(operation==null)return null;
        for(String option:OPTION_FAMILIES)if(option.equalsIgnoreCase(operation))return option+":";
        return null;
    }
    /** "Add <x>" steps: urn runes and gems, and the orb added to a battlestaff ("Add to battlestaff"). */
    static boolean addRow(Native950Production.Recipe r){return r.label.startsWith("Urn rune:")||r.label.startsWith("Urn gem:")||r.label.startsWith("Add:");}
    static boolean optionRow(Native950Production.Recipe r){
        for(String option:OPTION_FAMILIES)if(r.label.startsWith(option+":"))return true;
        return false;
    }

    private static Object store;
    private static List<Native950Production.Recipe> rows=Collections.emptyList();
    private static Map<String,String> unenforced=Collections.emptyMap();

    /** Applies the drop/delay corrections to the earlier rows and appends this pass's rows. */
    static synchronized List<Native950Production.Recipe> apply(List<Native950Production.Recipe> earlier){
        List<Native950Production.Recipe> list=new ArrayList<>(earlier);
        List<String[]> table=table();
        for(String[] row:table){
            if(row[0].equals("drop"))list.removeIf(r->matches(r,row[1],number(row,2),row.length>3&&!row[3].trim().isEmpty()?number(row,3):-1));
            if(row[0].equals("delay"))for(ListIterator<Native950Production.Recipe> it=list.listIterator();it.hasNext();){
                Native950Production.Recipe r=it.next();
                if(matches(r,row[1],number(row,2),row.length>4&&!row[4].trim().isEmpty()?number(row,4):-1))it.set(r.withDelay(number(row,3)));
            }
        }
        list.addAll(extra(table));
        return list;
    }
    private static boolean matches(Native950Production.Recipe r,String family,int output,int input){
        if(!r.label.startsWith(family+":")||r.produced().length==0||r.produced()[0].getId()!=output)return false;
        return input<0||r.usesInput(input);
    }

    private static List<Native950Production.Recipe> extra(List<String[]> table){
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return Collections.emptyList();
        if(store==Cache.STORE)return rows;
        List<Native950Production.Recipe> built=new ArrayList<>();Map<String,String> open=new LinkedHashMap<>();
        for(String[] row:table){
            String kind=row[0];
            if(kind.equals("drop")||kind.equals("delay")||kind.equals("object")||kind.equals("npc")||kind.equals("sequence")||kind.equals("item")||kind.equals("tailor"))continue;
            Native950Production.Recipe r=kind.equals("hand")?hand(row,open):record(kind,number(row,1),number(row,2),
                    cell(row,3).equals("-")?-1:number(row,3),ids(cell(row,4)),ids(cell(row,5)),outputs(cell(row,6)),cell(row,7),open);
            // Optional ninth column: the wiki's experience where the record holds a per-step or placeholder value.
            if(r!=null&&!kind.equals("hand")&&!cell(row,8).isEmpty()&&!cell(row,8).startsWith("#"))r=r.withXp(Double.parseDouble(cell(row,8)));
            if(r==null)throw new IllegalStateException("Crafting wiki-pass row does not resolve on this cache: "+String.join(" ",row));
            built.add(r);
        }
        store=Cache.STORE;rows=Collections.unmodifiableList(built);unenforced=Collections.unmodifiableMap(open);
        return rows;
    }

    /** A pinned material; unlike a product it may be a noted form (the seed bag's Croesus fungi are stackable notes). */
    static boolean material(int id){
        if(Native950CraftingAssets.item(id))return true;
        if(id<1||id>65534||!Native950CraftingAssets.pin("item",id,19,8))return false;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        return d.loaded&&d.name!=null&&!"null".equalsIgnoreCase(d.name)&&d.lendTemplateId<0&&d.bindTemplateId<0&&d.shardTemplateId<0;
    }
    /** Tailoring rows: {product record, wiki thread, XP x10 override or 0}. */
    static List<int[]> tailorRows(){
        List<int[]> list=new ArrayList<>();
        for(String[] row:table())if(row[0].equals("tailor"))list.add(new int[]{number(row,1),number(row,2),number(row,3)});
        return list;
    }
    /** True for a row this pass added (checked by Native950CraftingWikiPassAcceptance rather than the older generic loops). */
    static synchronized boolean added(Native950Production.Recipe r){Native950Crafting.recipes();return rows.contains(r)||Native950CraftingSkills15.wikiPassCopy(r);} // SKILLS15 crafting: re-animated copies stay wiki rows
    /** The raw membership test (no rebuild), for the SKILLS15 pass while Native950Crafting.recipes() is assembling. */
    static synchronized boolean addedRow(Native950Production.Recipe r){return rows.contains(r);}
    /** Wiki gates this port cannot enforce, keyed by recipe label. */
    static synchronized Map<String,String> unenforced(){Native950Crafting.recipes();return unenforced;}

    /** Production categories (params 2640/2641/2696/2698) on this engine's skills. */
    static int categorySkill(int category){
        if(category==4)return Skills.MAGIC;
        if(category==27)return Skills.INVENTION;
        if(category==28)return Skills.ARCHAEOLOGY;
        return Native950CraftingFourthPass.skillOf(category);
    }

    private static Native950Production.Recipe record(String family,int product,int animation,int delay,int[] prefer,
            int[] extraTools,Item[] returns,String gateSpec,Map<String,String> open){
        if(!Native950CraftingAssets.item(product))return null;
        if(animation!=-1&&!Native950CraftingAssets.pin("sequence",animation,20,7))return null;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(product);
        if(d.getCSOpcode(2640,0)!=11)return null;
        int output=d.getCSOpcode(2989,product);
        if(!Native950CraftingAssets.item(output))return null;
        ItemDefinitions out=ItemDefinitions.getItemDefinitions(output);
        // A production-only record that carries its own award is the one the game pays.
        ItemDefinitions award=output!=product&&d.getCSOpcode(2697,-1)>=0?d:out;
        int level=d.getCSOpcode(2645,0),quantity=d.getCSOpcode(2653,1);
        if(level<1||level>120||quantity<1||quantity>1000)return null;
        int ticks=delay>=0?delay:d.getCSOpcode(5446,3);
        if(ticks<1||ticks>2500)return null; // masterwork components run up to 1,000 ticks (wiki)
        int awardSkill=award.getCSOpcode(2696,-1)<0?Skills.CRAFTING:categorySkill(award.getCSOpcode(2696,-1));
        if(awardSkill<0)return null;
        int xp=Math.max(0,award.getCSOpcode(2697,-1));
        int secondCategory=award.getCSOpcode(2698,0),secondXp=Math.max(0,award.getCSOpcode(2699,0));
        int requirement=d.getCSOpcode(2641,0),requirementValue=d.getCSOpcode(2646,0);

        List<Item> ingredients=new ArrayList<>();
        for(int i=0;i<10;i++){
            int input=d.getCSOpcode(2655+i,0),amount=d.getCSOpcode(2665+i,0);
            if(input==0)continue;
            if(!material(input)||amount<1||amount>100000)return null;
            ingredients.add(new Item(input,amount));
        }
        List<int[]> interchangeable=new ArrayList<>();
        for(int i=0;i<10;i++){
            int struct=d.getCSOpcode(2675+i,0);
            if(struct==0)continue;
            if(!Native950CraftingAssets.pin("struct",struct,22,5))return null;
            RS3GeneralRequirementMap map=RS3GeneralRequirementMap.getMap(struct);
            if(map==null)return null;
            List<Integer> chosen=new ArrayList<>();int amount=0;
            for(int want:prefer)for(int n=0;n<10;n++){
                int input=map.getIntValue(2655+n),count=map.getIntValue(2665+n);
                if(input!=want||count<1||count>100000||!Native950CraftingAssets.item(input))continue;
                if(amount==0)amount=count;
                if(amount==count&&!chosen.contains(input))chosen.add(input);
            }
            if(chosen.isEmpty())return null;
            ingredients.add(new Item(chosen.get(0),amount));
            if(chosen.size()>1){int[] ids=new int[chosen.size()];for(int n=0;n<ids.length;n++)ids[n]=chosen.get(n);interchangeable.add(ids);}
        }
        if(ingredients.isEmpty())return null;
        Set<Integer> tools=new LinkedHashSet<>();
        for(int i=0;i<3;i++){int tool=d.getCSOpcode(2650+i,0);if(tool>0)tools.add(tool);}
        for(int tool:extraTools)tools.add(tool);
        for(int tool:tools)if(!Native950CraftingAssets.item(tool))return null;
        int[] toolIds=new int[tools.size()];int n=0;for(int tool:tools)toolIds[n++]=tool;
        List<Item> produced=new ArrayList<>();produced.add(new Item(output,quantity));
        for(Item item:returns){if(!Native950CraftingAssets.item(item.getId()))return null;produced.add(item);}

        String label=family+": "+out.name;
        Native950Production.Recipe r=new Native950Production.Recipe(label,Skills.CRAFTING,level,
                awardSkill==Skills.CRAFTING?xp/10.0:0,animation,ticks,ingredients.toArray(new Item[0]),produced.toArray(new Item[0]),toolIds);
        for(int[] ids:interchangeable)r=r.withAlternatives(ids[0],ids);
        // Another skill's award (the dark ice shards pay Smithing) or the second award (birdhouses pay Fletching).
        int secondSkill=-1,secondLevel=1;double secondAward=0;
        if(awardSkill!=Skills.CRAFTING){secondSkill=awardSkill;secondAward=xp/10.0;}
        else if(secondCategory!=0&&categorySkill(secondCategory)>=0&&categorySkill(secondCategory)!=Skills.CRAFTING){
            secondSkill=categorySkill(secondCategory);secondAward=secondXp/10.0;
        }
        int requirementSkill=requirement==61||requirement==62||requirement==0?-1:categorySkill(requirement);
        if(requirement!=0&&requirement!=61&&requirement!=62&&(requirementSkill<0||requirementValue<1||requirementValue>120))return null;
        if(requirementSkill>=0&&requirementSkill!=Skills.CRAFTING){
            if(requirementSkill==secondSkill)secondLevel=requirementValue;
            else r=r.withRequirement(requirementSkill,requirementValue);
        }
        if(secondSkill>=0)r=r.withSecondary(secondSkill,secondLevel,secondAward);
        Function<Player,String> gate=gate(gateSpec);
        if(gate==null&&requirement==61)gate=Native950FletchingGates.gate(61,requirementValue);
        if(gate==null&&family.equals("Craft armour"))gate=Native950CraftingAnima.gate(output);
        // Paired record 62/321 is Fletch Quest; only ten earned production milestones grant it.
        if(gate==null&&requirement==62&&requirementValue==321)gate=Native950FletchingMasterwork::refusal;
        if(gate==null&&requirement==62&&(requirementValue==323||requirementValue==324))gate=p->Native950CraftingMasterwork.refusal(p,requirementValue);
        if(gate==null&&requirement==62)gate=Native950CraftingSkills15.milestoneGate(requirementValue); // SKILLS15 crafting: milestone capes 62/10..18
        if(gate==null&&requirement==62)gate=Native950SlayerRewards.craftingGate(requirementValue); // SKILLS11P2 slayer: Slayer Learn unlocks (ring of slaying)
        if(output==Native950CraftingSkills15.KEYSTONE)gate=Native950CraftingSkills15.keystoneGate(gate); // SKILLS15 crafting: true skill mastery
        if(gate!=null)r=r.withGate(gate);
        else if(requirement==61||requirement==62||!gateSpec.isEmpty())open.put(label,describe(requirement,requirementValue,gateSpec));
        return Native950CraftingAssets.withMetalBankIfNeeded(r);
    }

    /** {@code hand}: family, output[:n], animation, delay, level, xp, inputs (id:n,...), tools, returns, gate. */
    private static Native950Production.Recipe hand(String[] row,Map<String,String> open){
        String family=cell(row,1);Item[] outputs=outputs(cell(row,2));
        int animation=number(row,3),delay=number(row,4),level=number(row,5);double xp=Double.parseDouble(cell(row,6));
        Item[] inputs=outputs(cell(row,7));int[] tools=ids(cell(row,8));Item[] returns=outputs(cell(row,9));String gateSpec=cell(row,10);
        if(outputs.length!=1||inputs.length==0||(animation!=-1&&!Native950CraftingAssets.pin("sequence",animation,20,7)))return null;
        for(Item i:outputs)if(!Native950CraftingAssets.item(i.getId()))return null;
        for(Item i:inputs)if(!Native950CraftingAssets.item(i.getId()))return null;
        for(Item i:returns)if(!Native950CraftingAssets.item(i.getId()))return null;
        for(int t:tools)if(!Native950CraftingAssets.item(t))return null;
        List<Item> produced=new ArrayList<>(Arrays.asList(outputs));produced.addAll(Arrays.asList(returns));
        String label=family+": "+ItemDefinitions.getItemDefinitions(outputs[0].getId()).name;
        Native950Production.Recipe r=new Native950Production.Recipe(label,Skills.CRAFTING,level,xp,animation,delay,inputs,produced.toArray(new Item[0]),tools);
        int[] skill=skillGate(gateSpec);
        if(skill!=null)return Native950CraftingAssets.withMetalBankIfNeeded(r.withRequirement(skill[0],skill[1]));
        Function<Player,String> gate=gate(gateSpec);
        if(gate!=null)r=r.withGate(gate);else if(!gateSpec.isEmpty())open.put(label,describe(0,0,gateSpec));
        return Native950CraftingAssets.withMetalBankIfNeeded(r);
    }
    /** "skill:NAME:LEVEL" - a second skill the wiki requires without paying it (the blessed flask's Herblore 118). */
    private static int[] skillGate(String spec){
        if(spec==null||!spec.startsWith("skill:"))return null;
        String[] part=spec.split(":");
        for(int i=0;i<Skills.SKILL_NAME.length;i++)if(Skills.SKILL_NAME[i].equalsIgnoreCase(part[1]))return new int[]{i,Integer.parseInt(part[2])};
        throw new IllegalStateException("Unknown skill in crafting wiki-pass gate: "+spec);
    }

    /** "quest:KEY" (completed) or "queststart:KEY" (started); null when this port cannot answer it. */
    private static Function<Player,String> gate(String spec){
        if(spec==null||spec.isEmpty())return null;
        String[] part=spec.split(":",2);
        if(part.length<2||!(part[0].equals("quest")||part[0].equals("queststart")))return null;
        final int key=Integer.parseInt(part[1].trim().split(" ")[0]);
        if(!Native950QuestRegistry.implemented(key))return null;
        final boolean started=part[0].equals("queststart");
        return p->{
            int status=Native950QuestRegistry.status(p,key);
            if(started?status>=1:status==2)return null;
            Native950QuestCatalog.Quest quest=Native950QuestCatalog.get(key);
            String name=quest==null||quest.name.isEmpty()?"a quest":quest.name;
            return started?"You need to have started "+name+" to make this.":"You need to complete "+name+" to make this.";
        };
    }
    private static String describe(int requirement,int value,String spec){
        if(!spec.isEmpty()){
            String[] part=spec.split(":",2);
            if(part.length==2&&(part[0].equals("quest")||part[0].equals("queststart"))){
                int key=Integer.parseInt(part[1].trim().split(" ")[0]);Native950QuestCatalog.Quest q=Native950QuestCatalog.get(key);
                return (part[0].equals("quest")?"completed ":"started ")+(q==null?"quest "+key:q.name);
            }
            return part.length==2?part[1]:spec;
        }
        if(requirement==61){Native950QuestCatalog.Quest q=Native950QuestCatalog.get(value);return "completed "+(q==null?"quest "+value:q.name);}
        return "unlock 62/"+value;
    }

    // ---------------------------------------------------------------- item on scenery

    /** Clay or porcelain clay on a water source, or a Crafting material on the station that works it. */
    static boolean acceptsItemOnObject(Player p,com.rs.game.WorldObject object,int itemId){
        if(object==null)return false;
        if(Native950PortableCrafter.isCrafter(object))return Native950CraftingProtean.hide(itemId)||!crafterChoices(p,object,itemId).isEmpty();
        if(Native950HerbloreWater.isSource(object)){for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.label.startsWith("Water:")&&r.usesInput(itemId))return true;return false;}
        return Native950Crafting.isStation(object)&&!stationChoices(p,object,itemId).isEmpty();
    }
    /** "Simply use the item on the crafter": every crafter option's rows that use this item (Portable crafter). */
    private static List<Native950ProductionMenu.Choice> crafterChoices(Player p,com.rs.game.WorldObject object,int itemId){
        if(p!=null&&Native950CraftingProtean.hide(itemId))return Native950CraftingProtean.choices(p,object,p.getInventory().items.lookupSlot(itemId));
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        if(p==null)return list;
        for(Native950Production.Recipe r:Native950Crafting.recipes()){
            boolean fits=false;for(String op:new String[]{"Craft","Cut Gems","Clay Crafting","Tan Leather"})fits|=Native950PortableCrafter.family(r,op);
            if(!fits||!(r.usesInput(itemId)||Native950CraftingLongProjects.uses(r,itemId)))continue;
            list.add(Native950CraftingLongProjects.handles(r)?Native950CraftingLongProjects.choice(p,r,object):new Native950ProductionMenu.Choice(Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")",r,n->Native950PortableCrafter.start(p,object,r,n)));
        }
        return list;
    }
    static List<Native950ProductionMenu.Choice> itemOnObjectChoices(Player p,com.rs.game.WorldObject object,int itemId){
        if(object!=null&&Native950PortableCrafter.isCrafter(object))return crafterChoices(p,object,itemId);
        if(object!=null&&Native950HerbloreWater.isSource(object)){
            List<Native950ProductionMenu.Choice> list=new ArrayList<>();
            for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.label.startsWith("Water:")&&r.usesInput(itemId))
                list.add(new Native950ProductionMenu.Choice(Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")",r,n->startWater(p,object,r,n)));
            return list;
        }
        return stationChoices(p,object,itemId);
    }
    private static List<Native950ProductionMenu.Choice> stationChoices(Player p,com.rs.game.WorldObject object,int itemId){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        if(p==null)return list;
        for(Native950ProductionMenu.Choice c:Native950Crafting.choices(p,object))if(c.recipe()!=null&&(c.recipe().usesInput(itemId)||Native950CraftingLongProjects.uses(c.recipe(),itemId)))list.add(c);
        return list;
    }
    private static boolean startWater(Player p,com.rs.game.WorldObject object,Native950Production.Recipe r,int amount){
        // Same reach as filling a bucket: the object corner can be more than two tiles from the square the player stands on.
        if(p==null||r==null||amount<1||amount>10000||!Native950Crafting.recipes().contains(r)||!Native950WaterFilling.available(p,object))return false;
        p.faceObject(object);
        return p.getActionManager().setAction(new Native950ProductionAction(r,amount){
            @Override protected boolean environment(Player player){return Native950WaterFilling.available(player,object);}
        });
    }

    // ---------------------------------------------------------------- clockmaker's bench (POH workshop)

    /** Clockmaker's bench 1-4 (objects 138136-138139); 0 for anything else. */
    static int clockmakerTier(com.rs.game.WorldObject o){
        if(o==null||o.getId()<138136||o.getId()>138139||!Native950CraftingAssets.pin("object",o.getId(),16,8))return 0;
        return o.getId()-138135;
    }
    static List<Native950ProductionMenu.Choice> clockmakerChoices(Player p,com.rs.game.WorldObject bench){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();int tier=clockmakerTier(bench);
        for(Native950Production.Recipe r:Native950Crafting.recipes()){
            if(!r.label.startsWith("Clockmaker")||r.label.charAt(10)-'0'>tier)continue;
            list.add(new Native950ProductionMenu.Choice(Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")",r,n->startBench(p,bench,r,n)));
        }
        return list;
    }
    private static boolean startBench(Player p,com.rs.game.WorldObject bench,Native950Production.Recipe r,int n){
        if(p==null||r==null||n<1||n>10000||clockmakerTier(bench)==0||!Native950Crafting.recipes().contains(r))return false;
        p.setNextFaceWorldTile(bench);
        return p.getActionManager().setAction(new Native950ProductionAction(r,n){
            @Override protected boolean environment(Player player){return clockmakerTier(bench)>0&&Native950Mining.current(bench)&&Native950Mining.inReach(player,bench);}
        });
    }

    // ---------------------------------------------------------------- Wizard Jalarast

    static final int JALARAST=16172;
    static boolean isJalarast(com.rs.game.npc.NPC npc,int option){
        return npc!=null&&npc.isNative950()&&npc.getId()==JALARAST&&option==2&&Native950CraftingAssets.pin("npc",JALARAST,18,7)
                &&"Trade".equalsIgnoreCase(npc.getNative950MenuOption(2));
    }
    static List<Native950ProductionMenu.Choice> jalarastChoices(Player p,com.rs.game.npc.NPC npc){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        for(Native950Production.Recipe r:Native950Crafting.recipes())if(r.label.startsWith("Splitbark:"))
            list.add(new Native950ProductionMenu.Choice(Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")",r,n->{
                if(n<1||n>28||!isJalarast(npc,2))return;
                Native950FaceLock.lock(p,npc);
                p.getActionManager().setAction(new Native950ProductionAction(r,n){
                    @Override protected boolean environment(Player player){return isJalarast(npc,2)&&!npc.hasFinished()&&player.withinDistance(npc,4);}
                });
            }));
        return list;
    }

    // ---------------------------------------------------------------- Pyrelord: Immense Heat

    static final int GOLD_BAR=2357,IMMENSE_HEAT_SCROLL=12829;
    /**
     * Pyrelord "Immense Heat": "smelts a gold bar into an item of jewellery without the need of a furnace, provided they
     * have the required Crafting level. Players can only create one piece of jewellery per scroll" (Pyrelord).
     */
    static final class ImmenseHeat implements Native950FamiliarSpecials.Move {
        @Override public String refusal(Player p){
            if(!p.getInventory().containsItem(GOLD_BAR,1))return "You need a gold bar for your pyrelord to smelt.";
            return goldJewellery(p).isEmpty()?"You have nothing your pyrelord could make into jewellery.":null;
        }
        @Override public String apply(Player p){
            Native950ProductionMenu menu=p.getInterfaceManager().getNative950ProductionMenu();
            if(menu!=null)menu.openChoices("Immense Heat",goldJewellery(p));
            return "Your pyrelord's immense heat is ready to shape one piece of jewellery.";
        }
    }
    static List<Native950ProductionMenu.Choice> goldJewellery(Player p){
        List<Native950ProductionMenu.Choice> list=new ArrayList<>();
        for(Native950Production.Recipe r:Native950Crafting.recipes()){
            if(!r.label.startsWith("Jewellery:")||!r.usesInput(GOLD_BAR)||p.getSkills().getLevel(Skills.CRAFTING)<r.level)continue;
            boolean carried=true;for(Item i:r.consumed())carried&=p.getInventory().containsItem(i.getId(),i.getAmount());
            if(!carried)continue;
            list.add(new Native950ProductionMenu.Choice(Native950Production.name(r.produced()[0].getId())+" (level "+r.level+")",r,
                    n->p.getActionManager().setAction(new Native950ProductionAction(r,1))));
        }
        return list;
    }

    // ---------------------------------------------------------------- robust glass machine

    static final int PRIFDDINAS_GLASS_MACHINE=94067,CRYSTAL_GLASS=32845,MACHINE_LOAD=28,MACHINE_TICKS=11;
    /** Crystal-flecked sandstone melts only in the Prifddinas machine (Robust glass machine). */
    static boolean machineMakes(com.rs.game.WorldObject machine,Native950Production.Recipe r){
        return r.produced().length>0&&(r.produced()[0].getId()!=CRYSTAL_GLASS||machine.getId()==PRIFDDINAS_GLASS_MACHINE);
    }
    /**
     * "Fill": every sandstone of the chosen kind the player carries, up to a backpack of 28, becomes glass together
     * after 11 ticks ("All items are created in the same tick").
     */
    static final class MachineAction extends com.rs.game.player.actions.Action{
        private final com.rs.game.WorldObject machine;private final Native950Production.Recipe row;private boolean done;
        MachineAction(com.rs.game.WorldObject machine,Native950Production.Recipe row){this.machine=machine;this.row=row;}
        private Native950Production.Recipe load(Player p){
            int sand=row.consumed()[0].getId(),held=Math.min(MACHINE_LOAD,p.getInventory().getAmountOf(sand));
            if(held<1)return null;
            Item out=row.produced()[0];
            return new Native950Production.Recipe(row.label,row.skill,row.level,row.xp*held,row.animation,row.delay,
                    new Item[]{new Item(sand,held)},new Item[]{new Item(out.getId(),out.getAmount()*held)});
        }
        @Override public boolean start(Player p){
            Native950Production.Recipe batch=load(p);
            String refusal=batch==null?"You have no "+Native950Production.name(row.consumed()[0].getId()).toLowerCase()+" to put in the machine.":batch.refusal(p);
            if(refusal!=null){p.sendMessage(refusal);return false;}
            p.setNextFaceWorldTile(machine);p.sendMessage("You put the sandstone into the machine.");
            Native950CraftingSkills15.machineStarted(p,machine,row.consumed()[0].getId()); // SKILLS15 crafting: player 8528/25120 + machine loc 8527/25041
            setActionDelay(p,MACHINE_TICKS);return true;
        }
        @Override public boolean process(Player p){return !done&&Native950Crafting.inReach(p,machine);}
        @Override public int processWithDelay(Player p){
            done=true;Native950Production.Recipe batch=load(p);
            if(batch!=null&&batch.complete(p))p.sendMessage("The machine melts the sandstone into glass.");
            return -1;
        }
        @Override public void stop(Player p){setActionDelay(p,1);}
    }

    // ---------------------------------------------------------------- Crafting cape perk

    static final int THREAD=1734,CAPE_CUT_ALL_IN_10000=75;
    /** The same row with no thread tool and no thread material, for a player wearing the Crafting cape. */
    static Native950Production.Recipe withoutThread(Native950Production.Recipe r){return r.without(THREAD);}
    /**
     * "0.75% chance to cut all gems of the same type in the player's backpack at once": every further uncut gem of this
     * kind becomes its cut gem with its experience, in one exchange. Returns how many were cut.
     */
    static int cutAll(Player p,Native950Production.Recipe r){
        int uncut=r.consumed()[0].getId(),n=p.getInventory().getAmountOf(uncut);
        if(n<1||r.produced().length==0)return 0;
        Item cut=r.produced()[0];
        if(!Native950Skilling.exchange(p,new Item[]{new Item(uncut,n)},new Item[]{new Item(cut.getId(),cut.getAmount()*n)}))return 0;
        if(r.xp>0){p.getSkills().addXp(Skills.CRAFTING,r.xp*n);Native950CraftingBoosts.experience(p,r.xp*n);Native950SkillingPets.experience(p,Skills.CRAFTING,r.xp*n);}
        p.sendMessage("Your Crafting cape lets you cut all of your "+Native950Production.name(uncut).toLowerCase()+" at once.");
        return n;
    }

    // ---------------------------------------------------------------- completion rules

    /** Wiki rules applied to one completion: rolled extra fine sand, the clay ring's level-4 award. */
    static Native950Production.Recipe atCompletion(Player p,Native950Production.Recipe r){
        if(p==null||r==null||r.produced().length==0)return r;
        int product=r.produced()[0].getId();
        if(product==EXTRA_FINE_SAND){
            int kg=0;for(Item i:r.consumed(p)){Integer size=SANDSTONE_KG.get(i.getId());if(size!=null)kg+=size*i.getAmount();}
            int sand=0;for(int i=0;i<kg;i++)if(com.rs.utils.Utils.random(100)<SAND_PERCENT_PER_KG)sand++;
            return r.withProduced(sand==0?new Item[0]:new Item[]{new Item(EXTRA_FINE_SAND,sand)});
        }
        if(product==CLAY_RING_UNFIRED&&p.getSkills().getLevel(Skills.CRAFTING)<CLAY_RING_FULL_XP_LEVEL)return r.withXp(0);
        return r;
    }

    // ---------------------------------------------------------------- file

    private static List<String[]> table(){
        List<String[]> rows=new ArrayList<>();
        try(InputStream in=Native950CraftingWikiPass.class.getResourceAsStream("/native950/crafting-wikipass-950.tsv")){
            if(in==null)throw new IllegalStateException("Missing crafting-wikipass-950.tsv");
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
            String line;
            while((line=reader.readLine())!=null){
                if(line.trim().isEmpty()||line.startsWith("#"))continue;
                String[] cells=line.split("\t",-1);
                if(cells.length<2)throw new IllegalStateException("Malformed crafting wiki-pass row: "+line);
                rows.add(cells);
            }
        }catch(IOException e){throw new IllegalStateException(e);}
        return rows;
    }
    private static String cell(String[] row,int index){return index<row.length?row[index].trim():"";}
    private static int number(String[] row,int index){
        String value=cell(row,index);
        if(value.isEmpty())throw new IllegalStateException("Missing numeric cell "+index+" in "+Arrays.toString(row));
        return Integer.parseInt(value);
    }
    private static int[] ids(String value){
        if(value.isEmpty())return new int[0];
        String[] parts=value.split(",");int[] result=new int[parts.length];
        for(int i=0;i<parts.length;i++)result[i]=Integer.parseInt(parts[i].trim());
        return result;
    }
    private static Item[] outputs(String value){
        if(value.isEmpty())return new Item[0];
        String[] parts=value.split(",");Item[] result=new Item[parts.length];
        for(int i=0;i<parts.length;i++){String[] pair=parts[i].trim().split(":");result[i]=new Item(Integer.parseInt(pair[0]),pair.length>1?Integer.parseInt(pair[1]):1);}
        return result;
    }
}
