package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11P2 necromancy: the Raising Rituals items ([[Rituals#Beneficial ritual items]], fetched 29 Sep 2026). They are
 * Treasure Hunter rewards, current content, with their own cache records and options:
 * <ul>
 *   <li>[[Token of the lost]] 57059 (stackable, "Inspect"): "Upon starting of a ritual with a token in the backpack, the
 *       token is consumed to prevent all glyphs and light sources from degrading."</li>
 *   <li>[[Imp soul in a box]] 57064 (stackable, "Negotiate"): "The imp can be negotiated with to select an alteration glyph
 *       which will be applied during the next ritual started with the item in the player's backpack. Upon beginning the
 *       ritual with a glyph selected, one imp soul in a box is consumed ... and its chosen glyph cannot be modified until the
 *       ritual is completed." APPROX (wiki silent): the imp offers the glyphs the player's base level allows, like the cape.</li>
 *   <li>[[Unfinished business]] 57065 sealed ("Open") -&gt; 57066 ("Read") -&gt; [[Finished business]] 57067 ("Gaze into"):
 *       "Reading the opened unfinished business gives the last request of a necromancer by performing 4-8 rituals. In the
 *       request a random type of rituals will also be preferred (Communion, Ectoplasm, Ensoul, Essence, Miscellaneous,
 *       Necroplasm). ... Each non-preferred ritual completed contributes the experience it gives at the Um ritual site,
 *       regardless of which ritual site was used, while preferred rituals contribute twice this amount." APPROX: one
 *       request is tracked per player (a second opened copy waits for the first to finish).</li>
 * </ul>
 */
public final class Native950NecromancyRitualExtras {
    private Native950NecromancyRitualExtras() { }

    public static final int TOKEN_OF_THE_LOST = 57059, IMP_SOUL_IN_A_BOX = 57064;
    public static final int UNFINISHED_SEALED = 57065, UNFINISHED = 57066, FINISHED = 57067;
    public static final String[] TYPES = {"Communion", "Ectoplasm", "Ensoul", "Essence", "Miscellaneous", "Necroplasm"};
    static final int[] ITEMS = {TOKEN_OF_THE_LOST, IMP_SOUL_IN_A_BOX, UNFINISHED_SEALED, UNFINISHED, FINISHED, Native950NecromancyRitualGear.MODIFIED_MASK};
    /** Test seam: returns 0..n-1. */
    static IntUnaryOperator rolls = com.rs.utils.Utils::random;

    /** The wiki's ritual type of a row, by the ritual's name (Rituals: ritual list headings). */
    public static int type(Native950Rituals.Ritual r) {
        String n = r.name.toLowerCase(Locale.ROOT);
        if (n.contains("communion")) return 0;
        if (n.contains("ectoplasm")) return 1;
        if (n.contains("ensoul")) return 2;
        if (n.contains("essence")) return 3;
        if (n.contains("necroplasm")) return 5;
        return 4;
    }

    // ------------------------------------------------------------------ token of the lost

    /** At ritual start: consumes one token from the backpack; true when the site is spared degradation. */
    static boolean consumeToken(Player p) {
        if (!p.getInventory().containsItem(TOKEN_OF_THE_LOST, 1)) return false;
        if (!Native950Skilling.exchange(p, new Item[]{new Item(TOKEN_OF_THE_LOST, 1)}, new Item[0])) return false;
        p.sendMessage("Your token of the lost is consumed; your glyphs and light sources will not degrade this ritual.");
        return true;
    }

    // ------------------------------------------------------------------ pumpkin masks

    public static final int PUMPKIN_MASK = 55972, ENSOULED_PUMPKIN_MASK = 55973;
    /**
     * [[Pumpkin mask]]: "When worn by non-ironmen players, it prevents light sources on tier 1 and 2 light source spots from
     * degrading ... at the Um ritual site or the Ungael ritual site" ("The tiers refer to the spots on the ritual site, not
     * the level of candle"); [[Ensouled pumpkin mask]]: "prevents all ritual light sources from degrading". Spot tiers:
     * 4 spots at tier 1, 6 at tier 2, 10 at tier 3 (Rituals#Ritual sites), filled in that order.
     */
    static int protectedLightSpots(Player p) {
        if (p == null || p.isIronMan() || p.isHCIronMan()) return 0;
        Item hat = p.getEquipment().getItem(com.rs.game.player.Equipment.SLOT_HAT);
        if (hat == null) return 0;
        if (hat.getId() == ENSOULED_PUMPKIN_MASK) return Native950Rituals.LIGHT_SPOTS[3];
        if (hat.getId() == PUMPKIN_MASK) return Native950Rituals.LIGHT_SPOTS[2];
        return 0;
    }

    // ------------------------------------------------------------------ modified ritualist's mask

    public static final int MODIFIED_MASK = Native950NecromancyRitualGear.MODIFIED_MASK;
    /**
     * [[Modified ritualist's mask]] "Spawn moth" (backpack option 4 / worn option 531): "Once per day, you can spawn one
     * deathshead moth. This cannot be done in an instanced area." [[Deathshead moth]]: it "can go beyond the 120 catch
     * limit as well as the limit for the player's level. However, the experience per catch will still be capped at 2,640"
     * (Native950NecromancyMoth.experience). The removed "Receive items" option (Dailyscape Overhaul, 16 March 2026) is not built.
     */
    public static String spawnMaskMoth(Player p) {
        if (Native950Instances.inside(p)) return "You cannot spawn a deathshead moth in an instanced area.";
        long day = Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, Native950Dnd.now());
        Native950NecromancyStorage.Progress g = Native950NecromancyStorage.grimoire(p);
        if (g.maskMothDay == day) return "You have already spawned a deathshead moth today.";
        if (Native950NecromancyMoth.state(p).moth != null) return "Your deathshead moth is already fluttering nearby.";
        if (Native950NecromancyMoth.spawn(p, new com.rs.game.WorldTile(p.getX() + 1, p.getY(), p.getPlane())) == null) return "There is no room for a moth here.";
        g.maskMothDay = day;
        Native950NecromancyStorage.saveGrimoire(p, g);
        return null;
    }

    // ------------------------------------------------------------------ imp soul in a box

    /** The glyph a carried imp would apply to the next ritual (before start), or null. */
    static Native950NecromancyAssets.Component pendingImp(Player p) {
        if (!p.getInventory().containsItem(IMP_SOUL_IN_A_BOX, 1)) return null;
        return Native950NecromancyCape.alterationGlyph(Native950NecromancyStorage.impGlyph(p));
    }

    /** One effect key of an imp glyph record (0 = none). */
    static double effect(int record, String key) {
        Native950NecromancyAssets.Component c = Native950NecromancyCape.alterationGlyph(record);
        if (c == null || c.effect == null) return 0.0D;
        double total = 0.0D;
        for (String part : c.effect.split(",")) {
            part = part.trim();
            if (part.startsWith(key)) total += Math.abs(Integer.parseInt(part.substring(key.length()).replace("+", "")));
        }
        return total;
    }

    /** At ritual start (after the channel is running): consumes one imp; returns its glyph record, 0 for none. */
    static int consumeImp(Player p) {
        Native950NecromancyAssets.Component c = pendingImp(p);
        if (c == null) return 0;
        if (!Native950Skilling.exchange(p, new Item[]{new Item(IMP_SOUL_IN_A_BOX, 1)}, new Item[0])) return 0;
        p.sendMessage("The imp soul applies " + c.name + " to this ritual.");
        return c.record;
    }

    static boolean negotiate(final Player p) {
        if (Native950Rituals.channelling(p) && Native950Rituals.impGlyph(p) != 0) {
            p.sendMessage("The imp's glyph cannot be changed until your ritual is complete."); return true;
        }
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (menu == null) return false;
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        int base = Native950NecromancyCape.baseLevel(p);
        for (final Native950NecromancyAssets.Component c : Native950NecromancyCape.alterationGlyphs()) {
            if (c.level > base) continue;
            list.add(new Native950ProductionMenu.Choice(c.name + " (level " + c.level + ")", new Runnable() {
                public void run() { chooseImp(p, c.record); }
            }));
        }
        if (list.isEmpty()) { p.sendMessage("The imp has no glyph your Necromancy level can use."); return true; }
        menu.openChoices("Imp soul in a box", list);
        return true;
    }

    public static String chooseImp(Player p, int record) {
        Native950NecromancyAssets.Component c = Native950NecromancyCape.alterationGlyph(record);
        if (c == null) return "That is not an alteration glyph.";
        if (c.level > Native950NecromancyCape.baseLevel(p)) return "You need level " + c.level + " Necromancy for " + c.name + ".";
        Native950NecromancyStorage.setImpGlyph(p, record);
        p.sendMessage("The imp agrees to provide " + c.name + " for your next ritual.");
        return null;
    }

    // ------------------------------------------------------------------ unfinished business

    static boolean open(Player p) {
        if (!Native950Skilling.exchange(p, new Item[]{new Item(UNFINISHED_SEALED, 1)}, new Item[]{new Item(UNFINISHED, 1)})) {
            p.sendMessage("You need a free backpack space to open the unfinished business."); return false;
        }
        p.sendMessage("You break the seal on the unfinished business.");
        return true;
    }

    static boolean read(Player p) {
        int[] b = Native950NecromancyStorage.business(p);
        if (b[0] == 0) {
            int target = 4 + rolls.applyAsInt(5), preferred = rolls.applyAsInt(TYPES.length);
            Native950NecromancyStorage.setBusiness(p, target, 0, preferred, 0.0D);
            b = new int[]{target, 0, preferred};
        }
        p.sendMessage("A necromancer's last request: perform " + b[0] + " rituals, preferably " + TYPES[b[2]].toLowerCase(Locale.ROOT)
                + " rituals. (" + b[1] + "/" + b[0] + " done)");
        return true;
    }

    /** After a completed ritual: counts it for a read request while the opened unfinished business is carried. */
    static void afterRitual(Player p, Native950Rituals.Ritual ritual) {
        if (!p.getInventory().containsItem(UNFINISHED, 1)) return;
        int[] b = Native950NecromancyStorage.business(p);
        if (b[0] == 0 || b[1] >= b[0]) return;
        double xp = Native950NecromancyStorage.businessXp(p) + ritual.xp * (type(ritual) == b[2] ? 2 : 1);
        int done = b[1] + 1;
        if (done >= b[0]) {
            if (!Native950Skilling.exchange(p, new Item[]{new Item(UNFINISHED, 1)}, new Item[]{new Item(FINISHED, 1)})) return;
            Native950NecromancyStorage.setBusiness(p, b[0], done, b[2], xp);
            p.sendMessage("The necromancer's last request is fulfilled: your unfinished business is finished.");
            return;
        }
        Native950NecromancyStorage.setBusiness(p, b[0], done, b[2], xp);
    }

    static boolean gaze(Player p) {
        double xp = Native950NecromancyStorage.businessXp(p);
        if (!Native950Skilling.exchange(p, new Item[]{new Item(FINISHED, 1)}, new Item[0])) return false;
        Native950NecromancyStorage.setBusiness(p, 0, 0, 0, 0.0D);
        if (xp > 0) p.getSkills().addXp(Skills.NECROMANCY, xp);
        p.sendMessage("You gaze into the finished business and learn from it.");
        return true;
    }

    // ------------------------------------------------------------------ item options (routed by the sys:necromancy module)

    static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        switch (id) {
            case TOKEN_OF_THE_LOST: return "Inspect".equalsIgnoreCase(option);
            case IMP_SOUL_IN_A_BOX: return "Negotiate".equalsIgnoreCase(option);
            case UNFINISHED_SEALED: return "Open".equalsIgnoreCase(option);
            case UNFINISHED: return "Read".equalsIgnoreCase(option);
            case FINISHED: return "Gaze into".equalsIgnoreCase(option);
            case MODIFIED_MASK: return "Spawn moth".equalsIgnoreCase(option);
            default: return false;
        }
    }
    static void use(Player p, int id) {
        switch (id) {
            case TOKEN_OF_THE_LOST: p.sendMessage("Carry a token when you start a ritual: it is consumed and nothing on the site degrades."); break;
            case IMP_SOUL_IN_A_BOX: negotiate(p); break;
            case UNFINISHED_SEALED: open(p); break;
            case UNFINISHED: read(p); break;
            case FINISHED: gaze(p); break;
            case MODIFIED_MASK: { String r = spawnMaskMoth(p); if (r != null) p.sendMessage(r); break; }
            default: break;
        }
    }
}
