package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.packet.impl.ObjectHandler;

/**
 * The Cooks' Guild entrance, door 2712 at 3143,3443 (wall on the north edge of the outside tile).
 *
 * <p>RS3 wiki "Cooks' Guild": "To enter the guild, players need level 32 Cooking and must be wearing a chef's hat or sous
 * chef's toque. Members may also use a Cooking cape or max cape in place of these items. Members who have also completed
 * the hard Varrock achievements can also enter without any of the aforementioned items." The 16 January 2023 patch added
 * the inverted and master Cooking capes. Leaving is never refused. Lines from Transcript:Head chef.
 *
 * <p>The door swings open, the player alone is walked one tile through, and it shuts behind them two ticks later.
 */
public final class Native950CooksGuild {
    private Native950CooksGuild() { }

    static final int DOOR = 2712, HEAD_CHEF = 847, LEVEL = 32, VARROCK_HARD = 1056;
    static final WorldTile OUTSIDE = new WorldTile(3143, 3443, 0), INSIDE = new WorldTile(3143, 3444, 0);
    /** Two ticks: one for the step through the doorway, one to clear it before the door shuts. */
    static final long CLOSE_MILLIS = 1200L;

    static final int[] HATS = {1949, 25180, 34924}; // chef's hat, sous chef's toque, modified sous chef's toque
    static final int[] CAPES = {
            9801, 9802, 10658, 34284, 34285, 34635, 34636, 34637, 34638, // Cooking cape, (t), hooded and retro
            31288, 53788, 53815, 53844,                                   // Cooking master cape and the inverted capes
            20767, 32151, 53863, 53865};                                  // Max cape, hooded and master max capes

    static final String LEVEL_MESSAGE = "You need a Cooking level of 32 to enter the Chef's Guild.";
    static final String LEVEL_REFUSAL = "Sorry. Only the finest chefs are allowed in here. Get your Cooking level up to 32 and come back wearing a chef's hat.";
    static final String HAT_REFUSAL = "You can't come in here unless you're wearing a chef's hat, or something like that.";
    static final String EXPLORER = "A master explorer of Varrock! You are more than welcome in here, my friend!";

    private static boolean closed(WorldObject o) { return o.getX() == OUTSIDE.getX() && o.getY() == OUTSIDE.getY() && o.getRotation() == 1; }
    private static boolean open(WorldObject o) { return o.getX() == INSIDE.getX() && o.getY() == INSIDE.getY() && o.getRotation() == 2; }
    private static boolean door(WorldObject o) {
        return o != null && o.getId() == DOOR && o.getType() == 0 && o.getPlane() == 0 && (closed(o) || open(o));
    }

    /** Claims both leaves, so the generic handler never holds this door open for a minute. */
    public static boolean handlesObject(WorldObject o, int option) { return option == 1 && door(o); }

    static boolean wears(int id, int[] ids) { for (int i : ids) if (i == id) return true; return false; }

    /** Null when the player may enter, else the Head chef's refusal. */
    static String refusal(Player p) {
        if (p.getSkills().getLevel(Skills.COOKING) < LEVEL) return LEVEL_REFUSAL;
        if (wears(p.getEquipment().getHatId(), HATS) || wears(p.getEquipment().getCapeId(), CAPES) || explorer(p)) return null;
        return HAT_REFUSAL;
    }

    static boolean explorer(Player p) { return Native950Achievements.complete(p, VARROCK_HARD); }

    public static boolean useObject(Player p, WorldObject o, int option) {
        if (!handlesObject(o, option) || open(o) || !Native950Production.Recipe.ready(p) || !Native950Mining.current(o)) return false;
        boolean entering = p.matches(OUTSIDE);
        if (!entering && !p.matches(INSIDE)) return false;
        if (entering) {
            String refusal = refusal(p);
            if (refusal != null) {
                if (refusal == LEVEL_REFUSAL) p.sendMessage(LEVEL_MESSAGE);
                chef(p, refusal);
                return false;
            }
        }
        WorldTile to = entering ? INSIDE : OUTSIDE;
        if (!ObjectHandler.handleDoor(p, o, CLOSE_MILLIS)) return false;
        p.resetWalkSteps();
        p.setRouteEvent(null);
        if (!p.addWalkSteps(to.getX(), to.getY(), 1, true)) return false;
        if (entering) Native950LeaguesVarrock.cooks(p);
        if (entering && explorer(p)) {
            WorldTasksManager.schedule(new WorldTask() {
                @Override public void run() { if (p.isActive() && !p.hasFinished() && p.matches(INSIDE)) chef(p, EXPLORER); }
            }, 1);
        }
        return true;
    }

    private static void chef(Player p, final String line) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            @Override public void start() { sendNPCDialogue(HEAD_CHEF, NORMAL, line); }
            @Override public void run(int interfaceId, int componentId) { end(); }
            @Override public void finish() { }
        });
    }
}
