package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.function.IntConsumer;
import java.util.function.LongSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * BIG8 "dnd": the shared core of every Distraction and Diversion (RS3 wiki "Distractions and Diversions", fetched
 * 27 Sep 2026).
 *
 * <p><b>Resets</b> (wiki "Resets"): daily every day at 00:00 UTC; weekly every Wednesday at 00:00 UTC; monthly on the
 * 1st of each month at 00:00 UTC. A participation is recorded as the index of the period it happened in plus a count, so
 * a reset needs no timer: a new period simply reads as "unused".
 *
 * <p><b>Save</b>: feature tag {@link #TAG} (90) holds a small versioned key/value map (string -> long) that every D&D
 * shares. Old saves have no tag and read as "never played". Unknown keys survive a load/save.
 */
final class Native950Dnd {
    /** Feature-state tags owned by this pass: 90 = the key/value map below; 91-99 reserved. */
    static final int TAG = 90;
    private static final int VERSION = 1, MAX_KEYS = 512;
    static final long DAY_MS = 86_400_000L;
    /** Test seam: the wall clock (ms since the epoch, UTC). */
    static volatile LongSupplier clock = System::currentTimeMillis;

    enum Period { DAILY, WEEKLY, MONTHLY, NONE }

    private Native950Dnd() { }

    static long now() { return clock.getAsLong(); }

    /** Index of the period containing {@code ms}. Weeks start Wednesday 00:00 UTC (1 Jan 1970 was a Thursday). */
    static long periodIndex(Period period, long ms) {
        long day = Math.floorDiv(ms, DAY_MS);
        switch (period) {
            case DAILY: return day;
            case WEEKLY: return Math.floorDiv(day + 1, 7); // day -1 (31 Dec 1969) was a Wednesday
            case MONTHLY: {
                Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT);
                c.setTimeInMillis(ms);
                return c.get(Calendar.YEAR) * 12L + c.get(Calendar.MONTH);
            }
            default: return 0;
        }
    }

    /** Milliseconds until the next reset of {@code period}. */
    static long untilReset(Period period, long ms) {
        long next;
        switch (period) {
            case DAILY: next = (Math.floorDiv(ms, DAY_MS) + 1) * DAY_MS; break;
            case WEEKLY: next = ((Math.floorDiv(Math.floorDiv(ms, DAY_MS) + 1, 7) + 1) * 7 - 1) * DAY_MS; break;
            case MONTHLY: {
                Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ROOT);
                c.setTimeInMillis(ms);
                c.set(Calendar.DAY_OF_MONTH, 1); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0);
                c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0); c.add(Calendar.MONTH, 1);
                next = c.getTimeInMillis(); break;
            }
            default: return 0;
        }
        return Math.max(0, next - ms);
    }

    static String duration(long ms) {
        long minutes = Math.max(0, ms) / 60_000L;
        long days = minutes / 1440, hours = (minutes / 60) % 24, mins = minutes % 60;
        if (days > 0) return days + " day" + (days == 1 ? "" : "s") + ", " + hours + " hour" + (hours == 1 ? "" : "s");
        if (hours > 0) return hours + " hour" + (hours == 1 ? "" : "s") + ", " + mins + " minute" + (mins == 1 ? "" : "s");
        return mins + " minute" + (mins == 1 ? "" : "s");
    }

    // ------------------------------------------------------------------ per-player key/value state (tag 90)

    static Map<String, Long> state(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        return decode(raw);
    }

    static Map<String, Long> decode(byte[] raw) {
        Map<String, Long> out = new TreeMap<>();
        if (raw == null || raw.length < 3) return out;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw))) {
            if (in.readUnsignedByte() != VERSION) return out;
            int count = in.readUnsignedShort();
            if (count > MAX_KEYS) return out;
            for (int i = 0; i < count; i++) { String key = in.readUTF(); long value = in.readLong(); out.put(key, value); }
        } catch (IOException corrupt) { return new TreeMap<>(); }
        return out;
    }

    static byte[] encode(Map<String, Long> values) {
        if (values.isEmpty()) return null;
        if (values.size() > MAX_KEYS) throw new IllegalStateException("D&D state too large");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(VERSION); out.writeShort(values.size());
            for (Map.Entry<String, Long> e : values.entrySet()) { out.writeUTF(e.getKey()); out.writeLong(e.getValue()); }
        } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        return bytes.toByteArray();
    }

    static long get(Player p, String key, long fallback) { Long v = state(p).get(key); return v == null ? fallback : v; }
    static long get(Player p, String key) { return get(p, key, 0L); }

    static void put(Player p, String key, long value) {
        Map<String, Long> s = state(p);
        if (value == 0L) s.remove(key); else s.put(key, value);
        Native950FeatureState.put(p, TAG, encode(s));
    }

    static long add(Player p, String key, long delta) { long v = get(p, key) + delta; put(p, key, v); return v; }

    // ------------------------------------------------------------------ participation limits

    /** Times {@code dnd} was played in the current {@code period}. */
    static int used(Player p, String dnd, Period period) {
        if (period == Period.NONE) return 0;
        long at = get(p, dnd + ".period", Long.MIN_VALUE);
        return at == periodIndex(period, now()) ? (int) get(p, dnd + ".count") : 0;
    }

    /** Records one participation in the current period. */
    static void use(Player p, String dnd, Period period) {
        if (period == Period.NONE) return;
        long current = periodIndex(period, now());
        int count = used(p, dnd, period) + 1;
        Map<String, Long> s = state(p);
        s.put(dnd + ".period", current); s.put(dnd + ".count", (long) count);
        Native950FeatureState.put(p, TAG, encode(s));
        Native950DndTrackerVars.refresh(p); // pass 2: the retail D&D tracker shows the new status at once
    }

    /** A reset token or a new period: the participation count of {@code dnd} starts again. */
    static void resetUse(Player p, String dnd) {
        Map<String, Long> s = state(p);
        s.remove(dnd + ".period"); s.remove(dnd + ".count");
        Native950FeatureState.put(p, TAG, encode(s));
        Native950DndTrackerVars.refresh(p);
    }

    static boolean available(Player p, String dnd, Period period, int limit) { return used(p, dnd, period) < limit; }

    // ------------------------------------------------------------------ rewards

    /** Wiki XP exactly (1x server). */
    static void xp(Player p, int skill, double amount) {
        if (amount <= 0) return;
        // pass 2: D&D rewards do not fill Effigy Incubator effigies (wiki "Volatile effigy": D&D XP excluded).
        Native950DndEffigy.REWARD.set(true);
        try { p.getSkills().addXp(skill, amount); } finally { Native950DndEffigy.REWARD.set(false); }
    }

    /** Backpack first, then the bank, then the floor at the player's feet. Returns where it went. */
    static String give(Player p, int id, int amount) {
        if (amount <= 0 || id < 0) return "none";
        if (Native950Skilling.giveItem(p, id, amount)) return "backpack";
        ItemDefinitions type = Native950CacheItems.definition(id);
        com.rs.game.player.Bank bank = p.getBank();
        if (bank != null && type != null && Native950Banking.bankable(type) && (bank.getItem(id) != null || bank.hasBankSpace())) {
            bank.addItem(new Item(id, amount), false);
            p.sendMessage(amount + " x " + itemName(id) + " " + (amount == 1 ? "has" : "have") + " been sent to your bank.");
            return "bank";
        }
        World.addGroundItem(new Item(id, amount), new WorldTile(p), p, true, 60, 0, false);
        p.sendMessage(amount + " x " + itemName(id) + " " + (amount == 1 ? "falls" : "fall") + " to the ground.");
        return "floor";
    }

    static int carried(Player p, int id) {
        return p.getInventory().getItems().getNumberOf(id);
    }

    static boolean take(Player p, int id, int amount) {
        if (amount <= 0) return true;
        if (carried(p, id) < amount) return false;
        p.getInventory().deleteItem(id, amount);
        return true;
    }

    static String itemName(int id) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        return d == null || d.getName() == null ? "item" : d.getName();
    }

    // ------------------------------------------------------------------ cache identity pins

    static void requireItem(int id, String name) {
        if (Cache.STORE == null) return;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || !name.equalsIgnoreCase(d.getName())) throw new IllegalStateException("item " + id + " is not " + name + " (" + (d == null ? null : d.getName()) + ")");
    }
    static void requireNpc(int id, String name) {
        if (Cache.STORE == null) return;
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null || !name.equalsIgnoreCase(d.getName())) throw new IllegalStateException("npc " + id + " is not " + name + " (" + (d == null ? null : d.getName()) + ")");
    }
    static void requireObject(int id, String name) {
        if (Cache.STORE == null) return;
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null || !name.equalsIgnoreCase(d.name)) throw new IllegalStateException("object " + id + " is not " + name + " (" + (d == null ? null : d.name) + ")");
    }

    // ------------------------------------------------------------------ dialogue helpers

    static void talk(Player p, NPC npc, List<Step> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> script, () -> npc == null || (!npc.hasFinished() && p.withinDistance(npc, 16))));
    }
    static void talk(Player p, List<Step> script) { talk(p, null, script); }

    static int npcOption(NPC n, String label) {
        for (int i = 1; i <= 5; i++) if (label.equalsIgnoreCase(n.getNative950MenuOption(i))) return i;
        return -1;
    }
    static boolean isOption(NPC n, int option, String label) { return n != null && label.equalsIgnoreCase(n.getNative950MenuOption(option)); }

    static String objectOption(com.rs.game.WorldObject o, int option) {
        String[] options = o == null ? null : o.getDefinitions().options;
        return options == null || option < 1 || option > options.length ? null : options[option - 1];
    }

    /** Every trainable skill in the lamp order used by the skill chooser (engine skill ids). */
    static final int[] SKILLS = {Skills.ATTACK, Skills.STRENGTH, Skills.RANGE, Skills.MAGIC, Skills.DEFENCE, Skills.HITPOINTS,
            Skills.PRAYER, Skills.AGILITY, Skills.HERBLORE, Skills.THIEVING, Skills.CRAFTING, Skills.RUNECRAFTING, Skills.MINING,
            Skills.SMITHING, Skills.FISHING, Skills.COOKING, Skills.FIREMAKING, Skills.WOODCUTTING, Skills.FLETCHING, Skills.SLAYER,
            Skills.FARMING, Skills.CONSTRUCTION, Skills.HUNTER, Skills.SUMMONING, Skills.DUNGEONEERING, Skills.DIVINATION,
            Skills.INVENTION, Skills.ARCHAEOLOGY, Skills.NECROMANCY};

    static String skillName(int skill) { return Skills.SKILL_NAME[skill]; }

    /**
     * A paged chatbox skill chooser (APPROXIMATION of the retail skill-select interface, as the quest lamps do).
     * {@code chosen} runs once with the engine skill id.
     */
    static Step chooseSkill(String title, int[] skills, IntConsumer chosen) {
        return chooseSkillPage(title, skills, 0, chosen);
    }

    private static Step chooseSkillPage(String title, int[] skills, int from, IntConsumer chosen) {
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        int shown = Math.min(skills.length - from, skills.length - from > 5 ? 4 : 5);
        for (int i = 0; i < shown; i++) {
            final int skill = skills[from + i];
            labels.add(skillName(skill));
            branches.add(steps(perform(() -> chosen.accept(skill))));
        }
        if (from + shown < skills.length) {
            final int next = from + shown;
            labels.add("More...");
            branches.add(steps(act(() -> steps(chooseSkillPage(title, skills, next, chosen)))));
        }
        return menuOf(title, labels, branches);
    }

    @SuppressWarnings("unchecked")
    static Step menuOf(String title, List<String> labels, List<List<Step>> branches) {
        return menu(title, labels.toArray(new String[0]), branches.toArray(new List[0]));
    }

    /** The player's lowest skill by experience (ties: the first in the skill order), as Tears of Guthix picks it. */
    static int lowestSkill(Player p) {
        int best = -1; double xp = Double.MAX_VALUE;
        for (int s = 0; s < Skills.SKILL_COUNT; s++) {
            double x = p.getSkills().getXp(s);
            if (x < xp) { xp = x; best = s; }
        }
        return best;
    }

    /** A D&D event NPC (star sprite, evil tree roots, ...): an authored native NPC the NPC view publishes. */
    static NPC spawnNpc(int id, WorldTile tile, int wander) {
        World.getRegion(tile.getRegionId(), true);
        NPC npc = NPC.createNative950Diagnostic(id, new WorldTile(tile));
        Native950World.getInstance().addAuthoredNpc(npc, null, wander);
        return npc;
    }

    static void despawnNpc(NPC npc) {
        if (npc == null) return;
        Native950World.getInstance().removeAuthoredNpc(npc);
        if (!npc.hasFinished()) { World.removeNative950Npc(npc); npc.finish(); }
    }

    /**
     * A quest requirement of a D&D: enforced when this port implements the quest; waived when it does not (the quest
     * cannot be completed here, so the D&D would otherwise be unreachable - the same standing rule as the transport
     * networks). Unknown names are waived too.
     */
    static boolean questDone(Player p, String name) {
        try {
            for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
                if (name.equalsIgnoreCase(q.name)) return !Native950QuestRegistry.implemented(q.key) || Native950QuestRegistry.status(p, q.key) == 2;
        } catch (RuntimeException | LinkageError unavailable) { return true; }
        return true;
    }

    /** Strict: true only when this port implements the quest and the player has completed it (used for bonuses). */
    static boolean questCompleted(Player p, String name) {
        try {
            for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
                if (name.equalsIgnoreCase(q.name)) return Native950QuestRegistry.implemented(q.key) && Native950QuestRegistry.status(p, q.key) == 2;
        } catch (RuntimeException | LinkageError unavailable) { return false; }
        return false;
    }

    static int questPoints(Player p) { try { return Native950QuestRegistry.questPoints(p); } catch (RuntimeException | LinkageError e) { return 0; } }

    static double totalXp(Player p) { double t = 0; for (int s = 0; s < Skills.SKILL_COUNT; s++) t += p.getSkills().getXp(s); return t; }

    static List<Player> playersNear(WorldTile t, int radius) {
        List<Player> out = new ArrayList<>();
        for (Player p : World.getPlayers())
            if (p != null && p.isNative950() && !p.hasFinished() && p.getPlane() == t.getPlane() && p.withinDistance(t, radius)) out.add(p);
        return Collections.unmodifiableList(out);
    }
}
