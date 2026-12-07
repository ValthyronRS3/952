package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;

import java.util.Arrays;
import java.util.List;

/**
 * The state half of a quest module (FRAMEWORK 2.2 + 19.6): stages straight from the cache var row, the
 * legal/valid/at/set/publish idiom, the malformed-row policy ({@link Native950QuestStates}), the journal frame,
 * the reward lines and cache verification. A quest extends this, lists its ids, and adds its hooks.
 *
 * <pre>
 * final class Native950QDemonSlayer extends Native950QuestBase {
 *     Native950QDemonSlayer() { super(2, 76, "Demon Slayer"); }                // key, definition id, cache name (pinned)
 *     protected boolean legal(int stage, int flags) { ... every (stage, flags) this quest writes ... }
 *     protected List&lt;String&gt; journal(Player p, int stage, int flags) { ... one branch per stage ... }
 * }
 * </pre>
 *
 * <p><b>Stages</b> are the quest variable's own values: {@link #started()} and {@link #completed()} come from
 * the definition's var row; intermediate values from what the cache attaches to the variable
 * ({@code understand/quest-morphs.json}). Anything the cache does not publish goes into the 31-bit flags; bit 30
 * ({@link Native950QuestRewards#DELIVERED}) belongs to the framework and may only be set at or above the
 * completed stage ({@link #legalRow}), so {@link #legal} never sees it.
 *
 * <p><b>Publishing</b> writes the server VarsManager AND the wire. A varbit quest is published with a VARBIT
 * packet (only its own bits): many quests share one varp on different bits, and writing the whole varp from
 * server memory could clobber another quest's bits on the client.
 */
abstract class Native950QuestBase implements Native950QuestModule {
    private final int key, definitionId;
    private final String cacheName;
    private Object verifiedStore;

    /** Constructors must stay trivial: modules are built reflectively inside the registry's class initialiser. */
    protected Native950QuestBase(int key, int definitionId, String cacheName) {
        this.key = key; this.definitionId = definitionId; this.cacheName = cacheName;
    }

    @Override public final int key() { return key; }
    final int definitionId() { return definitionId; }
    final String cacheName() { return cacheName; }

    // ---- the cache var row ----------------------------------------------------------------------------------
    final Native950QuestCatalog.Quest definition() {
        Native950QuestCatalog.Quest q = Native950QuestCatalog.get(key);
        if (q == null) throw new IllegalStateException("Quest " + key + " is not in the catalogue");
        return q;
    }
    private int[] varRow() {
        Native950QuestCatalog.Quest q = definition();
        if (q.varps.size() + q.varbits.size() != 1) throw new IllegalStateException("Quest " + key + " has " + (q.varps.size() + q.varbits.size()) + " state variables");
        return q.varps.isEmpty() ? q.varbits.get(0) : q.varps.get(0);
    }
    /** True when the quest variable is a varbit (else a varp). */
    final boolean varbit() { return definition().varps.isEmpty(); }
    /** The quest variable's id (varp or varbit). */
    final int variable() { return varRow()[0]; }
    /** The cache's "started" value. */
    final int started() { return varRow()[1]; }
    /** The cache's "completed" value; the client treats anything at or above it as finished. */
    final int completed() { return varRow()[2]; }

    // ---- state -------------------------------------------------------------------------------------------------
    final int stage(Player p) { return Native950QuestProgress.stage(p, key); }
    final int flags(Player p) { return Native950QuestProgress.flags(p, key); }
    /** Every (stage, flags) pair this quest ever writes; the framework's DELIVERED bit is already removed. */
    protected abstract boolean legal(int stage, int flags);
    /** {@link #legal} plus the framework rule: DELIVERED only at or above the completed stage. */
    final boolean legalRow(int stage, int flags) {
        if (flags < 0) return false;
        if ((flags & Native950QuestRewards.DELIVERED) != 0 && stage < completed()) return false;
        return legal(stage, flags & ~Native950QuestRewards.DELIVERED);
    }
    /** Legal, or warned once per session (the malformed-row policy). */
    final boolean valid(Player p) {
        int s = stage(p), f = flags(p);
        if (legalRow(s, f)) return true;
        Native950QuestStates.warnOnce(p, key, s, f);
        return false;
    }
    /** Valid and exactly at {@code stage}: the precondition of every transition. */
    final boolean at(Player p, int stage) { return valid(p) && stage(p) == stage; }
    /** Quest flags without the framework's DELIVERED bit. */
    final int questFlags(Player p) { return flags(p) & ~Native950QuestRewards.DELIVERED; }
    /** The exchange state word: stage above all 31 flag bits. Pass it as {@code () -> word(p)} to {@link Native950QuestExchange}. */
    final long word(Player p) { return ((long) stage(p) << 32) | (flags(p) & 0xffffffffL); }

    @Override public int status(Player p) {
        int s = stage(p), f = flags(p);
        if (!legalRow(s, f)) { Native950QuestStates.warnOnce(p, key, s, f); return Native950QuestStates.unsupportedStatus(s); }
        return s >= completed() ? 2 : s > 0 ? 1 : 0;
    }

    /**
     * The quest's own start after {@link Native950QuestRegistry#start}'s requirement gate: ready, not started,
     * a legal row, requirements met again, then the cache's started value is written and published.
     */
    @Override public boolean start(Player p) {
        if (!Native950QuestReach.ready(p) || stage(p) != 0 || !valid(p) || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(key))) return false;
        verifyCacheBindings();
        set(p, started(), 0); // a fresh start carries no flags; a quest that keeps stage-0 flags overrides start
        return true;
    }

    /**
     * Writes the row and publishes it. Refuses (throws) an illegal row BEFORE anything changes: compute the
     * next state before an exchange, never inside a commit that could fail (FRAMEWORK P12).
     */
    final void set(Player p, int stage, int flags) {
        if (!legalRow(stage, flags) && !(stage == 0 && flags == 0))
            throw new IllegalArgumentException("Quest " + key + " would write an illegal row " + stage + "/" + flags);
        Native950QuestProgress.set(p, key, stage, flags);
        publish(p);
        Native950Quests.progressChanged(p);
        refreshGuide(p);
    }

    /**
     * Yellow quest-helper arrow for the current objective. Override {@link #guideTarget} to enable it.
     * Called from {@link #set}, and should also be called from {@link #onLogin} while the quest is active.
     */
    void refreshGuide(Player p) {
        if (p == null || !valid(p)) return;
        int s = stage(p);
        if (s <= 0 || s >= completed()) {
            Native950QuestGuide.clearIfOwned(p, key);
            return;
        }
        Native950QuestGuide.Target t = guideTarget(p);
        if (t == null) return;
        Native950QuestGuide.aimResolved(p, key, q -> t);
    }

    /**
     * Next helper target, or {@code null} when this quest has no helper / nothing to point at.
     * Returning null does <em>not</em> clear another quest's arrow.
     */
    Native950QuestGuide.Target guideTarget(Player p) { return null; }

    /** The value published for the current row: the stage, or the started value for a malformed row. */
    int publishedStage(Player p) {
        int s = stage(p), f = flags(p);
        return legalRow(s, f) ? s : Native950QuestStates.unsupportedPublished(s, started());
    }

    /** Server VarsManager and the wire; then {@link #extraVars}. Cheap, idempotent, no state change (it runs at login and when the list opens). */
    @Override public void publish(Player p) {
        if (p == null || p.getVarsManager() == null || Cache.STORE == null) return;
        int value = publishedStage(p);
        if (varbit()) writeBit(p, variable(), value); else write(p, variable(), value);
        extraVars(p);
    }
    /** Sub-state varps/varbits this quest drives (a crate that jiggles for this player, a lever row). */
    protected void extraVars(Player p) { }

    /** Writes a varp to the VarsManager and the wire. */
    static void write(Player p, int varp, int value) {
        p.getVarsManager().setVar(varp, value);
        if (live(p)) p.getRealChannel().write(Native950Packets.varp(varp, value));
    }
    /** Writes ONE varbit (never the whole base varp) to the VarsManager and the wire; a value wider than the varbit is refused. */
    static void writeBit(Player p, int varbit, int value) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(varbit);
        int width = d.endBit - d.startBit + 1;
        long mask = width >= 32 ? 0xffffffffL : (1L << width) - 1;
        if (value < 0 || value > mask) throw new IllegalArgumentException("Varbit " + varbit + " cannot hold " + value + " (" + width + " bits)");
        p.getVarsManager().setVarBit(varbit, value);
        if (live(p)) p.getRealChannel().write(value <= 255 ? Native950Packets.varbitSmall(varbit, value) : Native950Packets.varbitLarge(varbit, value));
    }
    static boolean live(Player p) { return p.isNative950() && p.getRealChannel() != null && p.getRealChannel().isActive(); }

    // ---- journal and rewards -----------------------------------------------------------------------------------
    @Override public final List<String> journal(Player p) {
        if (!valid(p)) return Arrays.asList("This saved quest state is not supported by the current quest implementation.",
                "It has been kept unchanged; the quest cannot be advanced, restarted or rewarded from it.");
        return journal(p, stage(p), questFlags(p));
    }
    /** One branch per stage (lines are not wrapped by the journal: keep them short). The complete branch starts with {@code <col=ffcc66>QUEST COMPLETE!</col>}. */
    protected abstract List<String> journal(Player p, int stage, int flags);

    /** The completion screen's lines below the quest points: params 7818-7822 then 7823, plus {@link #owedLine} while rewards are owed. */
    @Override public String rewards(Player p) {
        Native950QuestCatalog.Quest q = definition();
        StringBuilder out = new StringBuilder();
        for (int param : new int[]{7818, 7819, 7820, 7821, 7822, 7823}) {
            String text = q.text(param);
            if (text.isEmpty()) continue;
            if (out.length() > 0) out.append("<br>");
            out.append(text);
        }
        if (p != null && Native950QuestRewards.owed(p, this)) { if (out.length() > 0) out.append("<br>"); out.append(owedLine(p)); }
        return out.toString();
    }
    /** What the completion screen says while rewards wait for a backpack with room (local wording; say who holds them). */
    protected String owedLine(Player p) { return "Make room in your backpack, then collect your reward from the quest giver."; }

    // ---- cache ---------------------------------------------------------------------------------------------------
    /** The pin file {@code quest-<key>-950.properties} (required), the catalogue identity, then {@link #verifyMore}. */
    @Override public synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        Native950QuestPinFile.verify(Native950QuestPinFile.resource(key));
        Native950QuestCatalog.Quest q = definition();
        if (q.id != definitionId || !cacheName.equals(q.name)) throw new IllegalStateException("Quest " + key + " identity changed: definition " + q.id + " \"" + q.name + "\"");
        varRow();
        // 952 (cache 2779): wording and names the quest pins may have been edited (The Blood Pact's reward text was).
        // The quest still runs on the ids it names, so the difference is reported once instead of switching the quest off.
        try { verifyMore(q); }
        catch (RuntimeException drift) {
            if (!com.rs.network.protocol.modern950.Root952.active()) throw drift;
            System.out.println("[Valthyron952] quest " + cacheName + " (key " + key + ") runs although its cache check differs: " + drift.getMessage());
        }
        verifiedStore = Cache.STORE;
    }
    /** Every other identity this quest relies on: NPC/object/item names, multi-NPC and multiloc tables, reward text. Throw on drift. */
    protected void verifyMore(Native950QuestCatalog.Quest definition) { }

    /** Per-viewer publication of this module's own {@link #spawns()} rows ({@link Native950QuestSpawns.Spawn#shownTo}); override and combine for more. */
    @Override public boolean visible(Player viewer, com.rs.game.npc.NPC n) { return Native950QuestSpawns.visible(this, viewer, n); }

    /** Completed with rewards delivered. */
    @Override public int[] completedState() { return new int[]{completed(), Native950QuestRewards.DELIVERED}; }

    @Override public String describe(Player p) {
        int s = stage(p), f = flags(p);
        return cacheName + " (key " + key + "): stage " + s + " flags " + f + (legalRow(s, f) ? "" : " (MALFORMED)") + ", status " + status(p)
                + (Native950QuestRewards.owed(p, this) ? ", rewards owed" : "") + ", " + Native950QuestAux.describe(p, key);
    }

    @Override public void onLogin(Player p) {
        if (p != null && valid(p)) {
            int s = stage(p);
            if (s > 0 && s < completed()) refreshGuide(p);
        }
    }

    @Override public void onLogout(Player p) {
        Native950QuestGuide.clearIfOwned(p, key);
    }

    @Override public void refreshHelper(Player p) { refreshGuide(p); }
}
