package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.QuestManager;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Real-cache, encrypted-click acceptance for the table-driven passages: every passage below is a
 * real 950 map placement, clicked through {@code Native950Interactions} from an embedded channel,
 * advanced with engine ticks and checked for the arrival tile and plane (or the open/close swap on
 * the map and its published frames). Also proves the guards: unclaimed object refused, wrong plane,
 * stale/removed object mid-walk, replaced object mid-walk, direct-call reach and lock refusals, and
 * that the generic same-tile rule and the Um cave links still work beside the table.
 */
public final class Native950ObjectDestinationsAcceptance {
    private static int checks, passages;
    private static final Set<String> kinds = new LinkedHashSet<String>();

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950ObjectDestinationsAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            require(World.getPlayers().isEmpty(), "Fresh isolated JVM required");
            Native950ObjectDestinations.verifyCacheBindings();
            Native950ObjectTransitions.verifyCacheBindings();
            check("destination table (" + Native950ObjectDestinations.table().size() + " rows) and its object pins verified against the cache");
            try (Native950ProductionUiAcceptance.Fixture f = new Native950ProductionUiAcceptance.Fixture()) {
                Native950ObjectsView view = new Native950ObjectsView(Thread.currentThread(), packet -> f.channel.write(packet));
                lumbridge(f); ectofuntus(f, view); varrock(f, view); towns(f); caves(f); edgeville(f, view); um(f); generic(f);
                discovered(f, view); museum(f); gates(f); skavidCaves(f); questGates(f); transformStates(f);
                roundTrips(f); crossings(f);
                guards(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler recorded a failure");
        System.out.println("PASS: " + checks + " checks, " + passages + " real-map passages driven by encrypted object clicks"
                + " (Lumbridge castle stairs/trapdoor/cellar, Ectofuntus Open+Climb-down+Close trapdoor and all basement stairs, Varrock manhole and sewers,"
                + " Varrock palace, Falador castle, Dwarven Mine, Draynor Manor, Al Kharid palace, Taverley Dungeon steps/Walk-up stairs, Karamja rocks/rope, TzHaar and Keldagrim Enter/Exit,"
                + " Edgeville trapdoor, Um cave links, generic same-tile bank stairs,"
                + " and this round's additions: the Ardougne manhole Open/Climb/Close on a second placement of id 881, the Draynor trapdoor whose opened variant has no Close,"
                + " an Al Kharid trapdoor found from the underground mirror band, two Walk-up/Walk-down plane pairs,"
                + " the Varrock Museum basement stairs, the Mining Guild and Monastery of Ascension gates both refused below and travelled at their level"
                + " (and the Ascension dungeon exited again, so the entrance does not strand anybody),"
                + " all six Skavid caves entered and left on the RS3 wiki's own destination table and refused without the Skavid map,"
                + " the Jiggig Dungeon and Black Knight Workshop refused on quests this port does not implement,"
                + " the power station ladder refused and then travelled once Perils of Ice Mountain is complete,"
                + " the Lumbridge Swamp dark hole reached through its transform child id and refused without a rope,"
                + " five passages that were ONE-WAY in the shipped table now driven in both directions (the Feldip tunnel mouth,"
                + " the Dark Tunnel, a vine and the Brimhaven adamant dragon dungeon), the two entrances retail gates on an NPC fee"
                + " or an achievement item clicked for real and refused with their shipped exits still driven (Brimhaven Dungeon, the Gemstone cavern),"
                + " and the God Wars Dungeon deep chasm crossed both ways as ONE placement with two side-selected rows,"
                + " refused at 69 Ranged and crossed back out at 1 Ranged);"
                + " frames seen after passages: " + kinds
                + "; guards: unclaimed refused, wrong plane, removed and replaced mid-walk, out of reach, locked.");
        System.out.println("LIMIT: arrival is proven at the movement and plane level; the only frame kind this fixture sees after a passage is"
                + " what it prints above, and client rendering of the swapped trapdoor and the underground scene remains a manual check."
                + " The rope gate is checked as HELD and never consumed, and varbit 4291 is never written, so the retail 'tie the rope once'"
                + " state is not reproduced. Enter/Exit without a validated other side stays refused. A quest gate is evaluated through"
                + " Native950QuestRegistry and never sets quest state: where the quest is not implemented the passage is simply shut, which"
                + " is what retail does to a player who has not started it, and no sub-stage can be expressed - the Skavid caves are gated on"
                + " the map item retail checks, not on Watchtower progress. Controller-owned passages are still refused outright; see the report.");
    }

    // ---- passages -------------------------------------------------------------------------------

    private static void lumbridge(Native950ProductionUiAcceptance.Fixture f) {
        move(f, 3206, 3208, 0); passage(f, 36773, 3204, 3207, 0, "Climb-up", 3206, 3208, 1, "Lumbridge castle NW staircase up");
        move(f, 3206, 3208, 1); passage(f, 36774, 3204, 3207, 1, "Climb-down", 3206, 3208, 0, "Lumbridge castle NW staircase down (two-way)");
        move(f, 3206, 3208, 0); passage(f, 36773, 3204, 3207, 0, "Climb top floor", 3206, 3208, 2, "Lumbridge castle Climb top floor");
        move(f, 3206, 3208, 2); passage(f, 36775, 3204, 3207, 2, "Climb bottom floor", 3206, 3208, 0, "Lumbridge castle Climb bottom floor");
        move(f, 3206, 3208, 1); passage(f, 36774, 3204, 3207, 1, "Climb-up", 3206, 3208, 2, "Lumbridge castle 1st floor up");
        move(f, 3206, 3229, 0); passage(f, 36776, 3204, 3229, 0, "Climb-up", 3206, 3229, 1, "Lumbridge castle SW staircase up");
        move(f, 3210, 3216, 0); passage(f, 36687, 3209, 3216, 0, "Climb-down", 3208, 9616, 0, "Lumbridge kitchen trapdoor to the cellar (clipped type-22, explicit approach)");
        move(f, 3208, 9616, 0); passage(f, 29355, 3209, 9616, 0, "Climb-up", 3210, 3216, 0, "Lumbridge cellar ladder back to the kitchen (ladder emote)");
        move(f, 3207, 3224, 2); passage(f, 36771, 3207, 3223, 2, "Climb-up", 3207, 3222, 3, "Lumbridge castle roof ladder up");
        move(f, 3207, 3222, 3); passage(f, 36772, 3207, 3223, 3, "Climb-down", 3207, 3224, 2, "Lumbridge castle roof ladder down (explicit approach)");
    }

    private static void ectofuntus(Native950ProductionUiAcceptance.Fixture f, Native950ObjectsView view) {
        move(f, 3654, 3519, 0);
        WorldObject opened = open(f, view, 5267, 3653, 3519, 0, 5268, "Ectofuntus trapdoor Open");
        passage(f, opened, "Climb-down", 3669, 9888, 3, "Ectofuntus opened trapdoor Climb-down to basement level 4");
        move(f, 3654, 3519, 0);
        close(f, view, opened, 5267, "Ectofuntus trapdoor Close restores the map original");
        move(f, 3669, 9888, 3); passage(f, 5264, 3668, 9888, 3, "Climb-up", 3654, 3519, 0, "Ectofuntus basement ladder up beside the trapdoor");
        move(f, 3692, 9888, 3); passage(f, 5263, 3689, 9887, 3, "Climb-down", 3688, 9888, 2, "Ectofuntus basement stairs 4 -> 3");
        move(f, 3688, 9888, 2); passage(f, 5262, 3689, 9887, 2, "Climb-up", 3692, 9888, 3, "Ectofuntus basement stairs 3 -> 4 (two-way)");
        move(f, 3671, 9888, 2); passage(f, 5263, 3672, 9887, 2, "Climb-down", 3675, 9888, 1, "Ectofuntus basement stairs 3 -> 2");
        move(f, 3675, 9888, 1); passage(f, 5262, 3672, 9887, 1, "Climb-up", 3671, 9888, 2, "Ectofuntus basement stairs 2 -> 3");
        move(f, 3683, 9888, 1); passage(f, 5263, 3684, 9887, 1, "Climb-down", 3683, 9888, 0, "Ectofuntus basement stairs 2 -> 1 (Pool of Slime level)");
        move(f, 3683, 9888, 0); passage(f, 5262, 3684, 9887, 0, "Climb-up", 3683, 9888, 1, "Ectofuntus basement stairs 1 -> 2");
        move(f, 3666, 3517, 0); passage(f, 37454, 3666, 3518, 0, "Climb-up", 3666, 3523, 1, "Ectofuntus staircase up to the bone grinder (ends on different tiles)");
        move(f, 3666, 3523, 1); passage(f, 5281, 3666, 3521, 1, "Climb-down", 3666, 3517, 0, "Ectofuntus staircase down");
    }

    private static void varrock(Native950ProductionUiAcceptance.Fixture f, Native950ObjectsView view) {
        // Approach from a distance: the router must walk the player in before the manhole opens.
        WorldObject manhole = object(881, 3237, 3458, 0);
        move(f, 3238, 3458, 0); f.moveAway(manhole);
        int away = Math.max(Math.abs(f.player.getX() - 3237), Math.abs(f.player.getY() - 3458));
        require(away >= 5 && f.player.getPlane() == 0, "Fixture did not start away from the manhole");
        WorldObject opened = open(f, view, 881, 3237, 3458, 0, 882, "Varrock manhole Open after walking in from " + away + " tiles");
        passage(f, opened, "Climb down", 3236, 9866, 0, "Varrock opened manhole Climb down into the sewers");
        move(f, 3238, 3458, 0);
        close(f, view, opened, 881, "Varrock manhole Close");
        move(f, 3236, 9866, 0); passage(f, 128335, 3237, 9866, 0, "Climb-up", 3238, 3458, 0, "Varrock sewer ladder up beside the manhole");
        move(f, 3212, 3472, 0); passage(f, 24367, 3212, 3473, 0, "Climb-up", 3213, 3476, 1, "Varrock palace staircase up (legacy row)");
        move(f, 3212, 3476, 1); passage(f, 24359, 3212, 3474, 1, "Climb-down", 3213, 3472, 0, "Varrock palace staircase down (legacy row)");
    }

    private static void towns(Native950ProductionUiAcceptance.Fixture f) {
        move(f, 2971, 3347, 0); passage(f, 11724, 2968, 3347, 0, "Climb-up", 2968, 3348, 1, "Falador castle staircase up (legacy row)");
        move(f, 2968, 3348, 1); passage(f, 11725, 2968, 3347, 1, "Climb-down", 2971, 3347, 0, "Falador castle staircase down (legacy row)");
        move(f, 3061, 3376, 0); passage(f, 30944, 3059, 3376, 0, "Climb-down", 3058, 9776, 0, "Falador stairs down into the Dwarven Mine");
        move(f, 3058, 9776, 0); passage(f, 30943, 3059, 9776, 0, "Climb-up", 3061, 3376, 0, "Dwarven Mine stairs up to Falador (legacy row)");
        move(f, 3018, 3450, 0); passage(f, 30942, 3019, 3450, 0, "Climb-down", 3020, 9850, 0, "Ice Mountain ladder down into the Dwarven Mine (legacy row)");
        move(f, 3020, 9850, 0); passage(f, 6226, 3019, 9850, 0, "Climb-up", 3018, 3450, 0, "Dwarven Mine ladder up to Ice Mountain (legacy row)");
        move(f, 3107, 3361, 0); passage(f, 47364, 3107, 3362, 0, "Climb-up", 3108, 3366, 1, "Draynor Manor staircase up (legacy row)");
        move(f, 3108, 3366, 1); passage(f, 47657, 3108, 3364, 1, "Climb-down", 3108, 3361, 0, "Draynor Manor staircase down (legacy row)");
        move(f, 3092, 3361, 0); passage(f, 133, 3092, 3362, 0, "Climb-down", 3117, 9753, 0, "Draynor Manor bedroom ladder down to the dungeon");
        move(f, 3117, 9753, 0); passage(f, 32015, 3117, 9754, 0, "Climb-up", 3092, 3361, 0, "Draynor Manor dungeon ladder up");
        move(f, 3298, 3156, 0); passage(f, 76538, 3299, 3155, 0, "Climb-up", 3300, 3159, 1, "Al Kharid palace staircase up (ends on different tiles)");
        move(f, 3300, 3159, 1); passage(f, 76537, 3300, 3160, 1, "Climb-down", 3298, 3156, 0, "Al Kharid palace staircase down");
        move(f, 2964, 3219, 0); passage(f, 71902, 2965, 3219, 0, "Climb up", 2968, 3219, 1, "Rimmington staircase up (legacy row)");
        // Taverley Dungeon is a two-way passage whose return carries an option spelling ("Walk-up") the
        // name-driven rule does not know: only the table row answers it, which is the point of the table.
        WorldObject taverleyReturn = object(74864, 2884, 9792, 0);
        require(taverleyReturn != null && Native950ObjectNavigation.kind(taverleyReturn, optionIndex(taverleyReturn, "Walk-up")) == Native950ObjectNavigation.Kind.NONE,
                "Taverley return stairs 74864 'Walk-up' unexpectedly claimed by the name rule");
        move(f, 2885, 3395, 0); passage(f, 66991, 2884, 3396, 0, "Climb-down", 2885, 9795, 0, "Taverley Dungeon steps down (legacy row)");
        move(f, 2885, 9795, 0); passage(f, 74864, 2884, 9792, 0, "Walk-up", 2885, 3395, 0, "Taverley Dungeon stairs 'Walk-up' back to the surface (two-way; table-only option spelling)");
    }

    private static void caves(Native950ProductionUiAcceptance.Fixture f) {
        move(f, 2856, 3170, 0); passage(f, 492, 2856, 3168, 0, "Climb-down", 2856, 9570, 0, "Karamja volcano rocks down (legacy row)");
        move(f, 2856, 9570, 0); passage(f, 1764, 2856, 9569, 0, "Climb", 2856, 3170, 0, "Karamja dungeon rope up (bare Climb answered by the table, no dialogue)");
        require(!f.player.getDialogueManager().hasDialogue(), "A table-driven Climb opened the generic up/down dialogue");
        move(f, 2845, 3170, 0); passage(f, 68134, 2845, 3171, 0, "Enter", 4667, 5059, 0, "TzHaar City Enter (cross-map link)");
        move(f, 4667, 5059, 0); passage(f, 68135, 4666, 5057, 0, "Exit", 2845, 3170, 0, "TzHaar City Exit back to the volcano");
        move(f, 2795, 3615, 0); passage(f, 34395, 2796, 3614, 0, "Enter", 2808, 10002, 0, "Keldagrim cave entrance Enter (legacy row)");
        move(f, 2808, 10002, 0); passage(f, 77053, 2809, 10001, 0, "Enter", 2795, 3616, 0, "Keldagrim tunnel back out (legacy row)");
    }

    private static void edgeville(Native950ProductionUiAcceptance.Fixture f, Native950ObjectsView view) {
        move(f, 3096, 3468, 0);
        WorldObject opened = open(f, view, 26933, 3097, 3468, 0, 26934, "Edgeville dungeon trapdoor Open");
        passage(f, opened, "Climb-down", 3096, 9868, 0, "Edgeville opened trapdoor Climb-down");
        move(f, 3096, 9868, 0); passage(f, 29355, 3097, 9868, 0, "Climb-up", 3096, 3468, 0, "Edgeville dungeon ladder up (same ladder id as the Lumbridge cellar, other placement)");
        move(f, 3096, 3468, 0);
        close(f, view, opened, 26933, "Edgeville trapdoor Close");
    }

    private static void um(Native950ProductionUiAcceptance.Fixture f) {
        move(f, 1133, 1707, 1); passage(f, 126997, 1135, 1707, 1, "Enter", 1160, 2026, 0, "City of Um cave entrance (Native950ObjectTransitions link)");
        move(f, 1160, 2026, 0); passage(f, 126998, 1155, 2024, 0, "Enter", 1133, 1707, 1, "City of Um cave exit");
    }

    /** The name-driven same-tile rule still owns ordinary building stairs the table does not list. */
    private static void generic(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject stairs = object(24349, 3255, 3421, 0);
        require(!Native950ObjectDestinations.accepts(stairs, 1), "Varrock east bank stairs unexpectedly claimed by the table");
        require(Native950ObjectNavigation.accepts(stairs, 1), "Varrock east bank stairs not claimed by the name rule");
        move(f, 3254, 3421, 0); passage(f, 24349, 3255, 3421, 0, "Climb-up", 3254, 3421, 1, "Varrock east bank stairs up (generic same-tile rule)");
        move(f, 3254, 3421, 1); passage(f, 24353, 3255, 3421, 1, "Climb-down", 3254, 3421, 0, "Varrock east bank stairs down (generic same-tile rule)");
    }

    /**
     * Passages this round added from map evidence alone (the underground mirror band and the
     * Walk-up/Walk-down plane pairs), driven in both directions so the pair really is a pair.
     */
    private static void discovered(Native950ProductionUiAcceptance.Fixture f, Native950ObjectsView view) {
        // Ardougne sewers: a second placement of the SAME manhole definition the Varrock rows use,
        // which is exactly why rows are keyed by placement and not by id.
        move(f, 2633, 3294, 0);
        WorldObject ardougne = open(f, view, 881, 2632, 3294, 0, 882, "Ardougne manhole Open (second placement of id 881)");
        passage(f, ardougne, "Climb down", 2631, 9694, 0, "Ardougne opened manhole Climb down into the sewers");
        move(f, 2631, 9694, 0); passage(f, 32015, 2632, 9694, 0, "Climb-up", 2633, 3294, 0, "Ardougne sewer ladder back up");
        move(f, 2633, 3294, 0);
        close(f, view, ardougne, 881, "Ardougne manhole Close restores the map original");

        // A closed trapdoor whose opened variant carries no Close option: it opens, it is climbable,
        // and the table deliberately carries no Close row for it.
        move(f, 3117, 3244, 0);
        WorldObject draynor = open(f, view, 6434, 3118, 3244, 0, 6435, "Draynor sewer trapdoor Open (opened variant has no Close)");
        require(!Native950ObjectDestinations.accepts(draynor, 2), "An opened variant without a Close option was claimed for Close");
        passage(f, draynor, "Climb-down", 3117, 9643, 0, "Draynor opened trapdoor Climb-down");
        move(f, 3117, 9643, 0); passage(f, 26518, 3118, 9643, 0, "Climb-up", 3117, 3244, 0, "Draynor sewer ladder back up");
        World.removeObject(draynor);

        // A plain surface trapdoor with its own Climb-down, and the ladder that answers it.
        move(f, 3009, 3150, 0); passage(f, 9472, 3008, 3150, 0, "Climb-down", 3009, 9550, 0, "Al Kharid trapdoor down (mirror pair)");
        move(f, 3009, 9550, 0); passage(f, 32015, 3008, 9550, 0, "Climb-up", 3009, 3150, 0, "the ladder back up (mirror pair)");

        // Enter/Exit with no plane change at either end: a Skavid cave mouth and its cave exit. The
        // pairing and the gate are the RS3 wiki's own destination table, not geometry; the gate is
        // driven for real in skavidCaves() below.
        f.player.getInventory().addItem(2376, 1);
        move(f, 2529, 3012, 0); passage(f, 2810, 2527, 3011, 0, "Enter", 2522, 9411, 0, "Skavid cave entrance 2810 Enter with the Skavid map held");
        move(f, 2522, 9411, 0); passage(f, 2822, 2521, 9411, 0, "Leave", 2529, 3012, 0, "the cave exit 2822 Leave (leaving needs no map)");
        f.player.getInventory().deleteItem(2376, 28);

        // Walk-up / Walk-down: two ends on different tiles, so the same-tile rule cannot learn them.
        WorldObject walkUp = object(24672, 2898, 3370, 0);
        require(Native950ObjectNavigation.kind(walkUp, optionIndex(walkUp, "Walk up")) == Native950ObjectNavigation.Kind.NONE,
                "'Walk up' unexpectedly claimed by the name rule");
        move(f, 2897, 3369, 0); passage(f, 24672, 2898, 3370, 0, "Walk up", 2897, 3368, 1, "Taverley house staircase 'Walk up' (plane pair)");
        move(f, 2897, 3368, 1); passage(f, 24673, 2898, 3368, 1, "Walk down", 2898, 3373, 0, "the same staircase 'Walk down'");
        move(f, 2768, 4685, 2); passage(f, 1731, 2768, 4683, 2, "Walk-down", 2768, 4681, 1, "Walk-down across planes 2 -> 1");
        move(f, 2768, 4681, 1); passage(f, 1730, 2768, 4682, 1, "Walk-up", 2768, 4685, 2, "Walk-up across planes 1 -> 2");
    }

    /** The one pair this round established from a cited wiki coordinate rather than map geometry. */
    private static void museum(Native950ProductionUiAcceptance.Fixture f) {
        move(f, 3258, 3453, 0); passage(f, 24428, 3255, 3451, 0, "Walk-down", 1758, 4958, 0, "Varrock Museum stairs down to the Natural History basement (wiki map2 1759,4962)");
        move(f, 1758, 4958, 0); passage(f, 24427, 1758, 4959, 0, "Walk-up", 3258, 3453, 0, "Varrock Museum basement stairs back up");
    }

    /** Gated passages: the row is claimed, but the gate is evaluated before anybody moves. */
    private static void gates(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject ladder = object(2113, 3020, 3339, 0);
        require(ladder != null, "Mining Guild ladder 2113 missing from the 950 map");
        f.level(Skills.MINING, 59);
        move(f, 3021, 3339, 0);
        refused(f, ladder, optionIndex(ladder, "Climb-down"), "Mining Guild ladder refused at 59 Mining");
        require(Native950ObjectDestinations.use(f.player, ladder, optionIndex(ladder, "Climb-down")).contains("Mining"),
                "The Mining Guild refusal did not name the stat");
        f.level(Skills.MINING, 60);
        move(f, 3021, 3339, 0); passage(f, 2113, 3020, 3339, 0, "Climb-down", 3021, 9739, 0, "Mining Guild ladder down at 60 Mining");
        move(f, 3021, 9739, 0); passage(f, 6226, 3020, 9739, 0, "Climb-up", 3021, 3339, 0, "Mining Guild ladder back up (ungated, legacy row)");

        WorldObject ascension = object(84702, 2498, 2886, 0);
        require(ascension != null, "Ascension dungeon entrance missing from the 950 map");
        f.player.getSkills().setXp(Skills.SLAYER, Skills.getXPForLevel(Skills.SLAYER, 80));
        moveBeside(f, ascension);
        refused(f, ascension, optionIndex(ascension, "Enter"), "Monastery of Ascension refused at 80 Slayer");
        f.player.getSkills().setXp(Skills.SLAYER, Skills.getXPForLevel(Skills.SLAYER, 81));
        moveBeside(f, ascension);
        passage(f, 84702, 2498, 2886, 0, "Enter", 1095, 579, 1, "Monastery of Ascension Enter at 81 Slayer");
        // The way back out. Without it the entrance strands the player: 84724 is the only navigation
        // object in that region and 1095,579 - the tile the Enter above lands on - is its only free
        // tile with a zero-length route. The move() releases the lock the arriving useStairs took,
        // exactly as every other back-to-back pair in this program does.
        move(f, 1095, 579, 1);
        passage(f, 84724, 1095, 578, 1, "Exit", 2500, 2887, 0, "Monastery of Ascension Exit back beside the entrance (ungated, legacy row)");
    }

    /**
     * The six Skavid caves around Gu'Tanoth. Their pairing is the RS3 wiki's own entrance ->
     * destination table on <i>Cave entrance (Skavid caves)</i>, not the mirror geometry, and the gate
     * that page states - "a [[Skavid map]] is required to enter" - is a held item, so the native gate
     * evaluates exactly what retail checks. Leaving needs no map, so the Leave rows carry no gate.
     */
    private static void skavidCaves(Native950ProductionUiAcceptance.Fixture f) {
        int[][] caves = {
                // entrance id, x, y, arrival x, y | exit id, x, y, arrival x, y
                {2805, 2560, 3022, 2498, 9418, 2817, 2497, 9418, 2562, 3025},
                {2806, 2522, 3068, 2532, 9469, 2818, 2532, 9470, 2522, 3070},
                {2807, 2539, 3052, 2518, 9455, 2819, 2518, 9456, 2541, 3054},
                {2808, 2552, 3052, 2498, 9451, 2820, 2497, 9451, 2551, 3053},
                {2809, 2553, 3033, 2504, 9441, 2821, 2504, 9442, 2552, 3033},
        };
        f.player.getInventory().deleteItem(2376, 28);
        WorldObject first = object(caves[0][0], caves[0][1], caves[0][2], 0);
        require(first != null, "Skavid cave entrance 2805 missing from the 950 map");
        moveBeside(f, first);
        refusedAfterWalk(f, first, optionIndex(first, "Enter"), "Skavid cave entrance refused without the Skavid map");
        require(Native950ObjectDestinations.use(f.player, first, optionIndex(first, "Enter"))
                        .toLowerCase(Locale.ROOT).contains("skavid map"),
                "The Skavid cave refusal did not name the map");
        f.player.getInventory().addItem(2376, 1);
        for (int[] cave : caves) {
            WorldObject entrance = object(cave[0], cave[1], cave[2], 0);
            require(entrance != null, "Skavid cave entrance " + cave[0] + " missing from the 950 map");
            moveBeside(f, entrance);
            passage(f, entrance, "Enter", cave[3], cave[4], 0,
                    "Skavid cave entrance " + cave[0] + " Enter with the map held (wiki destination table)");
            move(f, cave[3], cave[4], 0);
            passage(f, cave[5], cave[6], cave[7], 0, "Leave", cave[8], cave[9], 0,
                    "Skavid cave exit " + cave[5] + " Leave back beside entrance " + cave[0]);
        }
        require(f.player.getInventory().containsItem(2376, 1), "The Skavid map was consumed by a passage");
        f.player.getInventory().deleteItem(2376, 28);
    }

    /**
     * Quest gates. The table evaluates them through {@link Native950QuestRegistry}, which already
     * answers for every catalogue key: this port's own state where the quest is implemented, the 910
     * {@code QuestManager} where only a legacy quest exists, and not-started otherwise. Wiring a
     * quest-locked passage this way never implements a quest - it only stops the table handing out
     * an area retail locks, and the passage opens by itself when the quest owner arrives.
     */
    private static void questGates(Native950ProductionUiAcceptance.Fixture f) {
        // A quest this port does not implement: the registry reports 0, so the way in stays shut.
        WorldObject jiggig = object(6841, 2485, 3042, 0);
        require(jiggig != null, "Jiggig Dungeon stairs 6841 missing from the 950 map");
        require(Native950QuestRegistry.status(f.player, 25) == 0, "Zogre Flesh Eaters unexpectedly reports progress");
        moveBeside(f, jiggig);
        refusedAfterWalk(f, jiggig, optionIndex(jiggig, "Climb-down"), "Jiggig Dungeon stairs refused without Zogre Flesh Eaters");
        require(Native950ObjectDestinations.use(f.player, jiggig, optionIndex(jiggig, "Climb-down")).contains("Zogre Flesh Eaters"),
                "The Jiggig refusal did not name the quest");
        // ... while the way OUT of the same dungeon is deliberately ungated: retail gates entry.
        WorldObject jiggigOut = object(6842, 2478, 9437, 2);
        require(jiggigOut != null, "Jiggig Dungeon stairs 6842 missing from the 950 map");
        Native950ObjectDestinations.Row out = Native950ObjectDestinations.row(jiggigOut, optionIndex(jiggigOut, "Climb-up"));
        require(out != null && !out.requirement.any(), "The way out of the Jiggig Dungeon carries a gate");
        check("Jiggig Dungeon: the way in is quest-gated and the way out is not");

        WorldObject hatchway = object(53693, 3013, 3517, 0);
        require(hatchway != null, "Black Knight Workshop hatchway 53693 missing from the 950 map");
        moveBeside(f, hatchway);
        refusedAfterWalk(f, hatchway, optionIndex(hatchway, "Enter"), "Black Knight Workshop hatchway refused without A Void Dance");

        // A quest the 910 QuestManager DOES track, so both branches of a quest gate are driven for
        // real: Perils of Ice Mountain (catalogue key 136) rewards "permission to use the power
        // station ladder", which is exactly what the legacy handler gated at ObjectHandler.java:4269.
        WorldObject power = object(31002, 2996, 9846, 0);
        require(power != null, "Power station ladder 31002 missing from the 950 map");
        require(Native950QuestRegistry.status(f.player, 136) == 0, "Perils of Ice Mountain already reports progress");
        moveBeside(f, power);
        refusedAfterWalk(f, power, optionIndex(power, "Climb-up"), "Power station ladder refused before Perils of Ice Mountain");
        f.player.getQuestManager().completeQuest2(QuestManager.Quests.PERIL_OF_ICE_MONTAINS);
        require(Native950QuestRegistry.status(f.player, 136) == 2, "The registry did not see the completed legacy quest");
        moveBeside(f, power);
        passage(f, 31002, 2996, 9846, 0, "Climb-up", 2998, 3452, 0,
                "power station ladder travelled once Perils of Ice Mountain is complete (legacy-backed quest gate)");
    }

    /**
     * A varbit-state entrance: the map holds an option-less base (91021) and the client sends the id
     * of the child it transforms into, so the click has to be resolved through the transform array
     * before the table can answer it.
     */
    private static void transformStates(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject base = object(91021, 3163, 3166, 0);
        require(base != null, "Lumbridge Swamp dark-hole base 91021 missing from the 950 map");
        require(base.getDefinitions().options == null || base.getDefinitions().options[0] == null,
                "The dark-hole base unexpectedly carries an option of its own");
        // The router resolves the clicked child id back to this base, so the base itself is what the
        // owner chain sees: the claim has to come from the child's row, not from the base's own id.
        require(Native950ObjectDestinations.table().find(base, "Climb down") == null, "An id-keyed row answered the option-less base");
        require(Native950ObjectNavigation.accepts(base, 1), "The transform base is not claimed through its child row");
        Native950ObjectDestinations.Row resolved = Native950ObjectDestinations.row(base, 1);
        require(resolved != null && resolved.id == 5947, "The base resolved to the wrong transform row");
        require(!Native950ObjectNavigation.accepts(base, 3), "An option no transform child carries was claimed");
        WorldObject state = new WorldObject(5947, base.getType(), base.getRotation(), 3163, 3166, 0);
        require(Native950ObjectDestinations.matches(base, 5947, f.player), "The router cannot resolve the transform child 5947");
        require(!Native950ObjectDestinations.matches(base, 5948, f.player), "The router resolved an id the table does not name");

        f.player.getInventory().deleteItem(954, 28);
        move(f, 3164, 3169, 0);
        refused(f, state, 1, "Lumbridge Swamp dark hole refused without a rope");
        f.player.getInventory().addItem(954, 1);
        move(f, 3164, 3169, 0);
        passage(f, state, "Climb down", 3169, 9573, 0, "Lumbridge Swamp dark hole with a rope held (varbit-state entrance)");
        require(f.player.getInventory().containsItem(954, 1), "The rope was consumed by the passage");
        move(f, 3168, 9572, 0); passage(f, 78630, 3169, 9572, 0, "Climb", 3164, 3169, 0, "Lumbridge Swamp climbing rope back to the surface");
        f.player.getInventory().deleteItem(954, 28);
    }

    /**
     * The passages that were ONE-WAY in the shipped table: a player who used them could not come
     * back without a teleport. Every one of them was invisible to the earlier rounds because the
     * first map scan's option list held no {@code Pass through} and the legacy harvest therefore
     * reported "no 950 map placement carrying a navigation option"; the widened
     * {@code NavigationTraversalScan} finds them. Each return below is driven in BOTH directions in
     * the same run, which is the only way to prove a round trip rather than a pair of rows.
     *
     * <p>The Shilo Village gem-mine hole into the Gemstone cavern stays refused: retail gates it
     * on Karamja gloves 3/4 plus Kelhar's permission, and neither term is a requirement the table
     * can evaluate. Brimhaven Dungeon's entrance is handled beside the table, because Saniboch's
     * 875-coin fee is waived by Karamja gloves 3 or 4.</p>
     */
    private static void roundTrips(Native950ProductionUiAcceptance.Fixture f) {
        // The cave south of Gu'Tanoth: the shipped legacy row goes in, the "Pass through" tunnel wall
        // comes back out. Both tiles of the two-tile mouth answer.
        moveBeside(f, object(3379, 2629, 2998, 0));
        passage(f, 3379, 2629, 2998, 0, "Enter", 2646, 9378, 0, "Feldip cave entrance in (shipped legacy row)");
        move(f, 2646, 9378, 0);
        passage(f, 32069, 2646, 9377, 0, "Pass through", 2631, 2997, 0, "the tunnel back out (new: 'Pass through' was not in the old scan's option list)");
        move(f, 2647, 9378, 0);
        passage(f, 32068, 2647, 9377, 0, "Pass through", 2631, 2997, 0, "the second tile of the same two-tile tunnel mouth");

        // Brimhaven Dungeon. RS3 wiki "Dungeon entrance (Brimhaven Dungeon)" ({@code objectid=5083 x=2743 y=3153}):
        // Saniboch charges 875 coins, and Karamja gloves 3 or 4 waive the fee. The way out stays the shipped exit.
        WorldObject brimhaven = object(5083, 2743, 3153, 0);
        require(brimhaven != null, "Brimhaven dungeon entrance 5083 missing from the 950 map");
        int brimhavenEnter = optionIndex(brimhaven, "Enter");
        require(Native950BrimhavenDungeon.accepts(brimhaven, brimhavenEnter), "Brimhaven dungeon entrance is not claimed");
        moveBeside(f, brimhaven); f.moveAway(brimhaven); f.output.clear();
        f.object(brimhaven, brimhavenEnter); walk(f);
        require(f.player.getPlane() == 0 && Math.max(Math.abs(f.player.getX() - 2743), Math.abs(f.player.getY() - 3153)) <= 8,
                "the unpaid Brimhaven entrance moved the player to " + f.player.getX() + "," + f.player.getY() + "," + f.player.getPlane());
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1, "the unpaid Brimhaven entrance sent no message");
        int coins = f.player.getInventory().getAmountOf(995);
        f.give(995, 875);
        f.output.clear();
        f.object(brimhaven, brimhavenEnter); walk(f);
        WorldTasksManager.processTasks(); f.run(1); WorldTasksManager.processTasks();
        require(arrived(f, 2710, 9563, 0), "paying 875 coins did not enter Brimhaven Dungeon: "
                + f.player.getX() + "," + f.player.getY() + "," + f.player.getPlane());
        require(f.player.getInventory().getAmountOf(995) == coins, "the 875 coin fee was not taken");
        check("Brimhaven dungeon entrance 5083 takes 875 coins and lands beside the exit");
        move(f, 2710, 9563, 0);
        passage(f, 77421, 2711, 9563, 0, "Leave", 2745, 3152, 0, "the way back out of the dungeon (shipped legacy row)");

        // Dark Tunnel, Hole, Vine and the Brimhaven adamant dragon dungeon: same shape, in and out.
        move(f, 3352, 3148, 0);
        passage(f, 100255, 3353, 3148, 0, "Enter", 5160, 7590, 0, "Dark Tunnel in (new)");
        move(f, 5160, 7590, 0);
        passage(f, 100254, 5160, 7591, 0, "Exit", 3352, 3148, 0, "Dark Tunnel out (shipped legacy row)");

        // The Shilo Village gem-mine hole into the Gemstone cavern is REFUSED for the same reason.
        // RS3 wiki "Gemstone cavern": to access it "the player must speak to Kelhar", who allows it
        // only with a gemstone dragons Slayer assignment or a gem payment, and players "must also have
        // their Karamja gloves 3 (or higher), either equipped or in the backpack, to descend into the
        // dungeon". The legacy handler gates the same hole on the assignment. Neither term is
        // expressible in the requirement column, so only the shipped way up is claimed.
        WorldObject gemstoneHole = object(106646, 2838, 9398, 0);
        require(gemstoneHole != null, "gem-mine hole 106646 missing from the 950 map");
        int gemstoneDown = optionIndex(gemstoneHole, "Climb down");
        require(!Native950ObjectDestinations.accepts(gemstoneHole, gemstoneDown),
                "the glove-gated Gemstone cavern hole carries a destination row");
        move(f, 2838, 9397, 0);
        refusedAfterWalk(f, gemstoneHole, gemstoneDown,
                "Gemstone cavern hole 106646 clicked and refused (retail: Karamja gloves 3/4 and Kelhar's permission)");
        move(f, 2970, 8976, 0);
        passage(f, 106645, 2971, 8976, 0, "Climb up", 2838, 9397, 0, "the way up out of the Gemstone cavern (shipped legacy row)");

        move(f, 4651, 5387, 0);
        passage(f, 64362, 4652, 5387, 0, "Climb-up", 4653, 5389, 1, "vine up (shipped legacy row)");
        move(f, 4653, 5389, 1);
        passage(f, 64359, 4652, 5388, 1, "Climb-down", 4651, 5387, 0, "vine down (new)");

        move(f, 2681, 9477, 0);
        passage(f, 97054, 2682, 9478, 0, "Enter", 4511, 6044, 0, "Brimhaven adamant dragon dungeon in (new, explicit approach)");
        move(f, 4511, 6044, 0);
        passage(f, 97055, 4511, 6045, 0, "Ascend", 2688, 9482, 0, "and out again (shipped legacy row)");
    }

    /**
     * A two-ended crossing: ONE placement and ONE option answering two different rows, the side
     * chosen by the bank the player stands on. The God Wars Dungeon deep chasm (RS3 wiki
     * <i>Deep chasm</i>, {@code objectid=75463 x=2872 y=5276}) is the only such object in the 950
     * map this table owns - {@code 82605} and {@code 9294}, the other two-ended shortcuts the
     * roadmap names, are already answered by {@code Native950Agility}, which the router consults
     * first, and {@code 47237} has no placement at all.
     *
     * <p>Both directions are driven for real, and the gate is proven to sit on the way IN only:
     * the way out is crossed with no Ranged level whatsoever.</p>
     */
    private static void crossings(Native950ProductionUiAcceptance.Fixture f) {
        WorldObject chasm = object(75463, 2872, 5276, 0);
        require(chasm != null, "God Wars Dungeon deep chasm 75463 missing from the 950 map");
        int cross = optionIndex(chasm, "Cross");
        World.getRegion(chasm.getRegionId(), true);
        require(!World.isFloorFree(0, 2872, 5276, 1), "the chasm tile is walkable, so this is not a crossing at all");

        move(f, 2872, 5280, 0);
        Native950ObjectDestinations.Row north = Native950ObjectDestinations.row(chasm, cross, f.player);
        move(f, 2872, 5272, 0);
        Native950ObjectDestinations.Row south = Native950ObjectDestinations.row(chasm, cross, f.player);
        require(north != null && south != null && north != south, "the crossing did not answer two different rows");
        require(north.destX == 2872 && north.destY == 5272 && north.destPlane == 0, "the north bank does not arrive on the south bank");
        require(south.destX == 2872 && south.destY == 5280 && south.destPlane == 0, "the south bank does not arrive on the north bank");
        require(north.requirement.any() && !south.requirement.any(), "the gate is not on the way in only");
        require(Native950ObjectDestinations.approach(f.player, chasm, cross).matches(new WorldTile(2872, 5272, 0)),
                "the router would walk a south-bank player round to the far bank");
        check("deep chasm: one placement, one option, two rows - the player's own bank picks the side");

        // Below the gate, from the main dungeon bank: claimed, refused, nobody moves.
        f.player.getSkills().setXp(Skills.RANGE, Skills.getXPForLevel(Skills.RANGE, 69));
        move(f, 2872, 5280, 0);
        refused(f, chasm, cross, "deep chasm refused at 69 Ranged (the wiki's level cannot be boosted, and the gate reads the base level)");
        require(Native950ObjectDestinations.use(f.player, chasm, cross).contains("Ranged"), "the deep chasm refusal did not name the stat");
        f.player.getSkills().setXp(Skills.RANGE, Skills.getXPForLevel(Skills.RANGE, 70));
        move(f, 2872, 5280, 0);
        passage(f, chasm, "Cross", 2872, 5272, 0, "deep chasm crossed into Armadyl's Eyrie at 70 Ranged");

        // ... and back out of the Eyrie with no Ranged level at all: leaving is never gated.
        f.player.getSkills().setXp(Skills.RANGE, Skills.getXPForLevel(Skills.RANGE, 1));
        move(f, 2872, 5272, 0);
        passage(f, chasm, "Cross", 2872, 5280, 0, "the same object crossed back out of the Eyrie with 1 Ranged (the way out is ungated)");
    }

    /**
     * Like {@link #refused}, but the player starts a few tiles off: the router is allowed to walk
     * them up to the object first, so the proof is that the PASSAGE did not travel - the player is
     * still standing beside the object on its own plane, not at the far end - and a refusal was sent.
     */
    private static void refusedAfterWalk(Native950ProductionUiAcceptance.Fixture f, WorldObject object, int option, String label) {
        require(Native950ObjectNavigation.accepts(object, option), label + ": the row was not even claimed");
        f.output.clear();
        f.object(object, option); walk(f);
        WorldTasksManager.processTasks(); f.run(1); WorldTasksManager.processTasks();
        require(f.player.getNextWorldTile() == null, label + ": a movement is still pending");
        require(f.player.getPlane() == object.getPlane()
                        && Math.max(Math.abs(f.player.getX() - object.getX()), Math.abs(f.player.getY() - object.getY())) <= 8,
                label + ": the player travelled to " + f.player.getX() + "," + f.player.getY() + "," + f.player.getPlane());
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1, label + ": no refusal message was sent");
        check(label);
    }

    /** Clicks the object for real and requires that nothing moved and a refusal message was sent. */
    private static void refused(Native950ProductionUiAcceptance.Fixture f, WorldObject object, int option, String label) {
        require(Native950ObjectNavigation.accepts(object, option), label + ": the row was not even claimed");
        WorldTile before = new WorldTile(f.player);
        f.output.clear();
        f.object(object, option); walk(f);
        require(f.player.getNextWorldTile() == null && f.player.matches(before), label + ": the player moved anyway");
        require(f.count(ServerPacket.MESSAGE_GAME) >= 1, label + ": no refusal message was sent");
        check(label);
    }

    // ---- guards ---------------------------------------------------------------------------------

    private static void guards(Native950ProductionUiAcceptance.Fixture f) {
        // 1. An Enter without a validated other side is still refused (Port Sarim trapdoor 53649).
        WorldObject unclaimed = object(53649, 3044, 3259, 0);
        require(!Native950ObjectNavigation.accepts(unclaimed, optionIndex(unclaimed, "Enter")), "Unlisted Enter trapdoor was claimed");
        moveBeside(f, unclaimed); f.moveAway(unclaimed); f.output.clear();
        f.object(unclaimed, optionIndex(unclaimed, "Enter")); walk(f);
        require(f.player.getNextWorldTile() == null && f.count(ServerPacket.MESSAGE_GAME) >= 1, "Unclaimed Enter was not refused with a message");
        check("unclaimed Enter (53649) refused by the router with a game message");

        // 2. Wrong plane: the plane-0 Lumbridge staircase clicked from plane 1 resolves to nothing.
        move(f, 3206, 3208, 1); f.output.clear();
        WorldObject ground = object(36773, 3204, 3207, 0);
        f.object(ground, 1); f.run(4);
        require(f.player.getNextWorldTile() == null && f.player.getPlane() == 1, "A plane-0 staircase moved a plane-1 player");
        check("wrong-plane click refused");

        // 3. Removed mid-walk: click from a distance, remove the staircase while walking, no movement.
        WorldObject stairs = object(36776, 3204, 3229, 0);
        move(f, 3206, 3229, 0); f.moveAway(stairs); f.output.clear();
        f.object(stairs, 1); f.run(1);
        require(f.player.hasWalkSteps() || !f.player.matches(new WorldTile(3206, 3229, 0)), "Fixture did not start walking");
        World.removeObjectTemporary(stairs, 60000);
        walk(f);
        require(f.player.getNextWorldTile() == null && f.player.getPlane() == 0, "A removed staircase still moved the player");
        World.spawnObject(stairs);
        require(object(36776, 3204, 3229, 0) != null && !World.isSpawnedObject(object(36776, 3204, 3229, 0)), "Removed staircase did not return as the map original");
        check("staircase removed mid-walk refused, map original restored");

        // 4. Replaced mid-walk: another player opens the Edgeville trapdoor first; our Open is dropped, no double swap.
        WorldObject trapdoor = object(26933, 3097, 3468, 0);
        move(f, 3096, 3468, 0); f.moveAway(trapdoor); f.output.clear();
        f.object(trapdoor, 1); f.run(1);
        WorldObject other = new WorldObject(26934, trapdoor.getType(), trapdoor.getRotation(), 3097, 3468, 0);
        World.spawnObjectTemporary(other, 60000);
        walk(f);
        WorldObject now = World.getObjectWithSlot(new WorldTile(3097, 3468, 0), Region.OBJECT_SLOTS[trapdoor.getType()]);
        require(now == other, "Replaced trapdoor was swapped again by the dropped approach");
        World.removeObject(other);
        require(object(26933, 3097, 3468, 0) != null && !World.isSpawnedObject(object(26933, 3097, 3468, 0)), "Edgeville trapdoor not restored");
        check("object replaced mid-walk: pending approach dropped, no second swap");

        // 5. Direct-call guards: reach, lock, plane.
        move(f, 3206, 3229, 0);
        WorldObject sw = object(36776, 3204, 3229, 0);
        require(Native950ObjectDestinations.use(f.player, sw, 1) == null, "Adjacent direct use refused");
        f.player.unlock(); f.player.setNextWorldTile(null);
        move(f, 3206, 3208, 0); // the NW staircase side, 21 tiles from the SW staircase
        require(Native950ObjectDestinations.use(f.player, sw, 1) != null && f.player.getNextWorldTile() == null, "Out-of-reach direct use accepted");
        move(f, 3206, 3229, 0); f.player.lock(5);
        require(Native950ObjectDestinations.use(f.player, sw, 1) != null && f.player.getNextWorldTile() == null, "Locked player moved");
        f.player.unlock();
        require(Native950ObjectDestinations.use(f.player, object(36777, 3204, 3229, 1), 3) != null, "Wrong-plane direct use accepted");
        require(Native950ObjectDestinations.use(f.player, new WorldObject(36776, 10, 1, 3204, 3229, 0), 4) != null, "Absent option accepted");
        check("direct-call guards: out of reach, locked, wrong plane, absent option all refused");
    }

    // ---- helpers --------------------------------------------------------------------------------

    private static void passage(Native950ProductionUiAcceptance.Fixture f, int id, int x, int y, int plane, String option, int dx, int dy, int dp, String label) {
        passage(f, object(id, x, y, plane), option, dx, dy, dp, label);
    }

    private static void passage(Native950ProductionUiAcceptance.Fixture f, WorldObject object, String option, int dx, int dy, int dp, String label) {
        require(object != null, label + ": object missing from the 950 map");
        int index = optionIndex(object, option);
        require(Native950ObjectNavigation.accepts(object, index), label + ": not claimed");
        WorldTile origin = new WorldTile(f.player);
        f.output.clear();
        f.object(object, index); walk(f);
        WorldTasksManager.processTasks(); f.run(1); WorldTasksManager.processTasks();
        require(arrived(f, dx, dy, dp), label + ": expected " + dx + "," + dy + "," + dp + " but player is at " + f.player.getX() + "," + f.player.getY() + "," + f.player.getPlane()
                + " pending " + f.player.getNextWorldTile() + " (from " + origin.getX() + "," + origin.getY() + "," + origin.getPlane() + ")");
        require(f.output.size() > 0, label + ": no frames after the passage");
        for (ServerPacket kind : f.output) kinds.add(kind.name());
        passages++; check(label + " -> " + dx + "," + dy + "," + dp);
    }

    private static WorldObject open(Native950ProductionUiAcceptance.Fixture f, Native950ObjectsView view, int closedId, int x, int y, int plane, int openedId, String label) {
        WorldObject closed = object(closedId, x, y, plane);
        require(closed != null && !World.isSpawnedObject(closed), label + ": closed object missing or already swapped");
        int index = optionIndex(closed, "Open");
        require(Native950ObjectNavigation.accepts(closed, index), label + ": Open not claimed");
        view.refresh(f.player); f.drain(); f.output.clear();
        f.object(closed, index); walk(f);
        WorldObject now = World.getObjectWithSlot(new WorldTile(x, y, plane), Region.OBJECT_SLOTS[closed.getType()]);
        require(now != null && now.getId() == openedId && World.isSpawnedObject(now), label + ": map slot holds " + (now == null ? "nothing" : now.getId()));
        require(f.player.getNextWorldTile() == null, label + ": opening moved the player");
        view.refresh(f.player); f.drain();
        require(f.count(ServerPacket.LOC_ADD_CHANGE) >= 1, label + ": opened variant not published (LOC_ADD_CHANGE)");
        passages++; check(label + ": " + closedId + " -> " + openedId + " on the map, LOC_ADD_CHANGE published");
        return now;
    }

    private static void close(Native950ProductionUiAcceptance.Fixture f, Native950ObjectsView view, WorldObject opened, int closedId, String label) {
        require(World.isSpawnedObject(opened), label + ": opened variant already gone");
        int index = optionIndex(opened, "Close");
        require(Native950ObjectNavigation.accepts(opened, index), label + ": Close not claimed");
        view.refresh(f.player); f.drain(); f.output.clear();
        f.object(opened, index); f.run(4);
        WorldObject now = World.getObjectWithSlot(new WorldTile(opened.getX(), opened.getY(), opened.getPlane()), Region.OBJECT_SLOTS[opened.getType()]);
        require(now != null && now.getId() == closedId && !World.isSpawnedObject(now), label + ": map original not restored");
        view.refresh(f.player); f.drain();
        require(f.count(ServerPacket.LOC_ADD_CHANGE) + f.count(ServerPacket.LOC_DEL) >= 1, label + ": restore not published");
        passages++; check(label);
    }

    /** Advances ticks until the router's walk has ended (paths around town buildings are long), plus a settle tick. */
    private static void walk(Native950ProductionUiAcceptance.Fixture f) {
        int ticks = 0;
        do { f.run(1); ticks++; } while ((f.player.hasWalkSteps() || f.player.getNextWalkDirection() != -1) && ticks < 80);
        require(ticks < 80, "Walk did not end within 80 ticks");
        f.run(2);
    }

    private static boolean arrived(Native950ProductionUiAcceptance.Fixture f, int x, int y, int plane) {
        WorldTile target = new WorldTile(x, y, plane), pending = f.player.getNextWorldTile();
        return f.player.matches(target) || (pending != null && pending.matches(target));
    }

    static WorldObject object(int id, int x, int y, int plane) {
        WorldTile tile = new WorldTile(x, y, plane);
        Region region = World.getRegion(tile.getRegionId(), true);
        for (int slot = 0; slot < 4; slot++) {
            WorldObject o = region.getObjectWithSlot(plane, x & 63, y & 63, slot);
            if (o != null && o.getId() == id) return o;
        }
        return null;
    }

    private static int optionIndex(WorldObject object, String option) {
        String[] options = ObjectDefinitions.getObjectDefinitions(object.getId()).options;
        for (int i = 0; options != null && i < options.length; i++) if (option.equalsIgnoreCase(options[i])) return i + 1;
        throw new IllegalStateException("Option " + option + " absent from " + object.getId());
    }

    private static void move(Native950ProductionUiAcceptance.Fixture f, int x, int y, int plane) {
        WorldTile tile = new WorldTile(x, y, plane);
        World.getRegion(tile.getRegionId(), true);
        require(World.isFloorFree(plane, x, y, 1), "Fixture stand tile " + x + "," + y + "," + plane + " is not free");
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null); f.player.setLocation(tile);
        World.updateEntityRegion(f.player); f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion(); f.player.resetMasks(); f.run(2);
    }

    /** Stands on the nearest free tile beside an object (loads its regions) without assuming which side is open. */
    private static void moveBeside(Native950ProductionUiAcceptance.Fixture f, WorldObject object) {
        World.getRegion(object.getRegionId(), true);
        for (int radius = 1; radius <= 4; radius++) for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) {
            int x = object.getX() + dx, y = object.getY() + dy;
            if (World.isFloorFree(object.getPlane(), x, y, 1)) { move(f, x, y, object.getPlane()); return; }
        }
        throw new IllegalStateException("No free tile beside " + object.getId());
    }

    private static void check(String what) { checks++; System.out.println("PASS: " + what); }

    private static void require(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }

}
