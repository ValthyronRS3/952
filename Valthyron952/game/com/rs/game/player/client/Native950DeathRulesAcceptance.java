package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Round 6 follow-up stream deathrules: the RS3 wiki's death rules, proven through a real {@link Native950Session},
 * real encrypted 950 inputs where the player acts (the office Death's option 4, the reclaim chatbox, the fury
 * shark's Eat), the real legacy world task queue and real native-melee deaths to a Lumbridge Man (7873).
 *
 * <p><b>Baseline rule (R6-BRIEF).</b> This program uses only APIs that already existed at 5ae7688, so the same
 * source compiles against the baseline classes and FAILS there; every scenario runs even after an earlier one
 * failed, and prints its own PASS or FAIL lines. The report quotes both runs.
 *
 * <p>Scenarios (wiki pages fetched 22 September 2026, quoted in reports/r6-deathrules-2026-09-22.md):
 * <ol>
 * <li>Overflow full: Death holds 50 overflow stacks and one stack from the last death; a death that gives Death
 *     a new stack moves the old one to overflow and destroys the cheapest overflow stack (wiki "Death
 *     (mechanic)"), instead of refusing the death and keeping everything.</li>
 * <li>Guide-price valuation: of Ranger boots, a Robin Hood hat, a dragon square shield and dragon plateskirt,
 *     the plateskirt is the cheapest on the Grand Exchange (the cache value would lose the boots); it is held at
 *     its guide price and reclaimed through the office Death's encrypted "Reclaim items" for 0.1% of it.</li>
 * <li>Never kept and drop on death: a small pouch is destroyed and never protected, a Saradomin flag lies on the
 *     ground where the character fell, visible to everyone; a death that only destroys a never-kept item holds
 *     nothing and opens no office.</li>
 * <li>A skull outside the Wilderness is an ordinary death: three stacks kept.</li>
 * <li>Opted-out Wilderness death: an eaten fury shark protects a fourth stack, the always-kept bronze pickaxe is
 *     at risk there, no gravestone stands, Death's office opens, and the respawn is Edgeville.</li>
 * <li>Skulled Wilderness death: nothing protected, the tradeables lie on the ground for anyone, an untradeable
 *     potion lies there for its owner, an untradeable fury shark drops as an ordinary shark, Death's earlier stacks and the
 *     standing gravestone are untouched, no office, respawn in Edgeville.</li>
 * <li>Save round trip: the checkpoint the session wrote after scenario 1 carries exactly the ledger rows.</li>
 * <li>Banknotes follow the item they note: two noted dragon plateskirts are held at the plateskirt's guide price,
 *     fifty noted logs are kept free like logs.</li>
 * </ol>
 */
public final class Native950DeathRulesAcceptance {
    private static final int MAN = 7873, COINS = 995;
    private static final int LAW = 563, NATURE = 561, CHAOS = 562, DEATH_RUNE = 560;
    private static final int RANGER_BOOTS = 2577, ROBIN_HOOD_HAT = 2581, DRAGON_SQ_SHIELD = 1187, DRAGON_PLATESKIRT = 4585;
    private static final int SMALL_POUCH = 5509, SARADOMIN_FLAG = 4037, BRONZE_PICKAXE = 1265, TINDERBOX = 590;
    private static final int SHARK = 385, FURY_SHARK = 20429, ABYSSAL_WHIP = 4151, OVERLOAD_4 = 15332;
    private static final WorldTile MAN_HOME = new WorldTile(3220, 3248, 0), WILD_HOME = new WorldTile(3100, 3560, 0);
    private static final WorldTile HUB = new WorldTile(3221, 3219, 0), EDGEVILLE = new WorldTile(3104, 3490, 0);
    private static final int NPC_OPTION_4 = 107, OPTIONS = 1188;
    private static int passes, failures;

    private Native950DeathRulesAcceptance() { }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Usage: Native950DeathRulesAcceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Gravestones.verifyCacheBindings();
        com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
        com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
        // A disposable profile directory: the session's per-tick checkpoints really write, and scenario 7 reads
        // the profile back. No account file under players/ or data/playersaves/ is read or written.
        final Path profiles = Files.createTempDirectory("950-deathrules-profiles-");
        final Native950SaveStore store = new Native950SaveStore(profiles);
        Native950World.getInstance().execute(() -> {
            if (!World.getPlayers().isEmpty() || !World.getNPCs().isEmpty()) throw new IllegalStateException("Fresh isolated JVM required");
            Native950Bindings table = Native950Bindings.tryLoad();
            if (table == null) throw new IllegalStateException("Actual 950 UI bindings failed to load");
            Native950DeathsOffice.verifyCacheBindings();
            try (Native950InstanceAcceptance.Fixture f = new Native950InstanceAcceptance.Fixture(table, store)) {
                Native950DeathLedger.binding(f.player, true);
                Native950DeathLedger.acknowledge(f.player); // Death's first-death talk was had long ago
                f.player.setCreationDate(com.rs.utils.Utils.currentTimeMillis() - 100L * 60 * 60 * 1000);
                scenario("1 overflow full: the cheapest stack is destroyed, the death is not refused", () -> overflowFull(f));
                scenario("7 save round trip of the overflow ledger", () -> saveRoundTrip(f, store));
                scenario("2 guide-price valuation and the office reclaim fee", () -> guidePriceValuation(f));
                scenario("3 never kept and drop on death", () -> neverAndDropped(f));
                scenario("4 a skull outside the Wilderness", () -> skullOutsideTheWilderness(f));
                // 6 before 5: scenario 5 eats a fury shark whose one-minute buff would protect an item in 6.
                scenario("6 skulled Wilderness death", () -> skulledWildernessDeath(f));
                scenario("8 banknotes follow the item they note", () -> banknotes(f));
                scenario("5 opted-out Wilderness death", () -> unskulledWildernessDeath(f));
                Native950Instances.releaseAll();
                f.assertHealthy();
            }
            return null;
        }).get(900, TimeUnit.SECONDS);
        if (CoresManager.getNative950Scheduler().failed() != 0) { failures++; System.out.println("FAIL: scheduler recorded a failure"); }
        System.out.println((failures == 0 ? "PASS" : "FAIL") + ": Native950DeathRulesAcceptance " + passes + " checks passed, "
                + failures + " failed.");
        System.out.println("LIMIT: server state and emitted frames only - what the client draws is in"
                + " reports/r6-deathrules-2026-09-22.md (LIVE TEST STEPS).");
        System.exit(failures == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ 1. overflow

    private static void overflowFull(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        stand(f, MAN_HOME);
        List<Native950DeathLedger.Row> held = new ArrayList<>();
        for (int i = 0; i < 50; i++)
            held.add(new Native950DeathLedger.Row(CHAOS, 1, 1000 + i, Native950ItemState.EMPTY, Native950DeathLedger.FLAG_OVERFLOW));
        held.add(new Native950DeathLedger.Row(DRAGON_SQ_SHIELD, 1, 725946)); // the last death's stack, still held
        heldRows(p, held);
        runes(p);
        int start = f.output.size();
        dieToAMan(f, MAN_HOME);
        List<Native950DeathLedger.Row> rows = Native950DeathLedger.rows(p);
        int overflow = 0; boolean cheapest = false, shield = false, newDeathRunes = false;
        for (Native950DeathLedger.Row row : rows) {
            if (row.overflow()) overflow++;
            if (row.id == CHAOS && row.unitValue == 1000) cheapest = true;
            if (row.id == DRAGON_SQ_SHIELD && row.overflow()) shield = true;
            if (row.id == DEATH_RUNE && !row.overflow()) newDeathRunes = true;
        }
        check(p.getInventory().items.getUsedSlots() == 3, "three rune stacks were kept and one taken (carried "
                + p.getInventory().items.getUsedSlots() + ") - the death was not refused");
        check(newDeathRunes, "Death holds the new death-rune stack as an ordinary row");
        check(shield, "the last death's shield moved into overflow storage");
        check(overflow == 50 && rows.size() == 51, "overflow storage holds exactly 50 stacks (" + overflow + " of " + rows.size() + " rows)");
        check(!cheapest, "the cheapest overflow stack (1 chaos rune held at 1,000) was permanently destroyed");
        check(message(f, start, "the cheapest 1 were destroyed"), "the player is told what was destroyed (messages: " + messages(f, start) + ")");
        Native950Instances.Instance office = awaitOffice(f);
        check(office != null, "this death gave Death a stack, so Death's office opened");
        cleanup(f);
    }

    // ------------------------------------------------------------------ 7. save round trip

    private static void saveRoundTrip(Native950InstanceAcceptance.Fixture f, Native950SaveStore store) throws Exception {
        Player p = f.player;
        List<Native950DeathLedger.Row> live = Native950DeathLedger.rows(p);
        long before = f.session.snapshot().checkpoints;
        p.setHitpoints(Math.max(1, p.getHitpoints() - 1)); // dirty VITALS so the store re-encodes the whole profile
        for (int i = 0; i < 3; i++) f.tick(null);
        check(f.session.snapshot().checkpoints > before, "the session wrote a checkpoint after the death");
        Native950Save saved = store.load(p.getUsername());
        byte[] escrow = saved == null ? null : saved.skillProgress().features().get(Native950DeathLedger.TAG);
        List<Native950DeathLedger.Row> back = escrow == null ? Collections.<Native950DeathLedger.Row>emptyList()
                : Native950DeathLedger.decode(escrow).rows;
        check(!live.isEmpty() && back.equals(live), "the saved profile's escrow (feature tag 2) decodes to the same "
                + live.size() + " rows, overflow flags and values included (read back " + back.size() + ")");
        p.setHitpoints(p.getMaxHitpoints());
    }

    // ------------------------------------------------------------------ 2. valuation

    private static void guidePriceValuation(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        stand(f, MAN_HOME);
        for (int id : new int[]{RANGER_BOOTS, ROBIN_HOOD_HAT, DRAGON_SQ_SHIELD, DRAGON_PLATESKIRT}) p.getInventory().addItem(new Item(id, 1));
        p.getInventory().addItem(new Item(COINS, 1000));
        dieToAMan(f, MAN_HOME);
        List<Native950DeathLedger.Row> held = Native950DeathLedger.rows(p);
        long guide = Native950GuidePrices.price(DRAGON_PLATESKIRT);
        check(held.size() == 1 && held.get(0).id == DRAGON_PLATESKIRT, "the dragon plateskirt (guide " + guide
                + ") is the one stack lost - Ranger boots (guide " + Native950GuidePrices.price(RANGER_BOOTS)
                + ", cache value 200) are protected (Death holds " + describe(held) + ")");
        check(held.size() == 1 && held.get(0).unitValue == guide && guide == 156380, "it is valued at its Grand Exchange guide"
                + " price 156,380, not its cache value 270,000 (held at " + (held.isEmpty() ? "nothing" : String.valueOf(held.get(0).unitValue)) + ")");
        Native950Instances.Instance office = awaitOffice(f);
        check(office != null, "Death's office opened");
        if (office == null || held.isEmpty()) { cleanup(f); return; }
        NPC death = officeDeath(f, office);
        check(death != null && death.getId() == Native950DeathsOffice.DEATH_NPC, "the office Death is NPC 8867");
        if (death == null) { cleanup(f); return; }
        npcOption(f, death, NPC_OPTION_4);
        boolean open = false;
        for (int i = 0; i < 25 && !open; i++) { f.tick(office); open = p.getNative950Dialogues().interfaceId() == OPTIONS; }
        check(open, "encrypted option 4 \"Reclaim items\" opened the reclaim list");
        if (!open) { cleanup(f); return; }
        int coins = p.getInventory().getNumberOf(COINS);
        f.response(OPTIONS, 8);   // the held stack
        f.response(OPTIONS, 8);   // "Pay and reclaim."
        int paid = coins - p.getInventory().getNumberOf(COINS);
        check(Native950DeathLedger.rows(p).isEmpty() && p.getInventory().containsItem(DRAGON_PLATESKIRT, 1) && paid == 156,
                "paying 0.1% of the guide price (156 coins) returned the plateskirt (paid " + paid + ")");
        cleanup(f);
    }

    // ------------------------------------------------------------------ 3. never kept, drop on death

    private static void neverAndDropped(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        stand(f, MAN_HOME);
        p.getInventory().addItem(new Item(SMALL_POUCH, 1));
        p.getInventory().addItem(new Item(SARADOMIN_FLAG, 1));
        runes(p);
        WorldTile fell = deathTile(MAN_HOME);
        int start = f.output.size();
        dieToAMan(f, MAN_HOME);
        List<Native950DeathLedger.Row> held = Native950DeathLedger.rows(p);
        check(!p.getInventory().containsItem(SMALL_POUCH, 1) && !holds(held, SMALL_POUCH),
                "the small pouch (wiki: never kept) is gone - not carried, not held by Death");
        check(p.getInventory().containsItem(LAW, 100) && p.getInventory().containsItem(NATURE, 100) && p.getInventory().containsItem(CHAOS, 100),
                "the three dearest rune stacks were protected; the never-kept pouch was not one of the three");
        check(held.size() == 1 && held.get(0).id == DEATH_RUNE, "Death holds the fourth rune stack only (" + describe(held) + ")");
        FloorItem flag = ground(fell, SARADOMIN_FLAG);
        check(!p.getInventory().containsItem(SARADOMIN_FLAG, 1) && !holds(held, SARADOMIN_FLAG) && flag != null,
                "the Saradomin flag (wiki: dropped on death) lies on the ground where the character fell ("
                        + fell.getX() + "," + fell.getY() + ")");
        check(flag != null && !flag.isInvisible() && Native950GroundItemsView.visibleTo(flag, "someone else"),
                "and is immediately visible to other players");
        check(message(f, start, "Never kept on death"), "the player is told the pouch is gone (messages: " + messages(f, start) + ")");
        check(awaitOffice(f) != null, "a stack was held, so Death's office opened");
        cleanup(f);
        if (flag != null) World.getRegion(fell.getRegionId()).getGroundItemsSafe().remove(flag);
        // A death that destroys only a never-kept item holds nothing, so it owes no office (wiki "Spawning").
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        stand(f, MAN_HOME);
        p.getInventory().addItem(new Item(SMALL_POUCH, 1));
        p.getInventory().addItem(new Item(BRONZE_PICKAXE, 1));
        p.getInventory().addItem(new Item(TINDERBOX, 1));
        WorldTile stoodUp = dieToAMan(f, MAN_HOME);
        check(!p.getInventory().containsItem(SMALL_POUCH, 1) && p.getInventory().containsItem(BRONZE_PICKAXE, 1)
                        && p.getInventory().containsItem(TINDERBOX, 1) && Native950DeathLedger.rows(p).isEmpty(),
                "pouch + always-kept pickaxe and tinderbox: the pouch is gone, both tools kept, nothing held");
        for (int i = 0; i < 4; i++) f.tick(Native950Instances.of(p));
        check(Native950DeathsOffice.officeOf(p) == null && same(stoodUp, HUB), "no wealth was held, so no office: the character"
                + " stood up at the Lumbridge hub (" + tile(stoodUp) + ")");
        cleanup(f);
    }

    // ------------------------------------------------------------------ 4. skull outside the Wilderness

    private static void skullOutsideTheWilderness(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        stand(f, MAN_HOME);
        runes(p);
        p.setSkullInfiniteDelay(0);
        check(p.hasSkull(), "the character carries a skull (the admin ;;skull state)");
        dieToAMan(f, MAN_HOME);
        check(p.getInventory().items.getUsedSlots() == 3 && Native950DeathLedger.rows(p).size() == 1,
                "at Lumbridge a skull changes nothing: three stacks kept, one held (carried "
                        + p.getInventory().items.getUsedSlots() + ", held " + Native950DeathLedger.rows(p).size() + ")");
        p.removeSkull();
        cleanup(f);
    }

    // ------------------------------------------------------------------ 5. opted-out Wilderness death

    private static void unskulledWildernessDeath(Native950InstanceAcceptance.Fixture f) throws InterruptedException {
        Player p = f.player;
        // First an ordinary death at Lumbridge: Death holds a stack and a gravestone stands there.
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        if (Native950Gravestones.active(p)) Native950Gravestones.onLogout(p);
        stand(f, MAN_HOME);
        runes(p);
        dieToAMan(f, MAN_HOME);
        Native950Instances.Instance first = awaitOffice(f);
        if (first != null) { Native950DeathsOffice.leaveIfInside(p); for (int i = 0; i < 30 && !first.released(); i++) f.tick(first); }
        boolean graveBefore = Native950Gravestones.active(p);
        check(graveBefore && Native950DeathLedger.rows(p).size() == 1, "setup: a Lumbridge death left one stack with Death and a gravestone");
        clearCarried(p);
        stand(f, WILD_HOME);
        p.getInventory().addItem(new Item(FURY_SHARK, 1));
        int slot = slotOf(p, FURY_SHARK);
        p.getInventory().refresh();
        f.tick(null);
        int eat = f.output.size();
        long failuresBefore = f.session.snapshot().interactions.handlerFailures;
        itemOption(f, FURY_SHARK, slot, 1); // the cache's option 1 "Eat"
        f.tick(null);
        check(!p.getInventory().containsItem(FURY_SHARK, 1), "encrypted Eat consumed the fury shark (slot " + slot + ", handler failures "
                + (f.session.snapshot().interactions.handlerFailures - failuresBefore) + ", messages: " + messages(f, eat) + ")");
        runes(p);
        p.getInventory().addItem(new Item(BRONZE_PICKAXE, 1));
        p.getInventory().addItem(new Item(SHARK, 1));
        // Eating delays the next attack by the engine's real-time food delay (1.8 s); engine ticks here run faster
        // than real time, so wait it out as a player would before the fight (the shark's buff lasts a minute).
        Thread.sleep(2000);
        int start = f.output.size();
        WorldTile stoodUp = dieToAMan(f, WILD_HOME);
        List<Native950DeathLedger.Row> held = new ArrayList<>();
        for (Native950DeathLedger.Row row : Native950DeathLedger.rows(p)) if (!row.overflow()) held.add(row);
        check(p.getInventory().items.getUsedSlots() == 4, "three stacks + one for the fury shark were kept (carried "
                + p.getInventory().items.getUsedSlots() + ")");
        check(held.size() == 2 && holds(held, BRONZE_PICKAXE) && holds(held, SHARK),
                "Death holds the bronze pickaxe (always kept only outside the Wilderness) and the shark (" + describe(held) + ")");
        check(!Native950Gravestones.active(p), "no gravestone in the Wilderness, and the earlier Lumbridge grave disappeared"
                + " (wiki \"Gravestone\": Death's items are replaced by the most recent death's)");
        check(same(stoodUp, EDGEVILLE), "the character stood up in Edgeville, 3104,3490 (at " + tile(stoodUp) + ")");
        check(message(f, start, "You recover in Edgeville"), "and is told so (messages: " + messages(f, start) + ")");
        check(awaitOffice(f) != null, "stacks were held, so Death's office opened (wiki: opted-out deaths go to the office)");
        cleanup(f);
    }

    // ------------------------------------------------------------------ 6. skulled Wilderness death

    private static void skulledWildernessDeath(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        // First an ordinary death at Lumbridge: Death holds a stack and a gravestone stands.
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        stand(f, MAN_HOME);
        runes(p);
        dieToAMan(f, MAN_HOME);
        Native950Instances.Instance office = awaitOffice(f);
        if (office != null) { Native950DeathsOffice.leaveIfInside(p); for (int i = 0; i < 30 && !office.released(); i++) f.tick(office); }
        List<Native950DeathLedger.Row> before = Native950DeathLedger.rows(p);
        NPC grave = Native950Gravestones.marker(p);
        check(before.size() == 1 && Native950Gravestones.active(p), "setup: Death holds one stack and a gravestone stands");
        // Then a skulled death in the dangerous Wilderness.
        clearCarried(p);
        stand(f, WILD_HOME);
        for (int id : new int[]{ABYSSAL_WHIP, DRAGON_SQ_SHIELD, OVERLOAD_4, FURY_SHARK}) p.getInventory().addItem(new Item(id, 1));
        p.setSkullInfiniteDelay(0);
        WorldTile fell = deathTile(WILD_HOME);
        int start = f.output.size();
        WorldTile stoodUp = dieToAMan(f, WILD_HOME);
        check(p.getInventory().items.getUsedSlots() == 0, "nothing was protected (carried " + p.getInventory().items.getUsedSlots() + ")");
        check(Native950DeathLedger.rows(p).equals(before), "Death's holdings are untouched: nothing reclaimable from this death ("
                + describe(Native950DeathLedger.rows(p)) + ")");
        check(Native950Gravestones.active(p) && Native950Gravestones.marker(p) == grave, "the earlier gravestone still stands");
        FloorItem whip = ground(fell, ABYSSAL_WHIP), shield = ground(fell, DRAGON_SQ_SHIELD), overload = ground(fell, OVERLOAD_4);
        check(whip != null && shield != null && !whip.isInvisible() && !shield.isInvisible()
                        && Native950GroundItemsView.visibleTo(whip, "someone else"),
                "the whip and the shield (tradeable) lie where the character fell, visible to anyone");
        check(overload != null && overload.isInvisible() && Native950GroundItemsView.visibleTo(overload, p.getUsername())
                        && !Native950GroundItemsView.visibleTo(overload, "someone else"),
                "the untradeable overload lies there for its owner only (wiki: potions remain on the floor for the killed player)");
        FloorItem shark = ground(fell, SHARK);
        check(ground(fell, FURY_SHARK) == null && !p.getInventory().containsItem(FURY_SHARK, 1) && shark != null
                        && !shark.isInvisible() && Native950GroundItemsView.visibleTo(shark, p.getUsername()),
                "the untradeable fury shark dropped as an ordinary shark (wiki \"Fury shark\": \"dropped as regular shark"
                        + " instead, for both players\")");
        check(same(stoodUp, EDGEVILLE), "the character stood up in Edgeville (at " + tile(stoodUp) + ")");
        for (int i = 0; i < 4; i++) f.tick(Native950Instances.of(p));
        check(Native950DeathsOffice.officeOf(p) == null, "no Death's office after a skulled Wilderness death");
        check(message(f, start, "Dropped where you fell"), "the player is told what dropped (messages: " + messages(f, start) + ")");
        p.removeSkull();
        for (FloorItem item : new FloorItem[]{whip, shield, overload, shark})
            if (item != null) World.getRegion(fell.getRegionId()).getGroundItemsSafe().remove(item);
        Native950Gravestones.onLogout(p);
        cleanup(f);
    }

    // ------------------------------------------------------------------ 8. banknotes

    private static void banknotes(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        clearCarried(p);
        heldRows(p, Collections.<Native950DeathLedger.Row>emptyList());
        stand(f, MAN_HOME);
        int notedSkirt = ItemDefinitions.getItemDefinitions(DRAGON_PLATESKIRT).certId, notedLogs = ItemDefinitions.getItemDefinitions(1511).certId;
        // Ranger boots, Armadyl godsword, Guthan's platebody: three stacks dearer than the noted pair (guide prices).
        for (int id : new int[]{RANGER_BOOTS, 11694, 4728}) p.getInventory().addItem(new Item(id, 1));
        p.getInventory().addItem(new Item(notedSkirt, 2));
        p.getInventory().addItem(new Item(notedLogs, 50));
        dieToAMan(f, MAN_HOME);
        List<Native950DeathLedger.Row> held = Native950DeathLedger.rows(p);
        check(held.size() == 1 && held.get(0).id == notedSkirt && held.get(0).amount == 2
                        && held.get(0).unitValue == Native950GuidePrices.price(DRAGON_PLATESKIRT),
                "two noted dragon plateskirts (" + notedSkirt + ") are held like the plateskirt they note, at its guide price ("
                        + describe(held) + ")");
        check(p.getInventory().containsItem(notedLogs, 50), "fifty noted logs (" + notedLogs + ") are kept free like logs (wiki: always kept)");
        cleanup(f);
    }

    // ------------------------------------------------------------------ the Man

    private static final class Encounter {
        final Native950InstanceAcceptance.Fixture f; final Player p; final NPC man; final Native950MeleeCombat combat;
        boolean lethal;
        Encounter(Native950InstanceAcceptance.Fixture f, Player p, WorldTile home) {
            this.f = f; this.p = p;
            World.getRegion(home.getRegionId(), true);
            man = NPC.createNative950(MAN, home, 1);
            World.addNative950Npc(man); World.updateEntityRegion(man);
            final Encounter self = this;
            combat = new Native950MeleeCombat(Thread.currentThread(), new Native950MeleeCombat.Rolls() {
                public boolean accurate(long attack, long defence) { return self.lethal; }
                // The Man's roll is in life points and rounded to the engine unit (see Native950VitalsAcceptance):
                // a lethal encounter rolls his maximum and rounds it up, through the real damage() path.
                public int damage(int maximum) { return self.lethal && maximum > 0 ? maximum : 0; }
                public double unit() { return 0; }
                public double round() { return self.lethal ? 0.0 : 1.0; }
            });
            combat.register(man);
            combat.attach(p);
            if (!combat.supports(man)) throw new IllegalStateException("Man " + MAN + " is not admitted for native combat");
            stand(f, Native950MeleeReach.contactTiles(home, man.getSize()).get(0));
        }
        void tick() { combat.beforeMovement(); combat.afterMovement(); f.tick(Native950Instances.of(p)); }
        void close() { combat.detach(p); combat.clear(); World.removeNative950Npc(man); }
    }

    /** Killed by the Man through the real melee loop; returns the tile the character stood up on. */
    private static WorldTile dieToAMan(Native950InstanceAcceptance.Fixture f, WorldTile home) {
        Player p = f.player;
        Encounter e = new Encounter(f, p, home);
        try {
            e.lethal = true;
            p.setHitpoints(1);
            if (e.combat.attack(p, e.man) != null) throw new IllegalStateException("Cannot begin native combat with the Man");
            for (int i = 0; i < 30 && !p.isDead(); i++) { e.tick(); if (!p.isDead()) p.setHitpoints(1); }
            if (!p.isDead()) throw new IllegalStateException("The Man did not kill the character: " + e.combat.status()
                    + " hp=" + p.getHitpoints() + " locked=" + p.isLocked() + " at " + tile(p) + " man at " + tile(e.man)
                    + " manDead=" + e.man.isDead() + " underCombat=" + p.isUnderCombat());
            WorldTile stoodUp = null;
            for (int i = 0; i < 30 && stoodUp == null; i++) {
                e.tick();
                if (!p.isDead() && !p.isLocked()) stoodUp = new WorldTile(p);
            }
            if (stoodUp == null) throw new IllegalStateException("The character never recovered");
            for (int i = 0; i < 4; i++) e.tick(); // the office opens one tick after the respawn lands
            return stoodUp;
        } finally { e.close(); p.setHitpoints(p.getMaxHitpoints()); }
    }

    // ------------------------------------------------------------------ helpers

    private static void runes(Player p) {
        p.getInventory().addItem(new Item(LAW, 100));
        p.getInventory().addItem(new Item(NATURE, 100));
        p.getInventory().addItem(new Item(CHAOS, 100));
        p.getInventory().addItem(new Item(DEATH_RUNE, 100));
    }

    /** The tile the Encounter stands the character on: the Man's first contact tile. */
    private static WorldTile deathTile(WorldTile home) {
        World.getRegion(home.getRegionId(), true);
        return Native950MeleeReach.contactTiles(home, 1).get(0);
    }

    private static Native950Instances.Instance awaitOffice(Native950InstanceAcceptance.Fixture f) {
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(f.player);
        for (int i = 0; i < 6 && office == null; i++) { f.tick(null); office = Native950DeathsOffice.officeOf(f.player); }
        if (office != null) for (int i = 0; i < 10 && f.player.getRegionId() != office.regionId(); i++) f.tick(office);
        return office;
    }

    private static NPC officeDeath(Native950InstanceAcceptance.Fixture f, Native950Instances.Instance office) {
        for (NPC npc : office.npcs()) if (npc != null && "Death".equals(npc.getName())) return npc;
        return null;
    }

    private static FloorItem ground(WorldTile tile, int id) {
        for (FloorItem item : new ArrayList<FloorItem>(World.getRegion(tile.getRegionId()).getGroundItemsSafe()))
            if (item != null && item.getId() == id && item.getTile() != null && item.getTile().getX() == tile.getX()
                    && item.getTile().getY() == tile.getY() && item.getTile().getPlane() == tile.getPlane()) return item;
        return null;
    }

    private static boolean holds(List<Native950DeathLedger.Row> rows, int id) {
        for (Native950DeathLedger.Row row : rows) if (row.id == id) return true;
        return false;
    }

    private static String describe(List<Native950DeathLedger.Row> rows) {
        StringBuilder out = new StringBuilder("[");
        for (Native950DeathLedger.Row row : rows) {
            if (out.length() > 1) out.append(", ");
            out.append(row.id).append('x').append(row.amount).append('@').append(row.unitValue).append(row.overflow() ? " overflow" : "");
        }
        return out.append(']').toString();
    }

    private static int slotOf(Player p, int id) {
        for (int slot = 0; slot < p.getInventory().items.getSize(); slot++) {
            Item item = p.getInventory().items.get(slot);
            if (item != null && item.getId() == id) return slot;
        }
        return -1;
    }

    /** A backpack item option exactly as the 950 client sends it (interface 1473 component 5, option opcodes 18/122/89/100/81). */
    private static void itemOption(Native950InstanceAcceptance.Fixture f, int id, int slot, int option) {
        int[] opcodes = {18, 122, 89, 100, 81};
        int hash = (1473 << 16) | 5;
        ByteBuf b = Unpooled.buffer(10);
        b.writeByte((opcodes[option - 1] + f.inputCipher.getAsInt()) & 255);
        b.writeMedium(id);
        b.writeByte(hash >>> 16); b.writeByte(hash >>> 24); b.writeByte(hash); b.writeByte(hash >>> 8);
        b.writeShort(slot);
        f.send(b);
    }

    private static void npcOption(Native950InstanceAcceptance.Fixture f, NPC npc, int opcode) {
        ByteBuf bytes = Unpooled.buffer(4);
        bytes.writeByte((opcode + f.inputCipher.getAsInt()) & 255);
        bytes.writeByte(0);
        bytes.writeByte(npc.getIndex() >>> 8); bytes.writeByte(npc.getIndex() + 128);
        f.send(bytes);
    }

    private static void cleanup(Native950InstanceAcceptance.Fixture f) {
        Player p = f.player;
        if (p.getNative950Dialogues().interfaceId() != -1) p.getNative950Dialogues().close();
        Native950Instances.Instance office = Native950DeathsOffice.officeOf(p);
        if (office != null) {
            Native950DeathsOffice.leaveIfInside(p);
            for (int i = 0; i < 30 && !office.released(); i++) f.tick(office);
        }
        for (int i = 0; i < 3; i++) f.tick(null);
    }

    private static void heldRows(Player p, List<Native950DeathLedger.Row> rows) {
        Native950FeatureState.put(p, Native950DeathLedger.TAG, Native950DeathLedger.encode(new Native950DeathLedger.State(true, rows)));
    }

    private static void clearCarried(Player p) {
        for (int slot = 0; slot < p.getInventory().items.getSize(); slot++) p.getInventory().items.set(slot, null);
        for (int slot = 0; slot < p.getEquipment().getItems().getSize(); slot++) p.getEquipment().getItems().set(slot, null);
        p.getInventory().refresh();
    }

    private static void stand(Native950InstanceAcceptance.Fixture f, WorldTile tile) {
        Player p = f.player;
        p.setNextWorldTile(null);
        p.setLocation(new WorldTile(tile));
        World.updateEntityRegion(p);
        p.loadMapRegions();
        p.setClientHasLoadedMapRegion();
        p.resetMasks();
        WorldTasksManager.processTasks();
        f.tick(null);
    }

    private static boolean message(Native950InstanceAcceptance.Fixture f, int from, String part) {
        for (int i = from; i < f.output.size(); i++) {
            Native950InstanceAcceptance.Frame frame = f.output.get(i);
            if (frame.kind == ServerPacket.MESSAGE_GAME && new String(frame.body, StandardCharsets.ISO_8859_1).contains(part)) return true;
        }
        return false;
    }

    private static String messages(Native950InstanceAcceptance.Fixture f, int from) {
        List<String> out = new ArrayList<>();
        for (int i = from; i < f.output.size(); i++) {
            Native950InstanceAcceptance.Frame frame = f.output.get(i);
            if (frame.kind == ServerPacket.MESSAGE_GAME)
                out.add(new String(frame.body, StandardCharsets.ISO_8859_1).replaceAll("[^ -~]", " ").trim());
        }
        return out.toString();
    }

    private static boolean same(WorldTile a, WorldTile b) {
        return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane();
    }

    private static String tile(WorldTile t) { return t == null ? "nowhere" : t.getX() + "," + t.getY() + "," + t.getPlane(); }

    private interface Body { void run() throws Exception; }

    private static void scenario(String name, Body body) {
        System.out.println("--- scenario " + name);
        try { body.run(); }
        catch (Throwable failure) {
            failures++;
            System.out.println("FAIL: scenario " + name + " aborted: " + failure);
            failure.printStackTrace(System.out);
        }
    }

    private static void check(boolean condition, String what) {
        if (condition) { passes++; System.out.println("PASS: " + what); }
        else { failures++; System.out.println("FAIL: " + what); }
    }
}
