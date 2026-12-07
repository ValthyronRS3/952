package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * BOSSAUTH gwd1: the generals' lore books are per-player scenery, not ground items. Wiki "The Glory of General Graardor"
 * (rev 37014623): "This book will always appear to players who haven't picked it up yet, and even if CoinShare is
 * active. The book does not appear in the area loot interface because it generates as a piece of scenery that must be
 * interacted with to collect"; the same for "Zilyana's Notes" (rev 37022970) and "Razulei's Tale" (rev 37019620), each
 * "Dropped to all players in the room, alongside one of the unique drops" (boss drop tables).
 * <p>Cache 2721: the wrapper locs 75466 (Graardor, varbit 15169), 75464 (Zilyana, varbit 15155) and 75465 (K'ril,
 * varbit 15157) transform to [book, -1] - varbit 0 shows the book (75471 / 75469 / 75470, option "Take"), 1 hides it - so
 * the server spawns ONE wrapper at the kill and shows it per player through the varbit: every player in the room who does
 * not own the book sees it and can Take it once; owners never see it. The wrapper's lifetime is unpublished (APPROXIMATED,
 * {@value #LIFETIME_TICKS} ticks, the 2-minute visibility of ordinary loot).
 */
final class Native950BGwdGeneralJournal {
    /** faction -> {wrapper loc, varbit, book loc, book item} (0 Graardor, 1 Zilyana, 3 K'ril; Kree'arra keeps the shared path). */
    static final int[][] BOOKS = {{75466, 15169, 75471, 25042}, {75464, 15155, 75469, 25040}, null, {75465, 15157, 75470, 25041}};
    static final int LIFETIME_TICKS = 200;
    private static final Map<Native950BossObjects.Handle, Drop> LIVE = new IdentityHashMap<Native950BossObjects.Handle, Drop>();

    private static final class Drop {
        final Native950BossBattle battle; final int[] book; final Set<Player> eligible = Collections.newSetFromMap(new IdentityHashMap<Player, Boolean>());
        Drop(Native950BossBattle battle, int[] book) { this.battle = battle; this.book = book; }
    }

    private Native950BGwdGeneralJournal() { }

    static boolean handles(int faction) { return faction >= 0 && faction < BOOKS.length && BOOKS[faction] != null; }

    /** The unique/hilt roll's lore book: one wrapper at the kill, visible to every player in the room who lacks the book. */
    static void drop(Native950Gwd1Room room, Native950BossBattle battle, NPC killed, Native950BossLoot.Kit kit) {
        int[] book = BOOKS[room.faction];
        if (battle == null || battle.closed() || killed == null) return;
        prune();
        WorldTile at = new WorldTile(killed.getCoordFaceX(killed.getSize()), killed.getCoordFaceY(killed.getSize()), killed.getPlane());
        WorldTile source = battle.instance() == null ? at : Native950BossAreas.sourceOf(battle.instance(), at);
        Native950BossObjects.Handle handle = battle.placeObject(book[0], 10, 0, source, LIFETIME_TICKS);
        Drop drop = new Drop(battle, book);
        for (Player p : battle.roster().members()) {
            if (p == null || p.isDead() || p.hasFinished() || battle.arena() == null || !battle.arena().contains(p)) continue;
            boolean owns = kit.owns(p, book[3]);
            Native950BossPresentation.var(p, book[1], owns ? 1 : 0, true);
            if (!owns) drop.eligible.add(p);
        }
        LIVE.put(handle, drop);
    }

    /** Option 1 ("Take") on a live wrapper this player may take. */
    static boolean accepts(Player p, WorldObject o, int option) { return option == 1 && find(p, o) != null; }

    static void take(Player p, WorldObject o) {
        Drop drop = find(p, o);
        if (drop == null) return;
        if (!Native950Skilling.giveItem(p, drop.book[3], 1)) { p.sendMessage("You don't have enough inventory space."); return; }
        drop.eligible.remove(p);
        Native950BossPresentation.var(p, drop.book[1], 1, true);
    }

    private static Drop find(Player p, WorldObject o) {
        if (p == null || o == null) return null;
        for (Map.Entry<Native950BossObjects.Handle, Drop> e : LIVE.entrySet()) {
            Native950BossObjects.Handle h = e.getKey(); Drop d = e.getValue();
            if (!h.live() || h.object() == null || o.getId() != d.book[0] || !h.object().matches(o) || !d.eligible.contains(p)) continue;
            return d;
        }
        return null;
    }
    private static void prune() {
        for (Native950BossObjects.Handle h : new ArrayList<Native950BossObjects.Handle>(LIVE.keySet())) if (!h.live()) LIVE.remove(h);
    }
    static int liveDrops() { prune(); return LIVE.size(); }
}
