package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import java.util.*;

/**
 * SKILLS15 divination: memory shard products. RS3 wiki "Memory shard" (fetched 4 Oct 2026): "They can be woven into divine
 * energy products, provided that the player has the Divination level required to create the product originally"; the wiki
 * recipe Bucket lists 25 shard recipes, every one "ticks": "4" (temp/skills15/wiki/bucket_recipe_divination_20261004.json).
 * <p>Cache (CACHE-PROVEN): the shard's backpack option is "Open"; enum 12063 is the native Make-X category of its 25 product
 * cards 39490-39513 and 51487, and each card's params carry the level (2645), XP x10 (2697), the shard cost (2655 = 39488,
 * 2665 = amount) and the real product (2989), e.g. 39498 "Sign of death": level 79, 16 XP, 30 shards -> 31322. All 25 match
 * the wiki table (sign of respite I 8 / 1 shard / 2 XP ... sign of the porter VII 99 / 50 shards / 30 XP).
 * The selection opens the paired Make-X window 1370/1371 on category 12063 (production-ui-catalog-950.properties).
 */
public final class Native950DivinationShards {
    static final int SHARD = 39488, CATEGORY = 12063, TICKS = 4;
    private static Object cachedStore;
    private static List<Native950Production.Recipe> cached;
    private Native950DivinationShards() { }

    public static boolean handles(int id, String option) { return id == SHARD && "Open".equalsIgnoreCase(option); }

    /** The 25 shard recipes in the cache's own card order (enum 12063). */
    static synchronized List<Native950Production.Recipe> recipes() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) return Collections.emptyList();
        if (cachedStore == Cache.STORE && cached != null) return cached;
        if (!"Memory shard".equals(ItemDefinitions.getItemDefinitions(SHARD).name) || !"Open".equals(ItemDefinitions.getItemDefinitions(SHARD).inventoryOptions[0]))
            throw new IllegalStateException("Changed memory shard " + SHARD);
        RS3ClientScriptMap cards = RS3ClientScriptMap.getMap(CATEGORY);
        if (cards == null || cards.getSize() != 25) throw new IllegalStateException("Changed memory shard category " + CATEGORY);
        List<Native950Production.Recipe> list = new ArrayList<>();
        for (int i = 0; i < cards.getSize(); i++) {
            int card = cards.getIntValue(i);
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(card);
            int level = d.getCSOpcode(2645, 0), xp10 = d.getCSOpcode(2697, -1), input = d.getCSOpcode(2655, 0), amount = d.getCSOpcode(2665, 0), product = d.getCSOpcode(2989, -1);
            ItemDefinitions real = product < 1 ? null : ItemDefinitions.getItemDefinitions(product);
            if (d.getCSOpcode(2640, -1) != Skills.DIVINATION + 1 || input != SHARD || amount < 1 || amount > 50 || level < 1 || level > 99 || xp10 < 1
                    || real == null || real.name == null || !real.name.startsWith(d.name.replaceAll(" I$", "")) )
                throw new IllegalStateException("Changed memory shard card " + card);
            list.add(new Native950Production.Recipe("Weave", Skills.DIVINATION, level, xp10 / 10.0, Native950DivinationProducts.WEAVE_ANIMATION, TICKS,
                    new Item[]{new Item(SHARD, amount)}, new Item[]{new Item(product, 1)}));
        }
        cached = Collections.unmodifiableList(list); cachedStore = Cache.STORE;
        return cached;
    }

    /** "Open" on a memory shard: every product the shards can make, offered through the native Make-X window. */
    public static List<Native950ProductionMenu.Choice> choices(Player p, int slot) {
        if (!Native950Divination.weaveReady(p) || slot < 0 || slot >= 28) return Collections.emptyList();
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != SHARD) return Collections.emptyList();
        List<Native950ProductionMenu.Choice> choices = new ArrayList<>();
        for (Native950Production.Recipe recipe : recipes()) {
            final Native950Production.Recipe row = recipe;
            int product = recipe.produced()[0].getId();
            choices.add(new Native950ProductionMenu.Choice(Native950Production.name(product) + " (level " + recipe.level + ")", recipe,
                    (java.util.function.IntConsumer) batches -> p.getActionManager().setAction(new Native950DivinationWeaving(row, batches))));
        }
        return choices;
    }
}
