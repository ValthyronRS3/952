package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * SKILLS11P2 necromancy: the Underworld Grimoire's teleports and bone collection ({{Underworld Grimoire}} task reward
 * template, [[Underworld Grimoire]], [[Focus storage]]; fetched 29 Sep 2026). The disturbance-XP / necroplasm / Lupe parts
 * live in {@link Native950NecromancyRitualGear} and {@link Native950NecromancyLupe}.
 * <ul>
 *   <li>Teleports (the cache's worn options 528-531 "Um Smithy", "Um Ritual Site", "Ungael Ritual Site", "Lupe", and the
 *       backpack "Operate"): G1 "Free teleport to the Um smithy (10 per day)"; G2 "Unlimited teleports to the Um smithy",
 *       "10 free daily teleports to the Um and Ungael ritual sites (shared between both locations)"; G3 "Unlimited
 *       teleports to the Um and Ungael ritual sites"; G4 "Daily teleport to Lupe (hard reset)". Daily = 00:00 UTC.</li>
 *   <li>Bone collection (worn, "toggleable"): G1 bones and big bones; G2 baby dragon and wyvern bones; G3 dragon,
 *       dagannoth, airut, ourg (General Graardor), hardened dragon and dragonkin bones; G4 dinosaur, frost dragon and
 *       reinforced dragon bones are "sent to the focus storage". "The Underworld Grimoire takes priority over the
 *       bonecrusher"; with the storage full the bonecrusher still triggers (update 21 Aug 2023).</li>
 * </ul>
 * APPROX (wiki silent): the collection toggle is offered in the grimoire's Operate menu (the retail toggle is a setting
 * this server does not bind); landing tiles next to each destination (the landing search picks a free tile).
 */
public final class Native950NecromancyGrimoire {
    private Native950NecromancyGrimoire() { }

    public static final int[] GRIMOIRES = Native950NecromancyLupe.GRIMOIRES;
    public static final String SMITHY = "Um Smithy", UM_SITE = "Um Ritual Site", UNGAEL_SITE = "Ungael Ritual Site", LUPE = "Lupe";
    public static final int DAILY_SMITHY = 10, DAILY_SITES = 10;
    static final WorldTile SMITHY_TILE = new WorldTile(1146, 1806, 1), UM_SITE_TILE = new WorldTile(1038, 1773, 1),
            UNGAEL_SITE_TILE = new WorldTile(5796, 6452, 2), LUPE_TILE = new WorldTile(1096, 1796, 1);
    /** Bone ids per grimoire tier (dumps/items.txt names; Ourg bones = 14793, the General Graardor ones). */
    static final int[][] BONES = {
            {526, 532},
            {534, 6812},
            {536, 6729, 30209, 14793, 35008, 51858},
            {48075, 18830, 35010}};

    static int tier(int itemId) { for (int i = 0; i < GRIMOIRES.length; i++) if (GRIMOIRES[i] == itemId) return i + 1; return 0; }
    static int wornTier(Player p) {
        Item pocket = p == null || p.getEquipment() == null ? null : p.getEquipment().getItem(Equipment.SLOT_POCKET);
        return pocket == null ? 0 : tier(pocket.getId());
    }

    // ------------------------------------------------------------------ bone collection

    public static boolean collecting(Player p) { return (Native950NecromancyStorage.grimoire(p).grimoireFlags & 1) == 0; }
    static void toggle(Player p) {
        Native950NecromancyStorage.Progress g = Native950NecromancyStorage.grimoire(p);
        g.grimoireFlags ^= 1;
        Native950NecromancyStorage.saveGrimoire(p, g);
        p.sendMessage("Your Underworld Grimoire will " + (collecting(p) ? "now" : "no longer") + " send dropped bones to your focus storage.");
    }

    static int unnoted(int id) {
        ItemDefinitions d;
        try { d = Native950CacheItems.definition(id); } catch (IllegalStateException noCache) { return id; }
        return d != null && d.certTemplateId != -1 && d.certId > 0 ? d.certId : id;
    }
    public static boolean collects(int tier, int itemId) {
        int base = unnoted(itemId);
        for (int t = 0; t < tier && t < BONES.length; t++) for (int id : BONES[t]) if (id == base) return true;
        return false;
    }

    /** Loot hook (before the bonecrusher): a worn grimoire sends its bones to the focus storage while there is room. */
    public static boolean storeBones(Player owner, Item drop) {
        if (owner == null || drop == null || !owner.isNative950()) return false;
        int tier = wornTier(owner);
        if (tier == 0 || !collecting(owner) || !collects(tier, drop.getId())) return false;
        return Native950NecromancyStorage.storeDirect(owner, unnoted(drop.getId()), drop.getAmount());
    }

    // ------------------------------------------------------------------ teleports

    static List<String> destinations(int tier) {
        List<String> out = new ArrayList<String>();
        if (tier >= 1) out.add(SMITHY);
        if (tier >= 2) { out.add(UM_SITE); out.add(UNGAEL_SITE); }
        if (tier >= 4) out.add(LUPE);
        return out;
    }

    static long today() { return Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, Native950Dnd.now()); }

    /** Charges and teleports; null on success, else the refusal. */
    public static String teleport(Player p, int tier, String destination) {
        if (p == null || tier < 1 || !destinations(tier).contains(destination)) return "Your grimoire cannot take you there.";
        Native950NecromancyStorage.Progress g = Native950NecromancyStorage.grimoire(p);
        long day = today();
        if (g.teleportDay != day) { g.teleportDay = day; g.smithyTeleports = 0; g.siteTeleports = 0; }
        WorldTile to;
        if (SMITHY.equals(destination)) {
            if (tier == 1 && g.smithyTeleports >= DAILY_SMITHY) return "You have used all 10 of today's teleports to the Um smithy.";
            to = SMITHY_TILE;
        } else if (UM_SITE.equals(destination) || UNGAEL_SITE.equals(destination)) {
            if (tier == 2 && g.siteTeleports >= DAILY_SITES) return "You have used all 10 of today's teleports to the ritual sites.";
            to = UM_SITE.equals(destination) ? UM_SITE_TILE : UNGAEL_SITE_TILE;
        } else {
            if (g.lupeTeleportDay == day) return "You have already teleported to Lupe today.";
            to = LUPE_TILE;
        }
        String name = SMITHY.equals(destination) ? "the Um smithy" : UM_SITE.equals(destination) ? "the Um ritual site"
                : UNGAEL_SITE.equals(destination) ? "the Ungael ritual site" : "Lupe";
        if (!Native950ArchaeologyTravel.teleport(p, to, name)) return "";
        if (SMITHY.equals(destination) && tier == 1) g.smithyTeleports++;
        else if (!SMITHY.equals(destination) && !LUPE.equals(destination) && tier == 2) g.siteTeleports++;
        else if (LUPE.equals(destination)) g.lupeTeleportDay = day;
        Native950NecromancyStorage.saveGrimoire(p, g);
        return null;
    }

    public static boolean handlesItem(int itemId, String option) { return tier(itemId) > 0 && "Operate".equalsIgnoreCase(option); }
    public static boolean handlesWorn(int itemId, String option) {
        int tier = tier(itemId);
        return tier > 0 && option != null && destinations(tier).contains(option);
    }
    public static void worn(Player p, int itemId, String option) {
        String refusal = teleport(p, tier(itemId), option);
        if (refusal != null && !refusal.isEmpty()) p.sendMessage(refusal);
    }

    /** Backpack "Operate": the tier's destinations plus the bone-collection toggle. */
    public static boolean operate(final Player p, int itemId) {
        final int tier = tier(itemId);
        Native950ProductionMenu menu = p.getInterfaceManager().getNative950ProductionMenu();
        if (tier == 0 || menu == null) return false;
        List<Native950ProductionMenu.Choice> list = new ArrayList<Native950ProductionMenu.Choice>();
        for (final String d : destinations(tier))
            list.add(new Native950ProductionMenu.Choice("Teleport: " + d, new Runnable() { public void run() { worn(p, GRIMOIRES[tier - 1], d); } }));
        list.add(new Native950ProductionMenu.Choice((collecting(p) ? "Stop" : "Start") + " sending dropped bones to the focus storage",
                new Runnable() { public void run() { toggle(p); } }));
        menu.openChoices("Underworld Grimoire " + tier, list);
        return true;
    }
}
