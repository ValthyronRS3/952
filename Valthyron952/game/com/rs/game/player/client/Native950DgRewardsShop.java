package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.npc.NPC;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Daemonheim physical rewards retain exact transactions; the native1594 UI owns selection and confirmation. */
final class Native950DgRewardsShop {
    private Native950DgRewardsShop() { }
    static final int MARMAROS = 9711, WARPED_STONE = 61427;
    /** Warped gorajan trailblazer head, body, legs, hands, feet and the combined outfit (cache names verified). */
    static final int[] WARPED_GORAJAN = {38541, 38542, 38543, 38544, 38545};
    static final int WARPED_GORAJAN_OUTFIT = 40611;

    /**
     * Daemonheim Rewards: "Owning the warped gorajan trailblazer outfit provides a 7% discount in the shop"; the outfit
     * "does not need to be worn" (Warped gorajan trailblazer outfit). Owned means the combined outfit, or all five pieces,
     * anywhere (worn, backpack, bank). The discounted price is rounded down.
     */
    static boolean warpedDiscount(Player p) {
        if (Native950QuestExchange.owns(p, WARPED_GORAJAN_OUTFIT)) return true;
        for (int id : WARPED_GORAJAN) if (!Native950QuestExchange.owns(p, id)) return false;
        return true;
    }
    static int price(Player p, Reward r) { return warpedDiscount(p) ? (int) ((long) r.cost * 93 / 100) : r.cost; }

    static final class Reward {
        final String category, name; final int item, cost, quantity, extra, stones; final boolean members, unique;
        final int[][] requirements;
        Reward(String[] c) {
            category = c[0]; name = c[1]; item = Integer.parseInt(c[2]); cost = Integer.parseInt(c[3]); quantity = Integer.parseInt(c[4]);
            members = "y".equals(c[5]); unique = "y".equals(c[6]); extra = Integer.parseInt(c[8]); stones = Integer.parseInt(c[9]);
            List<int[]> reqs = new ArrayList<int[]>();
            if (!"-".equals(c[7])) for (String r : c[7].split(",")) {
                String[] kv = r.split(":");
                int skill = skill(kv[0]);
                if (skill < 0) throw new IllegalStateException("Unknown skill in Daemonheim rewards: " + kv[0]);
                reqs.add(new int[]{skill, Integer.parseInt(kv[1])});
            }
            requirements = reqs.toArray(new int[0][]);
        }
    }
    private static Map<String, List<Reward>> stock;
    private static boolean verified;

    static int skill(String name) {
        if ("Ranged".equalsIgnoreCase(name)) return Skills.RANGE;
        for (int i = 0; i < Skills.SKILL_NAME.length; i++) if (Skills.SKILL_NAME[i].equalsIgnoreCase(name)) return i;
        return -1;
    }

    static synchronized Map<String, List<Reward>> stock() {
        if (stock != null) return stock;
        Map<String, List<Reward>> out = new LinkedHashMap<String, List<Reward>>();
        try (InputStream in = Native950DgRewardsShop.class.getResourceAsStream("/native950/dungeoneering/rewards.tsv")) {
            if (in == null) throw new IllegalStateException("Missing /native950/dungeoneering/rewards.tsv");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line; boolean header = false;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (!header) { header = true; continue; }
                Reward reward = new Reward(line.split("\t"));
                out.computeIfAbsent(reward.category, k -> new ArrayList<Reward>()).add(reward);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        for (Map.Entry<String, List<Reward>> e : out.entrySet()) e.setValue(Collections.unmodifiableList(e.getValue()));
        stock = Collections.unmodifiableMap(out);
        return stock;
    }

    /** Every sold id must still carry the wiki name in the 950 cache. */
    static synchronized void verify() {
        if (verified) return;
        for (List<Reward> rows : stock().values()) for (Reward r : rows) {
            ItemDefinitions d = Native950CacheItems.definition(r.item);
            if (d == null || !r.name.equalsIgnoreCase(d.name)) throw new IllegalStateException("Daemonheim reward identity changed: " + r.item + " " + r.name);
        }
        ItemDefinitions stone = Native950CacheItems.definition(WARPED_STONE);
        if (stone == null || !"Warped stone".equals(stone.name)) throw new IllegalStateException("Warped stone identity changed");
        String[] pieces = {"head", "body", "legs", "hands", "feet"};
        for (int i = 0; i < WARPED_GORAJAN.length; i++) {
            ItemDefinitions g = Native950CacheItems.definition(WARPED_GORAJAN[i]);
            if (g == null || !("Warped gorajan trailblazer " + pieces[i]).equals(g.name)) throw new IllegalStateException("Warped gorajan identity changed");
        }
        ItemDefinitions outfit = Native950CacheItems.definition(WARPED_GORAJAN_OUTFIT);
        if (outfit == null || !"Warped gorajan trailblazer outfit".equals(outfit.name)) throw new IllegalStateException("Warped gorajan outfit identity changed");
        verified = true;
    }
    static int size() { int n = 0; for (List<Reward> rows : stock().values()) n += rows.size(); return n; }
    static Reward find(String name) { for (List<Reward> rows : stock().values()) for (Reward r : rows) if (r.name.equalsIgnoreCase(name)) return r; return null; }

    /** The whole purchase; every refusal leaves tokens and items unchanged. */
    static String buy(Player p, Reward r) { return buy(p, r, 1, () -> true); }
    static String buy(Player p, Reward r, int units, java.util.function.BooleanSupplier current) {
        verify();
        if (r == null || units < 1 || units > 10000 || r.unique && units != 1 || !current.getAsBoolean()) return "That reward purchase is no longer available.";
        if(r.item==47540)return buyTetch(p,r,current); if(r.item==Native950FletchingSkills15.BLACK_STONE_ARROWS_ITEM)return Native950FletchingSkills15.buyBlackStoneArrows(p,price(p,r),current); // SKILLS15 fletching: the reward is the recipe unlock (wiki Black stone arrows)
        long totalCost = (long) price(p, r) * units;
        if (totalCost > Integer.MAX_VALUE) return "That purchase is too large.";
        int tokens = Native950Dungeoneering.tokens(p), cost = (int) totalCost;
        for (int[] req : r.requirements)
            if (p.getSkills().getLevelForXp(req[0]) < req[1])
                return "You need level " + req[1] + " " + Skills.SKILL_NAME[req[0]] + " to buy the " + r.name + ".";
        if (r.item == Native950ConstructionProficiency.SCROLL && Native950ConstructionProficiency.learned(p)) return "You have already unlocked Proficient Construction.";
        if (r.item == Native950CraftingPerks.SCROLL && Native950CraftingPerks.learned(p)) return "You have already unlocked Efficient Crafting.";
        if (r.unique && Native950QuestExchange.owns(p, r.item)) return "You already own a " + r.name + ".";
        if (r.stones > 0 && !p.getInventory().containsItem(WARPED_STONE, r.stones * units)) return "You need a warped stone as well as the tokens.";
        if (tokens < cost) return "You need " + cost + " Dungeoneering tokens to buy the " + r.name + "; you have " + tokens + ".";
        String bagRefusal = Native950CraftingGemBags.purchaseRefusal(p, r.item);
        if (bagRefusal != null) return bagRefusal;
        Native950Containers containers = Native950Skilling.containers(p);
        if (!Native950CraftingPerks.live(p) || containers == null) return "You cannot buy a reward right now.";
        if (Native950CraftingGemBags.bag(r.item)) Native950CraftingGemBags.verify();
        Object controller = p.getControlerManager().getControler(); io.netty.channel.Channel owner = p.getRealChannel();
        WorldTile origin = new WorldTile(p);
        byte[] gemState = Native950FeatureState.stored(p).get(Native950CraftingGemBags.TAG);
        List<Integer> slots = new ArrayList<>(), ids = new ArrayList<>(), amounts = new ArrayList<>();
        int consumeId = r.item == Native950CraftingGemBags.UPGRADED ? Native950CraftingGemBags.REGULAR : WARPED_STONE;
        int needed = r.item == Native950CraftingGemBags.UPGRADED ? 1 : r.stones * units;
        for (int slot = 0; slot < 28 && needed > 0; slot++) {
            Item item = p.getInventory().getItem(slot);
            if (item == null || item.getId() != consumeId || !Native950ItemState.capture(item).isEmpty()) continue;
            int take = Math.min(needed, item.getAmount()); slots.add(slot); ids.add(consumeId); amounts.add(take); needed -= take;
        }
        if (needed > 0) return "The required item is no longer available.";
        List<Item> output = new ArrayList<>(); ItemDefinitions type = Native950CacheItems.definition(r.item);
        long quantity = (long) r.quantity * units;
        if (type == null || quantity < 1 || quantity > Integer.MAX_VALUE || quantity > 28 && type.stackable != 1) return "That reward cannot be delivered.";
        if (type.stackable == 1) output.add(new Item(r.item, (int) quantity)); else for (int n = 0; n < quantity; n++) output.add(new Item(r.item));
        if (r.extra > 0) for (int n = 0; n < units; n++) output.add(new Item(r.extra));
        Native950Containers.EquipmentChange change = containers.prepareItemExchange(ints(slots), ints(ids), ints(amounts), output.toArray(new Item[0]));
        if (change.result.moved == 0) return "You need more free backpack space for the " + r.name + ".";
        for (int i = 0; i < ids.size(); i++) if (!p.getControlerManager().canDeleteInventoryItem(ids.get(i), amounts.get(i))) return "You cannot exchange those items here.";
        for (Item item : output) if (!p.getControlerManager().canAddInventoryItem(item.getId(), item.getAmount())) return "You cannot receive that reward here.";
        // All external decisions precede the exact container and currency commit. The original token balance,
        // price, learned traits and gem custody must still match after controller callbacks.
        if (!Native950CraftingPerks.live(p) || p.getRealChannel() != owner || p.getControlerManager().getControler() != controller || !origin.matches(p)
                || Native950Dungeoneering.tokens(p) != tokens || (long) price(p, r) * units != cost || !current.getAsBoolean()
                || r.item == 47540 && Native950AchievementReefSpecials.tetchRefusal(p) != null
                || r.unique && Native950QuestExchange.owns(p, r.item)
                || r.item == Native950ConstructionProficiency.SCROLL && Native950ConstructionProficiency.learned(p)
                || r.item == Native950CraftingPerks.SCROLL && Native950CraftingPerks.learned(p)
                || !java.util.Arrays.equals(gemState, Native950FeatureState.stored(p).get(Native950CraftingGemBags.TAG))
                || Native950CraftingGemBags.purchaseRefusal(p, r.item) != null) return "The reward purchase has changed; try again.";
        for (int[] req : r.requirements) if (p.getSkills().getLevelForXp(req[0]) < req[1]) return "Your skill requirements changed before the reward could be delivered.";
        if (change.commit().moved == 0) return "Your backpack changed before the reward could be delivered.";
        // No controller callback or other world action occurs between this successful container commit and debit.
        if (!Native950Dungeoneering.changeTokens(p, -cost)) throw new IllegalStateException("Validated reward token debit failed");
        return "You buy the " + r.name + " for " + cost + " tokens" + (cost < (long) r.cost * units ? " (warped gorajan discount)" : "") + ". Tokens left: " + Native950Dungeoneering.tokens(p) + ".";
    }
    private static String buyTetch(Player p,Reward r,java.util.function.BooleanSupplier current){
        String refusal=Native950AchievementReefSpecials.tetchRefusal(p);if(refusal!=null)return refusal;
        if(!Native950CraftingPerks.live(p))return "You cannot buy a reward right now.";
        int tokens=Native950Dungeoneering.tokens(p),cost=price(p,r);
        if(tokens<cost)return "You need "+cost+" Dungeoneering tokens to buy Tetch.";
        Object controller=p.getControlerManager().getControler();io.netty.channel.Channel channel=p.getRealChannel();WorldTile origin=new WorldTile(p);
        if(!p.getControlerManager().canAddInventoryItem(r.item,1))return "You cannot receive that reward here.";
        boolean available=current.getAsBoolean();
        if(!Native950CraftingPerks.live(p)||p.getRealChannel()!=channel||p.getControlerManager().getControler()!=controller||!origin.matches(p)
            ||tokens!=Native950Dungeoneering.tokens(p)||cost!=price(p,r)||!available||Native950AchievementReefSpecials.tetchRefusal(p)!=null)return "The reward purchase has changed; try again.";
        Native950BossState.Prepared prepared;try{prepared=Native950BossPets.prepareTetch(p);}catch(IllegalArgumentException unavailable){return "Your pet ownership could not be saved.";}
        // No callbacks between the prepared permanent ownership and the validated token debit.
        prepared.next.commit(p);if(!Native950Dungeoneering.changeTokens(p,-cost))throw new IllegalStateException("Validated Tetch debit failed");
        p.sendMessage("You have unlocked the pet: Tetch.");return "You buy Tetch for "+cost+" tokens. Tokens left: "+Native950Dungeoneering.tokens(p)+".";
    }
    private static int[] ints(List<Integer> rows) { int[] values = new int[rows.size()]; for (int i = 0; i < values.length; i++) values[i] = rows.get(i); return values; }
    static boolean blueprintPurchased(Player p, int projectId) { return Native950DgRewardPurchases.purchased(p, projectId); }
    static void open(Player p, NPC npc) { Native950DgRewardsUi.open(p, npc); }
}
