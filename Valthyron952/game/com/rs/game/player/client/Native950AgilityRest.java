package com.rs.game.player.client;

import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.actions.Action;
import com.rs.utils.Utils;

/**
 * SKILLS11 agility: the run orb's "Toggle Rest" (950 cache interface 1465 component 15, ops [Toggle Run, Toggle Rest];
 * varp 463 = 3 while resting). Resting drives {@code Player.isResting()}, so run energy recovers at the rest rate that
 * {@link Native950RunEnergy} already implements (RS3 wiki "Energy": resting refills 100% in 0:35 at level 1 and 0:15 at
 * level 99) and life points recover through the existing {@code Native950Vitals} resting branch. Moving or starting
 * any other action ends the rest.
 *
 * <p>The sit-down/stand-up sequences are the 910 Rest action's (5713 / 5748); they are not visually verified in the 950
 * client.</p>
 *
 * <p>SKILLS11P2 agility: musicians (RS3 wiki "Energy" #Musicians: "Listening to them will recover 100% energy in 15 to 25
 * seconds, depending on Agility level"; "Listening To a Musician - 25 seconds" at level 1, 15 at 99). A musician's "Listen to"
 * starts the same rest with the musician flag, which {@code Player.restoreRunEnergy} passes to Native950RunEnergy.</p>
 */
public final class Native950AgilityRest {
    private Native950AgilityRest() { }

    static final int SIT = 5713, STAND = 5748;
    /** Continuous sitting pose from the 910 Rest action (REST_DEFS render). */
    static final int SIT_RENDER = 1549;

    /** Toggle Rest from the run orb; returns a refusal or null. */
    public static String toggle(Player p) {
        if (p == null || !p.isNative950()) return "You cannot rest right now.";
        if (p.isResting() && p.getActionManager().getAction() instanceof RestAction) { p.getActionManager().forceStop(); return null; }
        if (p.isLocked() || p.isDead() || p.hasWalkSteps() && p.getNextWalkDirection() != -1) return "You cannot rest right now.";
        if (p.getAttackedByDelay() + 10000 > Utils.currentTimeMillis()) return "You can't rest until 10 seconds after the end of combat.";
        return begin(p,new RestAction());
    }

    // ---- SKILLS11P2 agility: musicians ------------------------------------------------------------------------------
    /** Every musician NPC in the 2721 cache carries "Listen to" (or "Listen-to") as option 1; matched by name + option. */
    static boolean isMusician(com.rs.game.npc.NPC npc, int option) {
        if (npc == null || !"Musician".equals(com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(npc.getId()).name)) return false;
        String op = npc.getNative950MenuOption(option);
        return op != null && (op.equalsIgnoreCase("Listen to") || op.equalsIgnoreCase("Listen-to"));
    }

    /** True while the player rests beside a musician (musician recovery rate). */
    public static boolean listening(Player p) {
        return p != null && p.isResting() && p.getActionManager() != null && p.getActionManager().getAction() instanceof RestAction
                && ((RestAction) p.getActionManager().getAction()).musician;
    }

    /** Sit down on the ground (same pose as Toggle Rest). Returns a refusal or null. */
    public static String sit(Player p) {
        if (p == null || !p.isNative950()) return "You cannot rest right now.";
        if (p.isLocked() || p.isDead()) return "You cannot rest right now.";
        if (p.getAttackedByDelay() + 10000 > Utils.currentTimeMillis()) return "You can't rest until 10 seconds after the end of combat.";
        RestAction rest = new RestAction();
        rest.render = SIT_RENDER;
        return begin(p, rest);
    }

    /**
     * Sit on a park bench: move onto a free seat tile, face the bench's open side, then rest with the
     * sitting render. Without the seat teleport the 5713 sit plays on the path in front of the bench.
     */
    public static String sitOnBench(Player p, WorldObject bench) {
        if (p == null || !p.isNative950() || bench == null) return "You cannot rest right now.";
        if (p.isLocked() || p.isDead()) return "You cannot rest right now.";
        if (p.getAttackedByDelay() + 10000 > Utils.currentTimeMillis()) return "You can't rest until 10 seconds after the end of combat.";
        WorldTile seat = seatTile(p, bench);
        if (seat == null) return "You can't reach that.";
        p.resetWalkSteps();
        p.setNextWorldTile(seat);
        faceBench(p, bench, seat);
        RestAction rest = new RestAction();
        rest.render = SIT_RENDER;
        rest.onBench = true;
        return begin(p, rest);
    }

    /** A free seat on the bench (skips tiles that already have an NPC), or the seat closest to the player. */
    static WorldTile seatTile(Player p, WorldObject bench) {
        ObjectDefinitions d = bench.getDefinitions();
        if (d == null) return new WorldTile(bench.getX(), bench.getY(), bench.getPlane());
        int rot = bench.getRotation() & 3;
        int sx = Math.max(1, d.sizeX), sy = Math.max(1, d.sizeY);
        if (rot == 1 || rot == 3) { int swap = sx; sx = sy; sy = swap; }
        WorldTile bestFree = null, bestAny = null;
        int bestFreeDist = Integer.MAX_VALUE, bestAnyDist = Integer.MAX_VALUE;
        for (int dx = 0; dx < sx; dx++) {
            for (int dy = 0; dy < sy; dy++) {
                WorldTile tile = new WorldTile(bench.getX() + dx, bench.getY() + dy, bench.getPlane());
                int dist = Math.abs(p.getX() - tile.getX()) + Math.abs(p.getY() - tile.getY());
                if (dist < bestAnyDist) { bestAnyDist = dist; bestAny = tile; }
                if (npcOn(tile)) continue;
                if (dist < bestFreeDist) { bestFreeDist = dist; bestFree = tile; }
            }
        }
        return bestFree != null ? bestFree : bestAny;
    }

    private static boolean npcOn(WorldTile tile) {
        try {
            for (NPC npc : World.getNPCs()) {
                if (npc == null || npc.hasFinished() || npc.getPlane() != tile.getPlane()) continue;
                if (npc.getX() == tile.getX() && npc.getY() == tile.getY()) return true;
            }
        } catch (RuntimeException ignored) { }
        return false;
    }

    /** Face the open side of the bench (away from a typical wall behind rot-0 east-west seats). */
    private static void faceBench(Player p, WorldObject bench, WorldTile seat) {
        int rot = bench.getRotation() & 3;
        int fx = seat.getX(), fy = seat.getY();
        switch (rot) {
            case 0: fy = seat.getY() - 1; break;
            case 1: fx = seat.getX() - 1; break;
            case 2: fy = seat.getY() + 1; break;
            default: fx = seat.getX() + 1; break;
        }
        p.setNextFaceWorldTile(new WorldTile(fx, fy, seat.getPlane()));
    }

    /** "Listen to" a musician: rest at the musician rate. Returns a refusal or null. */
    public static String listen(Player p, com.rs.game.npc.NPC npc) {
        if (p == null || !p.isNative950() || npc == null) return "You cannot rest right now.";
        if (Math.abs(p.getX() - npc.getX()) > 3 || Math.abs(p.getY() - npc.getY()) > 3 || p.getPlane() != npc.getPlane()) return "You are too far from the musician.";
        if (p.isLocked() || p.isDead()) return "You cannot rest right now.";
        if (p.getAttackedByDelay() + 10000 > Utils.currentTimeMillis()) return "You can't rest until 10 seconds after the end of combat.";
        Native950FaceLock.lock(p, npc);
        RestAction rest = new RestAction(); rest.musician = true;
        String refusal=begin(p,rest);if(refusal==null)Native950LeaguesGlobal.listened(p);return refusal;
    }
    private static String begin(Player p,RestAction rest){
        if(!p.getActionManager().setAction(rest))return "You cannot rest right now.";
        // ActionManager installs custody after start(); serialize the override only once that is true.
        if(rest.stan)p.getAppearence().generateAppearenceData();return null;
    }
    /** Only the earned, selected override under this actual rest action can enter a native body. */
    public static boolean renderOverride(Player p,int id){
        return id==Native950QImpressingTheLocals.REST_BAS&&p!=null&&p.isResting()
                &&p.getActionManager().getAction() instanceof RestAction&&((RestAction)p.getActionManager().getAction()).stan
                &&Native950QImpressingTheLocals.restSelected(p);
    }

    static final class RestAction extends Action {
        boolean musician; // SKILLS11P2 agility
        boolean stan;
        boolean onBench;
        int render = -1;
        Native950AchievementRest.Cadence achievement;
        @Override public boolean start(Player p) {
            p.resetWalkSteps();
            p.setResting(true);
            achievement = new Native950AchievementRest.Cadence(p);
            stan=Native950QImpressingTheLocals.restSelected(p);
            if(stan){
                ((Native950QImpressingTheLocals)Native950QuestRegistry.implementation(Native950QImpressingTheLocals.KEY)).verifyCacheBindings();
                p.getAppearence().setRenderEmote(Native950QImpressingTheLocals.REST_BAS);
                p.setNextAnimation(new Animation(-1));
            }else {
                p.setNextAnimation(new Animation(SIT));
                if (render >= 0) {
                    p.getAppearence().setRenderEmote(render);
                    p.getAppearence().generateAppearenceData();
                }
            }
            return true;
        }
        @Override public boolean process(Player p) {
            if (!p.isResting() || p.isDead() || p.hasWalkSteps() || stan&&!Native950QImpressingTheLocals.restSelected(p)) return false;
            Native950AchievementRest.process(p, this, achievement);
            return true;
        }
        @Override public int processWithDelay(Player p) { return 0; }
        @Override public void stop(Player p) {
            p.setResting(false);
            if(stan){p.getAppearence().setRenderEmote(-1);p.setNextAnimation(new Animation(-1));}
            else {
                if (render >= 0) {
                    p.getAppearence().setRenderEmote(-1);
                    p.getAppearence().generateAppearenceData();
                }
                p.setNextAnimation(new Animation(STAND));
            }
        }
    }
}
