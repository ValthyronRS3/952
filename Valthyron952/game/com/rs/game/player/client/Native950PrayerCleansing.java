package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;

/**
 * Cleansing crystals at the Corrupted Seren Stone in the Hefin Cathedral (SKILLS11 prayer pass).
 *
 * <p>RS3 wiki "Cleansing crystal" and "Corrupted Seren Stone" (fetched 28 Sep 2026): the stone (object 94048,
 * "Cleanse", 3x3, at 2189,3447 plane 1 - probed in this cache by tools/prayer/SerenStoneProbe.java) takes a
 * cleansing crystal (item 32615) from a player with at least 75 Prayer; "If a cleansing crystal is used
 * completely, without interruption, it provides 9,800 Prayer experience", in three phases:
 * <ul>
 * <li>"2,100 immediately when starting to cleanse a crystal"</li>
 * <li>"19 chunks of 275 every 6 seconds while cleansing, starting 3 seconds after the initial experience"</li>
 * <li>"2,475 when finishing a crystal, 3 seconds after the final small chunk of experience"</li>
 * </ul>
 * 2,100 + 19 x 275 + 2,475 = 9,800, over 190 ticks ("It takes two minutes for a crystal to be fully drained").
 * "If a mis-click or other action occurs that may interrupt the process, the crystal will vanish and the player
 * will not gain the remaining experience": the crystal is consumed at the start, and any action that replaces
 * this one (the ActionManager's forceStop) ends it. With the Tirannwn quiver 3/4 worn and more crystals carried
 * "the next crystal will automatically be used to continue cleansing".
 *
 * <p>Not built: the Voice of Seren +20% (no Voice of Seren system exists natively), the Hefin monks' crystal
 * shop (shops need their own cache-pinned roster row), and an animation (the wiki names none and no id is
 * guessed). The refusal texts below are APPROX (wiki silent).
 */
public final class Native950PrayerCleansing {
    public static final int STONE = 94048, CRYSTAL = 32615, LEVEL = 75;
    public static final int FIRST_XP = 2100, CHUNK_XP = 275, CHUNKS = 19, FINAL_XP = 2475;
    /** Ticks: first chunk 3 s (5 ticks) after the start, then every 6 s (10 ticks), the finish 3 s after the last chunk. */
    public static final int FIRST_CHUNK_TICK = 5, CHUNK_INTERVAL = 10, FINISH_DELAY = 5;
    public static final int TOTAL_XP = FIRST_XP + CHUNKS * CHUNK_XP + FINAL_XP;
    /** Tirannwn quiver 3 and 4 (dumps/items.txt): auto-continue with the next carried crystal. */
    static final int[] QUIVERS = {33721, 33722};

    private Native950PrayerCleansing() { }

    public static boolean handles(WorldObject object, int option) {
        return object != null && object.getId() == STONE && option == 1;
    }

    /** The tick (relative to the start) of chunk {@code n} (1..19), and of the finishing experience. */
    public static int chunkTick(int n) { return FIRST_CHUNK_TICK + (n - 1) * CHUNK_INTERVAL; }
    public static int finishTick() { return chunkTick(CHUNKS) + FINISH_DELAY; }

    /** Experience awarded at tick {@code t} after the start (0 = the start itself). */
    public static double experienceAt(int t) {
        if (t == 0) return FIRST_XP;
        if (t == finishTick()) return FINAL_XP;
        if (t >= FIRST_CHUNK_TICK && t <= chunkTick(CHUNKS) && (t - FIRST_CHUNK_TICK) % CHUNK_INTERVAL == 0) return CHUNK_XP;
        return 0;
    }

    /** Refusal text, or null when {@code player} may start cleansing now. */
    static String refusal(Player player) {
        if (player.getSkills().getLevelForXp(Skills.PRAYER) < LEVEL)
            return "You need a Prayer level of " + LEVEL + " to cleanse the Seren Stone."; // APPROX (wiki silent)
        if (!player.getInventory().containsItem(CRYSTAL, 1))
            return "You need a cleansing crystal to cleanse the Seren Stone."; // APPROX (wiki silent)
        return null;
    }

    public static boolean start(Player player, WorldObject object) {
        if (player == null || !player.isNative950() || !handles(object, 1)) return false;
        String refusal = refusal(player);
        if (refusal != null) { player.sendMessage(refusal); return false; }
        player.setNextFaceWorldTile(object);
        return player.getActionManager().setAction(new Cleanse(object));
    }

    static boolean quiver(Player player) {
        try {
            for (Item item : player.getEquipment().getItems().getItems())
                if (item != null && (item.getId() == QUIVERS[0] || item.getId() == QUIVERS[1])) return true;
        } catch (RuntimeException unavailable) { return false; }
        return false;
    }

    /** One crystal: consumed at the start, experience per {@link #experienceAt}, ended by any other action. */
    static final class Cleanse extends Action {
        final WorldObject stone;
        int tick = -1;

        Cleanse(WorldObject stone) { this.stone = stone; }

        private boolean begin(Player player) {
            if (refusal(player) != null) return false;
            if (!Native950Skilling.exchange(player, new Item[]{new Item(CRYSTAL, 1)}, new Item[0])) return false;
            Native950LeaguesGlobal.cleansingCrystal(player);
            tick = 0;
            player.getSkills().addXp(Skills.PRAYER, FIRST_XP * Native950PrayerOutfit.multiplier(player)); // SKILLS11P2 prayer: "increased by wearing the first age outfit" (wiki "Cleansing crystal")
            return true;
        }

        @Override public boolean start(Player player) { return begin(player); }

        @Override public boolean process(Player player) {
            if (tick < 0) return false;
            tick++;
            double xp = experienceAt(tick);
            if (xp > 0) player.getSkills().addXp(Skills.PRAYER, xp * Native950PrayerOutfit.multiplier(player)); // SKILLS11P2 prayer: first age outfit
            if (tick < finishTick()) return true;
            if (Native950AchievementCrafting.at(stone,STONE,2189,3447,1)
                    && Native950Mining.current(stone) && Native950Mining.inReach(player,stone))
                Native950AchievementEvents.mark(player,641,0);
            // Crystal fully cleansed: a worn Tirannwn quiver 3/4 continues with the next carried crystal.
            if (quiver(player) && player.getInventory().containsItem(CRYSTAL, 1)) return begin(player);
            tick = -1;
            return false;
        }

        @Override public int processWithDelay(Player player) { return tick < 0 ? -1 : 1; }

        @Override public void stop(Player player) { tick = -1; }
    }
}
