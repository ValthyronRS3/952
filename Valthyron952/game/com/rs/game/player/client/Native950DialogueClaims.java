package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.EntityStrategy;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Round 6 (stream {@code dialogue}): native owners for NPC options whose only route was the legacy
 * 910 {@code NPCHandler} chain, where that chain either crashes for a native player or shadows the
 * wiki transcript with 910 or private-server content.
 *
 * <p><b>Grand Exchange clerks and the Tutor.</b> Every branch the legacy chain has for a name
 * containing "grand exchange" dereferences {@code player.getGEManager()}, which is null for a native
 * player (only the legacy constructor builds it, {@code Player.java:2267}). From a distance the
 * failure used to escape the tick and close the session (census D1). The clerks' 950 menu is
 * {@code [Exchange|-|Talk to|History|Favourites]}:
 * <ul>
 * <li><b>Exchange</b> keeps the item-sets page {@link Native950ItemSets} already opens for the
 *     910-era clerk ids (goal #32, the Grand Exchange itself, has no verified offer packet yet);
 *     {@link #exchangeOpensSets} is how {@code Native950ItemSets.handles} admits the placed ids;</li>
 * <li><b>Talk to</b> plays the wiki transcript ({@code Transcript:Grand Exchange clerk}, and
 *     {@code Transcript:Grand Exchange Tutor} for 6521) - for the 910-era ids too, whose Talk to
 *     used to open the sets page (the transcript's own "Can you help me with item sets?" is speech
 *     only; Exchange is the sets page);</li>
 * <li><b>History</b> and <b>Favourites</b> answer honestly that there is no Grand Exchange yet.</li>
 * </ul>
 *
 * <p><b>Legacy Talk-to deny-list.</b> Horvik, Lowe, Zaff, Thessalia, Aubury, Wydin, Scavvo and Ellis
 * answer Talk-to with 910 dialogue classes (Thessalia's ends in the 910 makeover interface 729, which
 * the 950 writer drops); the Wise Old Man opens a trivia / donor-outfit store, Pikkupstix says
 * "get lost" and the Druid demands donator status. Their Talk-to now plays the shipped wiki transcript
 * instead; their real services (Trade, Change-clothes, Tan hide) keep their existing native owners
 * because only the Talk slot is claimed here. Bob's Talk slot likewise uses his supplied RS3
 * transcript, including its native shop action; Trade and Repair-all keep their existing owners.
 *
 * <p>Every id is SHA-256 pinned in {@link #PINS} with its 950 name and the menu label this class
 * keys on; {@link #verifyCacheBindings()} re-checks them at startup (called from
 * {@code Native950Transcripts.verifyCacheBindings}, which the cache preflight runs).
 */
public final class Native950DialogueClaims {
    public static final String PINS = "/native950/dialogue-claims-950.properties";
    static final String TALK = "Talk to", HISTORY = "History", FAVOURITES = "Favourites", EXCHANGE = "Exchange";

    enum Kind {
        /** A placed Grand Exchange clerk: Exchange (via item sets), Talk to, History, Favourites. */
        CLERK,
        /**
         * A 910-era clerk id (1419, 2240, 2241, 2593; 2240/2241 are placed by the Varrock overlay)
         * whose Exchange {@link Native950ItemSets} keeps; its Talk to, which used to open the same
         * sets page, now plays the transcript like every other clerk's.
         */
        SETS_CLERK,
        /** The Grand Exchange Tutor, and every deny-listed legacy Talk-to. */
        TALK
    }

    private static final Map<Integer, Kind> CLAIMS = claims();
    private static Object verifiedStore;

    private Native950DialogueClaims() { }

    private static Map<Integer, Kind> claims() {
        Map<Integer, Kind> out = new LinkedHashMap<Integer, Kind>();
        for (int id : new int[] { 24853, 24854, 19911, 19912, 19913, 19914, 19915, 24539, 24540, 24541, 24542 })
            out.put(id, Kind.CLERK);
        for (int id : new int[] { 1419, 2240, 2241, 2593 }) out.put(id, Kind.SETS_CLERK);
        // Grand Exchange Tutor; Horvik, Lowe, Zaff, Thessalia, Aubury, Wydin, Scavvo, Ellis, the Wise
        // Old Man, Pikkupstix, the Druid whose legacy branch is a donator gate, and Bob whose
        // legacy Talk menu replaced his shipped transcript with private-server skilling supplies.
        // Party Pete's legacy class likewise bypassed the native transcript and its greeting receipt.
        for (int id : new int[] { 6521, 549, 550, 546, 548, 5913, 557, 537, 2824, 2253, 6988, 17170, 519, 659 })
            out.put(id, Kind.TALK);
        return Collections.unmodifiableMap(out);
    }

    /** The ids this class claims an option of; measurement and the acceptance read it. */
    public static java.util.Set<Integer> ids() { return CLAIMS.keySet(); }

    static Kind kind(int id) { return CLAIMS.get(id); }

    private static String label(NPC npc, int option) {
        try { return npc.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return null; }
    }

    /** True when this class owns {@code option} (a one-based 950 menu slot) of this NPC. */
    public static boolean handles(NPC npc, int option) {
        if (npc == null || !npc.isNative950() || option < 1 || option > 5) return false;
        Kind kind = CLAIMS.get(npc.getId());
        if (kind == null) return false;
        String label = label(npc, option);
        if (label == null) return false;
        switch (kind) {
            case CLERK:
            case SETS_CLERK: return TALK.equals(label) || HISTORY.equals(label) || FAVOURITES.equals(label);
            default: return TALK.equals(label);
        }
    }

    /**
     * The one line {@code Native950ItemSets.handles} adds: a PLACED clerk's Exchange opens the same
     * sets page the 910-era clerk ids already open, until the Grand Exchange itself (#32) exists.
     */
    public static boolean exchangeOpensSets(NPC npc, int option) {
        return npc != null && npc.isNative950() && CLAIMS.get(npc.getId()) == Kind.CLERK && option == 1
                && EXCHANGE.equals(label(npc, option));
    }

    /** The approach path's dispatch, after the walk: re-checks everything, then answers once. */
    public static void interact(Player player, NPC npc, int option) {
        if (player == null || !player.isNative950() || !handles(npc, option) || !near(player, npc)) return;
        try { verifyCacheBindings(); }
        catch (IllegalStateException drift) {
            // The preflight refuses this at startup; if it still happens, refuse the one click.
            player.sendMessage("That NPC is not available right now.");
            return;
        }
        if (!permitted(player, npc, option)) return;
        String label = label(npc, option);
        if (HISTORY.equals(label) || FAVOURITES.equals(label)) {
            // The native Grand Exchange has owned these pages since 23 Sep 2026. Reach them through
            // its own UI even for a clerk whose id is not on that class's exchange whitelist.
            Native950GrandExchangeUi exchange = Native950GrandExchangeUi.forPlayer(player);
            int page = Native950GrandExchangeUi.pageFor(npc, option);
            if (exchange != null && page > 0) { exchange.open(npc, page); return; }
            player.sendMessage("The Grand Exchange clerk is not available right now.");
            return;
        }
        if (!Native950Transcripts.has(npc)) {
            // No Transcript: page exists for this NPC (the donator-gated Druid): say so rather than
            // play the legacy branch or invent lines.
            player.sendMessage(npc.getName() + " has no conversation yet.");
            return;
        }
        Native950Transcripts.start(player, npc);
    }

    /** The controller gate for the clicked slot, as {@code Native950Shops.interact} applies it. */
    private static boolean permitted(Player p, NPC n, int option) {
        switch (option) {
            case 1: return p.getControlerManager().processNPCClick1(n);
            case 2: return p.getControlerManager().processNPCClick2(n);
            case 3: return p.getControlerManager().processNPCClick3(n);
            case 4: return p.getControlerManager().processNPCClick4(n);
            case 5: return p.getControlerManager().processNPCClick5(n);
            default: return false;
        }
    }

    /** Liveness, identity and reach: the same NPC entity, on the same plane, reachable now. */
    static boolean near(Player p, NPC n) {
        return p != null && p.isNative950() && p.isActive() && !p.hasFinished() && !p.isDead() && !p.isLocked()
                && n != null && n.isNative950() && n.getIndex() >= 0 && !n.hasFinished() && !n.isDead()
                && !n.isCantInteract() && World.getNPCs().get(n.getIndex()) == n && p.getPlane() == n.getPlane()
                && p.withinDistance(n, 3)
                && Native950NpcReach.canInteract(p, n); // r7 reach: a Grand Exchange clerk is served across the desk
    }

    // ------------------------------------------------------------------ cache identity

    /**
     * Every claimed id must still hash to its pin, still carry its pinned name, and still show the
     * label this class keys on in the pinned slot; otherwise the claim would answer a different NPC.
     */
    public static synchronized void verifyCacheBindings() {
        if (verifiedStore == Cache.STORE && verifiedStore != null) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("The paired 950 cache is required");
        Properties pins = pins();
        for (Map.Entry<Integer, Kind> claim : CLAIMS.entrySet()) {
            int id = claim.getKey();
            String key = "npc." + id;
            String expected = pins.getProperty(key);
            if (expected == null) throw new IllegalStateException("Unpinned dialogue claim " + id);
            NativeCacheVerification.requireBinding("DialogueClaims", key, expected, Native950Transcripts.npcDigest(id));
            NPCDefinitions definition = NPCDefinitions.getNPCDefinitions(id);
            NativeCacheVerification.requireBinding("DialogueClaims", key + ".name", pins.getProperty(key + ".name", ""),
                    definition == null || definition.name == null ? "" : definition.name);
            StringBuilder menu = new StringBuilder();
            for (int slot = 0; slot < 5; slot++) {
                String option = definition == null ? null : definition.menuOptions[slot];
                menu.append(slot == 0 ? "" : "|").append(option == null ? "-" : option);
            }
            NativeCacheVerification.requireBinding("DialogueClaims", key + ".menu", pins.getProperty(key + ".menu", ""), menu.toString());
        }
        verifiedStore = Cache.STORE;
    }

    /** Number of pinned claim identities; the acceptance proves it equals the claimed set. */
    public static int pinnedCount() {
        int count = 0;
        for (String key : pins().stringPropertyNames()) if (key.startsWith("npc.") && key.indexOf('.', 4) < 0) count++;
        return count;
    }

    private static Properties pins() {
        Properties loaded = new Properties();
        try (InputStream in = Native950DialogueClaims.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing " + PINS);
            loaded.load(in);
        } catch (IOException failure) { throw new IllegalStateException("Cannot read " + PINS, failure); }
        if (!"1".equals(loaded.getProperty("format")) || !"950".equals(loaded.getProperty("revision")))
            throw new IllegalStateException("Unexpected " + PINS + " format");
        return loaded;
    }
}
