package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceptance helper: solves one revealed challenge room of a generated floor through real encrypted client input (object,
 * NPC, item and item-on-object packets) and real ticks, the way a player would. Fixtures only set skill levels.
 */
final class Native950DgPuzzleSolvers {
    private Native950DgPuzzleSolvers() { }
    static void safe(Player p, int n) { Native950DgBossAcceptance.safe(p, n); }
    /** The calling acceptance's check (its own numbering). */
    static java.util.function.BiConsumer<Boolean, String> checker = Native950DgFloorAcceptance::check;
    static void check(boolean v, String label) { checker.accept(v, label); }

    static boolean solve(Native950World w, Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs) {
        Player p = a.player;
        for (int s = 0; s < 25; s++) if (s != Skills.DUNGEONEERING) Native950KingBlackDragonAcceptance.level(p, s, 99);
        Native950DgPuzzle z = rs.puzzle;
        if (z instanceof Native950DgPuzzleLevers) return levers(a, f, rs, (Native950DgPuzzleLevers) z);
        if (z instanceof Native950DgPuzzleFlipTiles) return flipTiles(a, f, rs, (Native950DgPuzzleFlipTiles) z);
        if (z instanceof Native950DgPuzzlePoltergeist) return poltergeist(a, f, rs, (Native950DgPuzzlePoltergeist) z);
        if (z instanceof Native950DgPuzzleUnhappyGhost) return unhappyGhost(a, f, rs, (Native950DgPuzzleUnhappyGhost) z);
        if (z instanceof Native950DgPuzzleFremennikCamp) return fremennikCamp(a, f, rs, (Native950DgPuzzleFremennikCamp) z);
        if (z instanceof Native950DgPuzzleCrystal) return crystal(a, f, rs, (Native950DgPuzzleCrystal) z);
        if (z instanceof Native950DgPuzzleFlowerRoots) return flowerRoots(a, f, rs, (Native950DgPuzzleFlowerRoots) z);
        if (z instanceof Native950DgPuzzleReturnTheFlow) return returnTheFlow(a, f, rs, (Native950DgPuzzleReturnTheFlow) z);
        if (z instanceof Native950DgPuzzleSlidingTiles) return slidingTiles(a, f, rs, (Native950DgPuzzleSlidingTiles) z);
        if (z instanceof Native950DgPuzzleColouredRecess) return colouredRecess(a, f, rs, (Native950DgPuzzleColouredRecess) z);
        if (z instanceof Native950DgPuzzleSlidingStatues) return slidingStatues(a, f, rs, (Native950DgPuzzleSlidingStatues) z);
        if (z instanceof Native950DgPuzzleThreeStatues) return threeStatues(a, f, rs, (Native950DgPuzzleThreeStatues) z);
        if (z instanceof Native950DgPuzzleMonolith) return monolith(a, f, rs, (Native950DgPuzzleMonolith) z);
        if (z instanceof Native950DgPuzzleFishingFerret) return fishingFerret(a, f, rs, (Native950DgPuzzleFishingFerret) z);
        if (z instanceof Native950DgPuzzleFollowTheLeader) return followTheLeader(a, f, rs, (Native950DgPuzzleFollowTheLeader) z);
        if (z instanceof Native950DgPuzzleGhosts) return ghosts(w, a, f, rs, (Native950DgPuzzleGhosts) z);
        if (z instanceof Native950DgPuzzleToxinMaze) return toxinMaze(a, f, rs, (Native950DgPuzzleToxinMaze) z);
        return false;
    }

    static List<WorldObject> objects(Native950DgFloor f, Native950DgFloor.RoomState rs, int slotType, int id) {
        List<WorldObject> out = new ArrayList<WorldObject>();
        for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) {
            WorldObject o = World.getObjectWithType(f.tile(rs.room, x, y), slotType);
            if (o != null && o.getId() == id) out.add(o);
        }
        return out;
    }
    static void use(Native950BossSeamAcceptance.Client a, Native950DgFloor f, WorldObject o, int option) {
        WorldTile at = f.approach(a.player, o);
        if (at != null) { a.move(at); safe(a.player, 1); }
        a.object(o, option, o.getId()); safe(a.player, 2);
    }

    static boolean levers(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleLevers z) {
        List<WorldObject> switches = objects(f, rs, 10, Native950DgPuzzleLevers.SWITCH_UP[f.theme]);
        check(switches.size() == 5, "the lever room has five switches");
        for (WorldObject s : switches) use(a, f, s, 1);
        check(z.solved, "five pulls inside the window solve the levers (pulled " + z.pulled + ")");
        return z.solved;
    }

    static boolean flipTiles(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleFlipTiles z) {
        Player p = a.player;
        if (z.level > 99) {
            WorldObject t0 = z.tiles[0][0];
            a.move(new WorldTile(t0.getX(), t0.getY(), 0)); safe(p, 1); a.clearSaid(); a.object(t0, 1, t0.getId()); safe(p, 2);
            check(a.said("Runecrafting level of " + z.level) && z.tiles[0][0].getId() == t0.getId(), "a bonus-path tile demands its Runecrafting level");
            z.level = 99; // fixture: as if boosted
        }
        double rc = p.getSkills().getXp(Skills.RUNECRAFTING);
        int target = z.tiles[0][0].getId();
        for (int y = 0; y < 4; y++) for (int x = 0; x < 5; x++) if (z.tiles[x][y].getId() != target) {
            WorldObject t = z.tiles[x][y + 1];
            a.move(new WorldTile(t.getX(), t.getY(), 0)); safe(p, 1); a.object(t, 1, t.getId()); safe(p, 2);
        }
        for (int x = 0; x < 5; x++) if (z.tiles[x][4].getId() != target) {
            WorldObject t = z.tiles[x][4];
            a.move(new WorldTile(t.getX(), t.getY(), 0)); safe(p, 1); a.object(t, 2, t.getId()); safe(p, 2);
        }
        check(z.solved, "imbuing and forcing tiles to one colour solves flip tiles");
        return z.solved;
    }

    /** Moves next to an object, onto a tile from which the object can be used right away (its accessible sides). */
    static void near(Native950BossSeamAcceptance.Client a, Native950DgFloor f, WorldObject o) {
        WorldTile at = f.approach(a.player, o);
        if (at == null) {
            WorldTile best = null;
            for (int dx = -3; dx <= 4; dx++) for (int dy = -3; dy <= 4; dy++) {
                WorldTile t = new WorldTile(o.getX() + dx, o.getY() + dy, 0);
                if (!World.isFloorFree(0, t.getX(), t.getY()) || f.roomAt(t) != f.roomAt(o)) continue;
                if (com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, t.getX(), t.getY(), 0, 1,
                        new com.rs.game.route.strategy.ObjectStrategy(o), false) != 0) continue;
                if (best == null || t.getDistance(o) < best.getDistance(o)) best = t;
            }
            at = best;
        }
        if (at != null) { a.move(at); safe(a.player, 1); }
    }
    /** Walks up to the object, then clicks whatever stands there now (objects of changing puzzles re-spawn under new ids). */
    static void click(Native950BossSeamAcceptance.Client a, Native950DgFloor f, WorldObject o, int option) {
        near(a, f, o);
        WorldObject now = World.getObjectWithType(o, o.getType());
        if (now == null) now = o;
        a.object(now, option, now.getId()); safe(a.player, 3);
    }
    static WorldObject first(Native950DgFloor f, Native950DgFloor.RoomState rs, int slotType, int id) { List<WorldObject> l = objects(f, rs, slotType, id); return l.isEmpty() ? null : l.get(0); }
    static void reply(Native950BossSeamAcceptance.Client a, int row) { Native950BAraxxorAcceptance.reply(a, 8 + 5 * row); safe(a.player, 2); }

    static boolean poltergeist(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzlePoltergeist z) {
        Player p = a.player;
        int t = f.theme;
        WorldObject sarcophagus = first(f, rs, 10, Native950DgPuzzlePoltergeist.SARCOPHAGUS[z.art]);
        check(sarcophagus != null && z.ghost != null && !z.ghost.hasFinished(), "the poltergeist walks around its sarcophagus");
        a.clearSaid(); click(a, f, sarcophagus, 1);
        String herb = Native950DgPuzzlePoltergeist.HERB_NAMES[z.herb];
        check(a.said("posthumously honoured with the discovery of " + herb), "Read names the herb: " + herb);
        a.clearSaid(); click(a, f, sarcophagus, 2);
        check(!z.solved && a.said("censers are unlit"), "the sarcophagus stays shut while the censers are unlit");
        WorldObject patch = first(f, rs, 10, Native950DgPuzzlePoltergeist.PATCH[t]);
        int wrong = (z.herb + 1) % 6;
        a.clearSaid();
        click(a, f, patch, 1); if (wrong >= 3) reply(a, 3); reply(a, wrong % 3);
        check(a.said("it stings you") && a.amount(Native950DgPuzzlePoltergeist.HERBS[wrong]) == 0, "picking the wrong herb hurts");
        for (int i = 0; i < 4; i++) { click(a, f, patch, 1); if (z.herb >= 3) reply(a, 3); reply(a, z.herb % 3); }
        check(a.amount(Native950DgPuzzlePoltergeist.HERBS[z.herb]) == 4 && z.herbsLeft == 0 && first(f, rs, 10, Native950DgPuzzlePoltergeist.EMPTY_PATCH) != null,
                "the patch gives its four herbs and empties");
        for (int i = 0; i < 4; i++) { a.itemOption(a.slot(Native950DgPuzzlePoltergeist.HERBS[z.herb]), 1); safe(p, 3); }
        check(a.amount(Native950DgPuzzlePoltergeist.CONSECRATED) == 4, "Consecrate turns them into consecrated herbs");
        List<WorldObject> censers = objects(f, rs, 10, Native950DgPuzzlePoltergeist.CENSER[z.art]);
        check(censers.size() == 4, "four censers surround the sarcophagus");
        near(a, f, censers.get(0)); a.itemOnObject(Native950DgPuzzlePoltergeist.CONSECRATED, censers.get(0)); safe(p, 3);
        for (int i = 1; i < 4; i++) click(a, f, censers.get(i), 1);
        check(objects(f, rs, 10, Native950DgPuzzlePoltergeist.CENSER_HERB[z.art]).size() == 4 && a.amount(Native950DgPuzzlePoltergeist.CONSECRATED) == 0,
                "the herbs go into the four censers (item on object and Add herb)");
        a.give(Native950DgPuzzlePoltergeist.TINDERBOX, 1); safe(p, 1);
        for (WorldObject c : objects(f, rs, 10, Native950DgPuzzlePoltergeist.CENSER_HERB[z.art])) click(a, f, c, 1);
        check(z.lit == 4 && z.ghost == null, "lighting the four censers banishes the poltergeist");
        click(a, f, sarcophagus, 2);
        check(z.solved && first(f, rs, 10, Native950DgPuzzlePoltergeist.SARCOPHAGUS_OPEN[z.art]) != null, "opening the sarcophagus solves the room");
        return z.solved;
    }

    static boolean unhappyGhost(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleUnhappyGhost z) {
        Player p = a.player;
        int t = f.theme;
        check(z.ghost != null && z.ring != null, "the unhappy ghost stands in its ransacked tomb beside an antique ring");
        npc(a, z.ghost, 1);
        check(p.getDialogueManager().hasDialogue(), "Talk to the ghost: it wails");
        p.getDialogueManager().finishDialogue();
        WorldObject box = first(f, rs, 10, Native950DgPuzzleUnhappyGhost.BOX[t]);
        a.clearSaid(); click(a, f, box, 1);
        check(a.said("have any jewellery"), "the jewellery box wants the ring");
        Native950DgPass2Acceptance.take(a, z.ring); safe(p, 1);
        check(a.amount(Native950DgPuzzleUnhappyGhost.RING) == 1, "the antique ring is picked up");
        near(a, f, box); a.itemOnObject(Native950DgPuzzleUnhappyGhost.RING, box); safe(p, 4);
        click(a, f, first(f, rs, 10, Native950DgPuzzleUnhappyGhost.POT[t]), 1); safe(p, 3);
        click(a, f, first(f, rs, 10, Native950DgPuzzleUnhappyGhost.PILLAR[t]), 1); safe(p, 3);
        click(a, f, first(f, rs, 10, Native950DgPuzzleUnhappyGhost.COFFIN[t]), 1); safe(p, 3);
        click(a, f, first(f, rs, 10, Native950DgPuzzleUnhappyGhost.COFFIN_OPEN[t]), 1); safe(p, 3);
        check(z.stage == 5 && z.solved && a.amount(Native950DgPuzzleUnhappyGhost.RING) == 0, "ring, pot, pillar, coffin and blessing cheer the ghost up");
        return z.solved;
    }

    static boolean fremennikCamp(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleFremennikCamp z) {
        Player p = a.player;
        int t = f.theme;
        check(z.scout != null && rs.alive.isEmpty(), "a Fremennik scout sets up camp (no monsters in this room)");
        WorldObject bars = first(f, rs, 10, Native950DgPuzzleFremennikCamp.BARS[t]);
        npc(a, z.scout, 1);
        check(p.getDialogueManager().hasDialogue(), "the scout offers tools (the Daemonheim tool belt already holds a hammer and a knife)");
        Native950BAraxxorAcceptance.reply(a, 8); safe(p, 2); p.getDialogueManager().finishDialogue();
        click(a, f, first(f, rs, 10, Native950DgPuzzleFremennikCamp.RAW_FISH[t]), 1);
        click(a, f, bars, 1);
        click(a, f, first(f, rs, 10, Native950DgPuzzleFremennikCamp.LOGS[t]), 1);
        check(z.solved && first(f, rs, 10, Native950DgPuzzleFremennikCamp.BOWS[t]) != null && first(f, rs, 10, Native950DgPuzzleFremennikCamp.AXES[t]) != null
                && first(f, rs, 10, Native950DgPuzzleFremennikCamp.COOKED_FISH[t]) != null, "cooking, smithing and fletching finish the camp");
        p.getDialogueManager().finishDialogue();
        return z.solved;
    }

    static boolean crystal(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleCrystal z) {
        Player p = a.player;
        int t = f.theme;
        for (int c = 0; c < 4; c++) {
            if (z.active[c]) continue;
            WorldObject lodestone = first(f, rs, 10, Native950DgPuzzleCrystal.LODESTONE_OFF[c][t]);
            check(lodestone != null, "the inactive " + Native950DgPuzzleCrystal.COLOURS[c] + " lodestone stands in the room");
            click(a, f, lodestone, 1);
            check(z.active[c], "Power-up charges the " + Native950DgPuzzleCrystal.COLOURS[c] + " lodestone with Magic");
        }
        WorldTile neutral = null;
        for (int x = 3; x < 13 && neutral == null; x++) for (int y = 3; y < 13 && neutral == null; y++) {
            boolean pad = false;
            for (int c = 0; c < 4; c++) if (x == Native950DgPuzzleCrystal.PLATE_X[c] && y == Native950DgPuzzleCrystal.PLATE_Y[c]) pad = true;
            WorldTile w = z.tile(x, y);
            if (!pad && x != 7 && y != 8 && World.isFloorFree(0, w.getX(), w.getY())) neutral = w;
        }
        a.move(neutral); safe(p, 1);
        for (int i = 0; i < 200 && !z.solved; i++) {
            int off = -1;
            for (int c = 1; c < 4; c++) if (z.phase(c) != z.phase(0)) { off = c; break; }
            if (off < 0) { if (!p.matches(neutral)) a.move(neutral); safe(p, 1); continue; }
            WorldTile pad = z.tile(Native950DgPuzzleCrystal.PLATE_X[off], Native950DgPuzzleCrystal.PLATE_Y[off]);
            if (!p.matches(pad)) a.move(pad);
            safe(p, 1);
        }
        check(z.solved, "standing on the pads synchronises the four lights and the crystal lights up");
        return z.solved;
    }

    static WorldObject live(Native950DgPuzzleFlowerRoots.Plant pl) { return World.getObjectWithType(new WorldTile(pl.x, pl.y, 0), 10); }
    static boolean flowerRoots(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleFlowerRoots z) {
        Player p = a.player;
        check(z.big != null && z.plants.size() > 5, "the big plant and its " + (z.plants.size() - 1) + " root flowers grow in the room");
        boolean refused = false;
        for (Native950DgPuzzleFlowerRoots.Plant pl : new ArrayList<Native950DgPuzzleFlowerRoots.Plant>(z.plants))
            if (pl != z.big && pl.colour != z.big.colour && !refused) { a.clearSaid(); WorldObject o = live(pl); click(a, f, o, 1); refused = a.said("will not yield"); }
        check(refused, "a root flower of another colour than the big plant cannot be chopped");
        int chopped = 0;
        for (int i = 0; i < 400 && chopped < 2; i++) {
            Native950DgPuzzleFlowerRoots.Plant match = null;
            for (Native950DgPuzzleFlowerRoots.Plant pl : z.plants) if (pl != z.big && !pl.locked && pl.colour == z.big.colour) { match = pl; break; }
            if (match == null) { safe(p, 1); continue; }
            int before = z.plants.size();
            click(a, f, live(match), 1); safe(p, 4);
            if (z.plants.size() < before) chopped++;
        }
        check(chopped == 2, "root flowers of the big plant's colour are chopped down");
        WorldObject big = live(z.big);
        a.clearSaid();
        // a click in flight when the plant changes colour lands on a new object id and is dropped, as for any changed object
        for (int i = 0; i < 12 && !z.solved; i++) {
            while (z.clock % 6 != 1 && z.clock % 6 != 5) safe(p, 1); // click just after a colour change, as a player watching it would
            big = live(z.big); near(a, f, big); big = live(z.big); a.object(big, 1, big.getId()); safe(p, 3);
        }
        check(z.solved && z.plants.size() == 1 && z.leaves.isEmpty(), "uprooting the big plant clears the roots and unlocks the doors (solved=" + z.solved + " plants=" + z.plants.size()
                + " leaves=" + z.leaves.size() + " big=" + big + " player=" + p + " msgs=" + a.messages() + ")");
        return z.solved;
    }

    static boolean returnTheFlow(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleReturnTheFlow z) {
        Player p = a.player;
        int t = f.theme;
        check(z.solved || z.remaining() > 0, "the channels hold " + z.remaining() + " broken pillars and debris");
        for (int i = 0; i < 12 && !z.solved; i++) {
            WorldObject target = first(f, rs, 10, Native950DgPuzzleReturnTheFlow.PILLAR_BROKEN[t]);
            if (target == null) target = first(f, rs, 10, Native950DgPuzzleReturnTheFlow.RUBBLE_FLOW[t]);
            if (target == null) target = first(f, rs, 10, Native950DgPuzzleReturnTheFlow.RUBBLE[t]);
            if (target == null) break;
            click(a, f, target, 1); safe(p, 4);
        }
        check(z.solved && first(f, rs, 10, Native950DgPuzzleReturnTheFlow.PEDESTAL_FLOW[t]) != null, "fixing the pillars and mining the debris fills the fountain");
        return z.solved;
    }

    static boolean slidingTiles(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleSlidingTiles z) {
        Player p = a.player;
        int blocks = 0; for (NPC n : z.tiles) if (n != null) blocks++;
        check(blocks == 8 && z.solveIndex > 0, "eight sliding blocks and one gap on the grid (" + z.solveIndex + " moves from the picture)");
        NPC wrong = null;
        for (NPC n : z.tiles) if (n != null && n != z.next()) wrong = n;
        a.clearSaid(); npc(a, wrong, 1);
        check(a.said("strain your powers of telekenesis"), "moving the wrong block hurts and moves nothing");
        for (int i = 0; i < 20 && !z.solved; i++) { NPC n = z.next(); WorldTile before = new WorldTile(n); npc(a, n, 1); safe(p, 3); check(!n.matches(before), "the proper block slides into the gap"); }
        check(z.solved, "the picture is complete and the doors unlock");
        return z.solved;
    }

    /** Pushes or pulls a block/statue one step towards a target tile; false when no move is possible. */
    static boolean step(Native950BossSeamAcceptance.Client a, NPC n, WorldTile target, java.util.function.Predicate<WorldTile> free) {
        int ddx = Integer.signum(target.getX() - n.getX()), ddy = Integer.signum(target.getY() - n.getY());
        int[][] dirs = ddx != 0 && ddy != 0 ? new int[][]{{ddx, 0}, {0, ddy}} : ddx != 0 ? new int[][]{{ddx, 0}, {0, 1}, {0, -1}} : new int[][]{{0, ddy}, {1, 0}, {-1, 0}};
        for (int[] d : dirs) {
            WorldTile to = n.transform(d[0], d[1], 0), behind = n.transform(-d[0], -d[1], 0), beyond = n.transform(2 * d[0], 2 * d[1], 0);
            if (!free.test(to)) continue;
            if (free.test(behind)) { a.move(behind); safe(a.player, 1); a.npc(n, 1); safe(a.player, 3); return true; }
            if (free.test(beyond)) { a.move(to); safe(a.player, 1); a.npc(n, 3); safe(a.player, 3); return true; }
        }
        return false;
    }

    static boolean colouredRecess(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleColouredRecess z) {
        Player p = a.player;
        for(int k=0;k<4;k++){
            int[] at=z.template(z.blocks[k]);int[] target=Native950DgPuzzleColouredRecess.RECESS[k];
            check(Math.abs(at[0]-target[0])+Math.abs(at[1]-target[1])<=1,"Remastered block "+k+" starts on or directly beside its recess");
        }
        for (int k = 0; k < 4; k++) {
            final int kk = k;
            WorldTile target = z.tile(Native950DgPuzzleColouredRecess.RECESS[k][0], Native950DgPuzzleColouredRecess.RECESS[k][1]);
            for (int i = 0; i < 40 && !z.blocks[kk].matches(target); i++) {
                boolean moved = step(a, z.blocks[kk], target, t -> {
                    int[] at = z.template(t);
                    return at != null && at[0] >= 4 && at[0] <= 11 && at[1] >= 4 && at[1] <= 11 && World.isFloorFree(0, t.getX(), t.getY()) && !z.occupied(t);
                });
                if (!moved) break;
            }
            check(z.blocks[kk].matches(target), "block " + (k + 1) + " is pushed and pulled onto the " + Native950DgPuzzleColouredRecess.COLOURS[k] + " recess");
        }
        WorldObject shelves = first(f, rs, 0, Native950DgPuzzleColouredRecess.SHELVES[f.theme]);
        check(shelves != null, "the vial shelves hang on the wall");
        java.util.Random previous=z.random;z.random=new java.util.Random(){@Override public int nextInt(int bound){return bound-1;}};
        click(a,f,shelves,2);
        check(a.amount(Native950DgPuzzleColouredRecess.VIALS[0])==1,"Original Mix Blue object option supplies one blue vial");
        int fillers=0;for(com.rs.game.item.Item item:p.getInventory().items.getItems())if(item==null)fillers++;
        fillers--;a.give(Native950DgPuzzleFishingFerret.RAW,fillers);
        click(a,f,shelves,1);reply(a,4);
        check(a.amount(19869)==1&&a.amount(19871)==1&&a.amount(19873)==0&&a.amount(19875)==0,"All fills the one remaining backpack slot without losing existing colours: "+a.amount(19869)+"/"+a.amount(19871)+"/"+a.amount(19873)+"/"+a.amount(19875)+" "+a.messages());
        p.getInventory().deleteItem(Native950DgPuzzleFishingFerret.RAW,fillers);
        click(a,f,shelves,1);check(p.getDialogueManager().hasDialogue(),"Original Mix Liquid option opens colour choices");
        reply(a,4);
        for(int k=0;k<4;k++)check(a.amount(Native950DgPuzzleColouredRecess.VIALS[k])==1,"All supplies missing colour "+k+" without duplicating the held blue vial");
        click(a,f,shelves,1);reply(a,4);
        check(a.amount(Native950DgPuzzleColouredRecess.VIALS[0])==1&&a.amount(Native950DgPuzzleColouredRecess.VIALS[3])==1,"Repeated All does not duplicate existing vials");
        int vialCount=p.getInventory().getItems().getNumberOf(19869);
        click(a,f,shelves,1);WorldTile old=new WorldTile(p);a.move(old.transform(1,0,0));safe(p,1);reply(a,0);
        check(a.amount(19869)==vialCount,"Moving after opening Mix Liquid cancels its shelf claim");
        for(int mode=0;mode<6;mode++){
            final int policy=mode;final WorldObject original=shelves;final WorldTile before=new WorldTile(old);
            int beforeXp=(int)p.getSkills().getXp(Skills.HERBLORE),beforeVials=a.amount(19869),beforeLevel=p.getSkills().getLevel(Skills.HERBLORE);
            p.getControlerManager().startControler(new com.rs.game.player.controllers.Controller(){
                public void start(){}
                public boolean canAddInventoryItem(int id,int amount){
                    if(id!=19869)return true;
                    if(policy==0)return false;
                    if(policy==1)player.setLocation(before.transform(2,0,0));
                    if(policy==2)World.spawnObject(new WorldObject(original.getId(),original.getType(),original.getRotation(),original));
                    if(policy==3)player.getSkills().set(Skills.HERBLORE,0);
                    if(policy==4)player.getInterfaceManager().registerNativeOpen(1243,1477,736);
                    if(policy==5){int slot=player.getInventory().items.lookupSlot(19869);player.getInventory().items.set(slot,new com.rs.game.item.Item(19869));}
                    return true;
                }
            });
            click(a,f,shelves,2);
            check(a.amount(19869)==beforeVials&&(int)p.getSkills().getXp(Skills.HERBLORE)==beforeXp,"Mix callback refusal or context replacement preserves vial and XP mode"+mode);
            p.getControlerManager().removeControlerWithoutCheck();p.getSkills().set(Skills.HERBLORE,beforeLevel);
            p.getInterfaceManager().unregisterNativeOpen(1243);World.spawnObject(original);a.move(old);safe(p,2);
        }
        z.random=previous;
        for (int k = 0; k < 4; k++) check(a.amount(Native950DgPuzzleColouredRecess.VIALS[k]) == 1, "the " + Native950DgPuzzleColouredRecess.COLOURS[k] + " vial is mixed at the shelves");
        for (int k = 0; k < 4; k++) {
            NPC b = z.blocks[k];
            List<WorldTile> contact = Native950MeleeReach.contactTiles(b, 1);
            a.move(contact.get(0)); safe(p, 1);
            a.itemOnNpc(Native950DgPuzzleColouredRecess.VIALS[k], b); safe(p, 2);
        }
        check(z.solved, "each block coloured with its recess's vial unlocks the doors");
        return z.solved;
    }

    static boolean slidingStatues(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleSlidingStatues z) {
        for (int k = 0; k < 4; k++) {
            final int kk = k;
            WorldTile target = z.fixed[k].transform(0, -7, 0);
            for (int i = 0; i < 40 && !z.movable[kk].matches(target); i++) {
                boolean moved = step(a, z.movable[kk], target, t -> {
                    int lx = t.getX() - f.base.getX() - rs.room.x * 16 - z.base[kk][0], ly = t.getY() - f.base.getY() - rs.room.y * 16 - z.base[kk][1];
                    boolean statue = false;
                    for (NPC n : z.movable) if (n != null && n.matches(t)) statue = true;
                    for (NPC n : z.fixed) if (n != null && n.matches(t)) statue = true;
                    return !statue && World.isFloorFree(0, t.getX(), t.getY()) && f.roomAt(t) == rs.room && (lx >= -1 && lx <= 5 && ly >= -1 && ly <= 5);
                });
                if (!moved) break;
            }
            check(z.movable[kk].matches(target), "movable statue " + (k + 1) + " matches its stationary twin");
        }
        safe(a.player, 3);
        check(z.solved, "all four statue pairs match and the doors unlock");
        return z.solved;
    }

    static boolean threeStatues(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleThreeStatues z) {
        Player p = a.player;
        int t = f.theme;
        check(z.unarmed >= 0 && z.statues[0] != null && z.statues[1] != null && z.statues[2] != null, "three statues stand in the room, one of them unarmed");
        for (int id : Native950DgPuzzleThreeStatues.PLINTH) check(first(f, rs, 10, id) == null, "the statues replace the template's plinths");
        check(z.statues[z.unarmed].getId() == Native950DgPuzzleThreeStatues.EMPTY[z.unarmed][t], "the unarmed statue offers Arm");
        WorldObject wall = null;
        for (int id : Native950DgPuzzleThreeStatues.WALL) if (wall == null) wall = first(f, rs, 0, id);
        check(wall != null, "a crumbling wall stands on the room's edge");
        a.clearSaid(); npc(a, z.statues[z.unarmed], 1);
        check(!z.solved && a.said("do not have the correct weapon"), "an empty-handed player cannot arm the statue");
        int weapon = Native950DgPuzzleThreeStatues.WEAPON[z.unarmed];
        for (int i = 0; i < 16 && a.amount(weapon) == 0; i++) {
            if (a.amount(Native950DgPuzzleThreeStatues.BLOCK) == 0) { click(a, f, wall, 1); safe(p, 2); }
            if (a.amount(Native950DgPuzzleThreeStatues.BLOCK) == 0) continue;
            // backpack menu: Carve sword / Carve bow are cache ops 2 and 3, Carve staff op 4 (menu operation 7)
            a.itemOption(a.slot(Native950DgPuzzleThreeStatues.BLOCK), z.unarmed == 2 ? 7 : 2 + z.unarmed); safe(p, 3);
        }
        check(a.amount(weapon) == 1, "a mined stone block is carved into a stone " + Native950DgPuzzleThreeStatues.WEAPON_NAME[z.unarmed]);
        npc(a, z.statues[z.unarmed], 1);
        check(z.solved && a.amount(weapon) == 0 && z.statues[z.unarmed].getId() == Native950DgPuzzleThreeStatues.ARMED[z.unarmed][t],
                "arming the unarmed statue unlocks the doors");
        return z.solved;
    }

    static boolean monolith(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleMonolith z) {
        Player p = a.player;
        int t = f.theme;
        check(z.monolith != null && z.monolith.getId() == Native950DgPuzzleMonolith.UNCHARGED[t] && z.charges < 0, "an inactive monolith stands in the room");
        a.clearSaid(); npc(a, z.monolith, 1);
        check(z.charges >= 0 && z.monolith.getId() == Native950DgPuzzleMonolith.CHARGED[t] && a.said("You activate the Monolith."), "Activate starts the charge");
        a.clearSaid(); a.npc(z.monolith, 1); safe(p, 1);
        check(a.said("The Monolith is currently powered to"), "Count-charges reports the charge");
        for (int i = 0; i < 20 && z.shades.isEmpty() && !z.solved; i++) safe(p, 1);
        check(!z.shades.isEmpty(), "a mysterious shade appears while the monolith charges");
        NPC shade = z.shades.get(0);
        int drains = z.drains;
        for (int i = 0; i < 6 && !z.solved; i++) safe(p, 1);
        check(shade.getAttackedBy() == null && (z.drains > drains || z.solved), "a shade nobody fights drains the monolith, not the party");
        List<NPC> fought = new ArrayList<NPC>();
        for (int i = 0; i < 120 && !z.solved; i++) {
            for (NPC s : new ArrayList<NPC>(z.shades)) if (!fought.contains(s)) { fought.add(s); a.npc(s, 2); break; }
            safe(p, 1);
            if (z.charges < 0 && !z.solved) npc(a, z.monolith, 1); // it burst: start again
        }
        check(z.solved && z.charges == Native950DgPuzzleMonolith.FULL, "the monolith charges to 100% and the doors unlock");
        safe(p, 3);
        boolean gone = true; for (NPC s : fought) if (!s.hasFinished()) gone = false;
        check(z.shades.isEmpty() && gone, "every shade dies with the charged monolith");
        return z.solved;
    }

    static boolean fishingFerret(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleFishingFerret z) {
        Player p = a.player;
        int t = f.theme;
        WorldObject plate = World.getObjectWithType(z.plate, 22), spot = first(f, rs, 10, Native950DgPuzzleFishingFerret.SPOT[t]),
                fire = first(f, rs, 10, Native950DgPuzzleFishingFerret.FIRE);
        check(z.ferret != null && z.ferret.matches(z.start) && plate != null && plate.getId() == Native950DgPuzzleFishingFerret.PLATE[t],
                "a ferret waits on one island corner, a pressure plate on the opposite one");
        check(spot != null && fire != null, "the room has a fishing spot and a fire");
        a.clearSaid(); click(a, f, spot, 1);
        check(a.amount(Native950DgPuzzleFishingFerret.RAW) == 0 && a.said("You need some feathers"), "vile fish take feathers as bait");
        a.give(Native950DgPuzzleFishingFerret.FEATHER, 40);
        double fishing = p.getSkills().getXp(Skills.FISHING), ranged = p.getSkills().getXp(Skills.RANGE);
        java.util.Random fishingRandom=z.random;z.random=new java.util.Random(){@Override public int nextInt(int bound){return bound==8?1:0;}};
        click(a,f,spot,1);
        for(int i=0;i<20&&a.amount(Native950DgPuzzleFishingFerret.RAW)<4;i++)safe(p,1);
        check(a.amount(Native950DgPuzzleFishingFerret.RAW)>=4,"One native Fish click repeats until at least four catches");
        check(p.getSkills().getXp(Skills.FISHING)==fishing+z.requirement(Skills.FISHING)*5+10,"Only the first successful catch pays Fishing XP (May11 original patch)");
        int caught=a.amount(Native950DgPuzzleFishingFerret.RAW),feathers=a.amount(Native950DgPuzzleFishingFerret.FEATHER);
        a.move(new WorldTile(p).transform(1,0,0));safe(p,5);
        check(a.amount(Native950DgPuzzleFishingFerret.RAW)==caught&&a.amount(Native950DgPuzzleFishingFerret.FEATHER)==feathers,"Walking stops the repeated action without an extra catch or feather debit");
        double cooking = p.getSkills().getXp(Skills.COOKING);
        for (int i = 0; i < 80 && a.amount(Native950DgPuzzleFishingFerret.VILE) < 6; i++) click(a, f, a.amount(Native950DgPuzzleFishingFerret.RAW) > 0 ? fire : spot, 1);
        check(a.amount(Native950DgPuzzleFishingFerret.VILE)>=6&&p.getSkills().getXp(Skills.COOKING)==cooking+a.amount(Native950DgPuzzleFishingFerret.VILE),"Each cooked vile fish pays exactly one Cooking XP, including after four successes");
        check(p.getSkills().getXp(Skills.FISHING)==fishing+z.requirement(Skills.FISHING)*5+10,"Stopping and restarting fishing cannot repeat its first-catch reward");
        z.random=fishingRandom;
        // a throw whose walk crosses a hole: the ferret falls and returns to its corner
        WorldTile trap = null;
        for (int x = 5; x <= 11 && trap == null; x++) for (int y = 5; y <= 11; y++) {
            WorldTile c = z.tile(x, y);
            if (!z.safe(c)) continue;
            boolean crosses = false;
            for (WorldTile s : Native950DgPuzzleFishingFerret.walk(z.start, c)) if (z.hole(s)) crosses = true;
            if (crosses) { trap = c; break; }
        }
        check(trap != null, "some island tile lies beyond a hole");
        a.clearSaid(); a.itemOnObject(Native950DgPuzzleFishingFerret.VILE, World.getObjectWithType(trap, 22)); safe(p, 1);
        check(a.said("You throw the fish."), "a vile fish is thrown onto the island from the shore");
        NPC trapBait=z.fish.get(0);check(trapBait.getId()==11008&&trapBait.matches(trap),"The thrown fish becomes the exact cache Bait NPC");
        boolean fell = false;
        for (int i = 0; i < 16 && !fell; i++) { safe(p, 1); if (z.falling > 0 || a.said("The ferret falls down a hole!")) fell = true; }
        safe(p, 2);
        check(fell && z.ferret.matches(z.start) && z.fish.isEmpty(), "the ferret walks into a hole, falls and returns to its corner");
        check(trapBait.hasFinished()&&Native950DgPuzzle.ofNpc(trapBait)==null&&!z.npcs.contains(trapBait)&&!Native950World.getInstance().nativeNpcs().contains(trapBait),"Falling removes Bait from world and exact puzzle ownership");
        // a path of hole-free walks from the corner to the plate (breadth first over the island tiles)
        java.util.Map<WorldTile, WorldTile> from = new java.util.HashMap<WorldTile, WorldTile>();
        java.util.ArrayDeque<WorldTile> open = new java.util.ArrayDeque<WorldTile>();
        open.add(z.start); from.put(z.start, z.start);
        while (!open.isEmpty() && !from.containsKey(z.plate)) {
            WorldTile c = open.poll();
            for (int x = 5; x <= 11; x++) for (int y = 5; y <= 11; y++) {
                WorldTile n = z.tile(x, y);
                if (from.containsKey(n) || !z.safe(n)) continue;
                boolean ok = true;
                for (WorldTile s : Native950DgPuzzleFishingFerret.walk(c, n)) if (!z.safe(s)) ok = false;
                if (ok) { from.put(n, c); open.add(n); }
            }
        }
        check(from.containsKey(z.plate), "the island has a hole-free route to the plate");
        List<WorldTile> route = new ArrayList<WorldTile>();
        for (WorldTile c = z.plate; !c.equals(z.start); c = from.get(c)) route.add(0, c);
        List<NPC> routeBait=new ArrayList<NPC>();
        for (WorldTile c : route) { a.itemOnObject(Native950DgPuzzleFishingFerret.VILE, World.getObjectWithType(c, 22)); safe(p, 1);for(NPC bait:z.fish)if(!routeBait.contains(bait))routeBait.add(bait);safe(p,2); }
        for (int i = 0; i < 40 && !z.solved; i++) safe(p, 1);
        check(z.solved && z.ferret.matches(z.plate), "the fish lead the ferret onto the pressure plate (" + route.size() + " throws) and the doors unlock");
        check(p.getSkills().getXp(Skills.RANGE) == ranged, "throwing pays no Ranged experience");
        check(!routeBait.isEmpty()&&z.fish.isEmpty()&&z.npcs.size()==1&&z.npcs.get(0)==z.ferret,"Solving clears queued bait and retains only the ferret");
        for(NPC bait:routeBait)check(bait.hasFinished()&&Native950DgPuzzle.ofNpc(bait)==null&&!Native950World.getInstance().nativeNpcs().contains(bait),"Consumed/solved Bait has no live world or puzzle registration");
        return z.solved;
    }

    static boolean followTheLeader(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleFollowTheLeader z) {
        Player p = a.player;
        int whole = 0; for (NPC s : z.statues) if (s != null && s.getId() == Native950DgPuzzleFollowTheLeader.STATUE) whole++;
        check(z.active == 1 && whole == 1 && z.statues[0].getId() == Native950DgPuzzleFollowTheLeader.STATUE, "a party of one faces one whole statue and four broken ones");
        safe(p, 3);
        check(z.deadline < 0, "nothing happens until the active pad is occupied");
        a.move(z.pad(0)); safe(p, 2);
        check(z.deadline >= 0 && p.getDialogueManager().hasDialogue(), "standing on the active pad starts the statue's emote and offers the emote menu");
        a.clearSaid(); reply(a, (z.shown[0] + 1) % 5);
        check(z.round == 0 && z.deadline < 0 && a.said("wrong emote"), "copying the first emote incorrectly hurts everyone without gaining a round");
        for (int r = 0; r < Native950DgPuzzleFollowTheLeader.ROUNDS && !z.solved; r++) {
            for (int i = 0; i < 8 && (z.deadline < 0 || !p.getDialogueManager().hasDialogue()); i++) safe(p, 1);
            check(z.round == r, "round " + (r + 1) + " of three");
            if (r == 1) {
                a.clearSaid(); reply(a, (z.shown[0] + 1) % 5);
                check(z.round == 1 && z.deadline < 0 && a.said("wrong emote"), "May remaster: a wrong second emote retains the completed first round");
                for (int i = 0; i < 8 && (z.deadline < 0 || !p.getDialogueManager().hasDialogue()); i++) safe(p, 1);
                check(z.round == 1 && z.deadline >= 0 && p.getDialogueManager().hasDialogue(), "the original five-option menu resumes the second round");
                z.answer(p, -1); z.answer(p, 5);
                check(z.answers.isEmpty(), "invalid emote indices cannot answer or crash the active round");
            }
            reply(a, z.shown[0]);
        }
        safe(p, 2);
        check(z.solved, "three copied emotes: the statue calls 'You may pass' and the doors unlock");
        return z.solved;
    }

    static boolean ghosts(Native950World w, Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleGhosts z) {
        Player p = a.player;
        boolean onlyGhosts = z.ghosts.size() == Native950DgPuzzleGhosts.COUNT;
        for (NPC n : rs.alive) if (!z.ghosts.contains(n)) onlyGhosts = false;
        check(onlyGhosts && z.spirit != null, "three ghosts haunt the room, one of them holding the spirit (no other monsters)");
        NPC plain = null;
        for (NPC g : z.ghosts) if (g != z.spirit) plain = g;
        npc(a, plain, 2);
        int before = plain.getHitpoints();
        boolean empty = z.spirit != plain;
        w.nativeCombat().abilityHit(p, plain, 1000, false, com.rs.game.Hit.HitLook.MELEE_DAMAGE, 1); safe(p, 1);
        check(!empty || plain.getHitpoints() == before && z.alive(plain), "a ghost without the spirit shrugs off a 1,000 hit");
        int moves = 0; NPC last = z.spirit;
        for (int i = 0; i < 40 && !z.solved; i++) {
            NPC target = z.spirit;
            if (target == null || !z.alive(target)) { safe(p, 1); continue; }
            npc(a, target, 2);
            if (z.spirit == target && z.alive(target)) w.nativeCombat().abilityHit(p, target, 100000, false, com.rs.game.Hit.HitLook.MELEE_DAMAGE, 1);
            safe(p, 3);
            if (z.spirit != last) { moves++; last = z.spirit; }
        }
        safe(p, 3);
        check(z.solved && rs.alive.isEmpty(), "each ghost falls while the spirit is in it, the spirit passing on (" + moves + " moves), and the guardian doors unlock");
        return z.solved;
    }

    /** Barrier walls of the room: each joins the tile it stands on with the tile on its other side. */
    static java.util.Map<WorldTile, WorldObject> barriers(Native950DgFloor f, Native950DgFloor.RoomState rs) {
        java.util.Map<WorldTile, WorldObject> out = new java.util.HashMap<WorldTile, WorldObject>();
        for (int id : new int[]{Native950DgPuzzleToxinMaze.BARRIER, Native950DgPuzzleToxinMaze.ENTRANCE}) for (WorldObject o : objects(f, rs, 0, id)) {
            WorldTile at = new WorldTile(o.getX(), o.getY(), 0), other = new WorldTile(o.getX() + com.rs.utils.Utils.ROTATION_DIR_X[o.getRotation()], o.getY() + com.rs.utils.Utils.ROTATION_DIR_Y[o.getRotation()], 0);
            out.put(at, o); out.put(other, o);
        }
        return out;
    }
    /** Breadth-first route over the room's walkable tiles plus barrier crossings; null when the goal is unreachable. */
    static List<WorldTile> mazeRoute(Native950DgFloor f, Native950DgFloor.RoomState rs, WorldTile from, java.util.function.Predicate<WorldTile> goal) {
        java.util.Map<WorldTile, WorldObject> bars = barriers(f, rs);
        java.util.Map<WorldTile, WorldTile> prev = new java.util.HashMap<WorldTile, WorldTile>();
        java.util.ArrayDeque<WorldTile> open = new java.util.ArrayDeque<WorldTile>();
        prev.put(from, from); open.add(from);
        WorldTile end = null;
        while (!open.isEmpty()) {
            WorldTile c = open.poll();
            if (goal.test(c)) { end = c; break; }
            List<WorldTile> next = new ArrayList<WorldTile>();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
                if (World.checkWalkStep(0, c.getX(), c.getY(), d[0], d[1], 1)) next.add(c.transform(d[0], d[1], 0));
            WorldObject b = bars.get(c);
            if (b != null) {
                WorldTile at = new WorldTile(b.getX(), b.getY(), 0);
                next.add(c.equals(at) ? new WorldTile(b.getX() + com.rs.utils.Utils.ROTATION_DIR_X[b.getRotation()], b.getY() + com.rs.utils.Utils.ROTATION_DIR_Y[b.getRotation()], 0) : at);
            }
            for (WorldTile n : next) if (!prev.containsKey(n) && f.roomAt(n) == rs.room) { prev.put(n, c); open.add(n); }
        }
        if (end == null) return null;
        List<WorldTile> route = new ArrayList<WorldTile>();
        for (WorldTile c = end; !c.equals(from); c = prev.get(c)) route.add(0, c);
        route.add(0, from);
        return route;
    }
    static boolean toxinMaze(Native950BossSeamAcceptance.Client a, Native950DgFloor f, Native950DgFloor.RoomState rs, Native950DgPuzzleToxinMaze z) {
        Player p = a.player;
        int t = f.theme;
        int blocked = 0; for (Native950DgPuzzleToxinMaze.Connector c : z.maze.connectors) if (c.blocked) blocked++;
        check(blocked > 0 && z.blockers.size() == blocked, "the maze's side corridors are blocked by pedestals (" + blocked + ")");
        WorldObject entrance = first(f, rs, 0, Native950DgPuzzleToxinMaze.ENTRANCE);
        WorldObject lever = first(f, rs, 10, Native950DgPuzzleToxinMaze.SWITCH[t]);
        check(entrance != null && lever != null, "the entrance barrier and the switch stand by the door");
        // the entrance barrier stands on the approach tile; its far side is the maze (the original engine's out/in)
        WorldTile outside = new WorldTile(entrance.getX(), entrance.getY(), 0);
        WorldTile inside = new WorldTile(entrance.getX() + com.rs.utils.Utils.ROTATION_DIR_X[entrance.getRotation()], entrance.getY() + com.rs.utils.Utils.ROTATION_DIR_Y[entrance.getRotation()], 0);
        a.move(outside); safe(p, 1);
        a.clearSaid(); a.object(entrance, 1, entrance.getId()); safe(p, 2);
        check(p.matches(outside) && a.said("won't let you pass"), "the entrance barrier holds until the switch is pulled");
        click(a, f, lever, 1);
        check(z.pulled && z.solved, "pulling the switch unlocks the doors at once and starts the countdown");
        a.move(outside); safe(p, 1);
        a.object(entrance, 1, entrance.getId()); safe(p, 3);
        check(p.matches(inside), "the barrier lets the player through");
        WorldObject pedestal = z.blockers.get(0);
        click(a, f, pedestal, 1);
        WorldObject still = World.getObjectWithType(pedestal, 10);
        check((still == null || !z.pedestal(still.getId())) && z.blockers.size() == blocked - 1, "a pedestal can be mined out of the way");
        a.move(inside); safe(p, 1);
        WorldObject chest = first(f, rs, 10, Native950DgPuzzleToxinMaze.CHEST[t]);
        final WorldObject goalChest = chest;
        List<WorldTile> route = mazeRoute(f, rs, inside, c -> Math.abs(c.getX() - goalChest.getX()) + Math.abs(c.getY() - goalChest.getY()) == 1);
        check(route != null, "the generated maze has a route from the entrance to the chest");
        boolean late = t == 4;
        if (late) {
            a.clearSaid();
            for (int i = 0; i < Native950DgPuzzleToxinMaze.TOTAL_TICKS + 6; i++) safe(p, 1);
            check(z.expired && a.said("A toxin starts to fill the room") && a.said("You take damage from the toxin"), "the grace time runs out and the toxin hurts");
        }
        // walk the route: barrier crossings by clicking, open corridor by stepping
        java.util.Map<WorldTile, WorldObject> bars = barriers(f, rs);
        int crossings = 0;
        for (int i = 0; i + 1 < route.size(); i++) {
            WorldTile c = route.get(i), n = route.get(i + 1);
            WorldObject b = bars.get(c);
            if (b != null && bars.get(n) == b && Math.abs(c.getX() - n.getX()) + Math.abs(c.getY() - n.getY()) == 1 && !World.checkWalkStep(0, c.getX(), c.getY(), n.getX() - c.getX(), n.getY() - c.getY(), 1)) {
                a.move(c); safe(p, 1);
                a.object(b, 1, b.getId()); safe(p, 3);
                check(p.matches(n), "going through a barrier");
                crossings++;
            }
        }
        a.move(route.get(route.size() - 1)); safe(p, 1);
        check(crossings > 0, "the route passes " + crossings + " barriers");
        a.clearSaid();
        long coins = a.amount(Native950DgPuzzleToxinMaze.RUSTY_COINS);
        a.object(chest, 1, chest.getId()); safe(p, 3);
        if (late) check(z.chestOpened && a.said("appears to be empty") && a.amount(Native950DgPuzzleToxinMaze.RUSTY_COINS) == coins, "after the grace time the chest is empty");
        else {
            boolean cleared = true;
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) { WorldObject o = World.getObjectWithType(f.tile(rs.room, x, y), 10); if (o != null && z.pedestal(o.getId())) cleared = false; }
            check(z.chestOpened && a.amount(Native950DgPuzzleToxinMaze.RUSTY_COINS) > coins && a.said("suddenly silenced") && cleared,
                    "opening the chest in time pays coins, silences the toxin and clears every pedestal");
        }
        return z.solved;
    }

    /** Stands next to an NPC and clicks it. */
    static void npc(Native950BossSeamAcceptance.Client a, NPC n, int option) {
        List<WorldTile> contact = Native950MeleeReach.contactTiles(n, n.getSize());
        if (contact.isEmpty()) // an NPC on blocked ground (a statue on its plinth): any free tile along its edge
            for (int x = -1; x <= n.getSize() && contact.isEmpty(); x++) for (int y = -1; y <= n.getSize(); y++) {
                boolean edge = (x == -1 || x == n.getSize()) != (y == -1 || y == n.getSize());
                if (edge && World.isFloorFree(0, n.getX() + x, n.getY() + y)) { contact.add(new WorldTile(n.getX() + x, n.getY() + y, 0)); break; }
            }
        if (!contact.isEmpty()) { a.move(contact.get(0)); safe(a.player, 1); }
        a.npc(n, option); safe(a.player, 2);
    }
}
