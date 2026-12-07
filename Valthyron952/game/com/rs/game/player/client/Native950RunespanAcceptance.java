package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTasksManager;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Runespan core loop on the paired 950 cache: enter by the portals, floating essence, siphon a creature to breaking point,
 * chip, siphon a node, cross platforms (free to a bigger island, charged otherwise, the elemental wildcard), ladders,
 * Finix's starter runes, per-rune-type points rounding on leaving, the two point shops (hungry hood, massive pouch,
 * portal redirection) with the tag-47 state, and the wiki NPC population. No listener, no save writes.
 */
public final class Native950RunespanAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Runecrafting.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { try (Fixture f = new Fixture()) { f.check(); } return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: Runespan - 117+ cache pins, 346 paired platform/ladder links, " + Native950Runespan.siteCount() + " node sites, "
                + Native950Runespan.pinCount() + " wiki NPC pins; low/mid/high portals with level and redirection gates; floating essence cap 25; "
                + "creature siphon XP, 5-siphon break (+50 essence) and respawn; chipping and its 3-creature rule; node siphon; platforms free to a "
                + "bigger island, charged otherwise, elemental wildcard, level gate; vine/bone ladders; Finix starter runes (354 at 90); per-type "
                + "points rounding on leaving by teleport and by Finix; Finix/Rinsit shops incl. hungry hood 58460 (20,000, real 105, reclaim) and "
                + "massive pouch 24204 (1,000, 90); portal redirection; tag 47 state");
    }

    private static final class Fixture implements AutoCloseable {
        final com.rs.network.modern.Native950GameTransport transport = new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread());
        final EmbeddedChannel channel = new EmbeddedChannel(transport);
        final Player p = Player.createNative950("runespan-probe", new WorldTile(3109, 3152, 3), channel);
        final Native950Containers containers; final List<NPC> npcs = new ArrayList<>();

        Fixture() {
            p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, 1); World.updateEntityRegion(p);
            p.loadMapRegions(); p.setClientHasLoadedMapRegion(); p.resetMasks();
            containers = new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>()).withLegacyDrops()); Native950Skilling.attach(p, containers);
        }

        void check() {
            require(Native950Runespan.linkCount() == 346 && Native950Runespan.siteCount() >= 120 && Native950Runespan.pinCount() == 529, "Runespan tables");
            require(Native950RunespanAssets.pinCount() >= 117, "Runespan pins");
            Native950BossRandom.overrideForTests(() -> Native950BossRandom.scripted(0.0D));
            try {
                portals(); essenceAndCreature(); chipping(); node(); platforms(); ladders(); finixRunes(); leaving(); shops(); population();
            } finally { Native950BossRandom.overrideForTests(null); }
        }

        void portals() {
            level(Skills.RUNECRAFTING, 1);
            WorldObject low = object(Native950Runespan.LOW_PORTAL_TILE, Native950Runespan.LOW_PORTAL);
            WorldObject mid = object(Native950Runespan.MID_PORTAL_TILE, Native950Runespan.MID_PORTAL);
            require(Native950Runecrafting.handles(low, 1) && Native950Runecrafting.handles(mid, 1) && !Native950Runecrafting.handles(low, 2), "Portal claims");
            move(new WorldTile(3096, 3152, 3));
            require(!Native950Runecrafting.start(p, mid, 1) && p.getNextWorldTile() == null, "Mid portal needs 50");
            level(Skills.RUNECRAFTING, 50); require(Native950Runecrafting.start(p, mid, 1) && Native950Runespan.MIDDLE_ARRIVAL.matches(p.getNextWorldTile()), "Mid portal -> middle level");
            move(new WorldTile(3109, 3152, 3)); level(Skills.RUNECRAFTING, 1);
            require(Native950Runecrafting.start(p, low, 1) && Native950Runespan.LOWER_ARRIVAL.matches(p.getNextWorldTile()), "Low portal -> lower level");
            move(Native950Runespan.LOWER_ARRIVAL); require(Native950Runespan.inside(p) && Native950Runespan.floor(p) == 1, "Inside, lower floor");
        }

        void essenceAndCreature() {
            NPC essence = npc(Native950Runespan.FLOATING_ESSENCE, 1, 0);
            require(Native950Runespan.handlesNpc(essence, 1) && !Native950Runespan.handlesNpc(essence, 2), "Floating essence claim");
            Native950Runespan.interactNpc(p, essence, 1); require(p.getInventory().getAmountOf(Native950Runespan.ESSENCE) == 25, "Floating essence gives 25");
            Native950Runespan.interactNpc(p, essence, 1); require(p.getInventory().getAmountOf(Native950Runespan.ESSENCE) == 25, "Floating essence caps at 25");
            NPC essling = npc(15403, 0, 1);
            require(Native950Runespan.handlesNpc(essling, 1) && Native950Runespan.handlesNpc(essling, 3), "Essling claims Siphon and Chip off");
            double xp = p.getSkills().getXp(Skills.RUNECRAFTING);
            Native950Runespan.interactNpc(p, essling, 1);
            for (int i = 0; i < 20 && !essling.hasFinished(); i++) tick();
            require(essling.hasFinished(), "Five siphons break the essling");
            require(p.getInventory().getAmountOf(Native950Runespan.Rune.AIR.item) == 5, "Five air runes: " + p.getInventory().getAmountOf(Native950Runespan.Rune.AIR.item));
            require(p.getInventory().getAmountOf(Native950Runespan.ESSENCE) == 20 + 50, "Essence spent and 50 left by the creature");
            require(Math.abs(p.getSkills().getXp(Skills.RUNECRAFTING) - xp - 5 * 9.5) < 1e-6, "Air essling 9.5 XP per siphon");
            int before = World.getNPCs().size();
            for (int i = 0; i <= Native950Runespan.RESPAWN + 1; i++) WorldTasksManager.processTasks();
            NPC back = null; for (NPC n : World.getNPCs()) if (n != null && n.getId() == 15403 && !n.hasFinished()) back = n;
            require(back != null && World.getNPCs().size() == before + 1, "Essling respawns"); npcs.add(back);
            level(Skills.RUNECRAFTING, 13); NPC fire = npc(15407, 0, -1);
            Native950Runespan.interactNpc(p, fire, 1); tick(); tick(); tick();
            require(p.getInventory().getAmountOf(Native950Runespan.Rune.FIRE.item) == 0, "Fire essling needs 14");
        }

        void chipping() {
            level(Skills.RUNECRAFTING, 99); clearItems();
            List<NPC> ess = new ArrayList<>(); for (int i = 0; i < 4; i++) ess.add(npc(15403, i - 1, 2));
            give(Native950Runespan.Rune.AIR.item, 50);
            require(Native950Runespan.chip(p, ess.get(0), Native950Runespan.Creature.AIR_ESSLING), "Chip");
            int e = p.getInventory().getAmountOf(Native950Runespan.ESSENCE);
            require(e >= 10 && e <= 20 && p.getInventory().getAmountOf(Native950Runespan.Rune.AIR.item) == 40, "Chip: 10 runes for 10-20 essence");
            require(!Native950Runespan.chip(p, ess.get(0), Native950Runespan.Creature.AIR_ESSLING), "Same creature twice refused");
            for (int i = 1; i < 4; i++) require(Native950Runespan.chip(p, ess.get(i), Native950Runespan.Creature.AIR_ESSLING), "Chip other " + i);
            require(Native950Runespan.chip(p, ess.get(0), Native950Runespan.Creature.AIR_ESSLING), "After three others the first can be chipped again");
            clearItems(); require(!Native950Runespan.chip(p, ess.get(1), Native950Runespan.Creature.AIR_ESSLING), "Chip needs 10 runes");
        }

        void node() {
            clearItems(); give(Native950Runespan.ESSENCE, 10); level(Skills.RUNECRAFTING, 1);
            WorldObject cyclone = new WorldObject(70455, 10, 0, p.getX() + 1, p.getY(), 1); World.spawnObject(cyclone);
            require(Native950Runecrafting.handles(cyclone, 1), "Node claim");
            double xp = p.getSkills().getXp(Skills.RUNECRAFTING);
            require(Native950Runecrafting.start(p, cyclone, 1), "Node siphon starts");
            for (int i = 0; i < 4; i++) tick();
            require(p.getInventory().getAmountOf(Native950Runespan.Rune.AIR.item) >= 1 && p.getSkills().getXp(Skills.RUNECRAFTING) - xp >= 19 - 1e-6, "Cyclone: air rune, 19 XP");
            p.getActionManager().forceStop(); World.removeObject(cyclone);
            WorldObject undead = new WorldObject(70471, 10, 0, p.getX() + 1, p.getY(), 1); World.spawnObject(undead);
            require(!Native950Runecrafting.start(p, undead, 1), "Undead soul needs 95"); World.removeObject(undead);
            Native950Runespan.Site site = Native950Runespan.sites().get(0);
            World.getRegion(site.tile.getRegionId(), true); Native950Runespan.spawnNode(site);
            WorldObject spawned = World.getObjectWithType(site.tile, 10);
            require(spawned != null && Native950Runespan.Node.of(spawned.getId()) != null && Native950Runespan.Node.of(spawned.getId()).level <= 17, "Lower-floor node site spawns a lower node");
            World.removeObject(spawned);
        }

        void platforms() {
            clearItems(); level(Skills.RUNECRAFTING, 1);
            // Float platform 3927,6075 (island 47 tiles) <-> 3933,6075 (280 tiles).
            WorldObject small = object(new WorldTile(3927, 6075, 1), 70477), big = object(new WorldTile(3933, 6075, 1), 70477);
            move(new WorldTile(3926, 6075, 1));
            require(Native950Runecrafting.start(p, small, 1) && new WorldTile(3934, 6075, 1).matches(p.getNextWorldTile()), "Free crossing to the bigger island");
            move(new WorldTile(3934, 6075, 1));
            require(!Native950Runecrafting.start(p, big, 1) && p.getNextWorldTile() == null, "Charged crossing needs an air rune");
            give(Native950Runespan.Rune.AIR.item, 3);
            require(Native950Runecrafting.start(p, big, 1) && new WorldTile(3926, 6075, 1).matches(p.getNextWorldTile())
                    && p.getInventory().getAmountOf(Native950Runespan.Rune.AIR.item) == 2, "Crossing to the smaller island takes one air rune");
            move(new WorldTile(3926, 6075, 1));
            clearItems(); give(Native950Runespan.Rune.AIR.item, 2); give(Native950Runespan.Rune.WATER.item, 5); give(Native950Runespan.Rune.FIRE.item, 5); give(Native950Runespan.Rune.MIND.item, 1);
            Item[] cost = Native950Runespan.crossingCost(p, Native950Runespan.Platform.SMALL_MISSILE);
            require(cost != null && cost.length == 2 && cost[0].getId() == Native950Runespan.Rune.MIND.item && cost[1].getId() == Native950Runespan.Rune.WATER.item,
                    "Small missile: mind + the most abundant elemental, ties to the lower rune");
            Native950Runespan.Link link = null;
            for (Native950Runespan.Link l : Native950Runespan.links()) if (l.object == 70481 && !l.free()) { link = l; break; }
            require(link != null, "A charged small missile link");
            WorldObject missile = object(link.from, 70481);
            move(standBeside(link));
            require(!Native950Runecrafting.start(p, missile, 1), "Small missile platform needs 20");
            level(Skills.RUNECRAFTING, 20);
            require(Native950Runecrafting.start(p, missile, 1) && link.land.matches(p.getNextWorldTile()) && p.getInventory().getAmountOf(Native950Runespan.Rune.MIND.item) == 0
                    && p.getInventory().getAmountOf(Native950Runespan.Rune.WATER.item) == 4, "Small missile crossing");
            move(Native950Runespan.LOWER_ARRIVAL);
        }

        /** The tile the reverse crossing lands on is on the platform's own island, beside it. */
        WorldTile standBeside(Native950Runespan.Link l) {
            for (Native950Runespan.Link r : Native950Runespan.links()) if (r.from.matches(l.partner)) return r.land;
            throw new AssertionError("No reverse link");
        }

        void ladders() {
            WorldObject vine = object(new WorldTile(3957, 6107, 1), Native950Runespan.VINE_UP);
            move(new WorldTile(3957, 6106, 1)); level(Skills.RUNECRAFTING, 32);
            require(!Native950Runecrafting.start(p, vine, 1), "Vine ladder needs 33");
            level(Skills.RUNECRAFTING, 33);
            require(Native950Runecrafting.start(p, vine, 1) && new WorldTile(4149, 6105, 1).matches(p.getNextWorldTile()), "Vine ladder -> middle level");
            move(new WorldTile(4149, 6105, 1)); require(Native950Runespan.floor(p) == 2, "Middle floor");
            WorldObject down = object(new WorldTile(4149, 6106, 1), Native950Runespan.VINE_DOWN);
            require(Native950Runecrafting.start(p, down, 1) && new WorldTile(3957, 6106, 1).matches(p.getNextWorldTile()), "Vine ladder down");
            move(Native950Runespan.LOWER_ARRIVAL);
        }

        void finixRunes() {
            clearItems(); level(Skills.RUNECRAFTING, 90); Native950RunespanPoints.setPoints(p, 400);
            require(Native950Runespan.starterCost(90) == 354 && Native950Runespan.starterCost(1) == 6, "Starter rune cost (wiki: 354 at 90)");
            NPC finix = npc(Native950Runespan.FINIX, 0, -2);
            require(Native950Runespan.handlesNpc(finix, 4) && Native950Runespan.handlesNpc(finix, 3), "Finix Buy runes / Teleport");
            Native950Runespan.interactNpc(p, finix, 4);
            require(Native950RunespanPoints.points(p) == 46, "Starter runes cost 354: " + Native950RunespanPoints.points(p));
            for (Native950Runespan.Rune r : Native950Runespan.Rune.values()) require(p.getInventory().getAmountOf(r.item) == 10, "10 " + r);
            require(!Native950Runespan.buyRunes(p), "Once per visit");
        }

        void leaving() {
            // 10 of each rune (354) + 4 air, 2 mind, 1 water which are worth 0.8, 0.8, 0.6 -> 0 more (wiki rounding example).
            give(Native950Runespan.Rune.AIR.item, 4); give(Native950Runespan.Rune.MIND.item, 2); give(Native950Runespan.Rune.WATER.item, 1);
            require(Native950Runespan.carriedPoints(p) == 354 + 0 + 0 + 0 + 0, "Per-type rounding: " + Native950Runespan.carriedPoints(p));
            give(Native950Runespan.ESSENCE, 7);
            NPC finix = npcs.get(npcs.size() - 1);
            Native950Runespan.interactNpc(p, finix, 3);
            require(Native950Runespan.ROOF_EXIT.matches(p.getNextWorldTile()) && Native950RunespanPoints.points(p) == 46 + 354, "Finix teleport converts runes: " + Native950RunespanPoints.points(p));
            for (int id = 24213; id <= Native950Runespan.DUST; id++) require(p.getInventory().getAmountOf(id) == 0, "Runespan item kept " + id);
            move(Native950Runespan.ROOF_EXIT);
            // Any other way out: the tick converts.
            move(Native950Runespan.LOWER_ARRIVAL); give(Native950Runespan.Rune.SOUL.item, 3); Native950Runespan.tick(p);
            require(p.getInventory().getAmountOf(Native950Runespan.Rune.SOUL.item) == 3, "No conversion inside");
            move(new WorldTile(3222, 3218, 0)); Native950Runespan.tick(p);
            require(p.getInventory().getAmountOf(Native950Runespan.Rune.SOUL.item) == 0 && Native950RunespanPoints.points(p) == 400 + 21, "Teleported out: 3 soul runes = 21 points");
            move(Native950Runespan.ROOF_EXIT);
        }

        void shops() {
            clearItems();
            NPC rinsit = npc(Native950Runespan.RINSIT, -1, 0), finix = npc(Native950Runespan.FINIX_ROOF, 1, 0);
            require(Native950Runespan.handlesNpc(rinsit, 3) && Native950Runespan.handlesNpc(rinsit, 4) && Native950Runespan.handlesNpc(finix, 3), "Shop claims");
            require(Native950RunespanShop.offers(false).contains(Native950RunespanShop.Offer.HUNGRY_HOOD) && Native950RunespanShop.offers(true).contains(Native950RunespanShop.Offer.MASSIVE_POUCH), "Stock");
            Native950RunespanPoints.setPoints(p, 25000); level(Skills.RUNECRAFTING, 104);
            p.getSkills().setLevelWithoutRefresh(Skills.RUNECRAFTING, 110);
            Native950RunespanShop.buy(p, Native950RunespanShop.Offer.HUNGRY_HOOD);
            require(p.getInventory().getAmountOf(Native950RunespanShop.HUNGRY_HOOD) == 0 && Native950RunespanPoints.points(p) == 25000, "Hood needs a real 105 (boosts do not count)");
            level(Skills.RUNECRAFTING, 105);
            Native950RunespanShop.buy(p, Native950RunespanShop.Offer.HUNGRY_HOOD);
            require(p.getInventory().getAmountOf(Native950RunespanShop.HUNGRY_HOOD) == 1 && Native950RunespanPoints.points(p) == 5000, "Hungry hood for 20,000");
            Native950RunespanShop.buy(p, Native950RunespanShop.Offer.HUNGRY_HOOD);
            require(Native950RunespanPoints.points(p) == 5000 && !Native950RunespanShop.canReclaimHood(p), "Hood bought once; not lost");
            clearItems(); require(Native950RunespanShop.canReclaimHood(p), "Lost hood can be reclaimed");
            Native950RunespanShop.reclaimHood(p);
            require(p.getInventory().getAmountOf(Native950RunespanShop.HUNGRY_HOOD) == 1 && Native950RunespanPoints.points(p) == 5000, "Reclaim is free");
            Native950RunespanShop.buy(p, Native950RunespanShop.Offer.MASSIVE_POUCH);
            require(p.getInventory().getAmountOf(Native950RunespanShop.MASSIVE_POUCH) == 1 && Native950RunespanPoints.points(p) == 4000, "Massive pouch for 1,000");
            require(Native950RunecraftingPouches.pouch(Native950RunespanShop.MASSIVE_POUCH) == Native950RunecraftingPouches.Pouch.MASSIVE, "Massive pouch works as a pouch");
            level(Skills.RUNECRAFTING, 99); level(Skills.MAGIC, 74);
            Native950RunespanShop.buy(p, Native950RunespanShop.Offer.GREATER_RUNIC_STAFF);
            require(p.getInventory().getAmountOf(24201) == 0 && Native950RunespanPoints.points(p) == 4000, "Greater runic staff needs 75 Magic");
            // Portal redirection and the high-level route.
            require(Native950RunespanShop.directPortal(p).contains("buy portal redirection"), "Direct portal needs the purchase");
            Native950RunespanShop.buy(p, Native950RunespanShop.Offer.PORTAL_REDIRECTION);
            require(Native950RunespanPoints.has(p, Native950RunespanPoints.PORTAL_REDIRECT) && Native950RunespanPoints.points(p) == 3000, "Portal redirection for 1,000");
            require(Native950RunespanShop.directPortal(p).contains("upper"), "Directed high");
            move(new WorldTile(3096, 3152, 3));
            require(Native950Runecrafting.start(p, object(Native950Runespan.MID_PORTAL_TILE, Native950Runespan.MID_PORTAL), 1)
                    && Native950Runespan.UPPER_ARRIVAL.matches(p.getNextWorldTile()), "Redirected portal -> upper level");
            move(Native950Runespan.UPPER_ARRIVAL); require(Native950Runespan.floor(p) == 3, "Upper floor");
            require(Native950RunespanShop.directPortal(p).contains("middle"), "Directed back to the middle");
            // Tag 47 layout.
            byte[] raw = Native950FeatureState.stored(p).get(Native950RunespanPoints.TAG);
            require(raw != null && raw.length == Native950RunespanPoints.BYTES && raw[0] == 1, "Tag 47 v1");
            require(Native950RunespanPoints.has(p, Native950RunespanPoints.HUNGRY_HOOD) && Native950RunespanPoints.add(p, Integer.MAX_VALUE) == Native950RunespanPoints.CAP, "Points cap");
            move(Native950Runespan.ROOF_EXIT);
        }

        void population() {
            int region = new WorldTile(3995, 6105, 1).getRegionId(), before = World.getNPCs().size();
            Native950Runespan.populateRegion(region); int after = World.getNPCs().size();
            Native950Runespan.populateRegion(region);
            require(after > before && World.getNPCs().size() == after, "Region populated once: " + (after - before));
            boolean finix = false; for (NPC n : World.getNPCs()) if (n != null && n.getId() == Native950Runespan.FINIX && n.matches(new WorldTile(3995, 6105, 1))) finix = true;
            require(finix && Native950Runespan.suppressesLegacy(region, 15403) && !Native950Runespan.suppressesLegacy(region, 1), "Wiki Finix placed; legacy rows stand down");
        }

        WorldObject object(WorldTile t, int id) {
            World.getRegion(t.getRegionId(), true);
            for (int type = 0; type <= 22; type++) { WorldObject o = World.getObjectWithType(t, type); if (o != null && o.getId() == id) return o; }
            throw new AssertionError("No object " + id + " at " + t);
        }
        NPC npc(int id, int dx, int dy) {
            NPC n = NPC.createNative950(id, new WorldTile(p.getX() + dx, p.getY() + dy, p.getPlane()), 1);
            World.addNative950Npc(n); World.updateEntityRegion(n); npcs.add(n); return n;
        }
        void move(WorldTile tile) {
            p.getActionManager().forceStop(); p.resetWalkSteps(); p.setNextWorldTile(new WorldTile(tile)); p.processEntityUpdate(); p.resetMasks(); p.processEntityUpdate(); p.resetMasks();
            p.loadMapRegions(); p.setClientHasLoadedMapRegion(); drain();
        }
        void level(int skill, int level) { p.getSkills().setLevelWithoutRefresh(skill, level); p.getSkills().setXpWithoutRefresh(skill, Skills.getXPForLevel(skill, level)); }
        void give(int id, int count) { require(Native950Skilling.giveItem(p, id, count), "Cannot give " + id); }
        void clearItems() { p.getActionManager().forceStop(); p.resetWalkSteps(); for (int i = 0; i < 28; i++) p.getInventory().items.set(i, null); p.resetMasks(); }
        void tick() { p.getActionManager().process(); p.resetMasks(); drain(); }
        void drain() { channel.flush(); channel.runPendingTasks(); Object v; while ((v = channel.readOutbound()) != null) ReferenceCountUtil.release(v); channel.checkException(); }
        @Override public void close() {
            clearItems(); for (NPC n : npcs) if (!n.hasFinished()) World.removeNative950Npc(n);
            World.removeNative950Player(p); Native950Skilling.detach(p); channel.finishAndReleaseAll();
        }
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
