package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;

/**
 * Wicked hood attunement (item 22332).
 *
 * RS3 wiki, Wicked hood: "Before the hood can be used to enter any given altar, the player must use
 * the corresponding talisman or tiara on the hood, consuming the item. One hood can serve as a tiara
 * for all altars, once one of each talisman (or tiara) has been fed to the hood. There are
 * exceptions to this: air and mind are unlocked automatically". An omni-talisman unlocks every
 * altar, an elemental talisman unlocks the four elemental altars.
 *
 * Only the hood's talisman role is implemented. Its teleport charges need the unbound Configure
 * interface (item param 6712) and its own token item, so they are out of reach here - see
 * reports/runecrafting.md.
 *
 * State is one bit per {@link Native950RunecraftingTravel.Gateway} ordinal, saved in the
 * Runecrafting block of Native950SkillProgress.
 */
public final class Native950RunecraftingHood {
    private static final Object KEY = new Object();
    /** Air and mind are attuned from the moment the hood is obtained. */
    public static final int DEFAULT_UNLOCKS =
            (1 << Native950RunecraftingTravel.Gateway.AIR.ordinal())
          | (1 << Native950RunecraftingTravel.Gateway.MIND.ordinal());
    public static final int ALL_UNLOCKS = (1 << Native950RunecraftingTravel.Gateway.values().length) - 1;

    private Native950RunecraftingHood() { }

    public static int unlocks(Player p) {
        if (p == null) return DEFAULT_UNLOCKS;
        Object value = p.getTemporaryAttributtes().get(KEY);
        return value instanceof Integer ? (Integer) value : DEFAULT_UNLOCKS;
    }

    public static int validate(int bits) {
        if ((bits & ~ALL_UNLOCKS) != 0) throw new IllegalArgumentException("Invalid wicked hood attunement bits");
        return bits | DEFAULT_UNLOCKS;
    }

    public static void restore(Player p, int bits) {
        if (p != null) p.getTemporaryAttributtes().put(KEY, validate(bits));
    }

    public static boolean unlocked(Player p, Native950RunecraftingTravel.Gateway gateway) {
        return gateway != null && (unlocks(p) & (1 << gateway.ordinal())) != 0;
    }

    /** True when this pair is "talisman or tiara used on a wicked hood". Either order is accepted. */
    public static boolean isFeed(int sourceId, int targetId) {
        return (targetId == Native950RunecraftingTravel.WICKED_HOOD && attunement(sourceId) != 0)
            || (sourceId == Native950RunecraftingTravel.WICKED_HOOD && attunement(targetId) != 0);
    }

    /** Bits a talisman, tiara or omni/elemental talisman grants when consumed by the hood. */
    static int attunement(int itemId) {
        if (itemId == Native950RunecraftingTravel.OMNI_TALISMAN || itemId == Native950RunecraftingTravel.OMNI_TIARA)
            return ALL_UNLOCKS;
        if (itemId == Native950RunecraftingTravel.ELEMENTAL_TALISMAN) {
            int bits = 0;
            for (Native950RunecraftingTravel.Gateway g : Native950RunecraftingTravel.Gateway.values())
                if (g.elemental) bits |= 1 << g.ordinal();
            return bits;
        }
        for (Native950RunecraftingTravel.Gateway g : Native950RunecraftingTravel.Gateway.values())
            if (itemId == g.talisman || itemId == g.tiara) return 1 << g.ordinal();
        return 0;
    }

    /**
     * Consume the fed talisman/tiara and record its altars. The hood itself is never consumed, and
     * nothing is charged when the altars it would grant are already attuned.
     */
    public static boolean feed(Player p, int sourceSlot, int sourceId, int targetSlot, int targetId) {
        return feed(p,sourceSlot,sourceId,targetSlot,targetId,()->{});
    }
    static boolean feed(Player p,int sourceSlot,int sourceId,int targetSlot,int targetId,Runnable before) {
        if(p==null||!p.isNative950()||!isFeed(sourceId,targetId)||sourceSlot<0||sourceSlot>=28||targetSlot<0||targetSlot>=28||sourceSlot==targetSlot)return false;
        int foodSlot=targetId==22332?sourceSlot:targetSlot,hoodSlot=targetId==22332?targetSlot:sourceSlot,foodId=targetId==22332?sourceId:targetId;
        Item food=p.getInventory().getItem(foodSlot),hood=p.getInventory().getItem(hoodSlot);
        if(food==null||hood==null||food.getId()!=foodId||hood.getId()!=22332||food.getAmount()!=1||hood.getAmount()!=1||!Native950QuestExchange.ordinary(food)||!Native950QuestExchange.ordinary(hood)
            ||Native950Runecrafting.verifiedItem(22332)==null||Native950Runecrafting.verifiedItem(foodId)==null)return false;
        int current=unlocks(p),granted=attunement(foodId);Object channel=p.getRealChannel(),controller=p.getControlerManager().getControler();com.rs.game.WorldTile from=new com.rs.game.WorldTile(p);
        java.util.function.BooleanSupplier live=()->Native950AchievementEarthAltar.live(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&from.matches(p)&&p.getInventory().getItem(foodSlot)==food&&p.getInventory().getItem(hoodSlot)==hood&&hood.getId()==22332&&hood.getAmount()==1&&Native950QuestExchange.ordinary(hood)&&unlocks(p)==current;
        before.run();if(!live.getAsBoolean())return false;
        if((current|granted)==current){Native950RunecraftingSkills15Hood.boxes(p,"...REDUNDANT...","The "+Native950Skilling.itemType(p,foodId).name.toLowerCase(java.util.Locale.ROOT)+" falls back out of the hood.");return true;} // SKILLS15 runecrafting: Transcript:Wicked hood item boxes
        // The existing skill block stores a fixed-width mask: changing its bits adds no save bytes.
        if(!Native950FarmingPlanterPurchase.saveFits(p,Native950FeatureState.stored(p)))return false;
        if(!Native950QuestExchange.exchangeSlot(p,foodSlot,foodId,new Item[0],()->current,live,()->restore(p,current|granted))){p.sendMessage("That item could not be absorbed by the hood.");return true;}
        Native950RunecraftingSkills15Hood.boxes(p,"...DELICIOUS...","The "+Native950Skilling.itemType(p,foodId).name.toLowerCase(java.util.Locale.ROOT)+" disappears into the hood.");return true; // SKILLS15 runecrafting: Transcript:Wicked hood item boxes
    }
}
