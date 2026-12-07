package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * BIG8P2 "dnd": the retail D&amp;D tracker. The 950 client draws D&amp;D status itself - the Adventures &gt; Minigames tab
 * (interface 1344, D&amp;D rows = enum 8014, struct param 3629 = 1), its favourites list and the Activity Tracker's
 * "activity" rows (type 6, id = enum 6452 key) - from player varbits only. This class computes those varbits from the
 * D&amp;D state and publishes them (login, every 1.2 seconds, and whenever an activity calls {@link #refresh}).
 *
 * <p><b>Client evidence</b> (cache scripts decoded 28 Sep 2026 with the round-3 opcode map): script 9132 -&gt; 3723
 * switches on the activity id (struct param 1268) to one status script per D&amp;D, each returning (status, minutes):
 * status 0 Ready, 1 ready with time left, 2 upcoming (white), 3/7 done until the reset (grey), 4 active with time left,
 * 5 upcoming, 6 "--:--", -1 Locked (script 9179 switch 1). Minutes are formatted by script 9171.
 * <ul>
 *   <li>Shared clocks: varbit 20736 = minutes to the daily reset (varp 3913 bits 0..10), 20743 = whole days to the weekly
 *       reset (script 10889: 20743 x 1440 + 20736), 20737 = whole days to the monthly reset (script 9169).</li>
 *   <li>Big Chinchompa (9144/9145): 20742 = minutes since half past; games today = 20753 + 4882, 4882 = 1 means done.</li>
 *   <li>Evil Tree (9158): 20745 = a tree is growing, 20746 = minutes to the next tree. Shooting Star (9166): 20739 = a
 *       star has landed, 20750 = minutes to the next star. Familiarisation (10539): 39271 &gt; 0 done this week,
 *       20738 = an obelisk is active, 20749 = minutes left / to the next obelisk.</li>
 *   <li>Done flags: Tears of Guthix 26630 (9152), Troll Invasion 20740 (9154), Skeletal Horror 26628 (11549), Rush of
 *       Blood 25048 (10607), Runesphere 16526 (6416), Agoroth kills this week 22285 against 1 (free) / 2 (members)
 *       (9089/9091), Penguins: 4164 found this week (done at 12) and 4163 points (done at 250) (9148), 4165 visited
 *       Larry/Chuck, 4168 polar bear found (9149); Circus: 5479-5484 one per performance (9141: done when the first
 *       three are set; 9142 counts all six); Giant Oyster 30087/30088 = Fishing/Farming actions this month (11959,
 *       done at 30 each); Champions: varp 5441 = unlocked champions, varp 5442 = champions fought this week, one bit per
 *       champion from enum 10046 (11552: done when equal).</li>
 *   <li>God Statues read the five site varbits (varp 3500) that {@link Native950DndGodStatues} already publishes.</li>
 * </ul>
 * The legacy per-day limits the client still names (script 3715: evil tree 5331 "two per day", star 57006 "three per
 * day") are left at 0: the wiki's Dailyscape Overhaul (16 March 2026) removed both limits.
 *
 * <p>Values are written into {@code VarsManager} (so whole-varp writes by other code stay consistent) and sent as raw
 * VARBIT_LARGE / VARP packets on the player's channel, as the other native Adventures screens do. Each varbit's base
 * varp and bit range is pinned in {@link #LAYOUT} and checked against cache 2/69 by {@link #verifyCacheBindings}.
 */
final class Native950DndTrackerVars implements Native950BossModule {
    static final String KEY = "dnd:trackervars";
    /** {varbit, base varp, first bit, last bit} as decoded from the 950 cache (2/69). */
    static final int[][] LAYOUT = {
            {20736, 3913, 0, 10}, {20737, 3913, 11, 26}, {20738, 3913, 27, 27}, {20739, 3913, 28, 28}, {20740, 3913, 29, 29},
            {20742, 3914, 0, 5}, {20743, 3914, 6, 8}, {20745, 3914, 14, 14}, {20746, 3914, 15, 22},
            {20749, 3915, 0, 7}, {20750, 3915, 8, 14}, {20753, 3915, 27, 27},
            {4882, 1572, 20, 20}, {26630, 307, 23, 23}, {26628, 307, 21, 21}, {39271, 1705, 18, 31}, {22285, 4391, 13, 14},
            {25048, 4772, 9, 9}, {16526, 3220, 0, 0}, {4163, 9543, 16, 23}, {4164, 1408, 16, 19}, {4165, 1408, 21, 21},
            {4168, 1408, 26, 26}, {5479, 1663, 0, 0}, {5480, 1663, 1, 1}, {5481, 1663, 2, 2}, {5482, 2438, 11, 11},
            {5483, 2438, 12, 12}, {5484, 1663, 23, 23}, {30087, 5953, 2, 7}, {30088, 5953, 8, 13}};
    /** Champions' Challenge bit masks (whole varps). */
    static final int CHAMPIONS_UNLOCKED_VARP = 5441, CHAMPIONS_FOUGHT_VARP = 5442;
    /** Enum 10046: champion row -> bit, rows in enum 10045's order (Leprechaun .. Gnome). */
    static final String[] CHAMPION_ROWS = {"leprechaun", "imp", "goblin", "skeleton", "zombie", "hobgoblin", "giant", "banshee",
            "ghoul", "earthwarrior", "aberrant", "leon", "jogre", "mummy", "lesserdemon", "glophren"};
    static final int[] CHAMPION_BITS = {31, 5, 3, 8, 9, 4, 2, 11, 1, 0, 12, 10, 6, 13, 7, 14};
    /** Circus performances in the order of varbits 5479..5484. */
    static final String[] CIRCUS_ACTS = {Native950DndCircus.MAGIC, Native950DndCircus.RANGED, Native950DndCircus.AGILITY,
            Native950DndCircus.FIRE, Native950DndCircus.POI, Native950DndCircus.THIEVING};
    static final int PUBLISH_EVERY = 2;
    static final Object LAST = new Object();

    public String key() { return KEY; }

    public void verifyCacheBindings() {
        if (Cache.STORE == null) return;
        for (int[] row : LAYOUT) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(row[0]);
            if (d == null || d.baseVar != row[1] || d.startBit != row[2] || d.endBit != row[3])
                throw new IllegalStateException("D&D tracker varbit " + row[0] + " moved: " + (d == null ? null : d.baseVar + " " + d.startBit + ".." + d.endBit));
        }
        for (Map.Entry<Integer, Integer> e : extraLayout().entrySet()) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(e.getKey());
            if (d == null || d.baseVar != e.getValue()) throw new IllegalStateException("D&D tracker varbit " + e.getKey() + " moved");
        }
    }

    /** Varbits added by later pass-2 activities: varbit -> base varp (their widths are checked by the activity). */
    static Map<Integer, Integer> extraLayout() {
        Map<Integer, Integer> m = new LinkedHashMap<>();
        for (Extra x : EXTRAS) m.put(x.varbit, x.varp);
        return m;
    }

    /** A varbit owned by a pass-2 activity (Wisps, Herby Werby, ...): computed by the activity itself. */
    interface Source { int value(Player p); }
    static final class Extra {
        final int varbit, varp; final Source source;
        Extra(int varbit, int varp, Source source) { this.varbit = varbit; this.varp = varp; this.source = source; }
    }
    static final java.util.List<Extra> EXTRAS = new java.util.concurrent.CopyOnWriteArrayList<>();
    /** Registers a varbit a pass-2 activity publishes through the tracker (idempotent by varbit). */
    static void register(int varbit, int varp, Source source) {
        for (Extra x : EXTRAS) if (x.varbit == varbit) return;
        EXTRAS.add(new Extra(varbit, varp, source));
    }

    // ------------------------------------------------------------------ values

    static int minutes(long ms) { return ms <= 0 ? 0 : (int) (1 + (ms - 1) / 60_000L); }
    static int ticksToMinutes(long ticks) { return (int) Math.max(0, (ticks * 600L + 59_999L) / 60_000L); }
    static int cap(int value, int bits) { int max = (1 << bits) - 1; return Math.max(0, Math.min(max, value)); }

    /** Every tracker varbit for {@code p} now. */
    static Map<Integer, Integer> values(Player p) {
        Map<Integer, Integer> v = new LinkedHashMap<>();
        long now = Native950Dnd.now();
        long day = Native950Dnd.untilReset(Native950Dnd.Period.DAILY, now);
        long week = Native950Dnd.untilReset(Native950Dnd.Period.WEEKLY, now);
        long month = Native950Dnd.untilReset(Native950Dnd.Period.MONTHLY, now);
        v.put(20736, cap(minutes(day), 11));
        v.put(20743, cap((int) ((week - day) / Native950Dnd.DAY_MS), 3));
        v.put(20737, cap((int) ((month - day) / Native950Dnd.DAY_MS), 16));

        // Big Chinchompa: every hour at half past (the module's own clock rule), two games a day.
        int minuteOfHour = (int) ((now / 60_000L) % 60);
        v.put(20742, (minuteOfHour - 30 + 60) % 60);
        int chin = Native950Dnd.used(p, "bigchin", Native950Dnd.Period.DAILY);
        v.put(20753, chin >= 1 ? 1 : 0);
        v.put(4882, chin >= 2 ? 1 : 0);

        // Evil Tree and Shooting Star world schedules (no participation limit since 16 March 2026).
        // Explicit defaults remove stale active flags when an event module is unavailable.
        for (int id : new int[]{20745, 20746, 20739, 20750, 20738, 20749}) v.put(id, 0);
        Native950DndEvilTree trees = Native950DndEvilTree.live();
        if (trees != null) {
            v.put(20745, trees.tree != null ? 1 : 0);
            v.put(20746, cap(trees.nextSprout < 0 ? 0 : ticksToMinutes(trees.nextSprout - trees.tick()), 8));
        }
        Native950DndShootingStar stars = Native950DndShootingStar.live();
        if (stars != null) {
            boolean landed = stars.star != null;
            v.put(20739, landed ? 1 : 0);
            v.put(20750, landed ? 0 : cap(stars.nextFall < 0 ? 0 : ticksToMinutes(stars.nextFall - stars.tick()), 7));
        }
        Native950DndFamiliarisation fam = Native950DndFamiliarisation.live();
        v.put(39271, Native950Dnd.used(p, "familiarisation", Native950Dnd.Period.WEEKLY) > 0 ? 1 : 0);
        if (fam != null) {
            boolean active = fam.active();
            v.put(20738, active ? 1 : 0);
            long until = active ? fam.activeUntil - fam.tick : fam.nextActive < 0 ? 0 : fam.nextActive - fam.tick;
            v.put(20749, cap(ticksToMinutes(until), 8));
        }

        // Weekly / monthly / daily completion flags.
        v.put(26630, Native950Dnd.used(p, "tears", Native950Dnd.Period.WEEKLY) > 0 ? 1 : 0);
        v.put(20740, Native950Dnd.used(p, "troll", Native950Dnd.Period.MONTHLY) > 0 ? 1 : 0);
        v.put(26628, Native950Dnd.used(p, "skeletalhorror", Native950Dnd.Period.WEEKLY) > 0 ? 1 : 0);
        v.put(25048, Native950Dnd.used(p, "rushofblood", Native950Dnd.Period.WEEKLY) > 0 ? 1 : 0);
        v.put(22285, cap(Native950Dnd.used(p, "agoroth", Native950Dnd.Period.WEEKLY), 2));
        long today = Native950Dnd.periodIndex(Native950Dnd.Period.DAILY, now);
        long handed = Native950Dnd.get(p, "runesphere.day", Long.MIN_VALUE) == today ? Native950Dnd.get(p, "runesphere.handed") : 0;
        v.put(16526, handed >= 1000 ? 1 : 0);

        // Penguin Hide and Seek (found this week, points, Spy Club visit, polar bear).
        long mask = Native950DndPenguins.mask(p);
        v.put(4164, cap(Long.bitCount(mask), 4));
        v.put(4163, cap(Native950DndPenguins.points(p), 8));
        v.put(4165, 1); // the Spy Club visit is not required natively (Chuck answers from the first talk)
        v.put(4168, (mask & (1L << Native950DndPenguins.BEAR_BIT)) != 0 ? 1 : 0);

        // Circus performances this week.
        for (int i = 0; i < CIRCUS_ACTS.length; i++)
            v.put(5479 + i, Native950Dnd.used(p, "circus." + CIRCUS_ACTS[i], Native950Dnd.Period.WEEKLY) > 0 ? 1 : 0);

        // Giant Oyster gathering this month (30 actions each).
        long thisMonth = Native950Dnd.periodIndex(Native950Dnd.Period.MONTHLY, now);
        v.put(30087, Native950Dnd.get(p, "oyster.fish", Long.MIN_VALUE) == thisMonth ? 30 : 0);
        v.put(30088, Native950Dnd.get(p, "oyster.farm", Long.MIN_VALUE) == thisMonth ? 30 : 0);

        for (Extra x : EXTRAS) {
            try { v.put(x.varbit, Math.max(0, x.source.value(p))); } catch (RuntimeException broken) { /* activity isolated */ }
        }
        return v;
    }

    /** Champions' Challenge masks: {unlocked, fought this week}. */
    static int[] champions(Player p) {
        int unlocked = 0, fought = 0;
        for (int i = 0; i < CHAMPION_ROWS.length; i++) {
            Native950DndChampions.Champion c = Native950DndChampions.champion(CHAMPION_ROWS[i]);
            if (c == null) continue;
            if (Native950DndChampions.unlocked(p, c)) unlocked |= 1 << CHAMPION_BITS[i];
            if (Native950DndChampions.foughtThisWeek(p, c)) fought |= 1 << CHAMPION_BITS[i];
        }
        return new int[]{unlocked, fought & unlocked};
    }

    // ------------------------------------------------------------------ publishing

    /** Recomputes and sends what changed (everything when {@code force}). */
    static int publish(Player p, boolean force) {
        if (p == null || !p.isNative950() || p.hasFinished()) return 0;
        io.netty.channel.Channel channel = p.getRealChannel();
        int sent = 0;
        for (Map.Entry<Integer, Integer> e : values(p).entrySet()) {
            int id = e.getKey(), value = e.getValue();
            int old;
            try { old = p.getVarsManager().getBitValue(id); } catch (RuntimeException unbound) { continue; }
            if (!force && old == value) continue;
            p.getVarsManager().setVarBit(id, value);
            if (channel != null && channel.isActive()) channel.write(Native950Packets.varbitLarge(id, value));
            sent++;
        }
        int[] champ = champions(p);
        int[] varps = {CHAMPIONS_UNLOCKED_VARP, CHAMPIONS_FOUGHT_VARP};
        for (int i = 0; i < 2; i++) {
            if (!force && p.getVarsManager().getValue(varps[i]) == champ[i]) continue;
            p.getVarsManager().setVar(varps[i], champ[i]);
            if (channel != null && channel.isActive()) channel.write(Native950Packets.varp(varps[i], champ[i]));
            sent++;
        }
        if (sent > 0 && channel != null && channel.isActive() && trackerMounted(p)) {
            // The Activity Tracker redraws its rows (and their D&D status) on script 9057, as Native950ActivityTracker does.
            channel.write(Native950Packets.interfaceEvents(1855, 5, 0, 4, 66));
            channel.write(Native950Packets.runClientScript(9057, 1));
        }
        p.getTemporaryAttributtes().put(LAST, Native950Dnd.now());
        return sent;
    }

    /**
     * One player varbit written the way this class writes the tracker's: into {@code VarsManager} and as a raw
     * VARBIT_LARGE on the player's channel (the allow-list resolver would drop an undeclared varp's whole-varp write).
     */
    static void send(Player p, int varbit, int value) {
        if (p == null) return;
        p.getVarsManager().setVarBit(varbit, value);
        io.netty.channel.Channel channel = p.getRealChannel();
        if (channel != null && channel.isActive()) channel.write(Native950Packets.varbitLarge(varbit, value));
    }

    static boolean trackerMounted(Player p) {
        int at = p.getInterfaceManager().getInterfaceParentId(1855);
        return at == ((1477 << 16) | 388) || at == ((1448 << 16) | 3) || at == ((1448 << 16) | 5);
    }

    /** An activity changed a player's D&amp;D state: republish now. */
    static void refresh(Player p) {
        try { publish(p, false); } catch (RuntimeException headless) { /* never break the activity */ }
    }

    public void onLogin(Player p) { publish(p, true); }

    public void playerTick(Player p) {
        Object last = p.getTemporaryAttributtes().get(LAST);
        long now = Native950Dnd.now();
        if (!(last instanceof Long) || now < (Long) last || now - (Long) last >= PUBLISH_EVERY * 600L) {
            publish(p, false);
            Native950Minigames.refresh(p);
        }
    }

    public String describe(Player p) { return ""; }
}
