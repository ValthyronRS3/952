package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.player.CombatDefinitions;
import com.rs.game.player.Player;
import com.rs.game.player.content.Combat;
import com.rs.game.player.combat.PlayerCombat;
import com.rs.utils.Utils;

/**
 * Wilderness (and other) spider webs with a Slash option. Legacy {@code ObjectHandler.slashWeb}
 * already did this for 733 / 64729, but the native object path never claimed Slash
 * ("That object action is not available yet"). Same rules: a slash-style weapon or a knife (946),
 * a 50% cut, temporary open form {@code id + 1} for one minute.
 */
public final class Native950WildernessWebs {
    public static final int KNIFE = 946;
    /** Native950Interactions item-on-object mode (free of the occupied 1-185 band). */
    public static final int ITEM_ON_OBJECT_MODE = 186;
    static final int KNIFE_ANIMATION = 3747;
    static final long OPEN_MILLIS = 60000L;

    private Native950WildernessWebs() {}

    public static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || !p.isNative950() || o == null || option < 1 || option > 5) return false;
        return isSlashableWeb(o, option);
    }

    /** @return refusal message, or {@code null} once the slash attempt has started */
    public static String useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return "That object action is not available yet";
        return slash(p, o);
    }

    /** Knife (or any sharp item use) on a Slash web - same cut as the Slash option. */
    public static boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) {
        if (p == null || !p.isNative950() || o == null || itemId != KNIFE) return false;
        return isSlashableWeb(o, slashOption(o));
    }

    public static String useItemOnObject(Player p, WorldObject o, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId)) return "Nothing interesting happens.";
        return slash(p, o);
    }

    static String slash(Player p, WorldObject o) {
        boolean knife = false;
        if (!hasSlashWeapon(p)) {
            if (!p.getInventory().containsOneItem(KNIFE))
                return "You need something sharp to cut this with.";
            knife = true;
        }
        int anim = knife ? KNIFE_ANIMATION : PlayerCombat.getAttackAnimation(p, true);
        p.setNextAnimation(new Animation(anim));
        if (Utils.getRandom(1) == 0) {
            World.spawnObjectTemporary(new WorldObject(o.getId() + 1, o.getType(), o.getRotation(),
                    o.getX(), o.getY(), o.getPlane()), OPEN_MILLIS);
            p.sendMessage("You slash through the web!");
        } else {
            p.sendMessage("You fail to cut through the web.");
        }
        return null;
    }

    static boolean hasSlashWeapon(Player p) {
        int weapon = p.getEquipment().getWeaponId();
        if (weapon <= 0) return false;
        CombatDefinitions defs = p.getCombatDefinitions();
        return defs != null && defs.getStyle(false) == Combat.SLASH_STYLE;
    }

    static boolean isSlashableWeb(WorldObject o, int option) {
        if (option < 1) return false;
        if (o.getDefinitions() == null || o.getDefinitions().name == null) return false;
        if (!"Web".equalsIgnoreCase(o.getDefinitions().name)) return false;
        String[] options = o.getDefinitions().options;
        if (options == null || option > options.length) return false;
        String name = options[option - 1];
        return name != null && "Slash".equalsIgnoreCase(name);
    }

    static int slashOption(WorldObject o) {
        String[] options = o.getDefinitions() == null ? null : o.getDefinitions().options;
        if (options == null) return -1;
        for (int i = 0; i < options.length; i++)
            if (options[i] != null && "Slash".equalsIgnoreCase(options[i])) return i + 1;
        return -1;
    }
}
