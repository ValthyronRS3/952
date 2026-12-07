package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.util.function.IntSupplier;

/**
 * SKILLS15 crafting: the Ithell district harmonium harps (RS3 wiki "Harp", fetched 4 Oct 2026). Before this pass only the
 * 910 legacy {@code PrifddinasHarp} existed (3 dust and 80 XP every 15 ticks, unreachable from the native router).
 * <ul>
 *   <li>"Playing the harps requires a minimum Crafting level of 75 and yields 80 Crafting experience and 1 harmonic dust for
 *       each successful note." "The chance to get dust rolls every 5 ticks, and cannot be sped up by spam-clicking."</li>
 *   <li>Success chart (Skilling success chart, harp section): low/high 80/180 at 100% in tune, minus 10 for every 10% out of
 *       tune (70/170 ... -10/90); RS3 interpolation {@code floor(low*(99-L)/98) + floor(high*(L-1)/98)} against
 *       {@code random(2550001) < 10000 * value} (Module:Skilling success chart, stat_random).</li>
 *   <li>"The chance for the harp to go out of tune only rolls if you do not get harmonic dust: this is 40% normally, and 20%
 *       with Ithell Voice of Seren active or an artificer's measure worn". "After the harp becomes entirely out of tune, the
 *       player is forced to stop playing entirely." Messages "for every 10% the harp is out of tune"; filtered chat shows
 *       only 20%, 50%, 80% and 100%.</li>
 *   <li>"Tuning a harp requires level 75 Construction and grants 50 Construction experience for every 10% the harp is out of
 *       tune." "Retuning takes 5 ticks". Clicking the harp while it is partly out of tune retunes it ("Clicking on the harp
 *       causes it to be 100% in tune again").</li>
 *   <li>Voice of Seren / artificer's measure: "yield an additional 20% Crafting experience per successful note and 20%
 *       additional Construction experience for tuning"; no native Voice of Seren exists, the measure is honoured.</li>
 *   <li>Presentation (INFERRED, report): player 25022 (sit down), 25021 (play, 58 frames / 3,000 ms = one 5-tick note),
 *       25023 (stand up); harp loc 25034 (58 frames / 3,000 ms, frameset 25853 in the Prifddinas loc block next to the robust
 *       glass machine's 25851/25852). The same ids are what the 910 code used. Map loc 94058 shows 94059 "Play" / 94060
 *       "Tune" through varbit 25951 (value 1 = out of tune).</li>
 * </ul>
 * Out-of-tune progress is the Prifddinas districts' saved field (tag 310), as the earlier district pass kept it.
 */
public final class Native950CraftingHarp {
    private Native950CraftingHarp() { }

    static final int HARP = 94058, TUNED = 94059, UNTUNED = 94060, VARBIT = 25951, DUST = 32622;
    static final int LEVEL = 75, TUNE_LEVEL = 75, XP = 80, TUNE_XP_PER_STEP = 50, NOTE_TICKS = 5, TUNE_TICKS = 5, STEPS = 10;
    static final int SIT = 25022, PLAY = 25021, STAND = 25023, HARP_PLAY = 25034;
    /** {harp x, harp y, stand x, stand y} on plane 1 (the 910 positions, outside the ring around the Ithell statue). */
    static final int[][] STANDS = {{2129, 3335, 2128, 3335}, {2132, 3338, 2132, 3339}, {2135, 3335, 2136, 3335}, {2132, 3332, 2132, 3331}};
    /** Both rolls go through the Prifddinas districts' RNG seam, so its acceptance can pin them as before. */
    static IntSupplier noteRolls = () -> Native950Prifddinas.roll.applyAsInt(2550001), tuneRolls = () -> Native950Prifddinas.roll.applyAsInt(100);

    static boolean isHarp(WorldObject o) { return o != null && o.getId() == HARP && o.getPlane() == 1 && stand(o) != null; }
    static WorldTile stand(WorldObject o) {
        if (o == null) return null;
        for (int[] s : STANDS) if (s[0] == o.getX() && s[1] == o.getY()) return new WorldTile(s[2], s[3], o.getPlane());
        return null;
    }

    /**
     * 0..10 tenths out of tune. The state is the Prifddinas districts' saved harp field (feature tag 310, percent 0..100,
     * which also publishes varbit 25951 when it changes and at login), so it survives a relog as the district pass kept it.
     */
    static int outOfTune(Player p) { return Math.max(0, Math.min(STEPS, Native950Prifddinas.detune(p) / 10)); }
    static void setOutOfTune(Player p, int steps) { Native950Prifddinas.detune(p, Math.max(0, Math.min(STEPS, steps)) * 10); }

    static boolean measureWorn(Player p) {
        Item item = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_CAPE);
        if (item != null && item.getId() == Native950CraftingPerks.MEASURE) return true;
        for (int slot = 0; slot < 19; slot++) { Item i = p.getEquipment() == null ? null : p.getEquipment().getItem(slot); if (i != null && i.getId() == Native950CraftingPerks.MEASURE) return true; }
        return false;
    }

    /** RS3 interpolation (Module:Skilling success chart, stat_random): the value compared with random(2550001)/10000. */
    static int interpolate(int low, int high, int level) {
        return Math.floorDiv(low * (99 - level), 98) + Math.floorDiv(high * (level - 1), 98);
    }
    static boolean note(int level, int steps, int roll) {
        int low = 80 - 10 * steps, high = 180 - 10 * steps;
        return roll < 10000L * interpolate(low, high, level);
    }

    /** One click on the harp (option 1: Play when tuned, Tune when entirely out of tune). */
    static void use(Player p, WorldObject harp) {
        if (!isHarp(harp)) return;
        int steps = outOfTune(p);
        if (steps > 0) {
            if (p.getSkills().getLevelForXp(Skills.CONSTRUCTION) < TUNE_LEVEL) {
                if (steps >= STEPS) { p.sendMessage("You need a Construction level of 75 to tune the harp."); return; } // local text (wiki silent)
            } else { p.getActionManager().setAction(new Tune(harp)); return; }
        }
        if (p.getSkills().getLevel(Skills.CRAFTING) < LEVEL) { p.sendMessage("You need a Crafting level of at least 75 to play the harp."); return; } // local text
        p.getActionManager().setAction(new Play(harp));
    }

    static final class Play extends Action {
        private final WorldObject harp;
        Play(WorldObject harp) { this.harp = harp; }
        private boolean valid(Player p) {
            return isHarp(harp) && outOfTune(p) < STEPS && p.getSkills().getLevel(Skills.CRAFTING) >= LEVEL && Native950Prifddinas.beside(p, harp);
        }
        @Override public boolean start(Player p) {
            if (!valid(p)) return false;
            p.faceObject(harp);
            p.setNextAnimation(new Animation(SIT));
            setActionDelay(p, Native950Skilling.cadence(NOTE_TICKS));
            return true;
        }
        @Override public boolean process(Player p) { return valid(p); }
        @Override public int processWithDelay(Player p) {
            if (!valid(p)) return -1;
            p.faceObject(harp);
            p.setNextAnimation(new Animation(PLAY));
            Native950QuestPresentation.locAnim(harp, HARP_PLAY);
            int steps = outOfTune(p);
            if (note(p.getSkills().getLevel(Skills.CRAFTING), steps, noteRolls.getAsInt())) {
                if (!Native950Skilling.giveItem(p, DUST, 1)) { p.sendMessage("You don't have enough inventory space for the harmonic dust."); return -1; } // local text
                double xp = XP * (measureWorn(p) ? 1.2 : 1.0);
                p.getSkills().addXp(Skills.CRAFTING, xp);
                Native950CraftingBoosts.experience(p, XP);
                Native950SkillingPets.experience(p, Skills.CRAFTING, XP);
                return Native950Skilling.cadence(NOTE_TICKS);
            }
            int chance = measureWorn(p) ? 20 : 40;
            if (tuneRolls.getAsInt() < chance) {
                steps++;
                setOutOfTune(p, steps);
                String line = steps >= STEPS ? "Your harp is completely out of tune." : "Your harp is " + steps * 10 + "% out of tune."; // local text (wiki: a chat indicator every 10%)
                if (steps == 2 || steps == 5 || steps == 8 || steps >= STEPS) p.sendMessage(line); else p.sendFilteredMessage(line);
                if (steps >= STEPS) return -1;
            }
            return Native950Skilling.cadence(NOTE_TICKS);
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(STAND)); setActionDelay(p, 1); }
    }

    /** "Retuning takes 5 ticks"; then the harp is played again. */
    static final class Tune extends Action {
        private final WorldObject harp;
        Tune(WorldObject harp) { this.harp = harp; }
        @Override public boolean start(Player p) {
            if (!isHarp(harp) || outOfTune(p) == 0 || p.getSkills().getLevelForXp(Skills.CONSTRUCTION) < TUNE_LEVEL || !Native950Prifddinas.beside(p, harp)) return false;
            p.faceObject(harp);
            setActionDelay(p, Native950Skilling.cadence(TUNE_TICKS));
            return true;
        }
        @Override public boolean process(Player p) { return isHarp(harp) && Native950Prifddinas.beside(p, harp); }
        @Override public int processWithDelay(Player p) {
            int steps = outOfTune(p);
            if (steps > 0) {
                p.getSkills().addXp(Skills.CONSTRUCTION, TUNE_XP_PER_STEP * steps * (measureWorn(p) ? 1.2 : 1.0));
                setOutOfTune(p, 0);
                p.sendFilteredMessage("You tune the harp."); // local text
            }
            if (p.getSkills().getLevel(Skills.CRAFTING) >= LEVEL) {
                Play play = new Play(harp);
                com.rs.game.tasks.WorldTasksManager.schedule(new com.rs.game.tasks.WorldTask() { @Override public void run() { p.getActionManager().setAction(play); } });
            }
            return -1;
        }
        @Override public void stop(Player p) { setActionDelay(p, 1); }
    }

    static void verifyCacheBindings() {
        for (int seq : new int[] {SIT, PLAY, STAND, HARP_PLAY})
            if (!Native950CraftingAssets.pin("sequence", seq, 20, 7)) throw new IllegalStateException("Changed950 harp sequence " + seq);
        for (int obj : new int[] {HARP, TUNED, UNTUNED})
            if (!Native950CraftingAssets.pin("object", obj, 16, 8)) throw new IllegalStateException("Changed950 harp loc " + obj);
        if (!Native950CraftingAssets.item(DUST)) throw new IllegalStateException("Changed950 harmonic dust");
    }
}
