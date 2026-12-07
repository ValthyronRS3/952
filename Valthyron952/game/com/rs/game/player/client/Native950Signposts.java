package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.player.Player;

import java.util.regex.Pattern;

/**
 * Round 7 stream {@code reach}: the arms of RuneScape's direction signposts.
 *
 * <p>The live session of 22 September clicked object 69787 at 3236,3223 option 1 and was told "That
 * object action is not available yet". 69787 is one arm of the Lumbridge crossroads signpost: the 950
 * cache names the arm after its destination ("Lumbridge Castle") and gives it a single option whose
 * label is the compass direction ("South-west:"), so the client's menu reads "South-west: Lumbridge
 * Castle" (RuneScape Wiki, Signpost: "Signposts ... give directions to certain places"; the page's
 * gallery shows exactly these right-click options). The neighbouring ids 69780-69799 are the other
 * arms ("Draynor", "Al Kharid", "Varrock", "Graveyard and swamp" ...).</p>
 *
 * <p>The direction is delivered by the menu entry itself. Neither the wiki page nor a transcript
 * documents any server response to choosing it, so none is invented: the player walks to the signpost
 * and faces it, which is what any reachable scenery option does, and the server logs what was read.
 * The option is claimed by its label (a compass direction followed by a colon) rather than by id, so
 * every direction arm in the cache behaves the same.</p>
 */
public final class Native950Signposts {
    private Native950Signposts() { }

    private static final Pattern DIRECTION =
            Pattern.compile("(North|South|East|West|North-east|North-west|South-east|South-west):");

    private static String label(WorldObject object, int option) {
        try {
            String[] ops = object == null || object.getDefinitions() == null ? null : object.getDefinitions().options;
            return ops == null || option < 1 || option > ops.length ? null : ops[option - 1];
        } catch (RuntimeException unavailable) { return null; }
    }

    /** True for a signpost arm's direction option. */
    public static boolean accepts(WorldObject object, int option) {
        return direction(label(object, option));
    }

    /** A compass direction followed by a colon ("South-west:"), the label a signpost arm carries. */
    static boolean direction(String label) {
        return label != null && DIRECTION.matcher(label).matches();
    }

    /** After the approach: face the sign; the menu entry already told the player where the arm points. */
    public static void read(Player player, WorldObject object, int option) {
        if (player == null || !accepts(object, option)) return;
        player.faceObject(object);
        System.out.println("[Valthyron952] Signpost read by player " + player.getIndex() + ": " + label(object, option) + " "
                + object.getDefinitions().name + " (object " + object.getId() + " at " + object.getX() + "," + object.getY() + ")");
    }
}
