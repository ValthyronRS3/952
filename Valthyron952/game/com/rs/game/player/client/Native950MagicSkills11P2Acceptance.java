package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.item.floor.FloorItem;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * SKILLS11P2 magic acceptance, on the real encrypted router and real ticks (the production fixture):
 * <ul>
 *   <li>the Magic HUD rows are armed with the spell's IF_SETEVENTS target bits (NPC / object / item / ground item / player);</li>
 *   <li>a spell selected on the HUD casts on its real target through the client's selected-component frames: NPC (19),
 *       object (90), backpack item (69), ground item (112, derived this pass) and player (102, derived this pass), with
 *       the exact cache rune bill and wiki XP;</li>
 *   <li>hexes change the creature for the wiki amount and duration on the shared per-target modifier API (Confuse/Stagger,
 *       Weaken/Enfeeble, Curse/Vulnerability - strongest per pair; a miss pays no XP) and the Magic master cape doubles
 *       the duration; Dark Form doubles the Ancient ability effect chance to 20%;</li>
 *   <li>Telekinetic Grab takes a floor stack, Superheat Item re-heats an unfinished smithing item by 33%, and the Lunar
 *       "Other" spells act on a second player (Heal Other, Cure Other, Vengeance Other, Stat Spy, Tele-other + accept).</li>
 * </ul>
 * FAILS on master f15ca7d (no Native950SpellTargets, opcodes 112/102 undecoded, hexes change nothing).
 */
public final class Native950MagicSkills11P2Acceptance {
    private static int checks;
    private Native950MagicSkills11P2Acceptance() { }
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    private static boolean near(double a, double b) { return Math.abs(a - b) < 1e-6; }
    static final int HUD = (1461 << 16) | 1, BACKPACK = (1473 << 16) | 5;

    public static void main(String[] args) throws Exception {
        check(args.length == 1, "Usage: Native950MagicSkills11P2Acceptance <950-flat-cache-directory>");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Homesteads.useStoreForTests(new Native950HomesteadsStore(null));
        Native950World.getInstance().execute(() -> {
            com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
            com.rs.utils.data.parsers.npcs.NPCDropsDataParser.init();
            Native950Magic.verifyCacheBindings();
            Native950MagicBooks.verify();
            try (Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture()) {
                Player p = f.player;
                Native950Abilities.attach(p); p.getInterfaceManager().registerNativeOpen(1430, 1477, 71);
                Native950Abilities.bootstrap(p); Native950PowersUi.bootstrap(p); f.drain();
                armed(f);
                hexes(f);
                items(f);
                obelisk(f);
                grab(f);
                others(f);
                darkForm(f);
                cape(f);
                powersPage(f);
                patches(f);
                extras(f);
                ingenuitySwap(f);
            }
            return null;
        }).get(600, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "World scheduler recorded a failure");
        System.out.println("PASS magic skills11p2: " + checks + " checks (HUD spell targeting on NPC/object/item/ground item/player,"
                + " hex effects + master cape, Telekinetic Grab, Superheat reheat, Lunar Other spells, Dark Form).");
    }

    // ------------------------------------------------------------------ frames the client sends after selecting a HUD spell

    static int slot(int struct) { return Native950MagicSkills11Acceptance.slot(struct); }
    static void reset(Native950ProductionThirdPassAcceptance.Fixture f) { Native950MagicSkills11Acceptance.reset(f); }
    static void book(Native950ProductionThirdPassAcceptance.Fixture f, int book) { Native950MagicBooks.setBook(f.player, book); f.run(1); }

    /** Opcode 19 (writer 0x1400e56fb): index BE, item LE24, -modifier, slot LE, hash BE32. */
    static void onNpc(Native950ProductionThirdPassAcceptance.Fixture f, int struct, NPC npc) {
        ByteBuf b = Unpooled.buffer(13); b.writeByte((19 + f.clientCipher.getAsInt()) & 255);
        b.writeShort(npc.getIndex()); b.writeMediumLE(0xFFFFFF); b.writeByte(0); b.writeShortLE(slot(struct)); b.writeInt(HUD); f.send(b);
    }
    /** This production fixture has no Native950Session, so advance the real ability clock explicitly. */
    static void spellCooldown(Native950ProductionThirdPassAcceptance.Fixture f) {
        for (int i=0;i<3;i++) { Native950Abilities.tick(f.player); f.run(1); }
        check(!Native950Abilities.globalBlocked(f.player), "Three native ticks release the target-spell global cooldown");
    }
    /** Opcode 69 (writer 0x1400e2c8d): the spell row is the source, the backpack slot the target. */
    static void onItem(Native950ProductionThirdPassAcceptance.Fixture f, int struct, int item) {
        int src = slot(struct), dst = f.slot(item);
        ByteBuf b = Unpooled.buffer(19); b.writeByte((69 + f.clientCipher.getAsInt()) & 255);
        b.writeByte(src >>> 8); b.writeByte(src + 128); b.writeByte(255); b.writeByte(255); b.writeByte(255);
        b.writeByte(BACKPACK >>> 8); b.writeByte(BACKPACK); b.writeByte(BACKPACK >>> 24); b.writeByte(BACKPACK >>> 16); b.writeShort(dst);
        b.writeByte(HUD >>> 8); b.writeByte(HUD); b.writeByte(HUD >>> 24); b.writeByte(HUD >>> 16); b.writeMediumLE(item); f.send(b);
    }
    /** Opcode 112 (writer 0x1400e5d80). */
    static void onGround(Native950ProductionThirdPassAcceptance.Fixture f, int struct, int item, int x, int y) {
        int s = slot(struct);
        ByteBuf b = Unpooled.buffer(18); b.writeByte((112 + f.clientCipher.getAsInt()) & 255);
        b.writeShortLE(x); b.writeByte(0); b.writeByte(s >>> 8); b.writeByte(s + 128); b.writeMediumLE(0xFFFFFF);
        b.writeShort(y); b.writeInt(HUD); b.writeByte(item >>> 8); b.writeByte(item >>> 16); b.writeByte(item); f.send(b);
    }
    /** Opcode 102 (writer 0x1400e6a60). */
    static void onPlayer(Native950ProductionThirdPassAcceptance.Fixture f, int struct, Player target) {
        int s = slot(struct), i = target.getIndex();
        ByteBuf b = Unpooled.buffer(13); b.writeByte((102 + f.clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(i >>> 8); b.writeByte(i + 128); b.writeByte(s >>> 8); b.writeByte(s + 128); b.writeMedium(0xFFFFFF);
        b.writeByte(HUD >>> 8); b.writeByte(HUD); b.writeByte(HUD >>> 24); b.writeByte(HUD >>> 16); f.send(b);
    }

    static int u(byte v) { return v & 255; }
    /** The last IF_SETEVENTS mask covering 1461:1 row {@code row}, or -1. */
    static int mask(Native950ProductionThirdPassAcceptance.Fixture f, int row) { return mask(f, HUD, row); }
    static int mask(Native950ProductionThirdPassAcceptance.Fixture f, int face, int row) {
        int mask = -1;
        for (Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket packet : f.captured) {
            byte[] b = packet.body; if (packet.kind != ServerPacket.IF_SETEVENTS || b.length != 12) continue;
            int hash = u(b[8]) | (u(b[9]) << 8) | (u(b[10]) << 16) | (u(b[11]) << 24), first = (u(b[6]) << 8) | ((u(b[7]) - 128) & 255), last = (u(b[4]) << 8) | u(b[5]);
            if (hash == face && first <= row && last >= row) mask = (u(b[0]) << 8) | u(b[1]) | (u(b[2]) << 24) | (u(b[3]) << 16);
        }
        return mask;
    }

    // ------------------------------------------------------------------ arming

    static void armed(Native950ProductionThirdPassAcceptance.Fixture f) {
        int drag = Native950ActionBarEvents.POWERS_ROW_EVENTS;
        int combat = Native950ActionBarEvents.SPELL_COMBAT_EVENTS;
        check(mask(f, slot(14751)) == (drag | Native950SpellTargets.ITEM), "Low Level Alchemy row targets a backpack item, mask " + mask(f, slot(14751)));
        check(mask(f, slot(14757)) == (drag | Native950SpellTargets.GROUND), "Telekinetic Grab row targets a ground item");
        check(mask(f, slot(14739)) == (drag | Native950SpellTargets.NPC_TARGET), "Confuse row targets a creature");
        check(mask(f, slot(14771)) == (drag | Native950SpellTargets.OBJECT), "Charge Water Orb row targets an object");
        check(mask(f, slot(Native950LunarSpells.HEAL_OTHER)) == (drag | Native950SpellTargets.PLAYER), "Heal Other row targets a player");
        check(mask(f, slot(14746)) == combat, "an elemental row arms Autocast+Cast+drag (wiki Autocast), mask " + mask(f, slot(14746)));
        System.out.println("PASS armed: HUD rows carry drag source plus target bits 11 ground item, 12 NPC, 13 object, 14 player, 16 item");
    }

    // ------------------------------------------------------------------ hexes on the shared modifier API

    static NPC creature(Native950ProductionThirdPassAcceptance.Fixture f, Native950MeleeCombat combat) {
        Player p = f.player;
        Native950NpcCombatProfile profile = Native950NpcCombatCatalog.fromRunningCache(12353);
        check(profile != null, "goblin profile");
        for (int dx = 2; dx <= 6; dx++) {
            WorldTile t = new WorldTile(p.getX() + dx, p.getY(), 0);
            if (!Native950MeleeReach.clearFootprint(t, 1)) continue;
            NPC n = NPC.createNative950(12353, t, profile.size); World.addNative950Npc(n); World.updateEntityRegion(n); combat.register(n, profile);
            return n;
        }
        throw new AssertionError("no clear tile for the hex creature");
    }

    static void hexes(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.STANDARD); f.level(Skills.MAGIC, 99);
        Native950MeleeCombat combat = new Native950MeleeCombat(Thread.currentThread());
        java.util.function.DoubleSupplier rolls = Native950Hexes.rolls;
        java.util.function.LongSupplier clock = Native950TargetModifiers.clock;
        final long[] now = {1_000_000L};
        Native950TargetModifiers.clock = () -> now[0];
        NPC goblin = null;
        try {
            combat.attach(p);
            goblin = creature(f, combat);
            check(Native950TargetModifiers.hitChance(goblin, 0.8D) == 0.8D, "an untouched creature has no modifier");
            // Confuse from the HUD on the creature: 1 mind rune, 13 XP, hit chance x0.95 for 60 s.
            Native950Hexes.rolls = () -> 0D;
            f.give(558, 5); f.give(559, 5); f.give(562, 5); f.give(566, 5);
            double xp = f.xp(Skills.MAGIC);
            onNpc(f, 14739, goblin); spellCooldown(f);
            check(f.amount(558) == 4, "Confuse costs one mind rune, left " + f.amount(558));
            check(near(f.xp(Skills.MAGIC) - xp, 13), "Confuse 13 XP, got " + (f.xp(Skills.MAGIC) - xp));
            check(near(Native950TargetModifiers.hitChance(goblin, 0.8D), 0.76D), "Confuse lowers the creature's hit chance by 5%");
            check(Native950TargetModifiers.remaining(goblin, Native950TargetModifiers.HEX_ACCURACY, "confuse") == 60_000L, "Confuse lasts 60 s");
            // Stagger: 10%, and it does not stack with Confuse (strongest applies).
            p.getActionManager().forceStop(); p.getActionManager().setActionDelay(0);
            xp = f.xp(Skills.MAGIC);
            onNpc(f, 14792, goblin); spellCooldown(f);
            check(near(f.xp(Skills.MAGIC) - xp, 90) && f.amount(566) == 4 && f.amount(558) == 3, "Stagger 1 mind 1 soul, 90 XP");
            check(near(Native950TargetModifiers.hitChance(goblin, 0.8D), 0.72D), "Stagger x0.90, not stacked with Confuse: " + Native950TargetModifiers.hitChance(goblin, 0.8D));
            // Weaken + Enfeeble: damage dealt x0.90; Curse + Vulnerability: damage taken x1.10.
            for (int hex : new int[] {14745, 14787, 14749, 14784}) { p.getActionManager().setActionDelay(0); onNpc(f, hex, goblin); spellCooldown(f); }
            check(Native950TargetModifiers.damageDealt(goblin, 100) == 90, "Enfeeble x0.90 (Weaken does not stack)");
            check(Native950TargetModifiers.damageTaken(goblin, 100) == 110, "Vulnerability x1.10 (Curse does not stack)");
            goblin.setHitpoints(1000);
            int hp = goblin.getHitpoints();
            combat.damage(p, goblin, 20);
            check(hp - goblin.getHitpoints() == 22, "the creature takes 10% more from every hit, took " + (hp - goblin.getHitpoints()));
            // The duration runs out: after 60 s the creature is back to normal.
            now[0] += 60_001L;
            check(Native950TargetModifiers.hitChance(goblin, 0.8D) == 0.8D && Native950TargetModifiers.damageTaken(goblin, 100) == 100, "hexes expire after 60 s");
            // Modern PvM applies hexes at>=1% potential; RNG cannot make a valid hex splash.
            Native950Hexes.rolls = () -> 1D;
            xp = f.xp(Skills.MAGIC); int mind = f.amount(558);
            check(Native950Hexes.spellChance(p,goblin)>=.01,"Confuse fixture exceeds modern1percent Magic effect threshold");
            p.getActionManager().setActionDelay(0); onNpc(f, 14739, goblin); spellCooldown(f);
            check(f.amount(558) == mind - 1 && near(f.xp(Skills.MAGIC)-xp,13) && near(Native950TargetModifiers.hitChance(goblin, 0.8D),.76D),
                    "admitted PvM Confuse pays its rune and applies XP/effect without a random splash");
            // Magic master cape (31273, 120 Magic): double duration.
            Native950Hexes.rolls = () -> 0D;
            p.getSkills().setXpWithoutRefresh(Skills.MAGIC, 104_273_167D);
            p.getEquipment().getItems().set(Equipment.SLOT_CAPE, new Item(Native950Hexes.MAGIC_MASTER_CAPE, 1));
            check(Native950Hexes.magicMaster(p), "the Magic master cape is recognised at 120 Magic");
            p.getActionManager().setActionDelay(0); onNpc(f, 14739, goblin); spellCooldown(f);
            check(Native950TargetModifiers.remaining(goblin, Native950TargetModifiers.HEX_ACCURACY, "confuse") == 120_000L, "the master cape doubles Confuse to 120 s");
            check(Native950Hexes.bindTicks(p, Native950Magic.spell(14750)) == 40, "the master cape doubles Bind's hold (PvE) to 40 ticks");
            p.getEquipment().getItems().set(Equipment.SLOT_CAPE, null);
            // Entity previously rejected an immune freeze but the spell falsely awarded successful-cast XP.
            f.give(561,10);int nature=f.amount(561);xp=f.xp(Skills.MAGIC);goblin.setFreezeImmune(true);
            onNpc(f,14750,goblin);spellCooldown(f);
            check(!goblin.isFrozen()&&near(f.xp(Skills.MAGIC),xp),"An immune Bind does not falsely report success through XP");
            check(f.amount(561)==nature-Native950Magic.spell(14750).rune(561),"An attempted immune Bind still pays its rune bill");
            goblin.setFreezeImmune(false);onNpc(f,14750,goblin);spellCooldown(f);
            check(goblin.isFrozen()&&near(f.xp(Skills.MAGIC)-xp,30),"A susceptible target receives Bind and30 XP");goblin.unFreeze();
            // Shared combat admission rejects stale/removed creatures before paying for their spell.
            int body=f.amount(559);xp=f.xp(Skills.MAGIC);p.setActive(false);
            check(!Native950MagicTargetSpells.cast(p,goblin,Native950Magic.spell(14745)),"Inactive caster fails shared target-spell admission");
            check(f.amount(559)==body&&near(f.xp(Skills.MAGIC),xp),"Admission refusal pays no runes or XP");p.setActive(true);
            // Ancient smoke/shadow now share the same API.
            now[0] += 200_000L;
            Native950Magic.setAutocast(p, 14801);
            book(f, Native950MagicBooks.ANCIENT);
            Native950Magic.setAutocast(p, 14801);
            Native950AncientMagicks.afterStrike(combat, p, goblin, 10, false, 0.5D);
            check(Native950AncientMagicks.smoked(goblin) && near(Native950TargetModifiers.hitChance(goblin, 0.8D), 0.76D), "Smoke Rush on the shared API");
            book(f, Native950MagicBooks.STANDARD);
        } finally {
            Native950Hexes.rolls = rolls; Native950TargetModifiers.clock = clock;
            combat.detach(p); combat.clear();
            if (goblin != null) World.removeNative950Npc(goblin);
            Native950Magic.setAutocast(p, -1);
            f.level(Skills.MAGIC, 99);
        }
        System.out.println("PASS hexes: Confuse/Stagger/Weaken/Enfeeble/Curse/Vulnerability from the HUD change the creature for 60 s, strongest per pair, miss = no XP, master cape x2");
    }

    // ------------------------------------------------------------------ backpack item target

    static void items(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.STANDARD); f.level(Skills.MAGIC, 99); f.level(Skills.SMITHING, 99);
        // Low Level Alchemy on a gold bar: 3 fire 1 nature, 40% of value, 31 XP (wiki Low Level Alchemy).
        f.give(2357, 1); f.give(554, 3); f.give(561, 1);
        int coins = Native950MagicUtility.alchemyCoins(2357, false);
        double xp = f.xp(Skills.MAGIC);
        Native950Ingenuity.activate(p);onItem(f, 14751, 2357);
        check(Native950Ingenuity.active(p),"queued alchemy does not consume Ingenuity before production completes");f.run(6);
        check(!Native950Ingenuity.active(p),"completed alchemy consumes Ingenuity");
        check(f.amount(2357) == 0 && f.amount(995) == coins && coins > 0, "Low Level Alchemy turned the gold bar into " + coins + " coins, got " + f.amount(995));
        check(f.amount(554) == 0 && f.amount(561) == 0, "Low Level Alchemy costs 3 fire 1 nature");
        check(near(f.xp(Skills.MAGIC) - xp, 31), "Low Level Alchemy 31 XP, got " + (f.xp(Skills.MAGIC) - xp));
        // Superheat Item on an unfinished smithing item: +33% of max heat (wiki Superheat Item), 4 fire 1 nature, 53 XP.
        reset(f);
        Native950SmithingAssets.Row row = Native950SmithingAssets.rows()[0];
        p.getInventory().addItem(Native950SmithingUnfinished.create(row.id, 0));
        f.give(554, 4); f.give(561, 1);
        int unfinished = f.slot(Native950SmithingUnfinished.ID);
        Native950SmithingProject before = Native950SmithingProject.view(p, p.getInventory().getItem(unfinished));
        check(before != null && before.heat() == 0, "fixture unfinished item at 0 heat");
        xp = f.xp(Skills.MAGIC);
        Native950Ingenuity.activate(p);onItem(f, Native950MagicUtility.SUPERHEAT, Native950SmithingUnfinished.ID); f.run(1);
        check(!Native950Ingenuity.active(p),"paid Superheat reheat consumes Ingenuity");
        Native950SmithingProject after = Native950SmithingProject.view(p, p.getInventory().getItem(unfinished));
        check(after.heat() == (int) Math.floor(after.maximumHeat() * 0.33D), "Superheat re-heated by 33% of max heat: " + after.heat() + "/" + after.maximumHeat());
        check(f.amount(554) == 0 && f.amount(561) == 0 && near(f.xp(Skills.MAGIC) - xp, 53), "Superheat Item 4 fire 1 nature, 53 XP");
        System.out.println("PASS items: Low Level Alchemy and Superheat Item (unfinished smithing item +33% heat) cast from the HUD on a backpack item");
    }

    // ------------------------------------------------------------------ object target

    static void obelisk(Native950ProductionThirdPassAcceptance.Fixture f) {
        reset(f); book(f, Native950MagicBooks.STANDARD); f.level(Skills.MAGIC, 99);
        WorldObject water = Native950MagicSkills11Acceptance.place(f, 2151);
        f.give(567, 2); f.give(555, 30); f.give(564, 3);
        double xp = f.xp(Skills.MAGIC);
        f.useObject(0xFFFFFF, slot(14771), HUD, water); f.run(6);
        check(f.amount(571) == 1 && f.amount(567) == 1, "Charge Water Orb charged one orb, water orbs " + f.amount(571));
        check(f.amount(555) == 0 && f.amount(564) == 0, "Charge Water Orb costs 30 water 3 cosmic");
        check(near(f.xp(Skills.MAGIC) - xp, 66), "Charge Water Orb 66 XP (wiki), got " + (f.xp(Skills.MAGIC) - xp));
        System.out.println("PASS object: Charge Water Orb cast from the HUD on the Obelisk of Water - 30 water 3 cosmic, 66 XP");
    }

    // ------------------------------------------------------------------ ground item target

    static void grab(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.STANDARD); f.level(Skills.MAGIC, 99);
        f.give(556, 2); f.give(563, 2);
        WorldTile at = new WorldTile(p.getX() + 3, p.getY(), 0);
        FloorItem coins = World.addGroundItem(new Item(995, 250), at, p, true, 60, 2, 120, false);
        check(coins != null && coins.isNative950(), "fixture floor coins");
        double xp = f.xp(Skills.MAGIC);
        Native950Ingenuity.activate(p);onGround(f, 14757, 995, at.getX(), at.getY()); f.run(1);
        check(!Native950Ingenuity.active(p),"successful Telekinetic Grab consumes Ingenuity");
        check(f.amount(995) == 250, "Telekinetic Grab took the whole stack of 250 coins, got " + f.amount(995));
        check(f.amount(556) == 1 && f.amount(563) == 1, "Telekinetic Grab costs 1 air 1 law");
        check(near(f.xp(Skills.MAGIC) - xp, 43), "Telekinetic Grab 43 XP, got " + (f.xp(Skills.MAGIC) - xp));
        check(World.getRegion(at.getRegionId()).getGroundItemsSafe().stream().noneMatch(c -> c == coins), "the stack left the floor");
        FloorItem blood = World.addGroundItem(new Item(Native950TelekineticGrab.BLOODWOOD_LOGS, 1), at, p, true, 60, 2, 120, false);
        Native950Ingenuity.activate(p);onGround(f, 14757, Native950TelekineticGrab.BLOODWOOD_LOGS, at.getX(), at.getY()); f.run(1);
        check(Native950Ingenuity.active(p),"refused Telekinetic Grab preserves Ingenuity");
        check(f.amount(Native950TelekineticGrab.BLOODWOOD_LOGS) == 0 && f.amount(563) == 1, "bloodwood logs cannot be telegrabbed");
        FloorItem far = World.addGroundItem(new Item(1511, 1), new WorldTile(p.getX() + 12, p.getY(), 0), p, true, 60, 2, 120, false);
        onGround(f, 14757, 1511, p.getX() + 12, p.getY()); f.run(1);
        check(f.amount(1511) == 0 && f.amount(563) == 1, "a floor item beyond reach is refused and costs nothing");
        World.getRegion(at.getRegionId()).getGroundItemsSafe().removeIf(c -> c == blood || c == far);
        System.out.println("PASS grab: Telekinetic Grab from the HUD on a floor stack (opcode 112) - 1 air 1 law, 43 XP, not bloodwood, reach 8");
    }

    // ------------------------------------------------------------------ player target

    static void others(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.LUNAR); f.level(Skills.MAGIC, 99);
        EmbeddedChannel channel = new EmbeddedChannel();
        Player friend = Player.createNative950("magic-friend", new WorldTile(p.getX() + 2, p.getY(), 0), channel);
        friend.setActive(true); Native950World.installVarpSink(friend);
        World.addNative950Player(friend, 2); World.updateEntityRegion(friend); friend.loadMapRegions(); friend.setClientHasLoadedMapRegion();
        try {
            check(!friend.isAcceptingAid(), "Accept Aid starts off");
            // Heal Other without Accept Aid: refused, nothing taken.
            f.give(9075, 30); f.give(563, 30); f.give(565, 10); f.give(557, 40); f.give(560, 10); f.give(559, 10); f.give(564, 10); f.give(566, 10);
            p.setHitpoints(p.getMaxHitpoints()); friend.setHitpoints(friend.getMaxHitpoints() / 4);
            onPlayer(f, Native950LunarSpells.HEAL_OTHER, friend); f.run(1);
            check(f.amount(9075) == 30, "Heal Other on a player without Accept Aid was cast");
            friend.switchAcceptAid();
            int mine = p.getHitpoints(), theirs = friend.getHitpoints();
            double xp = f.xp(Skills.MAGIC);
            onPlayer(f, Native950LunarSpells.HEAL_OTHER, friend); f.run(1);
            int given = friend.getHitpoints() - theirs;
            check(given > 0 && mine - p.getHitpoints() == given, "Heal Other moved life points from caster to target, gave " + given);
            check(given == Math.min((int) Math.floor(mine * 0.75D), friend.getMaxHitpoints() - theirs), "Heal Other gives up to 75% of the caster's life points");
            check(f.amount(9075) == 27 && f.amount(563) == 27 && f.amount(565) == 9, "Heal Other 3 astral 3 law 1 blood");
            check(near(f.xp(Skills.MAGIC) - xp, 101), "Heal Other 101 XP, got " + (f.xp(Skills.MAGIC) - xp));
            // Cure Other: 10 earth 1 astral, 65 XP.
            friend.getPoison().makePoisoned(50);
            xp = f.xp(Skills.MAGIC);
            onPlayer(f, Native950LunarSpells.CURE_OTHER, friend); f.run(1);
            check(!friend.getPoison().isPoisoned() && f.amount(557) == 30 && f.amount(9075) == 26 && near(f.xp(Skills.MAGIC) - xp, 65), "Cure Other cured, 10 earth 1 astral, 65 XP");
            // Vengeance Other: 10 earth 3 astral 3 death, 108 XP, the target holds vengeance.
            xp = f.xp(Skills.MAGIC);
            onPlayer(f, Native950LunarSpells.VENGEANCE_OTHER, friend); f.run(1);
            check(Native950LunarCombat.vengeanceActive(friend) && !Native950LunarCombat.vengeanceActive(p), "Vengeance Other armed the target");
            check(f.amount(557) == 20 && f.amount(9075) == 23 && f.amount(560) == 7 && near(f.xp(Skills.MAGIC) - xp, 108), "Vengeance Other 10 earth 3 astral 3 death, 108 XP");
            // Stat Spy: 5 body 2 cosmic 2 astral, 76 XP.
            xp = f.xp(Skills.MAGIC);
            onPlayer(f, Native950LunarSpells.STAT_SPY, friend); f.run(1);
            check(f.amount(559) == 5 && f.amount(564) == 8 && f.amount(9075) == 21 && near(f.xp(Skills.MAGIC) - xp, 76), "Stat Spy 5 body 2 cosmic 2 astral, 76 XP");
            // Tele-other Lumbridge (standard): 1 earth 1 law 1 soul, 84 XP even before the target answers; accepting teleports.
            book(f, Native950MagicBooks.STANDARD);
            xp = f.xp(Skills.MAGIC); int law = f.amount(563);
            onPlayer(f, Native950SpellTargets.TELE_OTHER_LUMBRIDGE, friend); f.run(1);
            Native950Magic.Spell tele = Native950Magic.spell(Native950SpellTargets.TELE_OTHER_LUMBRIDGE);
            check(near(f.xp(Skills.MAGIC) - xp, 84) && f.amount(563) == law - 1 && f.amount(566) == 9, "Tele-other Lumbridge 1 earth 1 law 1 soul, 84 XP");
            check(Native950LunarOthers.offer(friend) == tele, "the target was asked to accept");
            check(Native950LunarOthers.acceptTeleOther(friend), "the target accepted");
            for (int i = 0; i < 6; i++) { f.run(1); friend.processEntity(); friend.processEntityUpdate(); friend.resetMasks(); }
            check(friend.getX() == tele.x && friend.getY() == tele.y, "Tele-other landed the target on the struct tile " + tele.x + "," + tele.y + " got " + friend.getX() + "," + friend.getY());
            // Teleport Block is PvP-only.
            friend.setLocation(new WorldTile(p.getX() + 2, p.getY(), 0)); World.updateEntityRegion(friend);
            int chaos = f.amount(562);
            onPlayer(f, Native950SpellTargets.TELEPORT_BLOCK, friend); f.run(1);
            check(f.amount(562) == chaos && f.amount(563) == law - 1, "Teleport Block outside PvP is refused and costs nothing");
            groups(f, friend);
        } finally {
            World.removeNative950Player(friend);
            channel.finishAndReleaseAll();
            book(f, Native950MagicBooks.STANDARD);
        }
        System.out.println("PASS others: Heal Other (Accept Aid, 75%), Cure Other, Vengeance Other, Stat Spy, Tele-other + accept on a second player (opcode 102)");
    }

    static void tickBoth(Native950ProductionThirdPassAcceptance.Fixture f, Player friend, int ticks) {
        for (int i = 0; i < ticks; i++) { f.run(1); friend.processEntity(); friend.processEntityUpdate(); friend.resetMasks(); }
    }

    /** Group spells and NPC Contact with the second player (Accept Aid on). */
    static void groups(Native950ProductionThirdPassAcceptance.Fixture f, Player friend) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.LUNAR); f.level(Skills.MAGIC, 99);
        friend.setLocation(new WorldTile(p.getX() + 1, p.getY(), 0)); World.updateEntityRegion(friend); tickBoth(f, friend, 1);
        // Heal Group: 4 astral 3 law 2 blood, 124 XP, heals the injured accepting player beside the caster.
        p.getTemporaryAttributtes().remove(Native950LunarOthers.HEAL_READY);
        p.setHitpoints(p.getMaxHitpoints()); friend.setHitpoints(friend.getMaxHitpoints() / 2);
        f.give(9075, 20); f.give(563, 10); f.give(565, 10); f.give(557, 10);
        int theirs = friend.getHitpoints(); double xp = f.xp(Skills.MAGIC);
        Native950MagicSkills11Acceptance.click(f, Native950LunarSpells.HEAL_GROUP);
        check(friend.getHitpoints() > theirs && f.amount(9075) == 16 && f.amount(563) == 7 && f.amount(565) == 8
                && near(f.xp(Skills.MAGIC) - xp, 124), "Heal Group healed the player beside the caster: 4 astral 3 law 2 blood, 124 XP");
        // Vengeance Group reaches the 7x7 square (pass-1 bug: one square).
        friend.setLocation(new WorldTile(p.getX() + 3, p.getY(), 0)); World.updateEntityRegion(friend);
        friend.getTemporaryAttributtes().remove(Native950LunarCombat.VENGEANCE);
        p.getTemporaryAttributtes().remove(Native950LunarCombat.VENGEANCE_READY);
        f.give(560, 5); f.give(557, 11); // Vengeance Group: 11 earth 3 death 4 astral
        Native950MagicSkills11Acceptance.click(f, Native950LunarSpells.VENGEANCE_GROUP);
        check(Native950LunarCombat.vengeanceActive(friend) && Native950LunarCombat.vengeanceActive(p), "Vengeance Group reached a player three squares away");
        // Cure Group needs Accept Aid on the other player.
        friend.setLocation(new WorldTile(p.getX() + 1, p.getY(), 0)); World.updateEntityRegion(friend);
        friend.switchAcceptAid(); friend.getPoison().makePoisoned(50);
        f.give(564, 5);
        Native950MagicSkills11Acceptance.click(f, Native950LunarSpells.CURE_GROUP);
        check(friend.getPoison().isPoisoned(), "Cure Group cured a player without Accept Aid");
        friend.switchAcceptAid(); friend.getPoison().reset();
        // NPC Contact: the Dark mage repairs pouches remotely; 2 air 1 cosmic 1 astral, 63 XP.
        f.give(556, 2);
        int astral = f.amount(9075), cosmic = f.amount(564); xp = f.xp(Skills.MAGIC);
        check(Native950NpcContact.CONTACTS.length == 29 && Native950NpcContact.index("Dark mage") >= 0, "NPC Contact carries the wiki's 29 contacts");
        check(Native950NpcContact.contact(p, Native950Magic.spell(Native950LunarSpells.NPC_CONTACT), Native950NpcContact.index("Dark mage")), "NPC Contact to the Dark mage");
        check(f.amount(556) == 0 && f.amount(9075) == astral - 1 && f.amount(564) == cosmic - 1 && near(f.xp(Skills.MAGIC) - xp, 63), "NPC Contact 2 air 1 cosmic 1 astral, 63 XP");
        // Tele-group Moonclan takes the accepting player beside the caster.
        reset(f); book(f, Native950MagicBooks.LUNAR);
        friend.setLocation(new WorldTile(p.getX() + 1, p.getY(), 0)); World.updateEntityRegion(friend); tickBoth(f, friend, 1);
        f.give(557, 4); f.give(9075, 2); f.give(563, 1);
        Native950MagicSkills11Acceptance.click(f, 14832);
        tickBoth(f, friend, 6);
        Native950Magic.Spell moon = Native950Magic.spell(14832);
        check(p.getX() == moon.x && p.getY() == moon.y, "the caster arrived at Moonclan");
        check(friend.getX() == moon.x && friend.getY() == moon.y, "Tele-group took the accepting player along, friend at " + friend.getX() + "," + friend.getY());
        System.out.println("PASS groups: Heal Group, Vengeance Group 7x7, Cure Group Accept Aid, NPC Contact (Dark mage), Tele-group passenger");
    }

    // ------------------------------------------------------------------ Magic cape perk

    static void cape(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.STANDARD); f.level(Skills.MAGIC, 99);
        Item cape = new Item(9762, 1);
        p.getEquipment().getItems().set(Equipment.SLOT_CAPE, cape);
        check(Native950MagicCape.wornOps(cape) == ((1 << 3) | (1 << 4) | (1 << 5)), "Magic cape spellbook labels on worn ops 3-5 (params 529-531)");
        check(Native950MagicCape.handlesWorn(9762, "Ancient spellbook") && !Native950MagicCape.handlesWorn(9762, "Boost"), "worn labels read from the cache");
        p.setLocation(new WorldTile(3232, 3232, 0)); World.updateEntityRegion(p); f.run(1); // away from the Lumbridge bank chest
        check(!Native950BankHealing.inBank(p), "fixture tile is not a bank: " + Native950BankHealing.source(p));
        Native950MagicCape.worn(p, 9762, "Ancient spellbook");
        check(Native950MagicBooks.book(p) == Native950MagicBooks.STANDARD, "the Magic cape switched books outside a bank");
        Native950MagicSkills11Acceptance.place(f, Native950ActionRouter.BANK_CHEST_ID);
        check(Native950BankHealing.inBank(p), "fixture stands at a bank chest");
        Native950MagicCape.worn(p, 9762, "Ancient spellbook");
        check(Native950MagicBooks.book(p) == Native950MagicBooks.ANCIENT, "Magic cape at a bank: Ancient spellbook");
        Native950MagicCape.worn(p, 9762, "Lunar spellbook");
        check(Native950MagicBooks.book(p) == Native950MagicBooks.LUNAR, "Magic cape at a bank: Lunar spellbook");
        Native950MagicCape.worn(p, 9762, "Normal spellbook");
        check(Native950MagicBooks.book(p) == Native950MagicBooks.STANDARD, "Magic cape at a bank: Normal spellbook");
        p.getEquipment().getItems().set(Equipment.SLOT_CAPE, null);
        System.out.println("PASS cape: Magic cape worn ops 3-5 switch Normal/Ancient/Lunar at a bank only (wiki Magic cape perk)");
    }

    // ------------------------------------------------------------------ Powers menu Magic page (1459)

    static void powersPage(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.STANDARD); f.level(Skills.MAGIC, 99);
        f.captured.clear();
        Native950HouseSpellBindingsAcceptance.mainBook(f);
        int page = (1459 << 16) | 1;
        check(mask(f, page, slot(14751)) == (Native950ActionBarEvents.POWERS_ROW_EVENTS | Native950SpellTargets.ITEM), "1459 Low Level Alchemy row armed with the item target, mask " + mask(f, page, slot(14751)));
        check(mask(f, page, slot(14753)) == Native950ActionBarEvents.POWERS_ROW_EVENTS, "1459 Varrock Teleport row keeps option 1 and drag source");
        check(mask(f, page, slot(14746)) == Native950ActionBarEvents.SPELL_COMBAT_EVENTS, "1459 elemental row arms Autocast+Cast+drag");
        // Option 1 on a spell row of the Powers page casts it (before: silently ignored).
        f.give(556, 3); f.give(554, 1); f.give(563, 1);
        f.nativeButton(1459, 1, slot(14753), -1); f.run(6);
        check(p.getX() == 3212 && p.getY() == 3434 && f.amount(563) == 0, "Varrock Teleport cast from the Powers menu Magic page, at " + p.getX() + "," + p.getY());
        // A targeted spell selected on the Powers page casts on its target like the HUD (source hash 1459:1).
        reset(f); f.give(2357, 1); f.give(554, 3); f.give(561, 1);
        int src = slot(14751), dst = f.slot(2357);
        ByteBuf b = Unpooled.buffer(19); b.writeByte((69 + f.clientCipher.getAsInt()) & 255);
        b.writeByte(src >>> 8); b.writeByte(src + 128); b.writeByte(255); b.writeByte(255); b.writeByte(255);
        b.writeByte(BACKPACK >>> 8); b.writeByte(BACKPACK); b.writeByte(BACKPACK >>> 24); b.writeByte(BACKPACK >>> 16); b.writeShort(dst);
        b.writeByte(page >>> 8); b.writeByte(page); b.writeByte(page >>> 24); b.writeByte(page >>> 16); b.writeMediumLE(2357); f.send(b); f.run(6);
        check(f.amount(2357) == 0 && f.amount(995) == Native950MagicUtility.alchemyCoins(2357, false), "Low Level Alchemy from the Powers page on a backpack item");
        System.out.println("PASS powers page: 1459 spell rows cast (option 1) and carry the target bits; Low Level Alchemy selected there casts on an item");
    }

    static void ingenuitySwap(Native950ProductionThirdPassAcceptance.Fixture f){
        Player p=f.player;reset(f);book(f,Native950MagicBooks.LUNAR);f.level(Skills.MAGIC,95);
        f.give(9075,3);f.give(564,2);f.give(563,1);Native950Ingenuity.activate(p);
        Native950MagicSkills11Acceptance.click(f,Native950MagicBooks.SWAP_LUNAR_STANDARD);
        check(!Native950MagicBooks.swapped(p)&&Native950Ingenuity.active(p),"Spellbook Swap level refusal preserves Ingenuity");
        f.level(Skills.MAGIC,99);Native950MagicSkills11Acceptance.click(f,Native950MagicBooks.SWAP_LUNAR_STANDARD);
        check(Native950MagicBooks.swapped(p)&&!Native950Ingenuity.active(p),"successful Spellbook Swap consumes Ingenuity at payment");
        Native950MagicBooks.setBook(p,Native950MagicBooks.STANDARD);
    }

    // ------------------------------------------------------------------ farming patch target (Fertile Soil, Cure Plant)

    static void patches(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.LUNAR); f.level(Skills.MAGIC, 99); f.level(Skills.FARMING, 99);
        WorldObject allotment = Native950MagicSkills11Acceptance.place(f, 8550);
        long now = System.currentTimeMillis();
        Native950Farming.restore(p, java.util.Collections.singletonList(new Native950Farming.Plot(8550, allotment.getX(), allotment.getY(), 0, 0, 0L, true, 0, 0)));
        check(Native950Farming.compostRank(p, allotment) == 0, "fixture: a raked, empty, uncomposted allotment");
        f.give(557, 30); f.give(561, 4); f.give(9075, 10);
        double magic = f.xp(Skills.MAGIC), farming = f.xp(Skills.FARMING);
        Native950Ingenuity.activate(p);f.useObject(0xFFFFFF, slot(Native950LunarSpells.FERTILE_SOIL), HUD, allotment); f.run(1);
        check(!Native950Ingenuity.active(p),"paid patch spell consumes Ingenuity");
        check(Native950Farming.compostRank(p, allotment) == 2, "Fertile Soil treated the patch with supercompost");
        check(f.amount(557) == 15 && f.amount(561) == 2 && f.amount(9075) == 7, "Fertile Soil 15 earth 2 nature 3 astral");
        check(near(f.xp(Skills.MAGIC) - magic, 87) && near(f.xp(Skills.FARMING) - farming, 18), "Fertile Soil 87 Magic + 18 Farming");
        Native950Ingenuity.activate(p);f.useObject(0xFFFFFF, slot(Native950LunarSpells.FERTILE_SOIL), HUD, allotment); f.run(1);
        check(Native950Ingenuity.active(p),"unchanged patch refusal preserves Ingenuity");
        check(f.amount(557) == 15 && f.amount(9075) == 7, "a supercomposted patch refuses Fertile Soil and costs nothing");
        // Cure Plant on a diseased potato crop: 8 earth 1 astral, 60 Magic + 91.5 Farming.
        Native950Farming.Crop potato = Native950Farming.crop(5318);
        int packed = Native950Farming.DISEASED | (1 << 13);
        Native950Farming.restore(p, java.util.Collections.singletonList(new Native950Farming.Plot(8550, allotment.getX(), allotment.getY(), 0, potato.seed,
                now - 1000, true, 0, 3, packed, now)));
        magic = f.xp(Skills.MAGIC); farming = f.xp(Skills.FARMING);
        f.useObject(0xFFFFFF, slot(Native950LunarSpells.CURE_PLANT), HUD, allotment); f.run(1);
        check(!Native950Farming.snapshot(p).get(0).diseased(), "Cure Plant cured the crop");
        check(f.amount(557) == 7 && f.amount(9075) == 6, "Cure Plant 8 earth 1 astral");
        check(near(f.xp(Skills.MAGIC) - magic, 60) && near(f.xp(Skills.FARMING) - farming, 91.5), "Cure Plant 60 Magic + 91.5 Farming");
        Native950Farming.restore(p, java.util.Collections.<Native950Farming.Plot>emptyList());
        System.out.println("PASS patches: Fertile Soil (supercompost, 87 + 18 XP) and Cure Plant (60 + 91.5 XP) cast from the HUD on a farming patch");
    }

    // ------------------------------------------------------------------ Hunter Kit, Fire Urn, Repair Rune Pouch

    static void extras(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        reset(f); book(f, Native950MagicBooks.LUNAR); f.level(Skills.MAGIC, 99); f.level(Skills.CRAFTING, 99);
        // Hunter Kit: 2 earth 2 astral, a hunter kit (11159), 70 XP.
        f.give(557, 2); f.give(9075, 2);
        double xp = f.xp(Skills.MAGIC);
        Native950MagicSkills11Acceptance.click(f, 14835);
        check(f.amount(Native950LunarExtras.HUNTER_KIT_ITEM) == 1 && f.amount(557) == 0 && f.amount(9075) == 0 && near(f.xp(Skills.MAGIC) - xp, 70),
                "Hunter Kit: 2 earth 2 astral -> hunter kit, 70 XP");
        // Fire Urn: one unfired decorated/exquisite/infernal urn, 5 water 5 earth 10 fire 1 astral, 86 Magic + its Crafting XP.
        reset(f); p.getActionManager().setActionDelay(0);
        java.util.List<Native950LunarSpells.Row> urns = Native950LunarExtras.urnRows();
        check(!urns.isEmpty(), "the Crafting module has Decorated/Exquisite/Infernal urn firing rows");
        Native950LunarSpells.Row urn = urns.get(0);
        f.give(urn.input, 1); f.give(555, 5); f.give(557, 5); f.give(554, 10); f.give(9075, 1);
        xp = f.xp(Skills.MAGIC); double craft = f.xp(Skills.CRAFTING);
        Native950MagicSkills11Acceptance.click(f, Native950LunarSpells.FIRE_URN); f.run(3);
        check(f.amount(urn.output) == 1 && f.amount(urn.input) == 0 && f.amount(554) == 0 && f.amount(9075) == 0, "Fire Urn fired the urn for one rune set");
        check(near(f.xp(Skills.MAGIC) - xp, 86) && near(f.xp(Skills.CRAFTING) - craft, urn.xp), "Fire Urn 86 Magic + the urn's Crafting XP " + urn.xp);
        // Repair Rune Pouch on a degraded giant pouch: 1 cosmic 1 astral 1 law, 75 XP.
        reset(f);
        Native950RunecraftingPouches.Pouch giant = Native950RunecraftingPouches.Pouch.GIANT;
        f.give(giant.degradedId, 1); f.give(564, 2); f.give(9075, 2); f.give(563, 2);
        Native950RunecraftingPouches.state(p)[giant.ordinal() * Native950RunecraftingPouches.FIELDS + 2] = 0;
        xp = f.xp(Skills.MAGIC);
        Native950Ingenuity.activate(p);onItem(f, Native950LunarSpells.REPAIR_POUCH, giant.degradedId); f.run(1);
        check(!Native950Ingenuity.active(p),"paid pouch repair consumes Ingenuity");
        check(f.amount(giant.id) == 1 && f.amount(giant.degradedId) == 0, "Repair Rune Pouch restored the giant pouch");
        check(Native950RunecraftingPouches.state(p)[giant.ordinal() * Native950RunecraftingPouches.FIELDS + 2] == giant.uses, "the pouch's uses are full again");
        check(f.amount(564) == 1 && f.amount(9075) == 1 && f.amount(563) == 1 && near(f.xp(Skills.MAGIC) - xp, 75), "Repair Rune Pouch 1 cosmic 1 astral 1 law, 75 XP");
        Native950Ingenuity.activate(p);onItem(f, Native950LunarSpells.REPAIR_POUCH, giant.id); f.run(1);
        check(Native950Ingenuity.active(p),"already-repaired pouch refusal preserves Ingenuity");
        check(f.amount(564) == 1, "a pouch that is not degraded is refused and costs nothing");
        System.out.println("PASS extras: Hunter Kit, Fire Urn (" + Native950CacheItems.definition(urn.input).getName() + "), Repair Rune Pouch");
    }

    // ------------------------------------------------------------------ Dark Form

    static void darkForm(Native950ProductionThirdPassAcceptance.Fixture f) throws Exception {
        Player p = f.player;
        check(Native950AncientMagicks.abilityChance(p) == 0.10D, "Ancient ability effect chance 10% without Dark Form");
        java.lang.reflect.Field field = com.rs.game.player.Prayer.class.getDeclaredField("onPrayers");
        field.setAccessible(true);
        boolean[][] on = (boolean[][]) field.get(p.getPrayer());
        boolean was = on[1][21];
        on[1][21] = true;
        try {
            check(Native950AncientMagicks.abilityChance(p) == 0.20D, "Dark Form doubles it to 20%");
        } finally { on[1][21] = was; }
        // Emerald Aurora (wiki): 1% damage reduction per stack, up to 5; basic attack 100%, ability 10% (20% Light Form).
        Native950Magic.Spell emerald = Native950Magic.spell(Native950SerenSpells.EMERALD_AURORA);
        check(emerald != null && Native950SerenSpells.emeraldStacks(p) == 0, "Emerald Aurora row");
        Native950SerenSpells.afterStrike(p, emerald, 10, false, 0.99D);
        check(Native950SerenSpells.emeraldStacks(p) == 1 && Native950SerenSpells.incoming(p, 100) == 99, "a basic-attack Emerald Aurora hit gives 1% damage reduction");
        Native950SerenSpells.afterStrike(p, emerald, 10, true, 0.15D);
        check(Native950SerenSpells.emeraldStacks(p) == 1, "an ability roll of 15% misses the 10% chance");
        boolean light = on[1][20]; on[1][20] = true;
        try { Native950SerenSpells.afterStrike(p, emerald, 10, true, 0.15D); } finally { on[1][20] = light; }
        check(Native950SerenSpells.emeraldStacks(p) == 2, "Light Form raises the ability chance to 20%");
        for (int i = 0; i < 6; i++) Native950SerenSpells.afterStrike(p, emerald, 10, false, 0D);
        check(Native950SerenSpells.emeraldStacks(p) == 5 && Native950SerenSpells.incoming(p, 100) == 95, "Emerald Aurora caps at 5 stacks (5%)");
        Native950SerenSpells.afterStrike(p, emerald, 0, false, 0D);
        p.getTemporaryAttributtes().remove("native950.seren.emerald");
        check(Native950SerenSpells.emeraldStacks(p) == 0, "stacks cleared");
        System.out.println("PASS dark form: Ancient ability effect chance 10% -> 20% while Dark Form is active");
    }
}
