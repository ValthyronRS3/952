package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.List;
import java.util.Random;

/**
 * big8 PASS 2 (arc): the Uncharted Isles' contract-only features (RS3 wiki <i>Uncharted Isles</i> "Contract-only
 * features", <i>Herb burner</i>, <i>Safe (Uncharted Isles)</i>, <i>Brazier</i>, <i>Wooden tortem</i>, <i>Ritual
 * circle</i>, <i>Summoning gong</i>, <i>Shrine</i>, <i>Nest (Uncharted Isles)</i>, <i>Kelp (The Arc)</i>).
 *
 * <p>"Some features will only appear on uncharted isles when the player is given a contract that relates to them from
 * Sojobo": the islet built for a voyage carries the active contract's feature (cache locs, the used form one id up)
 * and what it consumes lies on the sand. Each use counts one towards the contract:
 * <ul>
 *   <li>herb burner 104732 [Cleanse]: a grimy herb from the isle, 70 Herblore XP ("cleansing the herbs ... progresses
 *       the task");</li>
 *   <li>safe 104736 [Crack]: 70 Thieving XP, "You successfully open the safe, but...it's empty.";</li>
 *   <li>brazier 104730 [Light]: a driftwood, 70 Firemaking XP;</li>
 *   <li>wooden tortem 104726 [Repair]: Construction 92, 70 Construction XP;</li>
 *   <li>ritual circle 104734 [Sacrifice at]: three kelp (38759), 70 Runecrafting XP;</li>
 *   <li>Summoning gong 104741 [Strike]: 70 Summoning XP, "You bang the gong, but nothing answers the call...this time.";
 *       the last gong the contract needs brings a foo lion (23390) - "You have a summoned a mighty foo lion!";</li>
 *   <li>shrine 104728 [Worship]: 70 Prayer XP;</li>
 *   <li>nest 104738 [Put egg in]: an egg from the isle (38604), "about 24" Farming XP, and it hatches into a pekin.</li>
 * </ul>
 * ASSUMPTIONS (the wiki gives none): 2-4 features per islet ("visiting multiple islands is often required"), one herb or
 * egg per burner or nest plus one, three kelp per circle plus three, a driftwood per brazier.
 */
final class Native950ArcIsleFeatures {
    static final int TORTEM = 104726, SHRINE = 104728, BRAZIER = 104730, HERB_BURNER = 104732, RITUAL_CIRCLE = 104734, SAFE = 104736,
            NEST = 104738, GONG = 104741;
    static final int[] FEATURES = {TORTEM, SHRINE, BRAZIER, HERB_BURNER, RITUAL_CIRCLE, SAFE, NEST, GONG};
    static final int KELP = 38759, EGG = 38604, DRIFTWOOD = 37759, FOO_LION = 23390, PEKIN = 23362;
    static final int[] GRIMY_HERBS = {199, 201, 203, 205, 207, 209, 211, 213, 215, 2485, 217, 219};
    static final double XP = 70, NEST_XP = 24;

    private Native950ArcIsleFeatures() { }

    static boolean isFeature(int id) { for (int f : FEATURES) if (f == id) return true; return false; }

    /** The voyage's extras for the active contract: its camp (combat contracts) or its features and their materials. */
    static void forContract(Player p, Native950ArcUncharted.Plan plan) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.contractGiver == 0 || plan.free == null) return;
        Random r = new Random(plan.seed ^ 0x5EEDL ^ ((long) s.contractKind << 32));
        Native950ArcInhabitants.Camp camp = Native950ArcContracts.killCamp(s.contractKind);
        if (camp != null) { Native950ArcInhabitants.place(plan, new Native950ArcInhabitants.Camp[]{camp}, plan.free, plan.used, r); return; }
        int feature = Native950ArcContracts.featureObject(s.contractKind);
        if (feature < 0) return;
        int n = 2 + r.nextInt(3), placed = 0;
        for (int i = 0; i < n; i++) {
            int[] t = Native950ArcUncharted.takeTile(plan.free, plan.used, 1);
            if (t == null) break;
            plan.objects.add(new int[]{feature, t[0], t[1], 0});
            placed++;
        }
        int items = feature == HERB_BURNER || feature == NEST ? placed + 1 : feature == RITUAL_CIRCLE ? placed * 3 + 3 : feature == BRAZIER ? placed : 0;
        for (int i = 0; i < items; i++) {
            int[] t = Native950ArcUncharted.takeTile(plan.free, plan.used, 0);
            if (t == null) break;
            int item = feature == HERB_BURNER ? GRIMY_HERBS[r.nextInt(GRIMY_HERBS.length)] : feature == NEST ? EGG : feature == RITUAL_CIRCLE ? KELP : DRIFTWOOD;
            plan.ground.add(new int[]{item, 1, t[0], t[1]});
        }
        plan.specials.add(Native950ArcContracts.KINDS[s.contractKind].noun + " for your contract");
    }

    static boolean acceptsObject(WorldObject o, int option) { return o != null && isFeature(o.getId()) && option == 1; }

    /** One use of a feature on an uncharted isle. */
    static boolean use(Player p, WorldObject o) {
        if (Native950ArcUncharted.visit(p) == null) return false;
        int id = o.getId(), kind;
        String done;
        int skill; double xp = XP;
        switch (id) {
            case HERB_BURNER: {
                int herb = -1; for (int h : GRIMY_HERBS) if (p.getInventory().containsItem(h, 1)) { herb = h; break; }
                if (herb < 0) { p.sendMessage("You need a grimy herb to cleanse at the burner."); return false; }
                if (!Native950Skilling.consumeItem(p, herb, 1)) return false;
                skill = Skills.HERBLORE; kind = 35; done = "You cleanse the herb in the burner."; break;
            }
            case SAFE: skill = Skills.THIEVING; kind = 36; done = "You successfully open the safe, but...it's empty."; break;
            case NEST:
                if (!Native950Skilling.consumeItem(p, EGG, 1)) { p.sendMessage("You need an egg to put in the nest."); return false; }
                skill = Skills.FARMING; kind = 37; xp = NEST_XP; done = "You place the egg in the nest. It hatches into a pekin!"; break;
            case BRAZIER:
                if (!Native950Skilling.consumeItem(p, DRIFTWOOD, 1)) { p.sendMessage("You need some driftwood to light the brazier."); return false; }
                skill = Skills.FIREMAKING; kind = 38; done = "You light the brazier."; break;
            case TORTEM:
                if (p.getSkills().getLevel(Skills.CONSTRUCTION) < 92) { p.sendMessage("You need a Construction level of 92 to repair the tortem."); return false; }
                skill = Skills.CONSTRUCTION; kind = 39; done = "You repair the wooden tortem."; break;
            case RITUAL_CIRCLE:
                if (!Native950Skilling.consumeItem(p, KELP, 3)) { p.sendMessage("You need three kelp to sacrifice at the circle."); return false; }
                skill = Skills.RUNECRAFTING; kind = 40; done = "You sacrifice the kelp, siphoning its life energy to fuel your magic."; break;
            case GONG: skill = Skills.SUMMONING; kind = 41; done = null; break;
            case SHRINE: skill = Skills.PRAYER; kind = 42; done = "You worship at the shrine."; break;
            default: return false;
        }
        p.setNextAnimation(new Animation(Native950ArcGathering.FORAGE_ANIM));
        p.getSkills().addXp(skill, xp);
        World.removeObject(o);
        World.spawnObject(new WorldObject(id + 1, o.getType(), o.getRotation(), o));
        boolean counted = Native950ArcContracts.progress(p, kind);
        Native950ArcState s = Native950ArcState.get(p);
        boolean last = counted && s.contractKind == kind && s.contractProgress >= s.contractRequired;
        if (id == GONG) done = last ? "You have a summoned a mighty foo lion!" : "You bang the gong, but nothing answers the call...this time.";
        p.sendMessage(done);
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(p);
        if (v != null && (id == NEST || id == GONG && last)) {
            int[] at = Native950ArcJournal.besideLocal(p, v.instance);
            if (at != null) { NPC hatched = v.instance.spawnLocal(id == NEST ? PEKIN : FOO_LION, at[0], at[1], p.getPlane()); v.summoned.add(hatched); }
        }
        return true;
    }
}
