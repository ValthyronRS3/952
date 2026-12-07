package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * SKILLS11P2 hunter - SHARED CAPABILITY "provoked creatures fighting back" (owner: hunter; AGENT-BRIEF ownership matrix).
 *
 * <p>Some Hunter creatures have no Attack option ("They have a combat level of 40, but cannot be attacked. They will however
 * become aggressive after being teased and attack the player" - wiki Spined larupia; Horned graahk, Sabre-toothed kyatt;
 * Pitfall trapping: "The creature will often jump over the pit and attack you"). The native combat catalogue refuses every
 * definition without an Attack option, so this class builds the creature's profile itself from
 * {@code resources/native950/hunter-provoked-950.tsv} (wiki level, cache max-hit store 641 re-checked, cache accuracy/armour/
 * speed/class) and drives it with the same pattern as {@link Native950SlayerStrykewyrms}: register the NPC with the native
 * combat owner, then {@link Native950MeleeCombat#provoke}. The provoking player's own target entry is dropped straight after
 * the provoke, so the creature attacks through the ordinary NPC swing (hit chance, prayers, death, damage pipeline) while the
 * player can never hit it back (no auto-retaliate, no ability target) - "cannot be attacked".
 *
 * <p>API for other techniques: {@link #provoke(Player, NPC)} (returns a refusal or null), {@link #calm(NPC)} (the creature
 * stops attacking and stays where it is), {@link #engaged(NPC, Player)}, {@link #handles(int)}. Adding a creature = one row in
 * the TSV (its cache melee store / 10 must equal the row's max hit, the npccombat verifier rule, or the row is refused).
 */
public final class Native950HunterProvoked {
    static final class Row {
        final int npcId, combatLevel, attack, defence, lifePoints, maxHitLp; final String name, wikiPage;
        Row(int npcId, String name, int combatLevel, int attack, int defence, int lifePoints, int maxHitLp, String wikiPage) {
            this.npcId = npcId; this.name = name; this.combatLevel = combatLevel; this.attack = attack; this.defence = defence;
            this.lifePoints = lifePoints; this.maxHitLp = maxHitLp; this.wikiPage = wikiPage;
        }
    }
    private static final Map<Integer, Row> ROWS = load();
    static final int RESPAWN_TICKS = 100;

    private Native950HunterProvoked() { }

    static Map<Integer, Row> rows() { return ROWS; }
    public static boolean handles(int npcId) { return ROWS.containsKey(npcId); }

    private static Integer param(NPCDefinitions d, int key) {
        Object v = d == null || d.clientScriptData == null ? null : d.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : null;
    }

    /** The creature's native profile, or null when its definition drifted from the row (pin, name, level, melee store). */
    static Native950NpcCombatProfile profile(int npcId) {
        Row r = ROWS.get(npcId);
        if (r == null || !Native950HunterAssets.verified("npc", npcId)) return null;
        NPCDefinitions d;
        try { d = NPCDefinitions.getNPCDefinitions(npcId); } catch (RuntimeException e) { return null; }
        Integer store = param(d, 641), accuracy = param(d, 29), armour = param(d, 2865), speed = param(d, 14), cls = param(d, 26);
        if (d == null || !r.name.equals(d.getName()) || d.combatLevel != r.combatLevel || store == null || store / 10 != r.maxHitLp
                || accuracy == null || armour == null || speed == null || cls == null || cls != 1) return null;
        Integer weakness = param(d, 2848);
        return new Native950NpcCombatProfile(npcId, d.size, d.combatLevel, Math.max(1, r.lifePoints / 10), r.attack, r.defence,
                Math.max(1, r.maxHitLp / 10), speed, 3, RESPAWN_TICKS, -1, -1, -1,
                (int) Math.round(accuracy / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ACCURACY_RATING_DIVISOR),
                (int) Math.round(armour / com.rs.game.player.combat.rs2.Rs2ValthyronCacheBonuses.NPC_ARMOUR_RATING_DIVISOR),
                d.getName(), true, true, true, 0, armour, accuracy, cls, weakness == null ? -1 : weakness, null,
                Native950CombatStyles.MELEE, 1, false, true, Native950CombatStyles.MELEE, 641, r.maxHitLp);
    }

    private static Native950MeleeCombat combat() { return Native950World.getInstance().nativeCombat(); }

    /** Registers (once) and provokes the creature onto the player; null = it now attacks the player. World thread. */
    public static String provoke(Player player, NPC npc) {
        if (player == null || npc == null || !handles(npc.getId())) return "That creature cannot attack you.";
        Native950MeleeCombat c = combat();
        if (c == null) return "That creature cannot attack you right now.";
        Native950MeleeCombat.Fighter f = c.fighters.get(npc);
        // An idle fighter is re-registered so its leash home is where it was teased (the creature roams between teases).
        if (f != null && f.fight == null && f.target == null && npc.getNative950CombatProfile() != null) {
            f = new Native950MeleeCombat.Fighter(npc, npc.getNative950CombatProfile());
            c.fighters.put(npc, f);
        }
        if (f == null) {
            Native950NpcCombatProfile profile = profile(npc.getId());
            if (profile == null) return "That creature cannot attack you right now.";
            c.register(npc, profile);
            f = c.fighters.get(npc);
            if (f == null) return "That creature cannot attack you right now.";
        }
        String refusal = c.provoke(player, npc);
        if (refusal != null) return refusal;
        // "cannot be attacked": the creature keeps its target, the player gets no target (no auto-retaliate, no abilities).
        if (c.targets.get(player) == f) c.targets.remove(player);
        return null;
    }

    /** Re-provokes after {@code ticks} (e.g. once a jump across a pit has landed); silently ignored if it cannot. */
    public static void provokeLater(final Player player, final NPC npc, int ticks) {
        WorldTasksManager.schedule(new WorldTask() {
            @Override public void run() {
                if (player.isActive() && !player.hasFinished() && !player.isDead() && !npc.hasFinished() && !npc.isDead()) provoke(player, npc);
            }
        }, Math.max(0, ticks));
    }

    /** The creature is attacking this player. */
    public static boolean engaged(NPC npc, Player player) {
        Native950MeleeCombat c = combat();
        Native950MeleeCombat.Fighter f = c == null || npc == null ? null : c.fighters.get(npc);
        return f != null && f.fight == null && f.target == player && player != null && f.retaliating;
    }

    /** Stops the creature's attack where it stands (it fell into a pit, lost interest, or is being led again). */
    public static void calm(NPC npc) {
        Native950MeleeCombat c = combat();
        Native950MeleeCombat.Fighter f = c == null || npc == null ? null : c.fighters.get(npc);
        if (f == null || f.fight != null) return;
        Player target = f.target;
        if (target != null && c.targets.get(target) == f) c.targets.remove(target);
        f.target = null; f.attacking = false; f.retaliating = false; f.returning = false; f.approachTicks = 0; f.followFailures = 0;
        npc.setNative950CombatEngaged(false); npc.resetWalkSteps(); npc.setNextFaceEntity(null); npc.setAttackedBy(null);
    }

    private static Map<Integer, Row> load() {
        Map<Integer, Row> out = new LinkedHashMap<Integer, Row>();
        try (InputStream in = Native950HunterProvoked.class.getResourceAsStream("/native950/hunter-provoked-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 provoked creature table");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t", -1);
                Row row = new Row(Integer.parseInt(c[0]), c[1], Integer.parseInt(c[2]), Integer.parseInt(c[3]), Integer.parseInt(c[4]),
                        Integer.parseInt(c[5]), Integer.parseInt(c[6]), c[7]);
                if (row.lifePoints % 10 != 0 || row.maxHitLp < 1) throw new IllegalStateException("Bad provoked row: " + line);
                out.put(row.npcId, row);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        return Collections.unmodifiableMap(out);
    }
}
