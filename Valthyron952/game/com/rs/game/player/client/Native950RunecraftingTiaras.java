package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.Animation;
import com.rs.game.Graphics;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Tiara binding: a blank tiara plus the matching talisman used on the matching altar.
 *
 * RS3 wiki, Tiara / Runecrafting -> Tiaras: no Runecrafting level is required and the experience
 * runs from 25 (air) to 55 (soul). Every row here is read out of the 950 cache recipe params on the
 * tiara item rather than hard-coded: 2640 = 12 (Runecrafting), 2645 = level, 2655 = blank tiara
 * 5525, 2656 = talisman, 2665/2666 = 1 each, 2696 = 12, 2697 = experience x 10. The astral tiara
 * 9106 carries no recipe params in this cache and is therefore not bindable, which matches the wiki
 * (it is a Lunar Diplomacy reward, not a binding product).
 */
public final class Native950RunecraftingTiaras {
    public static final int BLANK_TIARA = 5525, RUNECRAFTING_CATEGORY = 12;
    private static List<Row> rows;
    private static Object store;

    private Native950RunecraftingTiaras() { }

    public static final class Row {
        public final int tiara, talisman, level;
        public final double xp;
        public final String name;
        Row(int tiara, int talisman, int level, double xp, String name) {
            this.tiara = tiara; this.talisman = talisman; this.level = level; this.xp = xp; this.name = name;
        }
    }

    /** Rows decoded from the cache, one per gateway that has a bindable tiara. */
    public static synchronized List<Row> rows() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (store == Cache.STORE && rows != null) return rows;
        store = Cache.STORE;
        List<Row> decoded = new ArrayList<>();
        for (Native950RunecraftingTravel.Gateway gateway : Native950RunecraftingTravel.Gateway.values()) {
            Row row = read(gateway.tiara);
            if (row != null && row.talisman == gateway.talisman) decoded.add(row);
        }
        rows = Collections.unmodifiableList(decoded);
        return rows;
    }

    private static Row read(int tiara) {
        if (Native950Runecrafting.verifiedItem(tiara) == null) return null;
        ItemDefinitions d = Native950CacheItems.definition(tiara);
        if (d == null || d.getCSOpcode(2640, 0) != RUNECRAFTING_CATEGORY || d.getCSOpcode(2696, 0) != RUNECRAFTING_CATEGORY) return null;
        int blank = d.getCSOpcode(2655, 0), talisman = d.getCSOpcode(2656, 0);
        int level = d.getCSOpcode(2645, 0), xp = d.getCSOpcode(2697, -1);
        if (blank != BLANK_TIARA || talisman <= 0 || level < 1 || xp < 0) return null;
        if (d.getCSOpcode(2665, 0) != 1 || d.getCSOpcode(2666, 0) != 1) return null;
        if (Native950Runecrafting.verifiedItem(talisman) == null || Native950Runecrafting.verifiedItem(BLANK_TIARA) == null) return null;
        return new Row(tiara, talisman, level, xp / 10.0, d.name);
    }

    public static Row row(int tiara) {
        for (Row row : rows()) if (row.tiara == tiara) return row;
        return null;
    }

    /** The tiara this altar binds, or null when the altar has no gateway/talisman of its own. */
    public static Row forAltar(Native950Runecrafting.Altar altar) {
        if (altar == null) return null;
        for (Native950RunecraftingTravel.Gateway gateway : Native950RunecraftingTravel.Gateway.values())
            if (gateway.name().equals(altar.name())) return row(gateway.tiara);
        return null;
    }

    /**
     * The tiara this altar object binds. The soul altar 109429 is not an ordinary Altar row - soul
     * runes are bound from charges at the charger, not from essence - but it still binds the soul
     * tiara, so it is resolved here as well.
     */
    public static Row forObject(WorldObject object) {
        Native950Runecrafting.Altar altar = Native950Runecrafting.definition(object);
        if (altar != null) return forAltar(altar);
        return Native950RunecraftingSoul.isAltar(object) ? row(Native950RunecraftingTravel.Gateway.SOUL.tiara) : null;
    }

    /** True when this backpack item starts a tiara binding at this altar. */
    public static boolean isBindingItem(Native950Runecrafting.Altar altar, int itemId) {
        Row row = forAltar(altar);
        return row != null && (itemId == BLANK_TIARA || itemId == row.talisman);
    }

    /** True when this backpack item starts a tiara binding at this altar object. */
    public static boolean isBindingItem(WorldObject object, int itemId) {
        Row row = forObject(object);
        return row != null && (itemId == BLANK_TIARA || itemId == row.talisman);
    }

    public static boolean bind(Player p, WorldObject object, int usedItemId) {
        Row row = forObject(object);
        if (p == null || !p.isNative950() || row == null || !isBindingItem(object, usedItemId)) return false;
        if (!Native950Runecrafting.stationary(p) || p.getNextWalkDirection() != -1 || p.hasTeleported()
                || !Native950Mining.current(object) || !Native950Mining.inReach(p, object)) return false;
        if (p.getSkills().getLevel(Skills.RUNECRAFTING) < row.level) {
            p.sendMessage("You need a Runecrafting level of " + row.level + " to bind this tiara."); return false;
        }
        if (!p.getInventory().containsItem(BLANK_TIARA, 1)) { p.sendMessage("You need a blank tiara to bind here."); return false; }
        if (!p.getInventory().containsItem(row.talisman, 1)) {
            p.sendMessage("You need a " + Native950Skilling.itemType(p, row.talisman).name.toLowerCase(Locale.ROOT)
                    + " to bind a tiara at this altar.");
            return false;
        }
        if(row.tiara==5535)return Native950AchievementEarthTiara.bind(p,object,row);
        if (!Native950Skilling.exchange(p, new Item[]{new Item(BLANK_TIARA, 1), new Item(row.talisman, 1)},
                new Item[]{new Item(row.tiara, 1)})) {
            p.sendMessage("Your backpack cannot hold the tiara."); return false;
        }
        p.getSkills().addXp(Skills.RUNECRAFTING, row.xp);
        if(row.tiara==5529)Native950AchievementEvents.mark(p,663,0);
        p.setNextAnimation(new Animation(791)); p.setNextGraphics(new Graphics(186, 0, 110));
        p.sendMessage("You bind the power of the altar into a " + row.name.toLowerCase(Locale.ROOT) + ".");
        return true;
    }

    public static List<Native950ItemCatalog.Entry> itemEntries() {
        List<Native950ItemCatalog.Entry> entries = new ArrayList<>();
        Native950ItemCatalog.Entry blank = Native950Runecrafting.verifiedItem(BLANK_TIARA);
        if (blank != null) entries.add(blank);
        for (Row row : rows()) {
            Native950ItemCatalog.Entry tiara = Native950Runecrafting.verifiedItem(row.tiara);
            if (tiara != null) entries.add(tiara);
        }
        return entries;
    }

    public static void verifyCacheBindings() {
        if (rows().size() != Native950RunecraftingTravel.Gateway.values().length)
            throw new IllegalStateException("950 tiara binding rows changed: " + rows().size());
        for (Row row : rows())
            if (row.level != 1 || row.xp < 25 || row.xp > 55)
                throw new IllegalStateException("950 tiara recipe out of range for " + row.tiara);
    }
}
