package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950DivinationHall.Memory;
import com.rs.game.player.client.Native950DivinationHall.State;

import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.rs.game.player.client.Native950DivinationHall.*;

/**
 * SKILLS11 Divination acceptance: the Hall of Memories end to end on the 2721 cache and map, every step an encrypted
 * client input (object option, NPC option, backpack option) through the real router and real ticks, with the Hall's
 * random rolls pinned. Every asserted number is an RS3 wiki value (see {@link Native950DivinationHall}):
 * entry gate 70; first-entry gift; 3,400 XP per full jar at the unstable rift; 16/12/24 XP and 1.4%/1%(2%)/1.4% jar fill
 * per splash; half XP and no fill on a failed splash; the jar overflow carrying into the next jar; the Aagi bot (250
 * lustrous memories, 10,000 XP, then the Seren bot); knowledge fragments 5 x level (495 at 99); core memory fragments
 * (1,000 XP per plinth, six open the bud with a core memory for 2:30, then a 30-second cap); memory strand teleport; the
 * tag-155 state across an in-memory save/relog. No listener, account or save file.
 */
public final class Native950DivinationSkills11Acceptance {
    private static int checks;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950DivinationHall.verify();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        check(CoresManager.getNative950Scheduler().failed() == 0, "native scheduler failed");
        System.out.println("PASS Divination skills11 (Hall of Memories): " + checks + " checks");
        System.exit(0);
    }

    static WorldObject object(int id, int x, int y, int type) {
        WorldTile t = new WorldTile(x, y, 0); World.getRegion(t.getRegionId(), true);
        WorldObject o = World.getObjectWithType(t, type);
        check(o != null && o.getId() == id, "map object " + id + " at " + t + " (found " + (o == null ? null : o.getId()) + ")");
        return o;
    }
    static double splashXp(Native950QuestTestFixture f, int maxTicks) {
        double before = f.xp(Skills.DIVINATION);
        for (int i = 0; i < maxTicks && f.xp(Skills.DIVINATION) == before; i++) f.run(1);
        return f.xp(Skills.DIVINATION) - before;
    }
    static void fresh() {
        Native950DivinationHall.resetWorld();
        Native950DivinationHall.random = () -> 0.5; Native950DivinationHall.holdRotation = true;
        World.getRegion(HALL_REGION, true);
        Native950DivinationHall.populate(HALL_REGION);
    }

    static void porter(Native950QuestTestFixture f) {
        Native950DivinationPorter.verify();
        f.clearInventory();
        f.player.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, new com.rs.game.item.Item(29275, 1)); f.run(1);
        check(f.player.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_POCKET).getId() == 29276 && Native950DivinationPorter.charges(f.player) == 5,
                "sign of the porter I becomes active with 5 charges");
        check(Native950DivinationPorter.category(1511) != null && Native950DivinationPorter.category(436) != null && Native950DivinationPorter.category(39488) == null, "porter list");
        // Outside a skilling action nothing is banked.
        check(Native950Skilling.giveItem(f.player, 1511, 1) && f.amount(1511) == 1 && Native950DivinationPorter.charges(f.player) == 5, "no porter outside an action");
        f.clearInventory();
        f.player.getActionManager().setAction(new com.rs.game.player.actions.Action() {
            public boolean start(com.rs.game.player.Player p) { return true; } public boolean process(com.rs.game.player.Player p) { return true; }
            public int processWithDelay(com.rs.game.player.Player p) { return 100; } public void stop(com.rs.game.player.Player p) { } });
        int banked = f.player.getBank().getItem(1511) == null ? 0 : f.player.getBank().getItem(1511).getAmount();
        check(Native950Skilling.giveItem(f.player, 1511, 1) && f.amount(1511) == 0, "logs are teleported");
        check(f.player.getBank().getItem(1511) != null && f.player.getBank().getItem(1511).getAmount() == banked + 1 && Native950DivinationPorter.charges(f.player) == 4, "logs in the bank, 4 charges left");
        int metal = Native950MetalBank.amount(f.player, 436);
        check(Native950Skilling.giveItems(f.player, new com.rs.game.item.Item[]{new com.rs.game.item.Item(436, 1)}) && f.amount(436) == 0 && Native950MetalBank.amount(f.player, 436) == metal + 1
                && Native950DivinationPorter.charges(f.player) == 3, "copper ore to the metal bank");
        check(Native950Skilling.giveItem(f.player, 39488, 1) && f.amount(39488) == 1 && Native950DivinationPorter.charges(f.player) == 3, "unlisted item stays in the backpack");
        for (int i = 0; i < 3; i++) Native950Skilling.giveItem(f.player, 199, 1);
        check(Native950DivinationPorter.charges(f.player) == 0 && f.player.getEquipment().getItems().get(com.rs.game.player.Equipment.SLOT_POCKET) == null && f.amount(199) == 0,
                "the sign crumbles after its last charge");
        check(Native950Skilling.giveItem(f.player, 199, 1) && f.amount(199) == 1, "no charges: backpack again");
        f.player.getActionManager().forceStop();
    }

    static void portents(Native950QuestTestFixture f) {
        Native950DivinationPortents.verify();
        com.rs.game.player.Player p = f.player;
        f.clearInventory(); f.level(Skills.DIVINATION, 99);
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, null);
        Native950DivinationPortents.rounding = () -> 0.99;
        int hit = 20;
        // Constitution gate first (before any portent starts the 12-second cooldown): 79 is not enough.
        f.give(31313, 1); f.level(Skills.HITPOINTS, 79); p.setHitpoints(p.getMaxHitpoints() / 2 + 10);
        check(p.getPortentUseDelay() <= com.rs.utils.Utils.currentTimeMillis(), "no portent cooldown yet");
        int before = p.getHitpoints(); Native950DefensiveEffects.beforePlayerDamage(null, p, hit);
        check(p.getHitpoints() == before && f.amount(31313) == 1, "degradation needs 80 Constitution");
        f.level(Skills.HITPOINTS, 80); int max = p.getMaxHitpoints();
        p.setHitpoints(max / 2 + 10); before = p.getHitpoints();
        int landed = Native950DefensiveEffects.beforePlayerDamage(null, p, hit);
        check(landed == hit && p.getHitpoints() == before + 105 && f.amount(31313) == 0, "portent of degradation I heals 1,050 LP: " + (p.getHitpoints() - before));
        // The shared 12-second portent cooldown stops a second one.
        f.give(31313, 1); p.setHitpoints(max / 2 + 10); before = p.getHitpoints(); Native950DefensiveEffects.beforePlayerDamage(null, p, hit);
        check(p.getHitpoints() == before && f.amount(31313) == 1, "12-second portent cooldown");
        check(Native950DivinationPortents.reviveHeal(31322, 990) == 148 && Native950DivinationPortents.reviveHeal(29290, 990) == 247, "death items 15%, life items 25%");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, new com.rs.game.item.Item(31322, 1));
        Native950LifeSigns.Candidate c = Native950LifeSigns.choose(p);
        check(c != null && c.id == 31322 && c.worn, "sign of death is a revive candidate");
        p.getEquipment().getItems().set(com.rs.game.player.Equipment.SLOT_POCKET, null); f.give(31324, 1);
        c = Native950LifeSigns.choose(p);
        check(c != null && c.id == 31324 && !c.worn, "portent of death is a revive candidate");
        f.give(29292, 1); c = Native950LifeSigns.choose(p);
        check(c != null && c.id == 29292, "life items come first");
        f.clearInventory();
    }

    static void run() throws Exception {
        fresh();
        Native950QuestTestFixture f = new Native950QuestTestFixture("hom-probe", new WorldTile(2272, 3548, 0));
        try {
            f.move(2272, 3548, 0);
            WorldObject surfacePool = object(POOL_SURFACE, 2270, 3551, 10);
            // (1) Entry gate: level 70 Divination.
            f.level(Skills.DIVINATION, 69); f.approach(surfacePool); f.objectClick(surfacePool, 1, POOL_SURFACE); f.run(4);
            check(!inHall(f.player) && f.said("You need a Divination level of 70 to enter the Hall of Memories."), "level 69 refused at the pool");
            f.level(Skills.DIVINATION, 70); f.objectClick(surfacePool, 1, POOL_SURFACE); f.run(4);
            check(inHall(f.player) && f.player.matches(HALL_ARRIVAL), "level 70 enters the Hall: " + f.player);
            // (2) First entry: one empty jar, one full jar, the Aagi bot.
            check(f.amount(JAR_EMPTY) == 1 && f.amount(JAR_FULL) == 1 && f.amount(NAMED_BOTS[0]) == 1 && state(f.player).welcomed, "first-entry gift");
            // (3) Unstable rift: 3,400 XP per full jar.
            WorldObject rift = object(UNSTABLE_RIFT, 2204, 9134, 10);
            f.approach(rift); double xp = f.xp(Skills.DIVINATION);
            f.objectClick(rift, 1, UNSTABLE_RIFT); f.run(6);
            check(f.amount(JAR_FULL) == 0 && f.xp(Skills.DIVINATION) - xp == 3400, "rift pays 3,400 XP per jar: " + (f.xp(Skills.DIVINATION) - xp));
            // (4) Jar depot fills the free slots with empty jars.
            WorldObject depot = object(JAR_DEPOT, 2230, 9116, 10);
            f.approach(depot); int free = f.player.getInventory().getFreeSlots();
            f.objectClick(depot, 1, JAR_DEPOT); f.run(3);
            check(f.amount(JAR_EMPTY) == 1 + free && f.player.getInventory().getFreeSlots() == 0, "jar depot");

            // (5) Lustrous memories at level 70: 16 XP, 1.4% of a jar per splash; the Aagi bot counts it.
            f.clearInventory(); f.give(JAR_EMPTY, 2); f.give(NAMED_BOTS[0], 1);
            fresh(); f.sync();
            NPC lustrous = memories(Memory.LUSTROUS).get(0);
            f.approachNpc(lustrous); f.npcClick(lustrous, 1);
            double gained = splashXp(f, 8);
            check(gained == 16, "lustrous splash XP 16, got " + gained);
            check(f.amount(JAR_PARTIAL) == 1 && f.amount(JAR_EMPTY) == 1 && state(f.player).jarProgress == 14, "1.4% fill: " + state(f.player).jarProgress);
            check(state(f.player).botCount[0] == 1, "Aagi bot credited");
            gained = splashXp(f, 8);
            check(gained == 16 && state(f.player).jarProgress == 28 && state(f.player).botCount[0] == 2, "second splash three ticks later");
            // (6) A failed splash: half experience, no jar progress (0.99 >= 70% success at level 70).
            Native950DivinationHall.random = () -> 0.99;
            gained = splashXp(f, 8);
            check(gained == 8 && state(f.player).jarProgress == 28 && state(f.player).botCount[0] == 2, "failed splash pays half and fills nothing: " + gained);
            Native950DivinationHall.random = () -> 0.5;
            f.player.getActionManager().forceStop(); f.run(2);
            // (7) The overflow of a full jar carries into the next empty jar.
            State s = state(f.player); s.jarProgress = 990; Native950DivinationHall.save(f.player, s);
            f.npcClick(lustrous, 1); gained = splashXp(f, 8);
            check(gained == 16 && f.amount(JAR_FULL) == 1 && f.amount(JAR_PARTIAL) == 1 && f.amount(JAR_EMPTY) == 0 && state(f.player).jarProgress == 4,
                    "jar overflow carries 0.4% into the next jar: full=" + f.amount(JAR_FULL) + " progress=" + state(f.player).jarProgress);
            f.player.getActionManager().forceStop(); f.run(2);
            // (8) No empty or partial jar: refused.
            f.clearInventory(); f.give(JAR_FULL, 1); f.give(NAMED_BOTS[0], 1); f.frames.clear();
            xp = f.xp(Skills.DIVINATION); f.npcClick(lustrous, 1); f.run(6);
            check(f.xp(Skills.DIVINATION) == xp && f.said("You need an empty memory jar"), "no jar refused");
            // (9) Level gate: brilliant memories need 80.
            f.give(JAR_EMPTY, 1);
            NPC brilliant = memories(Memory.BRILLIANT).get(0);
            f.level(Skills.DIVINATION, 79); f.approachNpc(brilliant); f.frames.clear(); xp = f.xp(Skills.DIVINATION);
            f.npcClick(brilliant, 1); f.run(6);
            check(f.xp(Skills.DIVINATION) == xp && f.said("You need a Divination level of 80"), "brilliant memories need 80");
            f.level(Skills.DIVINATION, 80); f.npcClick(brilliant, 1);
            gained = splashXp(f, 8);
            check(gained == 18 && state(f.player).jarProgress == 18, "brilliant: 18 XP, 1.8%: " + gained + " / " + state(f.player).jarProgress);
            f.player.getActionManager().forceStop(); f.run(2);

            // (10) Faded memories: 12 XP, 1%; the Edicts perk doubles the fill to 2%.
            NPC faded = memories(Memory.FADED).get(0);
            s = state(f.player); s.jarProgress = 0; Native950DivinationHall.save(f.player, s);
            f.approachNpc(faded); f.npcClick(faded, 1); gained = splashXp(f, 10);
            check(gained == 12 && state(f.player).jarProgress == 10, "faded: 12 XP, 1%: " + gained + " / " + state(f.player).jarProgress);
            f.player.getActionManager().forceStop(); f.run(2);
            s = state(f.player); s.botsDone = 4; Native950DivinationHall.save(f.player, s);
            f.npcClick(faded, 1); gained = splashXp(f, 10);
            check(gained == 12 && state(f.player).jarProgress == 30, "faded with Edicts: 2%: " + state(f.player).jarProgress);
            f.player.getActionManager().forceStop(); f.run(2);

            // (11) The Aagi bot: 250 lustrous memories, 10,000 XP from the Archivist, then the Seren bot (level 80+).
            s = state(f.player); s.botsDone = 0; s.botIssued = true; s.botCount[0] = 249; Native950DivinationHall.save(f.player, s);
            f.level(Skills.DIVINATION, 99);
            f.approachNpc(lustrous); f.npcClick(lustrous, 1); splashXp(f, 8);
            f.player.getActionManager().forceStop(); f.run(2);
            check(botCharged(state(f.player)), "bot charged at 250");
            NPC archivist = archivist(); check(archivist != null && archivist.getId() == ARCHIVIST, "the Archivist stands in the Hall");
            f.approachNpc(archivist); xp = f.xp(Skills.DIVINATION);
            f.npcClick(archivist, 4); f.run(3);
            check(f.xp(Skills.DIVINATION) - xp == 10000, "Aagi bot pays 10,000 XP: " + (f.xp(Skills.DIVINATION) - xp));
            check(f.amount(NAMED_BOTS[0]) == 0 && f.amount(NAMED_BOTS[1]) == 1 && state(f.player).botsDone == 1 && aagiPerk(f.player), "Seren bot follows");
            f.frames.clear(); f.npcClick(archivist, 3); f.run(2);
            check(Native950DivinationHallUi.isOpen(f.player) && f.opened(1477,736,1243) && f.player.getVarsManager().getBitValue(40686)==1, "Check-recovery opens original Archivist panels after first recovery");

            // (12) Knowledge fragments: 5 x level, 495 at 99.
            Native950DivinationHall.startOverflow(); f.sync();
            List<NPC> knowledge = knowledgeFragments(); check(!knowledge.isEmpty(), "knowledge overflow spawns fragments");
            NPC fragment = knowledge.get(0); f.approachNpc(fragment); xp = f.xp(Skills.DIVINATION);
            f.npcClick(fragment, 1); f.run(2);
            check(f.xp(Skills.DIVINATION) - xp == 495 && fragment.hasFinished(), "knowledge fragment 495 XP at 99: " + (f.xp(Skills.DIVINATION) - xp));
            check(knowledgeXp(50) == 250 && knowledgeXp(120) == 495, "knowledge XP table");

            // (13) Core memory fragments: capture, 1,000 XP per plinth, six open the bud.
            NPC core = Native950DivinationHall.spawnCoreFragment(f.player); f.sync();
            check(core != null, "core memory fragment spawned");
            f.approachNpc(core); f.npcClick(core, 1); f.run(2);
            check(f.amount(CORE_FRAGMENT_ITEM) == 1, "core memory fragment captured");
            f.give(CORE_FRAGMENT_ITEM, 5);
            for (int i = 0; i < 6; i++) {
                WorldObject plinth = object(PLINTH, PLINTHS[i][0], PLINTHS[i][1], 11);
                f.approach(plinth); xp = f.xp(Skills.DIVINATION);
                f.objectClick(plinth, 1, PLINTH); f.run(2);
                check(f.xp(Skills.DIVINATION) - xp == 1000 && plinthFilled(i), "plinth " + i + " pays 1,000 XP");
            }
            NPC bud = budMemory(); check(bud != null && Memory.of(bud.getId()) != null && Memory.of(bud.getId()).core, "six plinths open the bud");
            // Core memory: 24 XP and the tier's fill.
            Memory coreKind = Memory.of(bud.getId());
            s = state(f.player); s.jarProgress = 0; Native950DivinationHall.save(f.player, s);
            f.give(JAR_EMPTY, 1); f.sync(); f.approachNpc(bud); f.npcClick(bud, 1);
            gained = splashXp(f, 8);
            check(gained == 24 && state(f.player).jarProgress == coreKind.fill, "core memory 24 XP, fill " + coreKind.fill + ": " + gained + "/" + state(f.player).jarProgress);
            f.player.getActionManager().forceStop(); f.run(2);
            f.npcClick(bud, 3); f.run(2);
            check((state(f.player).coresSeen & (1 << (coreKind.ordinal() - Memory.AAGI.ordinal()))) != 0, "Inspect records the core memory");
            forceBudTicks(1); f.run(2);
            check(budMemory() == null && !plinthFilled(0) && budCooldown() > 0, "bud closes after 2:30, plinths clear, 30 s cap");

            // (14) Perks read by the rest of the skill.
            s = state(f.player); s.botsDone = 5; Native950DivinationHall.save(f.player, s);
            check(cresPerk(f.player) && junaPerk(f.player) && chronicleOdds(f.player, 825) == 660, "Cres/Juna perks");

            // (15) Save/relog keeps the tag-155 state.
            s = state(f.player); s.jarProgress = 123; s.botsDone = 2; s.botCount[2] = 77; s.backupBots = 3; Native950DivinationHall.save(f.player, s);
            f = f.relog("hom-probe");
            State back = state(f.player);
            check(back.welcomed && back.jarProgress == 123 && back.botsDone == 2 && back.botCount[2] == 77 && back.backupBots == 3, "tag 155 survives save/relog");

            // (16) Memory strand Teleport lands at the Memorial to Guthix.
            f.clearInventory(); f.give(MEMORY_STRAND, 10); f.itemOption(f.slot(MEMORY_STRAND), 1); f.run(3);
            check(f.player.matches(STRAND_ARRIVAL), "memory strand teleport: " + f.player);

            // (17) Memories take new hotspots every 40 ticks (24 seconds).
            Native950DivinationHall.holdRotation = false; f.move(HALL_ARRIVAL.getX(), HALL_ARRIVAL.getY(), 0);
            NPC before = memories(Memory.LUSTROUS).get(0); f.run(41);
            check(before.hasFinished() && memories(Memory.LUSTROUS).size() == PER_TIER && memories(Memory.FADED).size() == 1, "40-tick rotation");
            // (18) The Hall pool leads back to the surface.
            f.move(HALL_ARRIVAL.getX(), HALL_ARRIVAL.getY(), 0);
            WorldObject hallPool = object(POOL_HALL, 2205, 9096, 10);
            f.approach(hallPool); f.objectClick(hallPool, 1, POOL_HALL); f.run(3);
            check(f.player.matches(SURFACE_ARRIVAL), "hall pool exits: " + f.player);

            // (19) Sign of the porter (wiki "Sign of the porter"): worn -> active with 5 charges (tier I); gathered logs go to
            // the bank, ores to the metal bank, one charge per item; not outside a skilling action; the sign crumbles at 0.
            porter(f);
            // (20) Portents of degradation heal on the hit that crosses 50%; signs/portents of death revive for 15%.
            portents(f);
        } finally { f.close(); Native950DivinationHall.resetWorld(); }
    }
}
