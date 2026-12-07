package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950DivinationMemorial.Engram;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleSupplier;

/**
 * SKILLS11P2 divination: the Memorial to Guthix buffs that reach into other skills (RS3 wiki "Template:Engram benefits and
 * charging", "Divine fire spirit", "Divine egg", "Memory shard", fetched 29 Sep 2026).
 * <ul>
 *   <li><b>Fairy Fire</b> (Fairy engram): "Fire spirits from firemaking are upgraded to divine fire spirits" (npc 23912). Their
 *       reward is the Divine fire spirit drop table, sent to the bank, else the backpack, else the floor, multiplied 1.2 / 1.3 /
 *       1.5 by the Brooch of the Gods / gnomish firelighters (as ordinary fire spirits); and "the experience provided is 50% of
 *       the Firemaking experience of the log burned as Divination experience ... for between 1 and 3 logs subsequent".</li>
 *   <li><b>Argento's Kindness</b> (Gnome engram): "Divine eggs may appear instead of bird's nests while woodcutting" (item 39489,
 *       gone after 30 seconds); "Search" pays the Divine egg reward table and Divination XP (430 at 99).</li>
 *   <li><b>Decree of Mortality / Guardian of Life / Sempiternal Souvenirs</b> (Sword of Edicts, Guardians of Guthix, Time
 *       engrams): checking Hunter traps / planting seeds / pickpocketing "has a chance to yield memory shards", with the wiki
 *       message "You find a small fragment of a memory".</li>
 * </ul>
 * APPROX (wiki silent): the shard chance (5% per action, the same figure as the Hall's recollection shards); the divine fire
 * spirit table publishes rarity words only, weighed Common 20 / Uncommon 8 as {@link Native950FireSpirit} does; the divine egg XP
 * below 99 follows the lamp curve (exact at 99).
 */
public final class Native950DivinationBuffs {
    private Native950DivinationBuffs() { }

    public static final int DIVINE_FIRE_SPIRIT = 23912, DIVINE_EGG = 39489, MEMORY_SHARD = 39488;
    public static final int SPIRIT_TICKS = 100, EGG_GROUND_SECONDS = 30;
    public static final double EGG_XP_99 = 430, SHARD_CHANCE = 0.05, SPIRIT_DIVINATION_SHARE = 0.5;
    static DoubleSupplier random = () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble();
    static int rand(int n) { return (int) Math.min(n - 1, Math.floor(random.getAsDouble() * n)); }

    // ------------------------------------------------------------------ memory shards
    /** One action of the buff's skill: 5% (APPROX) for a memory shard when the buff is active. */
    public static boolean shard(Player p, Engram buff) {
        if (p == null || !p.isNative950() || !Native950DivinationMemorial.active(p, buff)) return false;
        if (random.getAsDouble() >= SHARD_CHANCE) return false;
        if (!Native950Skilling.giveItems(p, new Item[]{new Item(MEMORY_SHARD, 1)})) return false;
        p.sendMessage("You find a small fragment of a memory.");
        return true;
    }

    // ------------------------------------------------------------------ Fairy Fire
    /** {item, min, max, weight}: the Divine fire spirit reward table (Common 20, Uncommon 8). */
    static final int[][] SPIRIT_TABLE = {
            {995, 250, 250, 20}, {29287, 1, 1, 8}, {29290, 1, 1, 8}, {29319, 10, 10, 20}, {29320, 10, 10, 20},
            {10018, 1, 1, 20}, {10020, 1, 1, 20}, {10016, 1, 1, 20}, {10014, 1, 1, 20},
            {12158, 1, 2, 20}, {12159, 3, 4, 20}, {12160, 1, 1, 8}, {12163, 1, 1, 8},
            {29251, 1, 1, 8}, {29253, 1, 1, 8}, {29277, 1, 1, 8}, {29279, 1, 1, 8}, {29281, 1, 1, 8}, {29283, 1, 1, 8}};
    static final String[] SPIRIT_NAMES = {"Coins", "Sign of item protection", "Sign of life", "Vibrant energy", "Lustrous energy",
            "Sapphire glacialis jar", "Ruby harvest jar", "Snowy knight jar", "Black warlock jar", "Gold charm", "Green charm", "Crimson charm",
            "Blue charm", "Portent of restoration VII", "Portent of restoration VIII", "Sign of the porter II", "Sign of the porter III",
            "Sign of the porter IV", "Sign of the porter V"};
    private static final Map<NPC, Player> SPIRITS = new LinkedHashMap<>();
    private static final Map<NPC, int[]> SPIRIT_LIFE = new LinkedHashMap<>();

    /** Fairy Fire replaces the ordinary spirit (hook at the top of Native950FireSpirit.spawn). */
    public static boolean fairyFire(Player p) { return p != null && Native950DivinationMemorial.active(p, Engram.FAIRY) && verified(); }
    public static synchronized NPC spawnSpirit(Player p, WorldObject fire) {
        WorldTile tile = null;
        for (int[] o : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
            if (World.isFloorFree(fire.getPlane(), fire.getX() + o[0], fire.getY() + o[1], 1)) { tile = new WorldTile(fire.getX() + o[0], fire.getY() + o[1], fire.getPlane()); break; }
        }
        if (tile == null) return null;
        NPC spirit = Native950DivinationHall.place(DIVINE_FIRE_SPIRIT, tile, 0);
        SPIRITS.put(spirit, p); SPIRIT_LIFE.put(spirit, new int[]{SPIRIT_TICKS});
        p.getPackets().sendGameMessage("<col=ff9040>A divine fire spirit emerges from the fire.");
        // Firelighters / a spirit attraction potion: "automatically collect divine fire spirits as they spawn".
        if (Native950PotionBuffs.spiritAttractionActive(p) || Native950FiremakingBoosts.firelighterActive(p)) collectSpirit(p, spirit);
        return spirit;
    }
    /** Fire spirits are personal events: only their receiving player sees the NPC. */
    public static synchronized boolean visible(Player viewer, NPC spirit) {
        Player owner = SPIRITS.get(spirit);
        return owner == null || owner == viewer;
    }
    public static synchronized List<NPC> spirits(Player owner) {
        List<NPC> out = new ArrayList<>();
        for (Map.Entry<NPC, Player> e : SPIRITS.entrySet()) if (e.getValue() == owner && !e.getKey().hasFinished()) out.add(e.getKey());
        return out;
    }
    static synchronized void tick(Player owner) {
        Native950DivinationBoosts.refreshOverflow(owner);
        for (java.util.Iterator<Map.Entry<NPC, Player>> it = SPIRITS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<NPC, Player> e = it.next();
            if (e.getValue() != owner && !e.getValue().hasFinished()) continue;
            int[] life = SPIRIT_LIFE.get(e.getKey());
            if (e.getKey().hasFinished() || --life[0] <= 0) {
                if (!e.getKey().hasFinished()) { World.removeNative950Npc(e.getKey()); owner.sendMessage("The divine fire spirit vanishes before you reach it."); }
                SPIRIT_LIFE.remove(e.getKey()); it.remove();
            }
        }
    }
    public static boolean handlesNpc(NPC n, int option) {
        return n != null && n.isNative950() && n.getId() == DIVINE_FIRE_SPIRIT && option == 1 && spiritOwned(n);
    }
    static synchronized boolean spiritOwned(NPC n) { return SPIRITS.containsKey(n); }
    /** Npc option 1 on a divine fire spirit: the owner within three tiles collects it. */
    public static boolean interact(Player p, NPC spirit) {
        if (p.getPlane() != spirit.getPlane() || !p.withinDistance(spirit, 3)) return true;
        return collectSpirit(p, spirit);
    }
    static synchronized boolean collectSpirit(Player p, NPC spirit) {
        Player owner = SPIRITS.get(spirit);
        if (owner == null) return false;
        if (owner != p) { p.sendMessage("That fire spirit belongs to another adventurer."); return true; }
        SPIRITS.remove(spirit); SPIRIT_LIFE.remove(spirit);
        if (!spirit.hasFinished()) World.removeNative950Npc(spirit);
        double multiplier = Native950FiremakingBoosts.spiritRewardMultiplier(p);
        int total = 0; for (int[] row : SPIRIT_TABLE) total += row[3];
        int pick = rand(total);
        for (int[] row : SPIRIT_TABLE) {
            if (pick < row[3]) {
                int amount = row[1] + (row[2] > row[1] ? rand(row[2] - row[1] + 1) : 0);
                Native950FireSpirit.deliver(p, new Item(row[0], Math.max(1, (int) Math.floor(amount * multiplier))));
                break;
            }
            pick -= row[3];
        }
        int logs = 1 + rand(3);
        if (!Native950DivinationBoostState.grant(p, logs)) return true;
        int remaining = divineLogs(p);
        p.getPackets().sendGameMessage("<col=00ff00>The divine fire spirit grants Divination experience for your next " + remaining + " log" + (remaining == 1 ? "" : "s") + ".");
        return true;
    }
    public static int divineLogs(Player p) { return Native950DivinationBoostState.remaining(p); }
    /** Bonfire hook: one burnt log pays 50% of its Firemaking base XP as Divination XP while the boost lasts. */
    public static double burned(Player p, double firemakingXp) {
        if (firemakingXp <= 0 || !Double.isFinite(firemakingXp) || !Native950DivinationBoostState.consume(p)) return 0;
        double xp = firemakingXp * SPIRIT_DIVINATION_SHARE;
        p.getSkills().addXp(Skills.DIVINATION, xp);
        return xp;
    }

    // ------------------------------------------------------------------ Argento's Kindness
    /** Woodcutting hook: with the buff a successful nest roll drops a divine egg instead. */
    public static boolean divineEgg(Player p) {
        if (p == null || !Native950DivinationMemorial.active(p, Engram.GNOME) || !verified()) return false;
        World.addGroundItem(new Item(DIVINE_EGG, 1), new WorldTile(p), p, true, EGG_GROUND_SECONDS, 0, false);
        p.sendMessage("You find a divine egg.", true);
        return true;
    }
    /** {item, min, max, weight /128}: the Divine egg reward table. */
    static final int[][] EGG_TABLE = {
            {31713, 1, 2, 1}, {29324, 25, 75, 1}, {29322, 25, 75, 2}, {29323, 25, 75, 3}, {29321, 25, 75, 4}, {29320, 25, 75, 6},
            {29319, 35, 85, 8}, {29318, 35, 85, 10}, {29317, 35, 85, 12}, {29316, 50, 100, 14}, {29315, 50, 100, 16}, {29314, 50, 100, 18},
            {29313, 50, 100, 19}, {29277, 1, 1, 2}, {29279, 1, 1, 2}, {29281, 1, 1, 2}, {29283, 1, 1, 2}, {29285, 1, 1, 1},
            {29290, 1, 1, 2}, {31322, 1, 1, 1}, {29287, 1, 1, 2}};
    static final String[] EGG_NAMES = {"Fading memory", "Incandescent energy", "Radiant energy", "Luminous energy", "Brilliant energy", "Lustrous energy",
            "Vibrant energy", "Gleaming energy", "Sparkling energy", "Glowing energy", "Bright energy", "Flickering energy", "Pale energy",
            "Sign of the porter II", "Sign of the porter III", "Sign of the porter IV", "Sign of the porter V", "Sign of the porter VI",
            "Sign of life", "Sign of death", "Sign of item protection"};
    public static double eggXp(int level) { return Native950DivinationMemorial.scaledXp(EGG_XP_99, level); }
    public static boolean handlesItem(int id, String option) {
        return id == DIVINE_EGG && ("Search".equalsIgnoreCase(option) || "Search all".equalsIgnoreCase(option));
    }
    /** "Search" / "Search all" on divine eggs: the reward and Divination XP per egg. */
    public static int search(Player p, String option) {
        int eggs = "Search all".equalsIgnoreCase(option) ? p.getInventory().getAmountOf(DIVINE_EGG) : 1;
        int searched = 0;
        for (int i = 0; i < eggs && p.getInventory().containsItem(DIVINE_EGG, 1); i++) {
            int[] row = eggRoll(rand(128));
            Item reward = new Item(row[0], row[1] + (row[2] > row[1] ? rand(row[2] - row[1] + 1) : 0));
            if (!Native950Skilling.exchange(p, new Item[]{new Item(DIVINE_EGG, 1)}, new Item[]{reward})) { p.sendMessage("You need more backpack space to search the divine egg."); break; }
            p.getSkills().addXp(Skills.DIVINATION, eggXp(p.getSkills().getLevelForXp(Skills.DIVINATION)));
            p.sendMessage("You search the divine egg and find " + reward.getAmount() + " x " + ItemDefinitions.getItemDefinitions(reward.getId()).getName() + ".");
            searched++;
        }
        return searched;
    }
    static int[] eggRoll(int roll) {
        for (int[] row : EGG_TABLE) { if (roll < row[3]) return row; roll -= row[3]; }
        return EGG_TABLE[EGG_TABLE.length - 1];
    }

    // ------------------------------------------------------------------ identities
    private static Boolean verified;
    public static synchronized boolean verified() {
        if (verified != null) return verified;
        try { verify(); verified = true; } catch (RuntimeException drift) { verified = false; }
        return verified;
    }
    public static void verify() {
        NPCDefinitions n = NPCDefinitions.getNPCDefinitions(DIVINE_FIRE_SPIRIT);
        if (n == null || !"Divine fire spirit".equals(n.getName())) throw new IllegalStateException("npc 23912 is not Divine fire spirit");
        name(DIVINE_EGG, "Divine egg"); name(MEMORY_SHARD, "Memory shard");
        for (int i = 0; i < SPIRIT_TABLE.length; i++) name(SPIRIT_TABLE[i][0], SPIRIT_NAMES[i]);
        for (int i = 0; i < EGG_TABLE.length; i++) name(EGG_TABLE[i][0], EGG_NAMES[i]);
    }
    private static void name(int id, String expected) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || !expected.equals(d.getName())) throw new IllegalStateException("Divination buff item " + id + " is not " + expected);
    }
    static String option(NPC n) { return n.getNative950MenuOption(1) == null ? "" : n.getNative950MenuOption(1).toLowerCase(Locale.ROOT); }
}
