package com.rs.game.player.client;

import com.rs.game.Hit;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11 agility pass (28 Sep 2026): the Ape Atoll, Werewolf and Agility Pyramid courses, their special rules, and the
 * agile top/legs rewards. Every value is the current RS3 wiki's (page and section cited at each constant); values the
 * wiki does not publish are marked {@code APPROX (wiki silent)} and listed in temp/skills11/status/agility-report.md.
 *
 * <p>The obstacle rows live in {@code resources/native950/agility-courses-skills11-950.tsv} and run through the existing
 * {@link Native950AgilityCourses} engine (routing, movement, level gates, lap order). This class owns what differs:
 * <ul>
 * <li><b>Ape Atoll Agility Course</b>: 48 Agility "(cannot be boosted)", a worn ninja monkey greegree or its small
 *     variant, partial completion of Monkey Madness (quest gate coded, enforced once the quest is native), failures
 *     until level 70 with the wiki's per-obstacle consequences (washed to the start bank / to the tropical tree
 *     island / slide back).</li>
 * <li><b>Werewolf Agility Course</b>: ring of charos to pass the trapdoor (enforced once Creature of Fenkenstrain is
 *     native), the Agility Boss's stick (a ground item that disappears after 90 seconds), the deathslide as the only
 *     failable obstacle (never failed at 80 Agility + 80 Strength + at most 2 kg; no headgear except nimble
 *     headwear; a fall pays 180/160/140), and the Agility Trainer's Give-Stick reward of 264.</li>
 * <li><b>Agility Pyramid</b>: the stone blocks (18) and pyramid blocks (0) are floor triggers here, falls drop the player
 *     one pyramid level, the climbing rocks give one pyramid top per ascent (restored by leaving through the doorway)
 *     and Simon Templeton buys each top for 1,000 coins.</li>
 * <li><b>Agile legs / agile top</b>: 250 perfect (no failed obstacle) laps of the advanced Gnome Stronghold / advanced
 *     Barbarian Outpost course, collected from a gnome trainer / Gunnjorn, free to reclaim.</li>
 * </ul>
 */
public final class Native950AgilitySkills11 {
    private Native950AgilitySkills11() { }

    static final int APE_ATOLL = Native950AgilityCourses.APE_ATOLL, WEREWOLF = Native950AgilityCourses.WEREWOLF,
            PYRAMID = Native950AgilityCourses.PYRAMID;

    // ---- ids (each checked by name in dumps/items.txt and dumps/npcs.txt, cache 2721) --------------------------------
    static final int SMALL_NINJA_GREEGREE = 4024, NINJA_GREEGREE = 4025;          // "Ninja monkey greegree (small)", "Ninja monkey greegree"
    static final int STICK = 4179, PYRAMID_TOP = 6970, COINS = 995;                // "Stick", "Pyramid top"
    static final int RING_OF_CHAROS = 4202, RING_OF_CHAROS_A = 6465;               // "Ring of charos", "Ring of charos (a)"
    static final int AGILE_TOP = 14936, AGILE_LEGS = 14938;                         // "Agile top", "Agile legs" (inventory ids)
    static final int NIMBLE_HEADWEAR = 36894;                                       // "Nimble headwear"
    static final int GNOME_TRAINER = 162, GUNNJORN = 607, AGILITY_TRAINER = 1664, SIMON_TEMPLETON = 3123;
    static final int TRAPDOOR = 5132;                                               // opened "Trapdoor" [Climb-down] east of Canifis (5131 [Open] is navigation)
    /** Quest catalogue keys (enum 2252): Monkey Madness 73, Creature of Fenkenstrain 26. */
    static final int MONKEY_MADNESS = 73, CREATURE_OF_FENKENSTRAIN = 26;

    /** Agility Pyramid #Reward: "Simon Templeton will exchange 1,000 coins ... for each pyramid top". */
    static final int PYRAMID_TOP_COINS = 1000;
    /** Werewolf Agility Course: "Give-stick Agility Trainer 264". */
    static final double STICK_XP = 264;
    /** Werewolf Agility Course, deathslide note: "they will only receive 180, 160 or 140 experience". */
    static final double[] DEATHSLIDE_FALL_XP = { 180, 160, 140 };
    /** Werewolf Agility Course, Take stick: "After 90 seconds ... it will disappear". */
    static final int STICK_SECONDS = 90;
    /** Agile top / Agile legs: "250 'perfect' (without failing) laps". */
    static final int PERFECT_LAPS = 250;

    // ---- gates ------------------------------------------------------------------------------------------------------

    static final int BRIMHAVEN = Native950AgilityCourses.BRIMHAVEN;
    static boolean owns(int course) { return course == APE_ATOLL || course == WEREWOLF || course == PYRAMID || course == BRIMHAVEN
            || Native950AgilityDorgeshKaan.owns(course); } // SKILLS11P2 agility: Dorgesh-Kaan

    /** Quest gate predicate: enforced only when the quest is implemented natively (standing rule). */
    static boolean questGateOpen(Player p, int key) {
        return !Native950QuestRegistry.implemented(key) || Native950QuestRegistry.status(p, key) == 2 || Native950QuestRegistry.status(p, key) == 1 && key == MONKEY_MADNESS;
    }

    static boolean wearing(Player p, int... ids) {
        if (p == null || p.getEquipment() == null) return false;
        for (int id : ids) for (int slot = 0; slot < 19; slot++) {
            Item item = p.getEquipment().getItem(slot);
            if (item != null && item.getId() == id) return true;
        }
        return false;
    }

    /** Ape Atoll Agility Course: "A ninja monkey greegree or small variant (other types of monkeys are not agile enough)". */
    static boolean ninjaMonkey(Player p) { return wearing(p, SMALL_NINJA_GREEGREE, NINJA_GREEGREE); }

    /** A refusal message for a course-specific rule, or null. Called before the level check. */
    static String refusal(Player p, Native950AgilityCourses.Obstacle row) {
        String s15 = Native950AgilitySkills15.refusal(p, row); // SKILLS15 agility: Grand Tree / Ghosts Ahoy / ring of charos / Ape Atoll followers
        if (s15 != null) return s15;
        String p2 =Native950AgilitySkills11P2.refusal(p, row); // SKILLS11P2 agility: quest gates, Exiled Kalphite Hive rubble
        if (p2 != null) return p2;
        if (row != null && row.course == Native950AgilityCourses.SHORTCUT && "Grapple".equalsIgnoreCase(row.option)) return grappleRefusal(p, row);
        if (row == null || !owns(row.course)) return null;
        if (Native950AgilityDorgeshKaan.owns(row.course)) return Native950AgilityDorgeshKaan.refusal(p, row); // SKILLS11P2 agility
        if (row.course == BRIMHAVEN) return Native950AgilityArena.refusal(p, row);
        if (row.course == APE_ATOLL) {
            // Ape Atoll Agility Course #Trivia: the boosted-below-48 message and the not-a-ninja-monkey message.
            if (p.getSkills().getLevelForXp(Skills.AGILITY) < row.level && p.getSkills().getLevel(Skills.AGILITY) >= row.level)
                return "This is a seriously difficult course. Potions won't help you get around!";
            if (!questGateOpen(p, MONKEY_MADNESS)) return "You need to have made progress in Monkey Madness to use this course.";
            if (!ninjaMonkey(p)) return "Only the stealthy and agile monkey can use this!";
        }
        if (row.course == PYRAMID && (row.id == 10855 || row.id == 10856)) { // SKILLS11P2 agility: leave-without-the-top warning
            String warn = Native950AgilitySkills11P2.pyramidLeaveWarning(p, Boolean.TRUE.equals(p.getTemporaryAttributtes().get(PYRAMID_ASCENT)),
                    Boolean.TRUE.equals(p.getTemporaryAttributtes().get(PYRAMID_TOP_TAKEN)));
            if (warn != null) return warn;
        }
        if (row.course == WEREWOLF && row.id == TRAPDOOR && !questGateOpen(p, CREATURE_OF_FENKENSTRAIN) && !wearing(p, RING_OF_CHAROS, RING_OF_CHAROS_A))
            return "The werewolf guarding the trapdoor will not let you pass without a ring of charos."; // local text; the wiki gives none
        if (row.course == WEREWOLF && row.fail == Native950AgilityFailure.PASS_REDUCED) {
            // Werewolf Agility Course, deathslide: "No item may be worn in the head slot, other than nimble headwear".
            Item hat = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_HAT);
            if (hat != null && hat.getId() != NIMBLE_HEADWEAR) return "You can't grip the zip line with something on your head."; // local text
        }
        return null;
    }

    // ---- mithril grapple shortcuts ("Shortcuts" table; e.g. Strong tree (Lumbridge/Al Kharid): "8 Agility, 37 Ranged,
    // and 19 Strength ... Players must have an enhanced grappling hook, or a mithril grapple and crossbow equipped") ------
    static final int MITHRIL_GRAPPLE = 9419, MITHRIL_GRAPPLE_ALT = 34368, ENHANCED_GRAPPLING_HOOK = 42453;

    /** {Ranged, Strength} per grapple shortcut (Shortcuts table). The id 244 serves Lumbridge and Karamja. */
    static int[] grappleLevels(Native950AgilityCourses.Obstacle row) {
        int[] p2 = Native950AgilitySkills11P2.grappleLevels(row.id); // SKILLS11P2 agility: Falador wall, Catherby rocks
        if (p2 != null) return p2;
        if (row.id == 241 || row.id == 244 && row.y == 3180) return new int[] { 37, 19 };   // River Lum
        if (row.id == 244) return new int[] { 42, 21 };                                     // Karamja Volcano
        if (row.id == 251) return new int[] { 39, 22 };                                     // Obelisk of Water island column
        if (row.id == 215 || row.id == 216) return new int[] { 21, 38 };                    // Yanille wall
        return new int[] { 1, 1 };
    }

    static boolean hasGrapple(Player p) {
        if (wearing(p, ENHANCED_GRAPPLING_HOOK) || p.getInventory() != null && p.getInventory().containsItem(ENHANCED_GRAPPLING_HOOK, 1)) return true;
        if (!wearing(p, MITHRIL_GRAPPLE, MITHRIL_GRAPPLE_ALT)) return false;
        Item weapon = p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_WEAPON);
        String name = weapon == null ? null : weapon.getDefinitions().getName();
        return name != null && name.toLowerCase(java.util.Locale.ROOT).contains("crossbow");
    }

    static String grappleRefusal(Player p, Native950AgilityCourses.Obstacle row) {
        int[] levels = grappleLevels(row);
        // SKILLS15 agility: Transcript:Wall (Falador) #Grapple - "You need at least 19 Ranged, 11 Agility and 37 Strength to do that." /
        // "You need a crossbow and a mithril grapple-tipped bolt with a rope equipped to do that." (the same grapple handler serves every row)
        if (p.getSkills().getLevel(Skills.RANGE) < levels[0] || p.getSkills().getLevel(Skills.STRENGTH) < levels[1] || Native950AgilityCourses.effectiveLevel(p, row) < row.level)
            return "You need at least " + levels[0] + " Ranged, " + row.level + " Agility and " + levels[1] + " Strength to do that.";
        if (!hasGrapple(p)) return "You need a crossbow and a mithril grapple-tipped bolt with a rope equipped to do that.";
        return null;
    }

    /** Werewolf stepping stones stand in water: their landing tile is scenery, not floor. */
    static boolean landsOnScenery(Native950AgilityCourses.Obstacle row) {
        return row != null && row.course == WEREWOLF && row.id == 35996;
    }

    // ---- failure ----------------------------------------------------------------------------------------------------

    /** Roll source; acceptance programs pin it. Shares Native950AgilityCourses.rolls by default. */
    static java.util.function.DoubleSupplier rolls() { return Native950AgilityCourses.rolls; }

    /** Success chance for the courses this class owns. */
    static double success(Player p, Native950AgilityCourses.Obstacle row) {
        double published = Native950AgilitySkills15.success(p, row); // SKILLS15 agility: Ape Atoll and Agility Pyramid obstacle pages publish success charts
        if (!Double.isNaN(published)) return published;
        int level = p.getSkills().getLevel(Skills.AGILITY);
        if (row.course == APE_ATOLL) // "Players will stop failing the obstacles at level 70 Agility." Ramp below: APPROX (wiki silent)
            return Native950AgilityFailure.rampSuccess(level, 48, 70);
        if (row.course == WEREWOLF) {
            // "With level 80 in Agility and Strength and a weight of 2kg or lower, this obstacle will never be failed."
            if (level >= 80 && p.getSkills().getLevel(Skills.STRENGTH) >= 80 && weight(p) <= 2) return 1;
            // "At level 72 Agility, the failure rate drops significantly." Curve: APPROX (wiki silent)
            return Math.min(0.97, Native950AgilityFailure.rampSuccess(level, 60, 80));
        }
        // Agility Pyramid: "Many of the pyramid's obstacles can be failed"; no chance is published. APPROX (wiki silent):
        // the course ramp from 75% at level 30 to certainty at 75.
        return Native950AgilityFailure.rampSuccess(level, 30, PYRAMID_NO_FAIL);
    }
    /** APPROX (wiki silent): the Agility Pyramid publishes no no-fail level. */
    static final int PYRAMID_NO_FAIL = 75;

    static double weight(Player p) { try { return p.getWeight(); } catch (RuntimeException unavailable) { return 0; } }

    static boolean fails(Player p, Native950AgilityCourses.Obstacle row) {
        if (row.fail == Native950AgilityFailure.NONE) return false;
        if (Native950AgilityDorgeshKaan.owns(row.course)) return Native950AgilityDorgeshKaan.fails(p, row); // SKILLS11P2 agility
        if (row.course == BRIMHAVEN) return Native950AgilityArena.fails(p, row);
        return rolls().getAsDouble() >= success(p, row);
    }

    /** Life points and landing tile of a failed FALL obstacle; tile null = the player stays and retries. */
    static final class Fall {
        final int lifePoints; final WorldTile tile; final String message;
        Fall(int lifePoints, WorldTile tile, String message) { this.lifePoints = lifePoints; this.tile = tile; this.message = message; }
    }

    // Ape Atoll Agility Course, obstacle table: "washed to the bank at the start of the course" / "washed to the island at
    // the bottom of the tropical tree obstacle" / "slide back down the slope and can immediately try again".
    static final WorldTile APE_START_BANK = new WorldTile(2757, 2746, 0);   // APPROX tile: the east bank below the waterfall
    static final WorldTile APE_TREE_ISLAND = new WorldTile(2753, 2742, 0);  // the landing tile of the stepping stone

    /** Agility Pyramid level of a tile: planes 1-3 of the pyramid proper, and the upper pyramid stored at x 3040. */
    static int pyramidLevel(WorldTile t) {
        if (t.getX() < 3100) return t.getPlane() == 3 ? 5 : 4;
        return t.getPlane();
    }
    /** Where a fall from a pyramid level lands: the arrival tile of the level below (APPROX tile; the wiki says "one level down"). */
    static WorldTile pyramidBelow(int level) {
        switch (level) {
            case 5: return new WorldTile(3041, 4695, 2);
            case 4: return new WorldTile(3358, 2837, 3);
            case 3: return new WorldTile(3357, 2835, 2);
            case 2: return new WorldTile(3354, 2833, 1);
            default: return new WorldTile(3364, 2830, 0);
        }
    }

    static Fall fall(Player p, Native950AgilityCourses.Obstacle row) {
        int lp = p.getHitpoints() * 10;
        if (row.course == BRIMHAVEN) return new Fall(Native950AgilityArena.damage(p), null, Native950AgilityArena.unsafePlank(row)
                ? "The plank cracks under your weight and you fall." : "You lose your balance and fall off the obstacle.");
        if (row.course == APE_ATOLL) {
            // Damage: APPROX (wiki silent) - the course engine's pit formula floor(lp/7.75)+8.
            int dmg = (int) Math.floor(lp / 7.75) + 8;
            switch (row.stage) {
                case 1: return new Fall(dmg, APE_START_BANK, "You fall into the waterfall and are washed back to the start of the course.");
                case 2: case 4: return new Fall(dmg, APE_TREE_ISLAND, "You fall into the waterfall and are washed onto the island below the tropical tree.");
                case 3: return new Fall(dmg, null, "You slide back down the skull slope.");
                default: return new Fall(dmg, APE_START_BANK, "You fall into the water and are washed back to the bank.");
            }
        }
        if (row.course == PYRAMID) {
            int level = pyramidLevel(row.entry);
            // Agility Pyramid #Obstacles: low wall slip 40; ledge and plank fall one level 100; gaps fall one level 80.
            if (row.option.equalsIgnoreCase("Climb-over")) return new Fall(40, null, "You slip and hurt yourself on the low wall.");
            int dmg = row.option.equalsIgnoreCase("Jump") || row.id == 10882 || row.id == 10884 || row.id == 10885 || row.id == 10861 || row.id == 10862 ? 80 : 100;
            return new Fall(dmg, pyramidBelow(level), "You lose your footing and fall to the level below.");
        }
        return null;
    }

    /** Applies a failed FALL obstacle: damage, relocation, lap cleared. False when the row has no fall rule. */
    static boolean applyFall(Player p, Native950AgilityCourses.Obstacle row) {
        if (row == null || !owns(row.course) || row.fail != Native950AgilityFailure.FALL) return false;
        if (Native950AgilityDorgeshKaan.owns(row.course)) return Native950AgilityDorgeshKaan.applyFall(p, row); // SKILLS11P2 agility
        Fall f = fall(p, row);
        if (f == null) return false;
        hurt(p, f.lifePoints);
        if (f.tile != null) { Native950AgilityCourses.clear(p, row.course); p.resetWalkSteps(); p.setNextWorldTile(new WorldTile(f.tile)); }
        p.sendMessage(f.message);
        return true;
    }

    /** Wiki life points to engine hit points (10 LP each), never below 1. */
    static int hurt(Player p, int lifePoints) {
        int damage = (lifePoints + 9) / 10;
        damage = Math.min(damage, Math.max(0, p.getHitpoints() - 1));
        if (damage <= 0) return 0;
        p.setHitpoints(p.getHitpoints() - damage);
        p.getNextHits().add(new Hit(p, damage, Hit.HitLook.REGULAR_DAMAGE, 0));
        p.addHitBars();
        p.refreshHitPoints();
        return damage;
    }

    // ---- completion -------------------------------------------------------------------------------------------------

    private static final String PYRAMID_ASCENT = "S11AgilityPyramidAscent", PYRAMID_TOP_TAKEN = "S11AgilityPyramidTopTaken",
            WEREWOLF_LAP = "S11AgilityWerewolfLap", WEREWOLF_STICK = "S11AgilityWerewolfStick";

    static double complete(Player p, Native950AgilityCourses.Obstacle row, boolean failedPass) {
        if (Native950AgilityDorgeshKaan.owns(row.course)) return Native950AgilityDorgeshKaan.complete(p, row); // SKILLS11P2 agility
        Native950AgilityCourses.Course c = Native950AgilityCourses.course(row.course);
        double xp = row.xp;
        if (row.course == PYRAMID) return pyramid(p, row, xp);
        if (row.course == BRIMHAVEN) {
            if (row.stage == -1) { Native950AgilityArena.entered(p); return xp; }
            return Native950AgilityArena.arenaXp(p, xp);
        }
        if (row.stage == -1) { Native950AgilityCourses.clear(p, row.course); return xp; }
        if (failedPass && row.fail == Native950AgilityFailure.PASS_REDUCED) {
            // The fall's point on the slide is not modelled; the three published amounts are drawn evenly. APPROX (wiki silent on odds)
            xp = DEATHSLIDE_FALL_XP[Math.min(2, (int) (rolls().getAsDouble() * 3) % 3)];
            p.sendMessage("You lose your grip and fall from the zip line.");
        }
        int previous = Native950AgilityCourses.stage(p, row.course);
        if (row.stage == c.lastStage) {
            boolean lap = previous == c.lastStage - 1;
            Native950AgilityCourses.clear(p, row.course);
            if (lap) {
                xp += Native950LeagueRelics.lap(p, Native950AgilitySkills11P2.lapBonus(p, c.lapBonus)); // SKILLS11P2 agility: collector's insignia
                p.addLapsRan();
                Native950AgilityProgress.recordLap(p, c.id);
                p.sendMessage("You have completed the " + c.name + " Agility course.");
                if (row.course == WEREWOLF) p.getTemporaryAttributtes().put(WEREWOLF_LAP, Boolean.TRUE);
            }
        } else if (row.stage == 0) {
            Native950AgilityCourses.stage(p, row.course, 0);
            if (row.course == WEREWOLF) throwStick(p);
        } else if (previous == row.stage - 1 || previous == row.stage) Native950AgilityCourses.stage(p, row.course, row.stage);
        else Native950AgilityCourses.clear(p, row.course);
        return xp;
    }

    // ---- Werewolf stick ---------------------------------------------------------------------------------------------

    /** Tiles of the room after the pipes (Werewolf Agility Course, Take stick: "the stick ... will be on the ground in this room"). */
    static final WorldTile[] STICK_TILES = { new WorldTile(3536, 9912, 0), new WorldTile(3540, 9912, 0), new WorldTile(3544, 9912, 0) };

    static boolean carriesStick(Player p) { return p.getInventory() != null && p.getInventory().containsItem(STICK, 1); }

    /** "When jumping to the first stepping stone ... the Agility Boss throws a stick." One stick per player at a time. */
    static void throwStick(Player p) {
        if (carriesStick(p)) return;
        Object prior = p.getTemporaryAttributtes().get(WEREWOLF_STICK);
        if (prior instanceof FloorItem && World.getRegion(((FloorItem) prior).getTile().getRegionId()).getGroundItemsSafe().contains(prior)) return;
        WorldTile tile = STICK_TILES[Math.min(STICK_TILES.length - 1, (int) (rolls().getAsDouble() * STICK_TILES.length))];
        FloorItem stick = World.addGroundItem(new Item(STICK, 1), new WorldTile(tile), p, true, STICK_SECONDS, 2, 0, false);
        p.getTemporaryAttributtes().put(WEREWOLF_STICK, stick);
        p.sendMessage("The Agility Boss throws a stick for you to fetch.");
    }

    /** The stick currently on the ground for this player, or null. */
    static FloorItem groundStick(Player p) {
        Object prior = p.getTemporaryAttributtes().get(WEREWOLF_STICK);
        if (!(prior instanceof FloorItem)) return null;
        FloorItem f = (FloorItem) prior;
        return World.getRegion(f.getTile().getRegionId()).getGroundItemsSafe().contains(f) ? f : null;
    }

    /** Agility Trainer "Give-Stick": 264 experience for a stick carried round a completed lap. */
    static boolean giveStick(Player p) {
        if (!carriesStick(p)) { p.sendMessage("You don't have a stick to give to the Agility Trainer."); return false; }
        if (!Boolean.TRUE.equals(p.getTemporaryAttributtes().remove(WEREWOLF_LAP))) {
            p.sendMessage("The Agility Trainer wants you to bring the stick round the whole course first.");
            return false;
        }
        p.getInventory().deleteItem(STICK, 1);
        Native950AchievementEvents.mark(p,878,0);
        Native950AgilityBoosts.award(p, STICK_XP);
        p.sendMessage("You give the stick to the Agility Trainer, who throws it back to the Agility Boss.");
        return true;
    }

    // ---- Agility Pyramid --------------------------------------------------------------------------------------------

    static double pyramid(Player p, Native950AgilityCourses.Obstacle row, double xp) {
        if (row.stage == -1) { p.getTemporaryAttributtes().put(PYRAMID_ASCENT, Boolean.TRUE); return xp; }
        if (row.id == 10851) { claimTop(p); return xp; }
        if (row.id == 10855 || row.id == 10856) {
            // Doorway: "lets players descend to the foot of the pyramid"; a new top appears for the next ascent.
            p.getTemporaryAttributtes().remove(PYRAMID_TOP_TAKEN);
            if (Boolean.TRUE.equals(p.getTemporaryAttributtes().remove(PYRAMID_ASCENT))) {
                p.addLapsRan();
                Native950AgilityProgress.recordLap(p, PYRAMID);
            }
            p.sendMessage("You journey back to the bottom of the pyramid.");
        }
        return xp;
    }

    /** Climbing rocks: one pyramid top per ascent (Agility Pyramid, "You find nothing at the top of the pyramid."). */
    static boolean claimTop(Player p) {
        if (Boolean.TRUE.equals(p.getTemporaryAttributtes().get(PYRAMID_TOP_TAKEN))) { p.sendMessage("You find nothing at the top of the pyramid."); return false; }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space to carry the pyramid top."); return false; }
        p.getInventory().addItem(PYRAMID_TOP, 1);
        p.getTemporaryAttributtes().put(PYRAMID_TOP_TAKEN, Boolean.TRUE);
        p.sendMessage("You find a golden pyramid top!");
        return true;
    }

    /**
     * Stone blocks (18 XP, fail: roll down one level, 60 life points) and pyramid blocks (0 XP, fail: pushed down, 80 life
     * points) are floor triggers: {plane, x1, y1, x2, y2, stone?1:0}. Positions follow the wiki's per-level obstacle order
     * next to the block scenery (10877/10878/10879, 10873, 10881, 10869); the level-2 block has no scenery object in this
     * map and is placed on its corridor between the gap and the ledge (APPROX tile).
     */
    static final int[][] BLOCKS = {
        {1, 3354, 2841, 3355, 2842, 1}, {1, 3368, 2851, 3369, 2852, 0}, {1, 3374, 2835, 3375, 2836, 1},
        {2, 3372, 2845, 3373, 2846, 1},
        {3, 3366, 2847, 3367, 2848, 0},
        {2, 3044, 4701, 3045, 4702, 1},
        {3, 3044, 4699, 3045, 4700, 1},
    };
    private static final String BLOCK_KEY = "S11AgilityPyramidBlock";

    static int blockAt(WorldTile t) {
        for (int i = 0; i < BLOCKS.length; i++) {
            int[] b = BLOCKS[i];
            if (t.getPlane() == b[0] && t.getX() >= b[1] && t.getX() <= b[3] && t.getY() >= b[2] && t.getY() <= b[4]) return i;
        }
        return -1;
    }

    /** Per-tick hook (Native950Interactions.afterMovement): pyramid floor triggers. */
    public static void tick(Player p) {
        Native950AgilityArena.tick(p);
        Native950AgilityToys.tick(p); // SKILLS11P2 agility: silverhawk boots running charge
        Native950LeagueRelics.bootTick(p);
        Native950AgilitySkullball.tick(p); // SKILLS15 agility: Werewolf Skullball goals, Show-Goal, 8-minute limit
        Native950AgilityHefin.tick(p); // SKILLS15 agility: Hefin velocity HUD, auto-traverse
        if (p == null || !p.isNative950() || p.isLocked() || p.isDead()) return;
        int block = blockAt(p);
        Object prior = p.getTemporaryAttributtes().get(BLOCK_KEY);
        int last = prior instanceof Integer ? (Integer) prior : -1;
        if (block == last) return;
        if (block < 0) { p.getTemporaryAttributtes().remove(BLOCK_KEY); return; }
        p.getTemporaryAttributtes().put(BLOCK_KEY, block);
        if (p.getSkills().getLevel(Skills.AGILITY) < 30) return;
        boolean stone = BLOCKS[block][5] == 1;
        double published = stone ? Native950AgilitySkills15.success(p, PYRAMID, Native950AgilitySkills15.STONE_BLOCK) : Double.NaN; // SKILLS15 agility: Stone block (Agility Pyramid) chart 168/320
        boolean failed = !Native950SkillcapePerks.agility(p) && rolls().getAsDouble() >= (!Double.isNaN(published) ? published : Native950AgilityFailure.rampSuccess(p.getSkills().getLevel(Skills.AGILITY), 30, PYRAMID_NO_FAIL)) && !Native950AgilitySkills15.saved(p); // SKILLS15 agility: toadflax incense
        if (failed) {
            hurt(p, stone ? 60 : 80);
            p.getTemporaryAttributtes().remove(BLOCK_KEY);
            p.resetWalkSteps();
            p.setNextWorldTile(pyramidBelow(pyramidLevel(p)));
            p.sendMessage(stone ? "The stone block rolls you down to the level below." : "The pyramid block pushes you off the level.");
            return;
        }
        if (stone) Native950AgilityBoosts.award(p, 18);
    }

    /** Simon Templeton (Agility Pyramid #Reward): 1,000 coins for each pyramid top. Returns the coins paid. */
    static int sellTops(Player p) {
        int tops = p.getInventory().getNumberOf(PYRAMID_TOP);
        if (tops <= 0) {
            p.sendMessage("Simon Templeton: Bring me the golden pyramid top from the top of the pyramid and I'll pay you well for it.");
            return 0;
        }
        int each = Native950AgilitySkills11P2.pyramidTopCoins(p); // SKILLS11P2 agility: 10,000 with the elite Desert achievements
        if ((long)p.getInventory().getNumberOf(COINS) + (long)tops * each > Integer.MAX_VALUE
                || !p.getControlerManager().canAddInventoryItem(COINS, tops * each)) {
            p.sendMessage("Make room for your coins before selling the pyramid tops.");
            return 0;
        }
        p.getInventory().deleteItem(PYRAMID_TOP, tops); // Frees at least one slot for the coins.
        if (!p.getInventory().addItem(COINS, tops * each)) {
            p.getInventory().addItem(PYRAMID_TOP, tops);
            return 0;
        }
        Native950AchievementEvents.mark(p,525,0);
        p.sendMessage("Simon Templeton gives you " + (tops * each) + " coins for " + (tops == 1 ? "the pyramid top." : tops + " pyramid tops."));
        return tops * each;
    }

    // ---- agile top / legs -------------------------------------------------------------------------------------------

    private static final String FAILED_LAP = "S11AgilityFailedLap";

    /** Records a failed obstacle for the perfect-lap count (called from Native950AgilityCourses.fails). */
    static void noteFailure(Player p, int course) {
        if (course == Native950AgilityCourses.GNOME_ADVANCED || course == Native950AgilityCourses.BARBARIAN_ADVANCED)
            p.getTemporaryAttributtes().put(FAILED_LAP + course, Boolean.TRUE);
    }
    static boolean failedThisLap(Player p, int course) { return Boolean.TRUE.equals(p.getTemporaryAttributtes().get(FAILED_LAP + course)); }
    static void clearFailure(Player p, int course) { p.getTemporaryAttributtes().remove(FAILED_LAP + course); }

    static int perfectSlot(int course) {
        return course == Native950AgilityCourses.GNOME_ADVANCED ? Native950AgilityProgress.PERFECT_GNOME_ADVANCED
                : course == Native950AgilityCourses.BARBARIAN_ADVANCED ? Native950AgilityProgress.PERFECT_BARBARIAN_ADVANCED : -1;
    }

    /** A completed advanced lap; perfect laps count towards the agile legs/top. */
    static void perfectLap(Player p, int course, boolean perfect) {
        int slot = perfectSlot(course);
        if (slot < 0 || !perfect) return;
        Native950AgilityProgress.set(p, slot, Native950AgilityProgress.laps(p, slot) + 1);
        if (Native950AgilityProgress.laps(p, slot) == PERFECT_LAPS)
            p.sendMessage(course == Native950AgilityCourses.GNOME_ADVANCED
                    ? "You've completed 250 perfect laps! Speak to a gnome trainer for your reward."
                    : "You've completed 250 perfect laps! Speak to Gunnjorn to collect your reward.");
    }

    static boolean owned(Player p, int item) {
        if (p.getInventory() != null && p.getInventory().containsItem(item, 1)) return true;
        if (wearing(p, item, item + 1)) return true;
        try { return p.getBank() != null && (p.getBank().getNumberOf(item) > 0 || p.getBank().getNumberOf(item + 1) > 0); }
        catch (RuntimeException unavailable) { return false; }
    }

    /** Gnome trainer / Gunnjorn "Can I talk about rewards?". Returns true when the item was handed over. */
    static boolean claimAgile(Player p, int course) {
        int slot = perfectSlot(course);
        int item = course == Native950AgilityCourses.GNOME_ADVANCED ? AGILE_LEGS : AGILE_TOP;
        int laps = Native950AgilityProgress.laps(p, slot);
        if (laps < PERFECT_LAPS) {
            // Agile top: "There's no reward for you just yet. Your lap count is only (Amount). It's 250 successful laps or no reward."
            p.sendMessage("There's no reward for you just yet. Your lap count is only " + laps + ". It's 250 successful laps or no reward.");
            return false;
        }
        if (owned(p, item)) { p.sendMessage("You already have your " + (item == AGILE_LEGS ? "agile legs" : "agile top") + "."); return false; }
        if (p.getInventory().getFreeSlots() < 1) { p.sendMessage("You need a free backpack space for your reward."); return false; }
        // "It is free to reclaim ... additional laps will not need to be completed to do so."
        p.getInventory().addItem(item, 1);
        p.sendMessage("You receive " + (item == AGILE_LEGS ? "a pair of agile legs." : "an agile top."));
        return true;
    }

    // ---- NPCs -------------------------------------------------------------------------------------------------------

    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5) return false;
        if (Native950AgilityArena.handlesNpc(npc, option)) return true;
        if (Native950AgilityDorgeshKaan.handlesNpc(npc, option)) return true; // SKILLS11P2 agility: Turgall
        if (Native950AgilityRest.isMusician(npc, option)) return true;        // SKILLS11P2 agility: musicians (Listen to)
        if (Native950AgilityToys.handlesNpc(npc, option)) return true;        // SKILLS11P2 agility: released toy mouse / clockwork suit
        if (Native950AgilitySkullball.handlesNpc(npc, option)) return true;   // SKILLS15 agility: Skullball Boss / Trainer / ball
        if (Native950AgilityHefin.handlesNpc(npc, option)) return true;       // SKILLS15 agility: Hefin reward / roof light creatures
        if (Native950AgilityCape.handlesNpc(npc, option)) return true;        // SKILLS11P2 agility: Agility cape seller (Cap'n Izzy Talk to)
        String op = npc.getNative950MenuOption(option);
        if (op == null) return false;
        switch (npc.getId()) {
            case AGILITY_TRAINER: return "Give-Stick".equalsIgnoreCase(op);
            case GNOME_TRAINER: case GUNNJORN: case SIMON_TEMPLETON: return "Talk to".equalsIgnoreCase(op);
            default: return false;
        }
    }

    public static void interactNpc(Player p, NPC npc, int option, Native950ProductionMenu menu) {
        if (p == null || npc == null) return;
        Native950FaceLock.lock(p, npc);
        if (Native950AgilityArena.handlesNpc(npc, option)) { Native950AgilityArena.interactNpc(p, npc, option, menu); return; }
        if (Native950AgilityDorgeshKaan.handlesNpc(npc, option)) { Native950AgilityDorgeshKaan.help(p); return; } // SKILLS11P2 agility
        if (Native950AgilityRest.isMusician(npc, option)) { String no = Native950AgilityRest.listen(p, npc); if (no != null) p.sendMessage(no); return; } // SKILLS11P2 agility
        if (Native950AgilityToys.handlesNpc(npc, option)) { Native950AgilityToys.pickUp(p, npc); return; } // SKILLS11P2 agility
        if (Native950AgilitySkullball.handlesNpc(npc, option)) { Native950AgilitySkullball.interact(p, npc, option); return; } // SKILLS15 agility
        if (Native950AgilityHefin.handlesNpc(npc, option)) { Native950AgilityHefin.interact(p, npc, option); return; } // SKILLS15 agility
        if (Native950AgilityCape.handlesNpc(npc, option)) { Native950AgilityCape.talk(p, menu); return; } // SKILLS11P2 agility
        switch (npc.getId()) {
            case AGILITY_TRAINER: giveStick(p); return;
            case SIMON_TEMPLETON: sellTops(p); return;
            case GNOME_TRAINER: case GUNNJORN: {
                final int course = npc.getId() == GUNNJORN ? Native950AgilityCourses.BARBARIAN_ADVANCED : Native950AgilityCourses.GNOME_ADVANCED;
                List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
                choices.add(new Native950ProductionMenu.Choice("Can I talk about rewards?", () -> claimAgile(p, course)));
                choices.add(new Native950ProductionMenu.Choice("Nothing, thanks.", () -> { }));
                if (menu != null) menu.openChoices(npc.getId() == GUNNJORN ? "Gunnjorn" : "Gnome trainer", choices);
                else claimAgile(p, course);
                return;
            }
            default:
        }
    }
}
