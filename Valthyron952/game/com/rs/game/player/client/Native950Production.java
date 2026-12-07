package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.fletching.Fletching;
import com.rs.game.player.actions.fletching.defs.Fletchables;
import com.rs.game.player.actions.crafting.GemCutting.Gem;
import com.rs.game.player.actions.herblore.HerbCleaning.Herbs;
import com.rs.game.player.actions.herblore.Herblore;
import java.util.*;
import java.io.InputStream;
import java.security.MessageDigest;

/** Ordinary910 recipes on the native inventory boundary; ActionManager remains the scheduler. */
public final class Native950Production {
    private Native950Production() { }
    public static final class Recipe {
        public final String label;
        public final int skill, level, animation, delay;
        public final double xp;
        private final Item[] consumed, produced;
        private final int[] tools;
        private final Map<Integer,int[]> alternatives=new LinkedHashMap<>();
        /** Optional quest/unlock gate; returns a refusal line or null. Fourth pass (Fletching). */
        private java.util.function.Function<Player,String> gate;
        private boolean metalBank;
        public Recipe withMetalBank(){Recipe copy=copy();copy.metalBank=true;return copy;}
        // A few950 records (the Herblore crush of a primal fruit) gate on and pay a second skill.
        private int secondarySkill=-1,secondaryLevel=0;
        private double secondaryXp=0;
        // A few950 records (Crafting) carry a second skill REQUIREMENT with no award of its own.
        private int requirementSkill=-1,requirementLevel=0;
        public Recipe(String label,int skill,int level,double xp,int animation,int delay,
                      Item[] consumed,Item[] produced,int... tools) {
            if (label==null || label.isEmpty() || skill<0 || skill>=29 || level<1 || xp<0
                    || !Double.isFinite(xp) || animation < -1 || delay<0 || consumed==null
                    || consumed.length==0 || produced==null || tools==null)
                throw new IllegalArgumentException("Invalid production recipe");
            this.label=label;this.skill=skill;this.level=level;this.xp=xp;this.animation=animation;this.delay=delay;
            this.consumed=copy(consumed);this.produced=copy(produced);this.tools=tools.clone();
        }
        private static Item[] copy(Item[] items) {
            Item[] result=new Item[items.length];
            for(int i=0;i<items.length;i++) {
                Item item=items[i];
                if(item==null || item.getId()<1 || item.getId()>65534 || item.getAmount()<1
                        || item.getAttributes()!=null || item.getCharges()!=0 || item.getInventionData()!=null) throw new IllegalArgumentException("Invalid recipe item");
                result[i]=new Item(item);
            }
            return result;
        }
        /** Alternatives are immutable recipe data; each completion resolves one entire material batch. */
        public Recipe withAlternatives(int canonical,int... choices) {
            if(!amounts().containsKey(canonical)||choices==null||choices.length==0)throw new IllegalArgumentException("Missing alternative input");
            LinkedHashSet<Integer> ids=new LinkedHashSet<>();ids.add(canonical);
            for(int id:choices){if(id<1||id>65534||(id!=canonical&&amounts().containsKey(id)))throw new IllegalArgumentException("Overlapping alternative input");ids.add(id);}
            for(Map.Entry<Integer,int[]> e:alternatives.entrySet())if(e.getKey()!=canonical)for(int id:e.getValue())if(ids.contains(id))throw new IllegalArgumentException("Overlapping alternative family");
            Recipe result=copy();
            int[] values=new int[ids.size()];int i=0;for(int id:ids)values[i++]=id;
            result.alternatives.put(canonical,values);return result;
        }
        /** Wraps the recipe in a quest/unlock precondition that is rechecked before every batch. */
        public Recipe withGate(java.util.function.Function<Player,String> refusal) {
            if(refusal==null)throw new IllegalArgumentException("Missing recipe gate");
            Recipe result=copy();result.gate=refusal;return result;
        }
        public boolean gated(){return gate!=null;}
        /** Every interchangeable material id, so an owner can verify them against its own pins. */
        public int[] alternativeIds(){
            LinkedHashSet<Integer> ids=new LinkedHashSet<>();
            for(int[] family:alternatives.values())for(int id:family)ids.add(id);
            int[] result=new int[ids.size()];int i=0;for(int id:ids)result[i++]=id;return result;
        }
        /** One copy helper; every derived recipe keeps EVERY extra field of the original. */
        private Recipe copy() {
            Recipe result=new Recipe(label,skill,level,xp,animation,delay,consumed,produced,tools);
            for(Map.Entry<Integer,int[]> e:alternatives.entrySet())result.alternatives.put(e.getKey(),e.getValue().clone());
            result.gate=gate;result.metalBank=metalBank;
            result.secondarySkill=secondarySkill;result.secondaryLevel=secondaryLevel;result.secondaryXp=secondaryXp;
            result.requirementSkill=requirementSkill;result.requirementLevel=requirementLevel;
            return result;
        }
        /** Native production records may present either of the real XP skills (for example primal fruit pulp). */
        public boolean awardsSkill(int candidate){return candidate==skill||candidate==secondarySkill&&secondaryXp>0;}
        /** A second skill requirement and award, checked and paid in the same completion as the primary one. */
        public Recipe withSecondary(int skill,int level,double xp) {
            if(skill<0||skill>=29||skill==this.skill||level<1||level>120||xp<0||!Double.isFinite(xp))throw new IllegalArgumentException("Invalid secondary skill award");
            Recipe result=copy();result.secondarySkill=skill;result.secondaryLevel=level;result.secondaryXp=xp;return result;
        }
        /** Same recipe with another cadence (Crafting wiki pass: per-recipe "ticks"), keeping every extra field. */
        public Recipe withDelay(int ticks) {
            if(ticks<0||ticks>1000)throw new IllegalArgumentException("Invalid recipe delay");
            Recipe base=copy();Recipe result=new Recipe(label,skill,level,xp,animation,ticks,consumed,produced,tools);
            result.alternatives.putAll(base.alternatives);result.gate=gate;result.metalBank=metalBank;
            result.secondarySkill=secondarySkill;result.secondaryLevel=secondaryLevel;result.secondaryXp=secondaryXp;
            result.requirementSkill=requirementSkill;result.requirementLevel=requirementLevel;return result;
        }
        /** Same recipe with another experience award (Crafting wiki pass: level-dependent awards), keeping every extra field. */
        public Recipe withXp(double experience) {
            if(experience<0||!Double.isFinite(experience))throw new IllegalArgumentException("Invalid recipe experience");
            Recipe base=copy();Recipe result=new Recipe(label,skill,level,experience,animation,delay,consumed,produced,tools);
            result.alternatives.putAll(base.alternatives);result.gate=gate;result.metalBank=metalBank;
            result.secondarySkill=secondarySkill;result.secondaryLevel=secondaryLevel;result.secondaryXp=secondaryXp;
            result.requirementSkill=requirementSkill;result.requirementLevel=requirementLevel;return result;
        }
        // SKILLS15 crafting: same recipe with another player sequence (950 hand-item evidence), keeping every extra field.
        public Recipe withAnimation(int sequence){if(sequence<-1)throw new IllegalArgumentException("Invalid recipe animation");Recipe base=copy();Recipe result=new Recipe(label,skill,level,xp,sequence,delay,consumed,produced,tools);result.alternatives.putAll(base.alternatives);result.gate=gate;result.metalBank=metalBank;result.secondarySkill=secondarySkill;result.secondaryLevel=secondaryLevel;result.secondaryXp=secondaryXp;result.requirementSkill=requirementSkill;result.requirementLevel=requirementLevel;return result;}
        /** Same recipe with other products (Crafting wiki pass: rolled outputs), keeping every extra field. */
        public Recipe withProduced(Item[] outputs) {
            Recipe base=copy();Recipe result=new Recipe(label,skill,level,xp,animation,delay,consumed,outputs,tools);
            result.alternatives.putAll(base.alternatives);result.gate=gate;result.metalBank=metalBank;
            result.secondarySkill=secondarySkill;result.secondaryLevel=secondaryLevel;result.secondaryXp=secondaryXp;
            result.requirementSkill=requirementSkill;result.requirementLevel=requirementLevel;return result;
        }
        public int secondarySkill(){return secondarySkill;}
        public int secondaryLevel(){return secondaryLevel;}
        public double secondaryXp(){return secondaryXp;}
        /** A second skill gate carried by the950 record (param2641 type with param2646 level). */
        public Recipe withRequirement(int skill,int level) {
            if(skill<0||skill>=29||level<1||level>120)throw new IllegalArgumentException("Invalid secondary requirement");
            Recipe result=copy();result.requirementSkill=skill;result.requirementLevel=level;return result;
        }
        /** Same recipe with one more consumed item (the last use of a thread spool), keeping every gate. */
        public Recipe withExtraInput(Item extra) {
            if(extra==null||extra.getId()<1||extra.getId()>65534||extra.getAmount()<1)throw new IllegalArgumentException("Invalid extra input");
            List<Item> inputs=new ArrayList<>(Arrays.asList(consumed));inputs.add(extra);
            Recipe result=new Recipe(label,skill,level,xp,animation,delay,inputs.toArray(new Item[0]),produced,tools);
            for(Map.Entry<Integer,int[]> e:alternatives.entrySet())result.alternatives.put(e.getKey(),e.getValue().clone());
            result.gate=gate;result.metalBank=metalBank;
            result.secondarySkill=secondarySkill;result.secondaryLevel=secondaryLevel;result.secondaryXp=secondaryXp;
            result.requirementSkill=requirementSkill;result.requirementLevel=requirementLevel;return result;
        }
        /** Same recipe without one tool or material id (the Crafting cape's unlimited thread), keeping every gate. */
        public Recipe without(int id) {
            List<Item> inputs=new ArrayList<>();for(Item item:consumed)if(item.getId()!=id)inputs.add(item);
            List<Integer> kept=new ArrayList<>();for(int tool:tools)if(tool!=id)kept.add(tool);
            if(inputs.isEmpty()||(inputs.size()==consumed.length&&kept.size()==tools.length))return this;
            int[] remaining=new int[kept.size()];for(int i=0;i<remaining.length;i++)remaining[i]=kept.get(i);
            Recipe result=new Recipe(label,skill,level,xp,animation,delay,inputs.toArray(new Item[0]),produced,remaining);
            for(Map.Entry<Integer,int[]> e:alternatives.entrySet())if(e.getKey()!=id)result.alternatives.put(e.getKey(),e.getValue().clone());
            result.gate=gate;result.metalBank=metalBank;
            result.secondarySkill=secondarySkill;result.secondaryLevel=secondaryLevel;result.secondaryXp=secondaryXp;
            result.requirementSkill=requirementSkill;result.requirementLevel=requirementLevel;return result;
        }
        public int requirementSkill(){return requirementSkill;}
        public int requirementLevel(){return requirementLevel;}
        public boolean usesInput(int id){for(int key:amounts().keySet()){if(key==id)return true;for(int alternative:alternatives.getOrDefault(key,new int[0]))if(alternative==id)return true;}return false;}
        private int selected(Player p,int canonical,long required){
            int selected=canonical;long most=-1;
            for(int id:alternatives.getOrDefault(canonical,new int[]{canonical})){long count=held(p,id);if(count>=required)return id;if(count>most){most=count;selected=id;}}
            return selected;
        }
        private Map<Integer,Long> amounts(Player p){Map<Integer,Long> result=new LinkedHashMap<>();for(Map.Entry<Integer,Long> e:amounts().entrySet())result.put(selected(p,e.getKey(),e.getValue()),e.getValue());return result;}
        public Item[] consumed(Player p){List<Item> result=new ArrayList<>();for(Map.Entry<Integer,Long> e:amounts(p).entrySet()){if(e.getValue()>Integer.MAX_VALUE)throw new IllegalStateException("Recipe input exceeds inventory limit");result.add(new Item(e.getKey(),e.getValue().intValue()));}return result.toArray(new Item[0]);}
        public Item[] consumed(){return copy(consumed);}
        public Item[] produced(){return copy(produced);}
        public int[] tools(){return tools.clone();}
        /** Aggregate repeated inputs before previewing; no preview reserves or changes inventory. */
        private Map<Integer,Long> amounts() {
            Map<Integer,Long> amounts=new LinkedHashMap<>();
            for(Item item:consumed)amounts.put(item.getId(),amounts.getOrDefault(item.getId(),0L)+item.getAmount());
            return amounts;
        }
        private long held(Player player,int id) {
            if(skill==Skills.SUMMONING&&Native950LeagueRelics.theraWaives(player,id))return Integer.MAX_VALUE/4;
            long amount=(metalBank?Native950MetalBank.amount(player,id):0)+Native950RunePouches.stored(player,id)+Native950Nexus.stored(player,id);
            for(Item item:player.getInventory().items.getItems())if(item!=null&&item.getId()==id)amount+=item.getAmount();
            if(skill==Skills.SUMMONING)amount+=Native950LeagueRelics.theraStored(player,id);
            return amount;
        }
        /** Material bound only: space and controller permissions are rechecked for every completion. */
        public int maximumByMaterials(Player player) {
            if(player==null)return 0;long maximum=10000;
            for(Map.Entry<Integer,Long> input:amounts().entrySet()){long batches=0;for(int id:alternatives.getOrDefault(input.getKey(),new int[]{input.getKey()}))batches+=held(player,id)/input.getValue();maximum=Math.min(maximum,batches);}
            return (int)maximum;
        }
        public String productName() {
            return produced.length==0?label:name(produced[0].getId());
        }
        public String[] details(Player player) {
            List<String> lines=new ArrayList<>();
            lines.add(productName()+": level "+level+" "+Skills.SKILL_NAME[skill]+", "+xp+" base XP per batch.");
            List<String> materials=new ArrayList<>();
            for(Map.Entry<Integer,Long> input:amounts(player).entrySet())materials.add(input.getValue()+" x "+name(input.getKey())+" (have "+held(player,input.getKey())+")");
            lines.add("Materials per batch: "+String.join(", ",materials)+".");
            for(int[] ids:alternatives.values()){List<String> names=new ArrayList<>();for(int id:ids)names.add(name(id));lines.add("Interchangeable materials (one kind per batch): "+String.join(", ",names)+".");}
            if(tools.length>0){List<String> names=new ArrayList<>();for(int id:tools)names.add(name(id));lines.add("Tools in your backpack or tool belt: "+String.join(", ",names)+".");}
            if(produced.length>0){List<String> outputs=new ArrayList<>();for(Item item:produced)outputs.add(item.getAmount()+" x "+name(item.getId()));lines.add("Each batch produces "+String.join(", ",outputs)+".");}
            return lines.toArray(new String[0]);
        }
        public static boolean ready(Player player) {
            return player!=null&&player.isNative950()&&player.isActive()&&!player.hasFinished()&&!player.isDead()
                &&!player.isLocked()&&!player.isNative950ForceMovementActive()&&!player.closeInterfaceLocked
                &&player.getNextForceMovement()==null&&!player.hasTeleported()&&player.getNextWorldTile()==null&&!player.hasWalkSteps();
        }
        public String refusal(Player player){return refusal(player,player==null?0:player.getSkills().getLevel(skill));}
        /**
         * {@code effectiveLevel} is the player's level plus any hidden, requirement-only boost
         * (the Construction crystal saw and sculpting chisel). It never changes the experience.
         */
        public String refusal(Player player,int effectiveLevel) {
            if(!ready(player))return "Finish moving or your current interaction before making this.";
            if(gate!=null){String locked=gate.apply(player);if(locked!=null)return locked;}
            if(effectiveLevel<level)return "You need level "+level+" in "+Skills.SKILL_NAME[skill]+" to make "+productName()+".";
            if(secondarySkill>=0&&player.getSkills().getLevel(secondarySkill)<secondaryLevel)return "You need level "+secondaryLevel+" in "+Skills.SKILL_NAME[secondarySkill]+" to make "+productName()+".";
            if(requirementSkill>=0&&player.getSkills().getLevel(requirementSkill)<requirementLevel)return "You need level "+requirementLevel+" in "+Skills.SKILL_NAME[requirementSkill]+" to make "+productName()+".";
            for(int tool:tools)if(!player.getInventory().containsItem(tool,1)&&!Native950Toolbelt.has(player,tool)&&!Native950FletchingPerks.substitutes(player,tool)&&!Native950SmithingHammer.substitutes(player,skill,tool)&&!Native950CraftingChisel.substitutes(player,tool))return "You need "+name(tool)+" in your backpack or tool belt.";
            Map<Integer,Long> inputs=amounts(player);
            // Never let an ID-only recipe consume a charged, augmented or otherwise personalised instance.
            for(Item item:player.getInventory().items.getItems())if(item!=null&&inputs.containsKey(item.getId())
                &&(item.getCharges()!=0||item.getAttributes()!=null||item.getInventionData()!=null))
                return "Bank the charged or customised "+name(item.getId())+" before using ordinary materials for this recipe.";
            for(Map.Entry<Integer,Long> input:inputs.entrySet()){
                long count=held(player,input.getKey());
                if(count<input.getValue())return "You need "+(input.getValue()-count)+" more "+name(input.getKey())+" ("+input.getValue()+" required, "+count+(metalBank?" in your backpack and metal bank).":" in your backpack).");
            }
            Item[] outputs=Native950DropSocialSettings.productionOutputs(player,skill,consumed(player),produced);
            if(!(metalBank?Native950MetalBank.canProduce(player,consumed(player),outputs):Native950Skilling.canExchange(player,consumed(player),outputs)))return "Your backpack cannot hold the result. Free some space or reduce an existing stack.";
            return null;
        }
        public boolean complete(Player player){return complete(player,player==null?0:player.getSkills().getLevel(skill));}
        public boolean complete(Player player,int effectiveLevel) {
            if(Native950CraftingLongProjects.handles(this))return false; // Saved project action owns each progress receipt.
            Item[] original=consumed(player); // Snapshot the exact alternatives before the exchange.
            Item[] inputs=original;
            if(skill==Skills.SUMMONING){
                inputs=Native950LeagueRelics.theraInfuseInputs(player,original);
                if(inputs==null)return false;
            }
            Item[] outputs=Native950DropSocialSettings.productionOutputs(player,skill,inputs,produced);
            if(refusal(player,effectiveLevel)!=null)return false;
            if(Native950FletchingWoodShavings.owns(this))return Native950FletchingWoodShavings.complete(player,this,inputs,outputs);
            boolean earnedCrafting=Native950CraftingMasterwork.requirement(this)!=0;
            if(earnedCrafting&&!Native950CraftingMasterwork.exchange(player,this,inputs,outputs))return false;
            boolean bowMaterial=Native950CraftingBowMaterials.owns(this);
            if(bowMaterial&&!Native950CraftingBowMaterials.exchange(player,this,inputs,outputs))return false;
            int herblore=skill==Skills.HERBLORE?Native950HerbloreAmulet.exchange(player,this,inputs,outputs):-1;
            if(herblore==0)return false;
            int fletcher=skill==Skills.FLETCHING?Native950PortableFletcher.exchange(player,this,inputs,outputs):-1;
            if(fletcher==0||fletcher<0&&herblore<0&&!bowMaterial&&!earnedCrafting&&!(metalBank?Native950MetalBank.produce(player,inputs,outputs):Native950Skilling.exchange(player,inputs,outputs)))return false;
            if(skill==Skills.SUMMONING)Native950LeagueRelics.theraCommitInfuse(player,original,inputs);
            int batches=Math.max(1,fletcher);
            double fletchXp=skill==Skills.FLETCHING?Native950FletchingSkills15.completed(player,this,inputs,batches,xp*batches):0; // SKILLS15 fletching: outfit/offerings XP + completion record
            if(xp>0){
                if(skill==Skills.SMITHING)Native950ProductionGloves.award(player,skill,Native950SmithingBoosts.experience(player,xp*batches));
                else if(skill==Skills.COOKING)Native950ProductionGloves.award(player,skill,xp*batches*(100+Native950CookingBoosts.outfitPercent(player))/100.0);
                else if(skill==Skills.FLETCHING)player.getSkills().addXp(skill,fletchXp); // SKILLS15 fletching
                else player.getSkills().addXp(skill,xp*batches);
                Native950SkillingPets.experience(player,skill,xp*batches);
            }
            if(fletcher>0)Native950PortableFletcher.bonus(player,this,fletcher);
            if(skill==Skills.SMITHING)Native950InventionSkillDevices.smithed(player,produced,xp); // BIG8P2 invention: hammer-tron item XP, Breakdown, Prosper
            if(secondarySkill>=0&&secondaryXp>0)player.getSkills().addXp(secondarySkill,secondaryXp);
            if(skill==Skills.HERBLORE)Native950HerbloreBoosts.completed(player,this,inputs,herblore); // Preserve the exact consumed alternatives for refunds.
            if(skill==Skills.CRAFTING)Native950CraftingBoosts.completed(player,this,inputs);
            Native950Tutorial.produced(player,skill,inputs,produced);
            Native950AchievementEvents.produced(player,skill,inputs,produced);
            Native950Prifddinas.crafted(player,skill,produced);
            Native950TutorialIslandLessons.produced(player,skill,inputs,produced);
            return true;
        }
    }
    /** The enum rows are kept as the source of levels, experience and material quantities. */
    public static List<Recipe> pair(int first,int second) {
        List<Recipe> result=new ArrayList<>();
        for(Recipe recipe:recipes()) if(matchesPair(recipe,first,second) && verified(recipe)) result.add(recipe);
        return result;
    }
    private static boolean matchesPair(Recipe r,int first,int second) {
        if(first==second||supersededGem(r))return false;
        // usesInput also answers for interchangeable materials (any feather, fungal bowstring).
        boolean a=r.usesInput(first),b=r.usesInput(second);
        for(int tool:r.tools){a|=tool==first||Native950FletchingPerks.alias(tool,first)||Native950CraftingChisel.alias(tool,first);b|=tool==second||Native950FletchingPerks.alias(tool,second)||Native950CraftingChisel.alias(tool,second);} // a crystal knife is a knife
        return a && b;
    }
    /**
     * Crafting wiki pass: the 910 gem rows duplicated the Crafting "Cut gem:" rows in every menu, and picking the old
     * one skipped the semi-precious crush roll (Crushed gem). The Crafting row wins wherever it exists.
     */
    private static boolean supersededGem(Recipe r){return r.label.startsWith("Cut gem ")&&Native950Crafting.cutsGem(r.consumed[0].getId());}
    public static Recipe cleaning(int item) {
        for(Recipe recipe:recipes()) if(recipe.label.startsWith("Clean ")
                &&recipe.consumed[0].getId()==item &&verified(recipe))return recipe;
        return null;
    }
    /** Admit only the specific operation actually present on this950 item. */
    public static List<Recipe> inventoryRecipes(int item,String operation) {
        List<Recipe> result=new ArrayList<>();
        for(Recipe recipe:recipes()) if(matchesInventory(recipe,item,operation)&&verified(recipe))result.add(recipe);
        return result;
    }
    private static boolean matchesInventory(Recipe r,int item,String operation) {
        if(operation==null)return false;
        String op=operation.toLowerCase(Locale.ROOT);
        // Cake tin Mix: the tin is a tool (param 2650), not a consumed input - still open Prepare: cheesecake rows.
        if((op.equals("mix")||op.equals("make"))&&(r.label.startsWith("Mix ")||r.label.startsWith("Prepare:"))){
            if(supersededGem(r))return false;
            if(r.usesInput(item))return true;
            for(int tool:r.tools())if(tool==item)return true;
            return false;
        }
        // usesInput also answers for interchangeable materials (any feather, fungal bowstring).
        if(!r.usesInput(item)||supersededGem(r))return false;
        if(op.equals("bundle")&&(item==37770||item==37771))return r.skill==Skills.FLETCHING;
        // Exact950 backpack operations: fragments use Repair; slivers of power use Combine.
        if((item==52497&&op.equals("repair"))||(item==53306&&op.equals("combine")))return r.skill==Skills.FLETCHING;
        if(op.equals("clean"))return r.label.startsWith("Clean ");
        if(op.equals("grind")||op.equals("powder")||op.equals("crush"))return r.label.startsWith("Grind ");
        if(op.equals("'flight'")||op.equals("charge"))return Native950FletchingSkills15.optionAdmits(r,op); // SKILLS15 fletching: dinarrow chain backpack options
        if(op.equals("craft")||op.equals("fletch")||op.equals("string")||op.equals("tip")||op.equals("feather"))
            return r.skill==Skills.FLETCHING||r.skill==Skills.CRAFTING||r.label.startsWith("Prepare:");
        return false;
    }
    public static Native950ItemCatalog.Entry itemEntry(int id) {
        if(!itemPinned(id)&&!Native950FletchingAssets.itemPinned(id))return null;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        if(!d.loaded || d.isNoted() || d.isLended())return null;
        String[] menu=new String[5];boolean supported=false;
        for(int i=0;d.inventoryOptions!=null&&i<Math.min(5,d.inventoryOptions.length);i++) {
            for(Recipe r:recipes())if(matchesInventory(r,id,d.inventoryOptions[i])){
                menu[i]=d.inventoryOptions[i];supported=true;break;
            }
        }
        return supported?new Native950ItemCatalog.Entry(id,d.getName(),d.isStackable(),menu):null;
    }
    private static volatile List<Recipe> all;
    public static synchronized List<Recipe> recipes() {
        if(all!=null)return Native950ProductionRecipes.appendTo(all);
        List<Recipe> rows=new ArrayList<>();
        for(Gem gem:Gem.values()) {
            // The paired950 record, not the910 enum, is the source of the current level and experience.
            int level=gem.getLevelRequired();double experience=gem.getExperience();
            if(Cache.STORE!=null) {
                ItemDefinitions cut=ItemDefinitions.getItemDefinitions(gem.getCut());
                int recordLevel=cut.getCSOpcode(2645,0),recordXp=cut.getCSOpcode(2697,-1);
                if(cut.loaded&&cut.getCSOpcode(2640,0)==11&&recordLevel>=1&&recordLevel<=120&&recordXp>=0) {
                    level=recordLevel;experience=recordXp/10.0;
                }
            }
            rows.add(new Recipe("Cut gem "+gem.name(),Skills.CRAFTING,level,experience,gem.getEmote(),1,
                    items(gem.getUncut(),1),items(gem.getCut(),1),1755));
        }
        // The950 cache carries the whole Herblore table; the910 enums only stand in when it is absent.
        boolean herblore=Native950Herblore.active();
        if(!herblore)for(Herbs herb:Herbs.values()) rows.add(new Recipe("Clean "+herb.name(),Skills.HERBLORE,herb.getLevel(),
                herb.getExperience(),-1,0,items(herb.getHerbId(),1),items(herb.getCleanId(),1)));
        // Fourth pass: every Fletching row now comes from the cache-driven fletching-recipes-950.tsv
        // registry in Native950FletchingRecipes, which carries the current levels, XP and batch sizes.
        if(!Native950FletchingRecipes.ownsFletchables())for(Fletchables f:Fletchables.values()) {
            // Dungeoneering, Slayer unlocks and specialist recipes have separate prerequisites.
            if(f.getSelected()==17754 || f.name().startsWith("BROAD_") || f.name().contains("BANE")
                    || f.name().startsWith("SAG") || f.name().equals("BOLAS") || f.name().startsWith("BAKR")
                    || f.name().startsWith("ASCEN"))continue;
            for(int i=0;i<f.getProduct().length;i++) {
                int amount=Fletching.getAmountProduced(f,i);
                int primary=Fletching.getPrimaryAmountRequired(f,i);
                boolean tool=Fletching.requiresTool(f);
                Item[] inputs=tool?items(f.getId(),primary):new Item[]{new Item(f.getId(),primary),new Item(f.getSelected(),amount)};
                rows.add(new Recipe("Fletch "+f.name()+" "+i,Skills.FLETCHING,f.getLevel()[i],f.getXp()[i]*amount,
                        f.getAnim().getIds()[0],1,inputs,items(f.getProduct()[i],amount),tool?new int[]{f.getSelected()}:new int[0]));
            }
        }
        if(!herblore)for(Herblore.Ingredients h:Herblore.Ingredients.values()) {
            // Quest products and multi-ingredient overloads are deliberately not two-item recipes.
            if(h.name().startsWith("EVIL_") || h==Herblore.Ingredients.HARMONY_MOSS || h==Herblore.Ingredients.CHOPPED_ONION
                    || Herblore.JUJU_INGREDIENTS.contains(h) || h==Herblore.Ingredients.STARFLOWER
                    || h==Herblore.Ingredients.CRUSHED_GORAK_CLAW || h==Herblore.Ingredients.RUBIUM
                    || h==Herblore.Ingredients.PHARMAKOS_BERRIES || h==Herblore.Ingredients.SHRUNK_OGLEROOT)continue;
            for(int i=0;i<h.getOtherItems().length;i++) {
                int other=h.getOtherItems()[i];
                if(other==Herblore.SWAMP_TAR || h==Herblore.Ingredients.TORSTOL&&other!=Herblore.VIAL)continue;
                int level=Math.max(1,h.getLevels()[i]);
                rows.add(new Recipe("Mix "+h.name()+" "+i,Skills.HERBLORE,level,h.getExperience()[i],363,1,
                        new Item[]{new Item(h.getItemId(),h==Herblore.Ingredients.GRENWALL_SPIKES?5:1),new Item(other,1)},
                        items(h.getRewards()[i],1)));
            }
        }
        if(!herblore)for(Herblore.RawIngredient raw:Herblore.RawIngredient.values()) {
            // Sq'irk juices require multiple fruits/glass; urchins have variable quantities.
            if(raw.name().contains("IRK")||raw.name().startsWith("URCHIN"))continue;
            rows.add(new Recipe("Grind "+raw.name(),Skills.HERBLORE,1,0,364,1,items(raw.getRawId(),1),
                    new Item[]{new Item(raw.getCrushedItem())},233));
        }
        Native950Herblore.appendTo(rows);
        all=Collections.unmodifiableList(rows);return Native950ProductionRecipes.appendTo(all);
    }
    private static Item[] items(int id,int amount){return new Item[]{new Item(id,amount)};}
    public static String name(int id) {
        if(Cache.STORE==null)return "item "+id;
        ItemDefinitions item=ItemDefinitions.getItemDefinitions(id);
        return item.loaded?item.getName():"item "+id;
    }
    public static boolean verified(Recipe recipe) {
        if(Native950FletchingWoodShavings.verifiedRecipe(recipe))return true;
        // Fourth pass: Fletching rows carry their own pin file, never this shared one.
        if(recipe.skill==Skills.FLETCHING&&Native950FletchingAssets.verifiedRecipe(recipe))return true;
        for(Item item:recipe.consumed)if(!itemPinned(item.getId()))return false;
        for(Item item:recipe.produced)if(!itemPinned(item.getId()))return false;
        for(int tool:recipe.tools)if(!itemPinned(tool))return false;
        return recipe.animation==-1 || pin("sequence",recipe.animation,20,7) || Native950HerbloreAssets.pinned("sequence",recipe.animation);
    }
    private static boolean itemPinned(int id) {
        if(!pin("item",id,19,8)&&!Native950HerbloreAssets.pinned("item",id)&&!Native950CookingAssets.item(id))return false;
        ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
        return d.loaded&&!d.isNoted()&&!d.isLended();
    }
    private static Properties pins;
    private static Object pinnedStore;
    private static final Map<String,Boolean> verified=new HashMap<>();
    private static synchronized boolean pin(String kind,int id,int index,int shift) {
        if(Cache.STORE==null||!Cache.isFlatReadOnly())return false;
        if(pins==null) {
            pins=new Properties();
            try(InputStream in=Native950Production.class.getResourceAsStream("/native950/production-assets-950.properties")) {
                if(in==null)throw new IllegalStateException("Missing950 production asset bindings");
                pins.load(in);
            } catch(java.io.IOException e){throw new IllegalStateException(e);}
        }
        if(pinnedStore!=Cache.STORE){verified.clear();pinnedStore=Cache.STORE;}
        String key=kind+"."+id;
        if(!verified.containsKey(key)) {
            String expected=pins.getProperty(key);boolean valid=false;
            if(expected!=null)try {
                byte[] bytes=Cache.STORE.getIndexes()[index].getFile(id>>>shift,id&((1<<shift)-1));
                if(bytes!=null){StringBuilder hex=new StringBuilder();
                    for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))hex.append(String.format("%02x",b&255));
                    valid=expected.equals(hex.toString());}
            }catch(Exception invalid){valid=false;}
            verified.put(key,valid);
        }
        return verified.get(key);
    }
}
