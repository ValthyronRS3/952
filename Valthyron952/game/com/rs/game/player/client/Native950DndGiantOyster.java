package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

import java.util.concurrent.ThreadLocalRandom;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Giant Oyster (RS3 wiki "Giant Oyster", "Oyster (Giant Oyster)", "Wizard Myrtle", "Sunken Tutorial Island", fetched
 * 27 Sep 2026). Monthly (1st, 00:00 UTC).
 *
 * <ul>
 *   <li>Wizard Myrtle ("Dive", outside the Wizards' Tower) takes the player to the sunken Tutorial Island
 *       (5190-5230, 750-805 on the 950 map); the "Surface" bubbles bring them back.</li>
 *   <li>The fishing spot west of the oyster: 30 Fishing actions, each worth the wiki's per-level XP (boosted level), then a
 *       sea cucumber. The "Tasty looking seaweed": 30 Farming actions (the wiki's Farming table), then a delicious
 *       seaweed. Each activity gives its XP once a month; bonus XP and outfits do not apply (addNative950RewardXp).</li>
 *   <li>The oyster (multiloc 100670, varbit 30084 on varp 5952): open (Feed) until fed a sea cucumber and a delicious
 *       seaweed; then closed for the rest of the month; from the next month it can be checked for a Treasure Trails reward
 *       (the wiki picks the tier by total level).</li>
 * </ul>
 * APPROXIMATIONS: the fishing spot is shown by spawning its "Fish" form 100677 (its multiloc 100675 reads the unported
 * Beneath Cursed Tides quest varbit 30071); the quest requirement is waived; the reward uses the port's easy clue reward
 * table for every total level (the medium/hard/elite tables are not ported); levels above 99 use the level-99 XP.
 */
public final class Native950DndGiantOyster implements Native950BossModule {
    static final String KEY = "dnd:giant-oyster", DND = "oyster";
    static final int MYRTLE = 22064, MYRTLE_PLAIN = 22063, OYSTER = 100670, OYSTER_OPEN = 100672, OYSTER_CHECK = 100673, SURFACE = 100619;
    static final int SPOT_MULTILOC = 100675, SPOT = 100677, SEAWEED = 100639, SEA_CUCUMBER = 36242, DELICIOUS_SEAWEED = 36244, VARBIT = 30084, ACTIONS = 30;
    static final WorldTile SPOT_TILE = new WorldTile(5186, 762, 0), OYSTER_TILE = new WorldTile(5196, 758, 0), ARRIVAL = new WorldTile(5205, 800, 0), MYRTLE_TILE = new WorldTile(3094, 3182, 0);
    static final int[] FISH = {11, 11, 11, 11, 11, 11, 11, 11, 11, 12, 12, 12, 13, 13, 14, 14, 15, 15, 15, 16, 16, 17, 17, 18, 19, 21, 22, 23, 25, 27, 27, 31, 33, 35, 38, 41, 44, 47, 50, 54, 59, 63, 68, 74, 79, 86, 93, 99, 108, 117, 126, 138, 149, 162, 175, 190, 206, 224, 243, 264, 285, 311, 338, 368, 400, 435, 471, 514, 560, 609, 663, 720, 786, 856, 933, 1017, 1108, 1208, 1316, 1435, 1565, 1707, 1862, 2031, 2216, 2419, 2640, 2880, 3146, 3435, 3751, 4096, 4474, 4887, 5337, 5832, 6374, 6663, 6966};
    static final int[] FARM = {3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4, 5, 5, 5, 5, 6, 6, 7, 7, 7, 8, 8, 9, 10, 11, 11, 12, 13, 14, 15, 16, 18, 19, 21, 22, 24, 26, 28, 31, 33, 36, 39, 42, 46, 49, 54, 58, 63, 68, 74, 81, 88, 95, 103, 112, 122, 133, 145, 157, 171, 186, 203, 221, 240, 262, 285, 311, 339, 369, 402, 438, 478, 521, 569, 620, 677, 738, 806, 880, 960, 1048, 1145, 1250, 1365, 1491, 1629, 1779, 1944, 2124, 2221, 2322};

    WorldObject spot;
    Native950DndGiantOyster() { }
    static Native950DndGiantOyster live() { return Native950BSysDistractions.activity(Native950DndGiantOyster.class); }

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        Native950Dnd.requireNpc(MYRTLE, "Wizard Myrtle"); Native950Dnd.requireObject(OYSTER_OPEN, "Oyster"); Native950Dnd.requireObject(OYSTER_CHECK, "Oyster");
        Native950Dnd.requireObject(SPOT, "Fishing spot"); Native950Dnd.requireObject(SEAWEED, "Tasty looking seaweed"); Native950Dnd.requireObject(SURFACE, "Surface");
        Native950Dnd.requireItem(SEA_CUCUMBER, "Sea cucumber"); Native950Dnd.requireItem(DELICIOUS_SEAWEED, "Delicious seaweed");
    }

    public int[] npcIds() { return new int[]{MYRTLE, MYRTLE_PLAIN}; }
    public int[] objectIds() { return new int[]{OYSTER, SPOT, SPOT_MULTILOC, SEAWEED, SURFACE}; }

    static int fishXp(int level) { return FISH[Math.max(1, Math.min(99, level)) - 1]; }
    static int farmXp(int level) { return FARM[Math.max(1, Math.min(99, level)) - 1]; }

    // ------------------------------------------------------------------ world

    public int populateRegion(int region) {
        if (region == SPOT_TILE.getRegionId()) placeSpot();
        return 0;
    }
    void placeSpot() {
        if (spot != null) return;
        World.getRegion(SPOT_TILE.getRegionId(), true);
        spot = new WorldObject(SPOT, 10, 0, SPOT_TILE.getX(), SPOT_TILE.getY(), 0);
        World.spawnObject(spot);
    }
    public void worldCleared() { spot = null; }

    // ------------------------------------------------------------------ monthly state

    static long month() { return Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, Native950Dnd.now()); }
    /** Oyster varbit: 0 closed (fed this month), 1 open (Feed), 2 ready to check (fed in an earlier month). */
    static int oyster(Player p) {
        long fed = Native950Dnd.get(p, "oyster.fed", Long.MIN_VALUE);
        if (fed == Long.MIN_VALUE) return 1;
        return fed >= month() ? 0 : 2;
    }
    static void publish(Player p) {
        try { p.getVarsManager().sendVarBit(VARBIT, oyster(p)); } catch (RuntimeException unbound) { System.out.println("[dnd] oyster varbit not sent: " + unbound); }
    }
    public void onLogin(Player p) { publish(p); }

    /** A monthly reset token: the oyster counts as fed last month, so it can be checked now. */
    static void tokenReset(Player p) {
        long fed = Native950Dnd.get(p, "oyster.fed", Long.MIN_VALUE);
        if (fed != Long.MIN_VALUE && fed >= month()) Native950Dnd.put(p, "oyster.fed", month() - 1);
        publish(p);
    }

    // ------------------------------------------------------------------ routing

    public boolean handlesNpc(Player p, NPC n, int option) {
        return n != null && (n.getId() == MYRTLE || n.getId() == MYRTLE_PLAIN) && (Native950Dnd.isOption(n, option, "Dive") || Native950Dnd.isOption(n, option, "Talk to"));
    }
    public void interactNpc(Player p, NPC n, int option) {
        if (Native950Dnd.isOption(n, option, "Dive")) { dive(p); return; }
        Native950Dnd.talk(p, n, steps(say(n.getId(), "The old Tutorial Island sank beneath the waves, and a giant oyster has made its home there. Feed it a sea cucumber and some delicious seaweed and it will reward you next month."),
                menu("Select an option", labels("Take me down to the island.", "Goodbye."), steps(perform(() -> dive(p))), steps())));
    }

    boolean dive(Player p) {
        if (!Native950Dnd.questDone(p, "Beneath Cursed Tides")) { p.sendMessage("You need to complete Beneath Cursed Tides first."); return false; }
        p.getActionManager().forceStop(); p.resetWalkSteps();
        p.setNextWorldTile(new WorldTile(ARRIVAL));
        p.sendMessage("Wizard Myrtle casts a spell and you dive down to the sunken Tutorial Island.");
        publish(p);
        return true;
    }

    public boolean matches(WorldObject o, int clickedId, Player p) { return o != null && o.getId() == OYSTER && (clickedId == OYSTER_OPEN || clickedId == OYSTER_CHECK); }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option != 1) return false;
        int id = o.getId();
        return id == OYSTER && o.matches(OYSTER_TILE) || id == SPOT || id == SEAWEED || id == SURFACE;
    }

    /** The oyster sits behind the cooking area's counter on the 950 map: it is used from the free tile east of it. */
    static final WorldTile OYSTER_STAND = new WorldTile(5200, 759, 0);
    public WorldTile approach(Player p, WorldObject o, int option) { return o != null && o.getId() == OYSTER ? OYSTER_STAND : null; }

    public void useObject(Player p, WorldObject o, int option) {
        switch (o.getId()) {
            case SURFACE: p.getActionManager().forceStop(); p.setNextWorldTile(new WorldTile(MYRTLE_TILE)); p.sendMessage("You swim back to the surface."); return;
            case SPOT: p.getActionManager().setAction(new Harvest(this, o, true)); return;
            case SEAWEED: p.getActionManager().setAction(new Harvest(this, o, false)); return;
            default: oysterAction(p);
        }
    }

    void oysterAction(Player p) {
        int state = oyster(p);
        if (state == 0) { p.sendMessage("The oyster has closed its mouth. Come back next month."); return; }
        if (state == 2) { loot(p); return; }
        if (Native950Dnd.carried(p, SEA_CUCUMBER) == 0 || Native950Dnd.carried(p, DELICIOUS_SEAWEED) == 0) { p.sendMessage("The oyster wants a sea cucumber and some delicious seaweed."); return; }
        Native950Dnd.take(p, SEA_CUCUMBER, 1); Native950Dnd.take(p, DELICIOUS_SEAWEED, 1);
        Native950Dnd.put(p, "oyster.fed", month());
        Native950Dnd.use(p, DND, Native950Dnd.Period.MONTHLY);
        publish(p);
        p.setNextAnimation(new Animation(832));
        p.sendMessage("You feed the oyster. It closes its mouth contentedly; check it again next month.");
    }

    void loot(Player p) {
        if (p.getInventory().getFreeSlots() < 6) { p.sendMessage("You need at least six free backpack spaces for the oyster's treasure."); return; }
        Item[] reward = Native950ClueRewards.roll(p, ThreadLocalRandom.current()::nextInt);
        for (Item i : reward) Native950Dnd.give(p, i.getId(), i.getAmount());
        Native950Dnd.put(p, "oyster.fed", 0L); // removed: the oyster is open again
        Native950Dnd.add(p, "oyster.looted", 1);
        publish(p);
        p.sendMessage("The oyster opens to reveal its treasure!");
    }

    /** 30 Fishing/Farming actions, then the item; the XP once a month per activity. */
    static final class Harvest extends Action {
        final Native950DndGiantOyster module; final WorldObject o; final boolean fishing; int done;
        Harvest(Native950DndGiantOyster module, WorldObject o, boolean fishing) { this.module = module; this.o = o; this.fishing = fishing; }
        String key() { return fishing ? "oyster.fish" : "oyster.farm"; }
        @Override public boolean start(Player p) {
            int item = fishing ? SEA_CUCUMBER : DELICIOUS_SEAWEED;
            if (Native950Dnd.carried(p, item) > 0) { p.sendMessage("You already have " + (fishing ? "a sea cucumber." : "some delicious seaweed.")); return false; }
            if (!Native950Skilling.hasSpace(p, item, 1)) { p.sendMessage("You need a free backpack space."); return false; }
            p.setNextFaceWorldTile(o); p.setNextAnimation(new Animation(fishing ? 621 : 2282)); setActionDelay(p, 3); return true;
        }
        @Override public boolean process(Player p) { return Native950Mining.inReach(p, o); }
        @Override public int processWithDelay(Player p) {
            p.setNextAnimation(new Animation(fishing ? 621 : 2282));
            boolean xpMonth = Native950Dnd.get(p, key(), Long.MIN_VALUE) != month();
            if (xpMonth) {
                int skill = fishing ? Skills.FISHING : Skills.FARMING;
                int level = p.getSkills().getLevel(skill);
                p.getSkills().addNative950RewardXp(skill, fishing ? fishXp(level) : farmXp(level));
            }
            if (++done < ACTIONS) return 3;
            if (xpMonth) Native950Dnd.put(p, key(), month());
            if (oyster(p) == 1) {
                Native950Skilling.giveItem(p, fishing ? SEA_CUCUMBER : DELICIOUS_SEAWEED, 1);
                p.sendMessage(fishing ? "You catch a sea cucumber." : "You gather some delicious seaweed.");
            } else p.sendMessage("The oyster is closed; you gain nothing more from this.");
            return -1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); }
    }

    public String describe(Player p) { return "Giant Oyster: state " + (p == null ? "-" : String.valueOf(oyster(p))); }
}
