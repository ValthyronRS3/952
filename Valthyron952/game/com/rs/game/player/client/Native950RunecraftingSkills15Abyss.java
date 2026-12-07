package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.ForceTalk;
import com.rs.game.Graphics;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

/**
 * SKILLS15 runecrafting: the Abyss outer ring (RS3 wiki "Abyss" -> Navigation, the seven obstacle pages and their object maps).
 *
 * <p>"After the player is teleported into the outer ring, they will have to find a way through to the inner ring ... Access to
 * the inner ring is blocked by various obstacles found surrounding it, whose positions will randomly change for each player when
 * the Abyss is entered. Passages can be freely crossed. Blockages are impassable. The remaining five obstacles require level 30
 * in a corresponding skill, and grant 25 experience upon crossing them." (Tendrils - Woodcutting with a hatchet, Rock - Mining
 * with a pickaxe, Eyes - Thieving, Gap - Agility, Boil - Firemaking with a tinderbox.) "Players can no longer fail obstacles in
 * the Abyss" (4 Oct 2021). "Players who enter the Abyss will have their prayer points drained to 0."
 *
 * <p>Cache (tools/skills15/RcAbyssProbe, RcAbyssRegions): twelve placed multilocs 7142..7153 (3x2, rotated) at the wiki's object
 * map tiles; each selects its form from its own varbit (34316-34322, 34500, 34501, 39915, 43245, 43246) through a 13-entry
 * transforms array that is the same cycle [Blockage 7156, Rock 7158, Tendrils 7161, Boil 7165, Eyes 7168, Gap 7164, Passage
 * 7154, ...] rotated by one per position. One layout value r for all twelve varbits puts the Blockage at position r and the
 * Passage opposite it - one passage, one blockage and two of each skill obstacle per layout. CACHE-PROVEN.
 * The inner and outer floors are separate (flood fill: 288 inner / 833 outer tiles, no overlap); each obstacle's inner arrival
 * and outer stand tiles below are the nearest floor tiles of each region.
 *
 * <p>APPROX (wiki silent): the landing point is beside a random obstacle with the layout rotated so that obstacle is the
 * Blockage (as the 2009-era engine did); the runic attuner instead lands the player beside the obstacle nearest its attuned
 * rift with that obstacle the Passage ("placed near the closest shortcut to the attuned altar's rift. This only applies for the
 * first visit per attunement"). Crossing takes 2 ticks; the obstacle lines are the pre-2021 texts without the failure line.
 * Animations: the player's pickaxe / hatchet sequence, tinderbox 733, gap squeeze 1331, a distract emote 855-866 (INFERRED);
 * the Mage of Zamorak's teleother 1979 + spot 4 (INFERRED).
 */
final class Native950RunecraftingSkills15Abyss {
    private Native950RunecraftingSkills15Abyss() { }

    static final int FIRST = 7142, LAST = 7153, PASSAGE = 7154, BLOCKAGE = 7156, ROCK = 7158, TENDRILS = 7161, GAP = 7164, BOIL = 7165, EYES = 7168;
    static final int[] VARBITS = {34316, 34317, 34318, 34319, 34320, 34321, 34322, 34500, 34501, 39915, 43245, 43246};
    /** Per position (7142 + i): {inner x, inner y, outer x, outer y}. */
    static final int[][] TILES = {
        {3039, 4817, 3040, 4810}, {3031, 4820, 3025, 4812}, {3025, 4828, 3017, 4820}, {3024, 4832, 3017, 4832},
        {3027, 4837, 3020, 4841}, {3032, 4844, 3027, 4848}, {3038, 4846, 3037, 4853}, {3044, 4844, 3048, 4850},
        {3053, 4834, 3058, 4842}, {3054, 4830, 3060, 4829}, {3052, 4825, 3057, 4820}, {3044, 4819, 3048, 4812}};
    static final int XP = 25, LEVEL = 30, TINDERBOX = 590, CROSS_TICKS = 2;
    static final int MAGE_SEQ = 1979, MAGE_SPOT = 4, BOIL_SEQ = 733, GAP_SEQ = 1331;
    static final int[] DISTRACT = {855, 856, 857, 858, 859, 860, 861, 862, 863, 864, 865, 866};

    private static final Object LAYOUT = new Object();

    static int layout(Player p) {
        Object v = p == null ? null : p.getTemporaryAttributtes().get(LAYOUT);
        return v instanceof Integer ? (Integer) v : 0;
    }

    static int form(int objectId, int layout) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(objectId);
        if (d == null || d.transforms == null || layout < 0 || layout >= d.transforms.length) return -1;
        return d.transforms[layout];
    }

    /** Router: a click on the drawn form of an outer-ring multiloc. */
    static boolean matches(WorldObject object, int id, Player p) {
        return object != null && object.getId() >= FIRST && object.getId() <= LAST && p != null && id == form(object.getId(), layout(p));
    }

    static boolean handles(WorldObject object, int option) {
        return option == 1 && object != null && object.getId() >= FIRST && object.getId() <= LAST && object.getType() == 10
            && Native950Runecrafting.verifiedObject(object.getId());
    }

    // ------------------------------------------------------------------ entry

    static void applyLayout(Player p, int r) {
        p.getTemporaryAttributtes().put(LAYOUT, r);
        for (int vb : VARBITS) Native950RunecraftingSkills15.varbit(p, vb, r);
    }

    /** The position (0..11) whose obstacle is nearest this rift. */
    static int nearest(WorldObject rift) {
        int best = 0, bd = Integer.MAX_VALUE;
        for (int i = 0; i < TILES.length; i++) {
            int dx = TILES[i][0] - rift.getX(), dy = TILES[i][1] - rift.getY(), d = dx * dx + dy * dy;
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    /** The outer-ring landing and the layout for this entry; marks the attuner's guide as used. */
    static WorldTile plan(Player p, Native950BossRandom random) {
        Native950RunecraftingSkills15Attuner.State s = Native950RunecraftingSkills15Attuner.worn(p) ? Native950RunecraftingSkills15Attuner.read(p) : null;
        if (s != null && s.abyssGuide && s.attunement != Native950RunecraftingSkills15Attuner.ALL) {
            for (Native950RunecraftingAbyss.Rift rift : Native950RunecraftingAbyss.Rift.values()) {
                if (Native950RunecraftingSkills15Attuner.keyForRiftName(rift.name()) != s.attunement) continue;
                int pos = nearest(rift.object());
                applyLayout(p, (pos + 6) % 12); // the Passage sits opposite the Blockage
                s.abyssGuide = false; Native950RunecraftingSkills15Attuner.write(p, s);
                return new WorldTile(TILES[pos][2], TILES[pos][3], 0);
            }
        }
        int pos = random.between(0, 11);
        applyLayout(p, pos);
        return new WorldTile(TILES[pos][2], TILES[pos][3], 0);
    }

    /** True for one of the twelve outer-ring stand tiles. */
    static boolean outerLanding(WorldTile t) {
        if (t == null || t.getPlane() != 0) return false;
        for (int[] row : TILES) if (row[2] == t.getX() && row[3] == t.getY()) return true;
        return false;
    }

    static void mageCast(NPC mage) {
        if (mage == null) return;
        mage.setNextAnimation(new Animation(MAGE_SEQ)); mage.setNextGraphics(new Graphics(MAGE_SPOT));
        mage.setNextForceTalk(new ForceTalk("Veniens! Sallakar! Rinnesset!"));
    }

    // ------------------------------------------------------------------ obstacles

    static boolean start(Player p, WorldObject object) {
        if (p == null || !p.isNative950() || !handles(object, 1)) return false;
        int pos = object.getId() - FIRST, form = form(object.getId(), layout(p));
        if (form == BLOCKAGE || form < 0) return false;
        if (!Native950Runecrafting.stationary(p) || !Native950Mining.current(object)) return false;
        int skill, seq; String attempt, success;
        switch (form) {
            case PASSAGE: return p.getActionManager().setAction(new Cross(object, pos, -1, -1, null, null));
            case ROCK: {
                Native950Mining.PickaxeDef pick = Native950Mining.bestPickaxe(p);
                if (pick == null) { p.sendMessage("You need a pickaxe in order to do that."); return false; }
                skill = Skills.MINING; seq = pick.animationId;
                attempt = "You attempt to mine your way through..."; success = "...and manage to break through the rock."; break;
            }
            case TENDRILS: {
                Native950WoodcuttingTables.Hatchet hatchet = Native950Woodcutting.bestHatchet(p);
                if (hatchet == null) { p.sendMessage("You need a hatchet in order to do that."); return false; }
                skill = Skills.WOODCUTTING; seq = hatchet.chopSequence;
                attempt = "You attempt to chop your way through..."; success = "...and manage to chop down the tendrils."; break;
            }
            case BOIL:
                if (!Native950DndEvilTree.hasTinderbox(p)) { p.sendMessage("You don't have a tinderbox to burn it."); return false; }
                skill = Skills.FIREMAKING; seq = BOIL_SEQ;
                attempt = "You attempt to burn your way through..."; success = "...and manage to burn it down and get past."; break;
            case EYES:
                skill = Skills.THIEVING; seq = DISTRACT[Native950BossRandom.live().between(0, DISTRACT.length - 1)];
                attempt = "You use your thieving skills to misdirect the eyes..."; success = "...and sneak past while they're not looking."; break;
            case GAP:
                skill = Skills.AGILITY; seq = GAP_SEQ;
                attempt = "You attempt to squeeze through the narrow gap..."; success = "...and you manage to crawl through."; break;
            default: return false;
        }
        if (p.getSkills().getLevel(skill) < LEVEL) {
            // APPROX (no transcript line for the 2021 hard requirement).
            p.sendMessage("You need a " + Skills.SKILL_NAME[skill] + " level of " + LEVEL + " to pass this obstacle.");
            return false;
        }
        return p.getActionManager().setAction(new Cross(object, pos, skill, seq, attempt, success));
    }

    static final class Cross extends Action {
        final WorldObject object; final int pos, skill, seq; final String attempt, success; WorldTile origin; int stage;
        Cross(WorldObject object, int pos, int skill, int seq, String attempt, String success) {
            this.object = object; this.pos = pos; this.skill = skill; this.seq = seq; this.attempt = attempt; this.success = success;
        }
        @Override public boolean start(Player p) {
            origin = new WorldTile(p);
            p.setNextFaceWorldTile(object);
            if (seq >= 0) p.setNextAnimation(new Animation(seq));
            if (attempt != null) p.sendMessage(attempt);
            setActionDelay(p, skill < 0 ? 0 : CROSS_TICKS - 1);
            return true;
        }
        @Override public boolean process(Player p) { return p.isActive() && !p.hasFinished() && origin.matches(p) && Native950Mining.current(object); }
        @Override public int processWithDelay(Player p) {
            if (stage++ > 0 || !process(p)) return -1;
            WorldTile to = new WorldTile(TILES[pos][0], TILES[pos][1], 0);
            if (!World.isFloorFree(0, to.getX(), to.getY(), 1)) return -1;
            if (skill >= 0) { p.getSkills().addXp(skill, XP); p.sendMessage(success); }
            p.setNextAnimation(new Animation(-1));
            p.resetWalkSteps(); p.setRouteEvent(null); p.setNextWorldTile(to);
            return -1;
        }
        @Override public void stop(Player p) { }
    }
}
