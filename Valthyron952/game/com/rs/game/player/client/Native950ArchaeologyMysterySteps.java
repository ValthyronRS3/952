package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.ArrayList;
import java.util.List;

/**
 * BIG8 PASS 2 Archaeology: the puzzle mysteries this port drives step by step. Each step is the value of the mystery's
 * own client varbit, which also switches the dig site's scenery (the multilocs of the 950 map read it), so the saved
 * step (Progress ext 2) is published straight to that varbit.
 *
 * <p><b>Breaking the Seal</b> (Kharid-et, level 12, 900 XP; RS3 wiki): varbit 47184 on multiloc 116920 (map 3373,3178)
 * 0-1 fort debris (116921), 2 / 3 / 4 smaller debris (116922-116924), 5 the sealed fort entrance (116925, "Open"),
 * 6 the open entrance (116926, "Enter") = solved (script 14584). "Speak to Dr Nabanik ... to receive a centurion's seal
 * (damaged)" (his Mysteries option) = 1; "excavate the fort debris ... until it dwindles down to nothing" ([[Fort
 * debris]]: level 12, 9.3 XP per success, Third Age iron / Zarosian insignia 3/10, imperial steel / samite silk 2/10,
 * ancient gravel 3/20 soil, "approximately 5 minutes and 15 seconds to clear") = 2..5; "Go through the fort entrance
 * with the restored centurion's seal in your backpack" = 6. APPROXIMATION: each of the four debris stages takes 15
 * successful excavations (the wiki gives only the total time); "Enter" lands at the Kharid-et dig site landing.</p>
 *
 * <p><b>Fallen Angels</b> (Everlight, level 42, 2,100 XP): varbit 47035 on multiloc 116491 (map 3691,3183; 1 shows the
 * empty grave, 116235 "Rebury"). The icyene remains (49989, "Can only be obtained once") come from the prodromoi /
 * monoceros remains while the mystery is open; "Go speak to the site manager Vanescula Drakan" = 1; the empty grave
 * reburied with the remains and a restored 'frying pan' in the backpack = 2 (the remains are laid to rest); "Go back
 * and talk to Vanescula" = 3 = solved. APPROXIMATION: the remains roll 1/50 per successful excavation (the wiki gives no
 * rate); the keramos material caches are not a source here.</p>
 */
public final class Native950ArchaeologyMysterySteps {
    public static final int FORT = 116920, GRAVE = 116491, SEAL_DAMAGED = 50088, SEAL = 50089, ICYENE_REMAINS = 49989, FRYING_PAN = 49778;
    static final int BREAKING_THE_SEAL = 3274, FALLEN_ANGELS = 3152;
    static final int[] FORT_MATERIALS = {49460, 49514, 49462, 49506}, FORT_WEIGHTS = {3, 3, 2, 2};
    static final int FORT_SOIL = 49517, FORT_SOIL_CHANCE = 1500;
    /** Successful excavations per debris stage (package-private so the acceptance can shorten the 4 x 15). */
    static int clearsPerStage = 15;
    static final double FORT_XP = 9.3;
    static final String[] REMAINS_SOURCES = {"Prodromoi remains", "Monoceros remains"};
    private Native950ArchaeologyMysterySteps() { }

    static Native950ArchaeologyMysteries.Mystery mystery(int row) { return Native950ArchaeologyMysteries.byRow(row); }
    static int step(Player p, int row) { Native950ArchaeologyMysteries.Mystery m = mystery(row); return m == null ? 0 : Native950ArchaeologyState.progress(p).step(m.index); }
    /** Saves and publishes a step; the final value solves the mystery (XP, Mystery Solver). */
    static void setStep(Player p, int row, int value) {
        Native950ArchaeologyMysteries.Mystery m = mystery(row);
        if (m == null) return;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p);
        s.steps[m.index] = (byte) value;
        Native950ArchaeologyState.store(p, s);
        Native950ArchaeologyUi.varbit(p, m.varbit, value);
        if (value == m.value) Native950ArchaeologyMysteries.finish(p, m);
    }

    // ------------------------------------------------------------------ scenery
    public static boolean handlesObject(WorldObject o) { return o != null && (o.getId() == FORT || o.getId() == GRAVE); }
    public static boolean object(Player p, WorldObject o) {
        if (p == null || o == null) return false;
        if (o.getId() == FORT) return fort(p, o);
        if (o.getId() == GRAVE) return grave(p);
        return false;
    }
    static boolean fort(Player p, WorldObject o) {
        int step = step(p, BREAKING_THE_SEAL);
        if (step >= 6) return enter(p);
        if (step == 5) {
            if (!p.getInventory().containsItem(SEAL, 1)) { p.sendMessage("A purple barrier seals the entrance. It bears the mark of a centurion's seal."); return true; }
            p.sendMessage("The centurion's seal in your backpack glows, and the barrier fades.");
            setStep(p, BREAKING_THE_SEAL, 6);
            return true;
        }
        if (step < 1) { p.sendMessage("Debris covers the Kharid-et wall. Dr Nabanik might know what lies behind it."); return true; }
        if (p.getSkills().getLevel(Skills.ARCHAEOLOGY) < 12) { p.sendMessage("You need an Archaeology level of 12 to clear the fort debris."); return true; }
        if (Native950Archaeology.mattock(p) < 0) { p.sendMessage("You need a mattock you can use in your backpack, weapon slot, or tool belt."); return true; }
        return p.getActionManager().setAction(new Clear(o));
    }
    static boolean enter(Player p) {
        WorldTile site = Native950ArchaeologyTravel.site("Kharid-et Dig Site");
        if (site == null) { p.sendMessage("The fort lies open."); return true; }
        WorldTile to = Native950ArchaeologyTravel.landing(site);
        p.stopAll(); p.resetWalkSteps(); p.setNextWorldTile(to);
        p.sendMessage("You enter the Kharid-et fort.");
        return true;
    }
    /** Fort debris: a level-12 excavation whose progress uncovers the entrance (varbit 47184 1 -> 5). */
    static final class Clear extends Action {
        final WorldObject object; WorldTile origin; int successes;
        Clear(WorldObject o) { object = o; }
        public boolean start(Player p) { origin = new WorldTile(p); p.setNextFaceWorldTile(object); p.sendMessage("You start clearing the fort debris."); setActionDelay(p, 1); return true; }
        public boolean process(Player p) { return origin != null && p.matches(origin) && step(p, BREAKING_THE_SEAL) >= 1 && step(p, BREAKING_THE_SEAL) < 5 && Native950Archaeology.mattock(p) >= 0; }
        public int processWithDelay(Player p) {
            if (!process(p)) return -1;
            int tool = Native950Archaeology.mattock(p);
            p.setNextAnimation(new Animation(830));
            boolean success = com.rs.utils.Utils.random(10000) < Native950ArchaeologyBoosts.successChance(p, Native950Archaeology.focus(tool));
            List<Item> give = new ArrayList<>();
            if (success) give.add(new Item(Native950Archaeology.roll(FORT_MATERIALS, FORT_WEIGHTS, 10, com.rs.utils.Utils.random(10)), 1));
            if (com.rs.utils.Utils.random(10000) < FORT_SOIL_CHANCE) give.add(new Item(FORT_SOIL, 1));
            if (!give.isEmpty() && !Native950Skilling.giveItems(p, give.toArray(new Item[0]))) { p.sendMessage("Your backpack is full."); return -1; }
            if (success) { Native950Archaeology.addXp(p, FORT_XP, true); successes++; }
            if (successes >= clearsPerStage) {
                successes = 0;
                int next = step(p, BREAKING_THE_SEAL) + 1;
                setStep(p, BREAKING_THE_SEAL, next);
                p.sendMessage(next >= 5 ? "The last of the debris falls away, revealing a sealed entrance to the fort." : "The pile of debris shrinks.");
                if (next >= 5) return -1;
            }
            return Native950Skilling.cadence(Native950Archaeology.EXCAVATION_TICKS);
        }
        public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }
    static boolean grave(Player p) {
        int step = step(p, FALLEN_ANGELS);
        if (step != 1) { p.sendMessage(step >= 2 ? "The grave rests in peace." : "Nothing interesting happens."); return true; }
        if (!p.getInventory().containsItem(ICYENE_REMAINS, 1) || !p.getInventory().containsItem(FRYING_PAN, 1)) {
            p.sendMessage("You need the icyene remains and a restored 'frying pan' to rebury the grave."); return true;
        }
        p.getInventory().deleteItem(ICYENE_REMAINS, 1);
        setStep(p, FALLEN_ANGELS, 2);
        p.sendMessage("You lay the icyene to rest, digging the grave with the old 'frying pan'. Vanescula should hear of this.");
        return true;
    }

    // ------------------------------------------------------------------ finds
    /** Fallen Angels' icyene remains: once, while the mystery is open, from the prodromoi / monoceros remains. */
    static int roll(Player p, Native950ArchaeologyData.Hotspot site, boolean success) {
        if (!success || site == null) return -1;
        boolean source = false; for (String s : REMAINS_SOURCES) source |= s.equals(site.name);
        if (!source || step(p, FALLEN_ANGELS) != 0 || (Native950ArchaeologyState.progress(p).mysteryFlags & (1L << FLAG_REMAINS)) != 0) return -1;
        int denominator = Native950ArchaeologyMysteries.testDenominator > 0 ? Native950ArchaeologyMysteries.testDenominator : Native950ArchaeologyMysteries.UNCOMMON;
        return com.rs.utils.Utils.random(denominator) == 0 ? ICYENE_REMAINS : -1;
    }
    static final int FLAG_REMAINS = 8;
    static void found(Player p, int item) {
        if (item != ICYENE_REMAINS) return;
        Native950ArchaeologyState.Progress s = Native950ArchaeologyState.progress(p); s.mysteryFlags |= 1L << FLAG_REMAINS; Native950ArchaeologyState.store(p, s);
        p.sendMessage("<col=ffff00>You have found the remains of an icyene! Vanescula Drakan will want to know. (Fallen Angels)</col>");
    }

    // ------------------------------------------------------------------ site managers
    /** Extra "Mysteries" lines for the puzzle steps a manager moves on. */
    static List<Native950ProductionMenu.Choice> choices(Player p, String site) {
        List<Native950ProductionMenu.Choice> out = new ArrayList<>();
        if ("Kharid-et".equals(site) && step(p, BREAKING_THE_SEAL) == 0)
            out.add(new Native950ProductionMenu.Choice("Breaking the Seal: ask about the fort", () -> nabanik(p)));
        if ("Everlight".equals(site)) {
            int step = step(p, FALLEN_ANGELS);
            if (step == 0 && p.getInventory().containsItem(ICYENE_REMAINS, 1))
                out.add(new Native950ProductionMenu.Choice("Fallen Angels: show her the icyene remains", () -> vanescula(p)));
            if (step == 2) out.add(new Native950ProductionMenu.Choice("Fallen Angels: the icyene is at rest", () -> vanescula(p)));
        }
        return out;
    }
    static boolean nabanik(Player p) {
        if (step(p, BREAKING_THE_SEAL) != 0) return false;
        if (!Native950Skilling.canGiveItems(p, new Item[]{new Item(SEAL_DAMAGED, 1)})) { p.sendMessage("Dr Nabanik has something for you: make room in your backpack."); return false; }
        Native950Skilling.giveItems(p, new Item[]{new Item(SEAL_DAMAGED, 1)});
        setStep(p, BREAKING_THE_SEAL, 1);
        p.sendMessage("Dr Nabanik hands you a damaged centurion's seal: \"Clear the debris from the fort wall and restore this. It should open the way in.\"");
        return true;
    }
    static boolean vanescula(Player p) {
        int step = step(p, FALLEN_ANGELS);
        if (step == 0 && p.getInventory().containsItem(ICYENE_REMAINS, 1)) {
            setStep(p, FALLEN_ANGELS, 1);
            p.sendMessage("Vanescula: \"An icyene... She deserves a proper burial. There is a grave beyond the cliff south of camp; take a restored 'frying pan' to dig with.\"");
            return true;
        }
        if (step == 2) { setStep(p, FALLEN_ANGELS, 3); return true; }
        return false;
    }
}
