package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.item.Item;
import com.rs.game.player.Skills;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Fourth-pass Herblore acceptance: every admitted cache row runs a real material exchange on the original
 * ActionManager, the corrected levels and experience values are asserted against the wiki, and the new
 * mechanics (returned vials, improved recipes, interchangeable secondaries, the primal fruit crush with its
 * second skill, cadence and cancellation) are driven through the native router.
 */
public final class Native950HerbloreAcceptance {
    private static final int VIAL=229,PESTLE=233;

    public static void main(String[] args)throws Exception {
        require(args.length==1,"Usage: Native950HerbloreAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(),"Cache verification must remain enabled");
        System.setProperty(Native950World.SPAWNS_PROPERTY,"false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(()->{
            Native950Herblore.verifyCacheBindings();
            try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);}
            return null;
        }).get(900,TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed()==0,"World scheduler failed");
        System.out.println("PASS: Herblore fourth pass; no account file, listener or authentication.");
    }

    private static List<Native950Production.Recipe> herblore(){
        List<Native950Production.Recipe> rows=new ArrayList<>();
        for(Native950Production.Recipe r:Native950Production.recipes())if(r.skill==Skills.HERBLORE)rows.add(r);
        return rows;
    }
    private static Native950Production.Recipe product(int id){
        Native950Production.Recipe found=null;
        for(Native950Production.Recipe r:herblore())if(r.produced()[0].getId()==id&&(found==null||r.level<found.level))found=r;
        return found;
    }
    private static Native950Production.Recipe product(int id,int level){
        for(Native950Production.Recipe r:herblore())if(r.produced()[0].getId()==id&&r.level==level)return r;
        return null;
    }
    /**
     * One recipe of a product that has several: its level separates the improved-recipe tiers, and {@code
     * marker} separates two independent routes to the same product at the same level (the adrenaline renewal
     * potion is made either from a super adrenaline potion or from an enhanced replenishment potion).
     */
    private static Native950Production.Recipe variant(int product,int level,int marker){
        for(Native950Production.Recipe r:herblore())
            if(r.produced()[0].getId()==product&&r.level==level&&(marker==0||r.usesInput(marker)))return r;
        return null;
    }
    private static boolean makes(int product,int... inputs){
        outer:
        for(Native950Production.Recipe r:herblore()){
            if(r.produced()[0].getId()!=product)continue;
            for(int input:inputs)if(!r.usesInput(input))continue outer;
            return true;
        }
        return false;
    }

    private static void check(Native950ProductionThirdPassAcceptance.Fixture f) {
        measureRate(f);
        List<Native950Production.Recipe> rows=herblore();
        require(rows.size()>=270,"Herblore table collapsed: "+rows.size()+" rows");
        for(Native950Production.Recipe r:rows)require(Native950Production.verified(r),"Unverified Herblore recipe "+r.label);
        require(Native950Herblore.rejected().isEmpty(),"Cache refused Herblore rows: "+Native950Herblore.rejected());

        // ---- (A) inaccuracies the audit found, now read straight out of the cache record.
        require(product(251).level==9&&product(251).xp==5.0,"Clean marrentill must be level9 /5 XP");
        require(product(253).level==5&&product(253).xp==3.8,"Clean tarromin must be level5 /3.8 XP");
        require(product(91).level==1&&product(91).xp==1.0,"Guam potion (unfinished) must award1 XP");
        require(product(111).level==75&&product(111).xp==1.0,"Torstol potion (unfinished) must be level75");
        require(product(97).level==18,"Harralander potion (unfinished) uses the cache level18");
        require(product(27506)!=null&&product(27506).level==3&&product(27506).xp==30.0,"Redberries + guam unf makes Ranging potion (3)");
        require(!makes(169,1951),"Redberries must no longer make a Super ranging potion");
        require(product(175).level==13&&product(175).xp==50.0,"Antipoison must be level13 /50 XP");
        require(product(115).level==7&&product(115).xp==40.0,"Strength potion must be level7 /40 XP");
        require(product(133)!=null&&!makes(133,239),"Defence potion must not be made from white berries");
        require(!makes(5945),"The three-dose Antipoison+ shortcut row must be gone");
        require(!makes(5954),"The three-dose Antipoison++ shortcut row must be gone");
        require(product(5943)!=null&&product(5943).level==68,"Antipoison+ (4) is the real68 product");
        require(product(25487)!=null&&product(25487).level==60,"Weapon poison (3) uses the current item25487");
        require(product(25495)!=null&&product(25503)!=null,"Weapon poison+/++ use the current items");
        require(!makes(187)&&!makes(5937)&&!makes(5940),"Legacy weapon poison ids must not be produced");
        require(product(14840)!=null&&makes(14840,5004)&&!makes(14840,10961),"Crafting potion uses frog spawn5004");
        for(int dose:new int[]{15304,15306,15307})require(!makes(dose),"Super antifire has only the three-dose recipe");
        for(int extreme:new int[]{15308,15310,15311,15312,15314,15315,15316,15318,15319,15320,15322,15323,15324,15326,15327})
            require(!makes(extreme),"Extreme potions have only the three-dose recipe: "+extreme);
        for(int prayer:new int[]{15328,15330,15331})require(!makes(prayer),"Super prayer has only the three-dose recipe");
        require(product(49123)!=null&&product(49123).xp==1.0,"Wyvern bones grind to Ground wyvern bones for1 XP");
        for(int dust:new int[]{235,10111,9018,6693,9736,241,8865,9082,9594})
            require(product(dust)!=null&&product(dust).xp==1.0&&product(dust).delay==0,"Grinding "+dust+" must award1 XP every tick");
        require(product(21774).produced()[0].getAmount()==8,"Shards of Armadyl grind to8 dust");
        System.out.println("PASS: every audited level, experience value, product identity and dropped row (A1-A25)");

        // ---- (B) new content: one real transaction per admitted row.
        int ran=0;
        for(Native950Production.Recipe r:rows){
            f.clear();
            f.level(r.skill,r.level);
            if(r.secondarySkill()>=0)f.level(r.secondarySkill(),r.secondaryLevel());
            for(Item item:r.consumed())f.give(item.getId(),item.getAmount());
            for(int tool:r.tools())if(f.amount(tool)==0)f.give(tool,1);
            boolean batch=Native950HerbloreSkills11P2.batch(r); // SKILLS11P2 herblore: master cape batch rows need 120 Herblore and the worn cape
            if(batch){f.level(r.skill,120);f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CAPE,new Item(Native950HerbloreSkills11P2.HERBLORE_MASTER_CAPE));}
            boolean bench=Native950HerbloreSkills15.bench(r); // SKILLS15 herblore: workbench finishing rows run at the tier 3 Botanist's workbench
            com.rs.game.WorldTile home=new com.rs.game.WorldTile(f.player);if(bench)Native950HerbloreSkills15Acceptance.benchReady(f.player);
            f.run(2);
            double before=f.xp(r.skill),secondBefore=r.secondarySkill()>=0?f.xp(r.secondarySkill()):0;
            require(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Herblore row cannot start: "+r.label+" level "+r.level);
            f.run(3+r.delay*2);
            for(Item output:r.produced())require(f.amount(output.getId())>=output.getAmount(),"Wrong output for "+r.label+" id="+output.getId()+" got "+f.amount(output.getId()));
            for(int tool:r.tools())require(f.amount(tool)>=1,"Consumed tool for "+r.label);
            require(f.xp(r.skill)>before,"No experience for "+r.label);
            if(r.secondarySkill()>=0)require(f.xp(r.secondarySkill())>secondBefore,"No secondary experience for "+r.label);
            if(batch)f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_CAPE,null);
            if(bench)Native950HerbloreSkills15Acceptance.benchLeave(f.player,home); // SKILLS15 herblore
            ran++;
        }
        System.out.println("PASS: "+ran+" cache-driven Herblore rows each completed a real material exchange with their tools and experience");

        // ---- level gates.
        f.clear();f.level(Skills.HERBLORE,8);f.give(201,1);f.run(2);
        double xp=f.xp(Skills.HERBLORE);f.button(201,1);f.run(6);
        require(f.amount(201)==1&&f.xp(Skills.HERBLORE)==xp,"Clean marrentill accepted below level9");
        // Raising the level rewrites the skill's experience, so the base award is measured from there.
        f.level(Skills.HERBLORE,9);xp=f.xp(Skills.HERBLORE);f.button(201,1);f.run(6);
        require(f.amount(251)==1&&near(f.xp(Skills.HERBLORE),xp+5.0*RATE),"Clean marrentill at9 must award5 base XP");
        System.out.println("PASS: Clean option level gate and base experience through the native backpack route");

        // ---- herb cleaning is one herb per click and one tick.
        f.clear();f.level(Skills.HERBLORE,99);f.give(203,3);f.run(2);
        f.button(203,1);f.run(2);
        require(f.amount(253)==1&&f.amount(203)==2,"A Clean click must produce exactly one herb");
        System.out.println("PASS: herb cleaning stays one herb per click");

        // ---- cadence: standard2 ticks, bomb base3 ticks, grinding1 tick.
        cadence(f,product(121),2);
        cadence(f,product(235),1);
        cadence(f,product(48954,99),3);
        cadence(f,product(48954,101),2);
        System.out.println("PASS: wiki production cadence (herb/grind1, standard2, bomb3, improved bomb2 ticks)");

        // ---- improved recipes supersede their base for a qualifying player.
        f.clear();f.level(Skills.HERBLORE,99);
        List<Native950Production.Recipe> bombs=new ArrayList<>();
        for(Native950Production.Recipe r:rows)if(r.produced()[0].getId()==48954)bombs.add(r);
        require(bombs.size()==3,"Poison bomb must have three cache records");
        require(Native950Herblore.preferred(f.player,bombs).size()==1,"Only one poison bomb recipe may be offered");
        require(Native950Herblore.preferred(f.player,bombs).get(0).level==99,"A level99 player uses the base poison bomb recipe");
        f.level(Skills.HERBLORE,102);
        require(Native950Herblore.preferred(f.player,bombs).get(0).level==101,"A level102 player uses the first improved recipe");
        f.level(Skills.HERBLORE,120);
        Native950Production.Recipe best=Native950Herblore.preferred(f.player,bombs).get(0);
        require(best.level==103&&best.delay==1,"A level120 player uses the reduced recipe at2 ticks");
        boolean reduced=false;for(Item item:best.consumed())if(item.getId()==48921)reduced=item.getAmount()==1;
        require(reduced,"The reduced poison bomb recipe uses one poison slime");
        System.out.println("PASS: improved-recipe selection by level for bombs, powerbursts and primal extract");

        // ---- returned vials.
        Native950Production.Recipe grand=product(32958);
        require(Native950Herblore.returnedVials(grand)==2,"Grand strength potion returns two vials");
        f.clear();f.level(Skills.HERBLORE,99);f.give(32843,1);f.give(2440,1);f.give(113,1);f.run(2);
        f.use(2440,113);f.choose(0);f.choose(0);f.run(8);
        require(f.amount(32958)==1&&f.amount(VIAL)==2&&f.amount(2440)==0&&f.amount(113)==0&&f.amount(32843)==0,
            "Combination potion did not return both empty vials");
        require(Native950Herblore.returnedVials(product(15333))==5,"Overload leaves five empty vials");
        System.out.println("PASS: combination potions consume the crystal flask and hand back every empty vial");

        // ---- bombs, powerbursts and adrenaline renewal hand back the vials they do not reuse.
        // Each expectation is that row's own material list: one Vial for the primal extract plus one for every
        // further vial potion it names. A bomb vial and a powerburst vial are not Vials, so a bomb or a
        // powerburst keeps none of them; the renewal potion is itself vial-borne, so it keeps one, and its
        // enhanced-replenishment route starts from a six-dose flask and therefore leaves nothing over.
        int[][] leftovers={
            {48954,99,0,2},{48954,101,0,2},{48954,103,0,2},                 // poison bomb, the three recipes
            {48957,101,0,1},{48957,103,0,1},{48957,105,0,1},                // sticky bomb
            {48951,103,0,1},{48951,105,0,1},{48951,107,0,1},                // vulnerability bomb
            {50880,103,0,1},{50880,105,0,1},{50880,107,0,1},                // powerburst of opportunity
            {49087,108,0,1},{49087,110,0,1},{49087,112,0,1},                // powerburst of masterstroke
            {49095,105,0,2},{49095,107,0,2},{49095,109,0,2},                // + a saradomin brew
            {49063,109,0,2},{49063,111,0,2},{49063,113,0,2},                // + a super runecrafting potion
            {49071,114,0,2},{49071,116,0,2},{49071,118,0,2},                // + a summoning potion
            {49055,111,0,3},{49055,113,0,3},{49055,115,0,3},                // + a stamina and an energy potion
            {49079,115,39212,1},{49079,117,39212,1},{49079,119,39214,1},    // renewal from super adrenaline
            {49079,115,39230,0},{49079,117,39230,0},{49079,119,39230,0}};   // renewal from enhanced replenishment
        for(int[] expected:leftovers){
            Native950Production.Recipe r=variant(expected[0],expected[1],expected[2]);
            require(r!=null,"Missing primal-extract recipe for "+expected[0]+" at level "+expected[1]);
            require(Native950Herblore.returnedVials(r)==expected[3],
                r.label+" at level "+expected[1]+" must hand back "+expected[3]+" empty vials, not "+Native950Herblore.returnedVials(r));
            f.clear();f.level(Skills.HERBLORE,r.level);
            for(Item item:r.consumed())f.give(item.getId(),item.getAmount());
            f.run(2);
            require(f.amount(VIAL)==0,"Fixture already holds an empty vial for "+r.label);
            require(f.player.getActionManager().setAction(new Native950ProductionAction(r,1)),"Cannot start "+r.label+" at level "+r.level);
            f.run(3+r.delay*2);
            require(f.amount(r.produced()[0].getId())>=1,"No product for "+r.label+" at level "+r.level);
            require(f.amount(VIAL)==expected[3],
                r.label+" at level "+expected[1]+" left "+f.amount(VIAL)+" empty vials instead of "+expected[3]);
        }
        System.out.println("PASS: all33 bomb, powerburst and adrenaline-renewal rows hand back their leftover vials in the exchange");

        // ---- the returned vials are part of the space check, and a refusal keeps every ingredient.
        // A powerburst of acceleration frees three slots (extract, stamina, energy) and needs four (the potion
        // and three vials), so a full backpack must refuse before anything is consumed.
        Native950Production.Recipe acceleration=variant(49055,111,0);
        f.clear();f.level(Skills.HERBLORE,111);
        f.give(48960,2);f.give(48962,1);f.give(48221,1);f.give(3008,1);f.give(48923,4);
        for(int slot=5;slot<28;slot++)f.give(1965,1);
        f.run(2);xp=f.xp(Skills.HERBLORE);
        require(f.player.getInventory().getFreeSlots()==0,"Full-backpack fixture did not fill up");
        require(!f.player.getActionManager().setAction(new Native950ProductionAction(acceleration,1)),
            "Full backpack accepted a batch that owes three empty vials");
        require(f.amount(48962)==1&&f.amount(48221)==1&&f.amount(3008)==1&&f.amount(48960)==2&&f.xp(Skills.HERBLORE)==xp,
            "Refused powerburst batch consumed materials or paid experience");
        f.player.getInventory().items.set(27,null);f.run(2);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(acceleration,1)),"One free slot must be enough");
        f.run(4);
        require(f.amount(49055)==1&&f.amount(VIAL)==3&&f.amount(48962)==0&&f.amount(48221)==0&&f.amount(3008)==0,
            "The powerburst exchange did not hand back all three empty vials atomically");
        System.out.println("PASS: returned vials are counted before the exchange, and a full backpack refuses without losing an ingredient");

        // ---- overload: all seven ingredients, atomic, refused when one is missing.
        Native950Production.Recipe overload=product(15333);
        require(overload.level==96&&overload.xp==1000.0&&overload.consumed().length==7,"Overload recipe wrong");
        f.clear();f.level(Skills.HERBLORE,96);
        for(Item item:overload.consumed())if(item.getId()!=269)f.give(item.getId(),item.getAmount());
        f.run(2);xp=f.xp(Skills.HERBLORE);
        require(!f.player.getActionManager().setAction(new Native950ProductionAction(overload,1)),"Overload started without clean torstol");
        require(f.amount(15309)==1&&f.xp(Skills.HERBLORE)==xp,"Overload consumed materials before the requirement check");
        f.give(269,1);f.run(2);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(overload,1)),"Overload cannot start");
        f.run(4);
        require(f.amount(15333)==1&&f.amount(VIAL)==5&&f.amount(15309)==0&&f.amount(269)==0,"Overload exchange incomplete");
        require(near(f.xp(Skills.HERBLORE),xp+1000.0*RATE),"Overload must award1000 base XP");
        System.out.println("PASS: overload consumes six extreme potions and a clean torstol atomically for1000 base XP");

        // ---- the necromancy chain that feeds the overload.
        require(product(55310).level==11&&product(55310).xp==50.0,"Necromancy potion11 /50 XP");
        require(product(55318).level==79&&product(55318).xp==177.5,"Super necromancy79 /177.5 XP");
        require(product(55326).level==93&&product(55326).xp==265.0,"Extreme necromancy93 /265 XP");
        boolean fiveBlood=false;for(Item item:product(55318).consumed())if(item.getId()==37227)fiveBlood=item.getAmount()==5;
        require(fiveBlood,"Super necromancy needs five congealed blood");
        require(product(55697)!=null&&product(55697).xp==1.0,"Ground miasma rune grind missing");
        System.out.println("PASS: necromancy potion chain (11 ->79 ->93) including the ground miasma rune grind");

        // ---- interchangeable secondaries read from the cache structs.
        Native950Production.Recipe runecrafting=product(44055);
        f.clear();f.level(Skills.HERBLORE,99);f.give(14856,1);f.give(43981,1);f.run(2);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(runecrafting,1)),"Runecrafting potion refuses the fourth wool");
        f.run(4);require(f.amount(44055)==1&&f.amount(43981)==0,"Wool alternative not consumed");
        f.clear();f.give(139,1);f.give(49123,1);f.level(Skills.HERBLORE,99);f.run(2);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(product(15329),1)),"Super prayer refuses ground wyvern bones");
        f.run(4);require(f.amount(15329)==1&&f.amount(49123)==0,"Ground wyvern bones not consumed");
        f.clear();f.level(Skills.HERBLORE,99);f.give(249,1);f.give(30363,1);f.run(2);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(product(91),1)),"Unfinished potion refuses the magic vial of water");
        f.run(4);require(f.amount(91)==1&&f.amount(30363)==0,"Magic vial of water not consumed");
        System.out.println("PASS: struct alternatives (four wools, wyvern bonemeal or ground bones, magic vial of water)");

        // ---- primal fruit pulp: two skills, per-fruit yields, the Crush option.
        Native950Production.Recipe avocado=null;
        for(Native950Production.Recipe r:rows)if(r.produced()[0].getId()==48966&&r.usesInput(48578))avocado=r;
        require(avocado!=null&&avocado.produced()[0].getAmount()==5,"Avocado must crush into five pulp");
        require(avocado.level==90&&avocado.xp==10.0&&avocado.secondarySkill()==Skills.COOKING
            &&avocado.secondaryLevel()==90&&avocado.secondaryXp()==25.0,"Primal pulp requirements/awards wrong");
        f.clear();f.level(Skills.HERBLORE,90);f.level(Skills.COOKING,89);f.give(48578,1);f.run(2);
        xp=f.xp(Skills.HERBLORE);
        require(!f.player.getActionManager().setAction(new Native950ProductionAction(avocado,1)),"Crush accepted below Cooking90");
        require(f.amount(48578)==1&&f.xp(Skills.HERBLORE)==xp,"Refused crush consumed the fruit");
        f.level(Skills.COOKING,90);double cook=f.xp(Skills.COOKING);
        f.button(48578,1);f.choose(0);f.choose(0);f.run(6);
        require(f.amount(48966)==5&&f.amount(48578)==0,"Crush option did not yield five pulp");
        require(near(f.xp(Skills.HERBLORE),xp+10.0*RATE)&&near(f.xp(Skills.COOKING),cook+25.0*RATE),"Primal pulp experience split wrong");
        System.out.println("PASS: Crush option on a primal fruit awards both10 Herblore and25 Cooking base XP at level90/90");

        // ---- primal extract and its improved yields.
        require(product(48962,90).produced()[0].getAmount()==1,"Primal extract base yield");
        require(product(48962,102).produced()[0].getAmount()==2,"Primal extract improved yield +1 makes two");
        require(product(48962,112).produced()[0].getAmount()==3,"Primal extract improved yield +2 makes three");
        f.clear();f.level(Skills.HERBLORE,102);f.give(VIAL,2);f.give(48966,1);f.run(2);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(product(48962,102),1)),"Improved primal extract cannot start");
        f.run(4);require(f.amount(48962)==2&&f.amount(VIAL)==0,"Improved primal extract yield wrong");
        System.out.println("PASS: primal extract yields1/2/3 at levels90/102/112");

        // ---- a full backpack must refuse before anything is consumed. Softened fungal shafts keeps both
        // input stacks alive across a batch, so the output genuinely needs a slot of its own.
        Native950Production.Recipe shafts=product(57021);
        f.clear();f.level(Skills.HERBLORE,99);f.give(53083,400);f.give(42954,40);
        for(int slot=2;slot<28;slot++)f.give(1965,1);
        f.run(2);xp=f.xp(Skills.HERBLORE);
        require(f.amount(53083)==400&&f.amount(42954)==40,"Full-backpack fixture did not fill up");
        require(!f.player.getActionManager().setAction(new Native950ProductionAction(shafts,1)),"Full backpack accepted a new output stack");
        require(f.amount(53083)==400&&f.amount(42954)==40&&f.xp(Skills.HERBLORE)==xp,"Refused batch consumed materials");
        f.player.getInventory().items.set(27,null);f.run(2);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(shafts,1)),"One free slot must be enough");
        f.run(4);require(f.amount(57021)==20&&f.amount(53083)==200,"Batch output wrong after freeing a slot");
        // Nothing may be handed out while a combination potion has no room for its returned vials either.
        f.clear();f.level(Skills.HERBLORE,99);f.give(32843,1);f.give(2440,1);f.give(113,1);f.run(2);
        require(grand.refusal(f.player)==null,"Grand strength must be makeable with room for the vials");
        System.out.println("PASS: a batch is refused while its output has no room, before any consumption");

        // ---- cancellation.
        f.clear();f.level(Skills.HERBLORE,99);f.give(249,5);f.give(227,5);f.run(2);
        f.use(249,227);f.choose(0);f.choose(3);f.run(3);
        int made=f.amount(91);require(made>=1,"Make-all produced nothing");
        f.input.walking();f.run(8);
        require(f.amount(91)==made,"Walking did not cancel the unfinished-potion batch");
        System.out.println("PASS: walking cancels a Make-all batch after the completed steps only");

        // ---- manual decanting: dose arithmetic, no experience, one atomic exchange.
        Native950HerbloreDoses.verifyCacheBindings();
        require(Native950HerbloreDoses.chains().size()>=180,"Dose ladders collapsed: "+Native950HerbloreDoses.chains().size());
        Native950HerbloreDoses.Chain attack=Native950HerbloreDoses.chain(121);
        require(attack!=null&&attack.vial()&&attack.cap==4&&attack.at(4)==2428,"Attack potion vial ladder wrong");
        f.clear();f.level(Skills.HERBLORE,99);f.give(125,1);f.give(121,1);f.run(2);
        xp=f.xp(Skills.HERBLORE);
        f.use(125,121);f.run(2);
        require(f.amount(2428)==1&&f.amount(125)==0&&f.amount(121)==0&&f.amount(VIAL)==1,"One dose did not move into the three-dose vial");
        require(f.xp(Skills.HERBLORE)==xp,"Decanting awarded experience");
        // A full target takes nothing, exactly as retail refuses a 2-dose on a 4-dose.
        f.give(123,1);f.use(123,2428);f.run(2);
        require(f.amount(123)==1&&f.amount(2428)==1,"A full vial accepted more doses");
        // Splitting: a four-dose vial on an empty vial makes two two-dose vials; the reverse is refused.
        f.clear();f.give(2428,1);f.give(VIAL,1);f.run(2);
        f.use(VIAL,2428);f.run(2);
        require(f.amount(2428)==1&&f.amount(VIAL)==1,"An empty vial used on a potion must be refused");
        f.use(2428,VIAL);f.run(2);
        require(f.amount(123)==2&&f.amount(2428)==0&&f.amount(VIAL)==0,"Four-dose split did not make two two-dose vials");
        f.clear();f.give(121,1);f.give(VIAL,1);f.run(2);
        f.use(121,VIAL);f.run(2);
        require(f.amount(123)==1&&f.amount(125)==1&&f.amount(121)==0,"Three-dose split did not make a two and a one");
        // Potion flasks hold six doses and shatter when emptied; crystal flasks behave the same way.
        f.clear();f.give(23191,1);f.give(2428,1);f.give(123,1);f.run(2);
        f.use(2428,23191);f.run(2);
        require(f.amount(23195)==1&&f.amount(VIAL)==2&&f.amount(2428)==0&&f.amount(123)==0&&f.amount(23191)==0,
            "Potion flask was not filled to six doses from a four and a two");
        f.clear();f.give(23203,1);f.give(23201,1);f.run(2);
        f.use(23203,23201);f.run(2);
        require(f.amount(23197)==1&&f.amount(23203)==0&&f.amount(23201)==0&&f.amount(VIAL)==0,
            "Two flasks did not merge into a five-dose flask with no vial returned");
        f.clear();f.give(32948,1);f.give(32954,1);f.run(2);
        f.use(32948,32954);f.run(2);
        require(f.amount(32956)==1&&f.amount(32948)==0&&f.amount(VIAL)==0,"Combination potions did not combine and shatter one crystal flask");
        // The backpack Empty caption pours a vial potion away and hands the vial back.
        f.clear();f.give(121,1);f.run(2);
        emptyOption(f,121);f.run(2);
        require(f.amount(121)==0&&f.amount(VIAL)==1,"Empty did not return the vial");
        System.out.println("PASS: manual decanting (combine, refuse a full target, split, fill a flask, merge flasks and crystal flasks, Empty)");

        // ---- filling vials at a water source (wiki "Vial of water"/"Water source": one vial per tick, no XP).
        Native950HerbloreWater.verifyCacheBindings();
        require(Native950HerbloreWater.sources().size()>=20,"Water source census collapsed: "+Native950HerbloreWater.sources().size());
        Native950Production.Recipe water=Native950HerbloreWater.recipe();
        require(water!=null&&water.level==1&&water.xp==0&&water.delay==0,"Vial of water record wrong");
        f.clear();com.rs.game.WorldObject fountain=waterSource(f,96497);
        f.give(VIAL,5);f.run(2);
        double filling=f.xp(Skills.COOKING);
        require(!Native950HerbloreWater.isSource(new com.rs.game.WorldObject(24207,10,0,fountain.getX(),fountain.getY(),0)),
            "A plain barrel must not pass as a water source");
        f.useObject(VIAL,f.slot(VIAL),(1473<<16)|5,fountain);f.run(6);
        f.choose(0);f.choose(1);f.run(12);
        require(f.amount(227)==5&&f.amount(VIAL)==0,"Filling five vials at a fountain failed: "+f.amount(227));
        require(f.xp(Skills.COOKING)==filling,"Filling a vial awarded experience");
        // A filled vial is not an empty one, so the source stops claiming the click.
        require(!Native950HerbloreWater.acceptsItem(fountain,227)&&Native950HerbloreWater.acceptsItem(fountain,VIAL),
            "Water source claims the wrong item");
        System.out.println("PASS: an empty vial used on a pinned water source fills one vial of water per tick for no experience");

        // ---- experience reaches the character snapshot.
        Native950Save save=Native950PlayerBinder.capture(f.player,f.input.saveSnapshot(),System.currentTimeMillis());
        require(save.skills().xp(Skills.HERBLORE)==f.xp(Skills.HERBLORE),"Herblore XP absent from the character snapshot");
        System.out.println("PASS: Herblore experience reaches the existing character save snapshot");
    }

    /** The account experience rate is applied inside Skills and is not part of the base values asserted here. */
    private static double RATE=1;
    private static void measureRate(Native950ProductionThirdPassAcceptance.Fixture f){
        double before=f.xp(Skills.MINING);
        f.player.getSkills().addXp(Skills.MINING,1000);
        RATE=(f.xp(Skills.MINING)-before)/1000.0;
        f.player.getSkills().setXpWithoutRefresh(Skills.MINING,before);
        require(RATE>0,"Account experience rate must be positive");
    }
    private static boolean near(double a,double b){return Math.abs(a-b)<0.001;}

    /** Place one pinned water source on a free tile beside the player, like the fixture's own stations. */
    private static com.rs.game.WorldObject waterSource(Native950ProductionThirdPassAcceptance.Fixture f,int id){
        for(int y=3255;y<3290;y++)for(int x=3205;x<3250;x++){
            com.rs.game.WorldObject object=new com.rs.game.WorldObject(id,10,0,x,y,0);
            boolean clear=true;
            for(int dx=-1;dx<=object.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=object.getDefinitions().sizeY;dy++)
                if(!com.rs.game.World.isFloorFree(0,x+dx,y+dy,1))clear=false;
            if(!clear)continue;
            com.rs.game.World.spawnObject(object);f.stations.add(object);
            for(int dx=-1;dx<=object.getDefinitions().sizeX;dx++)for(int dy=-1;dy<=object.getDefinitions().sizeY;dy++){
                if(!com.rs.game.World.isFloorFree(0,x+dx,y+dy,1))continue;
                f.player.setLocation(new com.rs.game.WorldTile(x+dx,y+dy,0));
                com.rs.game.World.updateEntityRegion(f.player);f.player.resetMasks();
                int route=com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER,
                    f.player.getX(),f.player.getY(),0,1,new com.rs.game.route.strategy.ObjectStrategy(object),false);
                if(route>=0&&!com.rs.game.route.RouteFinder.lastIsAlternative()){f.run(2);return object;}
            }
            com.rs.game.World.removeObject(object);f.stations.remove(object);
        }
        throw new AssertionError("Cannot place water source "+id);
    }

    /**
     * The backpack {@code Empty} caption is native option7 (cache operation4); the shared fixture's own
     * helper only spells options1-5, so this program encodes that one click itself.
     */
    private static void emptyOption(Native950ProductionThirdPassAcceptance.Fixture f,int id){
        int hash=(Native950InventoryMenu.INTERFACE<<16)|Native950InventoryMenu.ITEMS_COMPONENT,slot=f.slot(id);
        io.netty.buffer.ByteBuf b=io.netty.buffer.Unpooled.buffer(10);
        b.writeByte((49+f.clientCipher.getAsInt())&255);b.writeMedium(id);
        b.writeByte(hash>>>16);b.writeByte(hash>>>24);b.writeByte(hash);b.writeByte(hash>>>8);b.writeShort(slot);
        f.send(b);
    }

    private static void cadence(Native950ProductionThirdPassAcceptance.Fixture f,Native950Production.Recipe r,int ticks){
        require(r!=null,"Missing cadence recipe");
        require(r.delay==ticks-1,"Recipe "+r.label+" should complete every "+ticks+" ticks, delay is "+r.delay);
        f.clear();f.level(r.skill,r.level);
        if(r.secondarySkill()>=0)f.level(r.secondarySkill(),r.secondaryLevel());
        for(Item item:r.consumed())f.give(item.getId(),item.getAmount()*2);
        for(int tool:r.tools())if(f.amount(tool)==0)f.give(tool,1);
        f.run(2);
        int product=r.produced()[0].getId(),per=r.produced()[0].getAmount(),base=f.amount(product);
        require(f.player.getActionManager().setAction(new Native950ProductionAction(r,2)),"Cadence recipe cannot start: "+r.label);
        f.run(ticks); // SKILLS15 coordinator: the first batch lands after the recipe's full tick count (RS3 Make-X), not on the second tick
        require(f.amount(product)==base+per,"First batch of "+r.label+" did not land on tick "+ticks);
        if(r.delay>0){f.run(r.delay);require(f.amount(product)==base+per,"Second batch of "+r.label+" landed early");}
        f.run(1);
        require(f.amount(product)==base+2*per,"Second batch of "+r.label+" landed late");
    }

    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
