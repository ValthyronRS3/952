package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SKILLS11P2 magic: three more current Lunar spells (RuneScape Wiki, read 29 Sep 2026; the cache stores no XP on these rows,
 * so the infobox {@code exp} is used - Native950LunarSpells.WIKI_XP carries Fire Urn; the other two are here):
 * <ul>
 *   <li><i>Hunter Kit (spell)</i> (71; 2 earth 2 astral; 70 XP; Dream Mentor): "produces a hunter kit in the player's
 *       inventory"; "Each cast takes 4 ticks". Hunter kit = item 11159 (dumps/items.txt "Hunter kit").</li>
 *   <li><i>Fire Urn</i> (82; 5 water 5 earth 10 fire 1 astral; 86 XP per urn): "fires any unfired decorated, exquisite, and
 *       infernal urns in the backpack. Each urn fired will consume a set of the runes"; "requires the Crafting level
 *       equivalent to the type of the urns fired, and grants the relevant Crafting experience"; "the spell takes 1 tick per
 *       urn". The urn rows are the Crafting module's own pottery-oven "Fire" recipes (level, XP, product) whose input is a
 *       Decorated / Exquisite / Infernal "urn (unfired)".</li>
 *   <li><i>Repair Rune Pouch</i> (75; 1 cosmic 1 astral 1 law; 75 XP): "The target Runecrafting pouch is repaired"; "can only
 *       be cast on giant, large, or medium pouches"; "if cast on a pouch that is not degraded, nothing will happen and a
 *       message 'This pouch isn't degraded' will appear". The 400% durability it also grants is NOT modelled: the
 *       Runecrafting module's saved pouch state caps uses at the pouch's own count (listed in the report).</li>
 * </ul>
 */
public final class Native950LunarExtras {
    private Native950LunarExtras() { }
    public static final int HUNTER_KIT_ITEM = 11159, HUNTER_KIT_TICKS = 4, FIRE_URN_TICKS = 1;
    public static final double HUNTER_KIT_XP = 70D, REPAIR_POUCH_XP = 75D;

    static boolean hunterKit(Player p, Native950Magic.Spell spell) {
        String gate = Native950HousingPortals.questRefusal(p, "Dream Mentor");
        if (gate != null) { p.sendMessage(gate); return false; }
        if (!Native950LunarSpells.pay(p, spell, new Item[0], new Item[] {new Item(HUNTER_KIT_ITEM, 1)})) return false;
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, HUNTER_KIT_XP);
        p.getActionManager().setActionDelay(HUNTER_KIT_TICKS);
        Native950MagicBooks.spellCast(p, spell);
        return true;
    }

    /** The unfired Decorated / Exquisite / Infernal urns the Crafting module fires in a pottery oven. */
    static List<Native950LunarSpells.Row> urnRows() {
        List<Native950LunarSpells.Row> rows = new ArrayList<Native950LunarSpells.Row>();
        for (Native950Production.Recipe r : Native950Crafting.recipes()) {
            if (r.consumed().length != 1 || r.produced().length != 1) continue;
            String in = name(r.consumed()[0].getId());
            if (!in.endsWith("urn (unfired)")) continue;
            if (!(in.startsWith("decorated ") || in.startsWith("exquisite ") || in.startsWith("infernal urn"))) continue;
            rows.add(new Native950LunarSpells.Row(r.consumed()[0].getId(), r.produced()[0].getId(), r.level, r.xp));
        }
        return rows;
    }
    private static String name(int id) {
        try { String n = Native950CacheItems.definition(id).getName(); return n == null ? "" : n.toLowerCase(Locale.ROOT); }
        catch (RuntimeException unreadable) { return ""; }
    }
    static boolean fireUrn(Player p, Native950Magic.Spell spell) {
        return Native950LunarSpells.loop(p, spell, urnRows(), FIRE_URN_TICKS, Skills.CRAFTING, -1, 1, "You have no unfired urns to fire.");
    }

    /** Repair Rune Pouch on one backpack pouch (Native950SpellTargets item target). */
    static boolean repairPouch(Player p, Native950Magic.Spell spell, int slot) {
        Item item = p.getInventory().getItem(slot);
        Native950RunecraftingPouches.Pouch pouch = item == null ? null : Native950RunecraftingPouches.pouch(item.getId());
        if (pouch == null || !(pouch == Native950RunecraftingPouches.Pouch.MEDIUM || pouch == Native950RunecraftingPouches.Pouch.LARGE
                || pouch == Native950RunecraftingPouches.Pouch.GIANT)) {
            p.sendMessage("You can only cast Repair Rune Pouch on a medium, large or giant pouch."); return false; // APPROX (wiki silent): text
        }
        if (!Native950RunecraftingPouches.needsRepair(p, pouch)) { p.sendMessage("This pouch isn't degraded."); return false; }
        Item[] runes = Native950Magic.cost(p, spell);
        if (runes == null) { p.sendMessage("You do not have the runes to cast " + spell.name + ": " + Native950Magic.billOf(spell) + "."); return false; }
        if (item.getId() == pouch.degradedId && pouch.degradedId != pouch.id
                && !Native950Skilling.exchangeSlot(p, slot, pouch.degradedId, 1, new Item[] {new Item(pouch.id, 1)})) {
            p.sendMessage("Your pouch could not be repaired."); return false;
        }
        if (runes.length > 0 && !Native950Skilling.exchange(p, runes, new Item[0]))
            throw new IllegalStateException("Repair Rune Pouch runes vanished between the check and the payment");
        Native950Ingenuity.consume(p);
        Native950RunecraftingPouches.state(p)[pouch.ordinal() * Native950RunecraftingPouches.FIELDS + 2] = pouch.uses;
        effects(p, spell);
        p.getSkills().addXp(Skills.MAGIC, REPAIR_POUCH_XP);
        Native950MagicBooks.spellCast(p, spell);
        p.sendMessage("Your " + pouch.name.toLowerCase(Locale.ROOT) + " is as good as new."); // APPROX (wiki silent)
        return true;
    }

    private static void effects(Player p, Native950Magic.Spell spell) {
        if (spell.animation >= 0) p.setNextAnimation(new Animation(spell.animation));
        if (spell.graphic >= 0 && Native950PlayerEffects.isVerifiedGraphic(spell.graphic)) p.setNextGraphics(new Graphics(spell.graphic));
    }
}
